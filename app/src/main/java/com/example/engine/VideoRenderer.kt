package com.example.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.Surface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.SceneEntity
import com.example.data.local.VideoProjectWithScenes
import com.example.data.model.SubtitleFontOption
import com.example.data.model.SubtitlePosition
import com.example.data.model.VisualStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class VideoRenderMode(val label: String, val subtitle: String, val maxScenes: Int) {
    QUICK_CLIP("1-Scene Clip", "Fastest ~5s test MP4", 1),
    HIGHLIGHT_REEL("3-Scene Reel", "Opening sequence MP4", 3),
    EXTENDED_CUT("6-Scene Cut", "Extended cinematic MP4", 6),
    FULL_PROJECT("Full Project", "All scenes in blueprint", Int.MAX_VALUE),
}

data class RenderedVideoResult(
    val file: File,
    val width: Int,
    val height: Int,
    val durationSec: Int,
    val sizeBytes: Long,
    val sceneCount: Int,
    val usedTtsAudio: Boolean,
)

/**
 * Real on-device MP4 encoder using Android MediaCodec (H.264 + AAC) and MediaMuxer.
 * Draws animated 16:9 cinema scenes with Ken Burns light motion, audio-reactive waveforms,
 * scene transitions, and burned-in Hindi/Telugu/English subtitles via StaticLayout.
 */
object VideoRenderer {

    private const val FPS = 24
    private const val MIME_VIDEO = MediaFormat.MIMETYPE_VIDEO_AVC
    private const val MIME_AUDIO = MediaFormat.MIMETYPE_AUDIO_AAC
    private const val TIMEOUT_US = 10_000L

    suspend fun renderProjectToMp4(
        context: Context,
        projectWithScenes: VideoProjectWithScenes,
        mode: VideoRenderMode,
        onProgress: (Float, String) -> Unit,
    ): RenderedVideoResult = withContext(Dispatchers.Default) {
        val project = projectWithScenes.project
        val scenesToRender = projectWithScenes.sortedScenes.take(mode.maxScenes)
        require(scenesToRender.isNotEmpty()) { "Project has no scenes to render." }

        // Encode crisp 1280x720 16:9 on-device (fast and universally supported on phones & emulators)
        val width = 1280
        val height = 720
        val bitrate = 3_200_000

        // 1. Synthesize real voiceover + ducked cinematic music + SFX
        val audioTrack = AudioSynthesizer.synthesizeProjectAudio(
            context = context,
            scenes = scenesToRender,
            language = project.language,
            voiceGender = project.voiceGender,
            fps = FPS,
            onProgress = { p, msg -> onProgress(p * 0.30f, msg) },
        )
        coroutineContext.ensureActive()

        val outputDir = File(context.filesDir, "rendered_videos").apply { mkdirs() }
        val safeSlug = project.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(24)
            .ifBlank { "viral_video" }
        val outputFile = File(outputDir, "${safeSlug}_${project.id}_${System.currentTimeMillis()}.mp4")

        val subtitleTypeface = when (project.subtitleConfig.font) {
            SubtitleFontOption.DISPLAY -> ResourcesCompat.getFont(context, R.font.space_grotesk)
            SubtitleFontOption.CLEAN -> ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
            SubtitleFontOption.MONO -> ResourcesCompat.getFont(context, R.font.jetbrains_mono)
        } ?: Typeface.DEFAULT_BOLD
        val displayTypeface = ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD

        var videoEncoder: MediaCodec? = null
        var audioEncoder: MediaCodec? = null
        var inputSurface: Surface? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            val videoFormat = MediaFormat.createVideoFormat(MIME_VIDEO, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
                setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            videoEncoder = MediaCodec.createEncoderByType(MIME_VIDEO).apply {
                configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                inputSurface = createInputSurface()
                start()
            }

            val audioFormat = MediaFormat.createAudioFormat(MIME_AUDIO, audioTrack.sampleRate, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
            }
            audioEncoder = MediaCodec.createEncoderByType(MIME_AUDIO).apply {
                configure(audioFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var videoTrackIndex = -1
            var audioTrackIndex = -1
            val videoBufferInfo = MediaCodec.BufferInfo()
            val audioBufferInfo = MediaCodec.BufferInfo()

            val totalFrames = ((audioTrack.totalDurationSec * FPS).toInt()).coerceAtLeast(FPS * 2)
            val pcm = audioTrack.pcmSamples
            var pcmCursor = 0
            var audioEosQueued = false
            var videoDone = false
            var audioDone = false

            val painter = SceneFramePainter(
                width = width,
                height = height,
                projectTitle = project.title,
                style = project.visualStyle,
                subConfig = project.subtitleConfig,
                subtitleTypeface = subtitleTypeface,
                displayTypeface = displayTypeface,
                segments = audioTrack.segments,
                sampleRate = audioTrack.sampleRate,
                totalDurationSec = audioTrack.totalDurationSec,
            )

            fun tryStartMuxer() {
                if (!muxerStarted && videoTrackIndex >= 0 && audioTrackIndex >= 0) {
                    muxer.start()
                    muxerStarted = true
                }
            }

            fun drainVideo(endOfStream: Boolean = false) {
                while (true) {
                    val outIdx = videoEncoder!!.dequeueOutputBuffer(videoBufferInfo, TIMEOUT_US)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (videoTrackIndex < 0) {
                                videoTrackIndex = muxer!!.addTrack(videoEncoder!!.outputFormat)
                                tryStartMuxer()
                            }
                        }
                        outIdx >= 0 -> {
                            val data = videoEncoder!!.getOutputBuffer(outIdx)
                            if (data != null && videoBufferInfo.size > 0 &&
                                (videoBufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                                muxerStarted
                            ) {
                                data.position(videoBufferInfo.offset)
                                data.limit(videoBufferInfo.offset + videoBufferInfo.size)
                                muxer!!.writeSampleData(videoTrackIndex, data, videoBufferInfo)
                            }
                            videoEncoder!!.releaseOutputBuffer(outIdx, false)
                            if ((videoBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                videoDone = true
                                break
                            }
                        }
                    }
                }
            }

            fun drainAudio(endOfStream: Boolean = false) {
                while (true) {
                    val outIdx = audioEncoder!!.dequeueOutputBuffer(audioBufferInfo, TIMEOUT_US)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (audioTrackIndex < 0) {
                                audioTrackIndex = muxer!!.addTrack(audioEncoder!!.outputFormat)
                                tryStartMuxer()
                            }
                        }
                        outIdx >= 0 -> {
                            val data = audioEncoder!!.getOutputBuffer(outIdx)
                            if (data != null && audioBufferInfo.size > 0 &&
                                (audioBufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                                muxerStarted
                            ) {
                                data.position(audioBufferInfo.offset)
                                data.limit(audioBufferInfo.offset + audioBufferInfo.size)
                                muxer!!.writeSampleData(audioTrackIndex, data, audioBufferInfo)
                            }
                            audioEncoder!!.releaseOutputBuffer(outIdx, false)
                            if ((audioBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                audioDone = true
                                break
                            }
                        }
                    }
                }
            }

            fun feedAudioUpTo(targetPtsUs: Long) {
                val chunkSamples = 1024
                while (!audioEosQueued) {
                    val currentAudioPtsUs = (pcmCursor.toLong() * 1_000_000L) / audioTrack.sampleRate
                    if (currentAudioPtsUs > targetPtsUs && muxerStarted) break
                    val inIdx = audioEncoder!!.dequeueInputBuffer(TIMEOUT_US)
                    if (inIdx < 0) break
                    val inputBuf: ByteBuffer = audioEncoder!!.getInputBuffer(inIdx) ?: break
                    inputBuf.clear()
                    if (pcmCursor >= pcm.size) {
                        audioEncoder!!.queueInputBuffer(
                            inIdx, 0, 0, currentAudioPtsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                        )
                        audioEosQueued = true
                        break
                    } else {
                        val count = min(chunkSamples, pcm.size - pcmCursor)
                        val byteCount = count * 2
                        for (i in 0 until count) {
                            val s = pcm[pcmCursor + i].toInt()
                            inputBuf.put((s and 0xFF).toByte())
                            inputBuf.put(((s shr 8) and 0xFF).toByte())
                        }
                        audioEncoder!!.queueInputBuffer(inIdx, 0, byteCount, currentAudioPtsUs, 0)
                        pcmCursor += count
                    }
                }
            }

            // Encode frame-by-frame with real Canvas animation & lockstep AAC audio
            for (frame in 0 until totalFrames) {
                coroutineContext.ensureActive()
                val ptsUs = (frame.toLong() * 1_000_000L) / FPS
                val rms = audioTrack.rmsEnvelope.getOrElse(frame) { 0.1f }

                val canvas: Canvas = inputSurface!!.lockCanvas(null)
                try {
                    painter.drawFrame(canvas, frame, ptsUs, rms)
                } finally {
                    inputSurface!!.unlockCanvasAndPost(canvas)
                }

                drainVideo(false)
                feedAudioUpTo(ptsUs + 120_000L)
                drainAudio(false)

                if (frame % 8 == 0 || frame == totalFrames - 1) {
                    val pct = 0.30f + (frame.toFloat() / totalFrames.toFloat()) * 0.68f
                    val seg = painter.findSegmentAt(ptsUs)
                    val sceneLabel = seg?.scene?.sceneNumber ?: 1
                    onProgress(
                        pct,
                        "Encoding MP4 • Scene $sceneLabel/${scenesToRender.size} • Frame ${frame + 1}/$totalFrames",
                    )
                }
            }

            // Finalize audio & video EOS cleanly
            while (!audioEosQueued) {
                coroutineContext.ensureActive()
                feedAudioUpTo(Long.MAX_VALUE)
                drainAudio(false)
            }
            videoEncoder!!.signalEndOfInputStream()

            var safety = 0
            while ((!videoDone || !audioDone) && safety < 250) {
                if (!videoDone) drainVideo(true)
                if (!audioDone) drainAudio(true)
                safety++
            }

            onProgress(1f, "MP4 ready (${outputFile.length() / 1024} KB)")
            RenderedVideoResult(
                file = outputFile,
                width = width,
                height = height,
                durationSec = audioTrack.totalDurationSec.toInt().coerceAtLeast(1),
                sizeBytes = outputFile.length(),
                sceneCount = scenesToRender.size,
                usedTtsAudio = audioTrack.segments.any { it.usedTtsAudio },
            )
        } catch (e: CancellationException) {
            outputFile.delete()
            throw e
        } catch (e: Exception) {
            outputFile.delete()
            throw e
        } finally {
            runCatching { videoEncoder?.stop() }
            runCatching { videoEncoder?.release() }
            runCatching { audioEncoder?.stop() }
            runCatching { audioEncoder?.release() }
            runCatching { inputSurface?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }
    }
}

private class SceneFramePainter(
    private val width: Int,
    private val height: Int,
    private val projectTitle: String,
    private val style: VisualStyle,
    private val subConfig: com.example.data.model.SubtitleStyleConfig,
    private val subtitleTypeface: Typeface,
    private val displayTypeface: Typeface,
    private val segments: List<SceneAudioSegment>,
    private val sampleRate: Int,
    private val totalDurationSec: Double,
) {
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 22f
        typeface = Typeface.create(displayTypeface, Typeface.BOLD)
    }
    private val metaTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(205, 173, 179, 204)
        textSize = 20f
        typeface = Typeface.create(subtitleTypeface, Typeface.NORMAL)
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 44f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(displayTypeface, Typeface.BOLD)
    }
    private val actPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(167, 139, 250)
        textSize = 20f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(displayTypeface, Typeface.BOLD)
        letterSpacing = 0.14f
    }
    private val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = (subConfig.fontSizeSp * 2.05f).coerceIn(26f, 44f)
        typeface = Typeface.create(subtitleTypeface, Typeface.BOLD)
        color = android.graphics.Color.argb(
            255,
            (subConfig.colorPreset.color.red * 255).toInt(),
            (subConfig.colorPreset.color.green * 255).toInt(),
            (subConfig.colorPreset.color.blue * 255).toInt(),
        )
        setShadowLayer(8f, 0f, 3f, Color.argb(220, 0, 0, 0))
    }

    private var cachedSceneId = -1L
    private var cachedLayout: StaticLayout? = null

    fun findSegmentAt(ptsUs: Long): SceneAudioSegment? {
        val samplePos = (ptsUs * sampleRate) / 1_000_000L
        return segments.firstOrNull { samplePos >= it.startSample && samplePos < it.startSample + it.sampleCount }
            ?: segments.lastOrNull()
    }

    fun drawFrame(canvas: Canvas, frameIndex: Int, ptsUs: Long, rms: Float) {
        val segment = findSegmentAt(ptsUs) ?: return
        val scene = segment.scene
        val timeSec = ptsUs / 1_000_000.0
        val segStartSec = segment.startSample.toDouble() / sampleRate
        val segDurSec = (segment.sampleCount.toDouble() / sampleRate).coerceAtLeast(1.0)
        val localTime = (timeSec - segStartSec).coerceAtLeast(0.0)
        val localProgress = (localTime / segDurSec).toFloat().coerceIn(0f, 1f)

        val accentInt = scene.accentHueHex.toInt()
        val accentR = Color.red(accentInt)
        val accentG = Color.green(accentInt)
        val accentB = Color.blue(accentInt)

        // 1. Animated Obsidian Gradient Backdrop (subtle camera drift)
        val panX = width * (0.25f + 0.50f * sin(timeSec * 0.28 + scene.sceneNumber).toFloat() * 0.5f)
        val panY = height * (0.35f + 0.22f * cos(timeSec * 0.22 + scene.sceneNumber).toFloat())
        bgPaint.shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(
                Color.rgb(9, 10, 20),
                Color.rgb(15 + accentR / 10, 17 + accentG / 10, 34 + accentB / 8),
                Color.rgb(9, 10, 20),
            ),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 2. Volumetric Anamorphic Radial Glow
        val glowRadius = width * (0.48f + rms * 0.12f)
        glowPaint.shader = RadialGradient(
            panX, panY, glowRadius,
            intArrayOf(
                Color.argb(120, accentR, accentG, accentB),
                Color.argb(45, 59, 130, 246),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), glowPaint)

        // 3. Cinema Aperture Rings (subtle parallax)
        strokePaint.color = Color.argb(38, accentR, accentG, accentB)
        canvas.drawCircle(width * 0.5f, height * 0.44f, 190f + localProgress * 45f, strokePaint)
        strokePaint.color = Color.argb(28, 96, 165, 250)
        canvas.drawCircle(width * 0.5f, height * 0.44f, 280f - localProgress * 28f, strokePaint)

        // 4. Floating Bokeh Light Particles
        for (p in 0 until 18) {
            val phase = p * 1.7 + scene.sceneNumber * 0.9
            val px = ((p * 113 + timeSec * (24 + (p % 4) * 9)) % (width + 120)).toFloat() - 60f
            val py = (height * (0.15 + ((p * 37) % 70) / 100.0) + sin(timeSec * 0.8 + phase) * 26.0).toFloat()
            val radius = (10f + (p % 5) * 9f) * (0.9f + rms * 0.25f)
            orbPaint.color = if (p % 2 == 0) {
                Color.argb(26, 139, 92, 246)
            } else {
                Color.argb(22, 59, 130, 246)
            }
            canvas.drawCircle(px, py, radius, orbPaint)
        }

        // 5. Horizontal Anamorphic Flare Streak
        val flareY = height * 0.43f + sin(timeSec * 0.35).toFloat() * 14f
        glowPaint.shader = LinearGradient(
            0f, flareY, width.toFloat(), flareY,
            intArrayOf(
                Color.TRANSPARENT,
                Color.argb((45 + rms * 50).toInt(), accentR, accentG, accentB),
                Color.argb((75 + rms * 65).toInt(), 210, 225, 255),
                Color.argb((40 + rms * 45).toInt(), 59, 130, 246),
                Color.TRANSPARENT,
            ),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, flareY - 3f, width.toFloat(), flareY + 3f, glowPaint)

        // 6. Real Audio-Reactive Waveform Bars
        val barCount = 32
        val barWidth = 10f
        val barGap = 10f
        val totalW = barCount * (barWidth + barGap) - barGap
        val startX = (width - totalW) * 0.5f
        val waveY = height * 0.57f
        for (b in 0 until barCount) {
            val bell = sin(PI * (b.toDouble() / (barCount - 1))).toFloat()
            val osc = (0.45f + 0.55f * sin(timeSec * 9.0 + b * 0.65).toFloat())
            val h = (8f + (rms * 78f + 16f) * bell * osc).coerceAtLeast(6f)
            barPaint.color = if (b < barCount / 2) {
                Color.argb(200, 139, 92, 246)
            } else {
                Color.argb(200, 59, 130, 246)
            }
            val x = startX + b * (barWidth + barGap)
            canvas.drawRoundRect(RectF(x, waveY - h * 0.5f, x + barWidth, waveY + h * 0.5f), 5f, 5f, barPaint)
        }

        // 7. Center Act & Scene Title
        val titleAlpha = ((localTime / 0.5).coerceIn(0.0, 1.0) * 255).toInt()
        actPaint.alpha = titleAlpha
        titlePaint.alpha = titleAlpha
        canvas.drawText(scene.actLabel, width * 0.5f, height * 0.34f, actPaint)
        canvas.drawText(
            scene.title.take(36),
            width * 0.5f,
            height * 0.43f,
            titlePaint,
        )

        // 8. Top HUD Chrome (Viral AI Studio + Timecode)
        boxPaint.color = Color.argb(140, 15, 17, 32)
        canvas.drawRoundRect(RectF(36f, 28f, 340f, 72f), 22f, 22f, boxPaint)
        badgeTextPaint.color = Color.rgb(196, 181, 253)
        canvas.drawText("VIRAL AI STUDIO  •  ${style.label.uppercase()}", 56f, 57f, badgeTextPaint)

        val tc = "${SrtExporter.formatShortTimecode(timeSec.toInt())} / ${SrtExporter.formatShortTimecode(totalDurationSec.toInt())}"
        canvas.drawRoundRect(RectF(width - 250f, 28f, width - 36f, 72f), 22f, 22f, boxPaint)
        canvas.drawText(tc, width - 220f, 57f, metaTextPaint)

        // Bottom thin progress bar
        boxPaint.color = Color.argb(70, 255, 255, 255)
        canvas.drawRect(0f, height - 6f, width.toFloat(), height.toFloat(), boxPaint)
        barPaint.color = Color.rgb(139, 92, 246)
        val overallProgress = (timeSec / totalDurationSec).toFloat().coerceIn(0f, 1f)
        canvas.drawRect(0f, height - 6f, width * overallProgress, height.toFloat(), barPaint)

        // 9. Burned-In Hindi / Telugu / English Subtitle using StaticLayout
        val layout = getSubtitleLayout(scene)
        val subTopY = when (subConfig.position) {
            SubtitlePosition.CENTER -> (height - layout.height) * 0.5f
            SubtitlePosition.LOWER_THIRD -> height - layout.height - 132f
            SubtitlePosition.BOTTOM -> height - layout.height - 46f
        }
        val subLeftX = (width - layout.width) * 0.5f
        if (subConfig.showBackgroundBox) {
            val padX = 28f
            val padY = 16f
            boxPaint.color = Color.argb(196, 8, 9, 18)
            canvas.drawRoundRect(
                RectF(
                    subLeftX - padX,
                    subTopY - padY,
                    subLeftX + layout.width + padX,
                    subTopY + layout.height + padY,
                ),
                18f, 18f, boxPaint,
            )
        }
        canvas.save()
        canvas.translate(subLeftX, subTopY)
        layout.draw(canvas)
        canvas.restore()

        // 10. Smooth Scene Cross-Fade Transition
        val fadeAlpha = when {
            localTime < 0.35 -> ((1.0 - localTime / 0.35) * 255).toInt()
            localTime > segDurSec - 0.35 -> (((localTime - (segDurSec - 0.35)) / 0.35) * 255).toInt()
            else -> 0
        }.coerceIn(0, 255)
        if (fadeAlpha > 0) {
            boxPaint.color = Color.argb(fadeAlpha, 9, 10, 20)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), boxPaint)
        }
    }

    private fun getSubtitleLayout(scene: SceneEntity): StaticLayout {
        if (cachedSceneId == scene.id && cachedLayout != null) return cachedLayout!!
        val maxWidth = (width * 0.80f).toInt()
        val text = scene.narrationText.trim()
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, subtitlePaint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(6f, 1.05f)
            .setIncludePad(false)
            .build()
        cachedSceneId = scene.id
        cachedLayout = layout
        return layout
    }
}

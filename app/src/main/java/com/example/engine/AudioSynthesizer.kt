package com.example.engine

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.local.SceneEntity
import com.example.data.model.MusicMood
import com.example.data.model.SfxType
import com.example.data.model.VideoLanguage
import com.example.data.model.VoiceGender
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

data class SceneAudioSegment(
    val scene: SceneEntity,
    val startSample: Int,
    val sampleCount: Int,
    val usedTtsAudio: Boolean,
)

data class MixedAudioTrack(
    val pcmSamples: ShortArray,
    val sampleRate: Int,
    val segments: List<SceneAudioSegment>,
    val rmsEnvelope: FloatArray, // per video frame normalized 0f..1f
) {
    val totalDurationSec: Double
        get() = pcmSamples.size.toDouble() / sampleRate.toDouble()

    val totalDurationUs: Long
        get() = (totalDurationSec * 1_000_000.0).toLong()
}

/**
 * Synthesizes real on-device TTS narration WAVs per scene, mixes them with
 * procedural cinematic background music (ducked -18dB under speech) and SFX.
 */
object AudioSynthesizer {
    const val SAMPLE_RATE = 44_100
    private const val TAG = "AudioSynthesizer"

    suspend fun synthesizeProjectAudio(
        context: Context,
        scenes: List<SceneEntity>,
        language: VideoLanguage,
        voiceGender: VoiceGender,
        fps: Int,
        onProgress: (Float, String) -> Unit,
    ): MixedAudioTrack {
        val ttsCacheDir = File(context.cacheDir, "tts_cache").apply { mkdirs() }
        val tts = createTtsSession(context)

        val sceneBuffers = mutableListOf<Triple<SceneEntity, ShortArray, Boolean>>()
        try {
            scenes.forEachIndexed { idx, scene ->
                val progress = (idx.toFloat() / scenes.size.coerceAtLeast(1)) * 0.8f
                onProgress(progress, "Synthesizing ${language.displayName} voiceover (${idx + 1}/${scenes.size})")

                val wavFile = File(ttsCacheDir, "scene_${scene.sceneNumber}_${System.nanoTime()}.wav")
                val synthesized = if (tts != null) {
                    synthesizeToWav(
                        tts = tts,
                        text = scene.narrationText,
                        language = language,
                        voiceGender = voiceGender,
                        outFile = wavFile,
                        utteranceId = "render_${scene.sceneNumber}_${System.nanoTime()}",
                    )
                } else {
                    false
                }

                val voicePcm = if (synthesized && wavFile.exists() && wavFile.length() > 44) {
                    readWavToMono44100(wavFile)
                } else {
                    null
                }
                wavFile.delete()

                val minSamples = (scene.durationSec.coerceIn(4, 12) * SAMPLE_RATE)
                val targetSamples = if (voicePcm != null && voicePcm.isNotEmpty()) {
                    // Add 0.45s intro breathing room + 0.55s outro pad
                    val padded = voicePcm.size + SAMPLE_RATE
                    maxOf(padded, 4 * SAMPLE_RATE)
                } else {
                    minSamples
                }

                val mixedScene = mixSceneAudio(
                    voicePcm = voicePcm,
                    targetSamples = targetSamples,
                    mood = scene.musicMood,
                    sfx = scene.sfxType,
                    sceneSeed = scene.sceneNumber,
                )
                sceneBuffers.add(Triple(scene, mixedScene, voicePcm != null && voicePcm.isNotEmpty()))
            }
        } finally {
            tts?.stop()
            tts?.shutdown()
        }

        onProgress(0.9f, "Mixing master stereo-grade soundtrack...")
        val totalSamples = sceneBuffers.sumOf { it.second.size }.coerceAtLeast(SAMPLE_RATE)
        val master = ShortArray(totalSamples)
        val segments = mutableListOf<SceneAudioSegment>()
        var cursor = 0
        sceneBuffers.forEach { (scene, buffer, usedTts) ->
            buffer.copyInto(master, destinationOffset = cursor)
            segments.add(
                SceneAudioSegment(
                    scene = scene,
                    startSample = cursor,
                    sampleCount = buffer.size,
                    usedTtsAudio = usedTts,
                )
            )
            cursor += buffer.size
        }

        val samplesPerFrame = (SAMPLE_RATE / fps.coerceAtLeast(1)).coerceAtLeast(1)
        val frameCount = ((totalSamples + samplesPerFrame - 1) / samplesPerFrame).coerceAtLeast(1)
        val rms = FloatArray(frameCount)
        for (f in 0 until frameCount) {
            val start = f * samplesPerFrame
            val end = min(totalSamples, start + samplesPerFrame)
            var sumSq = 0.0
            var count = 0
            var i = start
            while (i < end) {
                val norm = master[i] / 32768.0
                sumSq += norm * norm
                count++
                i += 4
            }
            val valRms = if (count > 0) kotlin.math.sqrt(sumSq / count).toFloat() else 0f
            rms[f] = (valRms * 3.8f).coerceIn(0f, 1f)
        }

        onProgress(1f, "Audio track mixed (${String.format(Locale.US, "%.1f", totalSamples.toDouble() / SAMPLE_RATE)}s)")
        return MixedAudioTrack(
            pcmSamples = master,
            sampleRate = SAMPLE_RATE,
            segments = segments,
            rmsEnvelope = rms,
        )
    }

    private fun mixSceneAudio(
        voicePcm: ShortArray?,
        targetSamples: Int,
        mood: MusicMood,
        sfx: SfxType,
        sceneSeed: Int,
    ): ShortArray {
        val out = ShortArray(targetSamples)
        val random = Random(sceneSeed * 9973)
        val voiceOffset = (0.35 * SAMPLE_RATE).toInt()
        val hasVoice = voicePcm != null && voicePcm.isNotEmpty()
        // Duck BGM smoothly beneath dialogue (-18dB ≈ 0.13)
        val bgmGain = if (hasVoice) 0.14 else 0.30
        val fadeSamples = (0.28 * SAMPLE_RATE).toInt().coerceAtMost(targetSamples / 4)

        val rootFreq = when (mood) {
            MusicMood.CINEMATIC -> 110.0 // A2
            MusicMood.SUSPENSE -> 73.42  // D2
            MusicMood.COMEDY -> 261.63   // C4
            MusicMood.AMBIENT -> 130.81  // C3
        }
        val fifthFreq = rootFreq * 1.498
        val minorThirdFreq = rootFreq * 1.189

        for (i in 0 until targetSamples) {
            val t = i.toDouble() / SAMPLE_RATE

            // 1. Procedural Background Music Pad
            val musicSample = when (mood) {
                MusicMood.CINEMATIC -> {
                    val lfo = 0.72 + 0.28 * sin(2.0 * PI * 0.22 * t)
                    (sin(2.0 * PI * rootFreq * t) * 0.45 +
                        sin(2.0 * PI * fifthFreq * t) * 0.30 +
                        sin(2.0 * PI * rootFreq * 2.0 * t) * 0.18 +
                        sin(2.0 * PI * minorThirdFreq * t) * 0.14) * lfo
                }
                MusicMood.SUSPENSE -> {
                    val pulse = 0.55 + 0.45 * sin(2.0 * PI * 0.9 * t)
                    val rumble = sin(2.0 * PI * rootFreq * t) * 0.55 +
                        sin(2.0 * PI * (rootFreq * 1.06) * t) * 0.35
                    rumble * pulse
                }
                MusicMood.COMEDY -> {
                    val beat = (t * 2.8) % 1.0
                    val env = exp(-beat * 6.0)
                    val step = (t * 2.8).toInt() % 4
                    val note = when (step) {
                        0 -> rootFreq
                        1 -> rootFreq * 1.25
                        2 -> rootFreq * 1.5
                        else -> rootFreq * 1.25
                    }
                    sin(2.0 * PI * note * t) * env * 0.65
                }
                MusicMood.AMBIENT -> {
                    val breath = 0.65 + 0.35 * sin(2.0 * PI * 0.15 * t)
                    (sin(2.0 * PI * rootFreq * t) * 0.4 +
                        sin(2.0 * PI * fifthFreq * t) * 0.35 +
                        sin(2.0 * PI * (rootFreq * 2.01) * t) * 0.18) * breath
                }
            }

            // 2. Opening Transition SFX Cue
            val sfxSample = when (sfx) {
                SfxType.BOOM, SfxType.ROAR -> {
                    if (t < 1.1) {
                        val freq = 95.0 * exp(-t * 2.4) + 32.0
                        sin(2.0 * PI * freq * t) * exp(-t * 2.6) * 0.38
                    } else 0.0
                }
                SfxType.WHOOSH -> {
                    if (t < 0.75) {
                        val env = sin(PI * (t / 0.75))
                        (random.nextDouble(-1.0, 1.0) * 0.12 * env) +
                            sin(2.0 * PI * (180.0 + 420.0 * t) * t) * 0.08 * env
                    } else 0.0
                }
                SfxType.CLICK -> {
                    val tick = t % 1.0
                    if (tick < 0.03) sin(2.0 * PI * 980.0 * tick) * exp(-tick * 95.0) * 0.12 else 0.0
                }
                SfxType.RAIN_WIND, SfxType.CROWD -> {
                    random.nextDouble(-1.0, 1.0) * 0.025
                }
            }

            // Smooth fade-in / fade-out envelope at scene borders
            val edgeEnv = when {
                i < fadeSamples -> i.toDouble() / fadeSamples
                i > targetSamples - fadeSamples -> (targetSamples - i).toDouble() / fadeSamples
                else -> 1.0
            }.coerceIn(0.0, 1.0)

            var sample = (musicSample * bgmGain + sfxSample) * edgeEnv

            // 3. Mix Real TTS Narration
            if (hasVoice && i >= voiceOffset && (i - voiceOffset) < voicePcm!!.size) {
                val voiceNorm = voicePcm[i - voiceOffset] / 32768.0
                sample += voiceNorm * 0.92
            }

            val clamped = (sample * 32767.0).toInt().coerceIn(-32767, 32767)
            out[i] = clamped.toShort()
        }
        return out
    }

    private suspend fun createTtsSession(context: Context): TextToSpeech? =
        withTimeoutOrNull(4_500L) {
            suspendCancellableCoroutine { cont ->
                var engineRef: TextToSpeech? = null
                val listener = TextToSpeech.OnInitListener { status ->
                    if (cont.isActive) {
                        if (status == TextToSpeech.SUCCESS) {
                            cont.resume(engineRef)
                        } else {
                            engineRef?.shutdown()
                            cont.resume(null)
                        }
                    }
                }
                engineRef = try {
                    TextToSpeech(context.applicationContext, listener)
                } catch (e: Exception) {
                    Log.w(TAG, "TTS unavailable for offline synthesis", e)
                    if (cont.isActive) cont.resume(null)
                    null
                }
                cont.invokeOnCancellation {
                    engineRef?.shutdown()
                }
            }
        }

    private suspend fun synthesizeToWav(
        tts: TextToSpeech,
        text: String,
        language: VideoLanguage,
        voiceGender: VoiceGender,
        outFile: File,
        utteranceId: String,
    ): Boolean = withTimeoutOrNull(9_000L) {
        suspendCancellableCoroutine { cont ->
            val res = tts.setLanguage(language.locale)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setLanguage(Locale.US)
            }
            tts.setPitch(voiceGender.pitch)
            tts.setSpeechRate(voiceGender.speechRate)

            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) = Unit
                override fun onDone(id: String?) {
                    if (id == utteranceId && cont.isActive) cont.resume(true)
                }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId && cont.isActive) cont.resume(false)
                }
            })

            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            }
            val result = tts.synthesizeToFile(text, params, outFile, utteranceId)
            if (result != TextToSpeech.SUCCESS && cont.isActive) {
                cont.resume(false)
            }
        }
    } ?: false

    private fun readWavToMono44100(wavFile: File): ShortArray? {
        return try {
            val bytes = wavFile.readBytes()
            if (bytes.size < 44) return null
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            if (bytes[0].toInt().toChar() != 'R' || bytes[1].toInt().toChar() != 'I') return null

            var channels = 1
            var srcRate = SAMPLE_RATE
            var bitsPerSample = 16
            var dataOffset = -1
            var dataSize = 0
            var pos = 12
            while (pos + 8 <= bytes.size) {
                val id = String(bytes, pos, 4, Charsets.US_ASCII)
                val size = bb.getInt(pos + 4)
                if (id == "fmt " && pos + 24 <= bytes.size) {
                    channels = bb.getShort(pos + 10).toInt().coerceAtLeast(1)
                    srcRate = bb.getInt(pos + 12).coerceAtLeast(8_000)
                    bitsPerSample = bb.getShort(pos + 22).toInt().coerceAtLeast(8)
                } else if (id == "data") {
                    dataOffset = pos + 8
                    dataSize = size.coerceAtMost(bytes.size - dataOffset)
                    break
                }
                pos += 8 + size + (size and 1)
            }
            if (dataOffset < 0 || dataSize <= 0 || bitsPerSample != 16) return null

            val frameCount = dataSize / (2 * channels)
            val monoSrc = ShortArray(frameCount)
            for (i in 0 until frameCount) {
                var sum = 0
                for (c in 0 until channels) {
                    sum += bb.getShort(dataOffset + (i * channels + c) * 2).toInt()
                }
                monoSrc[i] = (sum / channels).toShort()
            }

            if (srcRate == SAMPLE_RATE) return monoSrc
            val ratio = srcRate.toDouble() / SAMPLE_RATE.toDouble()
            val outLen = (frameCount / ratio).toInt().coerceAtLeast(1)
            ShortArray(outLen) { idx ->
                val srcPos = idx * ratio
                val lo = srcPos.toInt().coerceIn(0, monoSrc.lastIndex)
                val hi = (lo + 1).coerceIn(0, monoSrc.lastIndex)
                val frac = srcPos - lo
                ((monoSrc[lo] * (1.0 - frac)) + (monoSrc[hi] * frac)).toInt().toShort()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse TTS WAV", e)
            null
        }
    }
}

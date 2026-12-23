package com.example.engine

import com.example.data.local.SceneEntity
import com.example.data.local.VideoProjectWithScenes
import java.util.Locale

object SrtExporter {

    fun formatSrtTimestamp(totalSeconds: Int): String {
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d:%02d,000", hours, minutes, seconds)
    }

    fun formatShortTimecode(totalSeconds: Int): String {
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun buildSrtContent(scenes: List<SceneEntity>): String {
        val sorted = scenes.sortedBy { it.sceneNumber }
        return buildString {
            sorted.forEachIndexed { idx, scene ->
                val start = formatSrtTimestamp(scene.startTimeSec)
                val end = formatSrtTimestamp(scene.startTimeSec + scene.durationSec)
                appendLine(idx + 1)
                appendLine("$start --> $end")
                appendLine(scene.narrationText.trim())
                appendLine()
            }
        }.trimEnd()
    }

    fun buildFfmpegCommand(projectWithScenes: VideoProjectWithScenes): String {
        val project = projectWithScenes.project
        val res = project.resolution
        val slug = project.title.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(28)
            .ifBlank { "viral_video" }
        val fontSize = project.subtitleFontSizeSp.toInt().coerceIn(12, 32)
        val marginV = when (project.subtitleConfig.position.name) {
            "CENTER" -> 220
            "LOWER_THIRD" -> 110
            else -> 42
        }

        return """
            ffmpeg -y \
              -f concat -safe 0 -i clips_manifest.txt \
              -i voiceover_master_${project.language.code}.wav \
              -i bgm_ducked_${project.visualStyle.name.lowercase(Locale.US)}.wav \
              -filter_complex "[0:v]scale=${res.width}:${res.height}:force_original_aspect_ratio=decrease,pad=${res.width}:${res.height}:(ow-iw)/2:(oh-ih)/2,subtitles=captions.srt:force_style='FontSize=$fontSize,MarginV=$marginV'[vout];[2:a]volume=-18dB[bgm];[1:a][bgm]amix=inputs=2:duration=first:dropout_transition=2[aout]" \
              -map "[vout]" -map "[aout]" \
              -c:v libx264 -preset medium -crf 18 -b:v ${res.bitrateMbps}M -pix_fmt yuv420p \
              -c:a aac -b:a 192k -ar 48000 \
              -movflags +faststart \
              "${slug}_${res.height}p.mp4"
        """.trimIndent()
    }

    fun buildProductionJson(projectWithScenes: VideoProjectWithScenes): String {
        val p = projectWithScenes.project
        val sorted = projectWithScenes.sortedScenes
        val sb = StringBuilder()
        sb.appendLine("{")
        sb.appendLine("  \"project\": {")
        sb.appendLine("    \"title\": ${jsonQuote(p.title)},")
        sb.appendLine("    \"language\": ${jsonQuote(p.language.code)},")
        sb.appendLine("    \"durationMinutes\": ${p.duration.minutes},")
        sb.appendLine("    \"resolution\": \"${p.resolution.width}x${p.resolution.height}\",")
        sb.appendLine("    \"aspectRatio\": \"16:9\",")
        sb.appendLine("    \"visualStyle\": ${jsonQuote(p.visualStyle.label)},")
        sb.appendLine("    \"voiceGender\": ${jsonQuote(p.voiceGender.label)},")
        sb.appendLine("    \"sampleBlueprintOnly\": ${p.isSampleOutput},")
        sb.appendLine("    \"mp4Rendered\": false,")
        sb.appendLine("    \"estimatedCostUsd\": ${String.format(Locale.US, "%.2f", p.estimatedCostUsd)}")
        sb.appendLine("  },")
        sb.appendLine("  \"scenes\": [")
        sorted.forEachIndexed { idx, s ->
            sb.appendLine("    {")
            sb.appendLine("      \"sceneNumber\": ${s.sceneNumber},")
            sb.appendLine("      \"act\": ${jsonQuote(s.actLabel)},")
            sb.appendLine("      \"startSec\": ${s.startTimeSec},")
            sb.appendLine("      \"durationSec\": ${s.durationSec},")
            sb.appendLine("      \"mode\": ${jsonQuote(s.generationMode.label)},")
            sb.appendLine("      \"character\": ${jsonQuote(s.characterName)},")
            sb.appendLine("      \"narration\": ${jsonQuote(s.narrationText)},")
            sb.appendLine("      \"veoPrompt\": ${jsonQuote(s.veoPrompt)},")
            sb.appendLine("      \"camera\": ${jsonQuote(s.cameraDirection)},")
            sb.appendLine("      \"transition\": ${jsonQuote(s.transitionType)},")
            sb.appendLine("      \"musicMood\": ${jsonQuote(s.musicMood.label)},")
            sb.appendLine("      \"musicDuckingDb\": ${s.musicDuckingDb},")
            sb.appendLine("      \"sfx\": ${jsonQuote(s.sfxType.label)},")
            sb.appendLine("      \"environmentAudio\": ${jsonQuote(s.environmentAudio)}")
            sb.append(if (idx == sorted.lastIndex) "    }\n" else "    },\n")
        }
        sb.appendLine("  ]")
        sb.appendLine("}")
        return sb.toString()
    }

    private fun jsonQuote(value: String): String {
        val escaped = value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "")
        return "\"$escaped\""
    }
}

package com.example.engine

import com.example.data.model.CostBreakdown
import com.example.data.model.VideoDuration
import com.example.data.model.VideoResolution

/**
 * Transparent provider cost estimate based on typical per-clip cloud generation rates.
 * Actual billing depends on the connected Gemini, Veo, and TTS provider accounts.
 */
object CostEstimator {
    // Representative planning assumptions (USD)
    private const val GEMINI_SCRIPT_PER_MIN = 0.025
    private const val VEO_CLIP_BASE_720P = 0.35 // per 8s clip baseline estimate
    private const val TTS_PER_MIN = 0.04
    private const val STORAGE_RENDER_PER_MIN = 0.03

    fun estimate(duration: VideoDuration, resolution: VideoResolution): CostBreakdown {
        val scenes = duration.estimatedClipCount
        val minutes = duration.minutes.toDouble()
        return CostBreakdown(
            totalScenes = scenes,
            totalDurationSec = duration.targetSeconds,
            geminiScriptCostUsd = GEMINI_SCRIPT_PER_MIN * minutes,
            veoVideoCostUsd = scenes * VEO_CLIP_BASE_720P * resolution.veoCostMultiplier,
            ttsVoiceoverCostUsd = TTS_PER_MIN * minutes,
            storageAndRenderCostUsd = STORAGE_RENDER_PER_MIN * minutes,
        )
    }

    fun formatUsd(amount: Double): String = String.format(java.util.Locale.US, "$%.2f", amount)
}

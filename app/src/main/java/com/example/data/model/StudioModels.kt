package com.example.data.model

import androidx.compose.ui.graphics.Color
import java.util.Locale

enum class VideoLanguage(
    val displayName: String,
    val nativeLabel: String,
    val code: String,
    val locale: Locale,
) {
    HINDI("Hindi", "हिन्दी", "hi-IN", Locale.forLanguageTag("hi-IN")),
    ENGLISH("English", "English", "en-US", Locale.US),
    TELUGU("Telugu", "తెలుగు", "te-IN", Locale.forLanguageTag("te-IN")),
}

enum class VideoDuration(
    val minutes: Int,
    val label: String,
    val targetSeconds: Int,
    val clipDurationSec: Int = 8,
) {
    FIVE_MIN(5, "5 min", 300, 8),
    EIGHT_MIN(8, "8 min", 480, 8),
    TEN_MIN(10, "10 min", 600, 8);

    val estimatedClipCount: Int
        get() = (targetSeconds + clipDurationSec - 1) / clipDurationSec
}

enum class VideoResolution(
    val label: String,
    val width: Int,
    val height: Int,
    val bitrateMbps: Int,
    val veoCostMultiplier: Double,
) {
    HD_720("720p HD", 1280, 720, 6, 1.0),
    FULL_HD_1080("1080p Full HD", 1920, 1080, 12, 1.35),
}

enum class VisualStyle(
    val label: String,
    val promptSuffix: String,
    val description: String,
) {
    CINEMATIC(
        label = "Cinematic",
        promptSuffix = "photorealistic anamorphic cinema, 35mm film grain, volumetric lighting, shallow depth of field, ultra-detailed",
        description = "Realistic blockbuster visuals",
    ),
    DOCUMENTARY(
        label = "Documentary",
        promptSuffix = "National Geographic documentary cinematography, natural lighting, steady gimbal tracking, authentic textures",
        description = "Crisp educational realism",
    ),
    COMEDY(
        label = "Comedy",
        promptSuffix = "vibrant high-energy cinema lighting, expressive framing, crisp punchy colors, dynamic whip-pan motion",
        description = "Bright, punchy pacing",
    ),
    MYSTERY(
        label = "Mystery",
        promptSuffix = "moody neo-noir chiaroscuro lighting, drifting fog, suspenseful slow dolly-in, cool cyan and amber shadows",
        description = "Suspenseful dark tones",
    ),
    ANIMATION(
        label = "Animation",
        promptSuffix = "high-end stylized 3D animated film, rich subsurface scattering, expressive characters, painterly atmosphere",
        description = "Stylized 3D storytelling",
    ),
}

enum class VoiceGender(
    val label: String,
    val pitch: Float,
    val speechRate: Float,
    val ttsProfileHint: String,
) {
    MALE("Male Voice", 0.90f, 0.98f, "Deep studio baritone narrator"),
    FEMALE("Female Voice", 1.12f, 1.00f, "Clear expressive studio narrator"),
}

enum class SceneGenerationMode(val label: String) {
    TEXT_TO_VIDEO("Text-to-Video"),
    IMAGE_TO_VIDEO("Image-to-Video (Ref)"),
}

enum class SceneStatus(val label: String) {
    SCRIPT_DRAFT("Script Sample"),
    QUEUED_FOR_VEO("Veo Pending"),
    FAILED("Failed"),
    READY_FOR_RENDER("Clip Ready"),
}

enum class ProjectStatus(val label: String) {
    DRAFT_SAMPLE("Sample Blueprint"),
    PAUSED("Paused"),
    BACKEND_REQUIRED("Veo Backend Required"),
    RENDER_BLOCKED("MP4 Not Rendered"),
    RENDERED_LOCAL("MP4 Ready"),
}

enum class MusicMood(val label: String, val volumeDb: Int) {
    CINEMATIC("Cinematic Score", -18),
    SUSPENSE("Suspense Tension", -16),
    COMEDY("Upbeat Comedy", -17),
    AMBIENT("Atmospheric Bed", -20),
}

enum class SfxType(val label: String) {
    WHOOSH("Transition Whoosh"),
    BOOM("Sub Impact Boom"),
    RAIN_WIND("Ambient Wind"),
    CROWD("City Ambience"),
    ROAR("Deep Rumble"),
    CLICK("Tension Tick"),
}

enum class SubtitleFontOption(val label: String) {
    DISPLAY("Space Grotesk"),
    CLEAN("Plus Jakarta"),
    MONO("JetBrains Mono"),
}

enum class SubtitlePosition(val label: String) {
    BOTTOM("Bottom"),
    LOWER_THIRD("Lower-Third"),
    CENTER("Center"),
}

enum class SubtitleColorPreset(val label: String, val hex: Long) {
    PURE_WHITE("Pure White", 0xFFFFFFFF),
    CINEMA_YELLOW("Cinema Gold", 0xFFFDE047),
    ELECTRIC_VIOLET("Violet Glow", 0xFFC4B5FD),
    CYAN_ICE("Cyan Ice", 0xFF67E8F9);

    val color: Color get() = Color(hex)
}

data class SubtitleStyleConfig(
    val font: SubtitleFontOption = SubtitleFontOption.CLEAN,
    val fontSizeSp: Float = 16f,
    val colorPreset: SubtitleColorPreset = SubtitleColorPreset.CINEMA_YELLOW,
    val position: SubtitlePosition = SubtitlePosition.BOTTOM,
    val showBackgroundBox: Boolean = true,
)

data class CostBreakdown(
    val totalScenes: Int,
    val totalDurationSec: Int,
    val geminiScriptCostUsd: Double,
    val veoVideoCostUsd: Double,
    val ttsVoiceoverCostUsd: Double,
    val storageAndRenderCostUsd: Double,
) {
    val totalEstimatedUsd: Double
        get() = geminiScriptCostUsd + veoVideoCostUsd + ttsVoiceoverCostUsd + storageAndRenderCostUsd
}

data class StoryIdea(
    val title: String,
    val hook: String,
    val suggestedStyle: VisualStyle,
)

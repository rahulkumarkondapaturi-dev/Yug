package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.data.model.MusicMood
import com.example.data.model.ProjectStatus
import com.example.data.model.SceneGenerationMode
import com.example.data.model.SceneStatus
import com.example.data.model.SfxType
import com.example.data.model.SubtitleColorPreset
import com.example.data.model.SubtitleFontOption
import com.example.data.model.SubtitlePosition
import com.example.data.model.SubtitleStyleConfig
import com.example.data.model.VideoDuration
import com.example.data.model.VideoLanguage
import com.example.data.model.VideoResolution
import com.example.data.model.VisualStyle
import com.example.data.model.VoiceGender

@Entity(tableName = "video_projects")
data class VideoProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val topic: String,
    val hookOpening: String,
    val endingSummary: String,
    val languageName: String,
    val durationName: String,
    val resolutionName: String,
    val visualStyleName: String,
    val voiceGenderName: String,
    val statusName: String,
    val referenceGuide: String,
    val isSampleOutput: Boolean = true,
    val subtitleFontName: String = SubtitleFontOption.CLEAN.name,
    val subtitleFontSizeSp: Float = 16f,
    val subtitleColorName: String = SubtitleColorPreset.CINEMA_YELLOW.name,
    val subtitlePositionName: String = SubtitlePosition.BOTTOM.name,
    val subtitleShowBox: Boolean = true,
    val estimatedCostUsd: Double,
    val renderedVideoPath: String? = null,
    val renderedDurationSec: Int = 0,
    val renderedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val language: VideoLanguage
        get() = enumValues<VideoLanguage>().firstOrNull { it.name == languageName } ?: VideoLanguage.HINDI

    val duration: VideoDuration
        get() = enumValues<VideoDuration>().firstOrNull { it.name == durationName } ?: VideoDuration.TEN_MIN

    val resolution: VideoResolution
        get() = enumValues<VideoResolution>().firstOrNull { it.name == resolutionName } ?: VideoResolution.FULL_HD_1080

    val visualStyle: VisualStyle
        get() = enumValues<VisualStyle>().firstOrNull { it.name == visualStyleName } ?: VisualStyle.CINEMATIC

    val voiceGender: VoiceGender
        get() = enumValues<VoiceGender>().firstOrNull { it.name == voiceGenderName } ?: VoiceGender.MALE

    val status: ProjectStatus
        get() = enumValues<ProjectStatus>().firstOrNull { it.name == statusName } ?: ProjectStatus.BACKEND_REQUIRED

    val subtitleConfig: SubtitleStyleConfig
        get() = SubtitleStyleConfig(
            font = enumValues<SubtitleFontOption>().firstOrNull { it.name == subtitleFontName } ?: SubtitleFontOption.CLEAN,
            fontSizeSp = subtitleFontSizeSp,
            colorPreset = enumValues<SubtitleColorPreset>().firstOrNull { it.name == subtitleColorName } ?: SubtitleColorPreset.CINEMA_YELLOW,
            position = enumValues<SubtitlePosition>().firstOrNull { it.name == subtitlePositionName } ?: SubtitlePosition.BOTTOM,
            showBackgroundBox = subtitleShowBox,
        )
}

@Entity(
    tableName = "video_scenes",
    foreignKeys = [
        ForeignKey(
            entity = VideoProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("projectId")],
)
data class SceneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val sceneNumber: Int,
    val actLabel: String,
    val title: String,
    val startTimeSec: Int,
    val durationSec: Int,
    val narrationText: String,
    val characterName: String,
    val characterVoiceLabel: String,
    val veoPrompt: String,
    val cameraDirection: String,
    val transitionType: String,
    val generationModeName: String = SceneGenerationMode.TEXT_TO_VIDEO.name,
    val referenceAnchor: String,
    val musicMoodName: String = MusicMood.CINEMATIC.name,
    val sfxTypeName: String = SfxType.WHOOSH.name,
    val environmentAudio: String,
    val musicDuckingDb: Int = -18,
    val statusName: String = SceneStatus.SCRIPT_DRAFT.name,
    val retryCount: Int = 0,
    val accentHueHex: Long = 0xFF8B5CF6,
) {
    val generationMode: SceneGenerationMode
        get() = enumValues<SceneGenerationMode>().firstOrNull { it.name == generationModeName } ?: SceneGenerationMode.TEXT_TO_VIDEO

    val musicMood: MusicMood
        get() = enumValues<MusicMood>().firstOrNull { it.name == musicMoodName } ?: MusicMood.CINEMATIC

    val sfxType: SfxType
        get() = enumValues<SfxType>().firstOrNull { it.name == sfxTypeName } ?: SfxType.WHOOSH

    val status: SceneStatus
        get() = enumValues<SceneStatus>().firstOrNull { it.name == statusName } ?: SceneStatus.SCRIPT_DRAFT
}

data class VideoProjectWithScenes(
    @Embedded val project: VideoProjectEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "projectId",
    )
    val scenes: List<SceneEntity>,
) {
    val sortedScenes: List<SceneEntity>
        get() = scenes.sortedBy { it.sceneNumber }

    val totalDurationSec: Int
        get() = scenes.sumOf { it.durationSec }

    val draftedCount: Int
        get() = scenes.count { it.status == SceneStatus.SCRIPT_DRAFT || it.status == SceneStatus.READY_FOR_RENDER }

    val pendingVeoCount: Int
        get() = scenes.count { it.status == SceneStatus.QUEUED_FOR_VEO || it.status == SceneStatus.SCRIPT_DRAFT }

    val failedCount: Int
        get() = scenes.count { it.status == SceneStatus.FAILED }

    val completedVideoClipCount: Int
        get() = scenes.count { it.status == SceneStatus.READY_FOR_RENDER }
}

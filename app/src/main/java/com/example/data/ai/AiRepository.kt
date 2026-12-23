package com.example.data.ai

import com.example.data.local.SceneEntity
import com.example.data.local.VideoProjectEntity
import com.example.data.model.StoryIdea
import com.example.data.model.VideoDuration
import com.example.data.model.VideoLanguage
import com.example.data.model.VideoResolution
import com.example.data.model.VisualStyle
import com.example.data.model.VoiceGender

data class GeneratedBlueprintResult(
    val project: VideoProjectEntity,
    val scenes: List<SceneEntity>,
    val isLiveAi: Boolean,
    val providerNotice: String,
)

data class GenerationRequest(
    val topic: String,
    val language: VideoLanguage,
    val duration: VideoDuration,
    val resolution: VideoResolution,
    val visualStyle: VisualStyle,
    val voiceGender: VoiceGender,
)

interface AiRepository {
    val isLiveAiConfigured: Boolean
    val noticeMessage: String

    suspend fun suggestViralIdeas(language: VideoLanguage): List<StoryIdea>

    suspend fun generateFullBlueprint(request: GenerationRequest): GeneratedBlueprintResult

    suspend fun regenerateScene(
        project: VideoProjectEntity,
        existingScene: SceneEntity,
    ): SceneEntity
}

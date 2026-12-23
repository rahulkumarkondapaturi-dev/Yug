package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.ai.GenerationRequest
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.ProjectRepository
import com.example.data.local.SceneEntity
import com.example.data.local.StudioDatabase
import com.example.data.local.VideoProjectWithScenes
import com.example.data.model.ProjectStatus
import com.example.data.model.StoryIdea
import com.example.data.model.SubtitleStyleConfig
import com.example.data.model.VideoDuration
import com.example.data.model.VideoLanguage
import com.example.data.model.VideoResolution
import com.example.data.model.VisualStyle
import com.example.data.model.VoiceGender
import com.example.engine.NarrationTtsEngine
import com.example.engine.SrtExporter
import com.example.engine.TtsState
import com.example.engine.VideoRenderMode
import com.example.engine.VideoRenderer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StudioTab(val label: String) {
    STUDIO("Studio"),
    STORYBOARD("Scenes"),
    SUBTITLES("Subtitles"),
    LIBRARY("Library"),
    EXPORT("Pipeline"),
}

sealed interface RenderUiState {
    data object Idle : RenderUiState
    data class Rendering(
        val progress: Float,
        val statusText: String,
        val mode: VideoRenderMode,
    ) : RenderUiState
    data class Success(
        val videoPath: String,
        val durationSec: Int,
        val sizeBytes: Long,
        val sceneCount: Int,
    ) : RenderUiState
    data class Error(val message: String) : RenderUiState
}

data class StudioUiState(
    val activeTab: StudioTab = StudioTab.STUDIO,
    val topicInput: String = "",
    val selectedLanguage: VideoLanguage = VideoLanguage.HINDI,
    val selectedDuration: VideoDuration = VideoDuration.TEN_MIN,
    val selectedResolution: VideoResolution = VideoResolution.FULL_HD_1080,
    val selectedStyle: VisualStyle = VisualStyle.CINEMATIC,
    val selectedVoice: VoiceGender = VoiceGender.MALE,
    val selectedRenderMode: VideoRenderMode = VideoRenderMode.HIGHLIGHT_REEL,
    val suggestedIdeas: List<StoryIdea> = emptyList(),
    val isGeneratingBlueprint: Boolean = false,
    val activeSceneIndex: Int = 0,
    val isPlayingSequence: Boolean = false,
    val editingScene: SceneEntity? = null,
    val snackbarMessage: String? = null,
    val aiNotice: String = "",
    val isLiveAi: Boolean = false,
)

class StudioViewModel @JvmOverloads constructor(
    application: Application,
    private val aiRepository: AiRepository = PlaceholderAiRepository(),
) : AndroidViewModel(application) {

    private val repository = ProjectRepository(StudioDatabase.getInstance(application).studioDao())
    private val ttsEngine = NarrationTtsEngine(application)
    private var renderJob: Job? = null

    private val _uiState = MutableStateFlow(
        StudioUiState(
            aiNotice = aiRepository.noticeMessage,
            isLiveAi = aiRepository.isLiveAiConfigured,
        )
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private val _renderState = MutableStateFlow<RenderUiState>(RenderUiState.Idle)
    val renderState: StateFlow<RenderUiState> = _renderState.asStateFlow()

    val ttsState: StateFlow<TtsState> = ttsEngine.state

    private val activeProjectId = MutableStateFlow<Long?>(null)

    val projects: StateFlow<List<VideoProjectWithScenes>> = repository.observeAllProjects()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeProject: StateFlow<VideoProjectWithScenes?> = activeProjectId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.observeProject(id)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null,
        )

    init {
        refreshIdeas(VideoLanguage.HINDI)
        viewModelScope.launch {
            projects.collect { list ->
                if (activeProjectId.value == null && list.isNotEmpty()) {
                    activeProjectId.value = list.first().project.id
                }
            }
        }
    }

    fun selectTab(tab: StudioTab) {
        if (tab != StudioTab.STORYBOARD && tab != StudioTab.SUBTITLES) {
            stopAudioPlayback()
        }
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun onTopicChange(value: String) {
        _uiState.update { it.copy(topicInput = value) }
    }

    fun selectLanguage(language: VideoLanguage) {
        _uiState.update { it.copy(selectedLanguage = language) }
        refreshIdeas(language)
    }

    fun selectDuration(duration: VideoDuration) {
        _uiState.update { it.copy(selectedDuration = duration) }
    }

    fun selectResolution(resolution: VideoResolution) {
        _uiState.update { it.copy(selectedResolution = resolution) }
    }

    fun selectStyle(style: VisualStyle) {
        _uiState.update { it.copy(selectedStyle = style) }
    }

    fun selectVoice(voice: VoiceGender) {
        _uiState.update { it.copy(selectedVoice = voice) }
    }

    fun selectRenderMode(mode: VideoRenderMode) {
        _uiState.update { it.copy(selectedRenderMode = mode) }
    }

    fun applyIdea(idea: StoryIdea) {
        _uiState.update {
            it.copy(
                topicInput = idea.title,
                selectedStyle = idea.suggestedStyle,
            )
        }
    }

    fun refreshIdeas(language: VideoLanguage = _uiState.value.selectedLanguage) {
        viewModelScope.launch {
            val ideas = aiRepository.suggestViralIdeas(language)
            _uiState.update { it.copy(suggestedIdeas = ideas) }
        }
    }

    fun generateBlueprint(autoRenderMp4: Boolean = false) {
        val current = _uiState.value
        val topic = current.topicInput.trim().ifBlank { "What if dinosaurs returned to India?" }
        if (current.isGeneratingBlueprint || renderJob?.isActive == true) return

        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingBlueprint = true, topicInput = topic) }
            try {
                val result = aiRepository.generateFullBlueprint(
                    GenerationRequest(
                        topic = topic,
                        language = current.selectedLanguage,
                        duration = current.selectedDuration,
                        resolution = current.selectedResolution,
                        visualStyle = current.selectedStyle,
                        voiceGender = current.selectedVoice,
                    )
                )
                val savedId = repository.saveProjectWithScenes(result.project, result.scenes)
                activeProjectId.value = savedId
                val createdProjectWithScenes = VideoProjectWithScenes(
                    project = result.project.copy(id = savedId),
                    scenes = result.scenes.map { it.copy(projectId = savedId) },
                )
                _uiState.update {
                    it.copy(
                        isGeneratingBlueprint = false,
                        activeTab = StudioTab.STORYBOARD,
                        activeSceneIndex = 0,
                        isPlayingSequence = false,
                        aiNotice = result.providerNotice,
                        snackbarMessage = if (autoRenderMp4) {
                            "Blueprint created — encoding real MP4 video now..."
                        } else {
                            "Created ${result.scenes.size}-scene blueprint."
                        },
                    )
                }
                if (autoRenderMp4) {
                    renderVideoInternal(createdProjectWithScenes, current.selectedRenderMode)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isGeneratingBlueprint = false,
                        snackbarMessage = e.localizedMessage ?: "Failed to create project blueprint.",
                    )
                }
            }
        }
    }

    fun renderActiveProjectVideo(mode: VideoRenderMode = _uiState.value.selectedRenderMode) {
        val projectWithScenes = activeProject.value ?: return
        renderVideoInternal(projectWithScenes, mode)
    }

    private fun renderVideoInternal(
        projectWithScenes: VideoProjectWithScenes,
        mode: VideoRenderMode,
    ) {
        if (renderJob?.isActive == true) return
        stopAudioPlayback()
        _uiState.update { it.copy(selectedRenderMode = mode) }
        renderJob = viewModelScope.launch {
            _renderState.value = RenderUiState.Rendering(
                progress = 0.02f,
                statusText = "Preparing audio & video encoders...",
                mode = mode,
            )
            try {
                val result = VideoRenderer.renderProjectToMp4(
                    context = getApplication(),
                    projectWithScenes = projectWithScenes,
                    mode = mode,
                    onProgress = { progress, status ->
                        _renderState.value = RenderUiState.Rendering(
                            progress = progress.coerceIn(0f, 1f),
                            statusText = status,
                            mode = mode,
                        )
                    },
                )
                repository.saveRenderedVideo(
                    projectId = projectWithScenes.project.id,
                    videoPath = result.file.absolutePath,
                    durationSec = result.durationSec,
                )
                _renderState.value = RenderUiState.Success(
                    videoPath = result.file.absolutePath,
                    durationSec = result.durationSec,
                    sizeBytes = result.sizeBytes,
                    sceneCount = result.sceneCount,
                )
                val ttsLabel = if (result.usedTtsAudio) "with voiceover + BGM" else "with music + burned-in subtitles"
                _uiState.update {
                    it.copy(
                        snackbarMessage = "MP4 ready! ${result.sceneCount} scenes (${result.durationSec}s) $ttsLabel.",
                    )
                }
            } catch (e: CancellationException) {
                _renderState.value = RenderUiState.Idle
                _uiState.update { it.copy(snackbarMessage = "Video rendering cancelled.") }
                throw e
            } catch (e: Exception) {
                Log.e("StudioViewModel", "On-device MP4 render failed", e)
                val msg = e.localizedMessage ?: "Failed to encode MP4 video on this device."
                _renderState.value = RenderUiState.Error(msg)
                _uiState.update { it.copy(snackbarMessage = "Render error: $msg") }
            }
        }
    }

    fun cancelVideoRender() {
        renderJob?.cancel()
        renderJob = null
        _renderState.value = RenderUiState.Idle
    }

    fun openProject(projectId: Long, tab: StudioTab = StudioTab.STORYBOARD) {
        stopAudioPlayback()
        activeProjectId.value = projectId
        _renderState.value = RenderUiState.Idle
        _uiState.update {
            it.copy(
                activeTab = tab,
                activeSceneIndex = 0,
            )
        }
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            if (activeProjectId.value == projectId) {
                stopAudioPlayback()
                cancelVideoRender()
                activeProjectId.value = null
            }
            repository.deleteProject(projectId)
            _uiState.update { it.copy(snackbarMessage = "Project deleted from library.") }
        }
    }

    fun togglePauseProject(project: VideoProjectWithScenes) {
        viewModelScope.launch {
            val next = if (project.project.status == ProjectStatus.PAUSED) {
                if (!project.project.renderedVideoPath.isNullOrBlank()) {
                    ProjectStatus.RENDERED_LOCAL
                } else {
                    ProjectStatus.BACKEND_REQUIRED
                }
            } else {
                ProjectStatus.PAUSED
            }
            repository.updateProjectStatus(project.project.id, next)
            _uiState.update {
                it.copy(
                    snackbarMessage = if (next == ProjectStatus.PAUSED) {
                        "Project paused — resume anytime from Library."
                    } else {
                        "Project resumed."
                    }
                )
            }
        }
    }

    fun setActiveSceneIndex(index: Int) {
        val scenes = activeProject.value?.sortedScenes ?: return
        if (scenes.isEmpty()) return
        val clamped = index.coerceIn(0, scenes.lastIndex)
        _uiState.update { it.copy(activeSceneIndex = clamped) }
    }

    fun startEditingScene(scene: SceneEntity) {
        _uiState.update { it.copy(editingScene = scene) }
    }

    fun dismissSceneEditor() {
        _uiState.update { it.copy(editingScene = null) }
    }

    fun saveSceneEdit(updated: SceneEntity) {
        viewModelScope.launch {
            repository.updateScene(updated)
            _uiState.update {
                it.copy(
                    editingScene = null,
                    snackbarMessage = "Scene ${updated.sceneNumber} updated.",
                )
            }
        }
    }

    fun regenerateScene(scene: SceneEntity) {
        val project = activeProject.value?.project ?: return
        viewModelScope.launch {
            val updated = aiRepository.regenerateScene(project, scene)
            repository.updateScene(updated)
            _uiState.update {
                it.copy(
                    editingScene = null,
                    snackbarMessage = "Scene ${scene.sceneNumber} rewritten (sample mode).",
                )
            }
        }
    }

    fun updateSubtitleConfig(config: SubtitleStyleConfig) {
        val projectId = activeProject.value?.project?.id ?: return
        viewModelScope.launch {
            repository.updateSubtitleStyle(projectId, config)
        }
    }

    fun playSceneVoiceover(scene: SceneEntity) {
        val project = activeProject.value?.project ?: return
        val scenes = activeProject.value?.sortedScenes.orEmpty()
        val idx = scenes.indexOfFirst { it.id == scene.id }
        if (idx >= 0) {
            _uiState.update { it.copy(activeSceneIndex = idx, isPlayingSequence = false) }
        }
        ttsEngine.speakScene(
            sceneNumber = scene.sceneNumber,
            text = scene.narrationText,
            language = project.language,
            voiceGender = project.voiceGender,
        )
    }

    fun toggleStoryboardPlayback() {
        val projectWithScenes = activeProject.value ?: return
        if (_uiState.value.isPlayingSequence) {
            stopAudioPlayback()
            return
        }
        val scenes = projectWithScenes.sortedScenes
        if (scenes.isEmpty()) return
        val startIndex = _uiState.value.activeSceneIndex.coerceIn(0, scenes.lastIndex)
        _uiState.update { it.copy(isPlayingSequence = true, activeSceneIndex = startIndex) }
        speakSequenceAt(startIndex, projectWithScenes)
    }

    private fun speakSequenceAt(index: Int, projectWithScenes: VideoProjectWithScenes) {
        val scenes = projectWithScenes.sortedScenes
        if (index !in scenes.indices || !_uiState.value.isPlayingSequence) {
            _uiState.update { it.copy(isPlayingSequence = false) }
            return
        }
        val scene = scenes[index]
        _uiState.update { it.copy(activeSceneIndex = index) }
        ttsEngine.speakScene(
            sceneNumber = scene.sceneNumber,
            text = scene.narrationText,
            language = projectWithScenes.project.language,
            voiceGender = projectWithScenes.project.voiceGender,
            onDone = {
                viewModelScope.launch {
                    if (_uiState.value.isPlayingSequence && index + 1 < scenes.size) {
                        speakSequenceAt(index + 1, projectWithScenes)
                    } else {
                        _uiState.update { it.copy(isPlayingSequence = false) }
                    }
                }
            },
        )
    }

    fun stopAudioPlayback() {
        ttsEngine.stop()
        _uiState.update { it.copy(isPlayingSequence = false) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        renderJob?.cancel()
        ttsEngine.release()
    }
}

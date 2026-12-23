package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.StudioTab
import com.example.ui.StudioViewModel
import com.example.ui.components.StudioBottomBar
import com.example.ui.components.StudioNavRail
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PipelineExportScreen
import com.example.ui.screens.StoryboardScreen
import com.example.ui.screens.StudioHomeScreen
import com.example.ui.screens.SubtitleStudioScreen
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ViralStudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ViralStudioTheme {
                ViralAiStudioApp()
            }
        }
    }
}

@Composable
fun ViralAiStudioApp(
    viewModel: StudioViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val renderState by viewModel.renderState.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    // Return to Studio tab on system back when inside secondary tabs
    BackHandler(enabled = uiState.activeTab != StudioTab.STUDIO) {
        viewModel.selectTab(StudioTab.STUDIO)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground),
    ) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    StudioBottomBar(
                        activeTab = uiState.activeTab,
                        onSelectTab = viewModel::selectTab,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    StudioNavRail(
                        activeTab = uiState.activeTab,
                        onSelectTab = viewModel::selectTab,
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    Crossfade(
                        targetState = uiState.activeTab,
                        label = "studioTabCrossfade",
                    ) { tab ->
                        when (tab) {
                            StudioTab.STUDIO -> StudioHomeScreen(
                                uiState = uiState,
                                onTopicChange = viewModel::onTopicChange,
                                onSelectLanguage = viewModel::selectLanguage,
                                onSelectDuration = viewModel::selectDuration,
                                onSelectResolution = viewModel::selectResolution,
                                onSelectStyle = viewModel::selectStyle,
                                onSelectVoice = viewModel::selectVoice,
                                onSelectRenderMode = viewModel::selectRenderMode,
                                onApplyIdea = viewModel::applyIdea,
                                onRefreshIdeas = { viewModel.refreshIdeas() },
                                onGenerateClick = viewModel::generateBlueprint,
                            )
                            StudioTab.STORYBOARD -> StoryboardScreen(
                                projectWithScenes = activeProject,
                                uiState = uiState,
                                renderState = renderState,
                                ttsState = ttsState,
                                onSelectScene = viewModel::setActiveSceneIndex,
                                onPlaySceneVoiceover = viewModel::playSceneVoiceover,
                                onToggleSequencePlayback = viewModel::toggleStoryboardPlayback,
                                onStopAudio = viewModel::stopAudioPlayback,
                                onEditScene = viewModel::startEditingScene,
                                onDismissEditor = viewModel::dismissSceneEditor,
                                onSaveSceneEdit = viewModel::saveSceneEdit,
                                onRegenerateScene = viewModel::regenerateScene,
                                onTogglePauseProject = viewModel::togglePauseProject,
                                onSelectRenderMode = viewModel::selectRenderMode,
                                onRenderVideo = viewModel::renderActiveProjectVideo,
                                onCancelRender = viewModel::cancelVideoRender,
                                onFeedback = viewModel::showMessage,
                                onGoToStudio = { viewModel.selectTab(StudioTab.STUDIO) },
                            )
                            StudioTab.SUBTITLES -> SubtitleStudioScreen(
                                projectWithScenes = activeProject,
                                onUpdateStyle = viewModel::updateSubtitleConfig,
                                onExportFeedback = viewModel::showMessage,
                                onGoToStudio = { viewModel.selectTab(StudioTab.STUDIO) },
                            )
                            StudioTab.LIBRARY -> LibraryScreen(
                                projects = projects,
                                onOpenProject = viewModel::openProject,
                                onDeleteProject = viewModel::deleteProject,
                                onNewProjectClick = { viewModel.selectTab(StudioTab.STUDIO) },
                            )
                            StudioTab.EXPORT -> PipelineExportScreen(
                                projectWithScenes = activeProject,
                                onExportFeedback = viewModel::showMessage,
                            )
                        }
                    }
                }
            }
        }
    }
}

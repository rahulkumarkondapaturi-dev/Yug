package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SceneEntity
import com.example.data.local.VideoProjectWithScenes
import com.example.data.model.MusicMood
import com.example.data.model.ProjectStatus
import com.example.data.model.SceneStatus
import com.example.data.model.SubtitleFontOption
import com.example.data.model.SubtitlePosition
import com.example.engine.CostEstimator
import com.example.engine.SrtExporter
import com.example.engine.TtsState
import com.example.engine.VideoRenderMode
import com.example.ui.RenderUiState
import com.example.ui.StudioUiState
import com.example.ui.components.AiRequirementBanner
import com.example.ui.components.BadgeTone
import com.example.ui.components.GradientActionButton
import com.example.ui.components.MetricBox
import com.example.ui.components.RenderedVideoPlayerCard
import com.example.ui.components.SelectableOptionChip
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioGlassCard
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletLight
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceContainer
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueLight
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryboardScreen(
    projectWithScenes: VideoProjectWithScenes?,
    uiState: StudioUiState,
    renderState: RenderUiState,
    ttsState: TtsState,
    onSelectScene: (Int) -> Unit,
    onPlaySceneVoiceover: (SceneEntity) -> Unit,
    onToggleSequencePlayback: () -> Unit,
    onStopAudio: () -> Unit,
    onEditScene: (SceneEntity) -> Unit,
    onDismissEditor: () -> Unit,
    onSaveSceneEdit: (SceneEntity) -> Unit,
    onRegenerateScene: (SceneEntity) -> Unit,
    onTogglePauseProject: (VideoProjectWithScenes) -> Unit,
    onSelectRenderMode: (VideoRenderMode) -> Unit,
    onRenderVideo: (VideoRenderMode) -> Unit,
    onCancelRender: () -> Unit,
    onFeedback: (String) -> Unit,
    onGoToStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (projectWithScenes == null) {
        EmptyStoryboardState(onGoToStudio = onGoToStudio, modifier = modifier)
        return
    }

    val project = projectWithScenes.project
    val scenes = projectWithScenes.sortedScenes
    val activeIdx = uiState.activeSceneIndex.coerceIn(0, (scenes.size - 1).coerceAtLeast(0))
    val currentScene = scenes.getOrNull(activeIdx)
    val subConfig = project.subtitleConfig

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Project Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = project.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${project.language.displayName} • ${project.duration.label} • ${project.resolution.label} • ${project.visualStyle.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { onTogglePauseProject(projectWithScenes) },
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.testTag("pause_resume_button"),
                        ) {
                            Icon(
                                imageVector = if (project.status == ProjectStatus.PAUSED) {
                                    Icons.Outlined.PlayArrow
                                } else {
                                    Icons.Outlined.Pause
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (project.status == ProjectStatus.PAUSED) "Resume" else "Pause",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StatusPill(text = "SAMPLE SCRIPT", tone = BadgeTone.AMBER, leadingDot = true)
                        if (!project.renderedVideoPath.isNullOrBlank()) {
                            StatusPill(text = "MP4 READY", tone = BadgeTone.EMERALD, leadingDot = true)
                        } else {
                            StatusPill(text = "NOT RENDERED", tone = BadgeTone.CORAL)
                        }
                        if (project.status == ProjectStatus.PAUSED) {
                            StatusPill(text = "PAUSED", tone = BadgeTone.VIOLET)
                        }
                    }
                }
            }

            // Real On-Device MP4 Video Generator & Progress Card
            item {
                StudioGlassCard(borderColor = ElectricViolet.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Real MP4 Video Generator",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        StatusPill(text = "720p H.264 / AAC", tone = BadgeTone.BLUE)
                    }
                    Spacer(Modifier.height(6.dp))
                    when (renderState) {
                        is RenderUiState.Rendering -> {
                            Text(
                                text = renderState.statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricVioletLight,
                            )
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { renderState.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = ElectricViolet,
                                trackColor = ObsidianSurfaceHigh,
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${(renderState.progress * 100).toInt()}% encoded",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                )
                                TextButton(
                                    onClick = onCancelRender,
                                    modifier = Modifier.testTag("cancel_render_button"),
                                ) {
                                    Text("Cancel", color = CoralError)
                                }
                            }
                        }
                        else -> {
                            Text(
                                text = "Choose length and encode a playable MP4 directly on this device with animated visuals, voiceover, music, SFX & burned-in subtitles.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                VideoRenderMode.entries.forEach { mode ->
                                    SelectableOptionChip(
                                        label = mode.label,
                                        selected = uiState.selectedRenderMode == mode,
                                        onClick = { onSelectRenderMode(mode) },
                                    )
                                }
                            }
                            if (renderState is RenderUiState.Error) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Last render error: ${renderState.message}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoralError,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            GradientActionButton(
                                text = if (project.renderedVideoPath.isNullOrBlank()) {
                                    "RENDER REAL MP4 (${uiState.selectedRenderMode.label.uppercase()})"
                                } else {
                                    "RE-RENDER MP4 (${uiState.selectedRenderMode.label.uppercase()})"
                                },
                                icon = Icons.Outlined.Videocam,
                                onClick = { onRenderVideo(uiState.selectedRenderMode) },
                                modifier = Modifier.testTag("render_mp4_button"),
                            )
                        }
                    }
                }
            }

            // Real Embedded Video Player (shown once an actual MP4 exists on disk)
            val videoPath = project.renderedVideoPath
            if (!videoPath.isNullOrBlank()) {
                item {
                    RenderedVideoPlayerCard(
                        videoPath = videoPath,
                        projectTitle = project.title,
                        durationSec = project.renderedDurationSec.coerceAtLeast(1),
                        onFeedback = onFeedback,
                    )
                }
            }

            // 16:9 Live Storyboard & Real TTS Preview Monitor
            if (currentScene != null) {
                item {
                    val accentColor by animateColorAsState(
                        targetValue = Color(currentScene.accentHueHex),
                        label = "sceneAccent",
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        color = ObsidianSurfaceContainer,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (ttsState.isSpeaking) ElectricViolet else BorderSubtle,
                        ),
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                accentColor.copy(alpha = if (ttsState.isSpeaking) 0.40f else 0.24f),
                                                ObsidianBackground,
                                            )
                                        )
                                    )
                                    .padding(14.dp),
                            ) {
                                // Top bar inside 16:9 monitor
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.TopCenter),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    StatusPill(
                                        text = "STORYBOARD • ${SrtExporter.formatShortTimecode(currentScene.startTimeSec)}",
                                        tone = BadgeTone.VIOLET,
                                    )
                                    StatusPill(
                                        text = if (ttsState.isSpeaking) "SPEAKING TTS" else "SCENE ${currentScene.sceneNumber}/${scenes.size}",
                                        tone = if (ttsState.isSpeaking) BadgeTone.EMERALD else BadgeTone.BLUE,
                                        leadingDot = ttsState.isSpeaking,
                                    )
                                }

                                // Center Camera Metadata
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(horizontal = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = currentScene.actLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricVioletLight,
                                    )
                                    Text(
                                        text = currentScene.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = currentScene.cameraDirection,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                // Live Subtitle Overlay matching Subtitle Studio settings
                                val subAlignment = when (subConfig.position) {
                                    SubtitlePosition.BOTTOM -> Alignment.BottomCenter
                                    SubtitlePosition.LOWER_THIRD -> Alignment.BottomCenter
                                    SubtitlePosition.CENTER -> Alignment.Center
                                }
                                val subBottomPad = when (subConfig.position) {
                                    SubtitlePosition.LOWER_THIRD -> 28.dp
                                    else -> 4.dp
                                }
                                val subFont = when (subConfig.font) {
                                    SubtitleFontOption.DISPLAY -> SpaceGroteskFontFamily
                                    SubtitleFontOption.CLEAN -> PlusJakartaSansFontFamily
                                    SubtitleFontOption.MONO -> JetBrainsMonoFontFamily
                                }
                                Box(
                                    modifier = Modifier
                                        .align(subAlignment)
                                        .padding(bottom = subBottomPad, start = 8.dp, end = 8.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (subConfig.showBackgroundBox) {
                                                Color.Black.copy(alpha = 0.72f)
                                            } else {
                                                Color.Transparent
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = currentScene.narrationText,
                                        fontFamily = subFont,
                                        fontSize = subConfig.fontSizeSp.coerceIn(11f, 20f).sp,
                                        color = subConfig.colorPreset.color,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = (subConfig.fontSizeSp.coerceIn(11f, 20f) + 4f).sp,
                                    )
                                }
                            }

                            // Transport Controls for Real On-Device Voiceover Playback
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ObsidianSurface)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (ttsState.isSpeaking) ttsState.statusMessage else "Real Device TTS Audition",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (ttsState.languageSupported) EmeraldReady else Color(0xFFF59E0B),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "No Veo video clips attached — audio + subtitles only",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onSelectScene(activeIdx - 1) },
                                        enabled = activeIdx > 0,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.SkipPrevious,
                                            contentDescription = "Previous scene",
                                            tint = if (activeIdx > 0) Color.White else TextSecondary,
                                        )
                                    }
                                    IconButton(
                                        onClick = onToggleSequencePlayback,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Brush.horizontalGradient(listOf(ElectricViolet, RoyalBlue)))
                                            .testTag("play_storyboard_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.isPlayingSequence) {
                                                Icons.Outlined.Stop
                                            } else {
                                                Icons.Outlined.PlayArrow
                                            },
                                            contentDescription = "Play storyboard voiceover",
                                            tint = Color.White,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onSelectScene(activeIdx + 1) },
                                        enabled = activeIdx < scenes.lastIndex,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.SkipNext,
                                            contentDescription = "Next scene",
                                            tint = if (activeIdx < scenes.lastIndex) Color.White else TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Firebase Notice (compact)
            item {
                AiRequirementBanner(
                    message = uiState.aiNotice,
                    compact = true,
                )
            }

            // Feature 8: Honest Long-Video Status Counters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MetricBox(
                            label = "Duration",
                            value = SrtExporter.formatShortTimecode(projectWithScenes.totalDurationSec),
                            accent = Color.White,
                            modifier = Modifier.weight(1f),
                        )
                        MetricBox(
                            label = "Scenes",
                            value = "${scenes.size}",
                            accent = ElectricVioletLight,
                            modifier = Modifier.weight(1f),
                        )
                        MetricBox(
                            label = "Clips Ready",
                            value = "${projectWithScenes.completedVideoClipCount}/${scenes.size}",
                            accent = RoyalBlueLight,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MetricBox(
                            label = "Veo Pending",
                            value = "${projectWithScenes.pendingVeoCount}",
                            accent = Color(0xFFF59E0B),
                            modifier = Modifier.weight(1f),
                        )
                        MetricBox(
                            label = "Failed",
                            value = "${projectWithScenes.failedCount}",
                            accent = CoralError,
                            modifier = Modifier.weight(1f),
                        )
                        MetricBox(
                            label = "Est. Cost",
                            value = CostEstimator.formatUsd(project.estimatedCostUsd),
                            accent = EmeraldReady,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Individual Scene Cards
            itemsIndexed(scenes, key = { _, scene -> scene.id }) { idx, scene ->
                SceneBreakdownCard(
                    scene = scene,
                    isSelected = idx == activeIdx,
                    isSpeaking = ttsState.isSpeaking && ttsState.activeSceneNumber == scene.sceneNumber,
                    onClick = { onSelectScene(idx) },
                    onSpeakClick = { onPlaySceneVoiceover(scene) },
                    onStopClick = onStopAudio,
                    onEditClick = { onEditScene(scene) },
                )
            }
        }
    }

    // Scene Editor / Regenerate Sheet
    val editingScene = uiState.editingScene
    if (editingScene != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissEditor,
            sheetState = sheetState,
            containerColor = ObsidianSurface,
        ) {
            SceneEditorSheetContent(
                scene = editingScene,
                onSave = onSaveSceneEdit,
                onRegenerate = { onRegenerateScene(editingScene) },
                onCancel = onDismissEditor,
            )
        }
    }
}

@Composable
private fun SceneBreakdownCard(
    scene: SceneEntity,
    isSelected: Boolean,
    isSpeaking: Boolean,
    onClick: () -> Unit,
    onSpeakClick: () -> Unit,
    onStopClick: () -> Unit,
    onEditClick: () -> Unit,
) {
    val borderColor = when {
        isSpeaking -> EmeraldReady
        isSelected -> ElectricViolet
        else -> BorderSubtle
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("scene_card_${scene.sceneNumber}"),
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) ObsidianSurfaceHigh else ObsidianSurfaceContainer,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(scene.accentHueHex).copy(alpha = 0.22f))
                            .border(1.dp, Color(scene.accentHueHex).copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${scene.sceneNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                    }
                    Column {
                        Text(
                            text = scene.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${SrtExporter.formatShortTimecode(scene.startTimeSec)} – ${SrtExporter.formatShortTimecode(scene.startTimeSec + scene.durationSec)} • ${scene.actLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                StatusPill(
                    text = scene.status.label,
                    tone = when (scene.status) {
                        SceneStatus.READY_FOR_RENDER -> BadgeTone.EMERALD
                        SceneStatus.FAILED -> BadgeTone.CORAL
                        SceneStatus.QUEUED_FOR_VEO -> BadgeTone.BLUE
                        SceneStatus.SCRIPT_DRAFT -> BadgeTone.AMBER
                    },
                )
            }

            Text(
                text = scene.narrationText,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f),
            )

            // Character + Audio/SFX metadata chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusPill(text = scene.characterName, tone = BadgeTone.VIOLET)
                StatusPill(text = scene.musicMood.label, tone = BadgeTone.BLUE)
                StatusPill(text = "${scene.musicDuckingDb}dB", tone = BadgeTone.EMERALD)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Videocam,
                    contentDescription = null,
                    tint = RoyalBlueLight,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "${scene.generationMode.label} • ${scene.transitionType}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isSelected) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBackground.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, BorderSubtle),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "VEO PROMPT & SOUND DESIGN",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricVioletLight,
                        )
                        Text(
                            text = scene.veoPrompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Text(
                            text = "SFX: ${scene.sfxType.label} • Ambience: ${scene.environmentAudio}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalBlueLight,
                        )
                        Text(
                            text = scene.referenceAnchor,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary.copy(alpha = 0.8f),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = if (isSpeaking) onStopClick else onSpeakClick,
                    modifier = Modifier.testTag("speak_scene_${scene.sceneNumber}"),
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Outlined.Stop else Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = if (isSpeaking) EmeraldReady else RoyalBlueLight,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isSpeaking) "Stop Voice" else "Speak (TTS)",
                        color = if (isSpeaking) EmeraldReady else RoyalBlueLight,
                    )
                }
                TextButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("edit_scene_${scene.sceneNumber}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = ElectricVioletLight,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(text = "Edit / Regen", color = ElectricVioletLight)
                }
            }
        }
    }
}

@Composable
private fun SceneEditorSheetContent(
    scene: SceneEntity,
    onSave: (SceneEntity) -> Unit,
    onRegenerate: () -> Unit,
    onCancel: () -> Unit,
) {
    var narration by remember(scene.id) { mutableStateOf(scene.narrationText) }
    var veoPrompt by remember(scene.id) { mutableStateOf(scene.veoPrompt) }
    var camera by remember(scene.id) { mutableStateOf(scene.cameraDirection) }
    var selectedMood by remember(scene.id) { mutableStateOf(scene.musicMood) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Edit Scene ${scene.sceneNumber}",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
        )
        Text(
            text = "Changes save directly to your local project and update SRT export.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        OutlinedTextField(
            value = narration,
            onValueChange = { narration = it },
            label = { Text("Narration / Dialogue") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricViolet,
                unfocusedBorderColor = BorderSubtle,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
            ),
        )
        OutlinedTextField(
            value = veoPrompt,
            onValueChange = { veoPrompt = it },
            label = { Text("Veo Video Prompt") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RoyalBlue,
                unfocusedBorderColor = BorderSubtle,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
            ),
        )
        OutlinedTextField(
            value = camera,
            onValueChange = { camera = it },
            label = { Text("Camera Direction") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricViolet,
                unfocusedBorderColor = BorderSubtle,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
            ),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Outlined.MusicNote, null, tint = RoyalBlueLight, modifier = Modifier.size(16.dp))
            Text("Music Mood", style = MaterialTheme.typography.titleSmall, color = Color.White)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MusicMood.entries.forEach { mood ->
                val selected = mood == selectedMood
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedMood = mood },
                    color = if (selected) ElectricViolet.copy(alpha = 0.25f) else ObsidianSurfaceHigh,
                    border = BorderStroke(1.dp, if (selected) ElectricViolet else BorderSubtle),
                ) {
                    Text(
                        text = mood.label.split(" ").first(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Color.White else TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onRegenerate,
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, ElectricViolet),
            ) {
                Icon(Icons.Outlined.AutoAwesome, null, tint = ElectricVioletLight, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Regen Sample", color = ElectricVioletLight)
            }
            Button(
                onClick = {
                    onSave(
                        scene.copy(
                            narrationText = narration.trim(),
                            veoPrompt = veoPrompt.trim(),
                            cameraDirection = camera.trim(),
                            musicMoodName = selectedMood.name,
                            musicDuckingDb = selectedMood.volumeDb,
                        )
                    )
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
            ) {
                Text("Save Scene", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
        TextButton(onClick = onCancel, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Cancel", color = TextSecondary)
        }
    }
}

@Composable
private fun EmptyStoryboardState(
    onGoToStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.GraphicEq,
            contentDescription = null,
            tint = ElectricVioletLight,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "No Active Storyboard",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Generate a blueprint from the Studio tab to preview Hindi, English, or Telugu scenes with real voiceover playback.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        GradientActionButton(
            text = "OPEN VIDEO STUDIO",
            icon = Icons.Rounded.AutoAwesome,
            onClick = onGoToStudio,
            modifier = Modifier.widthIn(max = 280.dp),
        )
    }
}

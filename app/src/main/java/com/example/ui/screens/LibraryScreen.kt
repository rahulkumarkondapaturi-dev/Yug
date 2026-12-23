package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.VideoProjectWithScenes
import com.example.data.model.ProjectStatus
import com.example.engine.CostEstimator
import com.example.engine.SrtExporter
import com.example.ui.StudioTab
import com.example.ui.components.BadgeTone
import com.example.ui.components.GradientActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletLight
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceContainer
import com.example.ui.theme.RoyalBlueLight
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(
    projects: List<VideoProjectWithScenes>,
    onOpenProject: (Long, StudioTab) -> Unit,
    onDeleteProject: (Long) -> Unit,
    onNewProjectClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<VideoProjectWithScenes?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (projects.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_library_empty_1798003060867),
                    contentDescription = "Empty project library illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(22.dp)),
                )
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Your Project Library Is Empty",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "All generated blueprints, edited scenes, and subtitle styles persist automatically on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(22.dp))
                GradientActionButton(
                    text = "CREATE FIRST VIDEO PROJECT",
                    icon = Icons.Rounded.Add,
                    onClick = onNewProjectClick,
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .testTag("empty_library_create_button"),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    SectionHeader(
                        title = "Saved Projects",
                        subtitle = "${projects.size} saved locally — persists across restarts",
                        trailing = {
                            StatusPill(text = "ROOM DB", tone = BadgeTone.EMERALD)
                        },
                    )
                }

                items(projects, key = { it.project.id }) { item ->
                    SavedProjectCard(
                        item = item,
                        onOpenStoryboard = { onOpenProject(item.project.id, StudioTab.STORYBOARD) },
                        onOpenSubtitles = { onOpenProject(item.project.id, StudioTab.SUBTITLES) },
                        onOpenPipeline = { onOpenProject(item.project.id, StudioTab.EXPORT) },
                        onDeleteClick = { pendingDelete = item },
                    )
                }
            }
        }
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = ObsidianSurface,
            title = { Text("Delete Project?", color = Color.White) },
            text = {
                Text(
                    text = "Remove \"${toDelete.project.title}\" and all ${toDelete.scenes.size} scenes from your device library?",
                    color = TextSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProject(toDelete.project.id)
                        pendingDelete = null
                    },
                ) {
                    Text("Delete", color = CoralError)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun SavedProjectCard(
    item: VideoProjectWithScenes,
    onOpenStoryboard: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenPipeline: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val p = item.project
    val dateLabel = remember(p.updatedAtMillis) {
        SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(p.updatedAtMillis))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenStoryboard)
            .testTag("project_card_${p.id}"),
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurfaceContainer,
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = p.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${p.language.displayName} • ${p.duration.label} • ${p.resolution.label} • Updated $dateLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete project",
                        tint = CoralError.copy(alpha = 0.85f),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusPill(
                    text = when {
                        !p.renderedVideoPath.isNullOrBlank() -> "MP4 READY"
                        p.status == ProjectStatus.PAUSED -> "PAUSED"
                        else -> "BLUEPRINT"
                    },
                    tone = when {
                        !p.renderedVideoPath.isNullOrBlank() -> BadgeTone.EMERALD
                        p.status == ProjectStatus.PAUSED -> BadgeTone.VIOLET
                        else -> BadgeTone.AMBER
                    },
                    leadingDot = !p.renderedVideoPath.isNullOrBlank(),
                )
                StatusPill(
                    text = "${item.scenes.size} SCENES • ${SrtExporter.formatShortTimecode(item.totalDurationSec)}",
                    tone = BadgeTone.BLUE,
                )
                StatusPill(
                    text = CostEstimator.formatUsd(p.estimatedCostUsd),
                    tone = BadgeTone.EMERALD,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(onClick = onOpenStoryboard, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.MovieFilter, null, tint = ElectricVioletLight, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Scenes", color = ElectricVioletLight)
                }
                TextButton(onClick = onOpenSubtitles, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Subtitles, null, tint = RoyalBlueLight, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SRT", color = RoyalBlueLight)
                }
                TextButton(onClick = onOpenPipeline, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.RocketLaunch, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pipeline", color = Color.White)
                }
            }
        }
    }
}

package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.VideoProjectWithScenes
import com.example.data.model.SubtitleColorPreset
import com.example.data.model.SubtitleFontOption
import com.example.data.model.SubtitlePosition
import com.example.data.model.SubtitleStyleConfig
import com.example.engine.SrtExporter
import com.example.ui.components.BadgeTone
import com.example.ui.components.GradientActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.SelectableOptionChip
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioGlassCard
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueLight
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextSecondary

@Composable
fun SubtitleStudioScreen(
    projectWithScenes: VideoProjectWithScenes?,
    onUpdateStyle: (SubtitleStyleConfig) -> Unit,
    onExportFeedback: (String) -> Unit,
    onGoToStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    if (projectWithScenes == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianBackground)
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Outlined.Subtitles, null, tint = RoyalBlueLight, modifier = Modifier.size(56.dp))
            Spacer(Modifier.height(14.dp))
            Text("Subtitle Studio", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Create a project blueprint first to style Hindi, English, or Telugu subtitles and export a real .SRT file.",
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
        return
    }

    val project = projectWithScenes.project
    val config = project.subtitleConfig
    val sampleLine = projectWithScenes.sortedScenes.firstOrNull()?.narrationText
        ?: "Subtitles preview will appear here."
    val srtContent = remember(projectWithScenes.scenes) {
        SrtExporter.buildSrtContent(projectWithScenes.sortedScenes)
    }
    val srtPreviewLines = remember(srtContent) {
        srtContent.lines().take(16).joinToString("\n")
    }

    val saveSrtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-subrip")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(srtContent.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onExportFeedback("Saved .SRT subtitle file (${projectWithScenes.scenes.size} cues).")
            }.onFailure { err ->
                onExportFeedback("Could not save SRT: ${err.localizedMessage}")
            }
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SectionHeader(
                    title = "Subtitle Studio",
                    subtitle = "${project.language.displayName} captions synced to ${projectWithScenes.scenes.size} scenes",
                    trailing = { StatusPill(text = "SRT READY", tone = BadgeTone.EMERALD) },
                )
            }

            // Live 16:9 Subtitle Style Preview
            item {
                val fontFamily = when (config.font) {
                    SubtitleFontOption.DISPLAY -> SpaceGroteskFontFamily
                    SubtitleFontOption.CLEAN -> PlusJakartaSansFontFamily
                    SubtitleFontOption.MONO -> JetBrainsMonoFontFamily
                }
                val align = when (config.position) {
                    SubtitlePosition.CENTER -> Alignment.Center
                    else -> Alignment.BottomCenter
                }
                val bottomPad = when (config.position) {
                    SubtitlePosition.LOWER_THIRD -> 34.dp
                    SubtitlePosition.BOTTOM -> 12.dp
                    SubtitlePosition.CENTER -> 0.dp
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF141831),
                                    Color(0xFF0A0C19),
                                    Color(0xFF1D1539),
                                )
                            )
                        )
                        .border(1.dp, BorderSubtle, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                ) {
                    Row(
                        modifier = Modifier.align(Alignment.TopStart),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusPill(text = "16:9 BURN-IN PREVIEW", tone = BadgeTone.VIOLET)
                        StatusPill(text = config.position.label.uppercase(), tone = BadgeTone.BLUE)
                    }

                    Box(
                        modifier = Modifier
                            .align(align)
                            .padding(bottom = bottomPad, start = 12.dp, end = 12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (config.showBackgroundBox) Color.Black.copy(alpha = 0.78f) else Color.Transparent
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = sampleLine,
                            fontFamily = fontFamily,
                            fontSize = config.fontSizeSp.sp,
                            color = config.colorPreset.color,
                            textAlign = TextAlign.Center,
                            lineHeight = (config.fontSizeSp + 5f).sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Styling Controls
            item {
                StudioGlassCard {
                    Text("Font Family", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SubtitleFontOption.entries.forEach { fontOpt ->
                            SelectableOptionChip(
                                label = fontOpt.label,
                                selected = config.font == fontOpt,
                                onClick = { onUpdateStyle(config.copy(font = fontOpt)) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Subtitle Size", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(
                            text = "${config.fontSizeSp.toInt()} sp",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricVioletLight,
                        )
                    }
                    Slider(
                        value = config.fontSizeSp,
                        onValueChange = { onUpdateStyle(config.copy(fontSizeSp = it)) },
                        valueRange = 12f..22f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricViolet,
                            activeTrackColor = ElectricViolet,
                            inactiveTrackColor = ObsidianSurfaceHigh,
                        ),
                    )

                    Spacer(Modifier.height(12.dp))
                    Text("Caption Color", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SubtitleColorPreset.entries.forEach { preset ->
                            val selected = preset == config.colorPreset
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onUpdateStyle(config.copy(colorPreset = preset)) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(preset.color)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) ElectricViolet else BorderSubtle,
                                            shape = CircleShape,
                                        ),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = preset.label.split(" ").last(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color.White else TextSecondary,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text("Screen Position", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SubtitlePosition.entries.forEach { pos ->
                            SelectableOptionChip(
                                label = pos.label,
                                selected = config.position == pos,
                                onClick = { onUpdateStyle(config.copy(position = pos)) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("Backdrop Box", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text(
                                text = "Dark translucent pill for readability",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Switch(
                            checked = config.showBackgroundBox,
                            onCheckedChange = { onUpdateStyle(config.copy(showBackgroundBox = it)) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = ElectricViolet,
                            ),
                        )
                    }
                }
            }

            // Real SRT Preview & Export
            item {
                StudioGlassCard(borderColor = RoyalBlue.copy(alpha = 0.35f)) {
                    SectionHeader(
                        title = "Generated .SRT Subtitle Track",
                        subtitle = "${projectWithScenes.scenes.size} timed cues — real exportable file",
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianBackground,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = srtPreviewLines,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = Color(0xFF93C5FD),
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                val fileName = project.title
                                    .lowercase()
                                    .replace(Regex("[^a-z0-9]+"), "_")
                                    .trim('_')
                                    .take(24)
                                    .ifBlank { "captions" }
                                saveSrtLauncher.launch("${fileName}_${project.language.code}.srt")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_srt_button"),
                        ) {
                            Icon(Icons.Outlined.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save .SRT")
                        }
                        OutlinedButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "${project.title} Subtitles (.srt)")
                                    putExtra(Intent.EXTRA_TEXT, srtContent)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share SRT Subtitles"))
                            },
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Share, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share SRT", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

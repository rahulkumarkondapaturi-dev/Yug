package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.VideoProjectWithScenes
import com.example.engine.CostEstimator
import com.example.engine.SrtExporter
import com.example.ui.components.BadgeTone
import com.example.ui.components.RenderedVideoPlayerCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioGlassCard
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletLight
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueLight
import com.example.ui.theme.TextSecondary

@Composable
fun PipelineExportScreen(
    projectWithScenes: VideoProjectWithScenes?,
    onExportFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val jsonContent = remember(projectWithScenes) {
        projectWithScenes?.let { SrtExporter.buildProductionJson(it) }.orEmpty()
    }
    val ffmpegCommand = remember(projectWithScenes) {
        projectWithScenes?.let { SrtExporter.buildFfmpegCommand(it) }.orEmpty()
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null && jsonContent.isNotEmpty()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(jsonContent.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onExportFeedback("Exported production blueprint JSON.")
            }.onFailure { err ->
                onExportFeedback("Export failed: ${err.localizedMessage}")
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
                    title = "Backend Pipeline & Export",
                    subtitle = "Transparent status of every AI, video, audio & FFmpeg stage",
                    trailing = { StatusPill(text = "HONEST STATUS", tone = BadgeTone.BLUE) },
                )
            }

            // Provider Integration Matrix
            item {
                StudioGlassCard(borderColor = AmberNotice.copy(alpha = 0.4f)) {
                    Text(
                        text = "Cloud Integration Status",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(10.dp))
                    PipelineStatusRow(
                        title = "Gemini Story & Script Engine",
                        detail = "Firebase AI Logic was declined — running sample blueprints",
                        badge = "FIREBASE REQ",
                        tone = BadgeTone.AMBER,
                        isReady = false,
                    )
                    PipelineStatusRow(
                        title = "On-Device MP4 Video Encoder",
                        detail = "Real H.264/AAC MediaCodec + MediaMuxer renderer with burned-in subtitles",
                        badge = "ACTIVE LOCAL",
                        tone = BadgeTone.EMERALD,
                        isReady = true,
                    )
                    PipelineStatusRow(
                        title = "Google Veo Cloud Video",
                        detail = "Photorealistic AI footage requires server-side Veo API + queue",
                        badge = "BACKEND REQ",
                        tone = BadgeTone.AMBER,
                        isReady = false,
                    )
                    PipelineStatusRow(
                        title = "Voiceover Narration (TTS)",
                        detail = "On-device Android TTS active (hi-IN / en-US / te-IN)",
                        badge = "ACTIVE LOCAL",
                        tone = BadgeTone.EMERALD,
                        isReady = true,
                    )
                    PipelineStatusRow(
                        title = "Subtitle Generator (.SRT)",
                        detail = "Real SRT export & customizable burn-in styling ready",
                        badge = "READY",
                        tone = BadgeTone.EMERALD,
                        isReady = true,
                    )
                    PipelineStatusRow(
                        title = "FFmpeg 1080p Server Graph",
                        detail = "Optional cloud FFmpeg command generated below for Veo clips",
                        badge = "BLUEPRINT",
                        tone = BadgeTone.BLUE,
                        isReady = true,
                    )
                    PipelineStatusRow(
                        title = "Local Project Library (Room)",
                        detail = "Persistent SQLite storage with rendered MP4 paths",
                        badge = "ACTIVE LOCAL",
                        tone = BadgeTone.EMERALD,
                        isReady = true,
                    )
                }
            }

            if (projectWithScenes != null && !projectWithScenes.project.renderedVideoPath.isNullOrBlank()) {
                item {
                    RenderedVideoPlayerCard(
                        videoPath = projectWithScenes.project.renderedVideoPath!!,
                        projectTitle = projectWithScenes.project.title,
                        durationSec = projectWithScenes.project.renderedDurationSec.coerceAtLeast(1),
                        onFeedback = onExportFeedback,
                    )
                }
            }

            // Target Export Spec
            if (projectWithScenes != null) {
                val p = projectWithScenes.project
                val cost = CostEstimator.estimate(p.duration, p.resolution)
                item {
                    StudioGlassCard(borderColor = ElectricViolet.copy(alpha = 0.35f)) {
                        SectionHeader(
                            title = "Target YouTube Export Spec",
                            subtitle = p.title,
                            trailing = {
                                if (!p.renderedVideoPath.isNullOrBlank()) {
                                    StatusPill(text = "MP4 READY", tone = BadgeTone.EMERALD, leadingDot = true)
                                } else {
                                    StatusPill(text = "NOT RENDERED", tone = BadgeTone.AMBER)
                                }
                            },
                        )
                        Spacer(Modifier.height(10.dp))
                        SpecLine("Dimensions", "${p.resolution.width} × ${p.resolution.height} (16:9)")
                        SpecLine("Container & Codecs", "MP4 • H.264 (libx264) • AAC 48kHz 192k")
                        SpecLine("Audio Mix", "${p.language.displayName} Narration + BGM ducked at -18 dB")
                        SpecLine("Subtitles", "Burned-in + separate .SRT track")
                        SpecLine("Clip Plan", "${cost.totalScenes} clips × 8s = ${p.duration.label}")
                        SpecLine("Estimated Cloud Cost", CostEstimator.formatUsd(cost.totalEstimatedUsd))
                    }
                }

                // FFmpeg Command Graph
                item {
                    StudioGlassCard(borderColor = RoyalBlue.copy(alpha = 0.35f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.Terminal, null, tint = RoyalBlueLight, modifier = Modifier.size(18.dp))
                            Text(
                                text = "FFmpeg Backend Assembly Graph",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Use this exact command on your FFmpeg render worker after Veo clips and studio audio tracks finish generating.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianBackground,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = ffmpegCommand,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = Color(0xFF93C5FD),
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("FFmpeg Command", ffmpegCommand))
                                    onExportFeedback("FFmpeg command copied to clipboard.")
                                },
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.ContentCopy, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy FFmpeg", color = Color.White)
                            }
                            Button(
                                onClick = {
                                    val slug = p.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(24)
                                    saveJsonLauncher.launch("${slug.ifBlank { "project" }}_blueprint.json")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_blueprint_json_button"),
                            ) {
                                Icon(Icons.Outlined.Download, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export JSON")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "${p.title} Production Blueprint")
                                    putExtra(Intent.EXTRA_TEXT, jsonContent)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Production Blueprint"))
                            },
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.Share, null, tint = ElectricVioletLight, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Blueprint Package", color = ElectricVioletLight)
                        }
                    }
                }
            }

            // Security & Quota Notice
            item {
                StudioGlassCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.Lock, null, tint = EmeraldReady, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Security & API Hygiene",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "• Zero API keys embedded in client code or Gradle configs.\n" +
                            "• Live Gemini integration routes through Firebase AI Logic + App Check once enabled.\n" +
                            "• Veo video generation, TTS batching, and FFmpeg MP4 rendering belong on a secured backend with per-user auth, job queues, retries, and spend quotas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        lineHeight = 20.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun PipelineStatusRow(
    title: String,
    detail: String,
    badge: String,
    tone: BadgeTone,
    isReady: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = if (isReady) Icons.Outlined.CheckCircle else Icons.Outlined.CloudOff,
            contentDescription = null,
            tint = if (isReady) EmeraldReady else AmberNotice,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        StatusPill(text = badge, tone = tone)
    }
}

@Composable
private fun SpecLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}

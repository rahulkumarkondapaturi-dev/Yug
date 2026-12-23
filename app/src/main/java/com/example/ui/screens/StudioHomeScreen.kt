package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.VideoDuration
import com.example.data.model.VideoLanguage
import com.example.data.model.VideoResolution
import com.example.data.model.VisualStyle
import com.example.data.model.VoiceGender
import com.example.engine.CostEstimator
import com.example.engine.VideoRenderMode
import com.example.ui.StudioUiState
import com.example.ui.components.AiRequirementBanner
import com.example.ui.components.BadgeTone
import com.example.ui.components.GradientActionButton
import com.example.ui.components.MetricBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.SelectableOptionChip
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioGlassCard
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletLight
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueLight
import com.example.ui.theme.TextSecondary

@Composable
fun StudioHomeScreen(
    uiState: StudioUiState,
    onTopicChange: (String) -> Unit,
    onSelectLanguage: (VideoLanguage) -> Unit,
    onSelectDuration: (VideoDuration) -> Unit,
    onSelectResolution: (VideoResolution) -> Unit,
    onSelectStyle: (VisualStyle) -> Unit,
    onSelectVoice: (VoiceGender) -> Unit,
    onSelectRenderMode: (VideoRenderMode) -> Unit,
    onApplyIdea: (com.example.data.model.StoryIdea) -> Unit,
    onRefreshIdeas: () -> Unit,
    onGenerateClick: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cost = remember(uiState.selectedDuration, uiState.selectedResolution) {
        CostEstimator.estimate(uiState.selectedDuration, uiState.selectedResolution)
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
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Cinematic Hero Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_hero_1798003059514),
                        contentDescription = "Viral AI Studio cinematic backdrop",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ObsidianBackground.copy(alpha = 0.25f),
                                        ObsidianBackground.copy(alpha = 0.65f),
                                        ObsidianBackground,
                                    )
                                )
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusPill(
                                text = "PRO STUDIO",
                                tone = BadgeTone.VIOLET,
                                leadingDot = true,
                            )
                            StatusPill(
                                text = "16:9 YOUTUBE",
                                tone = BadgeTone.BLUE,
                            )
                            StatusPill(
                                text = "SAMPLE MODE",
                                tone = BadgeTone.AMBER,
                            )
                        }
                        Text(
                            text = "Viral AI Studio",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                        )
                        Text(
                            text = "Long-form storyboarding, Hindi/EN/TE voiceover & FFmpeg pipeline architect",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }
            }

            // Firebase Requirement Notice
            item {
                AiRequirementBanner(
                    message = uiState.aiNotice,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            // Feature 1: Topic Input Card
            item {
                StudioGlassCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    borderColor = ElectricViolet.copy(alpha = 0.35f),
                ) {
                    SectionHeader(
                        title = "One-Click Video Blueprint",
                        subtitle = "Enter one topic to draft scenes, dialogue, sound design & Veo prompts",
                    )
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = uiState.topicInput,
                        onValueChange = onTopicChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("topic_input"),
                        placeholder = {
                            Text(
                                text = "What if dinosaurs returned to India?",
                                color = TextSecondary.copy(alpha = 0.65f),
                            )
                        },
                        trailingIcon = {
                            if (uiState.topicInput.isNotEmpty()) {
                                IconButton(onClick = { onTopicChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Clear topic",
                                        tint = TextSecondary,
                                    )
                                }
                            }
                        },
                        minLines = 3,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricViolet,
                            unfocusedBorderColor = BorderSubtle,
                            focusedContainerColor = ObsidianSurfaceHigh.copy(alpha = 0.6f),
                            unfocusedContainerColor = ObsidianSurfaceHigh.copy(alpha = 0.4f),
                            cursorColor = ElectricVioletLight,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                        ),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = ElectricVioletLight,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Sample Story Ideas",
                                style = MaterialTheme.typography.titleSmall,
                                color = ElectricVioletLight,
                            )
                        }
                        IconButton(
                            onClick = onRefreshIdeas,
                            modifier = Modifier.testTag("refresh_ideas_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Refresh ideas",
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        uiState.suggestedIdeas.forEach { idea ->
                            Surface(
                                modifier = Modifier
                                    .width(240.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onApplyIdea(idea) },
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianSurfaceHigh.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, BorderSubtle),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = idea.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = idea.hook,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Language, Duration & Resolution
            item {
                StudioGlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    OptionLabel(Icons.Outlined.Translate, "Narration & Subtitles Language")
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VideoLanguage.entries.forEach { lang ->
                            SelectableOptionChip(
                                label = lang.displayName,
                                subtitle = lang.nativeLabel,
                                selected = uiState.selectedLanguage == lang,
                                onClick = { onSelectLanguage(lang) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lang_${lang.name.lowercase()}"),
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    OptionLabel(Icons.Outlined.Timer, "Target Duration & Clip Split (8s Veo clips)")
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VideoDuration.entries.forEach { dur ->
                            SelectableOptionChip(
                                label = dur.label,
                                subtitle = "${dur.estimatedClipCount} scenes",
                                selected = uiState.selectedDuration == dur,
                                onClick = { onSelectDuration(dur) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dur_${dur.minutes}m"),
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    OptionLabel(Icons.Outlined.HighQuality, "Output Resolution & Aspect Ratio")
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VideoResolution.entries.forEach { res ->
                            SelectableOptionChip(
                                label = res.label,
                                subtitle = "${res.width}×${res.height}",
                                selected = uiState.selectedResolution == res,
                                onClick = { onSelectResolution(res) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("res_${res.height}p"),
                            )
                        }
                    }
                }
            }

            // Visual Style & Voice
            item {
                StudioGlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    OptionLabel(Icons.Rounded.MovieCreation, "Visual Direction Style")
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VisualStyle.entries.forEach { style ->
                            SelectableOptionChip(
                                label = style.label,
                                subtitle = style.description,
                                selected = uiState.selectedStyle == style,
                                onClick = { onSelectStyle(style) },
                                modifier = Modifier.testTag("style_${style.name.lowercase()}"),
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    OptionLabel(Icons.Outlined.GraphicEq, "Narrator Voice Profile")
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VoiceGender.entries.forEach { voice ->
                            SelectableOptionChip(
                                label = voice.label,
                                subtitle = voice.ttsProfileHint,
                                selected = uiState.selectedVoice == voice,
                                onClick = { onSelectVoice(voice) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("voice_${voice.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            // Live Estimated API Cost & Quotas
            item {
                StudioGlassCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    borderColor = RoyalBlue.copy(alpha = 0.35f),
                ) {
                    SectionHeader(
                        title = "Estimated Provider Cost",
                        subtitle = "Planning estimate — not billed until live APIs are connected",
                        trailing = {
                            StatusPill(
                                text = CostEstimator.formatUsd(cost.totalEstimatedUsd),
                                tone = BadgeTone.BLUE,
                            )
                        },
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MetricBox(
                            label = "Scenes",
                            value = "${cost.totalScenes}",
                            accent = ElectricVioletLight,
                            modifier = Modifier.weight(1f),
                        )
                        MetricBox(
                            label = "Veo Video",
                            value = CostEstimator.formatUsd(cost.veoVideoCostUsd),
                            accent = RoyalBlueLight,
                            modifier = Modifier.weight(1f),
                        )
                        MetricBox(
                            label = "Gemini + TTS",
                            value = CostEstimator.formatUsd(
                                cost.geminiScriptCostUsd + cost.ttsVoiceoverCostUsd + cost.storageAndRenderCostUsd
                            ),
                            accent = EmeraldReady,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Generate & Render CTA
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "On-Device MP4 Render Length",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VideoRenderMode.entries.forEach { mode ->
                            SelectableOptionChip(
                                label = mode.label,
                                subtitle = mode.subtitle,
                                selected = uiState.selectedRenderMode == mode,
                                onClick = { onSelectRenderMode(mode) },
                                modifier = Modifier.testTag("render_mode_${mode.name.lowercase()}"),
                            )
                        }
                    }

                    if (uiState.isGeneratingBlueprint) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = ObsidianSurfaceHigh,
                            border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.4f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = ElectricVioletLight,
                                    strokeWidth = 2.5.dp,
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "Building ${uiState.selectedDuration.estimatedClipCount}-scene blueprint...",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                )
                            }
                        }
                    } else {
                        GradientActionButton(
                            text = "GENERATE & RENDER MP4 VIDEO",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = { onGenerateClick(true) },
                            modifier = Modifier.testTag("generate_video_button"),
                        )
                        OutlinedButton(
                            onClick = { onGenerateClick(false) },
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("draft_blueprint_only_button"),
                        ) {
                            Text(
                                text = "Draft ${uiState.selectedDuration.label} Script & Storyboard Only",
                                color = TextSecondary,
                            )
                        }
                    }
                    Text(
                        text = "Encodes a real playable H.264/AAC MP4 on-device with animated motion visuals, ${uiState.selectedLanguage.displayName} voiceover, ducked music, SFX & burned-in subtitles. Live Gemini scripts require Firebase; photorealistic Veo footage requires a backend.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = RoyalBlueLight,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
        )
    }
}

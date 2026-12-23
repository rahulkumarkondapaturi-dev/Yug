package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.example.engine.SrtExporter
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.TextSecondary
import java.io.File
import java.util.Locale

@Composable
fun RenderedVideoPlayerCard(
    videoPath: String,
    projectTitle: String,
    durationSec: Int,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val videoFile = remember(videoPath) { File(videoPath) }
    val sizeMb = remember(videoPath) {
        if (videoFile.exists()) String.format(Locale.US, "%.1f MB", videoFile.length() / (1024f * 1024f)) else "0.0 MB"
    }

    val saveMp4Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4")
    ) { destUri: Uri? ->
        if (destUri != null && videoFile.exists()) {
            runCatching {
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    videoFile.inputStream().use { input ->
                        input.copyTo(out)
                    }
                }
            }.onSuccess {
                onFeedback("Saved MP4 video ($sizeMb) to your device.")
            }.onFailure { err ->
                onFeedback("Failed to save MP4: ${err.localizedMessage}")
            }
        }
    }

    if (!videoFile.exists()) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.5.dp, EmeraldReady.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.PlayCircle, null, tint = EmeraldReady, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Generated MP4 Video",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
                StatusPill(
                    text = "H.264 • ${SrtExporter.formatShortTimecode(durationSec)} • $sizeMb",
                    tone = BadgeTone.EMERALD,
                    leadingDot = true,
                )
            }

            // Real embedded Android VideoView with transport scrubber
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianBackground),
                contentAlignment = Alignment.Center,
            ) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setVideoURI(Uri.fromFile(videoFile))
                            setOnPreparedListener { mp ->
                                mp.isLooping = false
                                seekTo(100) // show crisp first frame immediately
                            }
                        }
                    },
                    update = { view ->
                        if (view.tag != videoPath) {
                            view.tag = videoPath
                            view.setVideoURI(Uri.fromFile(videoFile))
                            view.setOnPreparedListener { mp ->
                                mp.isLooping = false
                                view.seekTo(100)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Text(
                text = "Tap the player to play/pause & scrub. Encoded on-device with animated visuals, voiceover, ducked music, SFX & burned-in subtitles.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        val slug = projectTitle.lowercase(Locale.US)
                            .replace(Regex("[^a-z0-9]+"), "_")
                            .trim('_')
                            .take(24)
                            .ifBlank { "viral_video" }
                        saveMp4Launcher.launch("${slug}_720p.mp4")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("download_mp4_button"),
                ) {
                    Icon(Icons.Outlined.Download, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save MP4")
                }
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                videoFile,
                            )
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "video/mp4"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(Intent.EXTRA_SUBJECT, projectTitle)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Generated MP4"))
                        }.onFailure { err ->
                            onFeedback("Share failed: ${err.localizedMessage}")
                        }
                    },
                    border = BorderStroke(1.dp, ElectricViolet),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_mp4_button"),
                ) {
                    Icon(Icons.Outlined.Share, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share MP4", color = Color.White)
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

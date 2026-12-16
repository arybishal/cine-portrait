package app.cineportrait.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cineportrait.player.player.DeviceCodecCapabilities
import app.cineportrait.player.player.RecoveryLogStore
import app.cineportrait.player.reframe.CropMapStore
import app.cineportrait.player.reframe.formatCropMapSize
import app.cineportrait.player.ui.elements.CineToggle
import app.cineportrait.player.ui.theme.CineTheme
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.FfmpegLibrary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    glass: Boolean,
    themeMode: Int,
    recoveryStore: RecoveryLogStore,
    cropMapStore: CropMapStore,
    onGlassChange: (Boolean) -> Unit,
    onThemeChange: (Int) -> Unit,
    onCheckForUpdate: () -> Unit = {},
    onBack: () -> Unit,
) {
    val colors = CineTheme.colors
    var logVersion by remember { mutableIntStateOf(0) }
    val logs = remember(logVersion) { recoveryStore.logs() }
    var cropMapVersion by remember { mutableIntStateOf(0) }
    val cropMapBytes = remember(cropMapVersion) { cropMapStore.totalBytes() }
    val cropMapCount = remember(cropMapVersion) { cropMapStore.count() }
    val caps = remember { DeviceCodecCapabilities.snapshot() }
    val ffmpegVersion = remember {
        runCatching {
            if (FfmpegLibrary.isAvailable()) FfmpegLibrary.getVersion() ?: "Available" else "Unavailable"
        }.getOrDefault("Unavailable")
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = colors.onBackground)
            }
            Text("Settings", color = colors.onBackground, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }

        SectionTitle("Appearance")

        SettingCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Liquid Glass", color = colors.onBackground, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "Glass material on floating tabs, pills and sheets. On by default for every phone. Only this switch changes it.",
                        color = colors.secondaryText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
                Spacer(Modifier.height(0.dp))
                CineToggle(glass = glass, checked = glass, onCheckedChange = onGlassChange)
            }
        }

        Spacer(Modifier.height(12.dp))

        SettingCard {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Theme", color = colors.onBackground, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text("Follows the system by default.", color = colors.secondaryText, fontSize = 13.sp, modifier = Modifier.padding(top = 3.dp))
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth()) {
                    listOf("System", "Light", "Dark").forEachIndexed { index, label ->
                        val selected = themeMode == index
                        Text(
                            text = label,
                            color = if (selected) colors.onAccent else colors.onBackground,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = if (index < 2) 8.dp else 0.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) colors.accent else colors.track)
                                .clickable { onThemeChange(index) }
                                .padding(vertical = 10.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        SectionTitle("Playback & diagnostics")

        SettingCard {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("FFmpeg audio fallback", color = colors.onBackground, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text(
                    "Hardware video stays primary. FFmpeg ($ffmpegVersion) decodes DTS, AC3, E-AC3 and other audio tracks this phone lacks.",
                    color = colors.secondaryText,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 3.dp),
                )
                Spacer(Modifier.height(10.dp))
                val hwVideoCount = caps.videoDecoders.values.flatten().count { it.isHardware }
                Text(
                    "Detected $hwVideoCount hardware video decoders on this phone.",
                    color = colors.secondaryText,
                    fontSize = 12.sp,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        SettingCard {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Watchdog recovery logs", color = colors.onBackground, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "Kept on this phone only. Records pause→sound-only recoveries.",
                            color = colors.secondaryText,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    if (logs.isNotEmpty()) {
                        Text(
                            text = "Clear",
                            color = colors.accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    recoveryStore.clearLogs()
                                    logVersion++
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (logs.isEmpty()) {
                    Text(
                        "No recovery events recorded yet.",
                        color = colors.secondaryText,
                        fontSize = 13.sp,
                    )
                } else {
                    val fmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.US) }
                    logs.take(6).forEach { entry ->
                        val stepText = when (entry.stepWorked) {
                            1 -> "Step 1 (keyframe flush)"
                            2 -> "Step 2 (surface recreate)"
                            3 -> "Step 3 (SW fallback)"
                            else -> "Failed"
                        }
                        Text(
                            text = "${fmt.format(Date(entry.timestampMs))} · ${entry.fileTitle} · ${entry.videoCodec} → $stepText",
                            color = colors.onBackground,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 3.dp),
                        )
                        if (entry.note.isNotBlank()) {
                            Text(
                                text = "${entry.deviceModel} (API ${entry.androidApi}) · ${entry.note}",
                                color = colors.secondaryText,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        SectionTitle("Smart Reframe")

        SettingCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Crop-map cache", color = colors.onBackground, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(
                        if (cropMapCount == 0) {
                            "No saved crop maps yet. A crop map lets a replayed movie follow faces with detection off. Stored on this phone only."
                        } else {
                            "$cropMapCount saved crop map${if (cropMapCount == 1) "" else "s"} · ${formatCropMapSize(cropMapBytes)}. Replays use the map with detection off. Stored on this phone only."
                        },
                        color = colors.secondaryText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
                if (cropMapCount > 0) {
                    Spacer(Modifier.height(0.dp))
                    Text(
                        text = "Clear",
                        color = colors.accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                cropMapStore.clearAll()
                                cropMapVersion++
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        SectionTitle("Updates")

        SettingCard {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Check for updates", color = colors.onBackground, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text(
                    "Looks up the latest release on GitHub. New versions install over this one.",
                    color = colors.secondaryText,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 3.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Check now",
                    color = colors.onAccent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent)
                        .clickable { onCheckForUpdate() }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        SectionTitle("About")

        SettingCard {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Cine Portrait", color = colors.onBackground, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text("Version 1.0.2 · in-app updates", color = colors.secondaryText, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
                Spacer(Modifier.height(10.dp))
                Text(
                    "Your videos stay on this phone. There is no account and no sign-up. Movies are never uploaded. Analysis runs on the device. No ads. Online subtitle search is optional: it sends only your search text to MySubs.org and downloads a subtitle only when you tap one.",
                    color = colors.secondaryText,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun SettingCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CineTheme.colors.surface),
    ) { content() }
}

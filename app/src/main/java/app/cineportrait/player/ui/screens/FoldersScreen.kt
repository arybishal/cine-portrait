package app.cineportrait.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cineportrait.player.data.MediaLibrary
import app.cineportrait.player.data.VideoItem
import app.cineportrait.player.ui.components.VideoThumbnail
import app.cineportrait.player.ui.components.formatDuration
import app.cineportrait.player.ui.components.formatSize
import app.cineportrait.player.ui.elements.cardClickAndLongPress
import app.cineportrait.player.ui.theme.CineTheme

/**
 * Folders tab: only folders that contain videos are listed (folders are built from the
 * scanned videos). Tap a folder to see its videos.
 */
@Composable
fun FoldersScreen(
    glass: Boolean,
    videos: List<VideoItem>?,
    onPlay: (VideoItem) -> Unit,
    onRescan: () -> Unit,
    onLongPress: (VideoItem, Offset) -> Unit,
) {
    val colors = CineTheme.colors
    var openFolderId by rememberSaveable { mutableStateOf<Long?>(null) }
    val folders = if (videos != null) MediaLibrary.folders(videos) else emptyList()
    val openFolder = folders.firstOrNull { it.id == openFolderId }

    BackHandler(enabled = openFolderId != null) { openFolderId = null }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 120.dp),
    ) {
        item {
            Box(Modifier.statusBarsPadding()) {
                if (openFolder != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { openFolderId = null }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back to folders", tint = colors.onBackground)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(openFolder.name, color = colors.onBackground, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${openFolder.videos.size} ${if (openFolder.videos.size == 1) "video" else "videos"} · ${formatSize(openFolder.totalSizeBytes)}",
                                color = colors.secondaryText,
                                fontSize = 13.sp,
                            )
                        }
                    }
                } else {
                    ScreenHeader(title = "Folders", subtitle = "Only folders with videos")
                }
            }
        }
        when {
            videos == null -> {
                items(4) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .height(76.dp)
                            .background(colors.track, RoundedCornerShape(20.dp))
                    )
                }
            }
            openFolder != null -> {
                items(openFolder.videos, key = { it.uri.toString() }) { video ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(colors.surface)
                            .cardClickAndLongPress(
                                onClick = { onPlay(video) },
                                onLongPress = { offset -> onLongPress(video, offset) },
                            )
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width(96.dp).height(56.dp).clip(RoundedCornerShape(14.dp))) {
                            VideoThumbnail(video = video, modifier = Modifier.fillMaxSize())
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(video.title, color = colors.onBackground, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(2.dp))
                            val containerPart = video.probe?.container?.let { " · $it" }.orEmpty()
                            val badgePart = video.preflight?.badge?.label?.let { " · $it" }.orEmpty()
                            Text(
                                "${formatDuration(video.durationMs)} · ${video.resolutionLabel}$containerPart · ${formatSize(video.sizeBytes)}$badgePart",
                                color = colors.secondaryText,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            folders.isEmpty() -> {
                item {
                    EmptyState(
                        title = "No folders with videos",
                        message = "Only folders that contain videos are shown.",
                        glass = glass,
                        actionLabel = "Scan again",
                        onAction = onRescan,
                    )
                }
            }
            else -> {
                items(folders, key = { it.id }) { folder ->
                    FolderSummaryRow(
                        folder = folder,
                        glass = glass,
                        onClick = { openFolderId = folder.id },
                    )
                }
            }
        }
    }
}

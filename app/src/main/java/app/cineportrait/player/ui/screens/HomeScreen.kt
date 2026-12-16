package app.cineportrait.player.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cineportrait.player.data.Classification
import app.cineportrait.player.data.FolderItem
import app.cineportrait.player.data.MediaLibrary
import app.cineportrait.player.data.ResumeStore
import app.cineportrait.player.data.VideoItem
import app.cineportrait.player.ui.components.VideoThumbnail
import app.cineportrait.player.ui.components.formatDuration
import app.cineportrait.player.ui.components.formatSize
import app.cineportrait.player.ui.elements.CinePrimaryButton
import app.cineportrait.player.ui.elements.CineProgressLine
import app.cineportrait.player.ui.elements.CineBadge
import app.cineportrait.player.ui.elements.cardClickAndLongPress
import app.cineportrait.player.ui.theme.CineTheme

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    onSettings: (() -> Unit)? = null,
    glass: Boolean = true,
) {
    val colors = CineTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.onBackground, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            if (subtitle != null) {
                Text(subtitle, color = colors.secondaryText, fontSize = 13.sp)
            }
        }
        if (onSettings != null) {
            IconButton(onClick = onSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = colors.onBackground)
            }
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    glass: Boolean,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = CineTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 48.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, color = colors.onBackground, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(message, color = colors.secondaryText, fontSize = 14.sp)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            CinePrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
private fun SkeletonBox(modifier: Modifier) {
    Box(modifier.background(Color(0xFFE3E9EC), RoundedCornerShape(24.dp)))
}

@Composable
fun HomeScreen(
    glass: Boolean,
    videos: List<VideoItem>?,
    resumeStore: ResumeStore,
    onPlay: (VideoItem) -> Unit,
    onOpenSettings: () -> Unit,
    onRescan: () -> Unit,
    onLongPress: (VideoItem, Offset) -> Unit,
) {
    val colors = CineTheme.colors
    val list = videos
    val continueWatching = if (list != null) resumeStore.continueWatching(list) else emptyList()
    val reels = list?.filter { it.classification == Classification.REEL }.orEmpty()
    val folders = if (list != null) MediaLibrary.folders(list).take(5) else emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 120.dp),
    ) {
        item {
            Box(Modifier.statusBarsPadding()) {
                ScreenHeader(
                    title = "Cine Portrait",
                    subtitle = "सिने पोर्ट्रेट · watch in portrait",
                    onSettings = onOpenSettings,
                    glass = glass,
                )
            }
        }
        if (list == null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SkeletonBox(Modifier.fillMaxWidth().height(28.dp).width(160.dp))
                    SkeletonBox(Modifier.fillMaxWidth().aspectRatio(2.1f))
                    SkeletonBox(Modifier.fillMaxWidth().height(64.dp))
                    SkeletonBox(Modifier.fillMaxWidth().height(64.dp))
                }
            }
        } else if (list.isEmpty()) {
            item {
                EmptyState(
                    title = "No videos found",
                    message = "Add videos to your phone, then scan again.",
                    glass = glass,
                    actionLabel = "Scan again",
                    onAction = onRescan,
                )
            }
        } else {
            if (continueWatching.isNotEmpty()) {
                item {
                    SectionTitle("Continue watching")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(continueWatching, key = { it.first.uri.toString() }) { (video, entry) ->
                            ContinueCard(
                                video = video,
                                positionMs = entry.positionMs,
                                durationMs = entry.durationMs,
                                glass = glass,
                                onClick = { onPlay(video) },
                                onLongPress = { offset -> onLongPress(video, offset) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            if (reels.isNotEmpty()) {
                item {
                    SectionTitle("New in Reels")
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(reels, key = { it.uri.toString() }) { video ->
                            ReelCard(
                                video = video,
                                glass = glass,
                                onClick = { onPlay(video) },
                                onLongPress = { offset -> onLongPress(video, offset) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            if (folders.isNotEmpty()) {
                item { SectionTitle("Recent folders") }
                items(folders, key = { it.id }) { folder ->
                    FolderSummaryRow(folder = folder, glass = glass)
                }
            }
            if (continueWatching.isEmpty() && reels.isEmpty() && folders.isEmpty()) {
                item {
                    EmptyState(
                        title = "Your library is ready",
                        message = "Videos longer than 2 minutes in landscape show in Movies.",
                        glass = glass,
                    )
                }
            }
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text = text,
        color = CineTheme.colors.onBackground,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 14.dp, bottom = 10.dp),
    )
}

@Composable
private fun ContinueCard(
    video: VideoItem,
    positionMs: Long,
    durationMs: Long,
    glass: Boolean,
    onClick: () -> Unit,
    onLongPress: (Offset) -> Unit,
) {
    val colors = CineTheme.colors
    val remaining = (durationMs - positionMs).coerceAtLeast(0L)
    Column(
        modifier = Modifier
            .width(210.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surface)
            .cardClickAndLongPress(onClick = onClick, onLongPress = onLongPress)
            .padding(10.dp),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(18.dp))) {
            VideoThumbnail(video = video, modifier = Modifier.fillMaxSize())
            CineBadge(
                text = formatDuration(remaining) + " left",
                glass = glass,
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            video.title,
            color = colors.onBackground,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        CineProgressLine(
            fraction = if (durationMs > 0) positionMs.toFloat() / durationMs else 0f,
            modifier = Modifier.fillMaxWidth().height(4.dp),
        )
    }
}

@Composable
private fun ReelCard(
    video: VideoItem,
    glass: Boolean,
    onClick: () -> Unit,
    onLongPress: (Offset) -> Unit,
) {
    val colors = CineTheme.colors
    Column(
        modifier = Modifier
            .width(124.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .cardClickAndLongPress(onClick = onClick, onLongPress = onLongPress)
            .padding(6.dp),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(9f / 15f).clip(RoundedCornerShape(16.dp))) {
            VideoThumbnail(video = video, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(6.dp))
        Text(
            video.title,
            color = colors.onBackground,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun FolderSummaryRow(folder: FolderItem, glass: Boolean, onClick: (() -> Unit)? = null) {
    val colors = CineTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val thumb = folder.thumbnailVideo
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp))) {
            if (thumb != null) {
                VideoThumbnail(video = thumb, modifier = Modifier.fillMaxSize())
            } else {
                Box(Modifier.fillMaxSize().background(colors.track))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(folder.name, color = colors.onBackground, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${folder.videos.size} ${if (folder.videos.size == 1) "video" else "videos"} · ${formatSize(folder.totalSizeBytes)}",
                color = colors.secondaryText,
                fontSize = 13.sp,
            )
        }
    }
}

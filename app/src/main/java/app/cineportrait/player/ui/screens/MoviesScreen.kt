package app.cineportrait.player.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cineportrait.player.data.Classification
import app.cineportrait.player.data.VideoItem
import app.cineportrait.player.data.VideoSource
import app.cineportrait.player.player.LibraryBadge
import app.cineportrait.player.ui.components.VideoThumbnail
import app.cineportrait.player.ui.components.formatDuration
import app.cineportrait.player.ui.elements.CineBadge
import app.cineportrait.player.ui.elements.CinePrimaryButton
import app.cineportrait.player.ui.elements.cardClickAndLongPress
import app.cineportrait.player.ui.theme.CineTheme

@Composable
fun MoviesScreen(
    glass: Boolean,
    videos: List<VideoItem>?,
    onPlay: (VideoItem) -> Unit,
    onRescan: () -> Unit,
    onImport: () -> Unit,
    onLongPress: (VideoItem, Offset) -> Unit,
) {
    val colors = CineTheme.colors
    val movies = videos?.filter { it.classification == Classification.MOVIE }.orEmpty()
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 120.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(span = { GridItemSpan(2) }) {
            Box(Modifier.statusBarsPadding()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        ScreenHeader(title = "Movies", subtitle = "Landscape films · portrait playback")
                    }
                    CinePrimaryButton(
                        text = "Import",
                        onClick = onImport,
                        modifier = Modifier.height(40.dp),
                    )
                }
            }
        }
        if (videos == null) {
            items(4) { index ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 11f)
                        .background(colors.track, RoundedCornerShape(24.dp))
                )
            }
        } else if (movies.isEmpty()) {
            item(span = { GridItemSpan(2) }) {
                EmptyState(
                    title = "No movies yet",
                    message = "Import a landscape video, or scan again. Videos longer than 2 minutes appear here.",
                    glass = glass,
                    actionLabel = "Import a video",
                    onAction = onImport,
                )
            }
        } else {
            items(movies, key = { it.key }) { video ->
                MovieCard(
                    video = video,
                    glass = glass,
                    onClick = { onPlay(video) },
                    onLongPress = { offset -> onLongPress(video, offset) },
                )
            }
        }
    }
}

@Composable
private fun MovieCard(
    video: VideoItem,
    glass: Boolean,
    onClick: () -> Unit,
    onLongPress: (Offset) -> Unit,
) {
    val colors = CineTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surface)
            .cardClickAndLongPress(onClick = onClick, onLongPress = onLongPress)
            .padding(8.dp),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 11f).clip(RoundedCornerShape(18.dp))) {
            VideoThumbnail(video = video, modifier = Modifier.fillMaxSize())
            CineBadge(
                text = video.resolutionLabel,
                glass = glass,
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
            )
            if (video.probe?.hasDualAudio == true) {
                CineBadge(
                    text = "Dual audio",
                    glass = glass,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                )
            } else if (video.probe?.hasEmbeddedSubtitles == true) {
                CineBadge(
                    text = "Sub",
                    glass = glass,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                )
            }
            val topBadge = when {
                !video.available -> "Missing file"
                video.preflight != null -> video.preflight.badge.label
                video.source == VideoSource.COPIED -> "Copied in"
                video.source == VideoSource.IMPORTED -> "Reference"
                else -> null
            }
            if (topBadge != null) {
                CineBadge(
                    text = topBadge,
                    glass = glass,
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = video.title,
            color = colors.onBackground,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Row(
            Modifier.padding(horizontal = 4.dp).padding(top = 2.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val containerTag = video.probe?.container?.let { "$it · " }.orEmpty()
            Text(
                "$containerTag${formatDuration(video.durationMs)}",
                color = colors.secondaryText,
                fontSize = 12.sp,
                maxLines = 1,
            )
            Text(
                video.folderName,
                color = colors.secondaryText,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

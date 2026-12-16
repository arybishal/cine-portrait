package app.cineportrait.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import app.cineportrait.player.data.Classification
import app.cineportrait.player.data.VideoItem
import app.cineportrait.player.player.CineRenderersFactory
import app.cineportrait.player.ui.components.VideoCrop
import app.cineportrait.player.ui.components.VideoSurface
import app.cineportrait.player.ui.components.VideoThumbnail
import app.cineportrait.player.ui.components.formatDuration
import app.cineportrait.player.ui.elements.CineBadge
import app.cineportrait.player.ui.elements.CineProgressLine
import app.cineportrait.player.ui.elements.PlayPauseButton
import kotlinx.coroutines.delay

/**
 * Full-screen Reels feed. Swipe up/down exists ONLY here; the movie player keeps
 * volume/brightness on vertical swipes. Off-screen pages pause their player; only
 * the current page and the next one are prepared (low-end budget).
 */
@Composable
fun ReelsScreen(
    glass: Boolean,
    videos: List<VideoItem>?,
    onLongPress: (VideoItem, Offset) -> Unit,
) {
    val colors = app.cineportrait.player.ui.theme.CineTheme.colors
    val reels = videos?.filter { it.classification == Classification.REEL && it.available }.orEmpty()
    if (videos != null && reels.isEmpty()) {
        Box(Modifier.fillMaxSize().background(colors.background)) {
            Box(Modifier.statusBarsPadding()) {
                ScreenHeader(title = "Reels", subtitle = "Portrait clips · downloaded only")
            }
            EmptyState(
                title = "No portrait clips yet",
                message = "Downloaded portrait clips and imported portrait videos appear here. Camera videos stay out unless you move them here.",
                glass = glass,
            )
        }
        return
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { reels.size })
    val currentPage by remember { derivedStateOf { pagerState.currentPage } }
    LaunchedEffect(reels.size) {
        if (pagerState.currentPage >= reels.size && reels.isNotEmpty()) {
            pagerState.scrollToPage(reels.size - 1)
        }
    }

    if (videos == null) {
        Box(Modifier.fillMaxSize().background(colors.track))
        return
    }

    VerticalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(0.dp),
    ) { page ->
        val video = reels[page]
        ReelPage(
            video = video,
            active = page == currentPage,
            prepared = kotlin.math.abs(page - currentPage) <= 1,
            glass = glass,
            onLongPress = onLongPress,
        )
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun ReelPage(
    video: VideoItem,
    active: Boolean,
    prepared: Boolean,
    glass: Boolean,
    onLongPress: (VideoItem, Offset) -> Unit,
) {
    if (!prepared) {
        // Neighbour placeholders: no player, no decoding.
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            VideoThumbnail(video = video, modifier = Modifier.fillMaxSize())
        }
        return
    }

    val context = LocalContext.current
    val player = remember(video.uri) {
        ExoPlayer.Builder(context, CineRenderersFactory(context)).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            setMediaItem(MediaItem.fromUri(video.uri))
            playWhenReady = false
            prepare()
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    LaunchedEffect(player, active) {
        if (active) {
            player.seekTo(0)
            player.playWhenReady = true
        } else {
            player.playWhenReady = false
            player.pause()
        }
    }

    var playing by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(video.durationMs.coerceAtLeast(1L)) }
    LaunchedEffect(player) {
        while (true) {
            playing = player.isPlaying
            positionMs = player.currentPosition.coerceAtLeast(0L)
            val d = player.duration
            if (d != C.TIME_UNSET && d > 0) durationMs = d
            delay(250)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        if (player.isPlaying) player.pause() else player.play()
                    },
                    onLongPress = { offset -> onLongPress(video, offset) },
                )
            },
    ) {
        VideoSurface(
            player = player,
            crop = VideoCrop.COVER,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp),
        ) {
            CineBadge(text = "Reels · swipe up for next · long-press for options", glass = glass)
        }

        if (!playing) {
            PlayPauseButton(
                glass = glass,
                isPlaying = false,
                onClick = { player.play() },
                modifier = Modifier.align(Alignment.Center),
            )
        }

        Text(
            text = video.title,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, bottom = 104.dp),
        )

        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 88.dp),
        ) {
            CineProgressLine(
                fraction = if (durationMs > 0) positionMs.toFloat() / durationMs else 0f,
                modifier = Modifier.fillMaxWidth().height(3.dp),
            )
        }

        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 72.dp),
        ) {
            Text(formatDuration(video.durationMs), color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
        }
    }
}

package app.cineportrait.player.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer

enum class VideoCrop { COVER, FIT }

/**
 * Shared video surface for both the movie player and the Reels feed. The same
 * TextureView/ExoPlayer surface is reused; only the crop differs.
 *
 * [focusX]/[focusY] move the portrait crop centre in source-normalised
 * coordinates (0..1) for Smart Reframe; 0.5/0.5 is centred.
 * [onTextureReady] hands the TextureView to the reframe analyser for
 * downscaled frame sampling.
 *
 * Incrementing [surfaceGeneration] cleanly detaches and recreates the TextureView
 * (used by Watchdog Step 2). [onFrameRendered] fires on every presented frame so
 * the pause->sound-only watchdog knows picture output is genuinely advancing.
 */
@OptIn(UnstableApi::class)
@Composable
fun VideoSurface(
    player: ExoPlayer,
    crop: VideoCrop,
    zoom: Float = 1f,
    focusX: Float = 0.5f,
    focusY: Float = 0.5f,
    surfaceGeneration: Int = 0,
    onFrameRendered: () -> Unit = {},
    onTextureReady: ((TextureView?) -> Unit)? = null,
    onVideoSize: ((Int, Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var videoW by remember { mutableIntStateOf(player.videoSize.width) }
    var videoH by remember { mutableIntStateOf(player.videoSize.height) }
    var viewW by remember { mutableIntStateOf(0) }
    var viewH by remember { mutableIntStateOf(0) }
    var textureView by remember { mutableStateOf<TextureView?>(null) }
    val currentOnFrame by rememberUpdatedState(onFrameRendered)
    val currentOnTextureReady by rememberUpdatedState(onTextureReady)
    val currentOnVideoSize by rememberUpdatedState(onVideoSize)

    DisposableEffect(player) {
        val currentSize = player.videoSize
        if (currentSize.width > 0 && currentSize.height > 0) {
            videoW = currentSize.width
            videoH = currentSize.height
            currentOnVideoSize?.invoke(videoW, videoH)
        }
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                videoW = videoSize.width
                videoH = videoSize.height
                if (videoSize.width > 0 && videoSize.height > 0) {
                    currentOnVideoSize?.invoke(videoSize.width, videoSize.height)
                }
            }

            override fun onRenderedFirstFrame() {
                currentOnFrame()
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    key(player, surfaceGeneration) {
        DisposableEffect(player, surfaceGeneration) {
            onDispose {
                currentOnTextureReady?.invoke(null)
                textureView?.let { tv ->
                    runCatching { tv.surfaceTexture?.setOnFrameAvailableListener(null) }
                    runCatching { player.clearVideoSurface() }
                }
            }
        }

        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                TextureView(ctx).also { tv ->
                    tv.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        private var surface: android.view.Surface? = null

                        override fun onSurfaceTextureAvailable(
                            surfaceTexture: SurfaceTexture,
                            width: Int,
                            height: Int,
                        ) {
                            viewW = width
                            viewH = height
                            surfaceTexture.setDefaultBufferSize(
                                width.coerceAtLeast(1),
                                height.coerceAtLeast(1),
                            )
                            val surf = android.view.Surface(surfaceTexture)
                            surface = surf
                            surfaceTexture.setOnFrameAvailableListener { currentOnFrame() }
                            player.setVideoSurface(surf)
                        }

                        override fun onSurfaceTextureSizeChanged(
                            surfaceTexture: SurfaceTexture,
                            width: Int,
                            height: Int,
                        ) {
                            viewW = width
                            viewH = height
                        }

                        override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                            surface?.let { s ->
                                runCatching { player.clearVideoSurface(s) }
                                runCatching { s.release() }
                            }
                            surface = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) {
                            currentOnFrame()
                        }
                    }
                    tv.addOnLayoutChangeListener { _, l, t, r, b, _, _, _, _ ->
                        viewW = r - l
                        viewH = b - t
                    }
                    textureView = tv
                    currentOnTextureReady?.invoke(tv)
                }
            },
        )
    }

    LaunchedEffect(textureView, videoW, videoH) {
        val tv = textureView ?: return@LaunchedEffect
        if (videoW > 0 && videoH > 0) runCatching { tv.surfaceTexture?.setDefaultBufferSize(videoW, videoH) }
    }

    LaunchedEffect(textureView, videoW, videoH, viewW, viewH, crop, zoom, focusX, focusY, surfaceGeneration) {
        val tv = textureView ?: return@LaunchedEffect
        if (videoW <= 0 || videoH <= 0 || viewW <= 0 || viewH <= 0) return@LaunchedEffect
        val sx = viewW.toFloat() / videoW
        val sy = viewH.toFloat() / videoH
        val base = if (crop == VideoCrop.FIT) minOf(sx, sy) else maxOf(sx, sy)
        val total = base * zoom.coerceIn(1f, 3f)
        val scaleX = total / sx
        val scaleY = total / sy
        val matrix = Matrix()
        matrix.setScale(scaleX, scaleY)
        if (crop == VideoCrop.FIT) {
            matrix.postTranslate(viewW / 2f - scaleX * viewW / 2f, viewH / 2f - scaleY * viewH / 2f)
        } else {
            val fx = focusX.coerceIn(0f, 1f) * viewW
            val fy = focusY.coerceIn(0f, 1f) * viewH
            matrix.postTranslate(viewW / 2f - fx * scaleX, viewH / 2f - fy * scaleY)
        }
        tv.setTransform(matrix)
    }
}

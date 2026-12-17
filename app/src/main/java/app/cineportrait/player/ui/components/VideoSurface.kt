package app.cineportrait.player.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.view.Choreographer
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
import app.cineportrait.player.reframe.CropPose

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
 *
 * When [cropPoseProvider] is non-null, the crop transform is recomputed every
 * frame from the provider (smooth, no Compose recomposition). Otherwise the
 * static [focusX]/[focusY]/[zoom] params are used.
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
    cropPoseProvider: (() -> CropPose)? = null,
    followMode: Boolean = false,
    userZoom: Float = 1f,
) {
    var videoW by remember { mutableIntStateOf(player.videoSize.width) }
    var videoH by remember { mutableIntStateOf(player.videoSize.height) }
    var viewW by remember { mutableIntStateOf(0) }
    var viewH by remember { mutableIntStateOf(0) }
    var textureView by remember { mutableStateOf<TextureView?>(null) }
    val currentOnFrame by rememberUpdatedState(onFrameRendered)
    val currentOnTextureReady by rememberUpdatedState(onTextureReady)
    val currentOnVideoSize by rememberUpdatedState(onVideoSize)
    val currentProvider by rememberUpdatedState(cropPoseProvider)
    val currentFollow by rememberUpdatedState(followMode)
    val currentUserZoom by rememberUpdatedState(userZoom)
    val lastAppliedKey = remember { mutableStateOf<String?>(null) }

    fun applyTransform(tv: TextureView) {
        val vw = videoW
        val vh = videoH
        val vw2 = viewW
        val vh2 = viewH
        if (vw <= 0 || vh <= 0 || vw2 <= 0 || vh2 <= 0) return
        val pose = currentProvider?.invoke()
        val fx: Float
        val fy: Float
        val zoomTotal: Float
        if (pose != null) {
            fx = pose.x
            fy = pose.y
            zoomTotal = (currentUserZoom * pose.zoom).coerceIn(1f, 3f)
        } else {
            fx = focusX
            fy = focusY
            zoomTotal = zoom
        }
        val key = "$fx,$fy,$zoomTotal,$vw,$vh,$vw2,$vh2,$crop"
        if (lastAppliedKey.value == key) return
        lastAppliedKey.value = key
        val sx = vw2.toFloat() / vw
        val sy = vh2.toFloat() / vh
        val base = if (crop == VideoCrop.FIT) minOf(sx, sy) else maxOf(sx, sy)
        val total = base * zoomTotal.coerceIn(1f, 3f)
        val scaleX = total / sx
        val scaleY = total / sy
        val matrix = Matrix()
        matrix.setScale(scaleX, scaleY)
        if (crop == VideoCrop.FIT) {
            matrix.postTranslate(vw2 / 2f - scaleX * vw2 / 2f, vh2 / 2f - scaleY * vh2 / 2f)
        } else {
            val fxp = fx.coerceIn(0f, 1f) * vw2
            val fyp = fy.coerceIn(0f, 1f) * vh2
            matrix.postTranslate(vw2 / 2f - fxp * scaleX, vh2 / 2f - fyp * scaleY)
        }
        tv.setTransform(matrix)
    }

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

    // Static transform path (no per-frame provider).
    LaunchedEffect(textureView, videoW, videoH, viewW, viewH, crop, zoom, focusX, focusY, surfaceGeneration) {
        if (currentProvider != null) return@LaunchedEffect
        val tv = textureView ?: return@LaunchedEffect
        applyTransform(tv)
    }

    // Per-frame transform path when a crop pose provider is supplied.
    DisposableEffect(cropPoseProvider) {
        val provider = cropPoseProvider ?: return@DisposableEffect onDispose { }
        val choreo = Choreographer.getInstance()
        var running = true
        val cb = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!running) return
                textureView?.let { applyTransform(it) }
                choreo.postFrameCallbackDelayed(this, 33)
            }
        }
        choreo.postFrameCallbackDelayed(cb, 33)
        onDispose {
            running = false
            choreo.removeFrameCallback(cb)
        }
    }
}

package app.cineportrait.player.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import android.net.Uri
import android.os.SystemClock
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.Log
import android.util.Rational
import android.view.HapticFeedbackConstants
import android.view.TextureView
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.analytics.AnalyticsListener
import app.cineportrait.player.R
import app.cineportrait.player.data.MovieMemory
import app.cineportrait.player.data.MovieMemoryStore
import app.cineportrait.player.data.ResumeStore
import app.cineportrait.player.data.SubtitleHit
import app.cineportrait.player.data.SubtitleSearchClient
import app.cineportrait.player.data.SubtitleStorage
import app.cineportrait.player.data.SubtitleTitle
import app.cineportrait.player.data.VideoItem
import app.cineportrait.player.library.MediaProbe
import app.cineportrait.player.player.AbRepeat
import app.cineportrait.player.player.CineRenderersFactory
import app.cineportrait.player.player.DeviceCodecCapabilities
import app.cineportrait.player.player.LibraryBadge
import app.cineportrait.player.player.PlaybackWatchdog
import app.cineportrait.player.player.PreflightChecker
import app.cineportrait.player.player.RecoveryLogStore
import app.cineportrait.player.player.SleepTimerState
import app.cineportrait.player.player.SubtitleCue
import app.cineportrait.player.player.SubtitleParser
import app.cineportrait.player.player.VideoDecodePath
import app.cineportrait.player.player.WatchdogAction
import app.cineportrait.player.reframe.CropController
import app.cineportrait.player.reframe.CropGeometry
import app.cineportrait.player.reframe.CropMapCodec
import app.cineportrait.player.reframe.CropMapEntry
import app.cineportrait.player.reframe.CropMapStore
import app.cineportrait.player.reframe.CropMapValidation
import app.cineportrait.player.reframe.CropPose
import app.cineportrait.player.reframe.FaceAnalyzer
import app.cineportrait.player.reframe.ReframeMode
import app.cineportrait.player.reframe.ReframeStats
import app.cineportrait.player.reframe.ReframeTargetPicker
import app.cineportrait.player.reframe.VoiceActivityTap
import app.cineportrait.player.reframe.VoiceActivityTracker
import app.cineportrait.player.settings.SettingsStore
import app.cineportrait.player.ui.components.VideoCrop
import app.cineportrait.player.ui.components.VideoSurface
import app.cineportrait.player.ui.components.formatDuration
import app.cineportrait.player.ui.elements.CineBadge
import app.cineportrait.player.ui.elements.CineBottomSheet
import app.cineportrait.player.ui.elements.CinePrimaryButton
import app.cineportrait.player.ui.elements.CineSeekBar
import app.cineportrait.player.ui.elements.CineSlider
import app.cineportrait.player.ui.elements.CineToggle
import app.cineportrait.player.ui.elements.EdgeIndicator
import app.cineportrait.player.ui.elements.GlassCircleButton
import app.cineportrait.player.ui.elements.GlassPillButton
import app.cineportrait.player.ui.elements.GlassSurface
import app.cineportrait.player.ui.elements.LocalGlassBackdrop
import app.cineportrait.player.ui.elements.PlayPauseButton
import app.cineportrait.player.ui.elements.SheetOptionRow
import app.cineportrait.player.ui.elements.SheetTitle
import app.cineportrait.player.ui.theme.CineTheme
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class PlayerSheet { REFRAME, AUDIO, SUBTITLES, MORE }

private enum class GestureMode { NONE, SEEK, BRIGHTNESS, VOLUME, PINCH, PAN }

private enum class IndicatorKind { BRIGHTNESS, VOLUME }

private data class EdgeIndicatorState(val fraction: Float, val kind: IndicatorKind)

private data class SeekRipple(val forward: Boolean, val id: Int)

private data class TrackOption(
    val group: Tracks.Group,
    val trackIndex: Int,
    val label: String,
)

private data class RawCue(val text: String, val atPosMs: Long)

private const val SUB_MAX_BYTES = 2 * 1024 * 1024

private fun trackLabel(format: androidx.media3.common.Format, fallback: String): String {
    val label = format.label?.takeIf { it.isNotBlank() }
    val lang = format.language?.takeIf { it.isNotBlank() && it != "und" }?.let {
        Locale.forLanguageTag(it).displayLanguage.takeIf { name -> name.isNotBlank() && name != it } ?: it
    }
    return listOfNotNull(label, lang).distinct().joinToString(" · ").ifBlank { fallback }
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    video: VideoItem,
    glass: Boolean,
    settings: SettingsStore,
    resumeStore: ResumeStore,
    recoveryStore: RecoveryLogStore,
    cropMapStore: CropMapStore,
    movieMemoryStore: MovieMemoryStore,
    onBack: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val colors = CineTheme.colors

    val startMemory = remember(video.key) { movieMemoryStore.get(video.key) }
    var movieMemory by remember(video.key) { mutableStateOf(startMemory) }
    fun rememberMemory(transform: (MovieMemory) -> MovieMemory) {
        val updated = transform(movieMemory)
        movieMemory = updated
        movieMemoryStore.put(video.key, updated)
    }

    // Ensure probe + preflight are available even if launched before background library probing completed.
    var probeInfo by remember(video.uri) { mutableStateOf(video.probe) }
    var preflight by remember(video.uri) { mutableStateOf(video.preflight) }
    var forceSoftwareVideo by remember(video.uri) {
        mutableStateOf(
            recoveryStore.shouldForceSoftwareVideo(video.key) ||
                video.preflight?.videoPath == VideoDecodePath.SW_FFMPEG
        )
    }

    LaunchedEffect(video.uri) {
        if (probeInfo == null || preflight == null) {
            val resolvedProbe = probeInfo ?: withContext(Dispatchers.IO) {
                MediaProbe.probe(context, video.uri, video.title, video.width, video.height)
            }
            val caps = withContext(Dispatchers.IO) { DeviceCodecCapabilities.snapshot() }
            val evaluated = PreflightChecker.evaluate(
                probe = resolvedProbe,
                caps = caps,
                forceSoftwareVideo = recoveryStore.shouldForceSoftwareVideo(video.key),
            )
            probeInfo = resolvedProbe
            preflight = evaluated
            if (evaluated.videoPath == VideoDecodePath.SW_FFMPEG && !forceSoftwareVideo) {
                forceSoftwareVideo = true
            }
        }
    }

    var playerEpoch by remember(video.uri) { mutableIntStateOf(0) }
    var surfaceGeneration by remember(video.uri) { mutableIntStateOf(0) }

    val voiceTap = remember(video.uri) { VoiceActivityTap() }
    val player = remember(video.uri, playerEpoch) {
        ExoPlayer.Builder(context, CineRenderersFactory(context, forceSoftwareVideo, voiceTap)).build()
    }
    val watchdog = remember(video.uri) {
        PlaybackWatchdog(initialNowMs = SystemClock.elapsedRealtime())
    }

    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(video.durationMs) }
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsKey by remember { mutableIntStateOf(0) }
    var sheet by remember { mutableStateOf<PlayerSheet?>(null) }
    var zoom by remember(video.uri) { mutableFloatStateOf(startMemory.zoom.coerceIn(1f, 3f)) }
    var reframeMode by remember(video.uri) {
        mutableStateOf(runCatching { ReframeMode.valueOf(startMemory.reframeMode) }.getOrNull() ?: ReframeMode.SPEAKER)
    }
    var followStrength by remember(video.uri) { mutableFloatStateOf(settings.followStrength.value) }
    var cropPose by remember(video.uri) { mutableStateOf(CropPose()) }
    var textureView by remember(video.uri) { mutableStateOf<TextureView?>(null) }
    var videoW by remember(video.uri) { mutableIntStateOf(0) }
    var videoH by remember(video.uri) { mutableIntStateOf(0) }
    var cropMap by remember(video.uri) { mutableStateOf<List<CropMapEntry>?>(null) }
    var reframeStats by remember(video.uri) { mutableStateOf(ReframeStats()) }
    val mapSignature = remember(video.key, video.sizeBytes, video.durationMs) {
        cropMapStore.signatureFor(video.sizeBytes, video.durationMs)
    }
    var speed by remember(video.uri) { mutableFloatStateOf(startMemory.speed.coerceIn(0.25f, 3f)) }
    var cueText by remember { mutableStateOf("") }
    var rawCue by remember { mutableStateOf(RawCue("", 0L)) }
    var audioTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var textTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var hasActiveVideoTrack by remember { mutableStateOf(false) }
    var subtitlesEnabled by remember { mutableStateOf(false) }
    var externalSelected by remember(video.uri) { mutableStateOf(false) }
    var externalSubtitlePath by remember(video.uri) { mutableStateOf<String?>(null) }
    var externalSubtitleName by remember(video.uri) { mutableStateOf<String?>(null) }
    var externalCues by remember(video.uri) { mutableStateOf<List<SubtitleCue>>(emptyList()) }
    var subtitleDelayMs by remember(video.uri) { mutableLongStateOf(startMemory.subtitleDelayMs.coerceIn(-10_000L, 10_000L)) }
    var tracksRestored by remember(video.uri) { mutableStateOf(false) }
    var abRepeat by remember(video.uri) { mutableStateOf(AbRepeat()) }
    var sleepTimer by remember(video.uri) { mutableStateOf(SleepTimerState()) }
    var sleepRemainingMs by remember { mutableStateOf<Long?>(null) }
    var appInBackground by remember { mutableStateOf(false) }
    var hold2xActive by remember { mutableStateOf(false) }
    var showSubtitleSearch by remember { mutableStateOf(false) }
    var searchQuery by remember(video.uri) { mutableStateOf(video.title.substringBeforeLast('.')) }
    var searchBusy by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var titleHits by remember { mutableStateOf<List<SubtitleTitle>>(emptyList()) }
    var subtitleHits by remember { mutableStateOf<List<SubtitleHit>>(emptyList()) }
    var searchSelectedTitle by remember { mutableStateOf<SubtitleTitle?>(null) }
    val subtitleClient = remember { SubtitleSearchClient() }
    var seekPreview by remember { mutableStateOf<Long?>(null) }
    var ripple by remember { mutableStateOf<SeekRipple?>(null) }
    var rippleCounter by remember { mutableIntStateOf(0) }
    var edgeIndicator by remember { mutableStateOf<EdgeIndicatorState?>(null) }

    var activeVideoDecoder by remember(video.uri) { mutableStateOf<String?>(null) }
    var activeAudioDecoder by remember(video.uri) { mutableStateOf<String?>(null) }
    var recoveringMessage by remember { mutableStateOf<String?>(null) }
    var playbackErrorReason by remember(video.uri) { mutableStateOf<String?>(null) }

    val initialUnplayable = preflight?.badge == LibraryBadge.CANNOT_PLAY && !forceSoftwareVideo
    LaunchedEffect(preflight, forceSoftwareVideo) {
        val pf = preflight
        if (pf != null && pf.badge == LibraryBadge.CANNOT_PLAY && !forceSoftwareVideo) {
            playbackErrorReason = pf.reason
        }
    }

    fun showControls() {
        controlsVisible = true
        controlsKey++
    }

    fun doSeek(ms: Long) {
        val target = ms.coerceIn(0L, durationMs.coerceAtLeast(1L))
        player.seekTo(target)
        positionMs = target
    }

    fun onVideoFramePresented() {
        val recoveredStep = watchdog.onFrameRendered(SystemClock.elapsedRealtime())
        if (recoveringMessage != null) recoveringMessage = null
        if (recoveredStep != null) {
            player.setSeekParameters(SeekParameters.DEFAULT)
            val vCodec = probeInfo?.videoCodecLabel ?: "Unknown"
            val aCodec = preflight?.audioCodecSummary ?: "None"
            recoveryStore.logRecovery(
                fileTitle = video.title,
                videoCodec = vCodec,
                audioCodec = aCodec,
                stepWorked = recoveredStep,
                note = "Picture restored at ${formatDuration(player.currentPosition.coerceAtLeast(0L))}",
            )
            if (recoveredStep == 3) {
                onToast("Switched to software decoder for smooth picture")
            }
        }
    }

    // --- Player lifecycle (never release decoder on simple pause) -----------------------
    DisposableEffect(player, initialUnplayable) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                watchdog.onPlayingChanged(
                    playing = playing,
                    positionMs = player.currentPosition.coerceAtLeast(0L),
                    nowMs = SystemClock.elapsedRealtime(),
                )
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    if (sleepTimer.endOfMovie) {
                        Log.i("CinePlayer", "sleepTimer endOfMovie reached file=${video.title}")
                        sleepTimer = SleepTimerState()
                        sleepRemainingMs = null
                        onToast("End of movie · sleep timer cleared")
                    }
                    showControls()
                }
            }

            override fun onCues(cueGroup: CueGroup) {
                val text = cueGroup.cues.mapNotNull { it.text?.toString() }.joinToString("\n")
                rawCue = RawCue(text, player.currentPosition.coerceAtLeast(0L))
            }

            override fun onTracksChanged(tracks: Tracks) {
                val audio = mutableListOf<TrackOption>()
                val text = mutableListOf<TrackOption>()
                var videoSelected = false
                tracks.groups.forEach { group ->
                    when (group.type) {
                        C.TRACK_TYPE_VIDEO -> {
                            for (i in 0 until group.length) {
                                if (group.isTrackSupported(i) && group.isTrackSelected(i)) {
                                    videoSelected = true
                                }
                            }
                        }
                        C.TRACK_TYPE_AUDIO -> for (i in 0 until group.length) {
                            if (group.isTrackSupported(i)) {
                                audio += TrackOption(
                                    group, i,
                                    trackLabel(group.getTrackFormat(i), "Audio track ${audio.size + 1}"),
                                )
                            }
                        }
                        C.TRACK_TYPE_TEXT -> for (i in 0 until group.length) {
                            if (group.isTrackSupported(i)) {
                                text += TrackOption(
                                    group, i,
                                    trackLabel(group.getTrackFormat(i), "Subtitle ${text.size + 1}"),
                                )
                            }
                        }
                    }
                }
                hasActiveVideoTrack = videoSelected
                audioTracks = audio
                textTracks = text
                subtitlesEnabled = text.any { it.group.isTrackSelected(it.trackIndex) }
                if (!tracksRestored) {
                    tracksRestored = true
                    val mem = startMemory
                    val wantAudio = audio.firstOrNull {
                        it.group.mediaTrackGroup.id == mem.audioGroupId && it.trackIndex == mem.audioTrackIndex
                    }
                    if (wantAudio != null) {
                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                            .setOverrideForType(TrackSelectionOverride(wantAudio.group.mediaTrackGroup, wantAudio.trackIndex))
                            .build()
                    }
                    val wantText = if (externalSelected || mem.subtitlesOff) null
                    else text.firstOrNull { it.group.mediaTrackGroup.id == mem.textGroupId && it.trackIndex == mem.textTrackIndex }
                    if (externalSelected || mem.subtitlesOff) {
                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            .build()
                    } else if (wantText != null) {
                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                            .setOverrideForType(TrackSelectionOverride(wantText.group.mediaTrackGroup, wantText.trackIndex))
                            .build()
                    }
                    Log.i(
                        "CinePlayer",
                        "tracksRestored file=${video.title} audio=${wantAudio?.label ?: "default"} text=${if (externalSelected) "external" else if (mem.subtitlesOff) "off" else wantText?.label ?: "default"}",
                    )
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val pos = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: durationMs
                if (!forceSoftwareVideo && preflight?.badge != LibraryBadge.CANNOT_PLAY) {
                    resumeStore.save(video.uri, pos, dur)
                    recoveryStore.setForceSoftwareVideo(video.key, true)
                    recoveryStore.logRecovery(
                        fileTitle = video.title,
                        videoCodec = probeInfo?.videoCodecLabel ?: "Unknown",
                        audioCodec = preflight?.audioCodecSummary ?: "None",
                        stepWorked = 3,
                        note = "Auto-fallback after player error: ${error.errorCodeName}",
                    )
                    forceSoftwareVideo = true
                    playerEpoch++
                    onToast("Switched to software decoder")
                } else {
                    val codecName = probeInfo?.videoCodecLabel ?: "this video codec"
                    val containerName = probeInfo?.container ?: "file"
                    playbackErrorReason = "Cannot play $codecName ($containerName) on this phone: ${error.errorCodeName}."
                }
            }
        }

        val analytics = object : AnalyticsListener {
            override fun onVideoDecoderInitialized(
                eventTime: AnalyticsListener.EventTime,
                decoderName: String,
                initializedTimestampMs: Long,
                initializationDurationMs: Long,
            ) {
                activeVideoDecoder = decoderName
            }

            override fun onAudioDecoderInitialized(
                eventTime: AnalyticsListener.EventTime,
                decoderName: String,
                initializedTimestampMs: Long,
                initializationDurationMs: Long,
            ) {
                activeAudioDecoder = decoderName
            }

            override fun onVideoInputFormatChanged(
                eventTime: AnalyticsListener.EventTime,
                format: androidx.media3.common.Format,
                decoderReuseEvaluation: DecoderReuseEvaluation?,
            ) {
                hasActiveVideoTrack = true
            }

            override fun onRenderedFirstFrame(
                eventTime: AnalyticsListener.EventTime,
                output: Any,
                renderTimeMs: Long,
            ) {
                onVideoFramePresented()
            }
        }

        player.addListener(listener)
        player.addAnalyticsListener(analytics)
        if (!initialUnplayable) {
            player.setPlaybackSpeed(speed)
            if (externalSelected || startMemory.subtitlesOff) {
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
            }
            player.setMediaItem(MediaItem.fromUri(video.uri), resumeStore.position(video.uri))
            player.prepare()
            player.playWhenReady = true
        }
        onDispose {
            val pos = player.currentPosition.coerceAtLeast(0L)
            val dur = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: video.durationMs
            resumeStore.save(video.uri, pos, dur)
            player.removeAnalyticsListener(analytics)
            player.removeListener(listener)
            player.release()
        }
    }

    // Position ticker + periodic resume save + pause->sound-only watchdog.
    LaunchedEffect(player, playerEpoch) {
        var ticks = 0
        while (true) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            val d = player.duration
            if (d != C.TIME_UNSET && d > 0) durationMs = d
            if (player.isPlaying) {
                ticks++
                if (ticks % 4 == 0) resumeStore.save(video.uri, positionMs, durationMs)
            }
            val nowRt = SystemClock.elapsedRealtime()
            val sleepNow = sleepTimer
            if (sleepNow.isExpired(nowRt)) {
                sleepTimer = SleepTimerState()
                sleepRemainingMs = null
                if (player.isPlaying) player.pause()
                Log.i("CinePlayer", "sleepTimer expired paused posMs=$positionMs file=${video.title}")
                onToast("Sleep timer ended · paused")
            } else {
                sleepRemainingMs = sleepNow.remainingMs(nowRt)
            }
            abRepeat.loopTarget(positionMs)?.let { target ->
                Log.i("CinePlayer", "abLoop posMs=$positionMs -> ${target}ms file=${video.title}")
                player.seekTo(target)
                positionMs = target
            }
            val watchVideo = hasActiveVideoTrack && !appInBackground && preflight?.videoPath != VideoDecodePath.UNSUPPORTED
            when (val action = watchdog.tick(player.isPlaying && !appInBackground, watchVideo, positionMs, SystemClock.elapsedRealtime())) {
                is WatchdogAction.FlushAndSeekKeyframe -> {
                    recoveringMessage = "Recovering picture…"
                    player.setSeekParameters(SeekParameters.CLOSEST_SYNC)
                    val target = if (action.positionMs + 1L < durationMs) action.positionMs + 1L
                    else (action.positionMs - 1L).coerceAtLeast(0L)
                    player.seekTo(target)
                }
                is WatchdogAction.RecreateSurface -> {
                    recoveringMessage = "Reattaching video surface…"
                    surfaceGeneration++
                    player.setSeekParameters(SeekParameters.CLOSEST_SYNC)
                    player.seekTo(action.positionMs)
                }
                is WatchdogAction.SwitchToSoftwareDecoder -> {
                    recoveringMessage = "Switching to software decoder…"
                    resumeStore.save(video.uri, action.positionMs, durationMs)
                    recoveryStore.setForceSoftwareVideo(video.key, true)
                    forceSoftwareVideo = true
                    playerEpoch++
                }
                WatchdogAction.GiveUp -> {
                    recoveringMessage = null
                    val codecName = probeInfo?.videoCodecLabel ?: "Unknown"
                    recoveryStore.logRecovery(
                        fileTitle = video.title,
                        videoCodec = codecName,
                        audioCodec = preflight?.audioCodecSummary ?: "None",
                        stepWorked = 0,
                        note = "All 3 recovery steps exhausted",
                    )
                    playbackErrorReason = "Sound is playing, but $codecName video failed to render on this phone."
                }
                null -> {}
            }
            delay(350)
        }
    }

    // Controls auto-hide after 3 s while playing; controls fade, never pop.
    LaunchedEffect(controlsVisible, controlsKey, isPlaying, sheet) {
        if (controlsVisible && isPlaying && sheet == null) {
            delay(3000)
            controlsVisible = false
        }
    }

    // --- Smart Reframe: face-follow crop, scene cuts, crop-map cache ---------------------

    // Mode changes reset framing; Manual keeps the user's crop.
    LaunchedEffect(reframeMode) {
        if (reframeMode != ReframeMode.MANUAL) cropPose = CropPose()
    }

    // Load the saved crop map for this movie when Speaker/Face mode starts. Stale maps (file changed) are ignored.
    LaunchedEffect(video.key, mapSignature, reframeMode) {
        if (reframeMode != ReframeMode.FACE && reframeMode != ReframeMode.SPEAKER) {
            cropMap = null
            return@LaunchedEffect
        }
        val cached = withContext(Dispatchers.IO) { cropMapStore.load(video.key, mapSignature) }
        cropMap = cached?.takeIf { CropMapValidation.isComplete(it, video.durationMs) }
        Log.i("CineReframe", "mapLoad file=${video.title} entries=${cropMap?.size ?: 0} replay=${cropMap != null}")
    }

    // Replay: use the crop map with zero detection.
    LaunchedEffect(player, reframeMode, cropMap) {
        val map = cropMap
        if ((reframeMode != ReframeMode.FACE && reframeMode != ReframeMode.SPEAKER) || map == null) return@LaunchedEffect
        reframeStats = ReframeStats(source = "crop map (no detection)")
        while (true) {
            if (player.isPlaying && !appInBackground) {
                val pos = player.currentPosition.coerceAtLeast(0L)
                CropMapCodec.poseAt(map, pos)?.let { cropPose = it }
            }
            delay(16)
        }
    }

    // Live detection: sampled downscaled frames at ~4 fps on a background thread.
    // Skipped when a crop map exists or during software decode (playback smoothness first).
    LaunchedEffect(player, reframeMode, cropMap, preflight?.reframeReduced, forceSoftwareVideo, video.uri) {
        if (reframeMode != ReframeMode.FACE && reframeMode != ReframeMode.SPEAKER) return@LaunchedEffect
        if (cropMap != null) return@LaunchedEffect
        if (preflight?.reframeReduced == true || forceSoftwareVideo) return@LaunchedEffect
        val speakerMode = reframeMode == ReframeMode.SPEAKER
        val analyzer = FaceAnalyzer()
        val picker = ReframeTargetPicker()
        val voiceTracker = if (speakerMode) VoiceActivityTracker() else null
        val controller = CropController()
        val entries = mutableListOf<CropMapEntry>()
        var samples = 0
        var totalDetectMs = 0L
        var facesSeen = 0
        var cuts = 0
        var lastFaceCount = 0
        var voiceSamples = 0
        var mouthLeftSum = 0f
        var mouthLeftN = 0
        var mouthRightSum = 0f
        var mouthRightN = 0
        var lastFaces = ""
        var lastPos = -1L
        var lastSave = SystemClock.elapsedRealtime()
        var lastLog = SystemClock.elapsedRealtime()
        var startedNearStart = false

        // Targets produced by analysis, consumed by the per-frame render loop.
        var targetX = 0.5f
        var targetY = 0.5f
        var targetZoom = 1f
        var targetVisW = 0.316f
        var targetVisH = 1f
        var snapPending = false
        var snapX = 0.5f
        var snapY = 0.5f
        var snapZoom = 1f
        var snapVisW = 0.316f
        var snapVisH = 1f
        var hasTarget = false
        var renderLastTick = SystemClock.elapsedRealtime()

        // Per-frame render loop: ease the crop toward the latest target at display rate.
        val renderJob = launch {
            while (true) {
                delay(16)
                if (!player.isPlaying || appInBackground) {
                    renderLastTick = SystemClock.elapsedRealtime()
                    continue
                }
                val now = SystemClock.elapsedRealtime()
                val dt = ((now - renderLastTick) / 1000f).coerceIn(0.008f, 0.1f)
                renderLastTick = now
                if (!hasTarget) continue
                if (snapPending) {
                    controller.snapTo(snapX, snapY, snapZoom, snapVisW, snapVisH)
                    snapPending = false
                } else {
                    val alpha = 1f - kotlin.math.exp(-dt / 0.5f)
                    val z = controller.pose.zoom + (targetZoom - controller.pose.zoom) * alpha
                    controller.step(dt, targetX, targetY, z, targetVisW, targetVisH)
                }
                cropPose = controller.pose
            }
        }

        try {
            while (true) {
                // Battery-saver analysis mode: 2 samples/s instead of 4.
                delay(if (settings.batterySaverAnalysis.value) 700L else 400L)
                if (!player.isPlaying || appInBackground) {
                    lastPos = -1L
                    renderLastTick = SystemClock.elapsedRealtime()
                    continue
                }
                val tv = textureView ?: continue
                val vw = videoW.takeIf { it > 0 } ?: player.videoSize.width
                val vh = videoH.takeIf { it > 0 } ?: player.videoSize.height
                if (vw <= 0 || vh <= 0 || tv.width <= 0 || tv.height <= 0) continue
                val pos = player.currentPosition.coerceAtLeast(0L)
                val now = SystemClock.elapsedRealtime()
                if (entries.isEmpty()) startedNearStart = pos <= 1500L
                val seekJump = lastPos >= 0 && (pos < lastPos - 400L || pos > lastPos + 1500L)
                lastPos = pos

                val sampleW = 240
                val sampleH = (320f * vh / vw).roundToInt().coerceIn(64, 640)
                val grabStart = SystemClock.elapsedRealtime()
                val bmp = withContext(Dispatchers.Default) {
                    runCatching { tv.getBitmap(sampleW, sampleH) }.getOrNull()
                } ?: continue
                val grabMs = SystemClock.elapsedRealtime() - grabStart
                val t0 = SystemClock.elapsedRealtime()
                val observation = withContext(Dispatchers.Default) {
                    try {
                        analyzer.analyze(bmp)
                    } finally {
                        bmp.recycle()
                    }
                }
                val detectMs = (SystemClock.elapsedRealtime() - t0).coerceAtLeast(0L)
                samples++
                totalDetectMs += detectMs
                if (observation.faces.isNotEmpty()) facesSeen++
                lastFaceCount = observation.faces.size
                if (observation.sceneCut) cuts++

                if (observation.sceneCut || seekJump) picker.reset()
                val voice = voiceTracker?.update(voiceTap.rms, now)
                if (voice?.active == true) voiceSamples++
                if (speakerMode) {
                    observation.faces.forEach { f ->
                        if (f.cx < 0.5f) { mouthLeftSum += f.mouthMotion; mouthLeftN++ }
                        else { mouthRightSum += f.mouthMotion; mouthRightN++ }
                    }
                    lastFaces = observation.faces.joinToString(";") {
                        String.format(Locale.US, "%.2f/%.2f/%.2f/%.2f", it.cx, it.cy, it.size, it.mouthMotion)
                    }
                }
                val targetRaw = if (speakerMode && voice != null) {
                    picker.pickSpeaker(observation, now, followStrength, voice.active, voice.level)
                } else {
                    picker.pick(observation, now, followStrength)
                }
                val (visW, visH) = CropGeometry.visibleFractions(tv.width, tv.height, vw, vh, targetRaw.zoom)
                val targetYAdj = if (targetRaw.fromFace) targetRaw.y - visH * 0.05f else targetRaw.y

                // Publish target for the render loop.
                targetX = targetRaw.x
                targetY = targetYAdj
                targetZoom = targetRaw.zoom
                targetVisW = visW
                targetVisH = visH
                hasTarget = true
                if (observation.sceneCut || seekJump) {
                    snapX = targetRaw.x
                    snapY = targetYAdj
                    snapZoom = targetRaw.zoom
                    snapVisW = visW
                    snapVisH = visH
                    snapPending = true
                }

                val pose = controller.pose
                entries += CropMapEntry(pos, pose.x, pose.y, pose.zoom, observation.sceneCut)
                reframeStats = ReframeStats(
                    source = "live detection",
                    samples = samples,
                    avgDetectMs = (totalDetectMs / samples).toInt(),
                    facesSeen = facesSeen,
                    sceneCuts = cuts,
                    lastFaceCount = lastFaceCount,
                    speakerSwitches = picker.speakerSwitches(),
                    voiceSamples = voiceSamples,
                )
                if (now - lastLog > 2000L) {
                    lastLog = now
                    val voiceText = if (speakerMode) {
                        val mL = if (mouthLeftN > 0) mouthLeftSum / mouthLeftN else 0f
                        val mR = if (mouthRightN > 0) mouthRightSum / mouthRightN else 0f
                        " switches=${picker.speakerSwitches()} voice=${voice?.active == true} voiceLevel=${String.format(Locale.US, "%.2f", voice?.level ?: 0f)} mouthL=${String.format(Locale.US, "%.2f", mL)} mouthR=${String.format(Locale.US, "%.2f", mR)} rms=${String.format(Locale.US, "%.3f", voiceTap.rms)} faces=$lastFaces"
                    } else {
                        ""
                    }
                    mouthLeftSum = 0f; mouthLeftN = 0; mouthRightSum = 0f; mouthRightN = 0
                    Log.i(
                        "CineReframe",
                        "live file=${video.title} mode=${reframeMode.name} posMs=$pos samples=$samples avgDetectMs=${totalDetectMs / samples} grabMs=$grabMs faces=$lastFaceCount facesSeen=$facesSeen cuts=$cuts zoom=${pose.zoom} x=${pose.x} y=${pose.y} cut=${observation.sceneCut}$voiceText",
                    )
                }
                if (now - lastSave > 2500L) {
                    lastSave = now
                    val snapshot = entries.toList()
                    if (startedNearStart && CropMapValidation.isComplete(snapshot, video.durationMs)) {
                        withContext(Dispatchers.IO) { cropMapStore.save(video.key, mapSignature, snapshot) }
                        Log.i("CineReframe", "mapSave file=${video.title} entries=${snapshot.size} complete=${CropMapValidation.isComplete(snapshot, video.durationMs)}")
                    }
                }
            }
        } finally {
            renderJob.cancel()
            val snapshot = entries.toList()
            if (snapshot.isNotEmpty() && startedNearStart && CropMapValidation.isComplete(snapshot, video.durationMs)) {
                withContext(NonCancellable) {
                    withContext(Dispatchers.IO) { cropMapStore.save(video.key, mapSignature, snapshot) }
                }
            }
        }
    }

    // Full-screen immersive player, keep screen on, restore on exit.
    DisposableEffect(activity) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window?.attributes = window.attributes.apply {
                screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
        }
    }

    // Re-show controls and verify first frame on return to foreground/resume.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        watchdog.onResumeFromLifecycle(SystemClock.elapsedRealtime())
        showControls()
    }
    // Background audio: keep the player alive, pause frame analysis and watchdog.
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        appInBackground = false
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        appInBackground = true
        Log.i("CinePlayer", "background enter file=${video.title} posMs=${player.currentPosition.coerceAtLeast(0L)}")
    }

    BackHandler {
        if (sheet != null) sheet = null else onBack()
    }

    // --- Track selection --------------------------------------------------------------
    fun selectAudio(option: TrackOption) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
            .setOverrideForType(TrackSelectionOverride(option.group.mediaTrackGroup, option.trackIndex))
            .build()
        rememberMemory { it.copy(audioGroupId = option.group.mediaTrackGroup.id, audioTrackIndex = option.trackIndex) }
        Log.i("CinePlayer", "audioSelect file=${video.title} id=${option.group.mediaTrackGroup.id} track=${option.trackIndex} label=${option.label}")
    }

    fun selectText(option: TrackOption) {
        externalSelected = false
        externalCues = emptyList()
        externalSubtitlePath = null
        externalSubtitleName = null
        rawCue = RawCue("", player.currentPosition.coerceAtLeast(0L))
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(TrackSelectionOverride(option.group.mediaTrackGroup, option.trackIndex))
            .build()
        rememberMemory {
            it.copy(
                textGroupId = option.group.mediaTrackGroup.id,
                textTrackIndex = option.trackIndex,
                subtitlesOff = false,
                externalSubtitlePath = null,
                externalSubtitleName = null,
            )
        }
        Log.i("CinePlayer", "subtitleEmbedded file=${video.title} label=${option.label}")
    }

    fun disableText() {
        externalSelected = false
        externalCues = emptyList()
        rawCue = RawCue("", player.currentPosition.coerceAtLeast(0L))
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
        rememberMemory { it.copy(subtitlesOff = true) }
        Log.i("CinePlayer", "subtitleOff file=${video.title}")
    }

    fun useExternalSubtitle() {
        externalSelected = true
        rawCue = RawCue("", player.currentPosition.coerceAtLeast(0L))
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
        rememberMemory { it.copy(subtitlesOff = false) }
        Log.i("CinePlayer", "subtitleExternalSelected file=${video.title} name=$externalSubtitleName")
    }

    fun applyExternalSubtitleText(text: String, displayName: String, savedPath: String?) {
        val cues = SubtitleParser.parse(text)
        if (cues.isEmpty()) {
            onToast("Subtitle file could not be read")
            Log.i("CinePlayer", "subtitleExternal rejected name=$displayName")
            return
        }
        externalCues = cues
        externalSubtitleName = displayName
        externalSubtitlePath = savedPath
        externalSelected = true
        rawCue = RawCue("", player.currentPosition.coerceAtLeast(0L))
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
        rememberMemory {
            it.copy(
                subtitlesOff = false,
                externalSubtitlePath = savedPath,
                externalSubtitleName = displayName,
                textGroupId = null,
                textTrackIndex = -1,
                subtitleDelayMs = subtitleDelayMs,
            )
        }
        Log.i("CinePlayer", "subtitleExternal file=${video.title} name=$displayName cues=${cues.size} path=$savedPath")
        onToast("Subtitle added")
    }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val resolver = context.contentResolver
                        var name = uri.lastPathSegment ?: "subtitle.srt"
                        try {
                            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                                if (cursor.moveToFirst()) name = cursor.getString(0) ?: name
                            }
                        } catch (_: Exception) {
                            // Keep the URI name.
                        }
                        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: error("Cannot read subtitle file")
                        if (bytes.size > SUB_MAX_BYTES) error("Subtitle file is too large")
                        val text = String(bytes, Charsets.UTF_8)
                        val saved = SubtitleStorage.saveImported(context, video.key, name, text)
                        Triple(text, name, saved.absolutePath)
                    }
                }
                result.onSuccess { applyExternalSubtitleText(it.first, it.second, it.third) }
                    .onFailure {
                        Log.i("CinePlayer", "subtitleExternal readFailed ${it.message}")
                        onToast("Cannot read subtitle file")
                    }
            }
        }
    }

    // Restore external subtitle from per-movie memory.
    LaunchedEffect(video.key) {
        val mem = startMemory
        val path = mem.externalSubtitlePath
        if (!mem.subtitlesOff && path != null) {
            val cues = withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(path)
                    if (file.exists() && file.length() <= SUB_MAX_BYTES) SubtitleParser.parse(file.readText()) else emptyList()
                }.getOrDefault(emptyList())
            }
            if (cues.isNotEmpty()) {
                externalCues = cues
                externalSubtitlePath = path
                externalSubtitleName = mem.externalSubtitleName ?: File(path).name
                externalSelected = true
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
            }
        }
        Log.i(
            "CinePlayer",
            "memoryRestore file=${video.title} speed=${mem.speed} mode=${mem.reframeMode.ifBlank { "SPEAKER" }} zoom=${mem.zoom} audio=${mem.audioGroupId}/${mem.audioTrackIndex} text=${mem.textGroupId}/${mem.textTrackIndex} subOff=${mem.subtitlesOff} ext=${mem.externalSubtitlePath != null} delay=${mem.subtitleDelayMs}",
        )
    }

    // Subtitle display: external files are parsed locally (delay both ways); embedded cues use a pending window.
    LaunchedEffect(player, externalSelected, externalCues, subtitleDelayMs, video.uri) {
        var lastRaw = RawCue("__none__", -1L)
        var embeddedShown = ""
        var pendingText: String? = null
        var showAtPos = 0L
        var clearAtPos: Long? = null
        var lastPos = -1L
        var lastShown = ""
        while (true) {
            val pos = player.currentPosition.coerceAtLeast(0L)
            val shown: String = if (externalSelected) {
                SubtitleParser.cueTextAt(externalCues, pos, subtitleDelayMs)
            } else {
                if (pos < lastPos - 500L) {
                    pendingText = null
                    clearAtPos = null
                    embeddedShown = ""
                    lastRaw = RawCue("__seek__", pos)
                }
                val raw = rawCue
                if (raw.text != lastRaw.text || raw.atPosMs != lastRaw.atPosMs) {
                    lastRaw = raw
                    if (raw.text.isBlank()) {
                        if (subtitleDelayMs > 0) {
                            clearAtPos = raw.atPosMs + subtitleDelayMs
                        } else {
                            embeddedShown = ""
                            pendingText = null
                        }
                    } else if (subtitleDelayMs > 0) {
                        pendingText = raw.text
                        showAtPos = raw.atPosMs + subtitleDelayMs
                        clearAtPos = null
                    } else {
                        pendingText = null
                        embeddedShown = raw.text
                    }
                }
                pendingText?.let { if (pos >= showAtPos) { embeddedShown = it; pendingText = null } }
                clearAtPos?.let { if (pos >= it) { embeddedShown = ""; clearAtPos = null } }
                embeddedShown
            }
            lastPos = pos
            if (shown != lastShown) {
                lastShown = shown
                cueText = shown
                Log.i("CinePlayer", "subtitleShow file=${video.title} posMs=$pos delayMs=$subtitleDelayMs external=$externalSelected text=${shown.replace('\n', ' ')}")
            }
            delay(60)
        }
    }

    val durationState = durationMs
    val followMode = reframeMode == ReframeMode.FACE || reframeMode == ReframeMode.SPEAKER
    val autoZoom = if (followMode) cropPose.zoom else 1f
    val effectiveZoom = (zoom * autoZoom).coerceIn(1f, 3f)
    val focusX = if (followMode || reframeMode == ReframeMode.MANUAL) cropPose.x else 0.5f
    val focusY = if (followMode || reframeMode == ReframeMode.MANUAL) cropPose.y else 0.5f

    // --- UI ---------------------------------------------------------------------------
    val playerBackdrop = rememberLayerBackdrop()

    CompositionLocalProvider(LocalGlassBackdrop provides playerBackdrop) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {

            // Video layer: recorded as the backdrop for glass pills over the movie.
            Box(Modifier.fillMaxSize().layerBackdrop(playerBackdrop)) {
                VideoSurface(
                    player = player,
                    crop = if (reframeMode == ReframeMode.OFF) VideoCrop.FIT else VideoCrop.COVER,
                    zoom = effectiveZoom,
                    focusX = focusX,
                    focusY = focusY,
                    surfaceGeneration = surfaceGeneration,
                    onFrameRendered = ::onVideoFramePresented,
                    onTextureReady = { textureView = it },
                    onVideoSize = { w, h -> videoW = w; videoH = h },
                    modifier = Modifier.fillMaxSize(),
                )
                val subScale = settings.subtitleSize.value.coerceIn(0.75f, 1.5f)
                val subColor = when (settings.subtitleColor.value) {
                    "teal" -> Color(0xFF9FEDE2)
                    "grey" -> Color(0xFFD5DEE2)
                    else -> Color.White
                }
                val subBox = settings.subtitleBackground.value
                if (cueText.isNotBlank() && sheet == null) {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(start = 24.dp, end = 24.dp)
                            .padding(bottom = if (controlsVisible) 190.dp else 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = cueText,
                            color = subColor,
                            fontSize = (16f * subScale).sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = if (subBox) {
                                Modifier
                                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            } else {
                                Modifier.padding(horizontal = 4.dp)
                            },
                        )
                    }
                }
            }

            // Gesture layer: tap, double-tap seek, swipe seek / brightness / volume, pinch zoom.
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { showControls() },
                            onPress = {
                                var held = false
                                val holdJob = scope.launch {
                                    delay(550L)
                                    if (player.isPlaying && sheet == null) {
                                        held = true
                                        hold2xActive = true
                                        player.setPlaybackSpeed(2f)
                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        Log.i("CinePlayer", "hold2x on speed=${speed} file=${video.title}")
                                    }
                                }
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    holdJob.cancel()
                                    if (held) {
                                        player.setPlaybackSpeed(speed)
                                        hold2xActive = false
                                        Log.i("CinePlayer", "hold2x off restored=${speed} file=${video.title}")
                                    }
                                }
                            },
                            onDoubleTap = { offset ->
                                val forward = offset.x >= size.width / 2f
                                doSeek(player.currentPosition.coerceAtLeast(0L) + if (forward) 10_000L else -10_000L)
                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                rippleCounter++
                                ripple = SeekRipple(forward, rippleCounter)
                            },
                        )
                    }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startX = down.position.x
                            var mode = GestureMode.NONE
                            var startPosition = 0L
                            var accumulatedX = 0f
                            var brightnessNow = currentBrightness(activity)
                            var volumeNow = 0
                            var maxVolume = 1
                            var baseZoom = 1f
                            var panStartX = cropPose.x
                            var panStartY = cropPose.y
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) break
                                if (pressed.size >= 2) {
                                    if (mode != GestureMode.PINCH) {
                                        mode = GestureMode.PINCH
                                        baseZoom = zoom
                                    }
                                    val zoomChange = event.calculateZoom()
                                    if (zoomChange != 1f) {
                                        zoom = (baseZoom * zoomChange).coerceIn(1f, 3f)
                                    }
                                    event.changes.forEach { it.consume() }
                                } else if (mode != GestureMode.PINCH) {
                                    val change = pressed[0]
                                    val delta = change.position - change.previousPosition
                                    val total = change.position - down.position
                                    if (mode == GestureMode.NONE && total.getDistance() > viewConfiguration.touchSlop) {
                                        mode = when {
                                            reframeMode == ReframeMode.MANUAL -> GestureMode.PAN
                                            kotlin.math.abs(total.x) > kotlin.math.abs(total.y) -> GestureMode.SEEK
                                            startX < size.width / 2f -> GestureMode.BRIGHTNESS
                                            else -> GestureMode.VOLUME
                                        }
                                        when (mode) {
                                            GestureMode.PAN -> {
                                                panStartX = cropPose.x
                                                panStartY = cropPose.y
                                            }
                                            GestureMode.SEEK -> {
                                                startPosition = player.currentPosition.coerceAtLeast(0L)
                                                accumulatedX = 0f
                                            }
                                            GestureMode.BRIGHTNESS -> {
                                                brightnessNow = currentBrightness(activity)
                                            }
                                            GestureMode.VOLUME -> {
                                                maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                                volumeNow = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                            }
                                            else -> {}
                                        }
                                    }
                                    when (mode) {
                                        GestureMode.PAN -> {
                                            val vw = videoW.takeIf { it > 0 } ?: player.videoSize.width
                                            val vh = videoH.takeIf { it > 0 } ?: player.videoSize.height
                                            if (vw > 0 && vh > 0) {
                                                val baseScale = maxOf(size.width.toFloat() / vw, size.height.toFloat() / vh)
                                                val scale = baseScale * effectiveZoom
                                                val (visW, visH) = CropGeometry.visibleFractions(
                                                    size.width, size.height, vw, vh, effectiveZoom,
                                                )
                                                cropPose = CropPose(
                                                    x = CropGeometry.clampX(panStartX - total.x / (scale * vw), visW),
                                                    y = CropGeometry.clampY(panStartY - total.y / (scale * vh), visH),
                                                    zoom = cropPose.zoom,
                                                )
                                            }
                                        }
                                        GestureMode.SEEK -> {
                                            accumulatedX += delta.x
                                            val dur = durationState.coerceAtLeast(1L)
                                            val target = (startPosition + (accumulatedX / size.width * 120_000f).toLong())
                                                .coerceIn(0L, dur)
                                            seekPreview = target
                                        }
                                        GestureMode.BRIGHTNESS -> {
                                            brightnessNow = (brightnessNow - delta.y / (size.height * 0.7f)).coerceIn(0.02f, 1f)
                                            applyBrightness(activity, brightnessNow)
                                            edgeIndicator = EdgeIndicatorState(brightnessNow, IndicatorKind.BRIGHTNESS)
                                        }
                                        GestureMode.VOLUME -> {
                                            val dv = (-delta.y / (size.height * 0.7f)) * maxVolume
                                            volumeNow = (volumeNow + dv).toInt().coerceIn(0, maxVolume)
                                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, volumeNow, 0)
                                            edgeIndicator = EdgeIndicatorState(volumeNow.toFloat() / maxVolume, IndicatorKind.VOLUME)
                                        }
                                        else -> {}
                                    }
                                    if (mode != GestureMode.NONE) change.consume()
                                }
                            }
                            when (mode) {
                                GestureMode.SEEK -> {
                                    seekPreview?.let { doSeek(it) }
                                    seekPreview = null
                                }
                                GestureMode.BRIGHTNESS, GestureMode.VOLUME -> {
                                    scope.launch {
                                        delay(700)
                                        edgeIndicator = null
                                    }
                                }
                                GestureMode.PINCH -> rememberMemory { it.copy(zoom = zoom) }
                                else -> {}
                            }
                        }
                    },
            )

            // Subtle reliability status pill (sound-only or software decode battery warning).
            val statusNotice = when {
                playbackErrorReason != null -> null
                preflight?.badge == LibraryBadge.SOUND_ONLY ->
                    "Sound only — ${probeInfo?.videoCodecLabel ?: "video"} unsupported on this phone"
                forceSoftwareVideo || preflight?.reframeReduced == true ->
                    "Software decode (${probeInfo?.videoCodecLabel ?: "video"}) · may use more battery"
                else -> null
            }
            val badgeTexts = buildList {
                statusNotice?.let { add(it) }
                val st = sleepTimer
                if (st.isActive) {
                    add(
                        if (st.endOfMovie) "Sleep timer · end of movie"
                        else "Sleep timer · ${formatDuration((sleepRemainingMs ?: 0L).coerceAtLeast(0L))} left",
                    )
                }
                if (hold2xActive) add("2× speed · release to stop")
            }
            if (badgeTexts.isNotEmpty() && controlsVisible && sheet == null) {
                Column(
                    Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 60.dp, start = 20.dp, end = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    badgeTexts.forEach { CineBadge(text = it, glass = glass) }
                }
            }

            // Watchdog recovery shimmer pill (never leave user staring at a silent black screen).
            val recovering = recoveringMessage
            if (recovering != null && playbackErrorReason == null) {
                GlassSurface(
                    glass = glass,
                    modifier = Modifier.align(Alignment.Center),
                    shape = RoundedCornerShape(50),
                    solidColor = Color(0xCC000000),
                    glassTint = Color.Black.copy(alpha = 0.65f),
                    borderColor = Color.White.copy(alpha = 0.25f),
                ) {
                    Text(
                        text = recovering,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }

            // Double-tap ripple + seconds label.
            val currentRipple = ripple
            if (currentRipple != null) {
                LaunchedEffect(currentRipple.id) {
                    delay(550)
                    if (ripple?.id == currentRipple.id) ripple = null
                }
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.42f)
                        .align(if (currentRipple.forward) Alignment.CenterEnd else Alignment.CenterStart)
                        .background(Color.Black.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (currentRipple.forward) "+10s" else "−10s",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // Swipe seek preview pill.
            val preview = seekPreview
            if (preview != null && sheet == null) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.62f), RoundedCornerShape(50))
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Text(
                        "${formatDuration(preview)} / ${formatDuration(durationMs)}",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            // Volume / brightness edge indicator.
            val indicator = edgeIndicator
            if (indicator != null) {
                EdgeIndicator(
                    glass = glass,
                    fraction = indicator.fraction,
                    icon = painterResource(
                        if (indicator.kind == IndicatorKind.VOLUME) R.drawable.ic_audio else R.drawable.ic_brightness
                    ),
                    label = if (indicator.kind == IndicatorKind.VOLUME) "Volume" else "Brightness",
                    modifier = Modifier
                        .align(if (indicator.kind == IndicatorKind.VOLUME) Alignment.CenterEnd else Alignment.CenterStart)
                        .padding(horizontal = 14.dp),
                )
            }

            // Honest error overlay naming exact codec (never a black screen or generic crash).
            val errorText = playbackErrorReason
            if (errorText != null) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.84f))
                        .padding(28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    GlassSurface(
                        glass = glass,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        solidColor = colors.surface,
                        glassTint = if (colors.isDark) Color(0xE81C1C1F) else Color(0xF0FFFFFF),
                        borderColor = colors.border,
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "Cannot play this video",
                                color = colors.onBackground,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = errorText,
                                color = colors.secondaryText,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(18.dp))
                            CinePrimaryButton(
                                text = "Back to library",
                                onClick = onBack,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            // Player controls overlay: fades in/out, auto-hides after 3 s.
            AnimatedVisibility(
                visible = (controlsVisible || sheet != null) && playbackErrorReason == null,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(200)),
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassCircleButton(
                            glass = glass,
                            icon = rememberVectorPainter(Icons.Default.ArrowBack),
                            contentDescription = "Back",
                            onClick = onBack,
                            overMedia = true,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = video.title,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        PlayPauseButton(
                            glass = glass,
                            isPlaying = isPlaying,
                            onClick = {
                                if (player.isPlaying) player.pause() else player.play()
                                showControls()
                            },
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
                        val displayPos = seekPreview ?: positionMs
                        CineSeekBar(
                            glass = glass,
                            positionMs = displayPos,
                            durationMs = durationMs,
                            onSeekPreview = { seekPreview = it },
                            onSeekFinished = {
                                seekPreview = null
                                doSeek(it)
                                showControls()
                            },
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(formatDuration(displayPos), color = Color.White, fontSize = 12.sp)
                            Text(formatDuration(durationMs), color = Color.White, fontSize = 12.sp)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GlassPillButton(
                                glass = glass,
                                icon = painterResource(R.drawable.ic_reframe),
                                label = "Reframe",
                                onClick = { sheet = PlayerSheet.REFRAME; showControls() },
                            )
                            GlassPillButton(
                                glass = glass,
                                icon = painterResource(R.drawable.ic_audio),
                                label = "Audio",
                                onClick = { sheet = PlayerSheet.AUDIO; showControls() },
                            )
                            GlassPillButton(
                                glass = glass,
                                icon = painterResource(R.drawable.ic_subtitles),
                                label = "Subtitles",
                                onClick = { sheet = PlayerSheet.SUBTITLES; showControls() },
                            )
                            GlassPillButton(
                                glass = glass,
                                icon = rememberVectorPainter(Icons.Default.MoreVert),
                                label = "More",
                                onClick = { sheet = PlayerSheet.MORE; showControls() },
                            )
                        }
                    }
                }
            }

            // --- Sheets -----------------------------------------------------------------
            when (sheet) {
                PlayerSheet.REFRAME -> CineBottomSheet(glass = glass, onDismiss = { sheet = null }) {
                    SheetTitle("Reframe")
                    SheetOptionRow(
                        selected = reframeMode == ReframeMode.SPEAKER,
                        title = "Speaker follow",
                        subtitle = "Portrait crop follows the character whose mouth moves when someone speaks. Glides on speaker change. Replays use the saved crop map.",
                        onClick = {
                            reframeMode = ReframeMode.SPEAKER
                            cropMap = null
                            rememberMemory { it.copy(reframeMode = ReframeMode.SPEAKER.name) }
                            sheet = null
                        },
                    )
                    SheetOptionRow(
                        selected = reframeMode == ReframeMode.FACE,
                        title = "Face follow",
                        subtitle = "Portrait crop follows the largest face and glides to it. Replays use the saved crop map.",
                        onClick = {
                            reframeMode = ReframeMode.FACE
                            cropMap = null
                            rememberMemory { it.copy(reframeMode = ReframeMode.FACE.name) }
                            sheet = null
                        },
                    )
                    SheetOptionRow(
                        selected = reframeMode == ReframeMode.CENTRE,
                        title = "Centre crop",
                        subtitle = if (preflight?.reframeReduced == true) {
                            "Portrait centre crop (analysis paused during software decode)"
                        } else {
                            "Portrait full screen with a centre crop"
                        },
                        onClick = {
                            reframeMode = ReframeMode.CENTRE
                            rememberMemory { it.copy(reframeMode = ReframeMode.CENTRE.name) }
                            sheet = null
                        },
                    )
                    SheetOptionRow(
                        selected = reframeMode == ReframeMode.MANUAL,
                        title = "Manual",
                        subtitle = "Drag to move the crop · pinch to zoom",
                        onClick = {
                            reframeMode = ReframeMode.MANUAL
                            rememberMemory { it.copy(reframeMode = ReframeMode.MANUAL.name) }
                            sheet = null
                        },
                    )
                    SheetOptionRow(
                        selected = reframeMode == ReframeMode.OFF,
                        title = "Off · fit landscape",
                        subtitle = "Show the whole frame with letterbox bars",
                        onClick = {
                            reframeMode = ReframeMode.OFF
                            rememberMemory { it.copy(reframeMode = ReframeMode.OFF.name) }
                            sheet = null
                        },
                    )
                    if (followMode) {
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Follow strength", color = colors.onBackground, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            Text(
                                when {
                                    followStrength < 0.34f -> "Loose"
                                    followStrength > 0.66f -> "Tight"
                                    else -> "Balanced"
                                },
                                color = colors.accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        CineSlider(
                            glass = glass,
                            value = followStrength,
                            valueRange = 0f..1f,
                            onValueChange = {
                                followStrength = it
                                settings.setFollowStrength(it)
                            },
                        )
                        val statsText = when {
                            preflight?.reframeReduced == true || forceSoftwareVideo ->
                                "Analysis paused during software decode · centre crop fallback"
                            cropMap != null ->
                                "Crop map: replaying saved path · detection off"
                            reframeStats.source == "live detection" -> {
                                val base = "Live detection · ${reframeStats.samples} samples · avg ${reframeStats.avgDetectMs} ms · ${reframeStats.facesSeen} with face · ${reframeStats.sceneCuts} scene cuts"
                                if (reframeMode == ReframeMode.SPEAKER) {
                                    "$base · ${reframeStats.speakerSwitches} speaker switches · voice in ${reframeStats.voiceSamples} samples"
                                } else base
                            }
                            else -> "Live detection starts when the movie plays"
                        }
                        Text(
                            statsText,
                            color = colors.secondaryText,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Battery-saver analysis", color = colors.onBackground, fontSize = 15.sp)
                            Text(
                                "2 samples per second instead of 4 · slower crop reaction, less CPU",
                                color = colors.secondaryText,
                                fontSize = 12.sp,
                            )
                        }
                        CineToggle(
                            glass = glass,
                            checked = settings.batterySaverAnalysis.value,
                            onCheckedChange = { settings.setBatterySaverAnalysis(it) },
                        )
                    }
                    Text(
                        if (reframeMode == ReframeMode.SPEAKER) {
                            "Speaker mode reads voice activity from the movie's own audio track and mouth movement from the video. Both stay on this phone · about 4 samples per second."
                        } else {
                            "Detection runs on this phone at about 4 samples per second. No frames leave the phone."
                        },
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 10.dp, start = 4.dp),
                    )
                }

                PlayerSheet.AUDIO -> CineBottomSheet(glass = glass, onDismiss = { sheet = null }) {
                    SheetTitle("Audio")
                    if (audioTracks.isEmpty()) {
                        Text("No playable audio tracks found.", color = colors.secondaryText, fontSize = 14.sp, modifier = Modifier.padding(vertical = 8.dp))
                    }
                    audioTracks.forEach { option ->
                        val codec = option.group.getTrackFormat(option.trackIndex).sampleMimeType
                            ?.let { app.cineportrait.player.library.ContainerSniffer.audioCodecLabel(it) }
                        SheetOptionRow(
                            selected = option.group.isTrackSelected(option.trackIndex),
                            title = option.label,
                            subtitle = codec?.let {
                                if (activeAudioDecoder?.contains("ffmpeg", ignoreCase = true) == true) {
                                    "$it · FFmpeg audio decoder"
                                } else {
                                    it
                                }
                            },
                            onClick = { selectAudio(option); sheet = null },
                        )
                    }
                }

                PlayerSheet.SUBTITLES -> CineBottomSheet(glass = glass, onDismiss = { sheet = null }) {
                    Column(Modifier.fillMaxWidth().heightIn(max = 580.dp).verticalScroll(rememberScrollState())) {
                        SheetTitle("Subtitles")
                        SheetOptionRow(
                            selected = !externalSelected && !subtitlesEnabled,
                            title = "Off",
                            onClick = { disableText(); sheet = null },
                        )
                        textTracks.forEach { option ->
                            SheetOptionRow(
                                selected = !externalSelected && option.group.isTrackSelected(option.trackIndex),
                                title = option.label,
                                subtitle = "Embedded",
                                onClick = { selectText(option); sheet = null },
                            )
                        }
                        if (externalSubtitleName != null) {
                            SheetOptionRow(
                                selected = externalSelected,
                                title = externalSubtitleName ?: "External subtitle",
                                subtitle = "External · ${externalCues.size} lines",
                                onClick = { useExternalSubtitle(); sheet = null },
                            )
                        }
                        SheetOptionRow(
                            selected = false,
                            title = "Add from file",
                            subtitle = "SRT or VTT from this phone",
                            onClick = {
                                sheet = null
                                subtitlePicker.launch(arrayOf("*/*"))
                            },
                        )
                        SheetOptionRow(
                            selected = showSubtitleSearch,
                            title = "Search online",
                            subtitle = "MySubs.org community subtitles · only your search text is sent",
                            onClick = { showSubtitleSearch = !showSubtitleSearch },
                        )
                        if (showSubtitleSearch) {
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .background(colors.track, RoundedCornerShape(16.dp))
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                ) {
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it.take(80) },
                                        singleLine = true,
                                        textStyle = TextStyle(color = colors.onBackground, fontSize = 14.sp),
                                        cursorBrush = SolidColor(colors.accent),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                CinePrimaryButton(
                                    text = if (searchBusy) "…" else "Search",
                                    onClick = {
                                        if (!searchBusy && searchQuery.isNotBlank()) {
                                            searchBusy = true
                                            searchError = null
                                            searchSelectedTitle = null
                                            subtitleHits = emptyList()
                                            scope.launch {
                                                val result = withContext(Dispatchers.IO) {
                                                    runCatching { subtitleClient.searchTitles(searchQuery) }
                                                }
                                                result.onSuccess {
                                                    titleHits = it
                                                    if (it.isEmpty()) searchError = "No titles found"
                                                    Log.i("CinePlayer", "subtitleSearch query=\"$searchQuery\" titles=${it.size}")
                                                }.onFailure {
                                                    titleHits = emptyList()
                                                    searchError = it.message ?: "Search failed"
                                                    Log.i("CinePlayer", "subtitleSearch failed ${it.message}")
                                                }
                                                searchBusy = false
                                            }
                                        }
                                    },
                                )
                            }
                            searchError?.let { err ->
                                Text(
                                    err,
                                    color = colors.secondaryText,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                                )
                            }
                            val selectedTitle = searchSelectedTitle
                            if (selectedTitle == null) {
                                titleHits.take(8).forEach { t ->
                                    SheetOptionRow(
                                        selected = false,
                                        title = "${t.name} (${t.year})",
                                        subtitle = "${t.subtitlesCount} subtitles · ${t.languages.take(8).joinToString(", ")}",
                                        onClick = {
                                            searchSelectedTitle = t
                                            searchBusy = true
                                            searchError = null
                                            subtitleHits = emptyList()
                                            scope.launch {
                                                val result = withContext(Dispatchers.IO) {
                                                    runCatching { subtitleClient.searchSubtitles(t.slug) }
                                                }
                                                result.onSuccess {
                                                    subtitleHits = it
                                                    if (it.isEmpty()) searchError = "No subtitles listed"
                                                    Log.i("CinePlayer", "subtitleSearch slug=${t.slug} hits=${it.size}")
                                                }.onFailure {
                                                    subtitleHits = emptyList()
                                                    searchError = it.message ?: "Search failed"
                                                }
                                                searchBusy = false
                                            }
                                        },
                                    )
                                }
                            } else {
                                SheetOptionRow(
                                    selected = false,
                                    title = "← ${selectedTitle.name}",
                                    subtitle = "Choose a subtitle file",
                                    onClick = { searchSelectedTitle = null; subtitleHits = emptyList(); searchError = null },
                                )
                                subtitleHits.take(12).forEach { hit ->
                                    SheetOptionRow(
                                        selected = false,
                                        title = "${hit.languageName} · ${hit.downloads} downloads",
                                        subtitle = hit.fileName.substringAfterLast('/'),
                                        onClick = {
                                            if (!searchBusy) {
                                                searchBusy = true
                                                searchError = null
                                                scope.launch {
                                                    val result = withContext(Dispatchers.IO) {
                                                        runCatching {
                                                            val text = subtitleClient.downloadText(hit.srtUrl)
                                                            val saved = SubtitleStorage.saveDownloaded(context, video.key, hit.id, text)
                                                            Triple(text, saved.absolutePath, hit)
                                                        }
                                                    }
                                                    result.onSuccess { (text, savedPath, h) ->
                                                        searchBusy = false
                                                        applyExternalSubtitleText(
                                                            text = text,
                                                            displayName = "${h.languageName} · ${h.fileName.substringAfterLast('/')}",
                                                            savedPath = savedPath,
                                                        )
                                                        sheet = null
                                                    }.onFailure {
                                                        searchBusy = false
                                                        searchError = it.message ?: "Download failed"
                                                        Log.i("CinePlayer", "subtitleDownload failed ${it.message}")
                                                    }
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))

                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Subtitle delay", color = colors.onBackground, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            Text(
                                text = String.format(Locale.US, "%+.1f s", subtitleDelayMs / 1000f),
                                color = colors.accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Phase6Pill("−0.5 s", false, {
                                subtitleDelayMs = (subtitleDelayMs - 500L).coerceIn(-10_000L, 10_000L)
                                rememberMemory { it.copy(subtitleDelayMs = subtitleDelayMs) }
                                Log.i("CinePlayer", "subtitleDelay delayMs=$subtitleDelayMs file=${video.title}")
                            }, Modifier.weight(1f))
                            Phase6Pill("Reset", subtitleDelayMs == 0L, {
                                subtitleDelayMs = 0L
                                rememberMemory { it.copy(subtitleDelayMs = 0L) }
                                Log.i("CinePlayer", "subtitleDelay delayMs=0 file=${video.title}")
                            }, Modifier.weight(1f))
                            Phase6Pill("+0.5 s", false, {
                                subtitleDelayMs = (subtitleDelayMs + 500L).coerceIn(-10_000L, 10_000L)
                                rememberMemory { it.copy(subtitleDelayMs = subtitleDelayMs) }
                                Log.i("CinePlayer", "subtitleDelay delayMs=$subtitleDelayMs file=${video.title}")
                            }, Modifier.weight(1f))
                        }
                        Text(
                            "Positive delay shows subtitles later, negative earlier. Saved for this movie.",
                            color = colors.secondaryText,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                        )

                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Text size", color = colors.onBackground, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            Text(
                                when {
                                    settings.subtitleSize.value < 0.9f -> "Small"
                                    settings.subtitleSize.value > 1.25f -> "Large"
                                    settings.subtitleSize.value > 1.08f -> "Medium large"
                                    else -> "Normal"
                                },
                                color = colors.accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        CineSlider(
                            glass = glass,
                            value = settings.subtitleSize.value,
                            valueRange = 0.75f..1.5f,
                            onValueChange = { settings.setSubtitleSize(it) },
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Phase6Pill("White", settings.subtitleColor.value == "white", { settings.setSubtitleColor("white") }, Modifier.weight(1f))
                            Phase6Pill("Teal", settings.subtitleColor.value == "teal", { settings.setSubtitleColor("teal") }, Modifier.weight(1f))
                            Phase6Pill("Cool grey", settings.subtitleColor.value == "grey", { settings.setSubtitleColor("grey") }, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Background box", color = colors.onBackground, fontSize = 15.sp)
                                Text("Dark pill behind the text for bright scenes", color = colors.secondaryText, fontSize = 12.sp)
                            }
                            CineToggle(
                                glass = glass,
                                checked = settings.subtitleBackground.value,
                                onCheckedChange = { settings.setSubtitleBackground(it) },
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }

                PlayerSheet.MORE -> CineBottomSheet(glass = glass, onDismiss = { sheet = null }) {
                    Column(Modifier.fillMaxWidth().heightIn(max = 580.dp).verticalScroll(rememberScrollState())) {
                    SheetTitle("More")
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Speed", color = colors.onBackground, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text("%.2f×".format(speed), color = colors.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    CineSlider(
                        glass = glass,
                        value = speed,
                        valueRange = 0.25f..3f,
                        onValueChange = {
                            speed = it
                            player.setPlaybackSpeed(it)
                            rememberMemory { m -> m.copy(speed = it) }
                            Log.i("CinePlayer", "speedSet value=$it file=${video.title}")
                        },
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(0.25f, 0.5f, 1f, 1.5f, 2f, 3f).forEach { preset ->
                            Phase6Pill(
                                text = if (preset == preset.toInt().toFloat()) "${preset.toInt()}×" else "${preset}×",
                                selected = kotlin.math.abs(speed - preset) < 0.01f,
                                onClick = {
                                    speed = preset
                                    player.setPlaybackSpeed(preset)
                                    rememberMemory { it.copy(speed = preset) }
                                    Log.i("CinePlayer", "speedSet value=$preset file=${video.title}")
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Text(
                        "0.25×–3× · hold a finger still on the video for 2× speed",
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                    )
                    Spacer(Modifier.height(14.dp))

                    // Sleep timer
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Sleep timer", color = colors.onBackground, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text(
                            when {
                                !sleepTimer.isActive -> "Off"
                                sleepTimer.endOfMovie -> "End of movie"
                                else -> "${formatDuration((sleepRemainingMs ?: 0L).coerceAtLeast(0L))} left"
                            },
                            color = colors.accent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Phase6Pill("Off", !sleepTimer.isActive, {
                            sleepTimer = SleepTimerState()
                            sleepRemainingMs = null
                            Log.i("CinePlayer", "sleepTimer off file=${video.title}")
                        }, Modifier.weight(1f))
                        listOf(10, 20, 30).forEach { minutes ->
                            Phase6Pill("$minutes min", false, {
                                val t = SleepTimerState().setMinutes(minutes, SystemClock.elapsedRealtime())
                                sleepTimer = t
                                sleepRemainingMs = t.remainingMs(SystemClock.elapsedRealtime())
                                Log.i("CinePlayer", "sleepTimer set minutes=$minutes remainingMs=${t.remainingMs(SystemClock.elapsedRealtime())} file=${video.title}")
                            }, Modifier.weight(1f))
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(45, 60).forEach { minutes ->
                            Phase6Pill("$minutes min", false, {
                                val t = SleepTimerState().setMinutes(minutes, SystemClock.elapsedRealtime())
                                sleepTimer = t
                                sleepRemainingMs = t.remainingMs(SystemClock.elapsedRealtime())
                                Log.i("CinePlayer", "sleepTimer set minutes=$minutes remainingMs=${t.remainingMs(SystemClock.elapsedRealtime())} file=${video.title}")
                            }, Modifier.weight(1f))
                        }
                        Phase6Pill("End of movie", sleepTimer.endOfMovie, {
                            sleepTimer = SleepTimerState().setEndOfMovie()
                            sleepRemainingMs = null
                            Log.i("CinePlayer", "sleepTimer endOfMovie set file=${video.title}")
                        }, Modifier.weight(1.5f))
                    }
                    Spacer(Modifier.height(14.dp))

                    // A–B repeat
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("A–B repeat", color = colors.onBackground, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text(
                            when {
                                abRepeat.aMs == null -> "Not set"
                                abRepeat.bMs == null -> "A at ${formatDuration(abRepeat.aMs ?: 0L)} · set B"
                                else -> "${formatDuration(abRepeat.aMs ?: 0L)} – ${formatDuration(abRepeat.bMs ?: 0L)} · looping"
                            },
                            color = colors.accent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Phase6Pill("Set A · ${formatDuration(positionMs)}", abRepeat.aMs != null && abRepeat.bMs == null, {
                            abRepeat = abRepeat.setA(positionMs)
                            Log.i("CinePlayer", "abSetA aMs=$positionMs file=${video.title}")
                            sheet = null
                        }, Modifier.weight(1.2f))
                        Phase6Pill("Set B · ${formatDuration(positionMs)}", abRepeat.bMs != null, {
                            val next = abRepeat.setB(positionMs)
                            if (next != null) {
                                abRepeat = next
                                Log.i("CinePlayer", "abSetB aMs=${next.aMs} bMs=${next.bMs} file=${video.title}")
                                sheet = null
                            } else {
                                onToast("Set A first · B must come after A")
                            }
                        }, Modifier.weight(1.2f))
                        Phase6Pill("Clear", false, {
                            abRepeat = abRepeat.clear()
                            Log.i("CinePlayer", "abClear file=${video.title}")
                        }, Modifier.weight(0.7f))
                    }
                    Spacer(Modifier.height(10.dp))

                    SheetOptionRow(
                        selected = false,
                        title = "Picture-in-picture",
                        subtitle = "Small floating window while you use other apps",
                        onClick = {
                            sheet = null
                            controlsVisible = false
                            val params = PictureInPictureParams.Builder()
                                .setAspectRatio(Rational(9, 16))
                                .build()
                            val entered = runCatching { activity?.enterPictureInPictureMode(params) == true }.getOrDefault(false)
                            Log.i("CinePlayer", "pipEnter entered=$entered file=${video.title}")
                        },
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Software video decoder", color = colors.onBackground, fontSize = 15.sp)
                            Text(
                                "Remembered for this video if hardware picture stalls.",
                                color = colors.secondaryText,
                                fontSize = 12.sp,
                            )
                        }
                        CineToggle(
                            glass = glass,
                            checked = forceSoftwareVideo,
                            onCheckedChange = { checked ->
                                val pos = player.currentPosition.coerceAtLeast(0L)
                                val dur = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: durationMs
                                resumeStore.save(video.uri, pos, dur)
                                recoveryStore.setForceSoftwareVideo(video.key, checked)
                                forceSoftwareVideo = checked
                                playerEpoch++
                                sheet = null
                            },
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Video decoder: ${activeVideoDecoder ?: "pending"} · Audio: ${activeAudioDecoder ?: "none"}",
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                    )
                    preflight?.let { pf ->
                        Text(
                            "Pre-flight: ${pf.badge.label} (${pf.reason})",
                            color = colors.secondaryText,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Text(
                        "Zoom: %.1f× · pinch the video to zoom (1×–3×).".format(zoom),
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Text(
                        "Saved for this movie: audio track, subtitles, delay, speed, reframe mode and zoom.",
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    }
                }

                null -> {}
            }
        }
    }
}

@Composable
private fun Phase6Pill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CineTheme.colors
    Text(
        text = text,
        color = if (selected) colors.onAccent else colors.onBackground,
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier
            .background(if (selected) colors.accent else colors.track, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(vertical = 9.dp),
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun currentBrightness(activity: Activity?): Float {
    val window = activity?.window ?: return 0.5f
    val attr = window.attributes.screenBrightness
    if (attr >= 0f) return attr.coerceIn(0.02f, 1f)
    val system = try {
        Settings.System.getInt(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
    } catch (_: Exception) {
        128
    }
    return (system / 255f).coerceIn(0.02f, 1f)
}

private fun applyBrightness(activity: Activity?, value: Float) {
    val window = activity?.window ?: return
    window.attributes = window.attributes.apply {
        screenBrightness = value.coerceIn(0.02f, 1f)
    }
}

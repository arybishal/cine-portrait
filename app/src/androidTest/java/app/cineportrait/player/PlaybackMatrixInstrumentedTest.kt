package app.cineportrait.player

import android.Manifest
import android.graphics.SurfaceTexture
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.Surface
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import app.cineportrait.player.library.MediaProbe
import app.cineportrait.player.player.CineRenderersFactory
import app.cineportrait.player.player.DeviceCodecCapabilities
import app.cineportrait.player.player.LibraryBadge
import app.cineportrait.player.player.PlaybackWatchdog
import app.cineportrait.player.player.PreflightChecker
import app.cineportrait.player.player.RecoveryLogStore
import app.cineportrait.player.player.VideoDecodePath
import app.cineportrait.player.player.WatchdogAction
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.FfmpegLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
@UnstableApi
class PlaybackMatrixInstrumentedTest {

    @get:Rule
    val permRule: GrantPermissionRule = if (Build.VERSION.SDK_INT >= 33) {
        GrantPermissionRule.grant(Manifest.permission.READ_MEDIA_VIDEO)
    } else {
        GrantPermissionRule.grant(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    @Test
    fun ffmpegLibraryIsAvailable() {
        assertTrue("FFmpeg native library must load on device", FfmpegLibrary.isAvailable())
        val caps = DeviceCodecCapabilities.snapshot()
        caps.videoDecoders.forEach { (mime, list) ->
            list.forEach { d ->
                Log.i(TAG, "Codec $mime -> ${d.name} hw=${d.isHardware} max=${d.maxWidth}x${d.maxHeight} 10bit=${d.supports10Bit}")
            }
        }
        Log.i(TAG, "FFmpeg version=${FfmpegLibrary.getVersion()} dts=${FfmpegLibrary.supportsFormat("audio/vnd.dts")} ac3=${FfmpegLibrary.supportsFormat("audio/ac3")} eac3=${FfmpegLibrary.supportsFormat("audio/eac3")}")
    }

    @Test
    fun verifyAllMatrixFilesProbePreflightPlaybackAndPauseResume() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val ctx = inst.targetContext
        val dir = File("/sdcard/Movies/CineMatrix")
        assertTrue("Matrix directory missing: ${dir.absolutePath}", dir.exists())

        val mediaFiles = dir.listFiles { f ->
            f.isFile && f.extension.lowercase() in setOf("mkv", "mp4", "mov", "avi", "webm")
        }?.sortedBy { it.name }.orEmpty()
        assertTrue("Expected matrix media files in ${dir.absolutePath}", mediaFiles.isNotEmpty())

        val caps = DeviceCodecCapabilities.snapshot()
        val reportLines = mutableListOf<String>()
        val failedFiles = mutableListOf<String>()

        for (file in mediaFiles) {
            val uri = Uri.fromFile(file)
            val probe = MediaProbe.probe(ctx, uri, file.name)
            val preflight = PreflightChecker.evaluate(probe, caps, forceSoftwareVideo = false)

            val videoDecRef = AtomicReference<String?>()
            val audioDecRef = AtomicReference<String?>()
            val errorRef = AtomicReference<PlaybackException?>()
            val frameCount = AtomicInteger(0)
            val firstFrameLatch = CountDownLatch(1)
            val readyLatch = CountDownLatch(1)
            val resumeAdvanceOk = AtomicReference(false)

            var playerRef: ExoPlayer? = null
            var surfaceTex: SurfaceTexture? = null
            var surface: Surface? = null

            val useSw = preflight.videoPath == VideoDecodePath.SW_FFMPEG
            inst.runOnMainSync {
                val st = SurfaceTexture(0).apply { setDefaultBufferSize(1280, 720) }
                val surf = Surface(st)
                surfaceTex = st
                surface = surf

                val player = ExoPlayer.Builder(ctx, CineRenderersFactory(ctx, useSw)).build()
                playerRef = player
                player.setVideoSurface(surf)
                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) readyLatch.countDown()
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        errorRef.compareAndSet(null, error)
                        readyLatch.countDown()
                        firstFrameLatch.countDown()
                    }
                })
                player.addAnalyticsListener(object : AnalyticsListener {
                    override fun onVideoDecoderInitialized(
                        eventTime: AnalyticsListener.EventTime,
                        decoderName: String,
                        initializedTimestampMs: Long,
                        initializationDurationMs: Long,
                    ) {
                        videoDecRef.set(decoderName)
                    }

                    override fun onAudioDecoderInitialized(
                        eventTime: AnalyticsListener.EventTime,
                        decoderName: String,
                        initializedTimestampMs: Long,
                        initializationDurationMs: Long,
                    ) {
                        audioDecRef.set(decoderName)
                    }

                    override fun onRenderedFirstFrame(
                        eventTime: AnalyticsListener.EventTime,
                        output: Any,
                        renderTimeMs: Long,
                    ) {
                        frameCount.incrementAndGet()
                        firstFrameLatch.countDown()
                    }
                })
                player.setMediaItem(MediaItem.fromUri(uri))
                player.prepare()
                player.playWhenReady = true
            }

            readyLatch.await(10, TimeUnit.SECONDS)
            firstFrameLatch.await(10, TimeUnit.SECONDS)

            // Test pause -> resume -> seek if playback started cleanly.
            if (errorRef.get() == null) {
                Thread.sleep(600)
                val posBeforePause = AtomicReference(0L)
                inst.runOnMainSync {
                    playerRef?.let { p ->
                        posBeforePause.set(p.currentPosition)
                        p.pause()
                    }
                }
                Thread.sleep(300)
                inst.runOnMainSync {
                    playerRef?.let { p ->
                        val dur = p.duration.takeIf { it > 0 } ?: 4000L
                        p.seekTo((dur * 0.4).toLong())
                        p.play()
                    }
                }
                Thread.sleep(900)
                val posAfterResume = AtomicReference(0L)
                val playingNow = AtomicReference(false)
                inst.runOnMainSync {
                    playerRef?.let { p ->
                        posAfterResume.set(p.currentPosition)
                        playingNow.set(p.isPlaying)
                    }
                }
                resumeAdvanceOk.set(errorRef.get() == null && frameCount.get() >= 1 && (playingNow.get() || posAfterResume.get() > 0L))
            }

            inst.runOnMainSync {
                playerRef?.release()
                surface?.release()
                surfaceTex?.release()
            }

            val err = errorRef.get()
            val vDec = videoDecRef.get() ?: "none"
            val aDec = audioDecRef.get() ?: "none"
            val status = when {
                err != null && preflight.badge == LibraryBadge.SOUND_ONLY -> "PASS_EXPECTED_SOUND_ONLY(${err.errorCodeName})"
                err != null -> {
                    failedFiles += "${file.name}: ${err.errorCodeName}"
                    "FAIL(${err.errorCodeName})"
                }
                frameCount.get() < 1 -> {
                    failedFiles += "${file.name}: 0 video frames rendered"
                    "FAIL(no_video_frame)"
                }
                !resumeAdvanceOk.get() -> {
                    failedFiles += "${file.name}: pause/resume check failed"
                    "FAIL(pause_resume)"
                }
                else -> "PASS"
            }

            val line = "${file.name} | container=${probe.container} | video=${probe.videoCodecLabel} (${probe.width}x${probe.height}) | " +
                "audio=${probe.audioTracks.joinToString("+") { it.codecLabel }} | subs=${probe.subtitleTracks.size} | " +
                "badge=${preflight.badge.label} | vDec=$vDec | aDec=$aDec | frames=${frameCount.get()} | $status"
            reportLines += line
            Log.i(TAG, line)
        }

        val bundle = Bundle().apply {
            putString("matrix_report", reportLines.joinToString("\n"))
        }
        inst.sendStatus(0, bundle)
        ctx.getExternalFilesDir(null)?.let { outDir ->
            File(outDir, "matrix_report.txt").writeText(reportLines.joinToString("\n"))
        }

        assertTrue("Some matrix files failed: $failedFiles", failedFiles.isEmpty())
    }

    @Test
    fun watchdogDetectsSoundOnlyStallAndRecoversWithoutLosingPosition() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val ctx = inst.targetContext
        val mkv = File("/sdcard/Movies/CineMatrix/matrix_01_h264_aac.mkv")
        assertTrue("Missing test MKV: ${mkv.absolutePath}", mkv.exists())

        val recoveryStore = RecoveryLogStore(ctx)
        recoveryStore.clearLogs()
        val watchdog = PlaybackWatchdog(stallThresholdMs = 1_500L, verifyTimeoutMs = 1_800L, initialNowMs = 0L)

        var playerRef: ExoPlayer? = null
        var st1: SurfaceTexture? = null
        var surf1: Surface? = null
        var st2: SurfaceTexture? = null
        var surf2: Surface? = null
        val frameLatch1 = CountDownLatch(1)
        val frameLatch2 = CountDownLatch(1)
        val stage = AtomicInteger(1)

        inst.runOnMainSync {
            val t1 = SurfaceTexture(0).apply { setDefaultBufferSize(1280, 720) }
            val s1 = Surface(t1)
            st1 = t1
            surf1 = s1
            val player = ExoPlayer.Builder(ctx, CineRenderersFactory(ctx, false)).build()
            playerRef = player
            player.setVideoSurface(s1)
            player.addAnalyticsListener(object : AnalyticsListener {
                override fun onRenderedFirstFrame(
                    eventTime: AnalyticsListener.EventTime,
                    output: Any,
                    renderTimeMs: Long,
                ) {
                    if (stage.get() == 1) frameLatch1.countDown()
                    else frameLatch2.countDown()
                }
            })
            player.setMediaItem(MediaItem.fromUri(Uri.fromFile(mkv)), 15_000L)
            player.prepare()
            player.playWhenReady = true
        }

        assertTrue("Initial frame must render", frameLatch1.await(8, TimeUnit.SECONDS))
        Thread.sleep(600)

        // Simulate sound-only stall: detach surface while audio continues advancing!
        inst.runOnMainSync {
            playerRef?.setVideoSurface(null)
            watchdog.onResumeFromLifecycle(nowMs = 1_000L)
            watchdog.onPlayingChanged(playing = true, positionMs = playerRef!!.currentPosition, nowMs = 1_000L)
        }

        // Advance audio position while no frames render -> Step 1
        Thread.sleep(500)
        var posBeforeStall = 0L
        inst.runOnMainSync { posBeforeStall = playerRef!!.currentPosition }
        val action1 = watchdog.tick(isPlaying = true, hasVideoTrack = true, positionMs = posBeforeStall + 1600L, nowMs = 2_600L)
        assertTrue("Expected Step 1 flush/keyframe, got $action1", action1 is WatchdogAction.FlushAndSeekKeyframe)

        // Step 1 fails (surface still detached) -> Step 2 recreate surface!
        val action2 = watchdog.tick(isPlaying = true, hasVideoTrack = true, positionMs = posBeforeStall + 3500L, nowMs = 4_500L)
        assertTrue("Expected Step 2 recreate surface, got $action2", action2 is WatchdogAction.RecreateSurface)

        stage.set(2)
        inst.runOnMainSync {
            val t2 = SurfaceTexture(0).apply { setDefaultBufferSize(1280, 720) }
            val s2 = Surface(t2)
            st2 = t2
            surf2 = s2
            playerRef?.setVideoSurface(s2)
            playerRef?.setSeekParameters(SeekParameters.CLOSEST_SYNC)
            playerRef?.seekTo((action2 as WatchdogAction.RecreateSurface).positionMs)
        }

        assertTrue("Recreated surface must render video frame", frameLatch2.await(8, TimeUnit.SECONDS))
        val recoveredStep = watchdog.onFrameRendered(nowMs = 5_000L)
        assertEquals(2, recoveredStep)

        recoveryStore.logRecovery("matrix_01_h264_aac.mkv", "H.264", "AAC", recoveredStep!!, "Instrumented test Step 2 recovery")
        val logs = recoveryStore.logs()
        assertNotNull(logs.firstOrNull())
        assertEquals(2, logs.first().stepWorked)

        var posAfter = 0L
        inst.runOnMainSync {
            posAfter = playerRef?.currentPosition ?: 0L
            playerRef?.release()
            surf1?.release()
            st1?.release()
            surf2?.release()
            st2?.release()
        }
        assertTrue("Position must not reset to 0 after recovery (was $posAfter)", posAfter >= 15_000L)
        Log.i(TAG, "Watchdog recovery test PASSED: step=$recoveredStep posAfter=$posAfter")
    }

    private companion object {
        const val TAG = "CineMatrixTest"
    }
}

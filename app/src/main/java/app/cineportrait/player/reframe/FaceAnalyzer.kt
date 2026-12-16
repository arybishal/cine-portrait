package app.cineportrait.player.reframe

import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.FaceDetector
import kotlin.math.abs

/**
 * Light on-device face detection on a downscaled sample frame (~320 px wide).
 *
 * Uses the platform [FaceDetector] so the app stays small and fully offline
 * (no Play Services download, no model asset, no new dependency). Runs on a
 * background thread at 3-5 detections per second, never on every frame.
 *
 * Also measures mouth movement per face from a small luma grid, used by
 * Speaker mode together with voice activity from the audio track.
 */
class FaceAnalyzer(private val maxFaces: Int = 4) {

    private val motion = FrameMotionDetector(cols = MOTION_COLS, rows = MOTION_ROWS)
    private var rgb565: Bitmap? = null
    private val lumaHistory = ArrayList<FloatArray>(MOUTH_HISTORY)
    private var gridW = 0
    private var gridH = 0

    fun reset() {
        motion.reset()
        lumaHistory.clear()
    }

    fun analyze(bitmap: Bitmap): FrameObservation {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return FrameObservation()

        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val obs = analyzeMotion(pixels, w, h)
        val grid = buildLumaGrid(pixels, w, h)
        val prevGrids = lumaHistory.filter { it.size == grid.size }
        val faces = detectFaces(bitmap, w, h, grid, prevGrids)
        // Keep a few previous grids: comparing against the last ~0.75 s avoids aliasing when
        // a moving mouth happens to be at the same position in two consecutive samples.
        lumaHistory.add(grid)
        while (lumaHistory.size > MOUTH_HISTORY) lumaHistory.removeAt(0)
        return obs.copy(faces = faces)
    }

    private fun analyzeMotion(pixels: IntArray, bw: Int, bh: Int): FrameObservation {
        val tw = MOTION_COLS
        val th = MOTION_ROWS
        val luma = FloatArray(tw * th)
        for (ty in 0 until th) {
            val y0 = ty * bh / th
            val y1 = ((ty + 1) * bh / th).coerceAtLeast(y0 + 1)
            for (tx in 0 until tw) {
                val x0 = tx * bw / tw
                val x1 = ((tx + 1) * bw / tw).coerceAtLeast(x0 + 1)
                var sum = 0f
                var n = 0
                for (y in y0 until y1) {
                    val row = y * bw
                    for (x in x0 until x1) {
                        val p = pixels[row + x]
                        val r = (p shr 16) and 0xFF
                        val g = (p shr 8) and 0xFF
                        val b = p and 0xFF
                        sum += (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                        n++
                    }
                }
                luma[ty * tw + tx] = if (n > 0) sum / n else 0f
            }
        }
        return motion.update(luma)
    }

    /** Half-resolution luma grid (2x2 pixel cells), used to read mouth movement per face. */
    private fun buildLumaGrid(pixels: IntArray, bw: Int, bh: Int): FloatArray {
        val gw = (bw / 2).coerceAtLeast(1)
        val gh = (bh / 2).coerceAtLeast(1)
        gridW = gw
        gridH = gh
        val grid = FloatArray(gw * gh)
        for (gy in 0 until gh) {
            val y0 = gy * bh / gh
            val y1 = ((gy + 1) * bh / gh).coerceAtLeast(y0 + 1)
            for (gx in 0 until gw) {
                val x0 = gx * bw / gw
                val x1 = ((gx + 1) * bw / gw).coerceAtLeast(x0 + 1)
                var sum = 0f
                var n = 0
                for (y in y0 until y1) {
                    val row = y * bw
                    for (x in x0 until x1) {
                        val p = pixels[row + x]
                        val r = (p shr 16) and 0xFF
                        val g = (p shr 8) and 0xFF
                        val b = p and 0xFF
                        sum += (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                        n++
                    }
                }
                grid[gy * gw + gx] = if (n > 0) sum / n else 0f
            }
        }
        return grid
    }

    private fun detectFaces(
        bitmap: Bitmap,
        w: Int,
        h: Int,
        grid: FloatArray,
        prevGrids: List<FloatArray>,
    ): List<FaceBox> {
        val bmp = toRgb565(bitmap)
        val detector = runCatching { FaceDetector(w, h, maxFaces) }.getOrNull() ?: return emptyList()
        val found = arrayOfNulls<FaceDetector.Face>(maxFaces)
        val count = runCatching { detector.findFaces(bmp, found) }.getOrDefault(0)
        if (count <= 0) return emptyList()
        val mid = android.graphics.PointF()
        val boxes = ArrayList<FaceBox>(count)
        for (i in 0 until count) {
            val face = found[i] ?: continue
            if (face.confidence() < MIN_CONFIDENCE) continue
            face.getMidPoint(mid)
            val eyes = face.eyesDistance()
            val cx = (mid.x / w).coerceIn(0f, 1f)
            val cy = (mid.y / h).coerceIn(0f, 1f)
            // Typical face width is about 2.4 eye distances.
            val size = (eyes * 2.4f / w).coerceIn(0.02f, 0.9f)
            val mouthMotion = mouthMotion(prevGrids, grid, w, h, mid.x, mid.y + eyes * 1.05f, eyes * 0.65f, eyes * 0.4f)
            boxes += FaceBox(cx = cx, cy = cy, size = size, mouthMotion = mouthMotion)
        }
        return boxes
    }

    /** Luma change inside the mouth box of a face, taking the strongest change against recent samples. */
    private fun mouthMotion(
        prevGrids: List<FloatArray>,
        cur: FloatArray,
        w: Int,
        h: Int,
        midX: Float,
        mouthCenterY: Float,
        halfW: Float,
        halfH: Float,
    ): Float {
        if (prevGrids.isEmpty() || gridW <= 0 || gridH <= 0) return 0f
        val cellW = w.toFloat() / gridW
        val cellH = h.toFloat() / gridH
        val x0 = ((midX - halfW) / cellW).toInt().coerceIn(0, gridW - 1)
        val x1 = ((midX + halfW) / cellW).toInt().coerceIn(x0 + 1, gridW)
        val y0 = ((mouthCenterY - halfH) / cellH).toInt().coerceIn(0, gridH - 1)
        val y1 = ((mouthCenterY + halfH) / cellH).toInt().coerceIn(y0 + 1, gridH)
        var best = 0f
        for (prev in prevGrids) {
            var sum = 0f
            var n = 0
            for (y in y0 until y1) {
                val row = y * gridW
                for (x in x0 until x1) {
                    val d = abs(cur[row + x] - prev[row + x])
                    // Ignore small luma changes (codec shimmer) so only real mouth movement counts.
                    if (d > MOUTH_NOISE_FLOOR) sum += d - MOUTH_NOISE_FLOOR
                    n++
                }
            }
            if (n > 0) {
                val motion = (sum / n) / MOUTH_FULL_SCALE
                if (motion > best) best = motion
            }
        }
        return best.coerceIn(0f, 1f)
    }

    private fun toRgb565(src: Bitmap): Bitmap {
        val reusable = rgb565
        if (reusable != null && reusable.width == src.width && reusable.height == src.height && !reusable.isRecycled) {
            Canvas(reusable).drawBitmap(src, 0f, 0f, null)
            return reusable
        }
        val created = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.RGB_565)
        Canvas(created).drawBitmap(src, 0f, 0f, null)
        rgb565 = created
        return created
    }

    private companion object {
        const val MIN_CONFIDENCE = 0.35f
        const val MOTION_COLS = 32
        const val MOTION_ROWS = 18
        const val MOUTH_FULL_SCALE = 0.08f
        const val MOUTH_NOISE_FLOOR = 0.06f
        const val MOUTH_HISTORY = 3
    }
}

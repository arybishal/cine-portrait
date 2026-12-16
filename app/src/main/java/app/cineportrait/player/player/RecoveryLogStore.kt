package app.cineportrait.player.player

import android.content.Context
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

data class RecoveryLogEntry(
    val timestampMs: Long,
    val fileTitle: String,
    val videoCodec: String,
    val audioCodec: String,
    val deviceModel: String,
    val androidApi: Int,
    /** 1 = flush+keyframe, 2 = recreate surface, 3 = software decoder fallback, 0 = failed. */
    val stepWorked: Int,
    val note: String,
)

/**
 * Local-only storage for per-file fallback decoder choices and pause->sound-only
 * watchdog recovery logs (PRIVACY.md: never leaves the device).
 */
class RecoveryLogStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("cine_portrait_recovery", Context.MODE_PRIVATE)

    fun shouldForceSoftwareVideo(fileKey: String): Boolean =
        prefs.getBoolean(KEY_SW_PREFIX + fileKey, false)

    fun setForceSoftwareVideo(fileKey: String, force: Boolean) {
        prefs.edit().apply {
            if (force) putBoolean(KEY_SW_PREFIX + fileKey, true)
            else remove(KEY_SW_PREFIX + fileKey)
        }.apply()
    }

    fun logRecovery(
        fileTitle: String,
        videoCodec: String,
        audioCodec: String,
        stepWorked: Int,
        note: String,
    ) {
        val entry = RecoveryLogEntry(
            timestampMs = System.currentTimeMillis(),
            fileTitle = fileTitle,
            videoCodec = videoCodec,
            audioCodec = audioCodec,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            androidApi = Build.VERSION.SDK_INT,
            stepWorked = stepWorked,
            note = note,
        )
        val updated = (listOf(entry) + logs()).take(MAX_LOGS)
        saveLogs(updated)
    }

    fun logs(): List<RecoveryLogEntry> {
        val raw = prefs.getString(KEY_LOGS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                RecoveryLogEntry(
                    timestampMs = obj.optLong("ts", 0L),
                    fileTitle = obj.optString("title", "Video"),
                    videoCodec = obj.optString("vcodec", "Unknown"),
                    audioCodec = obj.optString("acodec", "None"),
                    deviceModel = obj.optString("device", "Android"),
                    androidApi = obj.optInt("api", 0),
                    stepWorked = obj.optInt("step", 0),
                    note = obj.optString("note", ""),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun clearLogs() {
        prefs.edit().remove(KEY_LOGS).apply()
    }

    private fun saveLogs(entries: List<RecoveryLogEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject()
                    .put("ts", e.timestampMs)
                    .put("title", e.fileTitle)
                    .put("vcodec", e.videoCodec)
                    .put("acodec", e.audioCodec)
                    .put("device", e.deviceModel)
                    .put("api", e.androidApi)
                    .put("step", e.stepWorked)
                    .put("note", e.note)
            )
        }
        prefs.edit().putString(KEY_LOGS, arr.toString()).apply()
    }

    private companion object {
        const val KEY_LOGS = "recovery_logs"
        const val KEY_SW_PREFIX = "force_sw_"
        const val MAX_LOGS = 50
    }
}

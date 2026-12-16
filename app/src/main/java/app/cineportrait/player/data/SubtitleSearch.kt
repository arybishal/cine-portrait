package app.cineportrait.player.data

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

data class SubtitleTitle(
    val slug: String,
    val name: String,
    val year: Int,
    val type: String,
    val subtitlesCount: Int,
    val languages: List<String>,
)

data class SubtitleHit(
    val id: Int,
    val languageCode: String,
    val languageName: String,
    val fileName: String,
    val downloads: Int,
    val srtUrl: String,
)

/**
 * Online subtitle search, only on explicit user action.
 *
 * Source: MySubs.org public read-only JSON API (https://mysubs.org/api):
 * free, no key, no sign-up, 60 requests/minute per IP. Only the search text leaves
 * the phone; the movie file and its location are never sent.
 * Subtitle files are community uploads (copyright belongs to their uploaders);
 * the app downloads a file only when the user taps a result.
 */
class SubtitleSearchClient(
    private val baseUrl: String = "https://mysubs.org/api/v1",
    private val userAgent: String = "CinePortrait/0.6 (Android; subtitle search)",
) {
    fun searchTitles(query: String): List<SubtitleTitle> {
        val q = URLEncoder.encode(query.trim(), "UTF-8").replace("+", "%20")
        val json = getJson("$baseUrl/search?q=$q")
        val arr = json.optJSONArray("data") ?: return emptyList()
        val out = ArrayList<SubtitleTitle>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val langs = o.optJSONArray("languages")
            val list = ArrayList<String>()
            if (langs != null) for (j in 0 until langs.length()) list += langs.optString(j)
            out += SubtitleTitle(
                slug = o.optString("slug"),
                name = o.optString("name"),
                year = o.optInt("year"),
                type = o.optString("type"),
                subtitlesCount = o.optInt("subtitles_count"),
                languages = list,
            )
        }
        return out.filter { it.slug.isNotBlank() }
    }

    fun searchSubtitles(slug: String, lang: String? = null): List<SubtitleHit> {
        val encodedSlug = URLEncoder.encode(slug, "UTF-8").replace("+", "%20")
        val langPart = if (lang != null) "?lang=${URLEncoder.encode(lang, "UTF-8")}" else ""
        val json = getJson("$baseUrl/titles/$encodedSlug/subtitles$langPart")
        val arr = json.optJSONArray("data") ?: return emptyList()
        val out = ArrayList<SubtitleHit>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val langObj = o.optJSONObject("language")
            val file = o.optJSONObject("file")
            val urls = o.optJSONObject("urls") ?: continue
            val srt = urls.optString("srt")
            if (srt.isBlank()) continue
            out += SubtitleHit(
                id = o.optInt("id"),
                languageCode = langObj?.optString("code").orEmpty(),
                languageName = langObj?.optString("name")?.takeIf { it.isNotBlank() } ?: "Unknown",
                fileName = file?.optString("name").orEmpty().ifBlank { "subtitle.srt" },
                downloads = o.optInt("download_count"),
                srtUrl = srt,
            )
        }
        return out
    }

    /** Downloads the subtitle text (SRT/VTT). Fails honestly when the source returns an error. */
    fun downloadText(url: String): String {
        val conn = open(url, "text/plain, application/octet-stream")
        try {
            val code = conn.responseCode
            if (code != 200) throw IOException("Subtitle download failed (HTTP $code)")
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.size > 2 * 1024 * 1024) throw IOException("Subtitle file is too large")
            val text = String(bytes, Charsets.UTF_8)
            val head = text.trimStart().take(120).lowercase()
            if (head.startsWith("<!doctype") || head.startsWith("<html")) {
                throw IOException("Subtitle source returned a web page, not a subtitle file")
            }
            return text
        } finally {
            conn.disconnect()
        }
    }

    private fun getJson(url: String): JSONObject {
        val conn = open(url, "application/json")
        try {
            val code = conn.responseCode
            if (code == 429) throw IOException("Subtitle source is busy (HTTP 429); try again in a minute")
            if (code != 200) throw IOException("Subtitle search failed (HTTP $code)")
            val body = conn.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
            return JSONObject(body)
        } finally {
            conn.disconnect()
        }
    }

    private fun open(url: String, accept: String): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 8_000
        conn.readTimeout = 12_000
        conn.requestMethod = "GET"
        conn.setRequestProperty("User-Agent", userAgent)
        conn.setRequestProperty("Accept", accept)
        conn.instanceFollowRedirects = true
        return conn
    }
}

/** Stores external subtitle copies in app storage so per-movie memory can restore them. */
object SubtitleStorage {
    fun saveDownloaded(context: Context, movieKey: String, subtitleId: Int, text: String): File {
        val dir = File(context.applicationContext.filesDir, "subtitles")
        dir.mkdirs()
        val file = File(dir, "${hash(movieKey)}_$subtitleId.srt")
        file.writeText(text)
        return file
    }

    fun saveImported(context: Context, movieKey: String, displayName: String, text: String): File {
        val dir = File(context.applicationContext.filesDir, "subtitles")
        dir.mkdirs()
        val ext = when (displayName.substringAfterLast('.', "").lowercase()) {
            "vtt" -> "vtt"
            "ass", "ssa" -> "ass"
            else -> "srt"
        }
        val safe = displayName.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9_-]"), "_").take(24).ifBlank { "subtitle" }
        val file = File(dir, "${hash(movieKey)}_$safe.$ext")
        file.writeText(text)
        return file
    }

    private fun hash(key: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
        return digest.take(6).joinToString("") { "%02x".format(it) }
    }
}

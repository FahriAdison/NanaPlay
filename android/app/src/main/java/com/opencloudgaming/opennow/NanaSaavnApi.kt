package com.opencloudgaming.opennow

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * NanaPlay 1.0.31 — JioSaavn client for online music.
 *
 * Replaces the YouTube InnerTube backend (1.0.26–1.0.30), which proved
 * unreliable for playback (throttling, HTTP 403, "source unavailable").
 * JioSaavn serves free, no-auth, direct CDN stream URLs (aac.saavncdn.com)
 * that are not IP-bound and need no Range/UA hacks — ExoPlayer plays them
 * with a plain request.
 *
 * Uses the ShnwazDev public JioSaavn API wrapper. API docs/response shapes
 * follow the sumitkolhe/jiosaavn-api (MIT) project it is based on.
 * Unofficial — treat every call as fallible; the UI shows
 * "Online music temporarily unavailable" instead of crashing.
 */
enum class NanaOnlineMusicSource {
    YOUTUBE_MUSIC,
    JIOSAAVN,
}

data class NanaOnlineTrack(
    val saavnId: String,
    val title: String,
    val artist: String,
    val durationText: String,
    val thumbnailUrl: String?,
    val playCountText: String?,
    val source: NanaOnlineMusicSource = NanaOnlineMusicSource.JIOSAAVN,
    val streamPageUrl: String? = null,
    val durationSeconds: Long = 0L,
    val stableKey: String = nextMusicTrackStableKey(),
)

internal fun formatOnlineMusicDuration(totalSeconds: Long): String {
    if (totalSeconds <= 0L) return ""
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

internal fun formatPlaybackDurationMs(totalMs: Long): String =
    formatOnlineMusicDuration(totalMs.coerceAtLeast(0L) / 1000L).ifEmpty { "0:00" }

internal fun formatOnlineMusicPlayCount(count: Long): String? {
    if (count <= 0L) return null
    return when {
        count >= 1_000_000L -> "${count / 1_000_000L}M plays"
        count >= 1_000L -> "${count / 1_000L}K plays"
        else -> "$count plays"
    }
}

class NanaSaavnException(message: String, cause: Throwable? = null) : Exception(message, cause)

object NanaSaavnApi {

    /**
     * 1.0.59 — base-URL fallback chain. The primary is a personal Vercel
     * deployment; if it goes down the whole online-music feature used to die.
     * Fallbacks are other public deployments of the same sumitkolhe/jiosaavn-api
     * project with identical endpoint shapes (verified: saavn.sumit.co live and
     * response-compatible on 2026-10-13; saavn.dev is the project's well-known
     * public host). Tried in order; the last working one is tried first next
     * time so a dead primary doesn't cost a 15s connect timeout on every call.
     */
    private val BASE_URLS = listOf(
        "https://shnwazdev-jiosaavn-apii.vercel.app",
        "https://saavn.sumit.co",
        "https://saavn.dev",
    )

    @Volatile
    private var preferredBase: String = BASE_URLS[0]

    private const val PER_HOST_TIMEOUT_MS = 20_000L

    private val http = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        // Bound each host attempt to 20s (~60s max across 3 fallback hosts).
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    /**
     * Search JioSaavn for songs matching [query]. Returns up to [limit]
     * song results (id, title, artist, duration, thumbnail, play count).
     */
    suspend fun searchSongs(query: String, limit: Int = 50): List<NanaOnlineTrack> =
        withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val body = get("/api/search/songs?query=$encoded&limit=$limit")
            parseSongList(toSongArray(body))
        }

    /**
     * Resolve the best-quality direct stream URL for a JioSaavn song [id].
     * Returns null when unavailable.
     */
    suspend fun resolveAudioUrl(id: String): String? = withContext(Dispatchers.IO) {
        val body = get("/api/songs/$id")
        val songs = toSongArray(body)
        var bestUrl: String? = null
        var bestKbps = -1
        for (i in 0 until songs.length()) {
            val song = songs.optJSONObject(i) ?: continue
            // 1.0.59: the API can return extra entries — only trust the song
            // we actually asked for, so a wrong track's audio can never play.
            if (song.optString("id") != id) continue
            val downloads = song.optJSONArray("downloadUrl") ?: continue
            for (j in 0 until downloads.length()) {
                val entry = downloads.optJSONObject(j) ?: continue
                val url = entry.optString("url").takeIf { it.isNotBlank() } ?: continue
                // Quality looks like "320kbps" — parse the leading number.
                val kbps = entry.optString("quality").takeWhile { it.isDigit() }
                    .toIntOrNull() ?: 0
                // Cleartext is blocked by network_security_config, so any http://
                // stream URL would fail deterministically in ExoPlayer. The
                // JioSaavn CDN (saavncdn.com) serves the same paths over TLS,
                // so upgrade instead of accepting/bouncing http.
                val streamUrl = when {
                    url.startsWith("https://", ignoreCase = true) -> url
                    url.startsWith("http://", ignoreCase = true) -> "https://" + url.substring(7)
                    else -> continue
                }
                if (kbps > bestKbps) {
                    bestKbps = kbps
                    bestUrl = streamUrl
                }
            }
        }
        bestUrl
    }

    // ---- response parsing ----

    /** Response formats seen in the wild:
     *  - bare JSON array: [...]
     *  - {"success":true,"data":{"results":[...]}}  (search endpoint, current)
     *  - {"data":[...]}  (song endpoint, older)
     */
    private fun toSongArray(body: String): JSONArray {
        val trimmed = body.trim()
        return if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            root.optJSONObject("data")?.optJSONArray("results")
                ?: root.optJSONArray("data")
                ?: JSONArray()
        }
    }

    private fun parseSongList(songs: JSONArray): List<NanaOnlineTrack> {
        val out = ArrayList<NanaOnlineTrack>()
        for (i in 0 until songs.length()) {
            parseSong(songs.optJSONObject(i))?.let { out.add(it) }
        }
        return out
    }

    private fun parseSong(song: JSONObject?): NanaOnlineTrack? {
        song ?: return null
        val id = song.optString("id").takeIf { it.isNotBlank() } ?: return null
        val title = song.optString("name").takeIf { it.isNotBlank() } ?: return null
        val artist = song.optJSONObject("artists")
            ?.optJSONArray("primary")
            ?.optJSONObject(0)
            ?.optString("name")
            ?.takeIf { it.isNotBlank() }
            ?: "Unknown artist"
        val durationSec = song.optInt("duration", 0).toLong().coerceAtLeast(0L)
        val durationText = formatOnlineMusicDuration(durationSec)
        val thumbnailUrl = pickThumbnail(song.optJSONArray("image"))
        val playCountText = formatOnlineMusicPlayCount(song.optLong("playCount", 0))
        return NanaOnlineTrack(
            saavnId = id,
            title = title,
            artist = artist,
            durationText = durationText,
            thumbnailUrl = thumbnailUrl,
            playCountText = playCountText,
            source = NanaOnlineMusicSource.JIOSAAVN,
            durationSeconds = durationSec,
        )
    }

    private fun pickThumbnail(images: JSONArray?): String? {
        if (images == null || images.length() == 0) return null
        // Prefer 150x150; fall back to the largest available.
        for (i in 0 until images.length()) {
            val img = images.optJSONObject(i) ?: continue
            if (img.optString("quality") == "150x150") {
                return img.optString("url").takeIf { it.isNotBlank() }
            }
        }
        return images.optJSONObject(images.length() - 1)
            ?.optString("url")?.takeIf { it.isNotBlank() }
    }

    /**
     * 1.0.59 — try each base URL in order (preferred last-working one first).
     * Throws the last failure when every host is unreachable.
     */
    private suspend fun get(path: String): String {
        val ordered = listOf(preferredBase) + BASE_URLS.filter { it != preferredBase }
        var lastError: NanaSaavnException? = null
        for (base in ordered) {
            try {
                val body = withTimeoutOrNull(PER_HOST_TIMEOUT_MS) {
                    getOnce("$base$path")
                } ?: throw NanaSaavnException("JioSaavn request timed out")
                preferredBase = base
                return body
            } catch (e: NanaSaavnException) {
                lastError = e
            }
        }
        throw lastError ?: NanaSaavnException("JioSaavn request failed")
    }

    private fun getOnce(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()
        try {
            http.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw NanaSaavnException("JioSaavn HTTP ${resp.code}")
                }
                return resp.body?.string()
                    ?: throw NanaSaavnException("JioSaavn empty response")
            }
        } catch (e: NanaSaavnException) {
            throw e
        } catch (e: Exception) {
            throw NanaSaavnException("JioSaavn request failed", e)
        }
    }
}

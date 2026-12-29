package com.dungeondescent

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import android.util.Xml
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Collections
import java.util.Locale

data class ArchiveTape(
    val videoId: String,
    val rawTitle: String,
    val artist: String,
    val albumTitle: String,
    val tagsHint: String,
    val publishedDate: String,
    val youtubeUrl: String,
    val thumbnailUrl: String
)

data class ArtistSearchItem(
    val id: String,
    val name: String,
    val type: String,
    val country: String,
    val years: String,
    val disambiguation: String,
    val tags: List<String>,
    val isCuratedLocal: Boolean = false
)

data class ReleaseGroupItem(
    val id: String,
    val title: String,
    val primaryType: String,
    val secondaryTypes: List<String>,
    val firstReleaseDate: String,
    val coverUrl: String? = null,
    val source: String = "MusicBrainz"
) {
    val year: String get() = firstReleaseDate.take(4)
    val categoryLabel: String
        get() = when {
            secondaryTypes.any { it.equals("Live", true) } -> "Live"
            secondaryTypes.any { it.equals("Compilation", true) } -> "Compilation"
            primaryType.isNotBlank() -> primaryType
            else -> "Tape"
        }
    val resolvedCoverUrl: String?
        get() = coverUrl?.takeIf { it.isNotBlank() }
            ?: if (!id.startsWith("discogs:") && !id.startsWith("lastfm:") && !id.startsWith("curated:")) {
                "https://coverartarchive.org/release-group/$id/front-1200"
            } else null
}

data class RelatedArtistItem(
    val id: String?,
    val name: String,
    val role: String,
    val years: String
)

data class ExternalLinkItem(
    val label: String,
    val url: String
)

data class ArtistFullProfile(
    val id: String?,
    val name: String,
    val type: String,
    val origin: String,
    val years: String,
    val disambiguation: String,
    val tags: List<String>,
    val bio: String,
    val heroArtUrl: String?,
    val verifiedBandcampUrl: String?,
    val releases: List<ReleaseGroupItem>,
    val relatedArtists: List<RelatedArtistItem>,
    val externalLinks: List<ExternalLinkItem>,
    val discographySource: String,
    val curated: CuratedArtist? = null,
    val fallbackNote: String? = null
)

data class TrackItem(
    val number: String,
    val title: String,
    val duration: String
)

data class AlbumTracklist(
    val releaseTitle: String,
    val releaseDate: String,
    val label: String,
    val catalogNumber: String,
    val tracks: List<TrackItem>
)

data class ArtWithPalette(
    val bitmap: ImageBitmap,
    val atmosphere: AtmospherePalette
)

private class HttpStatusException(val code: Int, val retryAfterSec: Long?) :
    RuntimeException("HTTP $code")

private fun JSONObject.cleanString(key: String): String {
    if (isNull(key)) return ""
    return optString(key, "").trim()
}

private fun formatLifeSpan(obj: JSONObject?): String {
    if (obj == null) return ""
    val begin = obj.cleanString("begin").take(4)
    val end = obj.cleanString("end").take(4)
    val ended = obj.optBoolean("ended", false)
    return when {
        begin.isBlank() && end.isBlank() -> ""
        end.isNotBlank() -> "$begin – $end"
        ended -> "$begin – ended"
        else -> "$begin – present"
    }
}

private fun formatDuration(ms: Long): String {
    if (ms <= 0L) return ""
    val totalSec = ms / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

object DungeonNetwork {
    private const val USER_AGENT =
        "DungeonDescent/1.1 ( dungeondescent-android@users.noreply.github.com )"
    private const val DSA_CHANNEL_ID = "UChmm356a5qe1luUsoatAgjA"

    @Volatile var discogsToken: String = ""
    @Volatile var lastFmApiKey: String = ""

    private val mbMutex = Mutex()
    private var lastMbFinishedAt = 0L

    private var cachedArchivesFeed: List<ArchiveTape>? = null
    private val profileCache = LruCache<String, ArtistFullProfile>(35)
    private val tracklistCache = LruCache<String, AlbumTracklist>(40)
    private val artCache = LruCache<String, ArtWithPalette>(80)
    private val missingArt = Collections.synchronizedSet(mutableSetOf<String>())

    fun clearProfileCache() {
        profileCache.evictAll()
    }

    private fun openFollowingRedirects(startUrl: String, timeoutMs: Int = 14000, authHeader: String? = null): HttpURLConnection {
        var currentUrl = startUrl
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json, application/xml, text/xml, text/html, image/*")
                if (!authHeader.isNullOrBlank()) {
                    setRequestProperty("Authorization", authHeader)
                }
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) throw RuntimeException("Empty redirect location")
                val resolved = URL(URL(currentUrl), loc).toString()
                currentUrl = if (resolved.startsWith("http://") &&
                    (resolved.contains("archive.org") || resolved.contains("coverartarchive.org"))
                ) {
                    resolved.replaceFirst("http://", "https://")
                } else {
                    resolved
                }
            } else {
                return conn
            }
        }
        throw RuntimeException("Too many redirects")
    }

    private fun httpGetString(urlStr: String, authHeader: String? = null): String {
        val conn = openFollowingRedirects(urlStr, authHeader = authHeader)
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                val retryAfter = conn.getHeaderField("Retry-After")?.trim()?.toLongOrNull()
                throw HttpStatusException(code, retryAfter)
            }
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun mbGetJson(urlStr: String): JSONObject = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        val backoffDelaysMs = longArrayOf(1800L, 3200L)

        for (attempt in 0..2) {
            val bodyResult = mbMutex.withLock {
                val now = System.currentTimeMillis()
                val waitMs = 1350L - (now - lastMbFinishedAt)
                if (waitMs > 0) delay(waitMs)
                try {
                    Result.success(httpGetString(urlStr))
                } catch (e: Exception) {
                    Result.failure(e)
                } finally {
                    lastMbFinishedAt = System.currentTimeMillis()
                }
            }

            if (bodyResult.isSuccess) return@withContext JSONObject(bodyResult.getOrThrow())

            val err = bodyResult.exceptionOrNull() as? Exception ?: RuntimeException("MusicBrainz failed")
            lastError = err
            val retryable = err !is HttpStatusException || err.code == 503 || err.code == 429 || err.code >= 500
            if (!retryable || attempt == 2) break
            delay(backoffDelaysMs[attempt])
        }
        throw lastError ?: RuntimeException("MusicBrainz request failed")
    }

    private fun extractAtmosphere(bmp: Bitmap): AtmospherePalette {
        val baseCanvas = Color(0xFF0C0D0F)
        val baseSurface = Color(0xFF14161A)
        val fallbackAccent = Color(0xFFC8A97E)

        val palette = try {
            Palette.from(bmp).generate()
        } catch (_: Exception) {
            return DungeonAtlas.DefaultAtmosphere
        }

        val darkRgb = palette.darkMutedSwatch?.rgb
            ?: palette.dominantSwatch?.rgb
            ?: palette.mutedSwatch?.rgb
        val accentRgb = palette.lightMutedSwatch?.rgb
            ?: palette.mutedSwatch?.rgb
            ?: palette.vibrantSwatch?.rgb
            ?: palette.lightVibrantSwatch?.rgb

        val tintedCanvas = if (darkRgb != null) lerp(baseCanvas, Color(darkRgb), 0.17f) else baseCanvas
        val tintedSurface = if (darkRgb != null) lerp(baseSurface, Color(darkRgb), 0.22f) else baseSurface

        var accent = if (accentRgb != null) Color(accentRgb) else fallbackAccent
        if (accent.luminance() < 0.28f) accent = lerp(accent, Color(0xFFE6DACA), 0.55f)
        else if (accent.luminance() > 0.85f) accent = lerp(accent, Color(0xFFC8A97E), 0.35f)

        return AtmospherePalette(tintedCanvas, tintedSurface, accent, "Sampled from Cover Art")
    }

    suspend fun loadArtWithPalette(urlStr: String): ArtWithPalette? {
        if (urlStr.isBlank()) return null
        artCache.get(urlStr)?.let { return it }
        if (urlStr in missingArt) return null

        return withContext(Dispatchers.IO) {
            try {
                val conn = openFollowingRedirects(urlStr, timeoutMs = 10000)
                try {
                    if (conn.responseCode !in 200..299) {
                        missingArt.add(urlStr)
                        return@withContext null
                    }
                    val bmp = conn.inputStream.use { BitmapFactory.decodeStream(it) }
                    if (bmp != null) {
                        val atmo = extractAtmosphere(bmp)
                        val result = ArtWithPalette(bmp.asImageBitmap(), atmo)
                        artCache.put(urlStr, result)
                        result
                    } else {
                        missingArt.add(urlStr)
                        null
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (_: Exception) {
                missingArt.add(urlStr)
                null
            }
        }
    }

    suspend fun fetchOpenGraphPreview(pageUrl: String): Pair<String?, String?> = withContext(Dispatchers.IO) {
        try {
            val html = httpGetString(pageUrl).take(32000)
            val ogImage = Regex("""property=["']og:image["'][^>]*content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.get(1)
            val ogDesc = Regex("""property=["']og:description["'][^>]*content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.get(1)
                ?.replace("&amp;", "&")
                ?.replace("&quot;", "\"")
                ?.replace("&#39;", "'")
            ogImage to ogDesc
        } catch (_: Exception) {
            null to null
        }
    }

    suspend fun fetchDungeonSynthArchivesFeed(forceRefresh: Boolean = false): List<ArchiveTape> {
        if (!forceRefresh) cachedArchivesFeed?.let { return it }
        return withContext(Dispatchers.IO) {
            val feedUrl = "https://www.youtube.com/feeds/videos.xml?channel_id=$DSA_CHANNEL_ID"
            val conn = openFollowingRedirects(feedUrl, timeoutMs = 12000)
            try {
                if (conn.responseCode !in 200..299) throw HttpStatusException(conn.responseCode, null)
                val tapes = mutableListOf<ArchiveTape>()
                val parser = Xml.newPullParser()
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                parser.setInput(conn.inputStream, "UTF-8")

                var insideEntry = false
                var videoId = ""
                var title = ""
                var published = ""
                var linkUrl = ""

                var eventType = parser.eventType
                while (eventType != XmlPullParser.END_DOCUMENT) {
                    when (eventType) {
                        XmlPullParser.START_TAG -> when (parser.name) {
                            "entry" -> { insideEntry = true; videoId = ""; title = ""; published = ""; linkUrl = "" }
                            "yt:videoId" -> if (insideEntry) videoId = parser.nextText().trim()
                            "title" -> if (insideEntry) title = parser.nextText().trim()
                            "published" -> if (insideEntry) published = parser.nextText().trim().take(10)
                            "link" -> if (insideEntry) {
                                val href = parser.getAttributeValue(null, "href").orEmpty()
                                if (href.contains("youtube.com/watch")) linkUrl = href
                            }
                        }
                        XmlPullParser.END_TAG -> if (parser.name == "entry" && insideEntry) {
                            insideEntry = false
                            if (videoId.isNotBlank() && title.isNotBlank()) {
                                tapes.add(parseArchiveTapeTitle(videoId, title, published, linkUrl))
                            }
                        }
                    }
                    eventType = parser.next()
                }
                cachedArchivesFeed = tapes
                tapes
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun parseArchiveTapeTitle(
        videoId: String,
        rawTitle: String,
        publishedDate: String,
        linkUrl: String
    ): ArchiveTape {
        val cleaned = rawTitle.replace(Regex("^\\[[^\\]]+\\]\\s*"), "").trim()
        val parenMatches = Regex("\\(([^)]+)\\)").findAll(cleaned).map { it.groupValues[1].trim() }.toList()
        val tagsHint = parenMatches
            .filterNot { it.matches(Regex("\\d{4}")) || it.equals("Compilation", true) }
            .joinToString(" · ")
        val withoutParens = cleaned
            .replace(Regex("\\s*\\([^)]*\\)\\s*$"), "")
            .replace(Regex("\\s*\\([^)]*\\)\\s*$"), "")
            .trim()

        var artist = withoutParens
        var album = ""
        for (sep in listOf(" - ", " – ", " — ")) {
            if (withoutParens.contains(sep)) {
                val parts = withoutParens.split(sep, limit = 2)
                artist = parts[0].trim()
                album = parts[1].trim()
                break
            }
        }

        return ArchiveTape(
            videoId = videoId,
            rawTitle = rawTitle,
            artist = artist,
            albumTitle = album,
            tagsHint = tagsHint,
            publishedDate = publishedDate,
            youtubeUrl = linkUrl.ifBlank { "https://www.youtube.com/watch?v=$videoId" },
            thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        )
    }

    suspend fun searchArtists(rawQuery: String): List<ArtistSearchItem> {
        val clean = rawQuery.trim()
        if (clean.isBlank()) return emptyList()

        val localMatches = DungeonAtlas.Artists
            .filter {
                it.name.contains(clean, ignoreCase = true) ||
                    it.styleLine.contains(clean, ignoreCase = true) ||
                    it.essentialTapes.any { t -> t.contains(clean, ignoreCase = true) }
            }
            .map { cur ->
                val biome = DungeonAtlas.biomeById(cur.biomeId)
                ArtistSearchItem(
                    id = "local:${cur.name}",
                    name = cur.name,
                    type = "Curated Codex",
                    country = cur.country,
                    years = cur.activeYears,
                    disambiguation = cur.styleLine,
                    tags = listOf(biome.name) + cur.labels.take(2),
                    isCuratedLocal = true
                )
            }

        val mbMatches = try {
            val sanitized = clean.replace(Regex("[+\\-&|!(){}\\[\\]^\"~*?:\\\\/]"), " ").trim()
            if (sanitized.isBlank()) emptyList()
            else {
                val encoded = URLEncoder.encode(sanitized, "UTF-8")
                val json = mbGetJson("https://musicbrainz.org/ws/2/artist/?query=$encoded&fmt=json&limit=15")
                val arr = json.optJSONArray("artists")
                val out = mutableListOf<ArtistSearchItem>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val a = arr.getJSONObject(i)
                        val name = a.cleanString("name")
                        val country = a.cleanString("country").ifBlank {
                            a.optJSONObject("area")?.cleanString("name").orEmpty()
                        }
                        out.add(
                            ArtistSearchItem(
                                id = a.cleanString("id"),
                                name = name,
                                type = a.cleanString("type"),
                                country = country,
                                years = formatLifeSpan(a.optJSONObject("life-span")),
                                disambiguation = a.cleanString("disambiguation"),
                                tags = emptyList()
                            )
                        )
                    }
                }
                out
            }
        } catch (_: Exception) {
            emptyList()
        }

        // Discogs artist fallback when MusicBrainz returns sparse or empty results
        val discogsMatches = if (localMatches.size + mbMatches.size < 4) {
            withContext(Dispatchers.IO) {
                try {
                    val enc = URLEncoder.encode(clean, "UTF-8")
                    val auth = discogsToken.trim().takeIf { it.isNotBlank() }?.let { "Discogs token=$it" }
                    val raw = httpGetString(
                        "https://api.discogs.com/database/search?q=$enc&type=artist&per_page=10",
                        authHeader = auth
                    )
                    val results = JSONObject(raw).optJSONArray("results") ?: return@withContext emptyList()
                    val out = mutableListOf<ArtistSearchItem>()
                    for (i in 0 until results.length()) {
                        val obj = results.getJSONObject(i)
                        val name = obj.cleanString("title")
                        if (name.isBlank()) continue
                        out.add(
                            ArtistSearchItem(
                                id = "discogs:${obj.optLong("id")}",
                                name = name,
                                type = "Discogs Artist",
                                country = "",
                                years = "",
                                disambiguation = "Indexed on Discogs",
                                tags = listOf("Discogs")
                            )
                        )
                    }
                    out
                } catch (_: Exception) {
                    emptyList()
                }
            }
        } else {
            emptyList()
        }

        val combined = mutableListOf<ArtistSearchItem>()
        val seen = mutableSetOf<String>()
        for (local in localMatches) {
            val mbMatch = mbMatches.firstOrNull { it.name.equals(local.name, ignoreCase = true) }
            combined.add(mbMatch?.copy(disambiguation = local.disambiguation, tags = local.tags, isCuratedLocal = true) ?: local)
            seen.add(local.name.lowercase())
        }
        for (mb in mbMatches) {
            if (mb.name.lowercase() !in seen) {
                combined.add(mb)
                seen.add(mb.name.lowercase())
            }
        }
        for (dc in discogsMatches) {
            if (dc.name.lowercase() !in seen) {
                combined.add(dc)
                seen.add(dc.name.lowercase())
            }
        }
        return combined
    }

    // Zero-key Discogs fallback (or 60/min when user supplies a personal token)
    private suspend fun fetchDiscogsFallback(artistName: String): Pair<List<ReleaseGroupItem>, String?> =
        withContext(Dispatchers.IO) {
            try {
                val enc = URLEncoder.encode(artistName, "UTF-8")
                val auth = discogsToken.trim().takeIf { it.isNotBlank() }?.let { "Discogs token=$it" }
                val raw = httpGetString(
                    "https://api.discogs.com/database/search?artist=$enc&type=release&per_page=25",
                    authHeader = auth
                )
                val results = JSONObject(raw).optJSONArray("results") ?: return@withContext emptyList<ReleaseGroupItem>() to null
                val out = mutableListOf<ReleaseGroupItem>()
                val seenTitles = mutableSetOf<String>()
                var hero: String? = null

                for (i in 0 until results.length()) {
                    val obj = results.getJSONObject(i)
                    val fullTitle = obj.cleanString("title")
                    val albumName = if (fullTitle.contains(" - ")) fullTitle.substringAfter(" - ").trim() else fullTitle
                    if (albumName.isBlank() || albumName.lowercase() in seenTitles) continue
                    seenTitles.add(albumName.lowercase())

                    val cover = obj.cleanString("cover_image").takeIf { it.startsWith("http") && !it.contains("spacer.gif") }
                    if (hero == null && cover != null) hero = cover

                    val year = obj.cleanString("year")
                    val fmt = obj.optJSONArray("format")?.optString(0).orEmpty().ifBlank { "Tape" }
                    out.add(
                        ReleaseGroupItem(
                            id = "discogs:${obj.optLong("id")}",
                            title = albumName,
                            primaryType = fmt,
                            secondaryTypes = emptyList(),
                            firstReleaseDate = year,
                            coverUrl = cover,
                            source = "Discogs"
                        )
                    )
                }
                out.sortedByDescending { it.year } to hero
            } catch (_: Exception) {
                emptyList<ReleaseGroupItem>() to null
            }
        }

    // Optional Last.fm enrichment (only runs when user pastes a free Last.fm API key)
    private suspend fun fetchLastFmEnrichment(artistName: String): Triple<String, List<ReleaseGroupItem>, List<RelatedArtistItem>> =
        withContext(Dispatchers.IO) {
            val key = lastFmApiKey.trim()
            if (key.isBlank()) return@withContext Triple("", emptyList(), emptyList())
            val enc = URLEncoder.encode(artistName, "UTF-8")

            val bio = try {
                val raw = httpGetString("https://ws.audioscrobbler.com/2.0/?method=artist.getInfo&artist=$enc&api_key=$key&format=json")
                JSONObject(raw).optJSONObject("artist")?.optJSONObject("bio")?.cleanString("summary").orEmpty()
                    .replace(Regex("<a[^>]*>.*?</a>"), "").trim()
            } catch (_: Exception) { "" }

            val albums = try {
                val raw = httpGetString("https://ws.audioscrobbler.com/2.0/?method=artist.getTopAlbums&artist=$enc&limit=20&api_key=$key&format=json")
                val arr = JSONObject(raw).optJSONObject("topalbums")?.optJSONArray("album")
                val list = mutableListOf<ReleaseGroupItem>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val title = o.cleanString("name")
                        if (title.isBlank() || title.equals("(null)", true)) continue
                        val imgArr = o.optJSONArray("image")
                        val cover = imgArr?.let {
                            it.optJSONObject(it.length() - 1)?.cleanString("#text")?.takeIf { u -> u.startsWith("http") }
                        }
                        list.add(
                            ReleaseGroupItem(
                                id = "lastfm:${title.lowercase()}",
                                title = title,
                                primaryType = "Release",
                                secondaryTypes = emptyList(),
                                firstReleaseDate = "",
                                coverUrl = cover,
                                source = "Last.fm"
                            )
                        )
                    }
                }
                list
            } catch (_: Exception) { emptyList() }

            val similar = try {
                val raw = httpGetString("https://ws.audioscrobbler.com/2.0/?method=artist.getSimilar&artist=$enc&limit=12&api_key=$key&format=json")
                val arr = JSONObject(raw).optJSONObject("similarartists")?.optJSONArray("artist")
                val list = mutableListOf<RelatedArtistItem>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val n = o.cleanString("name")
                        if (n.isNotBlank()) list.add(RelatedArtistItem(null, n, "Last.fm similar", ""))
                    }
                }
                list
            } catch (_: Exception) { emptyList() }

            Triple(bio, albums, similar)
        }

    suspend fun resolveArtistProfile(mbidOrLocal: String?, artistName: String): ArtistFullProfile {
        val cacheKey = (mbidOrLocal?.takeIf { it.isNotBlank() && !it.startsWith("local:") && !it.startsWith("discogs:") }
            ?: "name:${artistName.lowercase()}")
        profileCache.get(cacheKey)?.let { return it }

        val curated = DungeonAtlas.findCuratedArtist(artistName)
        var resolvedMbid = mbidOrLocal?.takeIf { it.isNotBlank() && !it.startsWith("local:") && !it.startsWith("discogs:") }

        if (resolvedMbid == null) {
            resolvedMbid = try {
                val sanitized = artistName.replace(Regex("[+\\-&|!(){}\\[\\]^\"~*?:\\\\/]"), " ").trim()
                val encoded = URLEncoder.encode(sanitized, "UTF-8")
                val json = mbGetJson("https://musicbrainz.org/ws/2/artist/?query=$encoded&fmt=json&limit=5")
                val arr = json.optJSONArray("artists")
                var found: String? = null
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        if (obj.cleanString("name").equals(artistName, ignoreCase = true)) {
                            found = obj.cleanString("id")
                            break
                        }
                    }
                }
                found
            } catch (_: Exception) { null }
        }

        // 1. MusicBrainz primary fetch (if available)
        val baseProfile = if (resolvedMbid != null) {
            try {
                fetchMusicBrainzProfile(resolvedMbid, curated)
            } catch (_: Exception) {
                buildFallbackProfile(artistName, curated, null)
            }
        } else {
            buildFallbackProfile(artistName, curated, null)
        }

        // 2. Discogs waterfall if MusicBrainz discography is empty
        var discSource = baseProfile.discographySource
        var releases = baseProfile.releases
        var heroArt = baseProfile.heroArtUrl
        if (releases.isEmpty()) {
            val (discogsReleases, discogsHero) = fetchDiscogsFallback(baseProfile.name)
            if (discogsReleases.isNotEmpty()) {
                releases = discogsReleases
                discSource = "Discogs"
                if (heroArt.isNullOrBlank()) heroArt = discogsHero
            }
        }

        // 3. Last.fm enrichment (if user set an optional key)
        var bio = baseProfile.bio
        val related = baseProfile.relatedArtists.toMutableList()
        if (lastFmApiKey.isNotBlank()) {
            val (lfmBio, lfmAlbums, lfmSimilar) = fetchLastFmEnrichment(baseProfile.name)
            if (bio.isBlank() && lfmBio.isNotBlank()) bio = lfmBio
            if (releases.isEmpty() && lfmAlbums.isNotEmpty()) {
                releases = lfmAlbums
                discSource = "Last.fm"
                if (heroArt.isNullOrBlank()) heroArt = lfmAlbums.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl
            }
            lfmSimilar.forEach { s ->
                if (related.none { it.name.equals(s.name, true) }) related.add(s)
            }
        }

        // 4. Shared-label & biome neighbors so underground projects always surface peers
        val biomeId = curated?.biomeId ?: DungeonAtlas.inferBiomeFromText(baseProfile.tags.joinToString(" "))?.id
        DungeonAtlas.sharedLabelNeighbors(baseProfile.name, curated?.labels.orEmpty(), biomeId).forEach { n ->
            if (related.none { it.name.equals(n.name, true) }) {
                related.add(RelatedArtistItem(null, n.name, "${DungeonAtlas.biomeById(n.biomeId).name} peer", n.activeYears))
            }
        }

        // 5. OpenGraph preview art fallback from Dungeon Codex page if still missing cover art
        if (heroArt.isNullOrBlank()) {
            val codexUrl = DungeonAtlas.dungeonCodexArtistUrl(baseProfile.name, curated)
            val (ogImg, ogDesc) = fetchOpenGraphPreview(codexUrl)
            if (!ogImg.isNullOrBlank()) heroArt = ogImg
            if (bio.isBlank() && !ogDesc.isNullOrBlank()) bio = ogDesc
        }

        val finalProfile = baseProfile.copy(
            bio = bio,
            heroArtUrl = heroArt,
            releases = releases,
            relatedArtists = related,
            discographySource = discSource,
            fallbackNote = if (releases.isEmpty()) "No discography indexed on MusicBrainz or Discogs. Use Bandcamp or YT Archives below to explore tapes." else null
        )
        profileCache.put(cacheKey, finalProfile)
        return finalProfile
    }

    private fun buildFallbackProfile(artistName: String, curated: CuratedArtist?, note: String?): ArtistFullProfile {
        val biome = curated?.let { DungeonAtlas.biomeById(it.biomeId) } ?: DungeonAtlas.inferBiomeFromText(artistName)
        val neighbors = curated?.sonicNeighbors?.map { RelatedArtistItem(null, it, "Sonic neighbor", "") }
            ?: biome?.anchorArtists?.filterNot { it.equals(artistName, true) }?.map { RelatedArtistItem(null, it, "${biome.name} peer", "") }
            ?: emptyList()
        val tags = buildList {
            biome?.let { add(it.name) }
            curated?.labels?.forEach { add(it) }
            if (isEmpty()) add("Dungeon Synth")
        }
        return ArtistFullProfile(
            id = null,
            name = curated?.name ?: artistName,
            type = curated?.styleLine ?: "Underground Dungeon Synth",
            origin = curated?.country ?: "",
            years = curated?.activeYears ?: "",
            disambiguation = "",
            tags = tags,
            bio = curated?.lore ?: "",
            heroArtUrl = null,
            verifiedBandcampUrl = curated?.verifiedBandcampUrl,
            releases = emptyList(),
            relatedArtists = neighbors,
            externalLinks = emptyList(),
            discographySource = "Curated Codex",
            curated = curated,
            fallbackNote = note
        )
    }

    private suspend fun fetchMusicBrainzProfile(mbid: String, curated: CuratedArtist?): ArtistFullProfile {
        val artistJson = mbGetJson(
            "https://musicbrainz.org/ws/2/artist/$mbid?inc=release-groups+tags+genres+artist-rels+url-rels&fmt=json"
        )
        val name = artistJson.cleanString("name")
        val type = curated?.styleLine ?: artistJson.cleanString("type")
        val years = formatLifeSpan(artistJson.optJSONObject("life-span")).ifBlank { curated?.activeYears.orEmpty() }
        val beginArea = artistJson.optJSONObject("begin-area")?.cleanString("name").orEmpty()
        val area = artistJson.optJSONObject("area")?.cleanString("name").orEmpty()
        val country = artistJson.cleanString("country")
        val origin = listOf(beginArea, area.ifBlank { country }).filter { it.isNotBlank() }.distinct().joinToString(", ")
            .ifBlank { curated?.country.orEmpty() }

        val tagScores = linkedMapOf<String, Int>()
        listOf("genres", "tags").forEach { field ->
            val arr = artistJson.optJSONArray(field) ?: return@forEach
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val tName = obj.cleanString("name")
                if (tName.isNotBlank()) tagScores[tName] = maxOf(tagScores[tName] ?: 0, obj.optInt("count", 0))
            }
        }
        val tags = buildList {
            curated?.let { add(DungeonAtlas.biomeById(it.biomeId).name) }
            addAll(tagScores.entries.sortedByDescending { it.value }.take(8).map { it.key })
        }.distinct().take(10)

        val related = mutableListOf<RelatedArtistItem>()
        val links = mutableListOf<ExternalLinkItem>()
        var wikiUrl: String? = null
        var wikidataId: String? = null
        var verifiedBandcamp: String? = curated?.verifiedBandcampUrl

        artistJson.optJSONArray("relations")?.let { rels ->
            for (i in 0 until rels.length()) {
                val r = rels.getJSONObject(i)
                when (r.cleanString("target-type")) {
                    "artist" -> {
                        val ta = r.optJSONObject("artist") ?: continue
                        val tId = ta.cleanString("id")
                        val tName = ta.cleanString("name")
                        if (tId.isNotBlank() && tName.isNotBlank()) {
                            related.add(RelatedArtistItem(tId, tName, r.cleanString("type").replaceFirstChar { it.uppercase() }, formatLifeSpan(r)))
                        }
                    }
                    "url" -> {
                        val res = r.optJSONObject("url")?.cleanString("resource").orEmpty()
                        if (res.isBlank()) continue
                        if (res.contains("en.wikipedia.org/wiki/")) wikiUrl = res
                        else if (res.contains("wikidata.org/wiki/Q")) wikidataId = res.substringAfterLast("/")
                        if (res.contains(".bandcamp.com") && verifiedBandcamp.isNullOrBlank()) verifiedBandcamp = res

                        val pretty = when {
                            res.contains("bandcamp.com") -> "Bandcamp"
                            res.contains("discogs.com") -> "Discogs"
                            res.contains("metal-archives.com") -> "Metal Archives"
                            res.contains("rateyourmusic.com") -> "Rate Your Music"
                            res.contains("youtube.com") -> "YouTube"
                            else -> null
                        }
                        if (pretty != null && links.none { it.url == res }) links.add(ExternalLinkItem(pretty, res))
                    }
                }
            }
        }

        curated?.sonicNeighbors?.forEach { n ->
            if (related.none { it.name.equals(n, true) }) related.add(RelatedArtistItem(null, n, "Sonic neighbor", ""))
        }

        val releases = parseReleaseGroups(artistJson.optJSONArray("release-groups"))
        val (wikiBio, wikiThumb) = fetchWikipediaSummary(name, wikiUrl, wikidataId)
        val combinedBio = when {
            curated != null && wikiBio.isNotBlank() -> "${curated.lore}\n\n$wikiBio"
            curated != null -> curated.lore
            else -> wikiBio
        }
        val heroArt = releases.firstOrNull { it.primaryType.equals("Album", true) }?.resolvedCoverUrl
            ?: releases.firstOrNull()?.resolvedCoverUrl
            ?: wikiThumb

        return ArtistFullProfile(
            id = mbid,
            name = name,
            type = type,
            origin = origin,
            years = years,
            disambiguation = artistJson.cleanString("disambiguation"),
            tags = tags,
            bio = combinedBio,
            heroArtUrl = heroArt,
            verifiedBandcampUrl = verifiedBandcamp,
            releases = releases,
            relatedArtists = related.distinctBy { it.name.lowercase() },
            externalLinks = links.sortedBy { it.label },
            discographySource = if (releases.isNotEmpty()) "MusicBrainz" else "None",
            curated = curated
        )
    }

    private fun parseReleaseGroups(rgArr: JSONArray?): List<ReleaseGroupItem> {
        val releases = mutableListOf<ReleaseGroupItem>()
        if (rgArr != null) {
            for (i in 0 until rgArr.length()) {
                val rg = rgArr.getJSONObject(i)
                val secTypes = mutableListOf<String>()
                rg.optJSONArray("secondary-types")?.let { secArr ->
                    for (s in 0 until secArr.length()) secArr.optString(s).trim().takeIf { it.isNotBlank() }?.let { secTypes.add(it) }
                }
                releases.add(
                    ReleaseGroupItem(
                        id = rg.cleanString("id"),
                        title = rg.cleanString("title"),
                        primaryType = rg.cleanString("primary-type"),
                        secondaryTypes = secTypes,
                        firstReleaseDate = rg.cleanString("first-release-date"),
                        source = "MusicBrainz"
                    )
                )
            }
        }
        return releases.sortedWith(compareByDescending<ReleaseGroupItem> { it.firstReleaseDate }.thenBy { it.title })
    }

    private suspend fun fetchWikipediaSummary(artistName: String, wikiUrl: String?, wikidataId: String?): Pair<String, String?> =
        withContext(Dispatchers.IO) {
            try {
                var wikiTitle = wikiUrl?.substringAfter("/wiki/")?.substringBefore("#")
                if (wikiTitle.isNullOrBlank() && !wikidataId.isNullOrBlank()) {
                    val wdJson = JSONObject(httpGetString("https://www.wikidata.org/w/api.php?action=wbgetentities&ids=$wikidataId&props=sitelinks&sitefilter=enwiki&format=json"))
                    val enTitle = wdJson.optJSONObject("entities")?.optJSONObject(wikidataId)?.optJSONObject("sitelinks")?.optJSONObject("enwiki")?.cleanString("title")
                    if (!enTitle.isNullOrBlank()) wikiTitle = URLEncoder.encode(enTitle.replace(" ", "_"), "UTF-8")
                }
                val titleToQuery = wikiTitle ?: URLEncoder.encode(artistName.replace(" ", "_"), "UTF-8")
                val json = JSONObject(httpGetString("https://en.wikipedia.org/api/rest_v1/page/summary/$titleToQuery"))
                if (json.cleanString("type") == "disambiguation") return@withContext "" to null
                json.cleanString("extract") to json.optJSONObject("thumbnail")?.cleanString("source")?.ifBlank { null }
            } catch (_: Exception) {
                "" to null
            }
        }

    suspend fun fetchTracklist(releaseGroupId: String): AlbumTracklist {
        if (releaseGroupId.startsWith("discogs:") || releaseGroupId.startsWith("lastfm:")) {
            return AlbumTracklist("", "", releaseGroupId.substringBefore(":").replaceFirstChar { it.uppercase() }, "", emptyList())
        }
        tracklistCache.get(releaseGroupId)?.let { return it }

        val json = mbGetJson("https://musicbrainz.org/ws/2/release?release-group=$releaseGroupId&inc=recordings+labels&limit=5&fmt=json")
        val arr = json.optJSONArray("releases") ?: return AlbumTracklist("", "", "", "", emptyList())
        val rel = (0 until arr.length()).map { arr.getJSONObject(it) }
            .firstOrNull { (it.optJSONArray("media")?.length() ?: 0) > 0 && it.cleanString("status").equals("Official", true) }
            ?: arr.optJSONObject(0) ?: return AlbumTracklist("", "", "", "", emptyList())

        val tracks = mutableListOf<TrackItem>()
        rel.optJSONArray("media")?.let { mediaArr ->
            for (m in 0 until mediaArr.length()) {
                mediaArr.getJSONObject(m).optJSONArray("tracks")?.let { tArr ->
                    for (t in 0 until tArr.length()) {
                        val tr = tArr.getJSONObject(t)
                        tracks.add(TrackItem(tr.cleanString("number").ifBlank { "${tracks.size + 1}" }, tr.cleanString("title"), formatDuration(tr.optLong("length", 0L))))
                    }
                }
            }
        }
        val firstLabel = rel.optJSONArray("label-info")?.optJSONObject(0)
        val result = AlbumTracklist(
            releaseTitle = rel.cleanString("title"),
            releaseDate = rel.cleanString("date"),
            label = firstLabel?.optJSONObject("label")?.cleanString("name").orEmpty(),
            catalogNumber = firstLabel?.cleanString("catalog-number").orEmpty(),
            tracks = tracks
        )
        if (tracks.isNotEmpty()) tracklistCache.put(releaseGroupId, result)
        return result
    }
}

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
    val firstReleaseDate: String
) {
    val year: String get() = firstReleaseDate.take(4)
    val categoryLabel: String
        get() = when {
            secondaryTypes.any { it.equals("Live", true) } -> "Live"
            secondaryTypes.any { it.equals("Compilation", true) } -> "Compilation"
            primaryType.isNotBlank() -> primaryType
            else -> "Tape"
        }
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
    val releases: List<ReleaseGroupItem>,
    val relatedArtists: List<RelatedArtistItem>,
    val externalLinks: List<ExternalLinkItem>,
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
        "DungeonDescent/1.0 ( dungeondescent-android@users.noreply.github.com )"
    private const val DSA_CHANNEL_ID = "UChmm356a5qe1luUsoatAgjA"

    private val mbMutex = Mutex()
    private var lastMbFinishedAt = 0L

    private var cachedArchivesFeed: List<ArchiveTape>? = null
    private val profileCache = LruCache<String, ArtistFullProfile>(30)
    private val tracklistCache = LruCache<String, AlbumTracklist>(40)
    private val artCache = LruCache<String, ArtWithPalette>(60)
    private val missingArt = Collections.synchronizedSet(mutableSetOf<String>())

    private fun openFollowingRedirects(startUrl: String, timeoutMs: Int = 14000): HttpURLConnection {
        var currentUrl = startUrl
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json, application/xml, text/xml, image/*")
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

    private fun httpGetString(urlStr: String): String {
        val conn = openFollowingRedirects(urlStr)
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
        val backoffDelaysMs = longArrayOf(1800L, 3200L, 5000L)

        for (attempt in 0..3) {
            val bodyResult = mbMutex.withLock {
                val now = System.currentTimeMillis()
                val waitMs = 1500L - (now - lastMbFinishedAt)
                if (waitMs > 0) delay(waitMs)
                try {
                    Result.success(httpGetString(urlStr))
                } catch (e: Exception) {
                    Result.failure(e)
                } finally {
                    lastMbFinishedAt = System.currentTimeMillis()
                }
            }

            if (bodyResult.isSuccess) {
                return@withContext JSONObject(bodyResult.getOrThrow())
            }

            val err = bodyResult.exceptionOrNull() as? Exception
                ?: RuntimeException("MusicBrainz request failed")
            lastError = err

            val retryable = when (err) {
                is HttpStatusException -> err.code == 503 || err.code == 429 || err.code >= 500
                else -> true
            }
            if (!retryable || attempt == 3) break

            val retryAfterMs = (err as? HttpStatusException)?.retryAfterSec?.times(1000L)
            val pauseMs = (retryAfterMs ?: backoffDelaysMs[attempt]).coerceIn(1500L, 10000L)
            delay(pauseMs)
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

        val tintedCanvas = if (darkRgb != null) {
            lerp(baseCanvas, Color(darkRgb), 0.17f)
        } else {
            baseCanvas
        }
        val tintedSurface = if (darkRgb != null) {
            lerp(baseSurface, Color(darkRgb), 0.22f)
        } else {
            baseSurface
        }

        var accent = if (accentRgb != null) Color(accentRgb) else fallbackAccent
        // Guarantee readable light accent on dark nocturnal canvas
        if (accent.luminance() < 0.28f) {
            accent = lerp(accent, Color(0xFFE6DACA), 0.55f)
        } else if (accent.luminance() > 0.85f) {
            accent = lerp(accent, Color(0xFFC8A97E), 0.35f)
        }

        return AtmospherePalette(
            canvas = tintedCanvas,
            surface = tintedSurface,
            accent = accent,
            label = "Sampled from Cover Art"
        )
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

    // Live RSS feed from The Dungeon Synth Archives (YouTube) — zero API key
    suspend fun fetchDungeonSynthArchivesFeed(forceRefresh: Boolean = false): List<ArchiveTape> {
        if (!forceRefresh) {
            cachedArchivesFeed?.let { return it }
        }
        return withContext(Dispatchers.IO) {
            val feedUrl = "https://www.youtube.com/feeds/videos.xml?channel_id=$DSA_CHANNEL_ID"
            val conn = openFollowingRedirects(feedUrl, timeoutMs = 12000)
            try {
                if (conn.responseCode !in 200..299) {
                    throw HttpStatusException(conn.responseCode, null)
                }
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
                        XmlPullParser.START_TAG -> {
                            when (parser.name) {
                                "entry" -> {
                                    insideEntry = true
                                    videoId = ""
                                    title = ""
                                    published = ""
                                    linkUrl = ""
                                }
                                "yt:videoId" -> if (insideEntry) videoId = parser.nextText().trim()
                                "title" -> if (insideEntry) title = parser.nextText().trim()
                                "published" -> if (insideEntry) published = parser.nextText().trim().take(10)
                                "link" -> if (insideEntry) {
                                    val href = parser.getAttributeValue(null, "href").orEmpty()
                                    if (href.contains("youtube.com/watch")) linkUrl = href
                                }
                            }
                        }
                        XmlPullParser.END_TAG -> {
                            if (parser.name == "entry" && insideEntry) {
                                insideEntry = false
                                if (videoId.isNotBlank() && title.isNotBlank()) {
                                    tapes.add(parseArchiveTapeTitle(videoId, title, published, linkUrl))
                                }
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
        val cleaned = rawTitle
            .replace(Regex("^\\[[^\\]]+\\]\\s*"), "")
            .trim()
        val parenMatches = Regex("\\(([^)]+)\\)").findAll(cleaned).map { it.groupValues[1].trim() }.toList()
        val tagsHint = parenMatches
            .filterNot { it.matches(Regex("\\d{4}")) || it.equals("Compilation", true) }
            .joinToString(" · ")
        val withoutTrailingParens = cleaned
            .replace(Regex("\\s*\\([^)]*\\)\\s*$"), "")
            .replace(Regex("\\s*\\([^)]*\\)\\s*$"), "")
            .trim()

        val splitSeparators = listOf(" - ", " – ", " — ")
        var artist = withoutTrailingParens
        var album = ""
        for (sep in splitSeparators) {
            if (withoutTrailingParens.contains(sep)) {
                val parts = withoutTrailingParens.split(sep, limit = 2)
                artist = parts[0].trim()
                album = parts[1].trim()
                break
            }
        }

        val finalUrl = linkUrl.ifBlank { "https://www.youtube.com/watch?v=$videoId" }
        val thumbUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        return ArchiveTape(
            videoId = videoId,
            rawTitle = rawTitle,
            artist = artist,
            albumTitle = album,
            tagsHint = tagsHint,
            publishedDate = publishedDate,
            youtubeUrl = finalUrl,
            thumbnailUrl = thumbUrl
        )
    }

    suspend fun searchArtists(rawQuery: String): List<ArtistSearchItem> {
        val clean = rawQuery.trim()
        if (clean.isBlank()) return emptyList()

        // Always surface curated dungeon synth dossiers first so underground artists never hit blank screens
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
            if (sanitized.isBlank()) {
                emptyList()
            } else {
                val encoded = URLEncoder.encode(sanitized, "UTF-8")
                val json = mbGetJson("https://musicbrainz.org/ws/2/artist/?query=$encoded&fmt=json&limit=15")
                val arr = json.optJSONArray("artists")
                val out = mutableListOf<ArtistSearchItem>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val a = arr.getJSONObject(i)
                        val name = a.cleanString("name")
                        val tagsArr = a.optJSONArray("tags")
                        val tags = mutableListOf<Pair<String, Int>>()
                        if (tagsArr != null) {
                            for (t in 0 until tagsArr.length()) {
                                val to = tagsArr.getJSONObject(t)
                                val tName = to.cleanString("name")
                                if (tName.isNotBlank()) tags.add(tName to to.optInt("count", 0))
                            }
                        }
                        val topTags = tags.sortedByDescending { it.second }.take(4).map { it.first }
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
                                tags = topTags
                            )
                        )
                    }
                }
                out
            }
        } catch (_: Exception) {
            emptyList()
        }

        // Deduplicate by lowercase name while preferring MusicBrainz ID enriched with curated lore
        val combined = mutableListOf<ArtistSearchItem>()
        val seenNames = mutableSetOf<String>()
        for (local in localMatches) {
            val mbMatch = mbMatches.firstOrNull { it.name.equals(local.name, ignoreCase = true) }
            if (mbMatch != null) {
                combined.add(
                    mbMatch.copy(
                        disambiguation = local.disambiguation,
                        tags = (local.tags + mbMatch.tags).distinct().take(4),
                        isCuratedLocal = true
                    )
                )
            } else {
                combined.add(local)
            }
            seenNames.add(local.name.lowercase())
        }
        for (mb in mbMatches) {
            if (mb.name.lowercase() !in seenNames) {
                combined.add(mb)
                seenNames.add(mb.name.lowercase())
            }
        }
        return combined
    }

    private fun parseReleaseGroups(rgArr: JSONArray?): List<ReleaseGroupItem> {
        val releases = mutableListOf<ReleaseGroupItem>()
        if (rgArr != null) {
            for (i in 0 until rgArr.length()) {
                val rg = rgArr.getJSONObject(i)
                val secArr = rg.optJSONArray("secondary-types")
                val secTypes = mutableListOf<String>()
                if (secArr != null) {
                    for (s in 0 until secArr.length()) {
                        val st = secArr.optString(s, "").trim()
                        if (st.isNotBlank()) secTypes.add(st)
                    }
                }
                releases.add(
                    ReleaseGroupItem(
                        id = rg.cleanString("id"),
                        title = rg.cleanString("title"),
                        primaryType = rg.cleanString("primary-type"),
                        secondaryTypes = secTypes,
                        firstReleaseDate = rg.cleanString("first-release-date")
                    )
                )
            }
        }
        return releases.sortedWith(
            compareByDescending<ReleaseGroupItem> { it.firstReleaseDate.isNotBlank() }
                .thenByDescending { it.firstReleaseDate }
                .thenBy { it.title }
        )
    }

    suspend fun resolveArtistProfile(mbidOrLocal: String?, artistName: String): ArtistFullProfile {
        val cacheKey = (mbidOrLocal?.takeIf { it.isNotBlank() && !it.startsWith("local:") }
            ?: "name:${artistName.lowercase()}")
        profileCache.get(cacheKey)?.let { return it }

        val curated = DungeonAtlas.findCuratedArtist(artistName)

        // If we only have a name or local ID, try resolving an MBID cleanly
        var resolvedMbid = mbidOrLocal?.takeIf { it.isNotBlank() && !it.startsWith("local:") }
        if (resolvedMbid == null) {
            resolvedMbid = try {
                val sanitized = artistName.replace(Regex("[+\\-&|!(){}\\[\\]^\"~*?:\\\\/]"), " ").trim()
                val encoded = URLEncoder.encode(sanitized, "UTF-8")
                val json = mbGetJson("https://musicbrainz.org/ws/2/artist/?query=$encoded&fmt=json&limit=5")
                val arr = json.optJSONArray("artists")
                var found: String? = null
                if (arr != null && arr.length() > 0) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        if (obj.cleanString("name").equals(artistName, ignoreCase = true)) {
                            found = obj.cleanString("id")
                            break
                        }
                    }
                }
                found
            } catch (_: Exception) {
                null
            }
        }

        if (resolvedMbid != null) {
            try {
                val live = fetchMusicBrainzProfile(resolvedMbid, curated)
                profileCache.put(cacheKey, live)
                return live
            } catch (e: Exception) {
                // Fall back gracefully to curated or open-atlas dossier so underground DS artists still work
                return buildFallbackProfile(artistName, curated, "Live MusicBrainz lookup unavailable (${e.message ?: "offline"}). Showing Codex & direct archive links.")
            }
        }

        return buildFallbackProfile(
            artistName = artistName,
            curated = curated,
            note = if (curated != null) null else "Not cataloged in MusicBrainz—underground bedroom tapes often live on Bandcamp, DS Archives, and The Dungeon Synth Archives."
        )
    }

    private fun buildFallbackProfile(
        artistName: String,
        curated: CuratedArtist?,
        note: String?
    ): ArtistFullProfile {
        val biome = curated?.let { DungeonAtlas.biomeById(it.biomeId) }
            ?: DungeonAtlas.inferBiomeFromText(artistName)
        val neighborItems = curated?.sonicNeighbors?.map { n ->
            RelatedArtistItem(id = null, name = n, role = "Sonic neighbor", years = "")
        } ?: biome?.anchorArtists?.filterNot { it.equals(artistName, true) }?.map { n ->
            RelatedArtistItem(id = null, name = n, role = "${biome.name} peer", years = "")
        } ?: emptyList()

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
            releases = emptyList(),
            relatedArtists = neighborItems,
            externalLinks = emptyList(),
            curated = curated,
            fallbackNote = note
        )
    }

    private suspend fun fetchMusicBrainzProfile(
        mbid: String,
        curated: CuratedArtist?
    ): ArtistFullProfile {
        val artistJson = mbGetJson(
            "https://musicbrainz.org/ws/2/artist/$mbid?inc=release-groups+tags+genres+artist-rels+url-rels&fmt=json"
        )

        val name = artistJson.cleanString("name")
        val type = curated?.styleLine ?: artistJson.cleanString("type")
        val disambiguation = artistJson.cleanString("disambiguation")
        val years = formatLifeSpan(artistJson.optJSONObject("life-span")).ifBlank { curated?.activeYears.orEmpty() }

        val beginArea = artistJson.optJSONObject("begin-area")?.cleanString("name").orEmpty()
        val area = artistJson.optJSONObject("area")?.cleanString("name").orEmpty()
        val country = artistJson.cleanString("country")
        val origin = listOf(beginArea, area.ifBlank { country })
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
            .ifBlank { curated?.country.orEmpty() }

        val tagScores = linkedMapOf<String, Int>()
        listOf("genres", "tags").forEach { field ->
            val arr = artistJson.optJSONArray(field) ?: return@forEach
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val tName = obj.cleanString("name")
                val cnt = obj.optInt("count", 0)
                if (tName.isNotBlank()) tagScores[tName] = maxOf(tagScores[tName] ?: 0, cnt)
            }
        }
        val mbTags = tagScores.entries.sortedByDescending { it.value }.take(8).map { it.key }
        val tags = buildList {
            curated?.let { add(DungeonAtlas.biomeById(it.biomeId).name) }
            addAll(mbTags)
        }.distinct().take(10)

        val related = mutableListOf<RelatedArtistItem>()
        val links = mutableListOf<ExternalLinkItem>()
        var wikiUrl: String? = null
        var wikidataId: String? = null

        val rels = artistJson.optJSONArray("relations")
        if (rels != null) {
            for (i in 0 until rels.length()) {
                val r = rels.getJSONObject(i)
                val targetType = r.cleanString("target-type")
                val relType = r.cleanString("type")

                if (targetType == "artist") {
                    val targetArtist = r.optJSONObject("artist") ?: continue
                    val targetId = targetArtist.cleanString("id")
                    val targetName = targetArtist.cleanString("name")
                    if (targetId.isBlank() || targetName.isBlank()) continue

                    val direction = r.cleanString("direction")
                    val baseRole = when {
                        relType == "member of band" && direction == "forward" -> "Member of"
                        relType == "member of band" -> "Member"
                        else -> relType.replaceFirstChar { it.uppercase() }
                    }
                    related.add(
                        RelatedArtistItem(
                            id = targetId,
                            name = targetName,
                            role = baseRole,
                            years = formatLifeSpan(r)
                        )
                    )
                } else if (targetType == "url") {
                    val resource = r.optJSONObject("url")?.cleanString("resource").orEmpty()
                    if (resource.isBlank()) continue
                    if (resource.contains("en.wikipedia.org/wiki/")) wikiUrl = resource
                    else if (resource.contains("wikidata.org/wiki/Q")) wikidataId = resource.substringAfterLast("/")

                    val prettyLabel = when {
                        resource.contains("bandcamp.com") -> "Bandcamp"
                        resource.contains("discogs.com") -> "Discogs"
                        resource.contains("metal-archives.com") -> "Metal Archives"
                        resource.contains("rateyourmusic.com") -> "Rate Your Music"
                        resource.contains("dungeonsynth") -> "Dungeon Synth Archive"
                        resource.contains("youtube.com") -> "YouTube"
                        relType == "official homepage" -> "Official Site"
                        else -> null
                    }
                    if (prettyLabel != null && links.none { it.url == resource }) {
                        links.add(ExternalLinkItem(prettyLabel, resource))
                    }
                }
            }
        }

        // Merge curated sonic neighbors with MusicBrainz member/project relations
        curated?.sonicNeighbors?.forEach { neighbor ->
            if (related.none { it.name.equals(neighbor, true) }) {
                related.add(RelatedArtistItem(id = null, name = neighbor, role = "Sonic neighbor", years = ""))
            }
        }

        val uniqueRelated = related
            .groupBy { it.name.lowercase() }
            .map { (_, items) ->
                val first = items.first()
                first.copy(role = items.map { it.role }.distinct().joinToString(" · "))
            }

        val initialReleases = parseReleaseGroups(artistJson.optJSONArray("release-groups"))
        val finalReleases = if (initialReleases.size >= 25) {
            try {
                val rgJson = mbGetJson(
                    "https://musicbrainz.org/ws/2/release-group?artist=$mbid&limit=100&fmt=json"
                )
                val expanded = parseReleaseGroups(rgJson.optJSONArray("release-groups"))
                if (expanded.isNotEmpty()) expanded else initialReleases
            } catch (_: Exception) {
                initialReleases
            }
        } else {
            initialReleases
        }

        val (wikiBio, wikiThumb) = fetchWikipediaSummary(name, wikiUrl, wikidataId)
        val combinedBio = when {
            curated != null && wikiBio.isNotBlank() -> "${curated.lore}\n\n$wikiBio"
            curated != null -> curated.lore
            else -> wikiBio
        }

        // Prefer first release-group album cover for hero artwork so Palette samples the actual tape art!
        val primaryAlbumCover = finalReleases
            .firstOrNull { it.primaryType.equals("Album", true) }
            ?.let { "https://coverartarchive.org/release-group/${it.id}/front-500" }
            ?: finalReleases.firstOrNull()?.let { "https://coverartarchive.org/release-group/${it.id}/front-500" }

        return ArtistFullProfile(
            id = mbid,
            name = name,
            type = type,
            origin = origin,
            years = years,
            disambiguation = disambiguation,
            tags = tags,
            bio = combinedBio,
            heroArtUrl = primaryAlbumCover ?: wikiThumb,
            releases = finalReleases,
            relatedArtists = uniqueRelated,
            externalLinks = links.sortedBy { it.label },
            curated = curated
        )
    }

    private suspend fun fetchWikipediaSummary(
        artistName: String,
        wikiUrl: String?,
        wikidataId: String?
    ): Pair<String, String?> = withContext(Dispatchers.IO) {
        try {
            var wikiTitle: String? = wikiUrl?.substringAfter("/wiki/")?.substringBefore("#")

            if (wikiTitle.isNullOrBlank() && !wikidataId.isNullOrBlank()) {
                val wdRaw = httpGetString(
                    "https://www.wikidata.org/w/api.php?action=wbgetentities&ids=$wikidataId&props=sitelinks&sitefilter=enwiki&format=json"
                )
                val wdJson = JSONObject(wdRaw)
                val entity = wdJson.optJSONObject("entities")?.optJSONObject(wikidataId)
                val enTitle = entity?.optJSONObject("sitelinks")
                    ?.optJSONObject("enwiki")
                    ?.cleanString("title")
                if (!enTitle.isNullOrBlank()) {
                    wikiTitle = URLEncoder.encode(enTitle.replace(" ", "_"), "UTF-8")
                }
            }

            val usedExactLink = !wikiTitle.isNullOrBlank()
            val titleToQuery = wikiTitle ?: URLEncoder.encode(artistName.replace(" ", "_"), "UTF-8")
            val raw = httpGetString("https://en.wikipedia.org/api/rest_v1/page/summary/$titleToQuery")
            val json = JSONObject(raw)

            if (json.cleanString("type") == "disambiguation") return@withContext "" to null

            val extract = json.cleanString("extract")
            val desc = json.cleanString("description").lowercase()
            if (!usedExactLink) {
                val musicKeywords = listOf(
                    "band", "musician", "dungeon synth", "ambient", "metal", "composer",
                    "album", "synthesizer", "electronic", "project", "music"
                )
                val combined = "$desc ${extract.lowercase()}"
                if (musicKeywords.none { combined.contains(it) }) return@withContext "" to null
            }

            val thumb = json.optJSONObject("thumbnail")?.cleanString("source")?.ifBlank { null }
            extract to thumb
        } catch (_: Exception) {
            "" to null
        }
    }

    suspend fun fetchTracklist(releaseGroupId: String): AlbumTracklist {
        tracklistCache.get(releaseGroupId)?.let { return it }

        val json = mbGetJson(
            "https://musicbrainz.org/ws/2/release?release-group=$releaseGroupId&inc=recordings+labels&limit=5&fmt=json"
        )
        val arr = json.optJSONArray("releases")
            ?: return AlbumTracklist("", "", "", "", emptyList())

        var chosen: JSONObject? = null
        for (i in 0 until arr.length()) {
            val rel = arr.getJSONObject(i)
            val hasTracks = (rel.optJSONArray("media")?.length() ?: 0) > 0
            val isOfficial = rel.cleanString("status").equals("Official", true)
            if (chosen == null || (hasTracks && isOfficial)) {
                chosen = rel
                if (hasTracks && isOfficial) break
            }
        }
        val rel = chosen ?: return AlbumTracklist("", "", "", "", emptyList())

        val tracks = mutableListOf<TrackItem>()
        val mediaArr = rel.optJSONArray("media")
        if (mediaArr != null) {
            for (m in 0 until mediaArr.length()) {
                val medium = mediaArr.getJSONObject(m)
                val tArr = medium.optJSONArray("tracks") ?: continue
                for (t in 0 until tArr.length()) {
                    val tr = tArr.getJSONObject(t)
                    val num = tr.cleanString("number").ifBlank { "${tracks.size + 1}" }
                    val title = tr.cleanString("title")
                    val len = tr.optLong("length", 0L)
                    tracks.add(TrackItem(num, title, formatDuration(len)))
                }
            }
        }

        var labelName = ""
        var catNo = ""
        val labelArr = rel.optJSONArray("label-info")
        if (labelArr != null && labelArr.length() > 0) {
            val firstLabel = labelArr.getJSONObject(0)
            labelName = firstLabel.optJSONObject("label")?.cleanString("name").orEmpty()
            catNo = firstLabel.cleanString("catalog-number")
        }

        val result = AlbumTracklist(
            releaseTitle = rel.cleanString("title"),
            releaseDate = rel.cleanString("date"),
            label = labelName,
            catalogNumber = catNo,
            tracks = tracks
        )
        if (tracks.isNotEmpty()) tracklistCache.put(releaseGroupId, result)
        return result
    }
}

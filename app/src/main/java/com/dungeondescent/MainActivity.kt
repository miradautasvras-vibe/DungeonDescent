package com.dungeondescent

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// Editorial print ink hierarchy
private val ParchmentInk = Color(0xFFECE6D9)
private val MutedInk = Color(0xFF9E978B)
private val FaintInk = Color(0xFF6B655D)
private val Hairline = Color(0x22ECE6D9)

@OptIn(ExperimentalTextApi::class)
private val SerifFont = FontFamily(
    Font(R.font.eb_garamond, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.eb_garamond, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.eb_garamond, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.eb_garamond, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
)

@OptIn(ExperimentalTextApi::class)
private val MonoFont = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.jetbrains_mono, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600)))
)

@OptIn(ExperimentalTextApi::class)
private val SansFont = FontFamily(
    Font(R.font.inter_var, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.inter_var, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.inter_var, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600)))
)

private enum class MainTab { DESCENT, SHELF }
private enum class DetailSubTab(val label: String) { TAPES("DISCOGRAPHY"), NEIGHBORS("NEIGHBORS"), SOURCES("ARCHIVES") }

enum class TapeStatus(val label: String) {
    UNPLAYED("Unplayed"),
    SPINNING("Spinning"),
    GRIMOIRE("Grimoire");

    fun next(): TapeStatus = when (this) {
        UNPLAYED -> SPINNING
        SPINNING -> GRIMOIRE
        GRIMOIRE -> UNPLAYED
    }

    companion object {
        fun fromName(raw: String): TapeStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNPLAYED
    }
}

data class ShelfTape(
    val id: String = UUID.randomUUID().toString(),
    val artist: String,
    val title: String = "",
    val biomeId: String = "fantasy",
    val note: String = "",
    val sourceUrl: String = "",
    val status: TapeStatus = TapeStatus.UNPLAYED,
    val addedAt: Long = System.currentTimeMillis()
)

private sealed class DescentNode {
    abstract val label: String
    data class BiomeNode(val biome: RealmBiome) : DescentNode() {
        override val label: String get() = biome.name
    }
    data class ArtistNode(val mbid: String?, val name: String) : DescentNode() {
        override val label: String get() = name
    }
}

private data class TapeDraft(
    val existing: ShelfTape? = null,
    val artist: String = "",
    val title: String = "",
    val biomeId: String = "fantasy",
    val note: String = "",
    val sourceUrl: String = ""
)

private object TapeShelfStore {
    private const val FILE_NAME = "dungeon_tape_shelf.json"

    fun load(context: Context): List<ShelfTape> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return emptyList()
        return try {
            parseJson(file.readText())
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(context: Context, tapes: List<ShelfTape>) {
        File(context.filesDir, FILE_NAME).writeText(toJson(tapes))
    }

    fun toJson(tapes: List<ShelfTape>): String {
        val arr = JSONArray()
        tapes.forEach { t ->
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("artist", t.artist)
                    .put("title", t.title)
                    .put("biomeId", t.biomeId)
                    .put("note", t.note)
                    .put("sourceUrl", t.sourceUrl)
                    .put("status", t.status.name)
                    .put("addedAt", t.addedAt)
            )
        }
        return arr.toString(2)
    }

    fun parseJson(raw: String): List<ShelfTape> {
        val arr = JSONArray(raw)
        val out = mutableListOf<ShelfTape>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            out.add(
                ShelfTape(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    artist = obj.optString("artist", ""),
                    title = obj.optString("title", ""),
                    biomeId = obj.optString("biomeId", "fantasy").ifBlank { "fantasy" },
                    note = obj.optString("note", ""),
                    sourceUrl = obj.optString("sourceUrl", ""),
                    status = TapeStatus.fromName(obj.optString("status", "UNPLAYED")),
                    addedAt = obj.optLong("addedAt", System.currentTimeMillis())
                )
            )
        }
        return out.sortedByDescending { it.addedAt }
    }
}

private fun openInReaderTab(context: Context, url: String, toolbarColor: Color) {
    val uri = Uri.parse(url)
    try {
        val params = CustomTabColorSchemeParams.Builder()
            .setToolbarColor(toolbarColor.toArgb())
            .build()
        val intent = CustomTabsIntent.Builder()
            .setDefaultColorSchemeParams(params)
            .setShowTitle(true)
            .build()
        intent.launchUrl(context, uri)
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun openYouTubeExternal(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to open YouTube", Toast.LENGTH_SHORT).show()
    }
}

private fun launchMetallumHandoff(context: Context, artist: String, toolbarColor: Color) {
    val direct = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, artist.trim())
        setPackage("com.metallummobile")
    }
    try {
        context.startActivity(direct)
    } catch (_: ActivityNotFoundException) {
        val encoded = URLEncoder.encode(artist.trim(), "UTF-8")
        openInReaderTab(context, "https://www.metal-archives.com/search?searchString=$encoded&type=band_name", toolbarColor)
    }
}

private fun parseIncomingShare(raw: String): TapeDraft {
    val cleaned = raw.trim()
    val urlRegex = Regex("https?://\\S+")
    val foundUrl = urlRegex.find(cleaned)?.value.orEmpty()
    val withoutUrl = cleaned.replace(urlRegex, "").trim()
    val inferredBiome = DungeonAtlas.inferBiomeFromText(cleaned)?.id ?: "fantasy"

    for (sep in listOf(" - ", " – ", " — ")) {
        if (withoutUrl.contains(sep)) {
            val parts = withoutUrl.split(sep, limit = 2)
            return TapeDraft(
                artist = parts[0].trim(),
                title = parts[1].trim(),
                biomeId = inferredBiome,
                sourceUrl = foundUrl,
                note = if (foundUrl.contains("bandcamp")) "Shared from Bandcamp" else if (foundUrl.contains("youtu")) "Shared from YouTube" else ""
            )
        }
    }
    return TapeDraft(
        artist = withoutUrl.ifBlank { cleaned },
        biomeId = inferredBiome,
        sourceUrl = foundUrl
    )
}

class MainActivity : ComponentActivity() {
    private var pendingShare by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        extractSharedText(intent)?.let { pendingShare = it }

        setContent {
            DungeonDescentApp(
                incomingShare = pendingShare,
                onConsumeShare = { pendingShare = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractSharedText(intent)?.let { pendingShare = it }
    }

    private fun extractSharedText(intent: Intent?): String? {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            return intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()?.ifBlank { null }
        }
        return null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DungeonDescentApp(
    incomingShare: String?,
    onConsumeShare: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(MainTab.DESCENT) }
    var targetAtmosphere by remember { mutableStateOf(DungeonAtlas.DefaultAtmosphere) }

    val animCanvas by animateColorAsState(targetAtmosphere.canvas, tween(550), label = "canvas")
    val animSurface by animateColorAsState(targetAtmosphere.surface, tween(550), label = "surface")
    val animAccent by animateColorAsState(targetAtmosphere.accent, tween(550), label = "accent")
    val activeAtmo = AtmospherePalette(animCanvas, animSurface, animAccent, targetAtmosphere.label)

    // Live YouTube RSS feed from The Dungeon Synth Archives
    var archivesFeed by remember { mutableStateOf<List<ArchiveTape>>(emptyList()) }
    var isLoadingFeed by remember { mutableStateOf(true) }
    var feedError by remember { mutableStateOf<String?>(null) }

    // Seed search state
    var seedQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<ArtistSearchItem>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var hasSearched by remember { mutableStateOf(false) }

    // Descent breadcrumb stack (biomes & artists)
    var stack by remember { mutableStateOf<List<DescentNode>>(emptyList()) }
    var loadedProfile by remember { mutableStateOf<ArtistFullProfile?>(null) }
    var isLoadingProfile by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableStateOf(0) }

    // Tape Shelf state
    var shelfTapes by remember { mutableStateOf(TapeShelfStore.load(context)) }
    var shelfStatusFilter by remember { mutableStateOf<TapeStatus?>(TapeStatus.UNPLAYED) }
    var shelfBiomeFilter by remember { mutableStateOf<String?>(null) }

    // Slide-up Bottom Sheet modals
    var selectedArchiveTape by remember { mutableStateOf<ArchiveTape?>(null) }
    var selectedTracklistAlbum by remember { mutableStateOf<Pair<String, ReleaseGroupItem>?>(null) }
    var activeTapeDraft by remember { mutableStateOf<TapeDraft?>(null) }
    var showBackupSheet by remember { mutableStateOf(false) }

    fun persistShelf(updated: List<ShelfTape>) {
        shelfTapes = updated
        TapeShelfStore.save(context, updated)
    }

    fun loadArchives(force: Boolean = false) {
        scope.launch {
            isLoadingFeed = true
            feedError = null
            try {
                archivesFeed = DungeonNetwork.fetchDungeonSynthArchivesFeed(force)
            } catch (e: Exception) {
                feedError = "Archives RSS unreachable (${e.message ?: "offline"})"
            } finally {
                isLoadingFeed = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadArchives(false)
    }

    LaunchedEffect(incomingShare) {
        if (!incomingShare.isNullOrBlank()) {
            activeTapeDraft = parseIncomingShare(incomingShare)
            onConsumeShare()
        }
    }

    fun runSeedSearch(raw: String) {
        val clean = raw.trim()
        if (clean.isBlank()) {
            hasSearched = false
            searchResults = emptyList()
            return
        }
        currentTab = MainTab.DESCENT
        stack = emptyList()
        seedQuery = clean
        hasSearched = true
        isSearching = true
        scope.launch {
            searchResults = DungeonNetwork.searchArtists(clean)
            isSearching = false
        }
    }

    fun pushBiome(biome: RealmBiome) {
        currentTab = MainTab.DESCENT
        targetAtmosphere = biome.mood
        val idx = stack.indexOfFirst { it is DescentNode.BiomeNode && it.biome.id == biome.id }
        stack = if (idx >= 0) stack.take(idx + 1) else stack + DescentNode.BiomeNode(biome)
    }

    fun pushArtist(mbid: String?, name: String) {
        currentTab = MainTab.DESCENT
        val curated = DungeonAtlas.findCuratedArtist(name)
        if (curated != null) {
            targetAtmosphere = DungeonAtlas.biomeById(curated.biomeId).mood
        } else {
            DungeonAtlas.inferBiomeFromText(name)?.let { targetAtmosphere = it.mood }
        }
        val idx = stack.indexOfFirst { it is DescentNode.ArtistNode && it.name.equals(name, true) }
        stack = if (idx >= 0) stack.take(idx + 1) else stack + DescentNode.ArtistNode(mbid, name)
    }

    // Load artist profile whenever top node is an ArtistNode
    val topNode = stack.lastOrNull()
    LaunchedEffect(topNode, reloadNonce) {
        when (topNode) {
            null -> {
                loadedProfile = null
                isLoadingProfile = false
                targetAtmosphere = DungeonAtlas.DefaultAtmosphere
            }
            is DescentNode.BiomeNode -> {
                loadedProfile = null
                isLoadingProfile = false
                targetAtmosphere = topNode.biome.mood
            }
            is DescentNode.ArtistNode -> {
                isLoadingProfile = true
                loadedProfile = null
                val prof = DungeonNetwork.resolveArtistProfile(topNode.mbid, topNode.name)
                loadedProfile = prof
                isLoadingProfile = false
                val inferred = prof.curated?.let { DungeonAtlas.biomeById(it.biomeId) }
                    ?: DungeonAtlas.inferBiomeFromText(prof.tags.joinToString(" ") + " " + prof.bio)
                if (inferred != null) {
                    targetAtmosphere = inferred.mood
                }
            }
        }
    }

    BackHandler(enabled = currentTab == MainTab.DESCENT && stack.isNotEmpty()) {
        stack = stack.dropLast(1)
    }

    val colorScheme = darkColorScheme(
        primary = activeAtmo.accent,
        onPrimary = activeAtmo.canvas,
        background = activeAtmo.canvas,
        onBackground = ParchmentInk,
        surface = activeAtmo.surface,
        onSurface = ParchmentInk
    )

    MaterialTheme(colorScheme = colorScheme) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(activeAtmo.canvas)
                .statusBarsPadding()
        ) {
            // Main Body
            Box(modifier = Modifier.weight(1f)) {
                if (currentTab == MainTab.DESCENT) {
                    when (topNode) {
                        null -> DescentHomeScreen(
                            atmo = activeAtmo,
                            seedQuery = seedQuery,
                            onSeedQueryChange = {
                                seedQuery = it
                                if (it.isBlank()) {
                                    hasSearched = false
                                    searchResults = emptyList()
                                }
                            },
                            onRunSearch = { runSeedSearch(seedQuery) },
                            isSearching = isSearching,
                            hasSearched = hasSearched,
                            searchResults = searchResults,
                            archivesFeed = archivesFeed,
                            isLoadingFeed = isLoadingFeed,
                            feedError = feedError,
                            onRefreshFeed = { loadArchives(true) },
                            onSelectArchiveTape = { tape -> selectedArchiveTape = tape },
                            onSelectArtist = { id, name -> pushArtist(id, name) },
                            onSelectBiome = { pushBiome(it) },
                            onOpenUrl = { url -> openInReaderTab(context, url, activeAtmo.surface) }
                        )
                        is DescentNode.BiomeNode -> BiomeLinerNotesScreen(
                            biome = topNode.biome,
                            stack = stack,
                            atmo = activeAtmo,
                            onBack = { stack = stack.dropLast(1) },
                            onJumpStack = { idx -> stack = stack.take(idx + 1) },
                            onSelectArtist = { name -> pushArtist(null, name) },
                            onOpenUrl = { url -> openInReaderTab(context, url, activeAtmo.surface) },
                            onOpenYouTube = { url -> openYouTubeExternal(context, url) }
                        )
                        is DescentNode.ArtistNode -> ArtistLinerNotesScreen(
                            node = topNode,
                            stack = stack,
                            profile = loadedProfile,
                            isLoading = isLoadingProfile,
                            atmo = activeAtmo,
                            onBack = { stack = stack.dropLast(1) },
                            onJumpStack = { idx -> stack = stack.take(idx + 1) },
                            onAtmosphereFromArt = { sampled -> targetAtmosphere = sampled },
                            onSelectRelated = { rel -> pushArtist(rel.id, rel.name) },
                            onSelectBiome = { pushBiome(it) },
                            onSelectAlbum = { artistName, rg -> selectedTracklistAlbum = artistName to rg },
                            onAddToShelf = { prof ->
                                val bId = prof.curated?.biomeId
                                    ?: DungeonAtlas.inferBiomeFromText(prof.tags.joinToString(" "))?.id
                                    ?: "fantasy"
                                val prev = if (stack.size > 1) "Via ${stack[stack.lastIndex - 1].label}" else ""
                                activeTapeDraft = TapeDraft(
                                    artist = prof.name,
                                    biomeId = bId,
                                    note = prev
                                )
                            },
                            onOpenUrl = { url -> openInReaderTab(context, url, activeAtmo.surface) },
                            onOpenYouTube = { url -> openYouTubeExternal(context, url) },
                            onOpenMetallum = { name -> launchMetallumHandoff(context, name, activeAtmo.surface) },
                            onRetry = { reloadNonce++ }
                        )
                    }
                } else {
                    TapeShelfScreen(
                        atmo = activeAtmo,
                        tapes = shelfTapes,
                        selectedStatus = shelfStatusFilter,
                        onStatusChange = { shelfStatusFilter = it },
                        selectedBiomeId = shelfBiomeFilter,
                        onBiomeChange = { shelfBiomeFilter = it },
                        onCycleStatus = { tape ->
                            persistShelf(shelfTapes.map {
                                if (it.id == tape.id) it.copy(status = it.status.next()) else it
                            })
                        },
                        onEdit = { tape ->
                            activeTapeDraft = TapeDraft(
                                existing = tape,
                                artist = tape.artist,
                                title = tape.title,
                                biomeId = tape.biomeId,
                                note = tape.note,
                                sourceUrl = tape.sourceUrl
                            )
                        },
                        onDelete = { tape -> persistShelf(shelfTapes.filterNot { it.id == tape.id }) },
                        onInspectArtist = { name -> pushArtist(null, name) },
                        onAddManual = { activeTapeDraft = TapeDraft() },
                        onOpenBackup = { showBackupSheet = true },
                        onOpenUrl = { url -> openInReaderTab(context, url, activeAtmo.surface) },
                        onOpenYouTube = { url -> openYouTubeExternal(context, url) }
                    )
                }
            }

            // Minimal Editorial Bottom Navigation (hairline + monospace tabs, safe above nav bar)
            HorizontalDivider(color = Hairline, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(activeAtmo.surface)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val unplayed = shelfTapes.count { it.status == TapeStatus.UNPLAYED }
                EditorialNavTab(
                    label = "DESCENT",
                    selected = currentTab == MainTab.DESCENT,
                    accent = activeAtmo.accent,
                    onClick = { currentTab = MainTab.DESCENT }
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(14.dp)
                        .background(Hairline)
                )
                EditorialNavTab(
                    label = if (unplayed > 0) "TAPE SHELF ($unplayed)" else "TAPE SHELF",
                    selected = currentTab == MainTab.SHELF,
                    accent = activeAtmo.accent,
                    onClick = { currentTab = MainTab.SHELF }
                )
            }
        }

        // Slide-up Sheet: Fresh Tape from The Dungeon Synth Archives
        selectedArchiveTape?.let { tape ->
            ModalBottomSheet(
                onDismissRequest = { selectedArchiveTape = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = activeAtmo.surface,
                contentColor = ParchmentInk
            ) {
                ArchiveTapeSheetContent(
                    tape = tape,
                    atmo = activeAtmo,
                    onSampledAtmosphere = { targetAtmosphere = it },
                    onPlayYouTube = {
                        selectedArchiveTape = null
                        openYouTubeExternal(context, tape.youtubeUrl)
                    },
                    onDescendArtist = {
                        selectedArchiveTape = null
                        pushArtist(null, tape.artist)
                    },
                    onSaveToShelf = {
                        selectedArchiveTape = null
                        val inferred = DungeonAtlas.inferBiomeFromText("${tape.tagsHint} ${tape.rawTitle}")?.id ?: "fantasy"
                        activeTapeDraft = TapeDraft(
                            artist = tape.artist,
                            title = tape.albumTitle,
                            biomeId = inferred,
                            note = "The Dungeon Synth Archives (${tape.publishedDate})",
                            sourceUrl = tape.youtubeUrl
                        )
                    }
                )
            }
        }

        // Slide-up Sheet: Album Tracklist
        selectedTracklistAlbum?.let { (artistName, rg) ->
            ModalBottomSheet(
                onDismissRequest = { selectedTracklistAlbum = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = activeAtmo.surface,
                contentColor = ParchmentInk
            ) {
                TracklistSheetContent(
                    artistName = artistName,
                    releaseGroup = rg,
                    atmo = activeAtmo,
                    onSampledAtmosphere = { targetAtmosphere = it },
                    onSaveAlbum = {
                        selectedTracklistAlbum = null
                        val bId = loadedProfile?.curated?.biomeId
                            ?: DungeonAtlas.inferBiomeFromText(loadedProfile?.tags?.joinToString(" ").orEmpty())?.id
                            ?: "fantasy"
                        activeTapeDraft = TapeDraft(
                            artist = artistName,
                            title = rg.title,
                            biomeId = bId,
                            note = if (rg.year.isNotBlank()) "Released ${rg.year}" else ""
                        )
                    },
                    onOpenBandcamp = {
                        val q = URLEncoder.encode("$artistName ${rg.title}", "UTF-8")
                        openInReaderTab(context, "https://bandcamp.com/search?q=$q", activeAtmo.surface)
                    },
                    onOpenYouTube = {
                        val q = URLEncoder.encode("$artistName ${rg.title} full album", "UTF-8")
                        openYouTubeExternal(context, "https://www.youtube.com/results?search_query=$q")
                    }
                )
            }
        }

        // Slide-up Sheet: Add / Edit Tape on Shelf
        activeTapeDraft?.let { draft ->
            ModalBottomSheet(
                onDismissRequest = { activeTapeDraft = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = activeAtmo.surface,
                contentColor = ParchmentInk
            ) {
                TapeEditorSheetContent(
                    draft = draft,
                    atmo = activeAtmo,
                    onSave = { saved ->
                        val updated = if (draft.existing != null) {
                            shelfTapes.map { if (it.id == saved.id) saved else it }
                        } else {
                            listOf(saved) + shelfTapes
                        }
                        persistShelf(updated)
                        activeTapeDraft = null
                        Toast.makeText(context, "Filed on Tape Shelf", Toast.LENGTH_SHORT).show()
                    },
                    onCancel = { activeTapeDraft = null }
                )
            }
        }

        // Slide-up Sheet: JSON Backup
        if (showBackupSheet) {
            ModalBottomSheet(
                onDismissRequest = { showBackupSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = activeAtmo.surface,
                contentColor = ParchmentInk
            ) {
                BackupSheetContent(
                    tapes = shelfTapes,
                    atmo = activeAtmo,
                    onImport = { imported ->
                        val existingIds = shelfTapes.map { it.id }.toSet()
                        val fresh = imported.filterNot { it.id in existingIds }
                        persistShelf((fresh + shelfTapes).sortedByDescending { it.addedAt })
                        Toast.makeText(context, "Restored ${fresh.size} tapes", Toast.LENGTH_SHORT).show()
                        showBackupSheet = false
                    },
                    onClose = { showBackupSheet = false }
                )
            }
        }
    }
}

@Composable
private fun EditorialNavTab(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            fontFamily = MonoFont,
            fontSize = 11.sp,
            letterSpacing = 1.6.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) accent else MutedInk
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(1.5.dp)
                .background(if (selected) accent else Color.Transparent)
        )
    }
}

@Composable
private fun DescentHomeScreen(
    atmo: AtmospherePalette,
    seedQuery: String,
    onSeedQueryChange: (String) -> Unit,
    onRunSearch: () -> Unit,
    isSearching: Boolean,
    hasSearched: Boolean,
    searchResults: List<ArtistSearchItem>,
    archivesFeed: List<ArchiveTape>,
    isLoadingFeed: Boolean,
    feedError: String?,
    onRefreshFeed: () -> Unit,
    onSelectArchiveTape: (ArchiveTape) -> Unit,
    onSelectArtist: (String?, String) -> Unit,
    onSelectBiome: (RealmBiome) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val matchingBiomes = remember(seedQuery) { DungeonAtlas.matchBiomesForQuery(seedQuery) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Editorial Masthead
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp)
            ) {
                Text(
                    text = "NOCTURNAL ATLAS & TAPE INDEX",
                    fontFamily = MonoFont,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                    color = atmo.accent
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Dungeon Descent",
                    fontFamily = SerifFont,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Medium,
                    color = ParchmentInk
                )
            }
        }

        // Architectural Bottom-Rule Seed Search Bar (zero chunky boxes)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (seedQuery.isEmpty()) {
                            Text(
                                text = "Seed an artist or micro-niche (Wallachian Cobwebs, bog synth...)",
                                fontFamily = SansFont,
                                fontSize = 14.sp,
                                color = FaintInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = seedQuery,
                            onValueChange = onSeedQueryChange,
                            singleLine = true,
                            cursorBrush = SolidColor(atmo.accent),
                            textStyle = TextStyle(
                                fontFamily = SansFont,
                                fontSize = 15.sp,
                                color = ParchmentInk
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                keyboard?.hide()
                                onRunSearch()
                            }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        )
                    }
                    if (seedQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSeedQueryChange("") },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = MutedInk, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        text = "DESCEND",
                        fontFamily = MonoFont,
                        fontSize = 11.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (seedQuery.isNotBlank()) atmo.accent else FaintInk,
                        modifier = Modifier
                            .clickable(enabled = seedQuery.isNotBlank()) {
                                keyboard?.hide()
                                onRunSearch()
                            }
                            .padding(start = 8.dp, top = 8.dp, bottom = 8.dp)
                    )
                }
                HorizontalDivider(
                    color = if (seedQuery.isNotBlank()) atmo.accent.copy(alpha = 0.7f) else Hairline,
                    thickness = 1.dp
                )
            }
        }

        // Live Search Results (when user has typed a seed)
        if (hasSearched) {
            item {
                Spacer(Modifier.height(16.dp))
                SectionEyebrow(
                    left = "SEED RESULTS",
                    right = if (isSearching) "QUERYING..." else "${searchResults.size} FOUND",
                    accent = atmo.accent
                )
            }

            if (matchingBiomes.isNotEmpty()) {
                items(matchingBiomes, key = { "match_${it.id}" }) { biome ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectBiome(biome) }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "REALM · ${biome.code}",
                                fontFamily = MonoFont,
                                fontSize = 10.sp,
                                color = biome.mood.accent
                            )
                            Text(
                                text = biome.name,
                                fontFamily = SerifFont,
                                fontSize = 21.sp,
                                color = ParchmentInk
                            )
                            Text(biome.subtitle, fontFamily = SansFont, fontSize = 12.sp, color = MutedInk)
                        }
                        Text("ENTER →", fontFamily = MonoFont, fontSize = 10.sp, color = biome.mood.accent)
                    }
                    HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
                }
            }

            if (isSearching) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = atmo.accent, strokeWidth = 1.5.dp, modifier = Modifier.size(24.dp))
                    }
                }
            } else {
                // Direct Underground Entry Option even if MusicBrainz doesn't list a bedroom tape
                item {
                    val exactFound = searchResults.any { it.name.equals(seedQuery.trim(), true) }
                    if (!exactFound && seedQuery.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectArtist(null, seedQuery.trim()) }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "OPEN DIRECT DOSSIER",
                                    fontFamily = MonoFont,
                                    fontSize = 10.sp,
                                    color = atmo.accent
                                )
                                Text(
                                    text = seedQuery.trim(),
                                    fontFamily = SerifFont,
                                    fontSize = 21.sp,
                                    color = ParchmentInk
                                )
                                Text(
                                    text = "Launch Bandcamp, DS Archives, Codex & YouTube Archive search",
                                    fontFamily = SansFont,
                                    fontSize = 12.sp,
                                    color = MutedInk
                                )
                            }
                            Text("OPEN →", fontFamily = MonoFont, fontSize = 10.sp, color = atmo.accent)
                        }
                        HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
                    }
                }

                items(searchResults, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectArtist(item.id, item.name) }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                fontFamily = SerifFont,
                                fontSize = 21.sp,
                                color = ParchmentInk
                            )
                            val meta = listOf(item.type, item.country, item.years)
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(meta, fontFamily = MonoFont, fontSize = 10.sp, color = MutedInk)
                            }
                            if (item.disambiguation.isNotBlank()) {
                                Text(
                                    item.disambiguation,
                                    fontFamily = SansFont,
                                    fontSize = 12.sp,
                                    color = atmo.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text("→", fontFamily = MonoFont, fontSize = 14.sp, color = MutedInk)
                    }
                    HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
                }
            }
        }

        // Section 1: Live Fresh Tapes from The Dungeon Synth Archives (YouTube RSS)
        item {
            Spacer(Modifier.height(22.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SIDE A · LIVE RSS FEED",
                        fontFamily = MonoFont,
                        fontSize = 10.sp,
                        letterSpacing = 1.8.sp,
                        color = atmo.accent
                    )
                    Text(
                        text = "The Dungeon Synth Archives",
                        fontFamily = SerifFont,
                        fontSize = 22.sp,
                        color = ParchmentInk
                    )
                }
                IconButton(onClick = onRefreshFeed, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = MutedInk, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        item {
            when {
                isLoadingFeed -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = atmo.accent, strokeWidth = 1.5.dp, modifier = Modifier.size(22.dp))
                    }
                }
                feedError != null -> {
                    Text(
                        text = feedError,
                        fontFamily = MonoFont,
                        fontSize = 11.sp,
                        color = MutedInk,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                }
                else -> {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(archivesFeed.take(12), key = { it.videoId }) { tape ->
                            Column(
                                modifier = Modifier
                                    .width(156.dp)
                                    .clickable { onSelectArchiveTape(tape) }
                            ) {
                                AsyncCoverImage(
                                    url = tape.thumbnailUrl,
                                    placeholderLabel = tape.artist.take(2).uppercase(),
                                    atmo = atmo,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 10f)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = tape.artist,
                                    fontFamily = SerifFont,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ParchmentInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (tape.albumTitle.isNotBlank()) {
                                    Text(
                                        text = tape.albumTitle,
                                        fontFamily = SansFont,
                                        fontSize = 12.sp,
                                        color = MutedInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = tape.tagsHint.ifBlank { tape.publishedDate },
                                    fontFamily = MonoFont,
                                    fontSize = 9.sp,
                                    color = atmo.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Micro-Niche & Biome Atlas
        item {
            Spacer(Modifier.height(26.dp))
            SectionEyebrow(
                left = "REALMS & MICRO-NICHES",
                right = "10 BIOMES",
                accent = atmo.accent
            )
            Spacer(Modifier.height(4.dp))
        }

        items(DungeonAtlas.Biomes, key = { it.id }) { biome ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectBiome(biome) }
                    .padding(horizontal = 20.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(34.dp)
                        .background(biome.mood.accent)
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = biome.code,
                        fontFamily = MonoFont,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
                        color = biome.mood.accent
                    )
                    Text(
                        text = biome.name,
                        fontFamily = SerifFont,
                        fontSize = 21.sp,
                        color = ParchmentInk
                    )
                    Text(
                        text = biome.subtitle,
                        fontFamily = SansFont,
                        fontSize = 12.sp,
                        color = MutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text("→", fontFamily = MonoFont, fontSize = 14.sp, color = FaintInk)
            }
            HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
        }

        // Section 3: Cornerstone Cassette Labels
        item {
            Spacer(Modifier.height(26.dp))
            SectionEyebrow(
                left = "CASSETTE LABELS",
                right = "BANDCAMP CATALOGS",
                accent = atmo.accent
            )
            Spacer(Modifier.height(4.dp))
        }

        items(DungeonAtlas.Labels, key = { it.name }) { label ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenUrl(label.bandcampUrl) }
                    .padding(horizontal = 20.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label.name,
                        fontFamily = SerifFont,
                        fontSize = 19.sp,
                        color = ParchmentInk
                    )
                    Text(
                        text = "${label.location} · ${label.specialty}",
                        fontFamily = SansFont,
                        fontSize = 12.sp,
                        color = MutedInk
                    )
                }
                Text("BC ↗", fontFamily = MonoFont, fontSize = 10.sp, color = atmo.accent)
            }
            HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
        }

        // Section 4: Online Archives & Codex Portals
        item {
            Spacer(Modifier.height(26.dp))
            SectionEyebrow(
                left = "CODEX & ARCHIVE PORTALS",
                right = "IN-APP READER",
                accent = atmo.accent
            )
            Spacer(Modifier.height(8.dp))
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                DungeonAtlas.Portals.forEach { portal ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenUrl(portal.homeUrl) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = portal.fullName,
                                fontFamily = SerifFont,
                                fontSize = 18.sp,
                                color = ParchmentInk
                            )
                            Text(
                                text = portal.description,
                                fontFamily = SansFont,
                                fontSize = 12.sp,
                                color = MutedInk
                            )
                        }
                        Text("READ ↗", fontFamily = MonoFont, fontSize = 10.sp, color = atmo.accent)
                    }
                    HorizontalDivider(color = Hairline)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BiomeLinerNotesScreen(
    biome: RealmBiome,
    stack: List<DescentNode>,
    atmo: AtmospherePalette,
    onBack: () -> Unit,
    onJumpStack: (Int) -> Unit,
    onSelectArtist: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenYouTube: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            LinerNotesTopBar(
                eyebrow = biome.code,
                stack = stack,
                atmo = atmo,
                onBack = onBack,
                onJumpStack = onJumpStack
            )
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(
                    text = biome.name,
                    fontFamily = SerifFont,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Medium,
                    color = ParchmentInk
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = biome.subtitle,
                    fontFamily = MonoFont,
                    fontSize = 11.sp,
                    color = atmo.accent
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = biome.lore,
                    fontFamily = SansFont,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    color = ParchmentInk.copy(alpha = 0.88f)
                )
            }
            HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
        }

        // Direct Live Digging Links for this Micro-Niche
        item {
            Spacer(Modifier.height(18.dp))
            SectionEyebrow(left = "DIG THIS BIOME LIVE", right = "BANDCAMP & YT", accent = atmo.accent)
            Spacer(Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                biome.bandcampTags.forEach { tag ->
                    MinimalLinkTag(
                        text = "BC /#$tag ↗",
                        accent = atmo.accent,
                        onClick = { onOpenUrl("https://bandcamp.com/tag/$tag") }
                    )
                }
                MinimalLinkTag(
                    text = "YT FULL TAPES ↗",
                    accent = atmo.accent,
                    onClick = {
                        val enc = URLEncoder.encode(biome.youtubeQuery, "UTF-8")
                        onOpenYouTube("https://www.youtube.com/results?search_query=$enc")
                    }
                )
                MinimalLinkTag(
                    text = "DS ARCHIVES ↗",
                    accent = MutedInk,
                    onClick = { onOpenUrl("https://ds-archives.com/") }
                )
            }
        }

        // Anchor Artists in this Biome
        item {
            Spacer(Modifier.height(24.dp))
            SectionEyebrow(left = "ANCHOR ARTISTS", right = "TAP TO DESCEND", accent = atmo.accent)
            Spacer(Modifier.height(4.dp))
        }

        items(biome.anchorArtists, key = { it }) { artistName ->
            val cur = DungeonAtlas.findCuratedArtist(artistName)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectArtist(artistName) }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = artistName,
                        fontFamily = SerifFont,
                        fontSize = 21.sp,
                        color = ParchmentInk
                    )
                    if (cur != null) {
                        Text(cur.styleLine, fontFamily = SansFont, fontSize = 12.sp, color = MutedInk)
                    }
                }
                Text("DOSSIER →", fontFamily = MonoFont, fontSize = 10.sp, color = atmo.accent)
            }
            HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
        }

        // Recommended Tape Labels for this Biome
        item {
            Spacer(Modifier.height(22.dp))
            SectionEyebrow(left = "CHAMPION LABELS", right = "TAPE ROSTERS", accent = atmo.accent)
            Spacer(Modifier.height(4.dp))
        }

        val matchingLabels = DungeonAtlas.Labels.filter { lbl ->
            biome.anchorLabels.any { it.equals(lbl.name, true) }
        }
        items(matchingLabels, key = { it.name }) { label ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenUrl(label.bandcampUrl) }
                    .padding(horizontal = 20.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(label.name, fontFamily = SerifFont, fontSize = 18.sp, color = ParchmentInk)
                    Text(label.specialty, fontFamily = SansFont, fontSize = 12.sp, color = MutedInk)
                }
                Text("BC ↗", fontFamily = MonoFont, fontSize = 10.sp, color = atmo.accent)
            }
            HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArtistLinerNotesScreen(
    node: DescentNode.ArtistNode,
    stack: List<DescentNode>,
    profile: ArtistFullProfile?,
    isLoading: Boolean,
    atmo: AtmospherePalette,
    onBack: () -> Unit,
    onJumpStack: (Int) -> Unit,
    onAtmosphereFromArt: (AtmospherePalette) -> Unit,
    onSelectRelated: (RelatedArtistItem) -> Unit,
    onSelectBiome: (RealmBiome) -> Unit,
    onSelectAlbum: (String, ReleaseGroupItem) -> Unit,
    onAddToShelf: (ArtistFullProfile) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenYouTube: (String) -> Unit,
    onOpenMetallum: (String) -> Unit,
    onRetry: () -> Unit
) {
    var subTab by remember(node.name) { mutableStateOf(DetailSubTab.TAPES) }
    var bioExpanded by remember(node.name) { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        LinerNotesTopBar(
            eyebrow = atmo.label.uppercase(),
            stack = stack,
            atmo = atmo,
            onBack = onBack,
            onJumpStack = onJumpStack
        )

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = atmo.accent, strokeWidth = 1.5.dp, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Consulting archives for ${node.name}...", fontFamily = MonoFont, fontSize = 11.sp, color = MutedInk)
                }
            }
        } else if (profile == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "RETRY LOOKUP",
                    fontFamily = MonoFont,
                    fontSize = 12.sp,
                    color = atmo.accent,
                    modifier = Modifier.clickable(onClick = onRetry).padding(16.dp)
                )
            }
        } else {
            val linkedBiome = profile.curated?.let { DungeonAtlas.biomeById(it.biomeId) }
                ?: DungeonAtlas.inferBiomeFromText(profile.tags.joinToString(" "))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                // Hero Liner-Notes Header (Cover art + Serif title + Metadata + Shelf button)
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                        if (!profile.heroArtUrl.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            ) {
                                AsyncCoverImage(
                                    url = profile.heroArtUrl,
                                    placeholderLabel = profile.name.take(2).uppercase(),
                                    atmo = atmo,
                                    onAtmosphereExtracted = onAtmosphereFromArt,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, atmo.canvas.copy(alpha = 0.85f))
                                            )
                                        )
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                        }

                        Row(verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name,
                                    fontFamily = SerifFont,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ParchmentInk
                                )
                                val meta = listOf(profile.origin, profile.years)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(meta, fontFamily = MonoFont, fontSize = 11.sp, color = MutedInk)
                                }
                                if (profile.type.isNotBlank()) {
                                    Text(
                                        text = profile.type,
                                        fontFamily = SansFont,
                                        fontSize = 13.sp,
                                        color = atmo.accent,
                                        modifier = Modifier.padding(top = 3.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            MinimalLinkTag(
                                text = "+ SHELF",
                                accent = atmo.accent,
                                onClick = { onAddToShelf(profile) }
                            )
                        }

                        // Linked Biome Jump
                        if (linkedBiome != null) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "REALM: ${linkedBiome.name.uppercase()} →",
                                fontFamily = MonoFont,
                                fontSize = 10.sp,
                                letterSpacing = 1.2.sp,
                                color = linkedBiome.mood.accent,
                                modifier = Modifier
                                    .clickable { onSelectBiome(linkedBiome) }
                                    .padding(vertical = 4.dp)
                            )
                        }

                        // Bio / Liner notes
                        if (profile.bio.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = profile.bio,
                                fontFamily = SansFont,
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                color = ParchmentInk.copy(alpha = 0.88f),
                                maxLines = if (bioExpanded) Int.MAX_VALUE else 4,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { bioExpanded = !bioExpanded }
                            )
                            Text(
                                text = if (bioExpanded) "COLLAPSE NOTES" else "READ FULL NOTES",
                                fontFamily = MonoFont,
                                fontSize = 10.sp,
                                color = atmo.accent,
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .clickable { bioExpanded = !bioExpanded }
                            )
                        }

                        if (!profile.fallbackNote.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = profile.fallbackNote,
                                fontFamily = MonoFont,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = MutedInk
                            )
                        }

                        // Essential Tapes from Curated Codex
                        val essentials = profile.curated?.essentialTapes.orEmpty()
                        if (essentials.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "ESSENTIAL LISTENING",
                                fontFamily = MonoFont,
                                fontSize = 10.sp,
                                letterSpacing = 1.6.sp,
                                color = MutedInk
                            )
                            Spacer(Modifier.height(4.dp))
                            essentials.forEach { tape ->
                                Text(
                                    text = "— $tape",
                                    fontFamily = SerifFont,
                                    fontSize = 17.sp,
                                    color = ParchmentInk,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }

                        // Quick DS Resource Strip
                        Spacer(Modifier.height(16.dp))
                        val encArtist = URLEncoder.encode(profile.name, "UTF-8")
                        val encDsaYt = URLEncoder.encode("\"${profile.name}\" \"The Dungeon Synth Archives\" OR \"dungeon synth\"", "UTF-8")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MinimalLinkTag("BANDCAMP ↗", atmo.accent) {
                                onOpenUrl("https://bandcamp.com/search?q=$encArtist")
                            }
                            MinimalLinkTag("YT ARCHIVES ↗", atmo.accent) {
                                onOpenYouTube("https://www.youtube.com/results?search_query=$encDsaYt")
                            }
                            MinimalLinkTag("DS WIKI ↗", MutedInk) {
                                val slug = URLEncoder.encode(profile.name.replace(" ", "_"), "UTF-8")
                                onOpenUrl("https://dungeonsynthwiki.com/$slug")
                            }
                            MinimalLinkTag("DS ARCHIVES ↗", MutedInk) {
                                onOpenUrl("https://ds-archives.com/")
                            }
                            MinimalLinkTag("CODEX ↗", MutedInk) {
                                onOpenUrl("https://www.dungeon-codex.com/")
                            }
                            if (profile.curated?.onMetalArchives == true || profile.tags.any { it.contains("metal", true) }) {
                                MinimalLinkTag("METALLUM →", atmo.accent) {
                                    onOpenMetallum(profile.name)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = Hairline)
                }

                // Minimal Underlined Sub-Tabs
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        DetailSubTab.entries.forEach { tab ->
                            val selected = subTab == tab
                            val count = when (tab) {
                                DetailSubTab.TAPES -> profile.releases.size
                                DetailSubTab.NEIGHBORS -> profile.relatedArtists.size
                                DetailSubTab.SOURCES -> profile.externalLinks.size + DungeonAtlas.Portals.size
                            }
                            Column(
                                modifier = Modifier.clickable { subTab = tab }
                            ) {
                                Text(
                                    text = "${tab.label} ($count)",
                                    fontFamily = MonoFont,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.2.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) atmo.accent else MutedInk
                                )
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(28.dp)
                                        .height(1.5.dp)
                                        .background(if (selected) atmo.accent else Color.Transparent)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = Hairline)
                }

                when (subTab) {
                    DetailSubTab.TAPES -> {
                        if (profile.releases.isEmpty()) {
                            item {
                                Text(
                                    text = "No MusicBrainz discography entries yet. Use BANDCAMP or YT ARCHIVES above to stream full tapes.",
                                    fontFamily = SansFont,
                                    fontSize = 13.sp,
                                    color = MutedInk,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        } else {
                            items(profile.releases, key = { it.id }) { rg ->
                                val coverUrl = "https://coverartarchive.org/release-group/${rg.id}/front-250"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectAlbum(profile.name, rg) }
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncCoverImage(
                                        url = coverUrl,
                                        placeholderLabel = rg.year.ifBlank { "♪" },
                                        atmo = atmo,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rg.title,
                                            fontFamily = SerifFont,
                                            fontSize = 18.sp,
                                            color = ParchmentInk,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = listOf(rg.year, rg.categoryLabel).filter { it.isNotBlank() }.joinToString(" · "),
                                            fontFamily = MonoFont,
                                            fontSize = 10.sp,
                                            color = MutedInk
                                        )
                                    }
                                    Text("TRACKS →", fontFamily = MonoFont, fontSize = 10.sp, color = FaintInk)
                                }
                                HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
                            }
                        }
                    }

                    DetailSubTab.NEIGHBORS -> {
                        if (profile.relatedArtists.isEmpty()) {
                            item {
                                Text(
                                    text = "No linked members or sonic neighbors recorded. Tap the Realm link above to explore adjacent artists.",
                                    fontFamily = SansFont,
                                    fontSize = 13.sp,
                                    color = MutedInk,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        } else {
                            items(profile.relatedArtists, key = { it.name }) { rel ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectRelated(rel) }
                                        .padding(horizontal = 20.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rel.name, fontFamily = SerifFont, fontSize = 20.sp, color = ParchmentInk)
                                        val sub = listOf(rel.role, rel.years).filter { it.isNotBlank() }.joinToString(" · ")
                                        if (sub.isNotBlank()) {
                                            Text(sub, fontFamily = MonoFont, fontSize = 10.sp, color = MutedInk)
                                        }
                                    }
                                    Text("DESCEND →", fontFamily = MonoFont, fontSize = 10.sp, color = atmo.accent)
                                }
                                HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
                            }
                        }
                    }

                    DetailSubTab.SOURCES -> {
                        items(profile.externalLinks, key = { it.url }) { link ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenUrl(link.url) }
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(link.label, fontFamily = SerifFont, fontSize = 18.sp, color = ParchmentInk)
                                    Text(link.url, fontFamily = MonoFont, fontSize = 10.sp, color = MutedInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text("OPEN ↗", fontFamily = MonoFont, fontSize = 10.sp, color = atmo.accent)
                            }
                            HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
                        }
                        items(DungeonAtlas.Portals, key = { it.shortName }) { portal ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenUrl(portal.homeUrl) }
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(portal.fullName, fontFamily = SerifFont, fontSize = 18.sp, color = ParchmentInk)
                                    Text(portal.description, fontFamily = SansFont, fontSize = 12.sp, color = MutedInk)
                                }
                                Text("PORTAL ↗", fontFamily = MonoFont, fontSize = 10.sp, color = MutedInk)
                            }
                            HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TapeShelfScreen(
    atmo: AtmospherePalette,
    tapes: List<ShelfTape>,
    selectedStatus: TapeStatus?,
    onStatusChange: (TapeStatus?) -> Unit,
    selectedBiomeId: String?,
    onBiomeChange: (String?) -> Unit,
    onCycleStatus: (ShelfTape) -> Unit,
    onEdit: (ShelfTape) -> Unit,
    onDelete: (ShelfTape) -> Unit,
    onInspectArtist: (String) -> Unit,
    onAddManual: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenYouTube: (String) -> Unit
) {
    val filtered = remember(tapes, selectedStatus, selectedBiomeId) {
        tapes.filter { t ->
            (selectedStatus == null || t.status == selectedStatus) &&
                (selectedBiomeId == null || t.biomeId == selectedBiomeId)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Editorial Masthead for Tape Shelf
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 18.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "LATE-NIGHT LISTENING QUEUE",
                    fontFamily = MonoFont,
                    fontSize = 10.sp,
                    letterSpacing = 1.8.sp,
                    color = atmo.accent
                )
                Text(
                    text = "Tape Shelf",
                    fontFamily = SerifFont,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Medium,
                    color = ParchmentInk
                )
            }
            Text(
                text = "BACKUP",
                fontFamily = MonoFont,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = MutedInk,
                modifier = Modifier
                    .clickable(onClick = onOpenBackup)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
            IconButton(onClick = onAddManual) {
                Icon(Icons.Default.Add, contentDescription = "Add Tape", tint = atmo.accent)
            }
        }

        // Status filter line
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val statuses = listOf<Pair<String, TapeStatus?>>(
                "UNPLAYED" to TapeStatus.UNPLAYED,
                "SPINNING" to TapeStatus.SPINNING,
                "GRIMOIRE" to TapeStatus.GRIMOIRE,
                "ALL" to null
            )
            statuses.forEach { (label, st) ->
                val count = if (st == null) tapes.size else tapes.count { it.status == st }
                val active = selectedStatus == st
                Text(
                    text = "$label ($count)",
                    fontFamily = MonoFont,
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (active) atmo.accent else MutedInk,
                    modifier = Modifier.clickable { onStatusChange(st) }
                )
            }
        }

        // Biome filter line
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 10.dp, top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MinimalLinkTag(
                text = "ALL REALMS",
                accent = if (selectedBiomeId == null) atmo.accent else FaintInk,
                onClick = { onBiomeChange(null) }
            )
            DungeonAtlas.Biomes.forEach { b ->
                MinimalLinkTag(
                    text = b.code.substringAfter("· ").trim(),
                    accent = if (selectedBiomeId == b.id) b.mood.accent else FaintInk,
                    onClick = { onBiomeChange(if (selectedBiomeId == b.id) null else b.id) }
                )
            }
        }

        HorizontalDivider(color = Hairline)

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (tapes.isEmpty()) {
                        "Your tape shelf is empty.\nSave finds from Descent, tap +, or share any Bandcamp / YouTube link here."
                    } else {
                        "No tapes in this filter."
                    },
                    fontFamily = SansFont,
                    fontSize = 14.sp,
                    color = MutedInk
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                items(filtered, key = { it.id }) { tape ->
                    val biome = DungeonAtlas.biomeById(tape.biomeId)
                    val dateStr = remember(tape.addedAt) {
                        SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(tape.addedAt))
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .width(3.dp)
                                    .height(36.dp)
                                    .background(biome.mood.accent)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tape.artist,
                                    fontFamily = SerifFont,
                                    fontSize = 21.sp,
                                    color = ParchmentInk,
                                    modifier = Modifier.clickable { onInspectArtist(tape.artist) }
                                )
                                if (tape.title.isNotBlank()) {
                                    Text(
                                        text = tape.title,
                                        fontFamily = SansFont,
                                        fontSize = 13.sp,
                                        color = biome.mood.accent
                                    )
                                }
                                Text(
                                    text = "${biome.name.uppercase()} · $dateStr",
                                    fontFamily = MonoFont,
                                    fontSize = 10.sp,
                                    color = MutedInk,
                                    modifier = Modifier.padding(top = 3.dp)
                                )
                            }
                            MinimalLinkTag(
                                text = tape.status.label.uppercase(),
                                accent = biome.mood.accent,
                                onClick = { onCycleStatus(tape) }
                            )
                        }

                        if (tape.note.isNotBlank()) {
                            Text(
                                text = tape.note,
                                fontFamily = SansFont,
                                fontSize = 12.sp,
                                color = MutedInk,
                                modifier = Modifier.padding(start = 15.dp, top = 6.dp)
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val fullQuery = listOf(tape.artist, tape.title).filter { it.isNotBlank() }.joinToString(" ")
                            val enc = URLEncoder.encode(fullQuery, "UTF-8")
                            if (tape.sourceUrl.isNotBlank()) {
                                Text(
                                    text = "OPEN LINK ↗",
                                    fontFamily = MonoFont,
                                    fontSize = 10.sp,
                                    color = atmo.accent,
                                    modifier = Modifier.clickable {
                                        if (tape.sourceUrl.contains("youtu")) onOpenYouTube(tape.sourceUrl)
                                        else onOpenUrl(tape.sourceUrl)
                                    }
                                )
                            }
                            Text(
                                text = "BANDCAMP ↗",
                                fontFamily = MonoFont,
                                fontSize = 10.sp,
                                color = MutedInk,
                                modifier = Modifier.clickable { onOpenUrl("https://bandcamp.com/search?q=$enc") }
                            )
                            Text(
                                text = "YT ↗",
                                fontFamily = MonoFont,
                                fontSize = 10.sp,
                                color = MutedInk,
                                modifier = Modifier.clickable {
                                    onOpenYouTube("https://www.youtube.com/results?search_query=$enc+dungeon+synth")
                                }
                            )
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { onEdit(tape) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = FaintInk, modifier = Modifier.size(15.dp))
                            }
                            IconButton(onClick = { onDelete(tape) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = FaintInk, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                    HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
                }
            }
        }
    }
}

@Composable
private fun LinerNotesTopBar(
    eyebrow: String,
    stack: List<DescentNode>,
    atmo: AtmospherePalette,
    onBack: () -> Unit,
    onJumpStack: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ParchmentInk)
            }
            Text(
                text = eyebrow,
                fontFamily = MonoFont,
                fontSize = 10.sp,
                letterSpacing = 1.6.sp,
                color = atmo.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (stack.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                stack.forEachIndexed { idx, node ->
                    if (idx > 0) {
                        Text(" / ", fontFamily = MonoFont, fontSize = 10.sp, color = FaintInk)
                    }
                    val current = idx == stack.lastIndex
                    Text(
                        text = node.label,
                        fontFamily = MonoFont,
                        fontSize = 11.sp,
                        color = if (current) atmo.accent else MutedInk,
                        modifier = Modifier.clickable(enabled = !current) { onJumpStack(idx) }
                    )
                }
            }
        }
        HorizontalDivider(color = Hairline)
    }
}

@Composable
private fun SectionEyebrow(left: String, right: String, accent: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = left,
            fontFamily = MonoFont,
            fontSize = 10.sp,
            letterSpacing = 1.8.sp,
            color = accent,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = right,
            fontFamily = MonoFont,
            fontSize = 10.sp,
            letterSpacing = 1.2.sp,
            color = FaintInk
        )
    }
}

@Composable
private fun MinimalLinkTag(
    text: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(3.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Text(
            text = text,
            fontFamily = MonoFont,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun AsyncCoverImage(
    url: String,
    placeholderLabel: String,
    atmo: AtmospherePalette,
    onAtmosphereExtracted: ((AtmospherePalette) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var art by remember(url) { mutableStateOf<ArtWithPalette?>(null) }

    LaunchedEffect(url) {
        val loaded = DungeonNetwork.loadArtWithPalette(url)
        art = loaded
        if (loaded != null && onAtmosphereExtracted != null) {
            onAtmosphereExtracted(loaded.atmosphere)
        }
    }

    Box(
        modifier = modifier.background(atmo.surface),
        contentAlignment = Alignment.Center
    ) {
        val loaded = art
        if (loaded != null) {
            Image(
                bitmap = loaded.bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = placeholderLabel,
                fontFamily = SerifFont,
                fontSize = 16.sp,
                color = FaintInk
            )
        }
    }
}

@Composable
private fun ArchiveTapeSheetContent(
    tape: ArchiveTape,
    atmo: AtmospherePalette,
    onSampledAtmosphere: (AtmospherePalette) -> Unit,
    onPlayYouTube: () -> Unit,
    onDescendArtist: () -> Unit,
    onSaveToShelf: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 8.dp)
    ) {
        AsyncCoverImage(
            url = tape.thumbnailUrl,
            placeholderLabel = tape.artist.take(2).uppercase(),
            atmo = atmo,
            onAtmosphereExtracted = onSampledAtmosphere,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(3.dp))
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "THE DUNGEON SYNTH ARCHIVES · ${tape.publishedDate}",
            fontFamily = MonoFont,
            fontSize = 10.sp,
            letterSpacing = 1.4.sp,
            color = atmo.accent
        )
        Spacer(Modifier.height(4.dp))
        Text(tape.artist, fontFamily = SerifFont, fontSize = 26.sp, color = ParchmentInk)
        if (tape.albumTitle.isNotBlank()) {
            Text(tape.albumTitle, fontFamily = SansFont, fontSize = 14.sp, color = MutedInk)
        }
        if (tape.tagsHint.isNotBlank()) {
            Text(
                tape.tagsHint,
                fontFamily = MonoFont,
                fontSize = 11.sp,
                color = atmo.accent,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MinimalLinkTag("STREAM ON YT ↗", atmo.accent, onPlayYouTube)
            MinimalLinkTag("DESCEND ARTIST →", ParchmentInk, onDescendArtist)
            MinimalLinkTag("+ SHELF", atmo.accent, onSaveToShelf)
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun TracklistSheetContent(
    artistName: String,
    releaseGroup: ReleaseGroupItem,
    atmo: AtmospherePalette,
    onSampledAtmosphere: (AtmospherePalette) -> Unit,
    onSaveAlbum: () -> Unit,
    onOpenBandcamp: () -> Unit,
    onOpenYouTube: () -> Unit
) {
    var tracklist by remember(releaseGroup.id) { mutableStateOf<AlbumTracklist?>(null) }
    var isLoading by remember(releaseGroup.id) { mutableStateOf(true) }
    var error by remember(releaseGroup.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(releaseGroup.id) {
        isLoading = true
        error = null
        try {
            tracklist = DungeonNetwork.fetchTracklist(releaseGroup.id)
        } catch (e: Exception) {
            error = "Tracklist unavailable (${e.message ?: "offline"})"
        } finally {
            isLoading = false
        }
    }

    val coverUrl = "https://coverartarchive.org/release-group/${releaseGroup.id}/front-500"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AsyncCoverImage(
                url = coverUrl,
                placeholderLabel = releaseGroup.year.ifBlank { "♪" },
                atmo = atmo,
                onAtmosphereExtracted = onSampledAtmosphere,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(releaseGroup.title, fontFamily = SerifFont, fontSize = 23.sp, color = ParchmentInk)
                Text(
                    "$artistName · ${releaseGroup.year.ifBlank { releaseGroup.categoryLabel }}",
                    fontFamily = MonoFont,
                    fontSize = 11.sp,
                    color = atmo.accent
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MinimalLinkTag("+ SHELF", atmo.accent, onSaveAlbum)
            MinimalLinkTag("BANDCAMP ↗", MutedInk, onOpenBandcamp)
            MinimalLinkTag("YT TAPE ↗", MutedInk, onOpenYouTube)
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = Hairline)
        Spacer(Modifier.height(12.dp))

        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = atmo.accent, strokeWidth = 1.5.dp, modifier = Modifier.size(22.dp))
                }
            }
            error != null -> {
                Text(error.orEmpty(), fontFamily = MonoFont, fontSize = 11.sp, color = MutedInk)
            }
            tracklist != null -> {
                val tl = tracklist!!
                val labelMeta = listOf(tl.label, tl.catalogNumber, tl.releaseDate)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                if (labelMeta.isNotBlank()) {
                    Text(labelMeta, fontFamily = MonoFont, fontSize = 10.sp, color = MutedInk)
                    Spacer(Modifier.height(10.dp))
                }
                if (tl.tracks.isEmpty()) {
                    Text("No tracklist indexed on MusicBrainz.", fontFamily = SansFont, fontSize = 13.sp, color = MutedInk)
                } else {
                    tl.tracks.forEach { tr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr.number.padStart(2, '0'),
                                fontFamily = MonoFont,
                                fontSize = 11.sp,
                                color = FaintInk,
                                modifier = Modifier.width(30.dp)
                            )
                            Text(
                                text = tr.title,
                                fontFamily = SansFont,
                                fontSize = 13.sp,
                                color = ParchmentInk,
                                modifier = Modifier.weight(1f)
                            )
                            if (tr.duration.isNotBlank()) {
                                Text(tr.duration, fontFamily = MonoFont, fontSize = 11.sp, color = MutedInk)
                            }
                        }
                        HorizontalDivider(color = Hairline)
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TapeEditorSheetContent(
    draft: TapeDraft,
    atmo: AtmospherePalette,
    onSave: (ShelfTape) -> Unit,
    onCancel: () -> Unit
) {
    var artist by remember(draft) { mutableStateOf(draft.artist) }
    var title by remember(draft) { mutableStateOf(draft.title) }
    var biomeId by remember(draft) { mutableStateOf(draft.biomeId) }
    var note by remember(draft) { mutableStateOf(draft.note) }
    var sourceUrl by remember(draft) { mutableStateOf(draft.sourceUrl) }
    var status by remember(draft) { mutableStateOf(draft.existing?.status ?: TapeStatus.UNPLAYED) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = if (draft.existing == null) "File Tape on Shelf" else "Edit Tape Entry",
            fontFamily = SerifFont,
            fontSize = 26.sp,
            color = ParchmentInk
        )

        EditorialField("ARTIST / PROJECT", artist, { artist = it }, "e.g. Wallachian Cobwebs", atmo.accent)
        EditorialField("TAPE / ALBUM (OPTIONAL)", title, { title = it }, "e.g. Night of the Vampyre", atmo.accent)
        EditorialField("LINER NOTE / FOUND VIA", note, { note = it }, "e.g. Split tape, DS Archives, Bandcamp fan", atmo.accent)
        EditorialField("LINK (OPTIONAL)", sourceUrl, { sourceUrl = it }, "https://...", atmo.accent)

        Text("REALM / BIOME", fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.4.sp, color = MutedInk)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DungeonAtlas.Biomes.forEach { b ->
                val sel = biomeId == b.id
                MinimalLinkTag(
                    text = b.code.substringAfter("· ").trim(),
                    accent = if (sel) b.mood.accent else FaintInk,
                    onClick = { biomeId = b.id }
                )
            }
        }

        Text("SHELF STATUS", fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.4.sp, color = MutedInk)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TapeStatus.entries.forEach { st ->
                MinimalLinkTag(
                    text = st.label.uppercase(),
                    accent = if (status == st) atmo.accent else FaintInk,
                    onClick = { status = st }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = "CANCEL",
                fontFamily = MonoFont,
                fontSize = 11.sp,
                color = MutedInk,
                modifier = Modifier
                    .clickable(onClick = onCancel)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
            MinimalLinkTag(
                text = "SAVE TAPE",
                accent = if (artist.isNotBlank()) atmo.accent else FaintInk,
                onClick = {
                    val cleanArtist = artist.trim()
                    if (cleanArtist.isNotEmpty()) {
                        onSave(
                            ShelfTape(
                                id = draft.existing?.id ?: UUID.randomUUID().toString(),
                                artist = cleanArtist,
                                title = title.trim(),
                                biomeId = biomeId,
                                note = note.trim(),
                                sourceUrl = sourceUrl.trim(),
                                status = status,
                                addedAt = draft.existing?.addedAt ?: System.currentTimeMillis()
                            )
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun EditorialField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    accent: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.4.sp, color = MutedInk)
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            if (value.isEmpty()) {
                Text(placeholder, fontFamily = SansFont, fontSize = 14.sp, color = FaintInk)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                cursorBrush = SolidColor(accent),
                textStyle = TextStyle(fontFamily = SansFont, fontSize = 15.sp, color = ParchmentInk),
                modifier = Modifier.fillMaxWidth()
            )
        }
        HorizontalDivider(color = if (value.isNotEmpty()) accent.copy(alpha = 0.5f) else Hairline)
    }
}

@Composable
private fun BackupSheetContent(
    tapes: List<ShelfTape>,
    atmo: AtmospherePalette,
    onImport: (List<ShelfTape>) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Tape Shelf Backup", fontFamily = SerifFont, fontSize = 24.sp, color = ParchmentInk)
        Text(
            text = "Copy your shelf as JSON before reinstalling an updated build, or restore previously copied JSON from your clipboard.",
            fontFamily = SansFont,
            fontSize = 13.sp,
            color = MutedInk
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MinimalLinkTag("COPY JSON (${tapes.size})", atmo.accent) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("DungeonDescentBackup", TapeShelfStore.toJson(tapes)))
                Toast.makeText(context, "Copied ${tapes.size} tapes to clipboard", Toast.LENGTH_SHORT).show()
                onClose()
            }
            MinimalLinkTag("IMPORT CLIPBOARD", ParchmentInk) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val text = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                try {
                    onImport(TapeShelfStore.parseJson(text))
                } catch (_: Exception) {
                    Toast.makeText(context, "Clipboard has no valid Dungeon Descent JSON", Toast.LENGTH_SHORT).show()
                }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

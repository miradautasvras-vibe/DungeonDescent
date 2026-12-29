package com.dungeondescent

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.UUID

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
    UNPLAYED("Unplayed"), SPINNING("Spinning"), GRIMOIRE("Grimoire");
    fun next(): TapeStatus = when (this) { UNPLAYED -> SPINNING; SPINNING -> GRIMOIRE; GRIMOIRE -> UNPLAYED }
    companion object { fun fromName(raw: String) = entries.firstOrNull { it.name.equals(raw, true) } ?: UNPLAYED }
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

data class NowPlayingSession(
    val videoId: String,
    val artist: String,
    val title: String,
    val artUrl: String,
    val youtubeUrl: String
)

private sealed class DescentNode {
    abstract val label: String
    data class BiomeNode(val biome: RealmBiome) : DescentNode() { override val label: String get() = biome.name }
    data class ArtistNode(val mbid: String?, val name: String) : DescentNode() { override val label: String get() = name }
}

private data class TapeDraft(
    val existing: ShelfTape? = null,
    val artist: String = "",
    val title: String = "",
    val biomeId: String = "fantasy",
    val note: String = "",
    val sourceUrl: String = ""
)

private object AppPrefs {
    private const val PREF_NAME = "dd_prefs"
    fun isGridMode(ctx: Context): Boolean = ctx.getSharedPreferences(PREF_NAME, 0).getBoolean("disc_grid", true)
    fun setGridMode(ctx: Context, grid: Boolean) = ctx.getSharedPreferences(PREF_NAME, 0).edit().putBoolean("disc_grid", grid).apply()
    fun getLastFmKey(ctx: Context): String = ctx.getSharedPreferences(PREF_NAME, 0).getString("lfm_key", "").orEmpty()
    fun setLastFmKey(ctx: Context, key: String) = ctx.getSharedPreferences(PREF_NAME, 0).edit().putString("lfm_key", key.trim()).apply()
    fun getDiscogsToken(ctx: Context): String = ctx.getSharedPreferences(PREF_NAME, 0).getString("dc_tok", "").orEmpty()
    fun setDiscogsToken(ctx: Context, tok: String) = ctx.getSharedPreferences(PREF_NAME, 0).edit().putString("dc_tok", tok.trim()).apply()
}

private object TapeShelfStore {
    private const val FILE_NAME = "dungeon_tape_shelf.json"
    fun load(context: Context): List<ShelfTape> {
        val file = File(context.filesDir, FILE_NAME)
        return if (!file.exists()) emptyList() else try { parseJson(file.readText()) } catch (_: Exception) { emptyList() }
    }
    fun save(context: Context, tapes: List<ShelfTape>) = File(context.filesDir, FILE_NAME).writeText(toJson(tapes))
    fun toJson(tapes: List<ShelfTape>): String = JSONArray().apply {
        tapes.forEach { t ->
            put(JSONObject().put("id", t.id).put("artist", t.artist).put("title", t.title)
                .put("biomeId", t.biomeId).put("note", t.note).put("sourceUrl", t.sourceUrl)
                .put("status", t.status.name).put("addedAt", t.addedAt))
        }
    }.toString(2)
    fun parseJson(raw: String): List<ShelfTape> {
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ShelfTape(
                id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                artist = o.optString("artist"),
                title = o.optString("title"),
                biomeId = o.optString("biomeId", "fantasy").ifBlank { "fantasy" },
                note = o.optString("note"),
                sourceUrl = o.optString("sourceUrl"),
                status = TapeStatus.fromName(o.optString("status", "UNPLAYED")),
                addedAt = o.optLong("addedAt", System.currentTimeMillis())
            )
        }.sortedByDescending { it.addedAt }
    }
}

private fun openInReaderTab(context: Context, url: String, toolbarColor: Color) {
    val uri = Uri.parse(url)
    try {
        CustomTabsIntent.Builder()
            .setDefaultColorSchemeParams(CustomTabColorSchemeParams.Builder().setToolbarColor(toolbarColor.toArgb()).build())
            .setShowTitle(true).build().launchUrl(context, uri)
    } catch (_: Exception) {
        try { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
        catch (_: Exception) { Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show() }
    }
}

private fun openYouTubeExternal(context: Context, url: String) {
    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    catch (_: Exception) { Toast.makeText(context, "Unable to open YouTube", Toast.LENGTH_SHORT).show() }
}

private fun launchMetallumHandoff(context: Context, artist: String, toolbarColor: Color) {
    try {
        context.startActivity(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, artist.trim())
            setPackage("com.metallummobile")
        })
    } catch (_: ActivityNotFoundException) {
        openInReaderTab(context, "https://www.metal-archives.com/search?searchString=${URLEncoder.encode(artist.trim(), "UTF-8")}&type=band_name", toolbarColor)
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
            return TapeDraft(artist = parts[0].trim(), title = parts[1].trim(), biomeId = inferredBiome, sourceUrl = foundUrl)
        }
    }
    return TapeDraft(artist = withoutUrl.ifBlank { cleaned }, biomeId = inferredBiome, sourceUrl = foundUrl)
}

class MainActivity : ComponentActivity() {
    private var pendingShare by mutableStateOf<String?>(null)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DungeonNetwork.lastFmApiKey = AppPrefs.getLastFmKey(this)
        DungeonNetwork.discogsToken = AppPrefs.getDiscogsToken(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        extractSharedText(intent)?.let { pendingShare = it }
        setContent { DungeonDescentApp(pendingShare) { pendingShare = null } }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractSharedText(intent)?.let { pendingShare = it }
    }
    private fun extractSharedText(intent: Intent?): String? =
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain")
            intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()?.ifBlank { null }
        else null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DungeonDescentApp(incomingShare: String?, onConsumeShare: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(MainTab.DESCENT) }
    var targetAtmosphere by remember { mutableStateOf(DungeonAtlas.DefaultAtmosphere) }
    var backdropArtUrl by remember { mutableStateOf<String?>(null) }
    var isGridMode by remember { mutableStateOf(AppPrefs.isGridMode(context)) }

    val animCanvas by animateColorAsState(targetAtmosphere.canvas, tween(550), label = "canvas")
    val animSurface by animateColorAsState(targetAtmosphere.surface, tween(550), label = "surface")
    val animAccent by animateColorAsState(targetAtmosphere.accent, tween(550), label = "accent")
    val activeAtmo = AtmospherePalette(animCanvas, animSurface, animAccent, targetAtmosphere.label)

    var archivesFeed by remember { mutableStateOf<List<ArchiveTape>>(emptyList()) }
    var isLoadingFeed by remember { mutableStateOf(true) }
    var feedError by remember { mutableStateOf<String?>(null) }

    var seedQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<ArtistSearchItem>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var hasSearched by remember { mutableStateOf(false) }

    var stack by remember { mutableStateOf<List<DescentNode>>(emptyList()) }
    var loadedProfile by remember { mutableStateOf<ArtistFullProfile?>(null) }
    var isLoadingProfile by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableStateOf(0) }

    var shelfTapes by remember { mutableStateOf(TapeShelfStore.load(context)) }
    var shelfStatusFilter by remember { mutableStateOf<TapeStatus?>(TapeStatus.UNPLAYED) }
    var shelfBiomeFilter by remember { mutableStateOf<String?>(null) }

    // Persistent In-App YouTube Player State
    var nowPlaying by remember { mutableStateOf<NowPlayingSession?>(null) }
    var showPlayerSheet by remember { mutableStateOf(false) }
    var showVideoFeed by remember { mutableStateOf(false) }

    // Modals & Zoom Lightbox
    var zoomArtUrl by remember { mutableStateOf<String?>(null) }
    var selectedArchiveTape by remember { mutableStateOf<ArchiveTape?>(null) }
    var selectedTracklistAlbum by remember { mutableStateOf<Pair<String, ReleaseGroupItem>?>(null) }
    var activeTapeDraft by remember { mutableStateOf<TapeDraft?>(null) }
    var showBackupSheet by remember { mutableStateOf(false) }

    fun persistShelf(updated: List<ShelfTape>) {
        shelfTapes = updated
        TapeShelfStore.save(context, updated)
    }

    fun findShelfEntry(artist: String, title: String = ""): ShelfTape? =
        shelfTapes.firstOrNull {
            it.artist.equals(artist, true) && (title.isBlank() || it.title.equals(title, true))
        }

    fun loadArchives(force: Boolean = false) {
        scope.launch {
            isLoadingFeed = true
            feedError = null
            try { archivesFeed = DungeonNetwork.fetchDungeonSynthArchivesFeed(force) }
            catch (e: Exception) { feedError = "Archives RSS unreachable (${e.message ?: "offline"})" }
            finally { isLoadingFeed = false }
        }
    }

    LaunchedEffect(Unit) { loadArchives(false) }
    LaunchedEffect(incomingShare) {
        if (!incomingShare.isNullOrBlank()) { activeTapeDraft = parseIncomingShare(incomingShare); onConsumeShare() }
    }

    fun runSeedSearch(raw: String) {
        val clean = raw.trim()
        if (clean.isBlank()) { hasSearched = false; searchResults = emptyList(); return }
        currentTab = MainTab.DESCENT; stack = emptyList(); seedQuery = clean; hasSearched = true; isSearching = true
        scope.launch { searchResults = DungeonNetwork.searchArtists(clean); isSearching = false }
    }

    fun pushBiome(biome: RealmBiome) {
        currentTab = MainTab.DESCENT; targetAtmosphere = biome.mood; backdropArtUrl = null
        val idx = stack.indexOfFirst { it is DescentNode.BiomeNode && it.biome.id == biome.id }
        stack = if (idx >= 0) stack.take(idx + 1) else stack + DescentNode.BiomeNode(biome)
    }

    fun pushArtist(mbid: String?, name: String) {
        currentTab = MainTab.DESCENT
        DungeonAtlas.findCuratedArtist(name)?.let { targetAtmosphere = DungeonAtlas.biomeById(it.biomeId).mood }
        val idx = stack.indexOfFirst { it is DescentNode.ArtistNode && it.name.equals(name, true) }
        stack = if (idx >= 0) stack.take(idx + 1) else stack + DescentNode.ArtistNode(mbid, name)
    }

    val topNode = stack.lastOrNull()
    LaunchedEffect(topNode, reloadNonce) {
        when (topNode) {
            null -> {
                loadedProfile = null; isLoadingProfile = false
                targetAtmosphere = DungeonAtlas.DefaultAtmosphere
                backdropArtUrl = nowPlaying?.artUrl
            }
            is DescentNode.BiomeNode -> {
                loadedProfile = null; isLoadingProfile = false
                targetAtmosphere = topNode.biome.mood; backdropArtUrl = null
            }
            is DescentNode.ArtistNode -> {
                isLoadingProfile = true; loadedProfile = null
                val prof = DungeonNetwork.resolveArtistProfile(topNode.mbid, topNode.name)
                loadedProfile = prof; isLoadingProfile = false
                backdropArtUrl = prof.heroArtUrl
                val inferred = prof.curated?.let { DungeonAtlas.biomeById(it.biomeId) }
                    ?: DungeonAtlas.inferBiomeFromText(prof.tags.joinToString(" ") + " " + prof.bio)
                if (inferred != null) targetAtmosphere = inferred.mood
            }
        }
    }

    BackHandler(enabled = currentTab == MainTab.DESCENT && stack.isNotEmpty()) { stack = stack.dropLast(1) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = activeAtmo.accent, onPrimary = activeAtmo.canvas,
            background = activeAtmo.canvas, onBackground = ParchmentInk,
            surface = activeAtmo.surface, onSurface = ParchmentInk
        )
    ) {
        Box(modifier = Modifier.fillMaxSize().background(activeAtmo.canvas)) {
            // Faint Full-Bleed Album Art Backdrop
            backdropArtUrl?.takeIf { it.isNotBlank() }?.let { url ->
                AsyncCoverImage(
                    url = url,
                    placeholderLabel = "",
                    atmo = activeAtmo,
                    modifier = Modifier.fillMaxSize().alpha(0.14f)
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(activeAtmo.canvas.copy(alpha = 0.4f), activeAtmo.canvas.copy(alpha = 0.96f)))
                    )
                )
            }

            Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                Box(modifier = Modifier.weight(1f)) {
                    if (currentTab == MainTab.DESCENT) {
                        when (topNode) {
                            null -> DescentHomeScreen(
                                atmo = activeAtmo,
                                seedQuery = seedQuery,
                                onSeedQueryChange = { seedQuery = it; if (it.isBlank()) { hasSearched = false; searchResults = emptyList() } },
                                onRunSearch = { runSeedSearch(seedQuery) },
                                isSearching = isSearching, hasSearched = hasSearched, searchResults = searchResults,
                                archivesFeed = archivesFeed, isLoadingFeed = isLoadingFeed, feedError = feedError,
                                onRefreshFeed = { loadArchives(true) },
                                onSelectArchiveTape = { selectedArchiveTape = it },
                                onSelectArtist = { id, name -> pushArtist(id, name) },
                                onSelectBiome = { pushBiome(it) },
                                onOpenUrl = { openInReaderTab(context, it, activeAtmo.surface) }
                            )
                            is DescentNode.BiomeNode -> BiomeLinerNotesScreen(
                                biome = topNode.biome, stack = stack, atmo = activeAtmo,
                                onBack = { stack = stack.dropLast(1) },
                                onJumpStack = { idx -> stack = stack.take(idx + 1) },
                                onSelectArtist = { pushArtist(null, it) },
                                onOpenUrl = { openInReaderTab(context, it, activeAtmo.surface) },
                                onOpenYouTube = { openYouTubeExternal(context, it) }
                            )
                            is DescentNode.ArtistNode -> ArtistLinerNotesScreen(
                                node = topNode, stack = stack, profile = loadedProfile, isLoading = isLoadingProfile,
                                atmo = activeAtmo, isGridMode = isGridMode,
                                onToggleGridMode = {
                                    isGridMode = !isGridMode
                                    AppPrefs.setGridMode(context, isGridMode)
                                },
                                isOnShelf = findShelfEntry(topNode.name) != null,
                                onBack = { stack = stack.dropLast(1) },
                                onJumpStack = { idx -> stack = stack.take(idx + 1) },
                                onAtmosphereFromArt = { targetAtmosphere = it },
                                onZoomArt = { zoomArtUrl = it },
                                onSelectRelated = { pushArtist(it.id, it.name) },
                                onSelectBiome = { pushBiome(it) },
                                onSelectAlbum = { artistName, rg -> selectedTracklistAlbum = artistName to rg },
                                onShelfAction = { prof ->
                                    val existing = findShelfEntry(prof.name)
                                    if (existing != null) {
                                        activeTapeDraft = TapeDraft(existing, existing.artist, existing.title, existing.biomeId, existing.note, existing.sourceUrl)
                                    } else {
                                        val bId = prof.curated?.biomeId ?: DungeonAtlas.inferBiomeFromText(prof.tags.joinToString(" "))?.id ?: "fantasy"
                                        activeTapeDraft = TapeDraft(artist = prof.name, biomeId = bId, note = if (stack.size > 1) "Via ${stack[stack.lastIndex - 1].label}" else "")
                                    }
                                },
                                onOpenUrl = { openInReaderTab(context, it, activeAtmo.surface) },
                                onOpenYouTube = { openYouTubeExternal(context, it) },
                                onOpenMetallum = { launchMetallumHandoff(context, it, activeAtmo.surface) },
                                onRetry = { reloadNonce++ }
                            )
                        }
                    } else {
                        TapeShelfScreen(
                            atmo = activeAtmo, tapes = shelfTapes,
                            selectedStatus = shelfStatusFilter, onStatusChange = { shelfStatusFilter = it },
                            selectedBiomeId = shelfBiomeFilter, onBiomeChange = { shelfBiomeFilter = it },
                            onCycleStatus = { tape -> persistShelf(shelfTapes.map { if (it.id == tape.id) it.copy(status = it.status.next()) else it }) },
                            onEdit = { tape -> activeTapeDraft = TapeDraft(tape, tape.artist, tape.title, tape.biomeId, tape.note, tape.sourceUrl) },
                            onDelete = { tape -> persistShelf(shelfTapes.filterNot { it.id == tape.id }) },
                            onInspectArtist = { pushArtist(null, it) },
                            onAddManual = { activeTapeDraft = TapeDraft() },
                            onOpenBackup = { showBackupSheet = true },
                            onOpenUrl = { openInReaderTab(context, it, activeAtmo.surface) },
                            onOpenYouTube = { openYouTubeExternal(context, it) }
                        )
                    }
                }

                // Persistent Mini-Player Bar when a YouTube tape is active
                nowPlaying?.let { np ->
                    HorizontalDivider(color = activeAtmo.accent.copy(alpha = 0.35f), thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(activeAtmo.surface)
                            .clickable { showPlayerSheet = true }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncCoverImage(np.artUrl, np.artist.take(2).uppercase(), activeAtmo, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(2.dp)))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(np.artist, fontFamily = SerifFont, fontSize = 16.sp, color = ParchmentInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(np.title.ifBlank { "Streaming in-app" }, fontFamily = MonoFont, fontSize = 10.sp, color = activeAtmo.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("PLAYER ↑", fontFamily = MonoFont, fontSize = 10.sp, color = activeAtmo.accent, modifier = Modifier.padding(horizontal = 8.dp))
                        IconButton(onClick = { nowPlaying = null; showPlayerSheet = false }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Stop", tint = MutedInk, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Bottom Nav
                HorizontalDivider(color = Hairline, thickness = 1.dp)
                Row(
                    modifier = Modifier.fillMaxWidth().background(activeAtmo.surface).navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val unplayed = shelfTapes.count { it.status == TapeStatus.UNPLAYED }
                    EditorialNavTab("DESCENT", currentTab == MainTab.DESCENT, activeAtmo.accent) { currentTab = MainTab.DESCENT }
                    Box(modifier = Modifier.width(1.dp).height(14.dp).background(Hairline))
                    EditorialNavTab(if (unplayed > 0) "TAPE SHELF ($unplayed)" else "TAPE SHELF", currentTab == MainTab.SHELF, activeAtmo.accent) { currentTab = MainTab.SHELF }
                }
            }
        }

        // Full-Screen Pinch-to-Zoom Lightbox (Metal Archives style)
        zoomArtUrl?.let { url ->
            ZoomArtLightbox(url = url, atmo = activeAtmo, onDismiss = { zoomArtUrl = null })
        }

        // Expanded Audio-First Now Playing Sheet (In-App YouTube WebView + VIDEO toggle)
        if (showPlayerSheet && nowPlaying != null) {
            val np = nowPlaying!!
            ModalBottomSheet(
                onDismissRequest = { showPlayerSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = activeAtmo.surface,
                contentColor = ParchmentInk
            ) {
                InAppPlayerSheetContent(
                    session = np,
                    showVideo = showVideoFeed,
                    onToggleVideo = { showVideoFeed = !showVideoFeed },
                    atmo = activeAtmo,
                    onZoomArt = { zoomArtUrl = np.artUrl },
                    onOpenExternalYt = { openYouTubeExternal(context, np.youtubeUrl) },
                    onStop = { nowPlaying = null; showPlayerSheet = false }
                )
            }
        }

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
                    isOnShelf = findShelfEntry(tape.artist, tape.albumTitle) != null,
                    onSampledAtmosphere = { targetAtmosphere = it },
                    onPlayInApp = {
                        selectedArchiveTape = null
                        nowPlaying = NowPlayingSession(tape.videoId, tape.artist, tape.albumTitle, tape.thumbnailUrl, tape.youtubeUrl)
                        backdropArtUrl = tape.thumbnailUrl
                        showVideoFeed = false
                        showPlayerSheet = true
                    },
                    onZoomArt = { zoomArtUrl = tape.thumbnailUrl },
                    onDescendArtist = { selectedArchiveTape = null; pushArtist(null, tape.artist) },
                    onSaveToShelf = {
                        selectedArchiveTape = null
                        val inferred = DungeonAtlas.inferBiomeFromText("${tape.tagsHint} ${tape.rawTitle}")?.id ?: "fantasy"
                        activeTapeDraft = TapeDraft(artist = tape.artist, title = tape.albumTitle, biomeId = inferred, note = "The Dungeon Synth Archives (${tape.publishedDate})", sourceUrl = tape.youtubeUrl)
                    }
                )
            }
        }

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
                    isOnShelf = findShelfEntry(artistName, rg.title) != null,
                    onSampledAtmosphere = { targetAtmosphere = it },
                    onZoomArt = { url -> zoomArtUrl = url },
                    onSaveAlbum = {
                        selectedTracklistAlbum = null
                        val existing = findShelfEntry(artistName, rg.title)
                        if (existing != null) {
                            activeTapeDraft = TapeDraft(existing, existing.artist, existing.title, existing.biomeId, existing.note, existing.sourceUrl)
                        } else {
                            val bId = loadedProfile?.curated?.biomeId ?: DungeonAtlas.inferBiomeFromText(loadedProfile?.tags?.joinToString(" ").orEmpty())?.id ?: "fantasy"
                            activeTapeDraft = TapeDraft(artist = artistName, title = rg.title, biomeId = bId, note = if (rg.year.isNotBlank()) "Released ${rg.year}" else "")
                        }
                    },
                    onOpenBandcamp = { openInReaderTab(context, "https://bandcamp.com/search?q=${URLEncoder.encode("$artistName ${rg.title}", "UTF-8")}", activeAtmo.surface) },
                    onOpenYouTube = { openYouTubeExternal(context, "https://www.youtube.com/results?search_query=${URLEncoder.encode("$artistName ${rg.title} full album", "UTF-8")}") }
                )
            }
        }

        activeTapeDraft?.let { draft ->
            ModalBottomSheet(
                onDismissRequest = { activeTapeDraft = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = activeAtmo.surface,
                contentColor = ParchmentInk
            ) {
                TapeEditorSheetContent(
                    draft = draft, atmo = activeAtmo,
                    onSave = { saved ->
                        persistShelf(if (draft.existing != null) shelfTapes.map { if (it.id == saved.id) saved else it } else listOf(saved) + shelfTapes)
                        activeTapeDraft = null
                        Toast.makeText(context, "Filed on Tape Shelf", Toast.LENGTH_SHORT).show()
                    },
                    onCancel = { activeTapeDraft = null }
                )
            }
        }

        if (showBackupSheet) {
            ModalBottomSheet(
                onDismissRequest = { showBackupSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = activeAtmo.surface,
                contentColor = ParchmentInk
            ) {
                BackupAndSettingsSheetContent(
                    tapes = shelfTapes, atmo = activeAtmo,
                    onImport = { imported ->
                        val ids = shelfTapes.map { it.id }.toSet()
                        val fresh = imported.filterNot { it.id in ids }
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
private fun ZoomArtLightbox(url: String, atmo: AtmospherePalette, onDismiss: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 4f)
                        offset = if (scale > 1f) offset + pan else Offset.Zero
                    }
                }
                .clickable { if (scale <= 1.05f) onDismiss() }
        ) {
            AsyncCoverImage(
                url = url,
                placeholderLabel = "",
                atmo = atmo,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = ParchmentInk)
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun InAppPlayerSheetContent(
    session: NowPlayingSession,
    showVideo: Boolean,
    onToggleVideo: () -> Unit,
    atmo: AtmospherePalette,
    onZoomArt: () -> Unit,
    onOpenExternalYt: () -> Unit,
    onStop: () -> Unit
) {
    val embedHtml = remember(session.videoId) {
        """
        <!DOCTYPE html><html><body style="margin:0;padding:0;background:#000;">
        <iframe width="100%" height="100%" src="https://www.youtube.com/embed/${session.videoId}?autoplay=1&playsinline=1&rel=0"
        frameborder="0" allow="autoplay; encrypted-media" allowfullscreen></iframe>
        </body></html>
        """.trimIndent()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (showVideo) "VIDEO VIEW" else "NOW PLAYING · AUDIO-FIRST",
                fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.4.sp, color = atmo.accent,
                modifier = Modifier.weight(1f)
            )
            MinimalLinkTag(if (showVideo) "COVER ART" else "VIDEO", atmo.accent, onToggleVideo)
        }
        Spacer(Modifier.height(12.dp))

        if (!showVideo) {
            AsyncCoverImage(
                url = session.artUrl,
                placeholderLabel = session.artist.take(2).uppercase(),
                atmo = atmo,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onZoomArt)
            )
            Spacer(Modifier.height(12.dp))
        }

        // Keep WebView mounted so playback stays alive even in cover-art mode
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    webChromeClient = WebChromeClient()
                    webViewClient = WebViewClient()
                    loadDataWithBaseURL("https://www.youtube.com", embedHtml, "text/html", "UTF-8", null)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(if (showVideo) 220.dp else 68.dp)
                .clip(RoundedCornerShape(3.dp))
        )

        Spacer(Modifier.height(14.dp))
        Text(session.artist, fontFamily = SerifFont, fontSize = 26.sp, color = ParchmentInk)
        if (session.title.isNotBlank()) {
            Text(session.title, fontFamily = SansFont, fontSize = 14.sp, color = MutedInk)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MinimalLinkTag("OPEN IN YT ↗", MutedInk, onOpenExternalYt)
            MinimalLinkTag("STOP", FaintInk, onStop)
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun EditorialNavTab(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text(label, fontFamily = MonoFont, fontSize = 11.sp, letterSpacing = 1.6.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, color = if (selected) accent else MutedInk)
        Spacer(Modifier.height(4.dp))
        Box(modifier = Modifier.width(24.dp).height(1.5.dp).background(if (selected) accent else Color.Transparent))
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

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            Column(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp)) {
                Text("NOCTURNAL ATLAS & TAPE INDEX · v1.1", fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 2.sp, color = atmo.accent)
                Spacer(Modifier.height(4.dp))
                Text("Dungeon Descent", fontFamily = SerifFont, fontSize = 34.sp, fontWeight = FontWeight.Medium, color = ParchmentInk)
            }
        }

        item {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (seedQuery.isEmpty()) {
                            Text("Seed an artist or micro-niche (Wallachian Cobwebs, dino synth...)", fontFamily = SansFont, fontSize = 14.sp, color = FaintInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        BasicTextField(
                            value = seedQuery, onValueChange = onSeedQueryChange, singleLine = true,
                            cursorBrush = SolidColor(atmo.accent),
                            textStyle = TextStyle(fontFamily = SansFont, fontSize = 15.sp, color = ParchmentInk),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide(); onRunSearch() }),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                    }
                    if (seedQuery.isNotEmpty()) {
                        IconButton(onClick = { onSeedQueryChange("") }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = MutedInk, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        "DESCEND", fontFamily = MonoFont, fontSize = 11.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold,
                        color = if (seedQuery.isNotBlank()) atmo.accent else FaintInk,
                        modifier = Modifier.clickable(enabled = seedQuery.isNotBlank()) { keyboard?.hide(); onRunSearch() }.padding(start = 8.dp, top = 8.dp, bottom = 8.dp)
                    )
                }
                HorizontalDivider(color = if (seedQuery.isNotBlank()) atmo.accent.copy(alpha = 0.7f) else Hairline, thickness = 1.dp)
            }
        }

        if (hasSearched) {
            item {
                Spacer(Modifier.height(16.dp))
                SectionEyebrow("SEED RESULTS", if (isSearching) "QUERYING..." else "${searchResults.size} FOUND", atmo.accent)
            }
            items(matchingBiomes, key = { "m_${it.id}" }) { biome ->
                Row(modifier = Modifier.fillMaxWidth().clickable { onSelectBiome(biome) }.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("REALM · ${biome.code}", fontFamily = MonoFont, fontSize = 10.sp, color = biome.mood.accent)
                        Text(biome.name, fontFamily = SerifFont, fontSize = 21.sp, color = ParchmentInk)
                    }
                    Text("ENTER →", fontFamily = MonoFont, fontSize = 10.sp, color = biome.mood.accent)
                }
                HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
            }
            if (isSearching) {
                item { Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = atmo.accent, strokeWidth = 1.5.dp, modifier = Modifier.size(24.dp)) } }
            } else {
                val hasExactMatch = searchResults.any { it.name.equals(seedQuery.trim(), ignoreCase = true) }
                if (!hasExactMatch && seedQuery.isNotBlank()) {
                    item(key = "direct_dossier") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectArtist(null, seedQuery.trim()) }
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("OPEN DIRECT DOSSIER", fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.2.sp, color = atmo.accent)
                                Text(seedQuery.trim(), fontFamily = SerifFont, fontSize = 21.sp, color = ParchmentInk)
                                Text("Bypass search · runs Discogs, Bandcamp & Codex lookup", fontFamily = SansFont, fontSize = 12.sp, color = MutedInk)
                            }
                            Text("→", fontFamily = MonoFont, fontSize = 14.sp, color = atmo.accent)
                        }
                        HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
                    }
                }
                items(searchResults, key = { it.id }) { item ->
                    Row(modifier = Modifier.fillMaxWidth().clickable { onSelectArtist(item.id, item.name) }.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, fontFamily = SerifFont, fontSize = 21.sp, color = ParchmentInk)
                            val meta = listOf(item.type, item.country, item.years).filter { it.isNotBlank() }.joinToString(" · ")
                            if (meta.isNotBlank()) Text(meta, fontFamily = MonoFont, fontSize = 10.sp, color = MutedInk)
                        }
                        Text("→", fontFamily = MonoFont, fontSize = 14.sp, color = MutedInk)
                    }
                    HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
                }
            }
        }

        item {
            Spacer(Modifier.height(22.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("SIDE A · LIVE RSS FEED", fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.8.sp, color = atmo.accent)
                    Text("The Dungeon Synth Archives", fontFamily = SerifFont, fontSize = 22.sp, color = ParchmentInk)
                }
                IconButton(onClick = onRefreshFeed, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = MutedInk, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        item {
            if (isLoadingFeed) {
                Box(modifier = Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = atmo.accent, strokeWidth = 1.5.dp, modifier = Modifier.size(22.dp))
                }
            } else if (feedError != null) {
                Text(feedError, fontFamily = MonoFont, fontSize = 11.sp, color = MutedInk, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
            } else {
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(archivesFeed.take(12), key = { it.videoId }) { tape ->
                        Column(modifier = Modifier.width(156.dp).clickable { onSelectArchiveTape(tape) }) {
                            AsyncCoverImage(tape.thumbnailUrl, tape.artist.take(2).uppercase(), atmo, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(3.dp)))
                            Spacer(Modifier.height(8.dp))
                            Text(tape.artist, fontFamily = SerifFont, fontSize = 16.sp, color = ParchmentInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (tape.albumTitle.isNotBlank()) Text(tape.albumTitle, fontFamily = SansFont, fontSize = 12.sp, color = MutedInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(26.dp)); SectionEyebrow("REALMS & MICRO-NICHES", "${DungeonAtlas.Biomes.size} BIOMES", atmo.accent); Spacer(Modifier.height(4.dp)) }
        items(DungeonAtlas.Biomes, key = { it.id }) { biome ->
            Row(modifier = Modifier.fillMaxWidth().clickable { onSelectBiome(biome) }.padding(horizontal = 20.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.width(3.dp).height(34.dp).background(biome.mood.accent))
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(biome.code, fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.4.sp, color = biome.mood.accent)
                    Text(biome.name, fontFamily = SerifFont, fontSize = 21.sp, color = ParchmentInk)
                    Text(biome.subtitle, fontFamily = SansFont, fontSize = 12.sp, color = MutedInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("→", fontFamily = MonoFont, fontSize = 14.sp, color = FaintInk)
            }
            HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
        }

        item { Spacer(Modifier.height(26.dp)); SectionEyebrow("CASSETTE LABELS", "BANDCAMP CATALOGS", atmo.accent); Spacer(Modifier.height(4.dp)) }
        items(DungeonAtlas.Labels, key = { it.name }) { label ->
            Row(modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(label.bandcampUrl) }.padding(horizontal = 20.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(label.name, fontFamily = SerifFont, fontSize = 19.sp, color = ParchmentInk)
                    Text("${label.location} · ${label.specialty}", fontFamily = SansFont, fontSize = 12.sp, color = MutedInk)
                }
                Text("BC ↗", fontFamily = MonoFont, fontSize = 10.sp, color = atmo.accent)
            }
            HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BiomeLinerNotesScreen(
    biome: RealmBiome, stack: List<DescentNode>, atmo: AtmospherePalette,
    onBack: () -> Unit, onJumpStack: (Int) -> Unit, onSelectArtist: (String) -> Unit,
    onOpenUrl: (String) -> Unit, onOpenYouTube: (String) -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { LinerNotesTopBar(biome.code, stack, atmo, onBack, onJumpStack) }
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(biome.name, fontFamily = SerifFont, fontSize = 32.sp, fontWeight = FontWeight.Medium, color = ParchmentInk)
                Spacer(Modifier.height(4.dp))
                Text(biome.subtitle, fontFamily = MonoFont, fontSize = 11.sp, color = atmo.accent)
                Spacer(Modifier.height(14.dp))
                Text(biome.lore, fontFamily = SansFont, fontSize = 14.sp, lineHeight = 22.sp, color = ParchmentInk.copy(alpha = 0.88f))
            }
            HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
        }
        item {
            Spacer(Modifier.height(18.dp)); SectionEyebrow("DIG THIS BIOME LIVE", "BANDCAMP & YT", atmo.accent); Spacer(Modifier.height(10.dp))
            FlowRow(modifier = Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                biome.bandcampTags.forEach { tag -> MinimalLinkTag("BC /#$tag ↗", atmo.accent) { onOpenUrl("https://bandcamp.com/tag/$tag") } }
                MinimalLinkTag("YT FULL TAPES ↗", atmo.accent) { onOpenYouTube("https://www.youtube.com/results?search_query=${URLEncoder.encode(biome.youtubeQuery, "UTF-8")}") }
            }
        }
        item { Spacer(Modifier.height(24.dp)); SectionEyebrow("ANCHOR ARTISTS", "TAP TO DESCEND", atmo.accent); Spacer(Modifier.height(4.dp)) }
        items(biome.anchorArtists, key = { it }) { artistName ->
            val cur = DungeonAtlas.findCuratedArtist(artistName)
            Row(modifier = Modifier.fillMaxWidth().clickable { onSelectArtist(artistName) }.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(artistName, fontFamily = SerifFont, fontSize = 21.sp, color = ParchmentInk)
                    if (cur != null) Text(cur.styleLine, fontFamily = SansFont, fontSize = 12.sp, color = MutedInk)
                }
                Text("DOSSIER →", fontFamily = MonoFont, fontSize = 10.sp, color = atmo.accent)
            }
            HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArtistLinerNotesScreen(
    node: DescentNode.ArtistNode, stack: List<DescentNode>, profile: ArtistFullProfile?, isLoading: Boolean,
    atmo: AtmospherePalette, isGridMode: Boolean, onToggleGridMode: () -> Unit, isOnShelf: Boolean,
    onBack: () -> Unit, onJumpStack: (Int) -> Unit, onAtmosphereFromArt: (AtmospherePalette) -> Unit,
    onZoomArt: (String) -> Unit, onSelectRelated: (RelatedArtistItem) -> Unit, onSelectBiome: (RealmBiome) -> Unit,
    onSelectAlbum: (String, ReleaseGroupItem) -> Unit, onShelfAction: (ArtistFullProfile) -> Unit,
    onOpenUrl: (String) -> Unit, onOpenYouTube: (String) -> Unit, onOpenMetallum: (String) -> Unit, onRetry: () -> Unit
) {
    var subTab by remember(node.name) { mutableStateOf(DetailSubTab.TAPES) }
    var bioExpanded by remember(node.name) { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        LinerNotesTopBar(atmo.label.uppercase(), stack, atmo, onBack, onJumpStack)
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = atmo.accent, strokeWidth = 1.5.dp, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Consulting MusicBrainz, Discogs & Codex...", fontFamily = MonoFont, fontSize = 11.sp, color = MutedInk)
                }
            }
        } else if (profile == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("RETRY LOOKUP", fontFamily = MonoFont, fontSize = 12.sp, color = atmo.accent, modifier = Modifier.clickable(onClick = onRetry).padding(16.dp))
            }
        } else {
            val linkedBiome = profile.curated?.let { DungeonAtlas.biomeById(it.biomeId) } ?: DungeonAtlas.inferBiomeFromText(profile.tags.joinToString(" "))
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
                item {
                    // Edge-to-Edge 1:1 Square Hero Art (tap to zoom)
                    if (!profile.heroArtUrl.isNullOrBlank()) {
                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).clickable { onZoomArt(profile.heroArtUrl) }) {
                            AsyncCoverImage(profile.heroArtUrl, profile.name.take(2).uppercase(), atmo, onAtmosphereFromArt, modifier = Modifier.fillMaxSize())
                            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, atmo.canvas))))
                            Text("TAP TO ZOOM", fontFamily = MonoFont, fontSize = 9.sp, letterSpacing = 1.2.sp, color = ParchmentInk.copy(alpha = 0.7f),
                                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(2.dp)).padding(horizontal = 6.dp, vertical = 3.dp))
                        }
                    }

                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.name, fontFamily = SerifFont, fontSize = 32.sp, fontWeight = FontWeight.Medium, color = ParchmentInk)
                                val meta = listOf(profile.origin, profile.years).filter { it.isNotBlank() }.joinToString(" · ")
                                if (meta.isNotBlank()) Text(meta, fontFamily = MonoFont, fontSize = 11.sp, color = MutedInk)
                                if (profile.type.isNotBlank()) Text(profile.type, fontFamily = SansFont, fontSize = 13.sp, color = atmo.accent, modifier = Modifier.padding(top = 3.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            MinimalLinkTag(if (isOnShelf) "ON SHELF ✓" else "+ SHELF", if (isOnShelf) ParchmentInk else atmo.accent) { onShelfAction(profile) }
                        }

                        if (linkedBiome != null) {
                            Text("REALM: ${linkedBiome.name.uppercase()} →", fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.2.sp, color = linkedBiome.mood.accent,
                                modifier = Modifier.padding(top = 10.dp).clickable { onSelectBiome(linkedBiome) })
                        }

                        if (profile.bio.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(profile.bio, fontFamily = SansFont, fontSize = 14.sp, lineHeight = 21.sp, color = ParchmentInk.copy(alpha = 0.88f),
                                maxLines = if (bioExpanded) Int.MAX_VALUE else 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.clickable { bioExpanded = !bioExpanded })
                            Text(if (bioExpanded) "COLLAPSE NOTES" else "READ FULL NOTES", fontFamily = MonoFont, fontSize = 10.sp, color = atmo.accent,
                                modifier = Modifier.padding(top = 6.dp).clickable { bioExpanded = !bioExpanded })
                        }

                        Spacer(Modifier.height(16.dp))
                        val encDsaYt = URLEncoder.encode("\"${profile.name}\" \"The Dungeon Synth Archives\" OR \"dungeon synth\"", "UTF-8")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MinimalLinkTag("BANDCAMP ↗", atmo.accent) { onOpenUrl(DungeonAtlas.bandcampTargetUrl(profile.name, profile.curated, profile.verifiedBandcampUrl)) }
                            MinimalLinkTag("YT ARCHIVES ↗", atmo.accent) { onOpenYouTube("https://www.youtube.com/results?search_query=$encDsaYt") }
                            MinimalLinkTag("DS WIKI ↗", MutedInk) { onOpenUrl(DungeonAtlas.dsWikiSearchUrl(profile.name)) }
                            MinimalLinkTag("CODEX ↗", MutedInk) { onOpenUrl(DungeonAtlas.dungeonCodexArtistUrl(profile.name, profile.curated)) }
                            MinimalLinkTag("DS ARCHIVES ↗", MutedInk) { onOpenUrl(DungeonAtlas.dsArchivesSearchUrl(profile.name)) }
                            if (profile.curated?.onMetalArchives == true || profile.tags.any { it.contains("metal", true) }) {
                                MinimalLinkTag("METALLUM →", atmo.accent) { onOpenMetallum(profile.name) }
                            }
                        }
                    }
                    HorizontalDivider(color = Hairline)
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            DetailSubTab.entries.forEach { tab ->
                                val sel = subTab == tab
                                val count = when (tab) { DetailSubTab.TAPES -> profile.releases.size; DetailSubTab.NEIGHBORS -> profile.relatedArtists.size; DetailSubTab.SOURCES -> profile.externalLinks.size + DungeonAtlas.Portals.size }
                                Column(modifier = Modifier.clickable { subTab = tab }) {
                                    Text("${tab.label} ($count)", fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, color = if (sel) atmo.accent else MutedInk)
                                    Spacer(Modifier.height(4.dp))
                                    Box(modifier = Modifier.width(24.dp).height(1.5.dp).background(if (sel) atmo.accent else Color.Transparent))
                                }
                            }
                        }
                        if (subTab == DetailSubTab.TAPES && profile.releases.isNotEmpty()) {
                            Text(if (isGridMode) "LIST" else "GRID", fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.2.sp, color = atmo.accent, modifier = Modifier.clickable(onClick = onToggleGridMode).padding(start = 8.dp))
                        }
                    }
                    HorizontalDivider(color = Hairline)
                }

                when (subTab) {
                    DetailSubTab.TAPES -> {
                        if (profile.releases.isEmpty()) {
                            item { Text(profile.fallbackNote ?: "No releases indexed yet.", fontFamily = SansFont, fontSize = 13.sp, color = MutedInk, modifier = Modifier.padding(20.dp)) }
                        } else if (isGridMode) {
                            item {
                                Text("SOURCE: ${profile.discographySource.uppercase()}", fontFamily = MonoFont, fontSize = 9.sp, letterSpacing = 1.4.sp, color = FaintInk, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp))
                            }
                            items(profile.releases.chunked(2)) { pair ->
                                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    pair.forEach { rg ->
                                        Column(modifier = Modifier.weight(1f).clickable { onSelectAlbum(profile.name, rg) }) {
                                            AsyncCoverImage(rg.resolvedCoverUrl.orEmpty(), rg.year.ifBlank { "♪" }, atmo, modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(3.dp)))
                                            Spacer(Modifier.height(6.dp))
                                            Text(rg.title, fontFamily = SerifFont, fontSize = 16.sp, color = ParchmentInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(listOf(rg.year, rg.categoryLabel).filter { it.isNotBlank() }.joinToString(" · "), fontFamily = MonoFont, fontSize = 9.sp, color = MutedInk)
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        } else {
                            items(profile.releases, key = { it.id }) { rg ->
                                Row(modifier = Modifier.fillMaxWidth().clickable { onSelectAlbum(profile.name, rg) }.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    AsyncCoverImage(rg.resolvedCoverUrl.orEmpty(), rg.year.ifBlank { "♪" }, atmo, modifier = Modifier.size(52.dp).clip(RoundedCornerShape(2.dp)))
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rg.title, fontFamily = SerifFont, fontSize = 18.sp, color = ParchmentInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(listOf(rg.year, rg.categoryLabel, rg.source).filter { it.isNotBlank() }.joinToString(" · "), fontFamily = MonoFont, fontSize = 10.sp, color = MutedInk)
                                    }
                                    Text("TRACKS →", fontFamily = MonoFont, fontSize = 10.sp, color = FaintInk)
                                }
                                HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
                            }
                        }
                    }

                    DetailSubTab.NEIGHBORS -> {
                        items(profile.relatedArtists, key = { it.name }) { rel ->
                            Row(modifier = Modifier.fillMaxWidth().clickable { onSelectRelated(rel) }.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rel.name, fontFamily = SerifFont, fontSize = 20.sp, color = ParchmentInk)
                                    val sub = listOf(rel.role, rel.years).filter { it.isNotBlank() }.joinToString(" · ")
                                    if (sub.isNotBlank()) Text(sub, fontFamily = MonoFont, fontSize = 10.sp, color = MutedInk)
                                }
                                Text("DESCEND →", fontFamily = MonoFont, fontSize = 10.sp, color = atmo.accent)
                            }
                            HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
                        }
                    }

                    DetailSubTab.SOURCES -> {
                        items(profile.externalLinks, key = { it.url }) { link ->
                            Row(modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(link.url) }.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(link.label, fontFamily = SerifFont, fontSize = 18.sp, color = ParchmentInk)
                                    Text(link.url, fontFamily = MonoFont, fontSize = 10.sp, color = MutedInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text("OPEN ↗", fontFamily = MonoFont, fontSize = 10.sp, color = atmo.accent)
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
    atmo: AtmospherePalette, tapes: List<ShelfTape>,
    selectedStatus: TapeStatus?, onStatusChange: (TapeStatus?) -> Unit,
    selectedBiomeId: String?, onBiomeChange: (String?) -> Unit,
    onCycleStatus: (ShelfTape) -> Unit, onEdit: (ShelfTape) -> Unit, onDelete: (ShelfTape) -> Unit,
    onInspectArtist: (String) -> Unit, onAddManual: () -> Unit, onOpenBackup: () -> Unit,
    onOpenUrl: (String) -> Unit, onOpenYouTube: (String) -> Unit
) {
    val filtered = remember(tapes, selectedStatus, selectedBiomeId) {
        tapes.filter { (selectedStatus == null || it.status == selectedStatus) && (selectedBiomeId == null || it.biomeId == selectedBiomeId) }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 18.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("LATE-NIGHT LISTENING QUEUE", fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.8.sp, color = atmo.accent)
                Text("Tape Shelf", fontFamily = SerifFont, fontSize = 32.sp, fontWeight = FontWeight.Medium, color = ParchmentInk)
            }
            Text("KEYS / BACKUP", fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.1.sp, color = MutedInk, modifier = Modifier.clickable(onClick = onOpenBackup).padding(horizontal = 10.dp, vertical = 8.dp))
            IconButton(onClick = onAddManual) { Icon(Icons.Default.Add, contentDescription = "Add", tint = atmo.accent) }
        }
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf("UNPLAYED" to TapeStatus.UNPLAYED, "SPINNING" to TapeStatus.SPINNING, "GRIMOIRE" to TapeStatus.GRIMOIRE, "ALL" to null).forEach { (label, st) ->
                val count = if (st == null) tapes.size else tapes.count { it.status == st }
                Text("$label ($count)", fontFamily = MonoFont, fontSize = 11.sp, fontWeight = if (selectedStatus == st) FontWeight.SemiBold else FontWeight.Normal, color = if (selectedStatus == st) atmo.accent else MutedInk, modifier = Modifier.clickable { onStatusChange(st) })
            }
        }
        HorizontalDivider(color = Hairline)
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp)) {
            items(filtered, key = { it.id }) { tape ->
                val biome = DungeonAtlas.biomeById(tape.biomeId)
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(modifier = Modifier.padding(top = 4.dp).width(3.dp).height(34.dp).background(biome.mood.accent))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tape.artist, fontFamily = SerifFont, fontSize = 21.sp, color = ParchmentInk, modifier = Modifier.clickable { onInspectArtist(tape.artist) })
                            if (tape.title.isNotBlank()) Text(tape.title, fontFamily = SansFont, fontSize = 13.sp, color = biome.mood.accent)
                            Text(biome.name.uppercase(), fontFamily = MonoFont, fontSize = 10.sp, color = MutedInk)
                        }
                        MinimalLinkTag(tape.status.label.uppercase(), biome.mood.accent) { onCycleStatus(tape) }
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(start = 15.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val enc = URLEncoder.encode("${tape.artist} ${tape.title}".trim(), "UTF-8")
                        Text("BANDCAMP ↗", fontFamily = MonoFont, fontSize = 10.sp, color = MutedInk, modifier = Modifier.clickable { onOpenUrl("https://bandcamp.com/search?q=$enc") })
                        Text("YT ↗", fontFamily = MonoFont, fontSize = 10.sp, color = MutedInk, modifier = Modifier.clickable { onOpenYouTube("https://www.youtube.com/results?search_query=$enc+dungeon+synth") })
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { onEdit(tape) }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.Edit, contentDescription = "Edit", tint = FaintInk, modifier = Modifier.size(15.dp)) }
                        IconButton(onClick = { onDelete(tape) }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.Delete, contentDescription = "Delete", tint = FaintInk, modifier = Modifier.size(15.dp)) }
                    }
                }
                HorizontalDivider(color = Hairline, modifier = Modifier.padding(horizontal = 20.dp))
            }
        }
    }
}

@Composable
private fun LinerNotesTopBar(eyebrow: String, stack: List<DescentNode>, atmo: AtmospherePalette, onBack: () -> Unit, onJumpStack: (Int) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ParchmentInk) }
            Text(eyebrow, fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.6.sp, color = atmo.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (stack.size > 1) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 10.dp)) {
                stack.forEachIndexed { idx, n ->
                    if (idx > 0) Text(" / ", fontFamily = MonoFont, fontSize = 10.sp, color = FaintInk)
                    Text(n.label, fontFamily = MonoFont, fontSize = 11.sp, color = if (idx == stack.lastIndex) atmo.accent else MutedInk, modifier = Modifier.clickable(enabled = idx != stack.lastIndex) { onJumpStack(idx) })
                }
            }
        }
        HorizontalDivider(color = Hairline)
    }
}

@Composable
private fun SectionEyebrow(left: String, right: String, accent: Color) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(left, fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.8.sp, color = accent, modifier = Modifier.weight(1f))
        Text(right, fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.2.sp, color = FaintInk)
    }
}

@Composable
private fun MinimalLinkTag(text: String, accent: Color, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent, shape = RoundedCornerShape(3.dp), border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))) {
        Text(text, fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.sp, color = accent, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
    }
}

@Composable
private fun AsyncCoverImage(
    url: String, placeholderLabel: String, atmo: AtmospherePalette,
    onAtmosphereExtracted: ((AtmospherePalette) -> Unit)? = null,
    contentScale: ContentScale = ContentScale.Crop,
    modifier: Modifier = Modifier
) {
    var art by remember(url) { mutableStateOf<ArtWithPalette?>(null) }
    LaunchedEffect(url) {
        if (url.isNotBlank()) {
            val loaded = DungeonNetwork.loadArtWithPalette(url)
            art = loaded
            if (loaded != null && onAtmosphereExtracted != null) onAtmosphereExtracted(loaded.atmosphere)
        }
    }
    Box(modifier = modifier.background(atmo.surface), contentAlignment = Alignment.Center) {
        val loaded = art
        if (loaded != null) Image(bitmap = loaded.bitmap, contentDescription = null, contentScale = contentScale, modifier = Modifier.fillMaxSize())
        else if (placeholderLabel.isNotBlank()) Text(placeholderLabel, fontFamily = SerifFont, fontSize = 16.sp, color = FaintInk)
    }
}

@Composable
private fun ArchiveTapeSheetContent(
    tape: ArchiveTape, atmo: AtmospherePalette, isOnShelf: Boolean,
    onSampledAtmosphere: (AtmospherePalette) -> Unit,
    onPlayInApp: () -> Unit, onZoomArt: () -> Unit, onDescendArtist: () -> Unit, onSaveToShelf: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 8.dp)) {
        AsyncCoverImage(tape.thumbnailUrl, tape.artist.take(2).uppercase(), atmo, onSampledAtmosphere, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(3.dp)).clickable(onClick = onZoomArt))
        Spacer(Modifier.height(14.dp))
        Text("THE DUNGEON SYNTH ARCHIVES · ${tape.publishedDate}", fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.4.sp, color = atmo.accent)
        Text(tape.artist, fontFamily = SerifFont, fontSize = 26.sp, color = ParchmentInk)
        if (tape.albumTitle.isNotBlank()) Text(tape.albumTitle, fontFamily = SansFont, fontSize = 14.sp, color = MutedInk)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MinimalLinkTag("▶ PLAY IN APP", atmo.accent, onPlayInApp)
            MinimalLinkTag("DESCEND →", ParchmentInk, onDescendArtist)
            MinimalLinkTag(if (isOnShelf) "ON SHELF ✓" else "+ SHELF", if (isOnShelf) ParchmentInk else atmo.accent, onSaveToShelf)
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun TracklistSheetContent(
    artistName: String, releaseGroup: ReleaseGroupItem, atmo: AtmospherePalette, isOnShelf: Boolean,
    onSampledAtmosphere: (AtmospherePalette) -> Unit, onZoomArt: (String) -> Unit,
    onSaveAlbum: () -> Unit, onOpenBandcamp: () -> Unit, onOpenYouTube: () -> Unit
) {
    var tracklist by remember(releaseGroup.id) { mutableStateOf<AlbumTracklist?>(null) }
    var isLoading by remember(releaseGroup.id) { mutableStateOf(true) }
    LaunchedEffect(releaseGroup.id) {
        isLoading = true
        tracklist = try { DungeonNetwork.fetchTracklist(releaseGroup.id) } catch (_: Exception) { null }
        isLoading = false
    }
    val coverUrl = releaseGroup.resolvedCoverUrl.orEmpty()
    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 22.dp, vertical = 8.dp)) {
        if (coverUrl.isNotBlank()) {
            AsyncCoverImage(coverUrl, releaseGroup.year.ifBlank { "♪" }, atmo, onSampledAtmosphere, modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(4.dp)).clickable { onZoomArt(coverUrl) })
            Spacer(Modifier.height(14.dp))
        }
        Text(releaseGroup.title, fontFamily = SerifFont, fontSize = 24.sp, color = ParchmentInk)
        Text("$artistName · ${releaseGroup.year.ifBlank { releaseGroup.categoryLabel }} · ${releaseGroup.source}", fontFamily = MonoFont, fontSize = 10.sp, color = atmo.accent)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MinimalLinkTag(if (isOnShelf) "ON SHELF ✓" else "+ SHELF", if (isOnShelf) ParchmentInk else atmo.accent, onSaveAlbum)
            MinimalLinkTag("BANDCAMP ↗", MutedInk, onOpenBandcamp)
            MinimalLinkTag("YT TAPE ↗", MutedInk, onOpenYouTube)
        }
        Spacer(Modifier.height(14.dp)); HorizontalDivider(color = Hairline); Spacer(Modifier.height(10.dp))
        if (isLoading) Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = atmo.accent, strokeWidth = 1.5.dp, modifier = Modifier.size(22.dp)) }
        else tracklist?.tracks?.forEach { tr ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr.number.padStart(2, '0'), fontFamily = MonoFont, fontSize = 11.sp, color = FaintInk, modifier = Modifier.width(30.dp))
                Text(tr.title, fontFamily = SansFont, fontSize = 13.sp, color = ParchmentInk, modifier = Modifier.weight(1f))
                if (tr.duration.isNotBlank()) Text(tr.duration, fontFamily = MonoFont, fontSize = 11.sp, color = MutedInk)
            }
            HorizontalDivider(color = Hairline)
        }
        Spacer(Modifier.height(20.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TapeEditorSheetContent(draft: TapeDraft, atmo: AtmospherePalette, onSave: (ShelfTape) -> Unit, onCancel: () -> Unit) {
    var artist by remember(draft) { mutableStateOf(draft.artist) }
    var title by remember(draft) { mutableStateOf(draft.title) }
    var biomeId by remember(draft) { mutableStateOf(draft.biomeId) }
    var note by remember(draft) { mutableStateOf(draft.note) }
    var sourceUrl by remember(draft) { mutableStateOf(draft.sourceUrl) }
    var status by remember(draft) { mutableStateOf(draft.existing?.status ?: TapeStatus.UNPLAYED) }

    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 22.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (draft.existing == null) "File Tape on Shelf" else "Edit Tape Entry", fontFamily = SerifFont, fontSize = 26.sp, color = ParchmentInk)
        EditorialField("ARTIST / PROJECT", artist, { artist = it }, "e.g. Wallachian Cobwebs", atmo.accent)
        EditorialField("TAPE / ALBUM (OPTIONAL)", title, { title = it }, "e.g. Night of the Vampyre", atmo.accent)
        EditorialField("LINER NOTE", note, { note = it }, "Found via...", atmo.accent)
        EditorialField("LINK (OPTIONAL)", sourceUrl, { sourceUrl = it }, "https://...", atmo.accent)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DungeonAtlas.Biomes.forEach { b -> MinimalLinkTag(b.code.substringAfter("· ").trim(), if (biomeId == b.id) b.mood.accent else FaintInk) { biomeId = b.id } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TapeStatus.entries.forEach { st -> MinimalLinkTag(st.label.uppercase(), if (status == st) atmo.accent else FaintInk) { status = st } }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.End) {
            Text("CANCEL", fontFamily = MonoFont, fontSize = 11.sp, color = MutedInk, modifier = Modifier.clickable(onClick = onCancel).padding(horizontal = 14.dp, vertical = 10.dp))
            MinimalLinkTag("SAVE TAPE", if (artist.isNotBlank()) atmo.accent else FaintInk) {
                if (artist.isNotBlank()) onSave(ShelfTape(draft.existing?.id ?: UUID.randomUUID().toString(), artist.trim(), title.trim(), biomeId, note.trim(), sourceUrl.trim(), status, draft.existing?.addedAt ?: System.currentTimeMillis()))
            }
        }
    }
}

@Composable
private fun EditorialField(label: String, value: String, onValueChange: (String) -> Unit, placeholder: String, accent: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontFamily = MonoFont, fontSize = 10.sp, letterSpacing = 1.4.sp, color = MutedInk)
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            if (value.isEmpty()) Text(placeholder, fontFamily = SansFont, fontSize = 14.sp, color = FaintInk)
            BasicTextField(value = value, onValueChange = onValueChange, singleLine = true, cursorBrush = SolidColor(accent), textStyle = TextStyle(fontFamily = SansFont, fontSize = 15.sp, color = ParchmentInk), modifier = Modifier.fillMaxWidth())
        }
        HorizontalDivider(color = if (value.isNotEmpty()) accent.copy(alpha = 0.5f) else Hairline)
    }
}

@Composable
private fun BackupAndSettingsSheetContent(tapes: List<ShelfTape>, atmo: AtmospherePalette, onImport: (List<ShelfTape>) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    var lfmKey by remember { mutableStateOf(AppPrefs.getLastFmKey(context)) }
    var dcTok by remember { mutableStateOf(AppPrefs.getDiscogsToken(context)) }

    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 22.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Keys & Shelf Backup", fontFamily = SerifFont, fontSize = 24.sp, color = ParchmentInk)
        Text("Optional keys stay only on your device. Leave blank to keep zero-key mode.", fontFamily = SansFont, fontSize = 12.sp, color = MutedInk)
        EditorialField("LAST.FM API KEY (OPTIONAL)", lfmKey, { lfmKey = it }, "Unlocks similar artists + digital albums", atmo.accent)
        EditorialField("DISCOGS PERSONAL TOKEN (OPTIONAL)", dcTok, { dcTok = it }, "Raises rate limit to 60/min", atmo.accent)
        MinimalLinkTag("SAVE KEYS", atmo.accent) {
            AppPrefs.setLastFmKey(context, lfmKey); AppPrefs.setDiscogsToken(context, dcTok)
            DungeonNetwork.lastFmApiKey = lfmKey.trim(); DungeonNetwork.discogsToken = dcTok.trim()
            DungeonNetwork.clearProfileCache()
            Toast.makeText(context, "Keys updated", Toast.LENGTH_SHORT).show()
        }
        HorizontalDivider(color = Hairline)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MinimalLinkTag("COPY JSON (${tapes.size})", atmo.accent) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("DungeonDescentBackup", TapeShelfStore.toJson(tapes)))
                Toast.makeText(context, "Copied ${tapes.size} tapes", Toast.LENGTH_SHORT).show()
                onClose()
            }
            MinimalLinkTag("IMPORT CLIPBOARD", ParchmentInk) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val text = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                try { onImport(TapeShelfStore.parseJson(text)) }
                catch (_: Exception) { Toast.makeText(context, "Clipboard has no valid JSON", Toast.LENGTH_SHORT).show() }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

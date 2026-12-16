package com.dungeondescent

import androidx.compose.ui.graphics.Color

data class AtmospherePalette(
    val canvas: Color,
    val surface: Color,
    val accent: Color,
    val label: String
)

data class RealmBiome(
    val id: String,
    val code: String,
    val name: String,
    val subtitle: String,
    val lore: String,
    val bandcampTags: List<String>,
    val youtubeQuery: String,
    val anchorArtists: List<String>,
    val anchorLabels: List<String>,
    val mood: AtmospherePalette
)

data class CuratedArtist(
    val name: String,
    val country: String,
    val activeYears: String,
    val biomeId: String,
    val styleLine: String,
    val lore: String,
    val essentialTapes: List<String>,
    val labels: List<String>,
    val sonicNeighbors: List<String>,
    val bandcampSlug: String? = null,
    val onMetalArchives: Boolean = false
)

data class TapeLabel(
    val name: String,
    val location: String,
    val specialty: String,
    val bandcampUrl: String,
    val webUrl: String? = null
)

data class ArchivePortal(
    val shortName: String,
    val fullName: String,
    val description: String,
    val homeUrl: String
)

object DungeonAtlas {

    val DefaultAtmosphere = AtmospherePalette(
        canvas = Color(0xFF0C0D0F),
        surface = Color(0xFF14161A),
        accent = Color(0xFFC8A97E),
        label = "Obsidian Parchment"
    )

    val Biomes: List<RealmBiome> = listOf(
        RealmBiome(
            id = "bog",
            code = "I · BOG",
            name = "Bog & Swamp Synth",
            subtitle = "Peat fog, damp reeds, moss-choked ruins",
            lore = "Slow, murky synth textures rooted in marshes, fens, and amphibian folklore. Expect hazy tape saturation, lo-fi choral pads, and unhurried damp atmosphere rather than heroic fanfare.",
            bandcampTags = listOf("bog-synth", "swamp-synth", "frog-synth"),
            youtubeQuery = "\"bog synth\" OR \"swamp synth\" full album dungeon synth",
            anchorArtists = listOf("Fen Walker", "Tales Under the Oak", "Bryophyta"),
            anchorLabels = listOf("Out of Season", "Dungeons Deep Records"),
            mood = AtmospherePalette(
                canvas = Color(0xFF0D110E),
                surface = Color(0xFF151C17),
                accent = Color(0xFF9FB68B),
                label = "Peat & Moss"
            )
        ),
        RealmBiome(
            id = "water",
            code = "II · SEA",
            name = "Water & Maritime Synth",
            subtitle = "Salt mist, sunken keeps, abyssal tides",
            lore = "Coastal isolation and pelagic dread translated into shimmering arpeggios, creaking drones, and cavernous reverb. Bridges misty island folklore and submerged dark ambient.",
            bandcampTags = listOf("water-synth", "sea-synth", "ocean-synth"),
            youtubeQuery = "\"sea synth\" OR \"water synth\" OR \"ocean synth\" full album",
            anchorArtists = listOf("Serpent's Isle", "Ur Pale"),
            anchorLabels = listOf("Gondolin Records", "Out of Season"),
            mood = AtmospherePalette(
                canvas = Color(0xFF0B1014),
                surface = Color(0xFF121A21),
                accent = Color(0xFF7FAEC2),
                label = "Abyssal Slate"
            )
        ),
        RealmBiome(
            id = "winter",
            code = "III · FROST",
            name = "Winter Synth",
            subtitle = "Sub-zero wind, starlit snowfields, nocturnal solitude",
            lore = "Crystalline bell leads, howling wind beds, and bleak minimal arrangements evoking endless boreal night. Close cousin to atmospheric black metal intros, stripped of guitars.",
            bandcampTags = listOf("winter-synth", "snow-synth", "ice-synth"),
            youtubeQuery = "\"winter synth\" full album \"The Dungeon Synth Archives\"",
            anchorArtists = listOf("Til Det Bergens Skyggene", "Aindulmedir", "Dämmerung", "Yearner"),
            anchorLabels = listOf("Out of Season", "Gondolin Records"),
            mood = AtmospherePalette(
                canvas = Color(0xFF0D1016),
                surface = Color(0xFF151B24),
                accent = Color(0xFFA7BED9),
                label = "Boreal Frost"
            )
        ),
        RealmBiome(
            id = "vampyric",
            code = "IV · CRYPT",
            name = "Vampyric & Nocturnal",
            subtitle = "Candlelit pipe organs, cobwebbed towers, raw hiss",
            lore = "Raw cassette hiss, baroque harpsichord motifs, and austere cathedral organs. Haunted, aristocratic, and deliberately unpolished—the sound of midnight staircases and forgotten castles.",
            bandcampTags = listOf("vampyric", "vampiric-dungeon-synth", "castle-synth"),
            youtubeQuery = "\"vampyric\" dungeon synth full album",
            anchorArtists = listOf("Wallachian Cobwebs", "Tomb Wizard", "Old Sorcery"),
            anchorLabels = listOf("Gondolin Records", "Out of Season"),
            mood = AtmospherePalette(
                canvas = Color(0xFF130C0E),
                surface = Color(0xFF1E1316),
                accent = Color(0xFFC97B84),
                label = "Tarnished Oxblood"
            )
        ),
        RealmBiome(
            id = "fantasy",
            code = "V · LORE",
            name = "Misty & High Fantasy",
            subtitle = "Tolkienian mists, lute melodies, tabletop modules",
            lore = "Storybook world-building steeped in 1980s paper RPGs, medieval folk harmonies, and melancholic acoustic-synth interplay. Warm yet wistful, built for long nocturnal journeys.",
            bandcampTags = listOf("fantasy-synth", "medieval-ambient", "dungeon-synth"),
            youtubeQuery = "\"fantasy synth\" OR \"medieval ambient\" dungeon synth full album",
            anchorArtists = listOf("Fogweaver", "Fief", "Erang"),
            anchorLabels = listOf("Out of Season", "Dungeons Deep Records"),
            mood = AtmospherePalette(
                canvas = Color(0xFF110F0C),
                surface = Color(0xFF1A1713),
                accent = Color(0xFFD1B384),
                label = "Weathered Parchment"
            )
        ),
        RealmBiome(
            id = "oldschool",
            code = "VI · 1990s",
            name = "Old-School 90s Dungeon",
            subtitle = "Black-metal roots, austere keyboards, cassette demos",
            lore = "The foundational 1993–1999 lineage born from black metal side projects. Stark Roland and Yamaha patches, hypnotic repetition, and raw demo-tape aura.",
            bandcampTags = listOf("old-school-dungeon-synth", "dark-dungeon-synth"),
            youtubeQuery = "\"old-school dungeon synth\" full album \"The Dungeon Synth Archives\"",
            anchorArtists = listOf("Mortiis", "Depressive Silence", "Wongraven", "Secret Stairways"),
            anchorLabels = listOf("Out of Season", "Gondolin Records"),
            mood = AtmospherePalette(
                canvas = Color(0xFF0E0E10),
                surface = Color(0xFF17171B),
                accent = Color(0xFFB8B3A6),
                label = "Stone & Ash"
            )
        ),
        RealmBiome(
            id = "cosmic",
            code = "VII · VOID",
            name = "Cosmic & Lovecraftian",
            subtitle = "Cyclopean ruins, astral drift, forbidden astronomy",
            lore = "Where dungeon synth meets Berlin-school sequencers and cosmic horror. Analog drift, subterranean bass swells, and eldritch tension suited for late-night weird fiction.",
            bandcampTags = listOf("cosmic-synth", "lovecraftian-dungeon-synth", "space-synth"),
            youtubeQuery = "\"cosmic\" OR \"lovecraftian\" dungeon synth full album",
            anchorArtists = listOf("Varkâna", "Neptune Towers", "Arboglith"),
            anchorLabels = listOf("Out of Season", "Heimat der Katastrophe"),
            mood = AtmospherePalette(
                canvas = Color(0xFF0D0C14),
                surface = Color(0xFF161423),
                accent = Color(0xFFA799CC),
                label = "Astral Indigo"
            )
        ),
        RealmBiome(
            id = "darkambient",
            code = "VIII · ABYSS",
            name = "Dark Ambient & Catacomb",
            subtitle = "Subterranean drones, ritual percussion, zero melody",
            lore = "Minimalist, oppressive soundscapes prioritizing dread and physical space over melodic themes. Bridges classic Cold Meat Industry / Cryo Chamber lineage with dungeon noise.",
            bandcampTags = listOf("dungeon-noise", "dark-ambient", "black-ambient"),
            youtubeQuery = "\"dark ambient\" \"dungeon synth\" full album",
            anchorArtists = listOf("Aghast", "Atrium Carceri", "Desiderii Marginis", "Raison d'être"),
            anchorLabels = listOf("Heimat der Katastrophe", "Out of Season"),
            mood = AtmospherePalette(
                canvas = Color(0xFF0B0B0C),
                surface = Color(0xFF141315),
                accent = Color(0xFFA69888),
                label = "Catacomb Iron"
            )
        ),
        RealmBiome(
            id = "forest",
            code = "IX · WOODS",
            name = "Forest & Herbalist",
            subtitle = "Pine canopies, woodland shrines, Nordic folklore",
            lore = "Earthy, serene, and faintly melancholic synth tapestries steeped in Scandinavian wilderness, ancient oaks, and pastoral folklore.",
            bandcampTags = listOf("forest-synth", "nature-synth", "woodland-synth"),
            youtubeQuery = "\"forest synth\" OR \"nature synth\" dungeon synth full album",
            anchorArtists = listOf("Örnatorpet", "Vindkaldr", "Elffor"),
            anchorLabels = listOf("Gondolin Records", "Dungeons Deep Records"),
            mood = AtmospherePalette(
                canvas = Color(0xFF0C110F),
                surface = Color(0xFF131C18),
                accent = Color(0xFF8AB39C),
                label = "Deep Pine"
            )
        ),
        RealmBiome(
            id = "comfy",
            code = "X · HEARTH",
            name = "Comfy & Tavern Synth",
            subtitle = "Warm hearthlight, cozy villages, whimsical quests",
            lore = "The gentle counterweight to bleak crypts—intimate, nostalgic, and storybook-warm, spanning hearthside tavern synth, woodland miniatures, and playful dino synth.",
            bandcampTags = listOf("comfy-synth", "tavern-synth", "dino-synth"),
            youtubeQuery = "\"comfy synth\" OR \"dino synth\" full album",
            anchorArtists = listOf("Smaragd", "Synthosaurus", "Woodland Calm"),
            anchorLabels = listOf("Heimat der Katastrophe", "Dungeons Deep Records"),
            mood = AtmospherePalette(
                canvas = Color(0xFF130F0C),
                surface = Color(0xFF1E1712),
                accent = Color(0xFFD9A773),
                label = "Hearth Amber"
            )
        )
    )

    val Artists: List<CuratedArtist> = listOf(
        CuratedArtist(
            name = "Wallachian Cobwebs",
            country = "United States",
            activeYears = "2020 – present",
            biomeId = "vampyric",
            styleLine = "Raw Vampyric Castle Synth · Nocturnal Organ",
            lore = "Dust-choked pipe organs, eerie harpsichord themes, and raw tape hiss conjuring abandoned Carpathian towers. Ideal gateway into nocturnal, gothic dungeon synth.",
            essentialTapes = listOf("Night of the Vampyre", "Vampyric Tales from the Crypt"),
            labels = listOf("Out of Season", "Gondolin Records"),
            sonicNeighbors = listOf("Tomb Wizard", "Old Sorcery", "Depressive Silence", "Aindulmedir"),
            onMetalArchives = false
        ),
        CuratedArtist(
            name = "Aindulmedir",
            country = "Sweden",
            activeYears = "2018 – present",
            biomeId = "winter",
            styleLine = "Winter Synth · Melancholic Nocturnal Ambient",
            lore = "Shimmering frostbitten bell patterns and meditative synth passages built for sub-zero nights. Balances stark winter desolation with hypnotic emotional warmth.",
            essentialTapes = listOf("The Lunar Lexicon", "Star Lore"),
            labels = listOf("Out of Season", "Gondolin Records"),
            sonicNeighbors = listOf("Til Det Bergens Skyggene", "Wallachian Cobwebs", "Fogweaver", "Dämmerung"),
            onMetalArchives = false
        ),
        CuratedArtist(
            name = "Til Det Bergens Skyggene",
            country = "Norway",
            activeYears = "2010 – present",
            biomeId = "winter",
            styleLine = "Bleak Winter Synth · Mountain Folklore",
            lore = "Bleak, windswept Norwegian winter synth shaped by stark harmonies and vast mountain isolation. A pillar of the frostbitten atmospheric wing.",
            essentialTapes = listOf("Renovatio", "Skoglandskap"),
            labels = listOf("Out of Season"),
            sonicNeighbors = listOf("Aindulmedir", "Wongraven", "Depressive Silence", "Vindkaldr"),
            onMetalArchives = true
        ),
        CuratedArtist(
            name = "Fogweaver",
            country = "United States",
            activeYears = "2019 – present",
            biomeId = "fantasy",
            styleLine = "Misty Fantasy Synth · Earthsea-Inspired",
            lore = "Hazy, dreamlike fantasy synth deeply inspired by Ursula K. Le Guin's Earthsea. Soft analog haze, salt-wind chords, and quietly spellbinding melodies.",
            essentialTapes = listOf("Vedurnan", "Spellwind", "Magelight"),
            labels = listOf("Out of Season", "Dungeons Deep Records"),
            sonicNeighbors = listOf("Fief", "Serpent's Isle", "Aindulmedir", "Fen Walker"),
            onMetalArchives = false
        ),
        CuratedArtist(
            name = "Serpent's Isle",
            country = "International",
            activeYears = "2020 – present",
            biomeId = "water",
            styleLine = "Sea & Maritime Synth · Coastal Lore",
            lore = "Mist-shrouded maritime dungeon synth tracing forgotten archipelagos, lantern-lit harbors, and deep ocean currents.",
            essentialTapes = listOf("Tales from the Foggy Coast", "Sunken Keeps"),
            labels = listOf("Gondolin Records", "Out of Season"),
            sonicNeighbors = listOf("Ur Pale", "Fogweaver", "Fen Walker", "Varkâna"),
            onMetalArchives = false
        ),
        CuratedArtist(
            name = "Fen Walker",
            country = "United States",
            activeYears = "2019 – present",
            biomeId = "bog",
            styleLine = "Bog & Swamp Synth · Damp Atmospheric",
            lore = "Slow-breathing marshland synth steeped in peat smoke, moss, and twilight reeds. Tactile, earthy, and quietly eerie.",
            essentialTapes = listOf("Damp Earth & Distant Lanterns", "Fenlands"),
            labels = listOf("Dungeons Deep Records", "Out of Season"),
            sonicNeighbors = listOf("Tales Under the Oak", "Bryophyta", "Serpent's Isle", "Fogweaver"),
            onMetalArchives = false
        ),
        CuratedArtist(
            name = "Tomb Wizard",
            country = "United States",
            activeYears = "2020 – present",
            biomeId = "vampyric",
            styleLine = "Crypt & Vampyric Synth · Raw Tape",
            lore = "Claustrophobic dungeon synth dripping with crypt dampness, dusty organ riffs, and gnarled dark-fantasy storytelling.",
            essentialTapes = listOf("Crypt of the Ancient Sovereign", "Nocturnal Incantations"),
            labels = listOf("Out of Season", "Gondolin Records"),
            sonicNeighbors = listOf("Wallachian Cobwebs", "Old Sorcery", "Secret Stairways", "Varkâna"),
            onMetalArchives = false
        ),
        CuratedArtist(
            name = "Varkâna",
            country = "International",
            activeYears = "2020 – present",
            biomeId = "cosmic",
            styleLine = "Lovecraftian & Cosmic Dungeon Synth",
            lore = "Unearthly nocturnal synth fusing ancient dungeon dread with eldritch, non-Euclidean atmosphere—built for the final hour of a late-night listening arc.",
            essentialTapes = listOf("Visions of the Cyclopean Deep"),
            labels = listOf("Out of Season", "Heimat der Katastrophe"),
            sonicNeighbors = listOf("Neptune Towers", "Aghast", "Tomb Wizard", "Serpent's Isle"),
            onMetalArchives = false
        ),
        CuratedArtist(
            name = "Mortiis",
            country = "Norway",
            activeYears = "1993 – present",
            biomeId = "oldschool",
            styleLine = "Era I Dark Dungeon Music · Foundational",
            lore = "The foundational blueprint of dungeon synth—long-form, hypnotic Era I synth epics built from austere 90s keyboards and mythic world-building.",
            essentialTapes = listOf("Ånden som gjorde opprør (1994)", "Født til å herske (1993)", "Keiser av en dimensjon ukjent (1995)"),
            labels = listOf("Out of Season"),
            sonicNeighbors = listOf("Wongraven", "Depressive Silence", "Secret Stairways", "Old Sorcery"),
            onMetalArchives = true
        ),
        CuratedArtist(
            name = "Depressive Silence",
            country = "Germany",
            activeYears = "1995 – 1996",
            biomeId = "oldschool",
            styleLine = "Old-School 90s Dungeon Synth · Black Ambient",
            lore = "One of the most revered artifacts of 1990s dungeon synth—bleak medieval choirs, icy strings, and haunting simplicity.",
            essentialTapes = listOf("Depressive Silence II (1996)", "Mourning (1996)"),
            labels = listOf("Out of Season"),
            sonicNeighbors = listOf("Mortiis", "Secret Stairways", "Old Sorcery", "Wallachian Cobwebs"),
            onMetalArchives = true
        ),
        CuratedArtist(
            name = "Wongraven",
            country = "Norway",
            activeYears = "1994 – 1995",
            biomeId = "oldschool",
            styleLine = "Medieval Dark Folk · Atmospheric Synth",
            lore = "Satyr's sole 1995 masterpiece 'Fjelltronen'—blending solemn acoustic instrumentation, Norse mountain grandeur, and medieval synth.",
            essentialTapes = listOf("Fjelltronen (1995)"),
            labels = listOf("Out of Season"),
            sonicNeighbors = listOf("Mortiis", "Til Det Bergens Skyggene", "Vindkaldr", "Elffor"),
            onMetalArchives = true
        ),
        CuratedArtist(
            name = "Secret Stairways",
            country = "United States",
            activeYears = "1996 – 1999",
            biomeId = "oldschool",
            styleLine = "Cult 90s Dungeon Synth · Nocturnal Fantasy",
            lore = "Intimate, bittersweet late-90s tapes steeped in Tolkien lore and lo-fi bedroom magic—a touchstone for modern revivalists.",
            essentialTapes = listOf("Enchantment of the Ring (1997)", "Turning Point (1999)"),
            labels = listOf("Out of Season"),
            sonicNeighbors = listOf("Depressive Silence", "Old Sorcery", "Fogweaver", "Mortiis"),
            onMetalArchives = false
        ),
        CuratedArtist(
            name = "Old Sorcery",
            country = "Finland",
            activeYears = "2017 – present",
            biomeId = "vampyric",
            styleLine = "Old-School Sorcerous Dungeon Synth",
            lore = "Sweeping, nocturnal Finnish dungeon synth channeling 90s black-metal keyboard majesty with rich tape warmth.",
            essentialTapes = listOf("Realms of Magickal Sorrow (2017)", "Sorrowcrown (2020)"),
            labels = listOf("Out of Season"),
            sonicNeighbors = listOf("Depressive Silence", "Wallachian Cobwebs", "Tomb Wizard", "Elffor"),
            onMetalArchives = false
        ),
        CuratedArtist(
            name = "Fief",
            country = "United States",
            activeYears = "2016 – present",
            biomeId = "fantasy",
            styleLine = "Medieval Harp & Lute Fantasy Synth",
            lore = "Crisp, sunlit-to-twilight medieval compositions anchored by lute, harp, and recorder voices—arguably the defining modern fantasy synth catalog.",
            essentialTapes = listOf("II (2016)", "IV (2018)", "V (2019)"),
            labels = listOf("Out of Season"),
            sonicNeighbors = listOf("Fogweaver", "Erang", "Örnatorpet", "Vindkaldr"),
            onMetalArchives = false
        ),
        CuratedArtist(
            name = "Erang",
            country = "France",
            activeYears = "2012 – present",
            biomeId = "fantasy",
            styleLine = "Kingdom of Erang · Cinematic Fantasy Synth",
            lore = "Prolific architect of the modern dungeon synth revival, building an entire fictional realm across tapes ranging from medieval noir to nostalgic RPG soundtracks.",
            essentialTapes = listOf("Tome I (2012)", "Another World Another Time (2013)", "Medieval Noir (2026)"),
            labels = listOf("Dungeons Deep Records", "Out of Season"),
            sonicNeighbors = listOf("Fief", "Fogweaver", "Tales Under the Oak", "Örnatorpet"),
            onMetalArchives = false
        ),
        CuratedArtist(
            name = "Örnatorpet",
            country = "Sweden",
            activeYears = "2018 – present",
            biomeId = "forest",
            styleLine = "Nordic Forest Synth · Pastoral Melancholy",
            lore = "Wistful Swedish woodland synth steeped in rural folklore, warm vintage organs, and unhurried seasonal change.",
            essentialTapes = listOf("Hymner från urskogen", "Aedes Aquilae (2026)"),
            labels = listOf("Gondolin Records", "Out of Season"),
            sonicNeighbors = listOf("Vindkaldr", "Fief", "Aindulmedir", "Elffor"),
            onMetalArchives = false
        ),
        CuratedArtist(
            name = "Aghast",
            country = "Norway",
            activeYears = "1994 – 1995",
            biomeId = "darkambient",
            styleLine = "Ritual Dark Ambient · Haunting",
            lore = "Sparse, spectral dark ambient recorded on analog 4-track in mid-90s Norway—whispered incantations and cavernous dread.",
            essentialTapes = listOf("Hexerei im Zwielicht der Finsternis (1995)"),
            labels = listOf("Out of Season"),
            sonicNeighbors = listOf("Raison d'être", "Atrium Carceri", "Desiderii Marginis", "Varkâna"),
            onMetalArchives = false
        ),
        CuratedArtist(
            name = "Elffor",
            country = "Spain",
            activeYears = "1995 – present",
            biomeId = "forest",
            styleLine = "Medieval Dark Ambient · Atmospheric Blackened Synth",
            lore = "Three decades of shadowed Basque medieval synth and cavernous dark ambient balancing solemn grandeur and battle-scarred melancholy.",
            essentialTapes = listOf("Dra Sad (2016)", "The Silent Watchtower (2026)", "Draghûrmorth (2026)"),
            labels = listOf("Out of Season", "Gondolin Records"),
            sonicNeighbors = listOf("Old Sorcery", "Vindkaldr", "Wongraven", "Örnatorpet"),
            onMetalArchives = true
        )
    )

    val Labels: List<TapeLabel> = listOf(
        TapeLabel(
            name = "Out of Season",
            location = "Maine, USA",
            specialty = "Old-school reissues, winter synth, fantasy & dark ambient tapes",
            bandcampUrl = "https://outofseason.bandcamp.com/",
            webUrl = "https://www.outofseasonlabel.com/"
        ),
        TapeLabel(
            name = "Gondolin Records",
            location = "Denmark",
            specialty = "Nordic folklore, maritime, forest & nocturnal cassette runs",
            bandcampUrl = "https://gondolinrecords.bandcamp.com/"
        ),
        TapeLabel(
            name = "Dungeons Deep Records",
            location = "Ohio, USA",
            specialty = "Fantasy, woodland, cozy & tabletop-inspired physical tapes",
            bandcampUrl = "https://dungeonsdeeprecords.bandcamp.com/",
            webUrl = "https://dungeonsdeep.com/"
        ),
        TapeLabel(
            name = "Heimat der Katastrophe",
            location = "Milan, Italy",
            specialty = "Lo-fi crypt tapes, RPG zines, dino/weird synth & dungeon noise",
            bandcampUrl = "https://heimatderkatastrophe.bandcamp.com/",
            webUrl = "https://www.heimatderkatastrophe.com/"
        )
    )

    val Portals: List<ArchivePortal> = listOf(
        ArchivePortal(
            shortName = "DS Archives",
            fullName = "DS Archives",
            description = "Community database of dungeon synth bands, tapes, and reviews",
            homeUrl = "https://ds-archives.com/"
        ),
        ArchivePortal(
            shortName = "DS Wiki",
            fullName = "Dungeon Synth Wiki",
            description = "Artist biographies, discographies, and cassette label pages",
            homeUrl = "https://dungeonsynthwiki.com/"
        ),
        ArchivePortal(
            shortName = "Dungeon Codex",
            fullName = "The Dungeon Codex",
            description = "Scene index, distros, subgenre lore, and archive directory",
            homeUrl = "https://www.dungeon-codex.com/"
        ),
        ArchivePortal(
            shortName = "ProBoards",
            fullName = "Dungeon Synth Forum",
            description = "Long-running discussion threads, tape releases, and deep recs",
            homeUrl = "https://dungeonsynth.proboards.com/"
        )
    )

    fun biomeById(id: String): RealmBiome =
        Biomes.firstOrNull { it.id == id } ?: Biomes.first()

    fun findCuratedArtist(name: String): CuratedArtist? {
        val clean = name.trim()
        if (clean.isBlank()) return null
        return Artists.firstOrNull { it.name.equals(clean, ignoreCase = true) }
            ?: Artists.firstOrNull {
                it.name.contains(clean, ignoreCase = true) || clean.contains(it.name, ignoreCase = true)
            }
    }

    fun matchBiomesForQuery(query: String): List<RealmBiome> {
        val q = query.trim().lowercase()
        if (q.isBlank()) return emptyList()
        return Biomes.filter { b ->
            b.name.lowercase().contains(q) ||
                b.subtitle.lowercase().contains(q) ||
                b.bandcampTags.any { it.replace("-", " ").contains(q) || it.contains(q) } ||
                b.anchorArtists.any { it.lowercase().contains(q) }
        }
    }

    fun inferBiomeFromText(text: String): RealmBiome? {
        val lower = text.lowercase()
        return when {
            lower.contains("bog") || lower.contains("swamp") || lower.contains("frog") || lower.contains("fen") -> biomeById("bog")
            lower.contains("sea") || lower.contains("water") || lower.contains("ocean") || lower.contains("maritime") -> biomeById("water")
            lower.contains("winter") || lower.contains("frost") || lower.contains("snow") || lower.contains("ice") -> biomeById("winter")
            lower.contains("vamp") || lower.contains("crypt") || lower.contains("cobweb") || lower.contains("castle") -> biomeById("vampyric")
            lower.contains("cosmic") || lower.contains("lovecraft") || lower.contains("space") || lower.contains("void") -> biomeById("cosmic")
            lower.contains("comfy") || lower.contains("dino") || lower.contains("tavern") || lower.contains("hearth") -> biomeById("comfy")
            lower.contains("dark ambient") || lower.contains("dungeon noise") || lower.contains("black ambient") -> biomeById("darkambient")
            lower.contains("forest") || lower.contains("woodland") || lower.contains("nature") -> biomeById("forest")
            lower.contains("old-school") || lower.contains("old school") || lower.contains("199") -> biomeById("oldschool")
            lower.contains("fantasy") || lower.contains("medieval") -> biomeById("fantasy")
            else -> null
        }
    }
}

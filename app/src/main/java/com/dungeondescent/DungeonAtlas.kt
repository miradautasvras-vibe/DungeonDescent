package com.dungeondescent

import androidx.compose.ui.graphics.Color
import java.net.URLEncoder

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
    val verifiedBandcampUrl: String? = null,
    val codexSlug: String? = null,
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
            lore = "Slow, murky synth textures rooted in marshes, fens, and amphibian folklore. Hazy tape saturation, lo-fi choral pads, and unhurried damp atmosphere rather than heroic fanfare.",
            bandcampTags = listOf("bog-synth", "swamp-synth", "frog-synth"),
            youtubeQuery = "\"bog synth\" OR \"swamp synth\" full album dungeon synth",
            anchorArtists = listOf("Fen Walker", "Tales Under the Oak", "Bryophyta"),
            anchorLabels = listOf("Out of Season", "Dungeons Deep Records"),
            mood = AtmospherePalette(Color(0xFF0D110E), Color(0xFF151C17), Color(0xFF9FB68B), "Peat & Moss")
        ),
        RealmBiome(
            id = "water",
            code = "II · SEA",
            name = "Water & Maritime Synth",
            subtitle = "Salt mist, sunken keeps, abyssal tides",
            lore = "Coastal isolation and pelagic dread translated into shimmering arpeggios, creaking drones, and cavernous reverb.",
            bandcampTags = listOf("water-synth", "sea-synth", "ocean-synth"),
            youtubeQuery = "\"sea synth\" OR \"water synth\" OR \"ocean synth\" full album",
            anchorArtists = listOf("Serpent's Isle", "Ur Pale"),
            anchorLabels = listOf("Gondolin Records", "Out of Season"),
            mood = AtmospherePalette(Color(0xFF0B1014), Color(0xFF121A21), Color(0xFF7FAEC2), "Abyssal Slate")
        ),
        RealmBiome(
            id = "winter",
            code = "III · FROST",
            name = "Winter Synth",
            subtitle = "Sub-zero wind, starlit snowfields, nocturnal solitude",
            lore = "Crystalline bell leads, howling wind beds, and bleak minimal arrangements evoking endless boreal night.",
            bandcampTags = listOf("winter-synth", "snow-synth", "ice-synth"),
            youtubeQuery = "\"winter synth\" full album \"The Dungeon Synth Archives\"",
            anchorArtists = listOf("Til Det Bergens Skyggene", "Aindulmedir", "Dämmerung", "Yearner"),
            anchorLabels = listOf("Out of Season", "Gondolin Records"),
            mood = AtmospherePalette(Color(0xFF0D1016), Color(0xFF151B24), Color(0xFFA7BED9), "Boreal Frost")
        ),
        RealmBiome(
            id = "vampyric",
            code = "IV · CRYPT",
            name = "Vampyric & Nocturnal",
            subtitle = "Candlelit pipe organs, cobwebbed towers, raw hiss",
            lore = "Raw cassette hiss, baroque harpsichord motifs, and austere cathedral organs—aristocratic and deliberately unpolished.",
            bandcampTags = listOf("vampyric", "vampiric-dungeon-synth", "castle-synth"),
            youtubeQuery = "\"vampyric\" dungeon synth full album",
            anchorArtists = listOf("Wallachian Cobwebs", "Tomb Wizard", "Old Sorcery"),
            anchorLabels = listOf("Gondolin Records", "Out of Season"),
            mood = AtmospherePalette(Color(0xFF130C0E), Color(0xFF1E1316), Color(0xFFC97B84), "Tarnished Oxblood")
        ),
        RealmBiome(
            id = "fantasy",
            code = "V · LORE",
            name = "Misty & High Fantasy",
            subtitle = "Tolkienian mists, lute melodies, tabletop modules",
            lore = "Storybook world-building steeped in 1980s paper RPGs, medieval folk harmonies, and melancholic synth interplay.",
            bandcampTags = listOf("fantasy-synth", "medieval-ambient", "dungeon-synth"),
            youtubeQuery = "\"fantasy synth\" OR \"medieval ambient\" dungeon synth full album",
            anchorArtists = listOf("Fogweaver", "Fief", "Erang"),
            anchorLabels = listOf("Out of Season", "Dungeons Deep Records"),
            mood = AtmospherePalette(Color(0xFF110F0C), Color(0xFF1A1713), Color(0xFFD1B384), "Weathered Parchment")
        ),
        RealmBiome(
            id = "oldschool",
            code = "VI · 1990s",
            name = "Old-School 90s Dungeon",
            subtitle = "Black-metal roots, austere keyboards, cassette demos",
            lore = "The foundational 1993–1999 lineage born from black metal side projects. Stark Roland and Yamaha patches, hypnotic repetition, and raw demo aura.",
            bandcampTags = listOf("old-school-dungeon-synth", "dark-dungeon-synth"),
            youtubeQuery = "\"old-school dungeon synth\" full album \"The Dungeon Synth Archives\"",
            anchorArtists = listOf("Mortiis", "Depressive Silence", "Wongraven", "Secret Stairways"),
            anchorLabels = listOf("Out of Season", "Gondolin Records"),
            mood = AtmospherePalette(Color(0xFF0E0E10), Color(0xFF17171B), Color(0xFFB8B3A6), "Stone & Ash")
        ),
        RealmBiome(
            id = "cosmic",
            code = "VII · VOID",
            name = "Cosmic & Lovecraftian",
            subtitle = "Cyclopean ruins, astral drift, forbidden astronomy",
            lore = "Where dungeon synth meets Berlin-school sequencers and cosmic horror—analog drift and eldritch tension for late-night weird fiction.",
            bandcampTags = listOf("cosmic-synth", "lovecraftian-dungeon-synth", "space-synth"),
            youtubeQuery = "\"cosmic\" OR \"lovecraftian\" dungeon synth full album",
            anchorArtists = listOf("Varkâna", "Neptune Towers", "Arboglith"),
            anchorLabels = listOf("Out of Season", "Heimat der Katastrophe"),
            mood = AtmospherePalette(Color(0xFF0D0C14), Color(0xFF161423), Color(0xFFA799CC), "Astral Indigo")
        ),
        RealmBiome(
            id = "darkambient",
            code = "VIII · ABYSS",
            name = "Dark Ambient & Catacomb",
            subtitle = "Subterranean drones, ritual percussion, zero melody",
            lore = "Minimalist, oppressive soundscapes prioritizing dread and physical space over melodic themes.",
            bandcampTags = listOf("dungeon-noise", "dark-ambient", "black-ambient"),
            youtubeQuery = "\"dark ambient\" \"dungeon synth\" full album",
            anchorArtists = listOf("Aghast", "Atrium Carceri", "Desiderii Marginis", "Raison d'être"),
            anchorLabels = listOf("Heimat der Katastrophe", "Out of Season"),
            mood = AtmospherePalette(Color(0xFF0B0B0C), Color(0xFF141315), Color(0xFFA69888), "Catacomb Iron")
        ),
        RealmBiome(
            id = "forest",
            code = "IX · WOODS",
            name = "Forest & Herbalist",
            subtitle = "Pine canopies, woodland shrines, Nordic folklore",
            lore = "Earthy, serene, and faintly melancholic synth tapestries steeped in Scandinavian wilderness and pastoral folklore.",
            bandcampTags = listOf("forest-synth", "nature-synth", "woodland-synth"),
            youtubeQuery = "\"forest synth\" OR \"nature synth\" dungeon synth full album",
            anchorArtists = listOf("Örnatorpet", "Vindkaldr", "Elffor"),
            anchorLabels = listOf("Gondolin Records", "Dungeons Deep Records"),
            mood = AtmospherePalette(Color(0xFF0C110F), Color(0xFF131C18), Color(0xFF8AB39C), "Deep Pine")
        ),
        RealmBiome(
            id = "comfy",
            code = "X · HEARTH",
            name = "Comfy & Tavern Synth",
            subtitle = "Warm hearthlight, cozy villages, whimsical quests",
            lore = "The gentle counterweight to bleak crypts—intimate, nostalgic, and storybook-warm.",
            bandcampTags = listOf("comfy-synth", "tavern-synth"),
            youtubeQuery = "\"comfy synth\" OR \"tavern synth\" full album",
            anchorArtists = listOf("Smaragd", "Woodland Calm", "Grandma's Cottage"),
            anchorLabels = listOf("Heimat der Katastrophe", "Dungeons Deep Records"),
            mood = AtmospherePalette(Color(0xFF130F0C), Color(0xFF1E1712), Color(0xFFD9A773), "Hearth Amber")
        ),
        RealmBiome(
            id = "dino",
            code = "XI · MESO",
            name = "Dino Synth",
            subtitle = "Prehistoric ferns, amber dust, Triassic ambient",
            lore = "Playful-to-wistful synth excursions scoring misty Cretaceous jungles, fossil beds, and storybook natural history.",
            bandcampTags = listOf("dino-synth", "prehistoric-synth"),
            youtubeQuery = "\"dino synth\" full album dungeon synth",
            anchorArtists = listOf("Synthosaurus", "Diplodocus", "Jurassic Dungeon"),
            anchorLabels = listOf("Heimat der Katastrophe", "Dungeons Deep Records"),
            mood = AtmospherePalette(Color(0xFF10100C), Color(0xFF1A1912), Color(0xFFBCA96E), "Fossil Amber")
        ),
        RealmBiome(
            id = "keller",
            code = "XII · KELLER",
            name = "Keller Synth & Raw",
            subtitle = "Distorted organs, lo-fi drum machines, cellar grit",
            lore = "A raw, nocturnal offshoot blending blown-out dungeon keyboards, manic folk loops, and underground tape noise.",
            bandcampTags = listOf("keller-synth", "kellersynth", "tanzelcore"),
            youtubeQuery = "\"keller synth\" full album dungeon synth",
            anchorArtists = listOf("Ruhm", "B.S.o.D.", "Mourning Dawn"),
            anchorLabels = listOf("Heimat der Katastrophe"),
            mood = AtmospherePalette(Color(0xFF110D0F), Color(0xFF1C1418), Color(0xFFC48B96), "Cellar Violet")
        ),
        RealmBiome(
            id = "gnome",
            code = "XIII · MOSS",
            name = "Gnome & Herbalist",
            subtitle = "Apothecary jars, toadstools, lantern-lit burrows",
            lore = "Miniature folklore and botanical daydreaming built from flutes, celestas, and soft mossy organ chords.",
            bandcampTags = listOf("gnome-synth", "herbalist-synth", "mushroom-synth"),
            youtubeQuery = "\"gnome synth\" OR \"herbalist\" dungeon synth full album",
            anchorArtists = listOf("Gnome", "Tales Under the Oak", "Hedgewitch"),
            anchorLabels = listOf("Dungeons Deep Records", "Gondolin Records"),
            mood = AtmospherePalette(Color(0xFF0E120E), Color(0xFF161E16), Color(0xFFA7B889), "Lichen Green")
        ),
        RealmBiome(
            id = "bardic",
            code = "XIV · BARD",
            name = "Medieval Folk & Bardic",
            subtitle = "Harps, recorders, candlelit hall ballads",
            lore = "Clean, melodic compositions echoing historical courtly music, Renaissance fairs, and acoustic storytelling.",
            bandcampTags = listOf("medieval-folk", "bardic-synth", "medieval-music"),
            youtubeQuery = "\"medieval\" \"dungeon synth\" lute harp full album",
            anchorArtists = listOf("Fief", "Erang", "Galdur"),
            anchorLabels = listOf("Out of Season", "Dungeons Deep Records"),
            mood = AtmospherePalette(Color(0xFF120F0B), Color(0xFF1D1711), Color(0xFFD6B580), "Burnished Lute")
        ),
        RealmBiome(
            id = "cavern",
            code = "XV · DEEP",
            name = "Subterranean & Cavern",
            subtitle = "Dripping limestone, mine shafts, torchlit tunnels",
            lore = "Echo-drenched subterranean minimalism mirroring underground lakes, fungal grottos, and claustrophobic stonework.",
            bandcampTags = listOf("cavern-synth", "cave-synth", "subterranean"),
            youtubeQuery = "\"cavern synth\" OR \"cave synth\" dungeon synth full album",
            anchorArtists = listOf("Subterranean Moss", "Tomb Wizard", "Raison d'être"),
            anchorLabels = listOf("Out of Season", "Heimat der Katastrophe"),
            mood = AtmospherePalette(Color(0xFF0B0C0F), Color(0xFF13151B), Color(0xFF8C97A8), "Limestone Slate")
        ),
        RealmBiome(
            id = "dungeonoise",
            code = "XVI · IRON",
            name = "Dungeon Noise",
            subtitle = "Hiss, corroded synths, black-ambient static",
            lore = "The abrasive frontier where lo-fi dungeon synth dissolves into harsh tape hiss, metallic scraping, and cavernous feedback.",
            bandcampTags = listOf("dungeon-noise", "raw-dungeon-synth"),
            youtubeQuery = "\"dungeon noise\" full album",
            anchorArtists = listOf("Aghast", "Atrium Carceri", "Wallachian Cobwebs"),
            anchorLabels = listOf("Heimat der Katastrophe"),
            mood = AtmospherePalette(Color(0xFF0A0A0B), Color(0xFF131214), Color(0xFF9C918A), "Oxidized Iron")
        )
    )

    val Artists: List<CuratedArtist> = listOf(
        CuratedArtist(
            name = "Wallachian Cobwebs",
            country = "United States",
            activeYears = "2020 – present",
            biomeId = "vampyric",
            styleLine = "Raw Vampyric Castle Synth · Nocturnal Organ",
            lore = "Dust-choked pipe organs, eerie harpsichord themes, and raw tape hiss conjuring abandoned Carpathian towers.",
            essentialTapes = listOf("Night of the Vampyre", "Vampyric Tales from the Crypt"),
            labels = listOf("Out of Season", "Gondolin Records"),
            sonicNeighbors = listOf("Tomb Wizard", "Old Sorcery", "Depressive Silence", "Aindulmedir"),
            codexSlug = "wallachian-cobwebs"
        ),
        CuratedArtist(
            name = "Aindulmedir",
            country = "Sweden",
            activeYears = "2018 – present",
            biomeId = "winter",
            styleLine = "Winter Synth · Melancholic Nocturnal Ambient",
            lore = "Shimmering frostbitten bell patterns and meditative synth passages built for sub-zero nights.",
            essentialTapes = listOf("The Lunar Lexicon", "Star Lore"),
            labels = listOf("Out of Season", "Gondolin Records"),
            sonicNeighbors = listOf("Til Det Bergens Skyggene", "Wallachian Cobwebs", "Fogweaver", "Dämmerung"),
            codexSlug = "aindulmedir"
        ),
        CuratedArtist(
            name = "Til Det Bergens Skyggene",
            country = "Norway",
            activeYears = "2010 – present",
            biomeId = "winter",
            styleLine = "Bleak Winter Synth · Mountain Folklore",
            lore = "Bleak, windswept Norwegian winter synth shaped by stark harmonies and vast mountain isolation.",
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
            lore = "Hazy, dreamlike fantasy synth deeply inspired by Ursula K. Le Guin's Earthsea.",
            essentialTapes = listOf("Vedurnan", "Spellwind", "Magelight"),
            labels = listOf("Out of Season", "Dungeons Deep Records"),
            sonicNeighbors = listOf("Fief", "Serpent's Isle", "Aindulmedir", "Fen Walker"),
            codexSlug = "fogweaver"
        ),
        CuratedArtist(
            name = "Serpent's Isle",
            country = "International",
            activeYears = "2020 – present",
            biomeId = "water",
            styleLine = "Sea & Maritime Synth · Coastal Lore",
            lore = "Mist-shrouded maritime dungeon synth tracing forgotten archipelagos and lantern-lit harbors.",
            essentialTapes = listOf("Tales from the Foggy Coast", "Sunken Keeps"),
            labels = listOf("Gondolin Records", "Out of Season"),
            sonicNeighbors = listOf("Ur Pale", "Fogweaver", "Fen Walker", "Varkâna")
        ),
        CuratedArtist(
            name = "Fen Walker",
            country = "United States",
            activeYears = "2019 – present",
            biomeId = "bog",
            styleLine = "Bog & Swamp Synth · Damp Atmospheric",
            lore = "Slow-breathing marshland synth steeped in peat smoke, moss, and twilight reeds.",
            essentialTapes = listOf("Damp Earth & Distant Lanterns", "Fenlands"),
            labels = listOf("Dungeons Deep Records", "Out of Season"),
            sonicNeighbors = listOf("Tales Under the Oak", "Bryophyta", "Serpent's Isle", "Fogweaver")
        ),
        CuratedArtist(
            name = "Tomb Wizard",
            country = "United States",
            activeYears = "2020 – present",
            biomeId = "vampyric",
            styleLine = "Crypt & Vampyric Synth · Raw Tape",
            lore = "Claustrophobic dungeon synth dripping with crypt dampness, dusty organ riffs, and dark-fantasy storytelling.",
            essentialTapes = listOf("Crypt of the Ancient Sovereign", "Nocturnal Incantations"),
            labels = listOf("Out of Season", "Gondolin Records"),
            sonicNeighbors = listOf("Wallachian Cobwebs", "Old Sorcery", "Secret Stairways", "Varkâna")
        ),
        CuratedArtist(
            name = "Varkâna",
            country = "International",
            activeYears = "2020 – present",
            biomeId = "cosmic",
            styleLine = "Lovecraftian & Cosmic Dungeon Synth",
            lore = "Unearthly nocturnal synth fusing ancient dungeon dread with eldritch, non-Euclidean atmosphere.",
            essentialTapes = listOf("Visions of the Cyclopean Deep"),
            labels = listOf("Out of Season", "Heimat der Katastrophe"),
            sonicNeighbors = listOf("Neptune Towers", "Aghast", "Tomb Wizard", "Serpent's Isle")
        ),
        CuratedArtist(
            name = "Mortiis",
            country = "Norway",
            activeYears = "1993 – present",
            biomeId = "oldschool",
            styleLine = "Era I Dark Dungeon Music · Foundational",
            lore = "The foundational blueprint of dungeon synth—hypnotic Era I synth epics built from austere 90s keyboards.",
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
            lore = "Revered artifact of 1990s dungeon synth—bleak medieval choirs, icy strings, and haunting simplicity.",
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
            lore = "Satyr's sole 1995 masterpiece 'Fjelltronen'—blending solemn acoustic instrumentation and Norse mountain grandeur.",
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
            lore = "Intimate, bittersweet late-90s tapes steeped in Tolkien lore and lo-fi bedroom magic.",
            essentialTapes = listOf("Enchantment of the Ring (1997)", "Turning Point (1999)"),
            labels = listOf("Out of Season"),
            sonicNeighbors = listOf("Depressive Silence", "Old Sorcery", "Fogweaver", "Mortiis")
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
            sonicNeighbors = listOf("Depressive Silence", "Wallachian Cobwebs", "Tomb Wizard", "Elffor")
        ),
        CuratedArtist(
            name = "Fief",
            country = "United States",
            activeYears = "2016 – present",
            biomeId = "bardic",
            styleLine = "Medieval Harp & Lute Fantasy Synth",
            lore = "Crisp medieval compositions anchored by lute, harp, and recorder voices.",
            essentialTapes = listOf("II (2016)", "IV (2018)", "V (2019)"),
            labels = listOf("Out of Season"),
            sonicNeighbors = listOf("Fogweaver", "Erang", "Örnatorpet", "Vindkaldr")
        ),
        CuratedArtist(
            name = "Erang",
            country = "France",
            activeYears = "2012 – present",
            biomeId = "fantasy",
            styleLine = "Kingdom of Erang · Cinematic Fantasy Synth",
            lore = "Prolific architect of the modern dungeon synth revival, building an entire fictional realm across dozens of tapes.",
            essentialTapes = listOf("Tome I (2012)", "Another World Another Time (2013)", "Medieval Noir (2026)"),
            labels = listOf("Dungeons Deep Records", "Out of Season"),
            sonicNeighbors = listOf("Fief", "Fogweaver", "Tales Under the Oak", "Örnatorpet")
        ),
        CuratedArtist(
            name = "Örnatorpet",
            country = "Sweden",
            activeYears = "2018 – present",
            biomeId = "forest",
            styleLine = "Nordic Forest Synth · Pastoral Melancholy",
            lore = "Wistful Swedish woodland synth steeped in rural folklore and warm vintage organs.",
            essentialTapes = listOf("Hymner från urskogen", "Aedes Aquilae (2026)"),
            labels = listOf("Gondolin Records", "Out of Season"),
            sonicNeighbors = listOf("Vindkaldr", "Fief", "Aindulmedir", "Elffor")
        ),
        CuratedArtist(
            name = "Aghast",
            country = "Norway",
            activeYears = "1994 – 1995",
            biomeId = "darkambient",
            styleLine = "Ritual Dark Ambient · Haunting",
            lore = "Sparse, spectral dark ambient recorded on analog 4-track in mid-90s Norway.",
            essentialTapes = listOf("Hexerei im Zwielicht der Finsternis (1995)"),
            labels = listOf("Out of Season"),
            sonicNeighbors = listOf("Raison d'être", "Atrium Carceri", "Desiderii Marginis", "Varkâna")
        ),
        CuratedArtist(
            name = "Elffor",
            country = "Spain",
            activeYears = "1995 – present",
            biomeId = "forest",
            styleLine = "Medieval Dark Ambient · Atmospheric Blackened Synth",
            lore = "Three decades of shadowed Basque medieval synth and cavernous dark ambient.",
            essentialTapes = listOf("Dra Sad (2016)", "The Silent Watchtower (2026)", "Draghûrmorth (2026)"),
            labels = listOf("Out of Season", "Gondolin Records"),
            sonicNeighbors = listOf("Old Sorcery", "Vindkaldr", "Wongraven", "Örnatorpet"),
            onMetalArchives = true
        ),
        CuratedArtist(
            name = "Diplodocus",
            country = "United States",
            activeYears = "2019 – present",
            biomeId = "dino",
            styleLine = "Dino Synth · Prehistoric Fantasy",
            lore = "Flagship prehistoric dungeon synth blending nostalgic warmth with misty Triassic soundscapes.",
            essentialTapes = listOf("Slow and Heavy", "Cretaceous Adventures"),
            labels = listOf("Dungeons Deep Records"),
            sonicNeighbors = listOf("Synthosaurus", "Tales Under the Oak", "Woodland Calm")
        ),
        CuratedArtist(
            name = "Tales Under the Oak",
            country = "International",
            activeYears = "2020 – present",
            biomeId = "gnome",
            styleLine = "Frog & Bog Folklore · Comfy Synth",
            lore = "Whimsical amphibian woodland synth bridging bog atmosphere and storybook hearth warmth.",
            essentialTapes = listOf("Swamp Kingdom", "The Toad King"),
            labels = listOf("Dungeons Deep Records"),
            sonicNeighbors = listOf("Fen Walker", "Bryophyta", "Smaragd", "Diplodocus")
        )
    )

    val Labels: List<TapeLabel> = listOf(
        TapeLabel("Out of Season", "Maine, USA", "Old-school reissues, winter synth, fantasy & dark ambient tapes", "https://outofseason.bandcamp.com/", "https://www.outofseasonlabel.com/"),
        TapeLabel("Gondolin Records", "Denmark", "Nordic folklore, maritime, forest & nocturnal cassette runs", "https://gondolinrecords.bandcamp.com/"),
        TapeLabel("Dungeons Deep Records", "Ohio, USA", "Fantasy, woodland, cozy & tabletop-inspired physical tapes", "https://dungeonsdeeprecords.bandcamp.com/", "https://dungeonsdeep.com/"),
        TapeLabel("Heimat der Katastrophe", "Milan, Italy", "Lo-fi crypt tapes, RPG zines, dino/keller synth & dungeon noise", "https://heimatderkatastrophe.bandcamp.com/", "https://www.heimatderkatastrophe.com/"),
        TapeLabel("Not Kvlt", "International", "Raw vampyric, black ambient & underground dungeon synth tapes", "https://notkvlt.bandcamp.com/"),
        TapeLabel("Ancient Meadow", "United States", "Classic fantasy, old-school reissues & pastoral woodland tapes", "https://ancientmeadow.bandcamp.com/")
    )

    val Portals: List<ArchivePortal> = listOf(
        ArchivePortal("DS Archives", "DS Archives", "Community database of dungeon synth bands, tapes, and reviews", "https://ds-archives.com/"),
        ArchivePortal("DS Wiki", "Dungeon Synth Wiki", "Artist biographies, discographies, and cassette label pages", "https://dungeonsynthwiki.com/"),
        ArchivePortal("Dungeon Codex", "The Dungeon Codex", "Scene index, distros, subgenre lore, and archive directory", "https://www.dungeon-codex.com/"),
        ArchivePortal("ProBoards", "Dungeon Synth Forum", "Long-running discussion threads, tape releases, and deep recs", "https://dungeonsynth.proboards.com/")
    )

    fun toSlug(name: String): String = name
        .lowercase()
        .replace(Regex("[^a-z0-9\\s-]"), "")
        .trim()
        .replace(Regex("\\s+"), "-")

    fun dsWikiSearchUrl(artistName: String): String =
        "https://dungeonsynthwiki.com/search?query=${URLEncoder.encode(artistName, "UTF-8")}"

    fun dungeonCodexArtistUrl(artistName: String, curated: CuratedArtist? = null): String {
        val slug = curated?.codexSlug ?: toSlug(artistName)
        return "https://www.dungeon-codex.com/artist/$slug"
    }

    fun dsArchivesSearchUrl(artistName: String): String =
        "https://www.google.com/search?q=${URLEncoder.encode("site:ds-archives.com \"$artistName\"", "UTF-8")}"

    fun bandcampTargetUrl(artistName: String, curated: CuratedArtist? = null, knownUrl: String? = null): String {
        return knownUrl?.takeIf { it.isNotBlank() }
            ?: curated?.verifiedBandcampUrl?.takeIf { it.isNotBlank() }
            ?: "https://bandcamp.com/search?q=${URLEncoder.encode(artistName, "UTF-8")}"
    }

    fun sharedLabelNeighbors(artistName: String, labels: List<String>, biomeId: String?): List<CuratedArtist> {
        return Artists.filter { cand ->
            !cand.name.equals(artistName, ignoreCase = true) && (
                (biomeId != null && cand.biomeId == biomeId) ||
                    cand.labels.any { l -> labels.any { it.equals(l, ignoreCase = true) } }
                )
        }
    }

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
            lower.contains("dino") || lower.contains("prehistoric") -> biomeById("dino")
            lower.contains("keller") || lower.contains("tanzel") -> biomeById("keller")
            lower.contains("gnome") || lower.contains("herbalist") || lower.contains("mushroom") -> biomeById("gnome")
            lower.contains("bog") || lower.contains("swamp") || lower.contains("frog") || lower.contains("fen") -> biomeById("bog")
            lower.contains("sea") || lower.contains("water") || lower.contains("ocean") || lower.contains("maritime") -> biomeById("water")
            lower.contains("winter") || lower.contains("frost") || lower.contains("snow") || lower.contains("ice") -> biomeById("winter")
            lower.contains("vamp") || lower.contains("crypt") || lower.contains("cobweb") || lower.contains("castle") -> biomeById("vampyric")
            lower.contains("cosmic") || lower.contains("lovecraft") || lower.contains("space") || lower.contains("void") -> biomeById("cosmic")
            lower.contains("cavern") || lower.contains("cave") || lower.contains("subterranean") -> biomeById("cavern")
            lower.contains("dungeon noise") -> biomeById("dungeonoise")
            lower.contains("comfy") || lower.contains("tavern") || lower.contains("hearth") -> biomeById("comfy")
            lower.contains("dark ambient") || lower.contains("black ambient") -> biomeById("darkambient")
            lower.contains("forest") || lower.contains("woodland") || lower.contains("nature") -> biomeById("forest")
            lower.contains("bard") || lower.contains("lute") || lower.contains("harp") -> biomeById("bardic")
            lower.contains("old-school") || lower.contains("old school") || lower.contains("199") -> biomeById("oldschool")
            lower.contains("fantasy") || lower.contains("medieval") -> biomeById("fantasy")
            else -> null
        }
    }
}

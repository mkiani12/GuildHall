package com.example.games.wingspan.data

import androidx.annotation.DrawableRes
import com.example.R
import com.example.core.theme.WingspanArtPalette
import com.example.games.wingspan.model.BirdCard
import com.example.games.wingspan.model.BirdColor
import com.example.games.wingspan.model.BirdPower
import com.example.games.wingspan.model.BonusCard
import com.example.games.wingspan.model.BonusCategory
import com.example.games.wingspan.model.FoodType
import com.example.games.wingspan.model.GoalScoringMode
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.NestType
import com.example.games.wingspan.model.PowerEffect
import com.example.games.wingspan.model.PowerTrigger
import com.example.games.wingspan.model.RoundGoal
import com.example.games.wingspan.model.RoundGoalType
import com.example.games.wingspan.model.WingspanExpansion

/** Shorthand for food cost maps. */
private fun cost(vararg pairs: Pair<FoodType, Int>): Map<FoodType, Int> = pairs.toMap()

private val I = FoodType.INVERTEBRATE
private val S = FoodType.SEED
private val FI = FoodType.FISH
private val FR = FoodType.FRUIT
private val RO = FoodType.RODENT
private val NE = FoodType.NECTAR

private fun bird(
    id: String,
    name: String,
    sci: String,
    expansion: WingspanExpansion?,
    habitats: List<Habitat>,
    foodCost: Map<FoodType, Int>,
    nest: NestType,
    eggLimit: Int,
    wingspan: Int,
    points: Int,
    color: BirdColor,
    trigger: PowerTrigger,
    effect: PowerEffect,
    amount: Int = 1,
    foodType: FoodType? = null,
): BirdCard = BirdCard(
    id = id,
    nameEn = name,
    scientificName = sci,
    expansion = expansion,
    habitats = habitats,
    foodCost = foodCost,
    nest = nest,
    eggLimit = eggLimit,
    wingspanCm = wingspan,
    points = points,
    color = color,
    power = BirdPower(trigger, effect, amount, foodType),
)

private val F = Habitat.FOREST
private val G = Habitat.GRASSLAND
private val W = Habitat.WETLAND

private val WP = PowerTrigger.WHEN_PLAYED
private val AP = PowerTrigger.ACTIVATED
private val RP = PowerTrigger.ROUND_END
private val GP = PowerTrigger.GAME_END
private val EAT = PowerEffect.GAIN_FOOD
private val EGG = PowerEffect.LAY_EGG
private val DRAW = PowerEffect.DRAW_CARD
private val CACHE = PowerEffect.CACHE_FOOD
private val TUCK = PowerEffect.TUCK_CARD
private val VP = PowerEffect.SCORE_VP

data class WingspanExpansionInfo(
    val expansion: WingspanExpansion,
    val taglineEn: String,
    val taglineFa: String,
    @DrawableRes val artRes: Int,
    val accentHex: Long,
    val featuresEn: List<String>,
    val featuresFa: List<String>,
)

object WingspanCatalog {

    val BASE_BIRDS: List<BirdCard> = listOf(
        bird("american_robin", "American Robin", "Turdus migratorius", null, listOf(F, G), cost(I to 1, FR to 1), NestType.BOWL, 4, 40, 2, BirdColor.RED, WP, EAT, 1, I),
        bird("blue_jay", "Blue Jay", "Cyanocitta cristata", null, listOf(F), cost(S to 1, I to 1), NestType.BOWL, 4, 40, 3, BirdColor.BLUE, AP, DRAW, 1),
        bird("northern_cardinal", "Northern Cardinal", "Cardinalis cardinalis", null, listOf(F), cost(S to 1, FR to 1), NestType.BOWL, 3, 25, 4, BirdColor.RED, AP, EGG, 1),
        bird("black_capped_chickadee", "Black-capped Chickadee", "Poecile atricapillus", null, listOf(F), cost(S to 1), NestType.CAVITY, 5, 20, 2, BirdColor.BLACK, AP, EAT, 1, S),
        bird("american_goldfinch", "American Goldfinch", "Spinus tristis", null, listOf(G), cost(S to 1), NestType.BOWL, 4, 22, 3, BirdColor.YELLOW, RP, EGG, 1),
        bird("red_winged_blackbird", "Red-winged Blackbird", "Agelaius phoeniceus", null, listOf(G, W), cost(S to 1, I to 1), NestType.GROUND, 3, 35, 2, BirdColor.BLACK, AP, EGG, 1),
        bird("bald_eagle", "Bald Eagle", "Haliaeetus leucocephalus", null, listOf(F, W), cost(FI to 1, RO to 1), NestType.PLATFORM, 2, 200, 8, BirdColor.BROWN, AP, EAT, 1, FI),
        bird("osprey", "Osprey", "Pandion haliaetus", null, listOf(W), cost(FI to 1), NestType.PLATFORM, 3, 160, 5, BirdColor.BROWN, WP, EAT, 1, FI),
        bird("great_blue_heron", "Great Blue Heron", "Ardea herodias", null, listOf(W), cost(FI to 1, I to 1), NestType.PLATFORM, 3, 180, 5, BirdColor.BLUE, AP, CACHE, 1, FI),
        bird("mallard", "Mallard", "Anas platyrhynchos", null, listOf(W), cost(S to 1), NestType.GROUND, 4, 90, 1, BirdColor.GREEN, WP, EAT, 1, S),
        bird("wood_duck", "Wood Duck", "Aix sponsa", null, listOf(F, W), cost(S to 1, I to 1), NestType.CAVITY, 4, 70, 4, BirdColor.PURPLE, WP, EGG, 1),
        bird("ruby_throated_hummingbird", "Ruby-throated Hummingbird", "Archilochus colubris", null, listOf(G, F), cost(FR to 1), NestType.BOWL, 2, 10, 3, BirdColor.PURPLE, WP, DRAW, 1),
        bird("barn_owl", "Barn Owl", "Tyto alba", null, listOf(G, F), cost(RO to 1), NestType.CAVITY, 4, 90, 4, BirdColor.WHITE, AP, CACHE, 1, RO),
        bird("red_tailed_hawk", "Red-tailed Hawk", "Buteo jamaicensis", null, listOf(G, F), cost(RO to 1, I to 1), NestType.PLATFORM, 2, 130, 5, BirdColor.BROWN, AP, EAT, 1, RO),
        bird("wild_turkey", "Wild Turkey", "Meleagris gallopavo", null, listOf(F, G), cost(S to 1, I to 1), NestType.GROUND, 4, 120, 4, BirdColor.BROWN, WP, EGG, 1),
        bird("mourning_dove", "Mourning Dove", "Zenaida macroura", null, listOf(G), cost(S to 1), NestType.PLATFORM, 2, 45, 1, BirdColor.BROWN, AP, EGG, 1),
        bird("common_raven", "Common Raven", "Corvus corax", null, listOf(F, G, W), cost(S to 1, FR to 1), NestType.PLATFORM, 4, 120, 4, BirdColor.BLACK, AP, DRAW, 1),
        bird("tree_swallow", "Tree Swallow", "Tachycineta bicolor", null, listOf(G, W), cost(I to 1), NestType.CAVITY, 4, 35, 2, BirdColor.BLUE, WP, DRAW, 1),
        bird("song_sparrow", "Song Sparrow", "Melospiza melodia", null, listOf(G, W), cost(S to 1, I to 1), NestType.GROUND, 4, 22, 1, BirdColor.BROWN, WP, DRAW, 1),
        bird("belted_kingfisher", "Belted Kingfisher", "Megaceryle alcyon", null, listOf(W), cost(FI to 1), NestType.CAVITY, 5, 55, 3, BirdColor.BLUE, AP, CACHE, 1, FI),
        bird("downy_woodpecker", "Downy Woodpecker", "Dryobates pubescens", null, listOf(F), cost(I to 1), NestType.CAVITY, 4, 30, 2, BirdColor.BLACK, WP, TUCK, 1),
        bird("canada_goose", "Canada Goose", "Branta canadensis", null, listOf(W, G), cost(S to 1), NestType.GROUND, 5, 150, 3, BirdColor.BROWN, AP, EGG, 1),
        bird("american_crow", "American Crow", "Corvus brachyrhynchos", null, listOf(F, G), cost(S to 1, I to 1), NestType.PLATFORM, 4, 100, 2, BirdColor.BLACK, WP, DRAW, 1),
        bird("ruby_crowned_kinglet", "Ruby-crowned Kinglet", "Corthylio calendula", null, listOf(F), cost(I to 1), NestType.BOWL, 4, 20, 2, BirdColor.GREEN, AP, EAT, 1, I),
    )

    val EUROPEAN_BIRDS: List<BirdCard> = listOf(
        bird("european_robin", "European Robin", "Erithacus rubecula", WingspanExpansion.EUROPEAN, listOf(F), cost(I to 1), NestType.BOWL, 5, 22, 2, BirdColor.RED, WP, EAT, 1, I),
        bird("common_kingfisher", "Common Kingfisher", "Alcedo atthis", WingspanExpansion.EUROPEAN, listOf(W), cost(FI to 1), NestType.CAVITY, 5, 26, 4, BirdColor.BLUE, AP, CACHE, 1, FI),
        bird("white_stork", "White Stork", "Ciconia ciconia", WingspanExpansion.EUROPEAN, listOf(W, G), cost(FI to 1, I to 1), NestType.PLATFORM, 4, 180, 5, BirdColor.WHITE, WP, EGG, 1),
        bird("barn_swallow", "Barn Swallow", "Hirundo rustica", WingspanExpansion.EUROPEAN, listOf(G, W), cost(I to 1), NestType.BOWL, 4, 30, 3, BirdColor.BLUE, AP, DRAW, 1),
        bird("eurasian_magpie", "Eurasian Magpie", "Pica pica", WingspanExpansion.EUROPEAN, listOf(F, G), cost(S to 1, FR to 1), NestType.BOWL, 4, 55, 2, BirdColor.BLACK, AP, DRAW, 1),
        bird("tawny_owl", "Tawny Owl", "Strix aluco", WingspanExpansion.EUROPEAN, listOf(F), cost(RO to 1), NestType.CAVITY, 3, 95, 5, BirdColor.BROWN, AP, CACHE, 1, RO),
        bird("great_spotted_woodpecker", "Great Spotted Woodpecker", "Dendrocopos major", WingspanExpansion.EUROPEAN, listOf(F), cost(I to 1), NestType.CAVITY, 4, 40, 3, BirdColor.BLACK, AP, EAT, 1, I),
        bird("common_cuckoo", "Common Cuckoo", "Cuculus canorus", WingspanExpansion.EUROPEAN, listOf(F, G), cost(I to 1), NestType.BOWL, 3, 60, 3, BirdColor.PURPLE, WP, EGG, 1),
        bird("european_goldfinch", "European Goldfinch", "Carduelis carduelis", WingspanExpansion.EUROPEAN, listOf(G), cost(S to 1), NestType.BOWL, 4, 25, 3, BirdColor.YELLOW, AP, DRAW, 1),
        bird("grey_heron", "Grey Heron", "Ardea cinerea", WingspanExpansion.EUROPEAN, listOf(W), cost(FI to 1), NestType.PLATFORM, 4, 180, 4, BirdColor.WHITE, AP, CACHE, 1, FI),
        bird("common_buzzard", "Common Buzzard", "Buteo buteo", WingspanExpansion.EUROPEAN, listOf(G, F), cost(RO to 1, I to 1), NestType.PLATFORM, 3, 130, 4, BirdColor.BROWN, WP, EAT, 1, RO),
        bird("eurasian_jay", "Eurasian Jay", "Garrulus glandarius", WingspanExpansion.EUROPEAN, listOf(F), cost(S to 1, I to 1), NestType.BOWL, 4, 60, 3, BirdColor.PURPLE, WP, TUCK, 1),
    )

    val OCEANIA_BIRDS: List<BirdCard> = listOf(
        bird("laughing_kookaburra", "Laughing Kookaburra", "Dacelo novaeguineae", WingspanExpansion.OCEANIA, listOf(F), cost(I to 1, RO to 1), NestType.CAVITY, 3, 70, 4, BirdColor.BLUE, AP, EAT, 1, I),
        bird("superb_lyrebird", "Superb Lyrebird", "Menura novaehollandiae", WingspanExpansion.OCEANIA, listOf(F), cost(I to 1, FR to 1), NestType.STAR, 2, 80, 5, BirdColor.BROWN, WP, DRAW, 1),
        bird("southern_cassowary", "Southern Cassowary", "Casuarius casuarius", WingspanExpansion.OCEANIA, listOf(F), cost(FR to 2, I to 1), NestType.GROUND, 2, 150, 8, BirdColor.BLACK, GP, VP, 2),
        bird("kea", "Kea", "Nestor notabilis", WingspanExpansion.OCEANIA, listOf(F, G), cost(S to 1, FR to 1), NestType.GROUND, 3, 100, 5, BirdColor.GREEN, WP, DRAW, 1),
        bird("australian_king_parrot", "Australian King Parrot", "Alisterus scapularis", WingspanExpansion.OCEANIA, listOf(F), cost(FR to 1, S to 1), NestType.CAVITY, 3, 60, 4, BirdColor.RED, AP, DRAW, 1),
        bird("rainbow_lorikeet", "Rainbow Lorikeet", "Trichoglossus moluccanus", WingspanExpansion.OCEANIA, listOf(F), cost(NE to 1), NestType.CAVITY, 3, 40, 3, BirdColor.GREEN, WP, EAT, 1, NE),
        bird("new_zealand_pigeon", "New Zealand Pigeon", "Hemiphaga novaeseelandiae", WingspanExpansion.OCEANIA, listOf(F), cost(FR to 1, S to 1), NestType.PLATFORM, 2, 90, 5, BirdColor.GREEN, AP, EAT, 1, FR),
        bird("morepork", "Morepork", "Ninox novaeseelandiae", WingspanExpansion.OCEANIA, listOf(F), cost(RO to 1), NestType.CAVITY, 3, 60, 4, BirdColor.BROWN, AP, CACHE, 1, RO),
        bird("australasian_gannet", "Australasian Gannet", "Morus serrator", WingspanExpansion.OCEANIA, listOf(W), cost(FI to 2), NestType.GROUND, 2, 180, 6, BirdColor.WHITE, AP, CACHE, 1, FI),
        bird("white_faced_heron", "White-faced Heron", "Egretta novaehollandiae", WingspanExpansion.OCEANIA, listOf(W, G), cost(FI to 1, I to 1), NestType.PLATFORM, 4, 110, 4, BirdColor.BLUE, WP, CACHE, 1, FI),
        bird("black_swan", "Black Swan", "Cygnus atratus", WingspanExpansion.OCEANIA, listOf(W), cost(S to 1, FR to 1), NestType.GROUND, 5, 160, 4, BirdColor.BLACK, RP, EGG, 1),
        bird("welcome_swallow", "Welcome Swallow", "Hirundo neoxena", WingspanExpansion.OCEANIA, listOf(G, W), cost(I to 1), NestType.BOWL, 4, 30, 2, BirdColor.BLUE, AP, DRAW, 1),
        bird("tui", "Tui", "Prosthemadera novaeseelandiae", WingspanExpansion.OCEANIA, listOf(F), cost(NE to 1), NestType.STAR, 3, 35, 4, BirdColor.BLACK, WP, EAT, 1, NE),
    )

    val ASIA_BIRDS: List<BirdCard> = listOf(
        bird("red_crowned_crane", "Red-crowned Crane", "Grus japonensis", WingspanExpansion.ASIA, listOf(W, G), cost(FI to 1, I to 1, S to 1), NestType.GROUND, 2, 240, 9, BirdColor.WHITE, GP, VP, 2),
        bird("indian_peafowl", "Indian Peafowl", "Pavo cristatus", WingspanExpansion.ASIA, listOf(F, G), cost(S to 1, I to 1), NestType.GROUND, 4, 160, 5, BirdColor.BLUE, WP, EAT, 1, S),
        bird("great_hornbill", "Great Hornbill", "Buceros bicornis", WingspanExpansion.ASIA, listOf(F), cost(FR to 1, RO to 1), NestType.CAVITY, 2, 150, 7, BirdColor.YELLOW, WP, CACHE, 1, FR),
        bird("mandarin_duck", "Mandarin Duck", "Aix galericulata", WingspanExpansion.ASIA, listOf(W, F), cost(S to 1, FR to 1), NestType.CAVITY, 4, 70, 5, BirdColor.RED, AP, EGG, 1),
        bird("black_crowned_night_heron", "Black-crowned Night Heron", "Nycticorax nycticorax", WingspanExpansion.ASIA, listOf(W), cost(FI to 1, I to 1), NestType.PLATFORM, 4, 110, 4, BirdColor.WHITE, AP, CACHE, 1, FI),
        bird("common_kestrel", "Common Kestrel", "Falco tinnunculus", WingspanExpansion.ASIA, listOf(G), cost(RO to 1, I to 1), NestType.CAVITY, 4, 75, 3, BirdColor.BROWN, AP, EAT, 1, RO),
        bird("azure_winged_magpie", "Azure-winged Magpie", "Cyanopica cyanus", WingspanExpansion.ASIA, listOf(F), cost(S to 1, I to 1), NestType.BOWL, 4, 40, 3, BirdColor.BLUE, WP, DRAW, 1),
        bird("japanese_white_eye", "Japanese White-eye", "Zosterops japonicus", WingspanExpansion.ASIA, listOf(F), cost(FR to 1, I to 1), NestType.BOWL, 3, 15, 3, BirdColor.GREEN, AP, EAT, 1, FR),
        bird("oriental_stork", "Oriental Stork", "Ciconia boyciana", WingspanExpansion.ASIA, listOf(W), cost(FI to 2), NestType.PLATFORM, 3, 200, 7, BirdColor.WHITE, AP, CACHE, 1, FI),
        bird("red_junglefowl", "Red Junglefowl", "Gallus gallus", WingspanExpansion.ASIA, listOf(F, G), cost(S to 1, I to 1), NestType.GROUND, 4, 70, 3, BirdColor.RED, WP, EGG, 1),
        bird("black_winged_stilt", "Black-winged Stilt", "Himantopus himantopus", WingspanExpansion.ASIA, listOf(W, G), cost(I to 1), NestType.GROUND, 4, 70, 3, BirdColor.WHITE, WP, DRAW, 1),
        bird("asian_koel", "Asian Koel", "Eudynamys scolopaceus", WingspanExpansion.ASIA, listOf(F), cost(FR to 1, I to 1), NestType.BOWL, 3, 40, 3, BirdColor.BLACK, WP, EGG, 1),
    )

    val AMERICAS_BIRDS: List<BirdCard> = listOf(
        bird("scarlet_macaw", "Scarlet Macaw", "Ara macao", WingspanExpansion.AMERICAS, listOf(F), cost(FR to 1, S to 1), NestType.CAVITY, 3, 110, 7, BirdColor.RED, WP, EAT, 1, FR),
        bird("toco_toucan", "Toco Toucan", "Ramphastos toco", WingspanExpansion.AMERICAS, listOf(F), cost(FR to 1, I to 1), NestType.CAVITY, 3, 60, 5, BirdColor.YELLOW, WP, CACHE, 1, FR),
        bird("andean_condor", "Andean Condor", "Vultur gryphus", WingspanExpansion.AMERICAS, listOf(G, F), cost(RO to 1, FI to 1), NestType.PLATFORM, 1, 300, 9, BirdColor.BLACK, GP, VP, 2),
        bird("resplendent_quetzal", "Resplendent Quetzal", "Pharomachrus mocinno", WingspanExpansion.AMERICAS, listOf(F), cost(FR to 1, I to 1), NestType.CAVITY, 2, 65, 8, BirdColor.GREEN, WP, DRAW, 1),
        bird("ruby_topaz_hummingbird", "Ruby-topaz Hummingbird", "Chrysolampis mosquitus", WingspanExpansion.AMERICAS, listOf(F, G), cost(NE to 1), NestType.BOWL, 2, 10, 4, BirdColor.RED, AP, EAT, 1, NE),
        bird("blue_and_yellow_macaw", "Blue-and-yellow Macaw", "Ara ararauna", WingspanExpansion.AMERICAS, listOf(F), cost(FR to 1, S to 1), NestType.CAVITY, 3, 100, 6, BirdColor.BLUE, AP, DRAW, 1),
        bird("american_flamingo", "American Flamingo", "Phoenicopterus ruber", WingspanExpansion.AMERICAS, listOf(W), cost(I to 1, FI to 1), NestType.GROUND, 2, 150, 6, BirdColor.RED, RP, EGG, 1),
        bird("magnificent_frigatebird", "Magnificent Frigatebird", "Fregata magnificens", WingspanExpansion.AMERICAS, listOf(W), cost(FI to 1), NestType.PLATFORM, 2, 220, 6, BirdColor.BLACK, AP, CACHE, 1, FI),
        bird("northern_mockingbird", "Northern Mockingbird", "Mimus polyglottos", WingspanExpansion.AMERICAS, listOf(G, F), cost(I to 1, FR to 1), NestType.BOWL, 4, 35, 3, BirdColor.WHITE, WP, DRAW, 1),
        bird("green_honeycreeper", "Green Honeycreeper", "Chlorophanes spiza", WingspanExpansion.AMERICAS, listOf(F), cost(FR to 1, NE to 1), NestType.BOWL, 2, 15, 4, BirdColor.GREEN, AP, EAT, 1, FR),
        bird("harpy_eagle", "Harpy Eagle", "Harpia harpyja", WingspanExpansion.AMERICAS, listOf(F), cost(RO to 1, FI to 1), NestType.PLATFORM, 2, 200, 9, BirdColor.BLACK, WP, EAT, 1, RO),
    )

    val ALL_BIRDS: List<BirdCard> =
        BASE_BIRDS + EUROPEAN_BIRDS + OCEANIA_BIRDS + ASIA_BIRDS + AMERICAS_BIRDS

    val birdsById: Map<String, BirdCard> = ALL_BIRDS.associateBy { it.id }

    val BASE_BONUS_CARDS: List<BonusCard> = listOf(
        BonusCard("bonus_forest", BonusCategory.FOREST_BIRDS),
        BonusCard("bonus_grassland", BonusCategory.GRASSLAND_BIRDS),
        BonusCard("bonus_wetland", BonusCategory.WETLAND_BIRDS),
        BonusCard("bonus_cavity", BonusCategory.CAVITY_NESTS),
        BonusCard("bonus_bowl", BonusCategory.BOWL_NESTS),
        BonusCard("bonus_platform", BonusCategory.PLATFORM_NESTS),
        BonusCard("bonus_ground", BonusCategory.GROUND_NESTS),
        BonusCard("bonus_large", BonusCategory.LARGE_WINGSPAN),
        BonusCard("bonus_small", BonusCategory.SMALL_WINGSPAN),
        BonusCard("bonus_egg_layer", BonusCategory.HIGH_EGG_LIMIT),
    )

    val EXPANSION_BONUS_CARDS: List<BonusCard> = listOf(
        BonusCard("bonus_five_eggs", BonusCategory.FIVE_EGG_BIRDS, expansion = WingspanExpansion.EUROPEAN),
        BonusCard("bonus_star_nest", BonusCategory.STAR_NESTS, expansion = WingspanExpansion.OCEANIA),
    )

    fun bonusPoolFor(expansions: Set<WingspanExpansion>): List<BonusCard> {
        val list = BASE_BONUS_CARDS.toMutableList()
        EXPANSION_BONUS_CARDS.forEach { card ->
            val exp = card.expansion
            if (exp == null || exp in expansions) list.add(card)
        }
        return list
    }

    fun deckCardsFor(expansions: Set<WingspanExpansion>): List<BirdCard> {
        val list = BASE_BIRDS.toMutableList()
        if (WingspanExpansion.EUROPEAN in expansions) list.addAll(EUROPEAN_BIRDS)
        if (WingspanExpansion.OCEANIA in expansions) list.addAll(OCEANIA_BIRDS)
        if (WingspanExpansion.ASIA in expansions) list.addAll(ASIA_BIRDS)
        if (WingspanExpansion.AMERICAS in expansions) list.addAll(AMERICAS_BIRDS)
        return list
    }

    fun allBirdIdsFor(expansions: Set<WingspanExpansion>): List<String> = deckCardsFor(expansions).map { it.id }

    val BASE_ROUND_GOALS: List<RoundGoalType> = listOf(
        RoundGoalType.BIRDS_IN_FOREST,
        RoundGoalType.BIRDS_IN_GRASSLAND,
        RoundGoalType.BIRDS_IN_WETLAND,
        RoundGoalType.EGGS_IN_FOREST,
        RoundGoalType.EGGS_IN_GRASSLAND,
        RoundGoalType.EGGS_IN_WETLAND,
        RoundGoalType.BIRDS_WITH_EGGS,
        RoundGoalType.NEST_BOWL,
        RoundGoalType.NEST_CAVITY,
        RoundGoalType.NEST_GROUND,
        RoundGoalType.NEST_PLATFORM,
        RoundGoalType.TOTAL_BIRDS,
        RoundGoalType.LARGE_WINGSPAN_BIRDS,
    )

    fun goalPoolFor(expansions: Set<WingspanExpansion>): List<RoundGoalType> {
        val list = BASE_ROUND_GOALS.toMutableList()
        if (WingspanExpansion.OCEANIA in expansions) list.add(RoundGoalType.NEST_STAR)
        return list
    }

    fun expansionInfos(): List<WingspanExpansionInfo> = listOf(
        WingspanExpansionInfo(
            expansion = WingspanExpansion.EUROPEAN,
            taglineEn = "Old-world woodlands & storks",
            taglineFa = "جنگل‌های کهن و لک‌لک‌ها",
            artRes = R.drawable.img_wingspan_exp_european,
            accentHex = WingspanArtPalette.EXPANSION_EUROPEAN_ACCENT_HEX,
            featuresEn = listOf("12 European birds", "New bonus card: Five-Egg Birds", "Uses the full 4-round goal board"),
            featuresFa = listOf("۱۲ پرنده اروپایی", "کارت امتیاز جدید: پرندگان پنج‌تخمی", "تخته کامل ۴ دور و اهداف دور"),
        ),
        WingspanExpansionInfo(
            expansion = WingspanExpansion.OCEANIA,
            taglineEn = "Nectar, parrots & star nests",
            taglineFa = "شهد، طوطی‌ها و آشیانه‌های ستاره‌ای",
            artRes = R.drawable.img_wingspan_exp_oceania,
            accentHex = WingspanArtPalette.EXPANSION_OCEANIA_ACCENT_HEX,
            featuresEn = listOf("13 Oceania birds incl. Tui", "Nectar wild food & nectar die", "Star nests count as any nest", "End-game nectar majority: 5 / 2 points"),
            featuresFa = listOf("۱۳ پرنده اقیانوسیه", "غذای شهد و تاس شهد", "آشیانه ستاره‌ای جای هر آشیانه", "امتیاز اکثریت شهد: ۵ / ۲"),
        ),
        WingspanExpansionInfo(
            expansion = WingspanExpansion.ASIA,
            taglineEn = "Cranes, hornbills & the Duet charter",
            taglineFa = "درناها، شاخ‌نوک‌ها و پیمان دوئت",
            artRes = R.drawable.img_wingspan_exp_asia,
            accentHex = WingspanArtPalette.EXPANSION_ASIA_ACCENT_HEX,
            featuresEn = listOf("12 Asian birds", "+1 face-up card in the bird tray", "Duet Charter (2 players): +3 VP each if both players have birds in all three habitats"),
            featuresFa = listOf("۱۲ پرنده آسیایی", "+۱ کارت روبه‌رو در سینی", "پیمان دوئت (۲ نفره): اگر هر دو بازیکن در هر سه زیستگاه پرنده داشته باشند +۳ امتیاز"),
        ),
        WingspanExpansionInfo(
            expansion = WingspanExpansion.AMERICAS,
            taglineEn = "Hummingbirds & cloud forests",
            taglineFa = "مرغ‌های مگس‌خوار و جنگل‌های ابری",
            artRes = R.drawable.img_wingspan_exp_americas,
            accentHex = WingspanArtPalette.EXPANSION_AMERICAS_ACCENT_HEX,
            featuresEn = listOf("11 Americas birds", "+1 face-up card in the bird tray", "Nectar food enabled, +1 starting Nectar", "Nectar majority scoring needs Oceania"),
            featuresFa = listOf("۱۱ پرنده آمریکا", "+۱ کارت روبه‌رو در سینی", "غذای شهد فعال و +۱ شهد آغازین", "امتیاز اکثریت شهد نیازمند بسته اقیانوسیه است"),
        ),
    )
}

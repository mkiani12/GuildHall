package com.example.games.powergrid.model

import com.example.core.theme.PowerGridPalette
import com.example.games.powergrid.data.PowerGridPlantCatalog

/** The four fuel types bought and burned by Power Grid's power plants. */
enum class PowerGridResource(val key: String) {
    COAL("coal"),
    OIL("oil"),
    GARBAGE("garbage"),
    URANIUM("uranium"),
}

/** Power plant fuel families. Wind and solar are ecological and require no stored fuel. */
enum class PowerGridPlantType(val key: String) {
    COAL("coal"),
    OIL("oil"),
    GARBAGE("garbage"),
    URANIUM("uranium"),
    HYBRID("hybrid"),
    WIND("wind"),
    SOLAR("solar");

    val isRenewable: Boolean get() = this == WIND || this == SOLAR
    val acceptsResource: Boolean get() = !isRenewable
    fun accepts(resource: PowerGridResource): Boolean = when (this) {
        COAL -> resource == PowerGridResource.COAL
        OIL -> resource == PowerGridResource.OIL
        GARBAGE -> resource == PowerGridResource.GARBAGE
        URANIUM -> resource == PowerGridResource.URANIUM
        HYBRID -> resource == PowerGridResource.COAL || resource == PowerGridResource.OIL
        WIND, SOLAR -> false
    }
}

/** Official Power Grid expansion map boards, grouped as two-map packs. */
enum class PowerGridMapPack(val id: String, val titleEn: String, val titleFa: String) {
    BASE("base", "Base Game", "بازی پایه"),
    FRANCE_ITALY("france_italy", "France & Italy", "فرانسه و ایتالیا"),
    BENELUX_CENTRAL("benelux_central", "Benelux & Central Europe", "بنلوکس و اروپای مرکزی"),
    CHINA_KOREA("china_korea", "China & Korea", "چین و کره"),
    BRAZIL_IBERIA("brazil_iberia", "Brazil & Iberia", "برزیل و شبه‌جزیره ایبری"),
    RUSSIA_JAPAN("russia_japan", "Russia & Japan", "روسیه و ژاپن"),
    UK_NORTHERN("uk_northern", "UK–Ireland & Northern Europe", "بریتانیا–ایرلند و اروپای شمالی"),
    AUSTRALIA_INDIA("australia_india", "Australia & Indian Subcontinent", "استرالیا و شبه‌قاره هند"),
    SOUTH_AFRICA_MIDDLE_EAST("south_africa_middle_east", "South Africa & Middle East", "آفریقای جنوبی و خاورمیانه"),
    QUEBEC_BADEN("quebec_baden", "Quebec & Baden-Württemberg", "کبک و بادن-وورتمبرگ"),
}

/** Every official Power Grid map: base USA/Germany plus all nine two-map expansion boards. */
enum class PowerGridMap(
    val id: String,
    val pack: PowerGridMapPack,
    val titleEn: String,
    val titleFa: String,
    val subtitleEn: String,
    val subtitleFa: String,
) {
    USA(
        "usa",
        PowerGridMapPack.BASE,
        "USA",
        "آمریکا",
        "42 cities across six regions · Abundant American Coal (28 starting coal, +2 coal refill in Steps 1–2).",
        "۴۲ شهر در شش منطقه · زغال‌سنگ فراوان آمریکا (۲۸ زغال شروع، +۲ شارژ زغال در مراحل ۱ و ۲).",
    ),
    GERMANY(
        "germany",
        PowerGridMapPack.BASE,
        "Germany",
        "آلمان",
        "42 cities across six regions · Nuclear Phase-Out (uranium stops refilling in Step 3).",
        "۴۲ شهر در شش منطقه · خروج از هسته‌ای (توقف شارژ اورانیوم در مرحله ۳).",
    ),
    FRANCE("france", PowerGridMapPack.FRANCE_ITALY, "France", "فرانسه", "Early nuclear power and abundant uranium.", "انرژی هسته‌ای زودهنگام و اورانیوم فراوان."),
    ITALY("italy", PowerGridMapPack.FRANCE_ITALY, "Italy", "ایتالیا", "Scarce coal and oil; garbage is plentiful.", "کمبود زغال‌سنگ و نفت؛ زباله فراوان."),
    BENELUX("benelux", PowerGridMapPack.BENELUX_CENTRAL, "Benelux", "بنلوکس", "Cheap oil and rapid technological progress.", "نفت ارزان و پیشرفت سریع فناوری."),
    CENTRAL_EUROPE("central_europe", PowerGridMapPack.BENELUX_CENTRAL, "Central Europe", "اروپای مرکزی", "Cross-border links cost extra; regional energy mix.", "اتصال‌های فرامرزی گران‌تر؛ ترکیب انرژی منطقه‌ای."),
    CHINA("china", PowerGridMapPack.CHINA_KOREA, "China", "چین", "Planned economy: scarce fuel and ordered plant market.", "اقتصاد برنامه‌ریزی‌شده: سوخت کمیاب و بازار مرتب نیروگاه."),
    KOREA("korea", PowerGridMapPack.CHINA_KOREA, "Korea", "کره", "Two resource markets and costly connections.", "دو بازار منابع و اتصال‌های پرهزینه."),
    BRAZIL("brazil", PowerGridMapPack.BRAZIL_IBERIA, "Brazil", "برزیل", "Biogas replaces garbage; fuel is scarce.", "بیوگاز جای زباله را می‌گیرد؛ سوخت کمیاب است."),
    SPAIN_PORTUGAL("spain_portugal", PowerGridMapPack.BRAZIL_IBERIA, "Spain & Portugal", "اسپانیا و پرتغال", "Uranium becomes vital from Step 2.", "اورانیوم از مرحله ۲ حیاتی می‌شود."),
    RUSSIA("russia", PowerGridMapPack.RUSSIA_JAPAN, "Russia", "روسیه", "Restricted plant market and fast plant cycling.", "بازار محدود نیروگاه و چرخش سریع کارت‌ها."),
    JAPAN("japan", PowerGridMapPack.RUSSIA_JAPAN, "Japan", "ژاپن", "Two grid frequencies allow a second network.", "دو فرکانس شبکه امکان شبکه دوم را می‌دهد."),
    UK_IRELAND("uk_ireland", PowerGridMapPack.UK_NORTHERN, "UK & Ireland", "بریتانیا و ایرلند", "Two islands, two networks, expensive second grid.", "دو جزیره، دو شبکه و شبکه دوم پرهزینه."),
    NORTHERN_EUROPE("northern_europe", PowerGridMapPack.UK_NORTHERN, "Northern Europe", "اروپای شمالی", "Regional plant set with twelve extra plants.", "مجموعه نیروگاه منطقه‌ای با دوازده نیروگاه اضافه."),
    AUSTRALIA("australia", PowerGridMapPack.AUSTRALIA_INDIA, "Australia", "استرالیا", "Separate networks; uranium is exported, not burned.", "شبکه‌های جدا؛ اورانیوم صادر می‌شود نه سوزانده."),
    INDIAN_SUBCONTINENT("indian_subcontinent", PowerGridMapPack.AUSTRALIA_INDIA, "Indian Subcontinent", "شبه‌قاره هند", "Scarce resources and capped connection costs.", "منابع کمیاب و سقف هزینه اتصال."),
    SOUTH_AFRICA("south_africa", PowerGridMapPack.SOUTH_AFRICA_MIDDLE_EAST, "South Africa", "آفریقای جنوبی", "Coal-rich south with a long coastal grid.", "جنوب غنی از زغال‌سنگ با شبکه ساحلی طولانی."),
    MIDDLE_EAST("middle_east", PowerGridMapPack.SOUTH_AFRICA_MIDDLE_EAST, "Middle East", "خاورمیانه", "Abundant oil; expensive desert connections.", "نفت فراوان؛ اتصال‌های بیابانی گران."),
    QUEBEC("quebec", PowerGridMapPack.QUEBEC_BADEN, "Quebec", "کبک", "Hydroelectric renewables dominate the plant deck.", "انرژی‌های تجدیدپذیر آبی بر مجموعه نیروگاه غالب‌اند."),
    BADEN_WURTTEMBERG("baden_wurttemberg", PowerGridMapPack.QUEBEC_BADEN, "Baden-Württemberg", "بادن-وورتمبرگ", "External cities open in Step 2; plant #29 is omitted.", "شهرهای بیرونی از مرحله ۲ باز می‌شوند؛ نیروگاه ۲۹ حذف است."),
}

/** Selectable mini-expansions and promo modules. */
enum class PowerGridModule(
    val id: String,
    val titleEn: String,
    val titleFa: String,
    val descEn: String,
    val descFa: String,
) {
    POWER_PLANT_DECK_2("deck2", "Power Plant Deck 2", "دسته نیروگاه ۲", "Adds twelve high-output plants 51–62 for a longer game.", "دوازده نیروگاه پرقدرت ۵۱ تا ۶۲ برای بازی طولانی‌تر اضافه می‌کند."),
    FLUX_GENERATOR("flux", "Flux Generator", "مولد شارش", "Adds hybrid plant #13, burning coal or oil.", "نیروگاه هیبریدی شماره ۱۳ را اضافه می‌کند که با زغال یا نفت کار می‌کند."),
    UMSPANNWERK("umspannwerk", "Umspannwerk", "پست برق", "Each plant may gain a permanent +1 city transformer for 20 Elektro.", "هر نیروگاه می‌تواند با ۲۰ الکترو یک ترانسفورماتور دائمی +۱ شهر بگیرد."),
    ROHSTOFFLAGER("rohstofflager", "Rohstofflager", "انبار مواد", "Every plant stores two extra fuel units.", "هر نیروگاه دو واحد سوخت اضافه ذخیره می‌کند."),
    SPEICHERKRAFTWERK("speicherkraftwerk", "Speicherkraftwerk", "نیروگاه ذخیره‌ای", "Each player may buy up to two pumped-storage tokens (10 Elektro each, +1 capacity).", "هر بازیکن تا دو نشان ذخیره‌سازی پمپی (هر کدام ۱۰ الکترو، +۱ ظرفیت) می‌خرد."),
    ROBOTS("robots", "The Robots", "ربات‌ها", "Adds a deterministic robot rival for two-player tables.", "برای میزهای دو نفره یک رقیب رباتیک قطعی اضافه می‌کند."),
    INDUSTRIESSPIONAGE("industriespionage", "Industriesspionage", "جاسوسی صنعتی", "Once per game, pay 5 Elektro to cycle the cheapest market plant.", "یک بار در بازی با ۵ الکترو ارزان‌ترین نیروگاه بازار را جایگزین کنید."),
    STEUEREINTREIBER("steuereintreiber", "Steuereintreiber", "مأمور مالیات", "At round 4, the richest player pays a one-time 20% tax.", "در دور ۴، ثروتمندترین بازیکن یک بار ۲۰٪ مالیات می‌پردازد."),
    STOCK_COMPANIES("stock_companies", "The Stock Companies", "شرکت‌های سهامی", "Buy shares for 10 Elektro; each pays 2 Elektro per Bureaucracy and scores 5 at game end.", "سهم‌ها را ۱۰ الکترو بخرید؛ هر سهم در هر بوروکراسی ۲ الکترو سود و در پایان ۵ امتیاز دارد."),
    FABLED("fabled", "Fabled Expansion", "بسته افسانه‌ای", "Draws one legacy chapter that reshapes this match's grid rules.", "یک فصل میراثی می‌کشد که قوانین شبکه این مسابقه را تغییر می‌دهد."),
}

/** Map rule manifest. Every official map's special behavior is expressed here, not hardcoded in the engine. */
data class PowerGridMapRules(
    val startingMoney: Int = 50,
    val connectionCostScalePercent: Int = 100,
    val connectionCostDelta: Int = 0,
    val maxConnectionCost: Int = 20,
    val maxPathConnectionCost: Int? = null,
    val crossRegionSurcharge: Int = 0,
    val secondNetworkBaseCost: Int = 0,
    val maxNetworks: Int = 1,
    val externalCitiesFromStep: Int = 99,
    val marketCurrentSize: Int = 4,
    val marketFutureSize: Int = 4,
    val marketDiscardCount: Int = 1,
    val noUranium: Boolean = false,
    val uraniumStep3PhaseOut: Boolean = false,
    val nuclearAuctionDiscount: Int = 0,
    val coalStartDelta: Int = 0,
    val coalExtraLowSlotCapacity: Int = 0,
    val coalEarlyReplenishBonus: Int = 0,
    val oilStartDelta: Int = 0,
    val garbageStartDelta: Int = 0,
    val uraniumStartDelta: Int = 0,
    val biogas: Boolean = false,
    val resourceScarcity: Boolean = false,
    val resourcePurchaseSurcharge: Int = 0,
    val extraRenewablePlants: Boolean = false,
    val extraNorthernPlants: Boolean = false,
    val omitPlant29: Boolean = false,
    val uraniumStep2Bonus: Int = 0,
    val plannedEconomy: Boolean = false,
    val twoResourceMarkets: Boolean = false,
)

/** A city on a map. Coordinates are normalized 0..1 for responsive canvas rendering. */
data class PowerGridCity(
    val id: String,
    val name: String,
    val regionIndex: Int,
    val networkId: Int,
    val x: Float,
    val y: Float,
    val external: Boolean = false,
)

data class PowerGridRegion(
    val index: Int,
    val nameEn: String,
    val nameFa: String,
    val networkId: Int,
    val x: Float,
    val y: Float,
)

data class PowerGridEdge(
    val a: String,
    val b: String,
    val baseCost: Int,
    val crossesRegion: Boolean,
)

data class PowerGridMapSpec(
    val map: PowerGridMap,
    val regions: List<PowerGridRegion>,
    val cities: List<PowerGridCity>,
    val rules: PowerGridMapRules,
    val edges: List<PowerGridEdge> = emptyList(),
) {
    val cityById: Map<String, PowerGridCity> = cities.associateBy { it.id }
    val regionByIndex: Map<Int, PowerGridRegion> = regions.associateBy { it.index }
}

/** A power plant card. [number] is also its minimum auction bid and market sort key. */
data class PowerGridPlant(
    val id: String,
    val number: Int,
    val type: PowerGridPlantType,
    val production: Int,
    val resourceCost: Int,
    val deck: Int = 1,
) {
    val isStep3Card: Boolean get() = id == STEP3_CARD_ID
    companion object {
        const val STEP3_CARD_ID = "STEP3"
    }
}

/** Legacy chapter drawn when the Fabled module is enabled. */
data class PowerGridFabledCard(
    val id: String,
    val titleEn: String,
    val titleFa: String,
    val descEn: String,
    val descFa: String,
    val connectionCostDelta: Int = 0,
    val startingMoneyDelta: Int = 0,
    val auctionDiscount: Int = 0,
    val coalReplenishDelta: Int = 0,
    val oilReplenishDelta: Int = 0,
    val garbageReplenishDelta: Int = 0,
    val uraniumReplenishDelta: Int = 0,
    val startingResourceBonus: Map<PowerGridResource, Int> = emptyMap(),
)

data class PowerGridOwnedPlant(
    val plantId: String,
    val stored: Map<PowerGridResource, Int> = emptyMap(),
    val umspannwerkBonus: Int = 0,
    val storageTokens: Int = 0,
)

data class PowerGridPlayer(
    val id: String,
    val name: String,
    val avatarId: Int = 0,
    val colorHex: Long = PowerGridPalette.DEFAULT_SEAT_COLOR_HEX,
    val isBot: Boolean = false,
    val botLevel: Int = 2,
    val money: Int = 50,
    val plants: List<PowerGridOwnedPlant> = emptyList(),
    val cities: Set<String> = emptySet(),
    val shares: Int = 0,
    val hasUsedEspionage: Boolean = false,
    val lastPoweredCities: Int = 0,
    val lastIncome: Int = 0,
    val totalIncomeEarned: Int = 0,
) {
    val cityCount: Int get() = cities.size
    val plantNumbers: List<Int> get() = plants.mapNotNull { owned -> owned.plantId.removePrefix("P").toIntOrNull() }
    val highestPlantNumber: Int get() = plantNumbers.maxOrNull() ?: 0
    fun ownedPlant(plantId: String): PowerGridOwnedPlant? = plants.firstOrNull { it.plantId == plantId }
    fun totalStored(resource: PowerGridResource): Int = plants.sumOf { it.stored[resource] ?: 0 }
}

data class PowerGridAuction(
    val plantId: String,
    val starterId: String,
    val highBidderId: String,
    val highBid: Int,
    val currentBidderId: String,
    val passedPlayerIds: Set<String> = emptySet(),
)

data class PowerGridLogEntry(
    val id: Int,
    val round: Int,
    val step: Int,
    val messageEn: String,
    val messageFa: String = "",
    val tone: PowerGridLogTone = PowerGridLogTone.INFO,
)

enum class PowerGridLogTone { INFO, AUCTION, RESOURCE, BUILD, BUREAUCRACY, STEP, SYSTEM }

data class PowerGridPowerPlan(
    val playerId: String,
    val activatedPlantIds: List<String>,
    val resourcesToBurn: Map<PowerGridResource, Int>,
    val poweredCities: Int,
    val payout: Int,
)

data class PowerGridScore(
    val playerId: String,
    val playerName: String,
    val powerableCities: Int,
    val money: Int,
    val cityCount: Int,
    val shares: Int,
    val rank: Int = 1,
)

data class PowerGridAuctionEvent(
    val plantId: String,
    val winnerId: String,
    val winningBid: Int,
    val discardedPlantId: String? = null,
)

data class PowerGridResourceEvent(
    val playerId: String,
    val purchases: Map<PowerGridResource, Int>,
    val cost: Int,
)

data class PowerGridBuildEvent(
    val playerId: String,
    val cityId: String,
    val pathCityIds: List<String>,
    val cost: Int,
    val newNetwork: Boolean,
)

data class PowerGridBureaucracyEvent(
    val playerId: String,
    val poweredCities: Int,
    val payout: Int,
    val burned: Map<PowerGridResource, Int>,
)

enum class PowerGridPhase(val label: String) {
    AUCTION("AUCTION"),
    BUY_RESOURCES("BUY_RESOURCES"),
    BUILD_NETWORK("BUILD_NETWORK"),
    BUREAUCRACY("BUREAUCRACY"),
    GAME_OVER("GAME_OVER"),
}

/** Immutable authoritative match state for Power Grid. */
data class PowerGridMatchState(
    val matchId: String,
    val seed: Long,
    val map: PowerGridMap,
    val modules: Set<PowerGridModule> = emptySet(),
    val fabledCardId: String? = null,
    val players: List<PowerGridPlayer>,
    val turnOrder: List<String>,
    val round: Int = 1,
    val step: Int = 1,
    val phase: PowerGridPhase = PowerGridPhase.AUCTION,
    val phasePlayerIndex: Int = 0,
    val plantDeck: List<String> = emptyList(),
    val marketCurrent: List<String> = emptyList(),
    val marketFuture: List<String> = emptyList(),
    val resourceSlots: Map<PowerGridResource, Map<Int, Int>> = emptyMap(),
    val auction: PowerGridAuction? = null,
    val auctionPassed: Set<String> = emptySet(),
    val auctionBought: Set<String> = emptySet(),
    val endedBuildPlayers: Set<String> = emptySet(),
    val pendingStep2: Boolean = false,
    val pendingStep3: Boolean = false,
    val endGameTriggered: Boolean = false,
    val finalScores: List<PowerGridScore> = emptyList(),
    val log: List<PowerGridLogEntry> = emptyList(),
    val actionCounter: Int = 0,
    val lastAuctionEvent: PowerGridAuctionEvent? = null,
    val lastResourceEvent: PowerGridResourceEvent? = null,
    val lastBuildEvent: PowerGridBuildEvent? = null,
    val lastBureaucracyEvent: PowerGridBureaucracyEvent? = null,
    val isRedacted: Boolean = false,
    val activeRegionIndices: Set<Int> = emptySet(),
    val pendingDiscardPlayerId: String? = null,
) {
    fun playerById(id: String): PowerGridPlayer? = players.firstOrNull { it.id == id }
    fun currentPhasePlayerId(): String? {
        if (pendingDiscardPlayerId != null) return pendingDiscardPlayerId
        val order = phaseOrder()
        return order.getOrNull(phasePlayerIndex.coerceIn(0, (order.size - 1).coerceAtLeast(0)))
    }
    fun phaseOrder(): List<String> = when (phase) {
        PowerGridPhase.BUY_RESOURCES, PowerGridPhase.BUILD_NETWORK -> turnOrder.reversed()
        else -> turnOrder
    }
    fun cityHouseCount(cityId: String): Int = players.count { cityId in it.cities }
    fun marketPlantIds(): List<String> = marketCurrent.filter { it != PowerGridPlant.STEP3_CARD_ID }
    val currentAuctionPlant: PowerGridPlant? get() = auction?.plantId?.let { id -> PowerGridPlantCatalog.plantById(id) }
    val activeAuction: Boolean get() = auction != null
    val isGameOver: Boolean get() = phase == PowerGridPhase.GAME_OVER
}

data class PowerGridActionResult(
    val ok: Boolean,
    val state: PowerGridMatchState,
    val message: String = "",
    val error: String? = null,
)

sealed interface PowerGridAction {
    val playerId: String
    data class StartAuction(override val playerId: String, val plantId: String) : PowerGridAction
    data class RaiseBid(override val playerId: String, val amount: Int) : PowerGridAction
    data class PassBid(override val playerId: String) : PowerGridAction
    data class PassAuction(override val playerId: String) : PowerGridAction
    data class BuyResources(
        override val playerId: String,
        val purchases: Map<PowerGridResource, Int>,
        val marketChoice: Int = 0,
    ) : PowerGridAction
    data class SkipBuy(override val playerId: String) : PowerGridAction
    data class BuildCity(
        override val playerId: String,
        val cityId: String,
        val startNewNetwork: Boolean = false,
    ) : PowerGridAction
    data class EndBuildTurn(override val playerId: String) : PowerGridAction
    data class ResolveBureaucracy(override val playerId: String) : PowerGridAction
    data class ProduceElectricity(
        override val playerId: String,
        val activatedPlantIds: List<String>,
        val fuelBurnByPlant: Map<String, Map<PowerGridResource, Int>> = emptyMap(),
        val poweredCitiesOverride: Int? = null,
    ) : PowerGridAction
    data class DiscardPlant(override val playerId: String, val plantId: String) : PowerGridAction
    data class UseEspionage(override val playerId: String) : PowerGridAction
    data class BuySubstation(override val playerId: String, val plantId: String) : PowerGridAction
    data class BuyStorageToken(override val playerId: String, val plantId: String) : PowerGridAction
    data class BuyShare(override val playerId: String) : PowerGridAction
}

data class PowerGridSeatConfig(
    val id: String,
    val name: String,
    val avatarId: Int = 0,
    val colorHex: Long = PowerGridPalette.DEFAULT_SEAT_COLOR_HEX,
    val isBot: Boolean = false,
    val botLevel: Int = 2,
)

/** Static helpers shared by engine, UI and tests. */
object PowerGridRules {
    const val MIN_PLAYERS = 2
    const val MAX_PLAYERS = 6
    const val MAX_PLANTS_PER_PLAYER = 3
    fun maxPlantsForPlayerCount(playerCount: Int): Int = if (playerCount <= 2) 4 else MAX_PLANTS_PER_PLAYER
    const val END_GAME_CITIES = 17
    const val STARTING_MONEY = 50
    const val SUBSTATION_COST = 20
    const val STORAGE_TOKEN_COST = 10
    const val SHARE_COST = 10
    const val ESPIONAGE_COST = 5
    const val SHARE_DIVIDEND = 2
    const val SHARE_FINAL_VALUE = 5
    val POWER_PAYOUTS: List<Int> = listOf(
        10, 22, 33, 44, 54, 64, 73, 82, 90, 98,
        105, 112, 118, 124, 129, 134, 138, 142, 145, 148,
        150, 152, 154, 156, 158, 160,
    )

    fun payoutForCities(poweredCities: Int): Int =
        POWER_PAYOUTS[poweredCities.coerceIn(0, POWER_PAYOUTS.lastIndex)]

    fun step2Threshold(playerCount: Int): Int = when (playerCount.coerceIn(2, 6)) {
        2 -> 10
        3 -> 7
        4 -> 7
        5 -> 6
        else -> 5
    }

    fun resourceCapacityForPlant(
        plant: PowerGridPlant,
        resource: PowerGridResource,
        modules: Set<PowerGridModule>,
    ): Int {
        if (!plant.type.accepts(resource)) return 0
        val base = if (plant.type.isRenewable) 0 else plant.resourceCost * 2
        val warehouse = if (PowerGridModule.ROHSTOFFLAGER in modules) 2 else 0
        return (base + warehouse).coerceAtLeast(0)
    }

    fun storageCapacityForResource(
        player: PowerGridPlayer,
        resource: PowerGridResource,
        modules: Set<PowerGridModule>,
    ): Int = player.plants.sumOf { owned ->
        val plant = PowerGridPlantCatalog.plantById(owned.plantId) ?: return@sumOf 0
        resourceCapacityForPlant(plant, resource, modules)
    }

    fun maxFuelPriceSlots(resource: PowerGridResource): Int = when (resource) {
        PowerGridResource.URANIUM -> 16
        else -> 8
    }

    fun maxFuelPerPriceSlot(resource: PowerGridResource): Int = when (resource) {
        PowerGridResource.URANIUM -> 1
        else -> 3
    }
}

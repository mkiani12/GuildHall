package com.example.games.powergrid.data

import com.example.games.powergrid.model.PowerGridFabledCard
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.model.PowerGridPlant
import com.example.games.powergrid.model.PowerGridPlantType
import com.example.games.powergrid.model.PowerGridResource

/**
 * Complete Power Grid power-plant catalog: base deck 3–50 (skipping #13 for Flux Generator),
 * Power Plant Deck 2 (51–62), Flux Generator (#13), Northern Europe (63–74), and Quebec
 * renewable extras (75–77). Each plant stores resourceCost and production as data.
 */
object PowerGridPlantCatalog {
    private fun p(
        number: Int,
        type: PowerGridPlantType,
        production: Int,
        resourceCost: Int,
        deck: Int = 1,
    ): PowerGridPlant = PowerGridPlant(
        id = "P${number.toString().padStart(2, '0')}",
        number = number,
        type = type,
        production = production,
        resourceCost = resourceCost,
        deck = deck,
    )

    private val basePlants: List<PowerGridPlant> = listOf(
        p(3, PowerGridPlantType.OIL, 1, 2),
        p(4, PowerGridPlantType.COAL, 1, 2),
        p(5, PowerGridPlantType.GARBAGE, 1, 2),
        p(6, PowerGridPlantType.OIL, 1, 1),
        p(7, PowerGridPlantType.OIL, 2, 3),
        p(8, PowerGridPlantType.COAL, 2, 3),
        p(9, PowerGridPlantType.GARBAGE, 2, 3),
        p(10, PowerGridPlantType.OIL, 2, 2),
        p(11, PowerGridPlantType.URANIUM, 1, 1),
        p(12, PowerGridPlantType.COAL, 2, 2),
        p(14, PowerGridPlantType.GARBAGE, 2, 2),
        p(15, PowerGridPlantType.OIL, 3, 3),
        p(16, PowerGridPlantType.COAL, 3, 3),
        p(17, PowerGridPlantType.HYBRID, 2, 2),
        p(18, PowerGridPlantType.WIND, 1, 0),
        p(19, PowerGridPlantType.GARBAGE, 3, 3),
        p(20, PowerGridPlantType.OIL, 3, 2),
        p(21, PowerGridPlantType.COAL, 3, 2),
        p(22, PowerGridPlantType.URANIUM, 2, 1),
        p(23, PowerGridPlantType.HYBRID, 3, 3),
        p(24, PowerGridPlantType.GARBAGE, 4, 4),
        p(25, PowerGridPlantType.COAL, 4, 3),
        p(26, PowerGridPlantType.OIL, 4, 3),
        p(27, PowerGridPlantType.WIND, 2, 0),
        p(28, PowerGridPlantType.URANIUM, 3, 2),
        p(29, PowerGridPlantType.HYBRID, 4, 3),
        p(30, PowerGridPlantType.COAL, 4, 2),
        p(31, PowerGridPlantType.OIL, 5, 4),
        p(32, PowerGridPlantType.GARBAGE, 5, 4),
        p(33, PowerGridPlantType.HYBRID, 5, 3),
        p(34, PowerGridPlantType.URANIUM, 4, 2),
        p(35, PowerGridPlantType.SOLAR, 2, 0),
        p(36, PowerGridPlantType.COAL, 5, 3),
        p(37, PowerGridPlantType.OIL, 5, 3),
        p(38, PowerGridPlantType.GARBAGE, 6, 5),
        p(39, PowerGridPlantType.HYBRID, 6, 4),
        p(40, PowerGridPlantType.URANIUM, 5, 3),
        p(41, PowerGridPlantType.WIND, 3, 0),
        p(42, PowerGridPlantType.COAL, 6, 4),
        p(43, PowerGridPlantType.OIL, 6, 4),
        p(44, PowerGridPlantType.GARBAGE, 6, 4),
        p(45, PowerGridPlantType.HYBRID, 6, 3),
        p(46, PowerGridPlantType.SOLAR, 3, 0),
        p(47, PowerGridPlantType.URANIUM, 7, 4),
        p(48, PowerGridPlantType.COAL, 7, 4),
        p(49, PowerGridPlantType.OIL, 7, 4),
        p(50, PowerGridPlantType.HYBRID, 7, 4),
    )

    private val deck2Plants: List<PowerGridPlant> = listOf(
        p(51, PowerGridPlantType.COAL, 7, 3, deck = 2),
        p(52, PowerGridPlantType.OIL, 7, 3, deck = 2),
        p(53, PowerGridPlantType.GARBAGE, 7, 4, deck = 2),
        p(54, PowerGridPlantType.HYBRID, 7, 3, deck = 2),
        p(55, PowerGridPlantType.URANIUM, 7, 3, deck = 2),
        p(56, PowerGridPlantType.WIND, 4, 0, deck = 2),
        p(57, PowerGridPlantType.SOLAR, 4, 0, deck = 2),
        p(58, PowerGridPlantType.HYBRID, 8, 4, deck = 2),
        p(59, PowerGridPlantType.URANIUM, 8, 4, deck = 2),
        p(60, PowerGridPlantType.HYBRID, 8, 3, deck = 2),
        p(61, PowerGridPlantType.COAL, 8, 4, deck = 2),
        p(62, PowerGridPlantType.OIL, 8, 4, deck = 2),
    )

    private val fluxGenerator: PowerGridPlant = p(13, PowerGridPlantType.HYBRID, 2, 2, deck = 3)

    private val northernEuropePlants: List<PowerGridPlant> = listOf(
        p(63, PowerGridPlantType.WIND, 3, 0, deck = 4),
        p(64, PowerGridPlantType.WIND, 4, 0, deck = 4),
        p(65, PowerGridPlantType.SOLAR, 3, 0, deck = 4),
        p(66, PowerGridPlantType.SOLAR, 4, 0, deck = 4),
        p(67, PowerGridPlantType.HYBRID, 6, 3, deck = 4),
        p(68, PowerGridPlantType.HYBRID, 7, 4, deck = 4),
        p(69, PowerGridPlantType.COAL, 6, 3, deck = 4),
        p(70, PowerGridPlantType.OIL, 6, 3, deck = 4),
        p(71, PowerGridPlantType.GARBAGE, 6, 4, deck = 4),
        p(72, PowerGridPlantType.URANIUM, 5, 2, deck = 4),
        p(73, PowerGridPlantType.WIND, 5, 0, deck = 4),
        p(74, PowerGridPlantType.SOLAR, 5, 0, deck = 4),
    )

    private val quebecRenewables: List<PowerGridPlant> = listOf(
        p(75, PowerGridPlantType.WIND, 4, 0, deck = 5),
        p(76, PowerGridPlantType.SOLAR, 4, 0, deck = 5),
        p(77, PowerGridPlantType.WIND, 5, 0, deck = 5),
    )

    val allPlants: List<PowerGridPlant> = (
        basePlants + fluxGenerator + deck2Plants + northernEuropePlants + quebecRenewables
        ).sortedBy { it.number }

    private val byId: Map<String, PowerGridPlant> = allPlants.associateBy { it.id }

    fun plantById(id: String): PowerGridPlant? = byId[id]

    /**
     * Builds the plant deck: keeps the opening market (3..10) sorted up front, deterministically
     * shuffles the draw stack with [seed], and places the Step 3 card at the bottom.
     */
    fun buildDeck(
        map: PowerGridMap,
        modules: Set<PowerGridModule>,
        seed: Long = 0L,
    ): List<String> {
        val rules = PowerGridMapCatalog.specFor(map).rules
        val selected = buildList {
            addAll(basePlants)
            if (PowerGridModule.FLUX_GENERATOR in modules) add(fluxGenerator)
            if (PowerGridModule.POWER_PLANT_DECK_2 in modules) addAll(deck2Plants)
            if (rules.extraNorthernPlants) addAll(northernEuropePlants)
            if (rules.extraRenewablePlants) addAll(quebecRenewables)
        }
            .filterNot { rules.omitPlant29 && it.number == 29 }
            .filterNot { rules.noUranium && it.type == PowerGridPlantType.URANIUM }
            .sortedBy { it.number }
            .map { it.id }
        val openingSize = (rules.marketCurrentSize + rules.marketFutureSize).coerceAtMost(selected.size)
        val opening = selected.take(openingSize)
        val drawPool = selected.drop(openingSize).toMutableList()
        drawPool.shuffle(kotlin.random.Random(seed))
        val deck = mutableListOf<String>()
        deck.addAll(opening)
        deck.addAll(drawPool)
        deck.add(PowerGridPlant.STEP3_CARD_ID)
        return deck
    }

    /** Fabled legacy chapters; one is drawn at setup when the Fabled module is enabled. */
    val fabledCards: List<PowerGridFabledCard> = listOf(
        PowerGridFabledCard(
            id = "copper_boom",
            titleEn = "Copper Boom",
            titleFa = "رونق مس",
            descEn = "Every connection costs 1 Elektro less.",
            descFa = "هر اتصال ۱ الکترو ارزان‌تر است.",
            connectionCostDelta = -1,
        ),
        PowerGridFabledCard(
            id = "coal_windfall",
            titleEn = "Coal Windfall",
            titleFa = "ذخیره زغال",
            descEn = "Coal replenishes 1 extra unit each round.",
            descFa = "هر دور ۱ واحد زغال‌سنگ بیشتر بازپُر می‌شود.",
            coalReplenishDelta = 1,
        ),
        PowerGridFabledCard(
            id = "nuclear_dawn",
            titleEn = "Nuclear Dawn",
            titleFa = "طلوع هسته‌ای",
            descEn = "Uranium replenishes 1 extra unit each round and players start with 4 extra Elektro.",
            descFa = "هر دور ۱ اورانیوم بیشتر بازپُر می‌شود و بازیکنان ۴ الکترو بیشتر شروع می‌کنند.",
            uraniumReplenishDelta = 1,
            startingMoneyDelta = 4,
        ),
        PowerGridFabledCard(
            id = "tight_grid",
            titleEn = "Tight Grid",
            titleFa = "شبکه تنگ",
            descEn = "Every connection costs 1 Elektro more, but players start with 6 extra Elektro.",
            descFa = "هر اتصال ۱ الکترو گران‌تر است، اما بازیکنان ۶ الکترو بیشتر شروع می‌کنند.",
            connectionCostDelta = 1,
            startingMoneyDelta = 6,
        ),
        PowerGridFabledCard(
            id = "investors_charter",
            titleEn = "Investor's Charter",
            titleFa = "منشور سرمایه‌گذار",
            descEn = "Players start with 10 extra Elektro.",
            descFa = "بازیکنان ۱۰ الکترو بیشتر شروع می‌کنند.",
            startingMoneyDelta = 10,
        ),
        PowerGridFabledCard(
            id = "auction_fever",
            titleEn = "Auction Fever",
            titleFa = "تب مزایده",
            descEn = "Every power plant's minimum bid is 1 Elektro lower.",
            descFa = "حداقل قیمت پایه هر نیروگاه ۱ الکترو کمتر است.",
            auctionDiscount = 1,
        ),
    )

    fun fabledCardById(id: String?): PowerGridFabledCard? =
        id?.let { target -> fabledCards.firstOrNull { it.id == target } }
}

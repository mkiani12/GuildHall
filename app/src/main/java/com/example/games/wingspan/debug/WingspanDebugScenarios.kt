package com.example.games.wingspan.debug

import com.example.games.wingspan.data.WingspanCatalog
import com.example.games.wingspan.engine.WingspanEngine
import com.example.games.wingspan.model.BonusCard
import com.example.games.wingspan.model.FoodType
import com.example.games.wingspan.model.GoalScoringMode
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.PlacedBird
import com.example.games.wingspan.model.RoundGoal
import com.example.games.wingspan.model.RoundGoalType
import com.example.games.wingspan.model.SeatConfig
import com.example.games.wingspan.model.WingspanExpansion
import com.example.games.wingspan.model.WingspanMatchState
import com.example.games.wingspan.model.WingspanPlayer
import kotlin.random.Random

data class WingspanDebugScenarioInfo(
    val id: String,
    val titleEn: String,
    val titleFa: String,
    val summaryEn: String,
    val summaryFa: String,
    val group: String,
)

data class WingspanDebugScenario(
    val info: WingspanDebugScenarioInfo,
    val state: WingspanMatchState,
)

/**
 * Deterministic scenario fixtures for Wingspan debug mode, emulator deep links and tests.
 * All scenarios are built directly (no waiting on random automation) and cached per session.
 */
object WingspanDebugScenarios {
    const val GROUP_FULL = "FULL"
    const val GROUP_ROUNDS = "ROUNDS"
    const val GROUP_BOARDS = "BOARDS"
    const val GROUP_ENDINGS = "ENDINGS"
    const val GROUP_EDGE = "EDGE"

    val groups: List<String> = listOf(GROUP_FULL, GROUP_ROUNDS, GROUP_BOARDS, GROUP_ENDINGS, GROUP_EDGE)

    private val SEAT_COLORS = listOf(
        0xFF2F7D5BL, 0xFFC17A3AL, 0xFF3D7EA6L, 0xFF9C4A63L, 0xFFB08A2EL,
    )

    private val staticInfos: List<WingspanDebugScenarioInfo> = listOf(
        WingspanDebugScenarioInfo(
            "full_game_base_2p", "Full Game — Base, 2 Players", "بازی کامل — پایه، ۲ نفره",
            "A fresh base-game table (you + one smart bot) for a complete 4-round playthrough.",
            "میز تازه بازی پایه (شما + یک ربات هوشمند) برای یک بازی کامل ۴ دوره‌ای.", GROUP_FULL,
        ),
        WingspanDebugScenarioInfo(
            "full_game_all_4p", "Full Game — All Expansions, 4 Players", "بازی کامل — همه بسته‌ها، ۴ نفره",
            "Fresh table with European, Oceania, Asia and Americas enabled and three smart bots.",
            "میز تازه با بسته‌های اروپا، اقیانوسیه، آسیا و آمریکا و سه ربات هوشمند.", GROUP_FULL,
        ),
        WingspanDebugScenarioInfo(
            "full_game_solo_all", "Full Game — Solo, All Expansions", "بازی کامل — تک‌نفره، همه بسته‌ها",
            "One human seat with all four expansions enabled.",
            "یک صندلی انسانی با هر چهار بسته الحاقی فعال.", GROUP_FULL,
        ),
        WingspanDebugScenarioInfo(
            "round1_last_turn", "Round 1 — Final Turn (Round-End Trigger)", "دور ۱ — آخرین نوبت (پایان دور)",
            "Forest and grassland boards built; one action ends round 1 and starts round 2.",
            "تخته جنگل و چمنزار ساخته شده؛ یک اقدام دور ۱ را تمام و دور ۲ را شروع می‌کند.", GROUP_ROUNDS,
        ),
        WingspanDebugScenarioInfo(
            "round2_developed_base", "Round 2 — Developed Base Board", "دور ۲ — تخته توسعه‌یافته پایه",
            "Three birds per habitat, eggs, cached food and a full hand on a base-game table.",
            "سه پرنده در هر زیستگاه، تخم، غذای ذخیره و دست کامل در میز پایه.", GROUP_ROUNDS,
        ),
        WingspanDebugScenarioInfo(
            "round4_final_showdown", "Round 4 — Final Showdown (End Game)", "دور ۴ — نبرد نهایی (پایان بازی)",
            "All expansions, developed boards, nectar majorities and bonus cards; one action ends the match.",
            "همه بسته‌ها، تخته‌های توسعه‌یافته، اکثریت شهد و کارت‌های امتیاز؛ یک اقدام بازی را تمام می‌کند.", GROUP_ROUNDS,
        ),
        WingspanDebugScenarioInfo(
            "all_expansions_midgame", "All Expansions — Mid-Game Table", "همه بسته‌ها — میانه بازی",
            "Four populated player boards with star nests, nectar, cached food and tucked cards.",
            "چهار تخته پر بازیکن با آشیانه ستاره‌ای، شهد، غذای ذخیره و کارت‌های جاسازی‌شده.", GROUP_BOARDS,
        ),
        WingspanDebugScenarioInfo(
            "food_eggs_optional_slots", "Board — 2-Bird Rows (Optional +1 Slots)", "تخته — ردیف‌های ۲ پرنده (پاداش +۱)",
            "Two birds in every habitat so all three optional +1 actions are available.",
            "دو پرنده در هر زیستگاه تا هر سه اقدام اختیاری +۱ در دسترس باشند.", GROUP_BOARDS,
        ),
        WingspanDebugScenarioInfo(
            "played_powers_midround", "Board — Power Triggers Showcase", "تخته — نمایش قدرت‌ها",
            "Brown, teal and white powers already in play for activation and round-end testing.",
            "قدرت‌های قهوه‌ای، فیروزه‌ای و سفید برای آزمایش فعال‌سازی و پایان دور.", GROUP_BOARDS,
        ),
        WingspanDebugScenarioInfo(
            "edge_empty_hand_no_birds", "Edge — Empty Hand, No Birds", "حالت مرزی — دست خالی، بدون پرنده",
            "No birds on the table, empty hand and empty food; tests disabled states and hints.",
            "بدون پرنده روی میز، دست و غذای خالی؛ آزمایش حالت‌های غیرفعال و راهنماها.", GROUP_EDGE,
        ),
        WingspanDebugScenarioInfo(
            "edge_full_forest_row", "Edge — Full Forest Row", "حالت مرزی — ردیف جنگل پر",
            "Five forest birds already placed and a forest-only bird in hand.",
            "پنج پرنده جنگلی چیده شده و یک پرنده فقط-جنگلی در دست.", GROUP_EDGE,
        ),
        WingspanDebugScenarioInfo(
            "edge_empty_tray_and_deck", "Edge — Empty Tray & Deck", "حالت مرزی — سینی و دسته خالی",
            "Tray, deck and discard all empty; drawing must still use the safe fallback.",
            "سینی، دسته و زیردستی خالی؛ کشیدن کارت باید با جایگزین امن کار کند.", GROUP_EDGE,
        ),
        WingspanDebugScenarioInfo(
            "game_over_base", "Ending — Completed Base Game", "پایان — بازی پایه تمام‌شده",
            "A finished base-game match with standings and full end-game dialog.",
            "یک بازی پایه تمام‌شده با رده‌بندی و دیالوگ کامل پایان بازی.", GROUP_ENDINGS,
        ),
        WingspanDebugScenarioInfo(
            "game_over_all_expansions", "Ending — Completed All-Expansions Game", "پایان — بازی تمام‌شده همه بسته‌ها",
            "A finished 4-player, all-expansions match including nectar and Duet scoring.",
            "یک بازی تمام‌شده ۴ نفره با همه بسته‌ها شامل شهد و امتیاز دوئت.", GROUP_ENDINGS,
        ),
    )

    val allInfos: List<WingspanDebugScenarioInfo> get() = staticInfos

    fun info(id: String): WingspanDebugScenarioInfo? = staticInfos.firstOrNull { it.id == id }

    fun infosForGroup(group: String): List<WingspanDebugScenarioInfo> =
        if (group == "ALL") staticInfos else staticInfos.filter { it.group == group }

    private val cache = mutableMapOf<String, WingspanDebugScenario?>()

    fun build(id: String): WingspanDebugScenario? = synchronized(cache) {
        cache.getOrPut(id) { create(id) }
    }

    fun resetCacheForTests() {
        synchronized(cache) { cache.clear() }
    }

    private fun create(id: String): WingspanDebugScenario? {
        val info = info(id) ?: return null
        val state = when (id) {
            "full_game_base_2p" -> fresh(id, emptySet(), 2, seed = 1101L)
            "full_game_all_4p" -> fresh(id, WingspanExpansion.entries.toSet(), 4, seed = 2202L)
            "full_game_solo_all" -> fresh(id, WingspanExpansion.entries.toSet(), 1, seed = 3303L)
            "round1_last_turn" -> round1LastTurn()
            "round2_developed_base" -> round2DevelopedBase()
            "round4_final_showdown" -> round4FinalShowdown()
            "all_expansions_midgame" -> allExpansionsMidgame()
            "food_eggs_optional_slots" -> foodEggsOptionalSlots()
            "played_powers_midround" -> playedPowersMidround()
            "edge_empty_hand_no_birds" -> edgeEmptyHandNoBirds()
            "edge_full_forest_row" -> edgeFullForestRow()
            "edge_empty_tray_and_deck" -> edgeEmptyTrayAndDeck()
            "game_over_base" -> {
                val start = fresh("game_over_base", emptySet(), 2, seed = 5505L).let { s ->
                    s.copy(players = s.players.map { it.copy(isBot = true) })
                }
                WingspanDebugRunner.simulateToEnd(start, source = "scenario_game_over_base").state
            }
            "game_over_all_expansions" -> {
                val start = fresh("game_over_all_exp", WingspanExpansion.entries.toSet(), 4, seed = 6606L).let { s ->
                    s.copy(players = s.players.map { it.copy(isBot = true) })
                }
                WingspanDebugRunner.simulateToEnd(start, source = "scenario_game_over_all").state
            }
            else -> null
        } ?: return null
        val needsSanitize = id !in setOf(
            "full_game_base_2p", "full_game_all_4p", "full_game_solo_all",
            "game_over_base", "game_over_all_expansions", "edge_empty_tray_and_deck",
        )
        val finalState = if (needsSanitize) sanitizeUniqueCards(state) else state
        return WingspanDebugScenario(info, finalState)
    }

    /**
     * Fixture boards are assembled by overriding hands/boards on a fresh match, which can leave
     * duplicate physical card ids in the deck or tray. Rebuild the tray/deck from unused cards so
     * debug scenarios never draw a second copy of a bird already in a hand or on a board.
     */
    private fun sanitizeUniqueCards(state: WingspanMatchState): WingspanMatchState {
        val pool = WingspanCatalog.allBirdIdsFor(state.expansions)
        val used = mutableSetOf<String>()
        state.players.forEach { p ->
            Habitat.entries.forEach { h -> p.row(h).forEach { pb -> used.add(pb.cardId) } }
        }
        val newPlayers = state.players.map { p ->
            val newHand = mutableListOf<String>()
            for (id in p.hand) {
                if (used.add(id)) newHand.add(id)
            }
            // Top up hands if a duplicate was removed and unused cards are available.
            val fillers = pool.filter { it !in used }
            for (id in fillers) {
                if (newHand.size >= p.hand.size) break
                if (used.add(id)) newHand.add(id)
            }
            p.copy(hand = newHand)
        }
        val newTray = mutableListOf<String>()
        for (id in state.tray) {
            if (newTray.size < state.traySize && used.add(id)) newTray.add(id)
        }
        val remaining = pool.filter { it !in used }
        var cursor = 0
        while (newTray.size < state.traySize && cursor < remaining.size) {
            val id = remaining[cursor++]
            if (used.add(id)) newTray.add(id)
        }
        val newDeck = pool.filter { it !in used }.shuffled(Random(state.seed * 31L + 17L))
        return state.copy(players = newPlayers, tray = newTray, deck = newDeck, discard = emptyList())
    }

    // ------------------------------------------------------------------
    // Fixture helpers
    // ------------------------------------------------------------------

    private fun seat(index: Int, id: String, name: String, bot: Boolean): SeatConfig = SeatConfig(
        id = id,
        name = name,
        avatarId = (index * 6) % 30,
        colorHex = SEAT_COLORS[index % SEAT_COLORS.size],
        isBot = bot,
        botLevel = 2,
    )

    private fun fresh(
        id: String,
        expansions: Set<WingspanExpansion>,
        playerCount: Int,
        seed: Long,
    ): WingspanMatchState {
        val names = listOf("Naturalist", "Aria", "Bram", "Cora", "Dax")
        val seats = List(playerCount) { i ->
            seat(
                index = i,
                id = if (i == 0) "debug_p1" else "debug_bot$i",
                name = names[i % names.size],
                bot = i != 0,
            )
        }
        return WingspanEngine.createMatch(
            matchId = "debug_$id",
            seed = seed,
            expansions = expansions,
            seats = seats,
        )
    }

    private fun pb(
        id: String,
        cardId: String,
        eggs: Int = 0,
        cached: Int = 0,
        tucked: Int = 0,
    ): PlacedBird = PlacedBird(id = id, cardId = cardId, eggs = eggs, cachedFood = cached, tuckedCards = tucked)

    private fun rows(
        forest: List<PlacedBird> = emptyList(),
        grassland: List<PlacedBird> = emptyList(),
        wetland: List<PlacedBird> = emptyList(),
    ): Map<Habitat, List<PlacedBird>> = mapOf(
        Habitat.FOREST to forest,
        Habitat.GRASSLAND to grassland,
        Habitat.WETLAND to wetland,
    )

    private fun bonus(id: String): BonusCard =
        (WingspanCatalog.BASE_BONUS_CARDS + WingspanCatalog.EXPANSION_BONUS_CARDS).first { it.id == id }

    private fun food(vararg pairs: Pair<FoodType, Int>): Map<FoodType, Int> = pairs.toMap()

    private fun goals(
        round1: RoundGoalType = RoundGoalType.BIRDS_IN_FOREST,
        round2: RoundGoalType = RoundGoalType.TOTAL_BIRDS,
        round3: RoundGoalType = RoundGoalType.NEST_BOWL,
        round4: RoundGoalType = RoundGoalType.TOTAL_BIRDS,
    ): List<RoundGoal> = listOf(
        RoundGoal(round1, GoalScoringMode.GREEN_MAJORITY),
        RoundGoal(round2, GoalScoringMode.BLUE_PER_TARGET),
        RoundGoal(round3, GoalScoringMode.GREEN_MAJORITY),
        RoundGoal(round4, GoalScoringMode.GREEN_MAJORITY),
    )

    private fun baseTwoPlayer(id: String, seed: Long): WingspanMatchState =
        fresh(id, emptySet(), 2, seed)

    // ------------------------------------------------------------------
    // Scenarios
    // ------------------------------------------------------------------

    private fun round1LastTurn(): WingspanMatchState {
        val base = baseTwoPlayer("round1_last_turn", 4404L)
        val p1 = base.players[0].copy(
            hand = listOf("blue_jay", "wood_duck", "bald_eagle", "ruby_throated_hummingbird"),
            food = food(
                FoodType.INVERTEBRATE to 2,
                FoodType.SEED to 2,
                FoodType.FISH to 2,
                FoodType.FRUIT to 2,
                FoodType.RODENT to 1,
            ),
            bonusCard = bonus("bonus_forest"),
            birds = rows(
                forest = listOf(
                    pb("r1_f0", "american_robin", eggs = 1),
                    pb("r1_f1", "black_capped_chickadee", eggs = 1),
                ),
                grassland = listOf(
                    pb("r1_g0", "american_goldfinch", eggs = 2),
                    pb("r1_g1", "wild_turkey", eggs = 1),
                ),
                wetland = listOf(
                    pb("r1_w0", "mallard", eggs = 1),
                    pb("r1_w1", "tree_swallow", eggs = 1),
                ),
            ),
            turnsTakenThisRound = 7,
            roundGoalPoints = 0,
        )
        val p2 = base.players[1].copy(
            hand = listOf("osprey", "american_crow"),
            food = food(FoodType.INVERTEBRATE to 1, FoodType.FISH to 1, FoodType.FRUIT to 1),
            bonusCard = bonus("bonus_wetland"),
            birds = rows(
                forest = listOf(
                    pb("r1_b_f0", "blue_jay", eggs = 2),
                    pb("r1_b_f1", "downy_woodpecker", eggs = 1),
                    pb("r1_b_f2", "ruby_crowned_kinglet", eggs = 1),
                ),
                grassland = listOf(pb("r1_b_g0", "mourning_dove", eggs = 1)),
                wetland = listOf(pb("r1_b_w0", "belted_kingfisher", eggs = 0)),
            ),
            turnsTakenThisRound = 8,
        )
        return base.copy(
            players = listOf(p1, p2),
            round = 1,
            roundGoals = goals(
                round1 = RoundGoalType.BIRDS_IN_FOREST,
                round2 = RoundGoalType.TOTAL_BIRDS,
                round3 = RoundGoalType.NEST_BOWL,
                round4 = RoundGoalType.TOTAL_BIRDS,
            ),
            firstPlayerIndex = 0,
            currentPlayerIndex = 0,
            actionCounter = 15,
        )
    }

    private fun round2DevelopedBase(): WingspanMatchState {
        val base = baseTwoPlayer("round2_developed_base", 5505L)
        val p1 = base.players[0].copy(
            hand = listOf(
                "bald_eagle", "wood_duck", "common_raven", "downy_woodpecker",
                "ruby_throated_hummingbird",
            ),
            food = food(
                FoodType.INVERTEBRATE to 2,
                FoodType.SEED to 2,
                FoodType.FISH to 2,
                FoodType.FRUIT to 2,
                FoodType.RODENT to 1,
            ),
            bonusCard = bonus("bonus_forest"),
            birds = rows(
                forest = listOf(
                    pb("r2_f0", "american_robin", eggs = 1),
                    pb("r2_f1", "blue_jay", eggs = 2),
                    pb("r2_f2", "red_tailed_hawk", eggs = 0),
                ),
                grassland = listOf(
                    pb("r2_g0", "american_goldfinch", eggs = 3),
                    pb("r2_g1", "mourning_dove", eggs = 1),
                    pb("r2_g2", "barn_owl", eggs = 1),
                ),
                wetland = listOf(
                    pb("r2_w0", "great_blue_heron", eggs = 0, cached = 1),
                    pb("r2_w1", "mallard", eggs = 2),
                    pb("r2_w2", "belted_kingfisher", eggs = 1, cached = 1),
                ),
            ),
            turnsTakenThisRound = 2,
            roundGoalPoints = 5,
        )
        val p2 = base.players[1].copy(
            hand = listOf("osprey", "common_raven", "ruby_crowned_kinglet"),
            food = food(FoodType.INVERTEBRATE to 1, FoodType.SEED to 1, FoodType.FISH to 2),
            bonusCard = bonus("bonus_wetland"),
            birds = rows(
                forest = listOf(
                    pb("r2_b_f0", "black_capped_chickadee", eggs = 2),
                    pb("r2_b_f1", "ruby_crowned_kinglet", eggs = 1),
                ),
                grassland = listOf(
                    pb("r2_b_g0", "american_goldfinch", eggs = 1),
                    pb("r2_b_g1", "red_winged_blackbird", eggs = 1),
                ),
                wetland = listOf(
                    pb("r2_b_w0", "tree_swallow", eggs = 1),
                    pb("r2_b_w1", "song_sparrow", eggs = 1),
                ),
            ),
            turnsTakenThisRound = 2,
            roundGoalPoints = 2,
        )
        return base.copy(
            players = listOf(p1, p2),
            round = 2,
            roundGoals = goals(
                round1 = RoundGoalType.BIRDS_IN_FOREST,
                round2 = RoundGoalType.EGGS_IN_GRASSLAND,
                round3 = RoundGoalType.NEST_BOWL,
                round4 = RoundGoalType.TOTAL_BIRDS,
            ),
            firstPlayerIndex = 0,
            currentPlayerIndex = 0,
            actionCounter = 24,
        )
    }

    private fun round4FinalShowdown(): WingspanMatchState {
        val base = fresh("round4_final_showdown", WingspanExpansion.entries.toSet(), 2, seed = 7707L)
        val p1 = base.players[0].copy(
            hand = listOf("bald_eagle", "toco_toucan", "blue_jay", "common_raven"),
            food = food(
                FoodType.INVERTEBRATE to 2,
                FoodType.SEED to 2,
                FoodType.FISH to 2,
                FoodType.FRUIT to 2,
                FoodType.RODENT to 1,
                FoodType.NECTAR to 2,
            ),
            bonusCard = bonus("bonus_bowl"),
            birds = rows(
                forest = listOf(
                    pb("r4_f0", "european_robin", eggs = 2),
                    pb("r4_f1", "scarlet_macaw", eggs = 1),
                    pb("r4_f2", "superb_lyrebird", eggs = 0, tucked = 1),
                    pb("r4_f3", "indian_peafowl", eggs = 1),
                ),
                grassland = listOf(
                    pb("r4_g0", "american_goldfinch", eggs = 2),
                    pb("r4_g1", "kea", eggs = 1),
                    pb("r4_g2", "barn_swallow", eggs = 1, cached = 1),
                ),
                wetland = listOf(
                    pb("r4_w0", "black_swan", eggs = 1),
                    pb("r4_w1", "red_crowned_crane", eggs = 0, cached = 1),
                    pb("r4_w2", "american_flamingo", eggs = 1),
                ),
            ),
            nectarSpent = mapOf(Habitat.FOREST to 2, Habitat.GRASSLAND to 1, Habitat.WETLAND to 1),
            turnsTakenThisRound = 4,
            roundGoalPoints = 12,
        )
        val p2 = base.players[1].copy(
            hand = listOf("osprey", "white_stork", "common_kingfisher"),
            food = food(FoodType.INVERTEBRATE to 1, FoodType.FISH to 1, FoodType.FRUIT to 1, FoodType.NECTAR to 1),
            bonusCard = bonus("bonus_platform"),
            birds = rows(
                forest = listOf(
                    pb("r4_b_f0", "great_hornbill", eggs = 1),
                    pb("r4_b_f1", "tawny_owl", eggs = 1),
                    pb("r4_b_f2", "morepork", eggs = 0),
                ),
                grassland = listOf(
                    pb("r4_b_g0", "common_kestrel", eggs = 2),
                    pb("r4_b_g1", "wild_turkey", eggs = 1),
                ),
                wetland = listOf(
                    pb("r4_b_w0", "grey_heron", eggs = 1, cached = 1),
                    pb("r4_b_w1", "magnificent_frigatebird", eggs = 1),
                    pb("r4_b_w2", "oriental_stork", eggs = 0, cached = 1),
                ),
            ),
            nectarSpent = mapOf(Habitat.FOREST to 1, Habitat.GRASSLAND to 3, Habitat.WETLAND to 0),
            turnsTakenThisRound = 5,
            roundGoalPoints = 9,
        )
        return base.copy(
            players = listOf(p1, p2),
            round = 4,
            roundGoals = goals(
                round1 = RoundGoalType.NEST_CAVITY,
                round2 = RoundGoalType.TOTAL_BIRDS,
                round3 = RoundGoalType.BIRDS_IN_WETLAND,
                round4 = RoundGoalType.TOTAL_BIRDS,
            ),
            firstPlayerIndex = 0,
            currentPlayerIndex = 0,
            actionCounter = 86,
        )
    }

    private fun allExpansionsMidgame(): WingspanMatchState {
        val base = fresh("all_expansions_midgame", WingspanExpansion.entries.toSet(), 4, seed = 8808L)
        val p1 = base.players[0].copy(
            hand = listOf("mandarin_duck", "kea", "scarlet_macaw", "indian_peafowl", "white_stork"),
            food = food(
                FoodType.INVERTEBRATE to 2,
                FoodType.SEED to 2,
                FoodType.FISH to 1,
                FoodType.FRUIT to 3,
                FoodType.RODENT to 1,
                FoodType.NECTAR to 2,
            ),
            bonusCard = bonus("bonus_star_nest"),
            birds = rows(
                forest = listOf(
                    pb("m_f0", "european_robin", eggs = 1),
                    pb("m_f1", "tui", eggs = 1),
                    pb("m_f2", "rainbow_lorikeet", eggs = 0),
                    pb("m_f3", "harpy_eagle", eggs = 0, cached = 1),
                ),
                grassland = listOf(
                    pb("m_g0", "kea", eggs = 2),
                    pb("m_g1", "barn_swallow", eggs = 1),
                    pb("m_g2", "white_faced_heron", eggs = 1, tucked = 1),
                ),
                wetland = listOf(
                    pb("m_w0", "black_swan", eggs = 2),
                    pb("m_w1", "red_crowned_crane", eggs = 0, cached = 1),
                    pb("m_w2", "magnificent_frigatebird", eggs = 1),
                ),
            ),
            nectarSpent = mapOf(Habitat.FOREST to 2, Habitat.GRASSLAND to 0, Habitat.WETLAND to 1),
            turnsTakenThisRound = 1,
            roundGoalPoints = 7,
        )
        val p2 = base.players[1].copy(
            hand = listOf("azure_winged_magpie", "common_kestrel"),
            food = food(FoodType.SEED to 2, FoodType.INVERTEBRATE to 1, FoodType.NECTAR to 1),
            bonusCard = bonus("bonus_grassland"),
            birds = rows(
                forest = listOf(
                    pb("m_b1_f0", "azure_winged_magpie", eggs = 1),
                    pb("m_b1_f1", "australian_king_parrot", eggs = 0),
                ),
                grassland = listOf(
                    pb("m_b1_g0", "indian_peafowl", eggs = 2),
                    pb("m_b1_g1", "red_junglefowl", eggs = 1),
                    pb("m_b1_g2", "common_kestrel", eggs = 0),
                ),
                wetland = listOf(
                    pb("m_b1_w0", "mandarin_duck", eggs = 1),
                    pb("m_b1_w1", "white_faced_heron", eggs = 1, cached = 1),
                ),
            ),
            nectarSpent = mapOf(Habitat.FOREST to 1, Habitat.GRASSLAND to 2, Habitat.WETLAND to 0),
            turnsTakenThisRound = 1,
            roundGoalPoints = 4,
        )
        val p3 = base.players[2].copy(
            hand = listOf("osprey", "blue_jay", "great_hornbill"),
            food = food(FoodType.INVERTEBRATE to 1, FoodType.FISH to 2, FoodType.FRUIT to 1),
            bonusCard = bonus("bonus_cavity"),
            birds = rows(
                forest = listOf(
                    pb("m_b2_f0", "great_spotted_woodpecker", eggs = 1),
                    pb("m_b2_f1", "superb_lyrebird", eggs = 0, tucked = 1),
                ),
                grassland = listOf(
                    pb("m_b2_g0", "white_stork", eggs = 1),
                    pb("m_b2_g1", "welcome_swallow", eggs = 1),
                ),
                wetland = listOf(
                    pb("m_b2_w0", "oriental_stork", eggs = 0, cached = 1),
                    pb("m_b2_w1", "australasian_gannet", eggs = 1),
                    pb("m_b2_w2", "black_crowned_night_heron", eggs = 1, cached = 1),
                ),
            ),
            nectarSpent = mapOf(Habitat.FOREST to 0, Habitat.GRASSLAND to 1, Habitat.WETLAND to 2),
            turnsTakenThisRound = 1,
            roundGoalPoints = 6,
        )
        val p4 = base.players[3].copy(
            hand = listOf("toco_toucan", "common_kingfisher"),
            food = food(FoodType.FRUIT to 2, FoodType.INVERTEBRATE to 1, FoodType.SEED to 1),
            bonusCard = bonus("bonus_wetland"),
            birds = rows(
                forest = listOf(
                    pb("m_b3_f0", "green_honeycreeper", eggs = 1),
                    pb("m_b3_f1", "tawny_owl", eggs = 1),
                ),
                grassland = listOf(
                    pb("m_b3_g0", "barn_swallow", eggs = 1),
                    pb("m_b3_g1", "european_goldfinch", eggs = 1),
                ),
                wetland = listOf(
                    pb("m_b3_w0", "white_faced_heron", eggs = 1),
                    pb("m_b3_w1", "grey_heron", eggs = 1, cached = 1),
                    pb("m_b3_w2", "american_flamingo", eggs = 1),
                ),
            ),
            nectarSpent = mapOf(Habitat.FOREST to 1, Habitat.GRASSLAND to 0, Habitat.WETLAND to 1),
            turnsTakenThisRound = 1,
            roundGoalPoints = 3,
        )
        return base.copy(
            players = listOf(p1, p2, p3, p4),
            round = 3,
            roundGoals = goals(
                round1 = RoundGoalType.BIRDS_IN_FOREST,
                round2 = RoundGoalType.BIRDS_IN_GRASSLAND,
                round3 = RoundGoalType.NEST_CAVITY,
                round4 = RoundGoalType.BIRDS_WITH_EGGS,
            ),
            firstPlayerIndex = 0,
            currentPlayerIndex = 0,
            actionCounter = 62,
        )
    }

    private fun foodEggsOptionalSlots(): WingspanMatchState {
        val base = baseTwoPlayer("food_eggs_optional_slots", 9909L)
        val p1 = base.players[0].copy(
            hand = listOf(
                "bald_eagle", "wood_duck", "common_raven", "northern_cardinal",
                "ruby_throated_hummingbird",
            ),
            food = food(
                FoodType.INVERTEBRATE to 3,
                FoodType.SEED to 3,
                FoodType.FISH to 3,
                FoodType.FRUIT to 3,
                FoodType.RODENT to 2,
            ),
            bonusCard = bonus("bonus_bowl"),
            birds = rows(
                forest = listOf(
                    pb("o_f0", "american_robin", eggs = 0),
                    pb("o_f1", "blue_jay", eggs = 0),
                ),
                grassland = listOf(
                    pb("o_g0", "american_goldfinch", eggs = 0),
                    pb("o_g1", "barn_owl", eggs = 0),
                ),
                wetland = listOf(
                    pb("o_w0", "mallard", eggs = 1),
                    pb("o_w1", "osprey", eggs = 0),
                ),
            ),
            turnsTakenThisRound = 0,
            roundGoalPoints = 0,
        )
        val p2 = base.players[1].copy(
            hand = listOf("american_crow", "song_sparrow"),
            food = food(FoodType.INVERTEBRATE to 1, FoodType.SEED to 1),
            bonusCard = bonus("bonus_forest"),
            birds = rows(
                forest = listOf(pb("o_b_f0", "black_capped_chickadee", eggs = 0)),
                grassland = emptyList(),
                wetland = listOf(pb("o_b_w0", "tree_swallow", eggs = 0)),
            ),
            turnsTakenThisRound = 0,
        )
        return base.copy(
            players = listOf(p1, p2),
            round = 1,
            roundGoals = goals(
                round1 = RoundGoalType.BIRDS_WITH_EGGS,
                round2 = RoundGoalType.BIRDS_IN_FOREST,
                round3 = RoundGoalType.EGGS_IN_GRASSLAND,
                round4 = RoundGoalType.TOTAL_BIRDS,
            ),
            firstPlayerIndex = 0,
            currentPlayerIndex = 0,
            actionCounter = 3,
        )
    }

    private fun playedPowersMidround(): WingspanMatchState {
        val base = baseTwoPlayer("played_powers_midround", 1212L)
        val p1 = base.players[0].copy(
            hand = listOf("bald_eagle", "wild_turkey", "ruby_throated_hummingbird", "common_raven"),
            food = food(
                FoodType.INVERTEBRATE to 2,
                FoodType.SEED to 2,
                FoodType.FISH to 2,
                FoodType.FRUIT to 2,
                FoodType.RODENT to 1,
            ),
            bonusCard = bonus("bonus_egg_layer"),
            birds = rows(
                forest = listOf(
                    pb("p_f0", "black_capped_chickadee", eggs = 1),
                    pb("p_f1", "ruby_crowned_kinglet", eggs = 0),
                ),
                grassland = listOf(
                    pb("p_g0", "red_winged_blackbird", eggs = 1),
                    pb("p_g1", "american_goldfinch", eggs = 2),
                ),
                wetland = listOf(
                    pb("p_w0", "great_blue_heron", eggs = 0, cached = 1),
                    pb("p_w1", "mallard", eggs = 1),
                ),
            ),
            turnsTakenThisRound = 1,
            roundGoalPoints = 0,
        )
        val p2 = base.players[1].copy(
            hand = listOf("osprey", "mourning_dove"),
            food = food(FoodType.FISH to 1, FoodType.SEED to 1),
            bonusCard = bonus("bonus_wetland"),
            birds = rows(
                forest = listOf(pb("p_b_f0", "downy_woodpecker", eggs = 0)),
                grassland = listOf(pb("p_b_g0", "wild_turkey", eggs = 1)),
                wetland = listOf(pb("p_b_w0", "belted_kingfisher", eggs = 1)),
            ),
            turnsTakenThisRound = 1,
        )
        return base.copy(
            players = listOf(p1, p2),
            round = 1,
            roundGoals = goals(
                round1 = RoundGoalType.NEST_GROUND,
                round2 = RoundGoalType.EGGS_IN_FOREST,
                round3 = RoundGoalType.BIRDS_IN_WETLAND,
                round4 = RoundGoalType.TOTAL_BIRDS,
            ),
            firstPlayerIndex = 0,
            currentPlayerIndex = 0,
            actionCounter = 5,
        )
    }

    private fun edgeEmptyHandNoBirds(): WingspanMatchState {
        val base = fresh("edge_empty_hand_no_birds", emptySet(), 1, seed = 1313L)
        val p1 = base.players[0].copy(
            hand = emptyList(),
            food = emptyMap(),
            birds = rows(),
            turnsTakenThisRound = 0,
            roundGoalPoints = 0,
        )
        return base.copy(
            players = listOf(p1),
            round = 1,
            roundGoals = goals(),
            firstPlayerIndex = 0,
            currentPlayerIndex = 0,
        )
    }

    private fun edgeFullForestRow(): WingspanMatchState {
        val base = fresh("edge_full_forest_row", emptySet(), 1, seed = 1414L)
        val p1 = base.players[0].copy(
            hand = listOf("blue_jay"),
            food = food(FoodType.SEED to 3, FoodType.INVERTEBRATE to 3),
            bonusCard = bonus("bonus_forest"),
            birds = rows(
                forest = listOf(
                    pb("e_f0", "american_robin", eggs = 1),
                    pb("e_f1", "blue_jay", eggs = 1),
                    pb("e_f2", "black_capped_chickadee", eggs = 2),
                    pb("e_f3", "downy_woodpecker", eggs = 1),
                    pb("e_f4", "red_tailed_hawk", eggs = 0),
                ),
                grassland = emptyList(),
                wetland = emptyList(),
            ),
            turnsTakenThisRound = 0,
            roundGoalPoints = 0,
        )
        return base.copy(
            players = listOf(p1),
            round = 1,
            roundGoals = goals(),
            firstPlayerIndex = 0,
            currentPlayerIndex = 0,
        )
    }

    private fun edgeEmptyTrayAndDeck(): WingspanMatchState {
        val base = fresh("edge_empty_tray_and_deck", emptySet(), 1, seed = 1515L)
        val p1 = base.players[0].copy(
            hand = listOf("mallard", "blue_jay"),
            food = food(FoodType.SEED to 1, FoodType.INVERTEBRATE to 1),
            birds = rows(),
            turnsTakenThisRound = 0,
            roundGoalPoints = 0,
        )
        return base.copy(
            players = listOf(p1),
            deck = emptyList(),
            tray = emptyList(),
            discard = emptyList(),
            round = 1,
            roundGoals = goals(),
            firstPlayerIndex = 0,
            currentPlayerIndex = 0,
        )
    }
}

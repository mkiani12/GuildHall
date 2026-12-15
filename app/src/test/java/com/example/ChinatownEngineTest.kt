package com.example

import com.example.core.achievements.AchievementEvaluator
import com.example.core.achievements.AchievementId
import com.example.core.achievements.LocalAchievementState
import com.example.core.missions.DailyMissionCatalog
import com.example.core.missions.DailyMissionManager
import com.example.core.missions.DailyMissionProgress
import com.example.core.missions.DailyMissionsState
import com.example.core.missions.MissionEvent
import com.example.core.multiplayer.firebase.FirestoreFriendsRepository
import com.example.core.multiplayer.firebase.PlayerProfileRecord
import com.example.core.multiplayer.firebase.RoomChatMessage
import com.example.core.profile.PixelAvatarCatalog
import com.example.core.profile.PlayerNameUtils
import com.example.core.registry.GameCatalog
import com.example.core.registry.GameCategory
import com.example.core.registry.GuildPlayMode
import com.example.games.chinatown.engine.ChinatownBoardLayout
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.engine.ChinatownSmartBotEngine
import com.example.games.chinatown.model.ActionTypes
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.LobbySeat
import com.example.games.chinatown.model.LotState
import com.example.games.chinatown.model.PlayerAction
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.ui.components.computeEndGameSummary
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ChinatownEngineTest {

    private val threeSeats = listOf(
        LobbySeat("p1", "Mei", 0),
        LobbySeat("p2", "Ray", 1),
        LobbySeat("p3", "Lin", 2),
    )

    @Test
    fun guildHallCatalogDefinesFourCategoriesAndHidesEmptyOnes() {
        assertEquals(
            setOf(
                GameCategory.BOARD_GAMES,
                GameCategory.CARDS,
                GameCategory.SHOOTER,
                GameCategory.OTHERS,
            ),
            GameCategory.entries.toSet(),
        )
        // Chinatown 1965 is registered under Board Games with all 3 universal modes
        val chinatown = GameCatalog.gameById(GameCatalog.CHINATOWN_ID)!!
        assertEquals(GameCategory.BOARD_GAMES, chinatown.category)
        assertEquals(
            listOf(GuildPlayMode.NEARBY_LOCAL, GuildPlayMode.PASS_AND_PLAY, GuildPlayMode.ONLINE),
            chinatown.supportedModes,
        )
        // Shelem is registered under Cards
        val shelem = GameCatalog.gameById(GameCatalog.SHELEM_ID)!!
        assertEquals(GameCategory.CARDS, shelem.category)
        // Board Games and Cards are populated; Shooter and Others must stay hidden
        val visible = GameCatalog.nonEmptyCategories()
        assertEquals(listOf(GameCategory.BOARD_GAMES, GameCategory.CARDS), visible)
        assertFalse(GameCatalog.gamesInCategory(GameCategory.CARDS).isEmpty())
        assertTrue(GameCatalog.gamesInCategory(GameCategory.SHOOTER).isEmpty())
        assertTrue(GameCatalog.gamesInCategory(GameCategory.OTHERS).isEmpty())
    }

    @Test
    fun globalPlayerNameUtilsDeduplicatesAcrossAnyGame() {
        data class Seat(val id: String, val displayName: String)
        val seats = listOf(
            Seat("1", "  Nima "),
            Seat("2", "nima"),
            Seat("3", "Sara"),
            Seat("4", ""),
        )
        val result = PlayerNameUtils.deduplicateNames(
            items = seats,
            nameSelector = { it.displayName },
            updater = { seat, updated -> seat.copy(displayName = updated) },
        )
        assertEquals(listOf("Nima 1", "nima 2", "Sara", "Player 4"), result.map { it.displayName })
    }

    @Test
    fun boardHasExactly85LotsAcross6BlocksAndIntraBlockAdjacencyOnly() {
        assertEquals(85, ChinatownBoardLayout.lots.size)
        assertEquals((1..85).toSet(), ChinatownBoardLayout.lotById.keys)
        assertEquals(setOf(1, 2, 3, 4, 5, 6), ChinatownBoardLayout.lots.map { it.blockId }.toSet())
        // Lot 3 (col 3, row 0, Block 1) must NOT be adjacent to Lot 15 (col 4, row 0, Block 2) across Mott St
        assertFalse(15 in ChinatownBoardLayout.neighborsOf(3))
        // Lot 1 (col 1, row 0, Block 1) IS adjacent to Lot 2 (2,0) and Lot 4 (1,1)
        assertTrue(2 in ChinatownBoardLayout.neighborsOf(1))
        assertTrue(4 in ChinatownBoardLayout.neighborsOf(1))
    }

    @Test
    fun shopBagHas90TilesAndOfficialPayoutsMatchRules() {
        assertEquals(12, BusinessType.entries.size)
        assertEquals(90, BusinessType.entries.sumOf { it.tileCount })
        // Official Chinatown distribution: 3 businesses of each maxSize (3, 4, 5, 6), each with maxSize + 3 tiles
        assertEquals(
            mapOf(3 to 3, 4 to 3, 5 to 3, 6 to 3),
            BusinessType.entries.groupingBy { it.maxSize }.eachCount(),
        )
        BusinessType.entries.forEach { biz ->
            assertEquals("Tile count for ${biz.name} must be maxSize + 3", biz.maxSize + 3, biz.tileCount)
        }
        assertEquals(
            setOf(BusinessType.PHOTO_STUDIO, BusinessType.TEA_HOUSE, BusinessType.SEAFOOD),
            BusinessType.entries.filter { it.maxSize == 3 }.toSet(),
        )
        assertEquals(
            setOf(BusinessType.JEWELLERY, BusinessType.TROPICAL_FISH, BusinessType.FLORIST),
            BusinessType.entries.filter { it.maxSize == 4 }.toSet(),
        )
        assertEquals(
            setOf(BusinessType.TAKE_OUT, BusinessType.LAUNDRY, BusinessType.DIM_SUM),
            BusinessType.entries.filter { it.maxSize == 5 }.toSet(),
        )
        assertEquals(
            setOf(BusinessType.ANTIQUES, BusinessType.FACTORY, BusinessType.RESTAURANT),
            BusinessType.entries.filter { it.maxSize == 6 }.toSet(),
        )
        assertEquals(10_000, ChinatownEngine.payoutFor(BusinessType.RESTAURANT, 1))
        assertEquals(40_000, ChinatownEngine.payoutFor(BusinessType.RESTAURANT, 3))
        assertEquals(50_000, ChinatownEngine.payoutFor(BusinessType.TEA_HOUSE, 3))
        assertEquals(50_000, ChinatownEngine.payoutFor(BusinessType.SEAFOOD, 3))
        assertEquals(80_000, ChinatownEngine.payoutFor(BusinessType.FLORIST, 4))
        assertEquals(110_000, ChinatownEngine.payoutFor(BusinessType.LAUNDRY, 5))
        assertEquals(140_000, ChinatownEngine.payoutFor(BusinessType.RESTAURANT, 6))
    }

    @Test
    fun fullYearLoopExecutesAtomicTradeBuildAndIncome() {
        var state = ChinatownEngine.createNewGame("test_1", GameMode.PASS_AND_PLAY, threeSeats, seed = 42L)
        assertEquals(1, state.year)
        assertEquals(GamePhase.DEAL_LOTS, state.phaseEnum())

        // Phase 1: All 3 players keep 5 of 7 dealt lots
        // In Pass-and-Play, business tiles auto-collect straight into TRADE (no separate DRAW_SHOPS step)
        for (p in state.players) {
            val keep = p.dealtLotIds.take(5)
            state = ChinatownEngine.applyAction(
                state,
                PlayerAction("a_keep_${p.id}", p.id, ActionTypes.KEEP_LOTS, keptLotIds = keep)
            ).getOrThrow()
        }
        assertEquals(GamePhase.TRADE, state.phaseEnum())
        assertTrue(state.players.all { it.shopsDrawnThisYear && it.shopHand.size == 5 })

        // Phase 3: P1 proposes cash + lot trade to P2, P2 accepts atomically
        val p1Lot = ChinatownEngine.ownedLotsForPlayer(state, "p1").first().lotId
        val p2Lot = ChinatownEngine.ownedLotsForPlayer(state, "p2").first().lotId
        val offer = TradeOffer(
            offerId = "offer_1",
            fromPlayerId = "p1",
            toPlayerId = "p2",
            offeredCash = 10_000,
            offeredLots = listOf(p1Lot),
            requestedLots = listOf(p2Lot),
        )
        state = ChinatownEngine.applyAction(
            state,
            PlayerAction("a_prop", "p1", ActionTypes.PROPOSE_TRADE, tradeOffer = offer)
        ).getOrThrow()
        state = ChinatownEngine.applyAction(
            state,
            PlayerAction("a_acc", "p2", ActionTypes.RESPOND_TRADE, tradeOfferId = "offer_1", acceptTrade = true)
        ).getOrThrow()

        assertEquals(40_000, state.playerById("p1")!!.cash)
        assertEquals(60_000, state.playerById("p2")!!.cash)
        assertEquals("p2", state.lot(p1Lot).ownerId)
        assertEquals("p1", state.lot(p2Lot).ownerId)

        // Everyone finishes trading -> BUILD phase
        for (p in state.players) {
            state = ChinatownEngine.applyAction(
                state,
                PlayerAction("a_dt_${p.id}", p.id, ActionTypes.TOGGLE_DONE_TRADING, doneFlag = true)
            ).getOrThrow()
        }
        assertEquals(GamePhase.BUILD, state.phaseEnum())

        // P1 builds a shop on p2Lot (which P1 now owns)
        val p1Shop = state.playerById("p1")!!.shopHand.first()
        state = ChinatownEngine.applyAction(
            state,
            PlayerAction("a_bld", "p1", ActionTypes.PLACE_SHOP, targetLotId = p2Lot, shopType = p1Shop)
        ).getOrThrow()
        assertEquals(p1Shop, state.lot(p2Lot).businessType)

        // Everyone finishes building -> INCOME phase credits $10,000 to P1
        for (p in state.players) {
            state = ChinatownEngine.applyAction(
                state,
                PlayerAction("a_db_${p.id}", p.id, ActionTypes.TOGGLE_DONE_BUILDING, doneFlag = true)
            ).getOrThrow()
        }
        assertEquals(GamePhase.INCOME, state.phaseEnum())
        assertEquals(50_000, state.playerById("p1")!!.cash)
        assertEquals(10_000, state.playerById("p1")!!.lastRoundIncome)

        // Advance to Year 2
        state = ChinatownEngine.applyAction(
            state,
            PlayerAction("a_adv", "p1", ActionTypes.ADVANCE_INCOME)
        ).getOrThrow()
        assertEquals(2, state.year)
        assertEquals(GamePhase.DEAL_LOTS, state.phaseEnum())
    }

    @Test
    fun onlineModeKeepsSeparateDrawShopsPhaseBeforeTrade() {
        var state = ChinatownEngine.createNewGame("online_draw_test", GameMode.ONLINE, threeSeats, seed = 42L)
        for (p in state.players) {
            val keep = p.dealtLotIds.take(5)
            state = ChinatownEngine.applyAction(
                state,
                PlayerAction("on_keep_${p.id}", p.id, ActionTypes.KEEP_LOTS, keptLotIds = keep)
            ).getOrThrow()
        }
        // Online mode keeps the explicit DRAW_SHOPS phase
        assertEquals(GamePhase.DRAW_SHOPS, state.phaseEnum())
        assertTrue(state.players.all { !it.shopsDrawnThisYear && it.shopHand.isEmpty() })

        for (p in state.players) {
            state = ChinatownEngine.applyAction(
                state,
                PlayerAction("on_draw_${p.id}", p.id, ActionTypes.DRAW_SHOPS)
            ).getOrThrow()
        }
        assertEquals(GamePhase.TRADE, state.phaseEnum())
        assertTrue(state.players.all { it.shopsDrawnThisYear && it.shopHand.size == 5 })
    }

    @Test
    fun duplicatePlayerNamesAreMarkedSequentiallyWhileUniqueNamesStayUntouched() {
        val rawSeats = listOf(
            LobbySeat("p1", "Ali", 0, avatarId = 3),
            LobbySeat("p2", "ali", 1, avatarId = 7),
            LobbySeat("p3", "Sara", 2, avatarId = 12),
            LobbySeat("p4", "  Ali  ", 3, avatarId = 19),
        )
        val deduped = ChinatownEngine.deduplicateSeatNames(rawSeats)
        assertEquals(listOf("Ali 1", "ali 2", "Sara", "Ali 3"), deduped.map { it.name })

        // Verify createNewGame applies the same deduplication and preserves avatarId
        val game = ChinatownEngine.createNewGame("dedup_test", GameMode.PASS_AND_PLAY, rawSeats, seed = 7L)
        assertEquals(listOf("Ali 1", "ali 2", "Sara", "Ali 3"), game.players.map { it.name })
        assertEquals(listOf(3, 7, 12, 19), game.players.map { it.avatarId })
    }

    @Test
    fun smartBotReplacesLeavingPlayerAndActivelyTradesAndBuilds() {
        var state = ChinatownEngine.createNewGame("bot_test", GameMode.PASS_AND_PLAY, threeSeats, seed = 99L)
        // Player 2 leaves — Smart Bot takes over
        state = ChinatownEngine.replacePlayerWithBot(state, "p2")
        assertTrue(state.playerById("p2")!!.isBot)

        // Phase 1: Human p1 & p3 keep lots, Smart Bot p2 picks its own lots
        for (pid in listOf("p1", "p3")) {
            val keep = state.playerById(pid)!!.dealtLotIds.take(5)
            state = ChinatownEngine.applyAction(
                state,
                PlayerAction("k_$pid", pid, ActionTypes.KEEP_LOTS, keptLotIds = keep)
            ).getOrThrow()
        }
        val botKeepAction = ChinatownSmartBotEngine.nextActionForBot(state, "p2")
        assertEquals(ActionTypes.KEEP_LOTS, botKeepAction?.actionType)
        state = ChinatownEngine.applyAction(state, botKeepAction!!).getOrThrow()
        // Pass-and-Play auto-collects business tiles directly into TRADE
        assertEquals(GamePhase.TRADE, state.phaseEnum())
        assertTrue(state.players.all { it.shopsDrawnThisYear && it.shopHand.size == 5 })

        // Phase 3a: Fair/generous offer to Smart Bot -> bot accepts
        val botLot = ChinatownEngine.ownedLotsForPlayer(state, "p2").first().lotId
        val generousOffer = TradeOffer(
            offerId = "fair_offer",
            fromPlayerId = "p1",
            toPlayerId = "p2",
            offeredCash = 50_000,
            requestedLots = listOf(botLot),
            createdYear = state.year,
        )
        state = ChinatownEngine.applyAction(
            state,
            PlayerAction("prop_fair", "p1", ActionTypes.PROPOSE_TRADE, tradeOffer = generousOffer)
        ).getOrThrow()
        val botFairResponse = ChinatownSmartBotEngine.nextActionForBot(state, "p2")
        assertEquals(ActionTypes.RESPOND_TRADE, botFairResponse?.actionType)
        assertEquals(true, botFairResponse?.acceptTrade)
        state = ChinatownEngine.applyAction(state, botFairResponse!!).getOrThrow()
        assertEquals("p1", state.lot(botLot).ownerId)

        // Phase 3b: Terrible offer to Smart Bot (asking for 2 lots for $0) -> bot declines or counters
        val botRemainingLots = ChinatownEngine.ownedLotsForPlayer(state, "p2").take(2).map { it.lotId }
        val terribleOffer = TradeOffer(
            offerId = "bad_offer",
            fromPlayerId = "p3",
            toPlayerId = "p2",
            offeredCash = 0,
            requestedLots = botRemainingLots,
            createdYear = state.year,
        )
        state = ChinatownEngine.applyAction(
            state,
            PlayerAction("prop_bad", "p3", ActionTypes.PROPOSE_TRADE, tradeOffer = terribleOffer)
        ).getOrThrow()
        val botBadResponse = ChinatownSmartBotEngine.nextActionForBot(state, "p2")
        assertEquals(ActionTypes.RESPOND_TRADE, botBadResponse?.actionType)
        assertEquals(false, botBadResponse?.acceptTrade)
        state = ChinatownEngine.applyAction(state, botBadResponse!!).getOrThrow()

        // Humans finish trading -> bot wraps up trade and enters BUILD
        for (pid in listOf("p1", "p3")) {
            state = ChinatownEngine.applyAction(
                state,
                PlayerAction("dt_$pid", pid, ActionTypes.TOGGLE_DONE_TRADING, doneFlag = true)
            ).getOrThrow()
        }
        var guard = 0
        while (state.phaseEnum() == GamePhase.TRADE && guard < 10) {
            val act = ChinatownSmartBotEngine.nextActionForBot(state, "p2") ?: break
            state = ChinatownEngine.applyAction(state, act).getOrThrow()
            guard++
        }
        assertEquals(GamePhase.BUILD, state.phaseEnum())

        // Phase 4: Smart Bot places shops until done building
        val botBuildFirst = ChinatownSmartBotEngine.nextActionForBot(state, "p2")
        assertEquals(ActionTypes.PLACE_SHOP, botBuildFirst?.actionType)
        state = ChinatownEngine.applyAction(state, botBuildFirst!!).getOrThrow()
        assertTrue(ChinatownEngine.ownedLotsForPlayer(state, "p2").any { it.businessType != null })

        // Restoring human player flips isBot back to false
        state = ChinatownEngine.restoreHumanPlayer(state, "p2")
        assertFalse(state.playerById("p2")!!.isBot)
    }

    @Test
    fun pixelAvatarCatalogHas30Valid32x32CuteDetailedPortraits() {
        val catalog = PixelAvatarCatalog.all
        assertEquals(30, catalog.size)
        assertEquals((0..29).toList(), catalog.map { it.id })
        assertEquals(32, PixelAvatarCatalog.GRID_SIZE)
        catalog.forEach { spec ->
            assertTrue("Avatar ${spec.id} English title blank", spec.titleEn.isNotBlank())
            assertTrue("Avatar ${spec.id} Persian title blank", spec.titleFa.isNotBlank())
            val pixels = PixelAvatarCatalog.renderPixels(spec.id)
            assertEquals("Avatar ${spec.id} must be 32x32 (1024 pixels)", 32 * 32, pixels.size)
            val distinctColors = pixels.toSet().size
            assertTrue(
                "Avatar ${spec.id} ('${spec.titleEn}') should have rich pixel detail (had $distinctColors colors)",
                distinctColors >= 8,
            )
        }
    }

    @Test
    fun achievementEvaluatorUnlocksFirstMonopolyBigSpenderAndMasterTrader() {
        var state = ChinatownEngine.createNewGame("ach_test", GameMode.PASS_AND_PLAY, threeSeats, seed = 11L)
        // Build a complete 3-lot Tea House chain on adjacent plots 1, 2, 3 in Block 1 for p1
        val customLots = state.boardLots.toMutableMap()
        listOf(1, 2, 3).forEach { lotId ->
            customLots[lotId.toString()] = LotState(
                lotId = lotId,
                ownerId = "p1",
                businessType = BusinessType.TEA_HOUSE.name,
            )
        }
        val customPlayers = state.players.map { p ->
            if (p.id == "p1") {
                p.copy(
                    cash = 800_000,
                    dealsClosed = 6,
                    cashSpentInTrades = 120_000,
                    lastRoundIncome = 210_000,
                )
            } else p
        }
        state = state.copy(
            year = 6,
            phase = GamePhase.GAME_OVER.name,
            players = customPlayers,
            boardLots = customLots,
        )

        val firstEval = AchievementEvaluator.evaluateMatchEnd(
            gameState = state,
            targetPlayerIds = setOf("p1"),
            existingState = LocalAchievementState(),
            nowEpochMs = 1_000L,
        )
        val unlockedIds = firstEval.newlyUnlocked.map { it.spec.id }.toSet()
        assertTrue(AchievementId.FIRST_MONOPOLY in unlockedIds)
        assertTrue(AchievementId.BIG_SPENDER in unlockedIds)
        assertTrue(AchievementId.MASTER_TRADER in unlockedIds)
        assertTrue(AchievementId.FIRST_VICTORY in unlockedIds)
        assertTrue(AchievementId.MOTT_STREET_TYCOON in unlockedIds)
        assertTrue(AchievementId.HIGH_ROLLER_YEAR in unlockedIds)
        assertEquals(1, firstEval.updatedState.matchesCompleted)
        assertEquals(1, firstEval.updatedState.totalWins)
        assertEquals(6, firstEval.updatedState.totalDealsClosed)
        assertEquals(120_000, firstEval.updatedState.totalCashSpent)
        assertEquals(1, firstEval.updatedState.totalMonopoliesBuilt)

        // Second identical match should not re-mark First Monopoly as first-time unlock
        val secondEval = AchievementEvaluator.evaluateMatchEnd(
            gameState = state,
            targetPlayerIds = setOf("p1"),
            existingState = firstEval.updatedState,
            nowEpochMs = 2_000L,
        )
        assertTrue(secondEval.newlyUnlocked.isEmpty())
        assertTrue(secondEval.matchMilestones.any { it.spec.id == AchievementId.FIRST_MONOPOLY && !it.isFirstTimeUnlock })
        assertEquals(2, secondEval.updatedState.matchesCompleted)
    }

    @Test
    fun endGameSummaryComputesWinnerStatsTieBreakersAndCrownJewel() {
        var state = ChinatownEngine.createNewGame("summary_test", GameMode.PASS_AND_PLAY, threeSeats, seed = 21L)
        val lots = state.boardLots.toMutableMap()
        // p2 builds a completed 3-lot Tea House ($50k/yr) on plots 1,2,3 (Block 1) and owns plot 17 (Block 2)
        listOf(1, 2, 3).forEach { id ->
            lots[id.toString()] = LotState(id, "p2", BusinessType.TEA_HOUSE.name)
        }
        lots["17"] = LotState(17, "p2", BusinessType.FLORIST.name)

        // p1 ties p2 on cash ($620k) but has 0 completed monopolies
        val updatedPlayers = state.players.map { p ->
            when (p.id) {
                "p1" -> p.copy(cash = 620_000, dealsClosed = 3, cashSpentInTrades = 40_000, lastRoundIncome = 80_000)
                "p2" -> p.copy(cash = 620_000, dealsClosed = 5, cashSpentInTrades = 90_000, lastRoundIncome = 60_000, avatarId = 7)
                else -> p.copy(cash = 410_000, dealsClosed = 2, cashSpentInTrades = 20_000, lastRoundIncome = 40_000)
            }
        }
        state = state.copy(year = 6, phase = GamePhase.GAME_OVER.name, players = updatedPlayers, boardLots = lots)

        val summary = computeEndGameSummary(state)
        assertEquals("p2", summary.winner.player.id)
        assertEquals(7, summary.winner.player.avatarId)
        assertEquals(1, summary.winner.rank)
        assertTrue(summary.isCashTie)
        assertEquals(0, summary.leadOverSecond)
        assertEquals(1, summary.winner.completedMonopolies)
        assertEquals(4, summary.winner.ownedPlots)
        assertEquals(2, summary.winner.distinctBlocks)
        assertEquals(BusinessType.TEA_HOUSE.name, summary.winner.crownJewel?.businessType)
        assertEquals(1, summary.totalCompletedMonopolies)
        assertEquals(150_000, summary.totalTradeCashVolume)
        assertEquals(listOf("p2", "p1", "p3"), summary.rankedPlayers.map { it.player.id })
    }

    @Test
    fun dailyMissionsGenerate3DistinctChallengesTrackEventsClaimCoinsAndAwardDailyChest() {
        val day1 = DailyMissionManager.ensureDailyMissions(
            state = DailyMissionsState(),
            dayKey = "2026-11-29",
            seed = 1234L,
        )
        assertEquals(3, day1.missions.size)
        val objectives = day1.missions.mapNotNull { DailyMissionCatalog.byId(it.templateId)?.objectiveType }.toSet()
        assertEquals(3, objectives.size)

        // Reroll once replaces unclaimed missions and locks further rerolls for the day
        val shuffled = DailyMissionManager.rerollUnclaimedMissions(day1, seed = 9999L)
        assertEquals(1, shuffled.rerollCount)
        assertFalse(shuffled.canRerollToday)
        assertEquals(3, shuffled.missions.size)

        // Deterministic board with 3 known missions: win 1 Chinatown, close 2 trades, claim 5 lots
        var state = DailyMissionsState(
            dayKey = "2026-11-29",
            missions = listOf(
                DailyMissionProgress("ct_claim_5_lots"),
                DailyMissionProgress("ct_close_2_trades"),
                DailyMissionProgress("ct_win_1_match"),
            ),
        )

        // Apply real gameplay events
        val afterLots = DailyMissionManager.applyEvent(state, MissionEvent.LotsClaimed(count = 5), dayKey = "2026-11-29")
        assertEquals(listOf("ct_claim_5_lots"), afterLots.newlyCompletedTemplates.map { it.id })
        state = afterLots.updatedState

        state = DailyMissionManager.applyEvent(state, MissionEvent.TradeClosed(cashSpent = 20_000), dayKey = "2026-11-29").updatedState
        assertEquals(1, state.missions[1].progress)
        val afterSecondTrade = DailyMissionManager.applyEvent(state, MissionEvent.TradeClosed(cashSpent = 10_000), dayKey = "2026-11-29")
        assertEquals(listOf("ct_close_2_trades"), afterSecondTrade.newlyCompletedTemplates.map { it.id })
        state = afterSecondTrade.updatedState

        val afterWin = DailyMissionManager.applyEvent(
            state,
            MissionEvent.MatchFinished(won = true, completedMonopolies = 1),
            dayKey = "2026-11-29",
        )
        assertEquals(listOf("ct_win_1_match"), afterWin.newlyCompletedTemplates.map { it.id })
        state = afterWin.updatedState
        assertEquals(3, state.readyToClaimCount)

        // Claim all 3 missions and verify exact coin total (60 + 95 + 160 = 315)
        val (s1, c1) = DailyMissionManager.claimMission(state, "ct_claim_5_lots")!!
        assertEquals(60, c1)
        // Double claim must return null
        assertEquals(null, DailyMissionManager.claimMission(s1, "ct_claim_5_lots"))

        val (s2, c2) = DailyMissionManager.claimMission(s1, "ct_close_2_trades")!!
        assertEquals(95, c2)
        val (s3, c3) = DailyMissionManager.claimMission(s2, "ct_win_1_match")!!
        assertEquals(160, c3)
        assertEquals(315, s3.guildCoins)
        assertTrue(s3.canClaimDailyChest)

        // Claim Daily Chest Bonus (+100 coins -> 415 coins, streak = 1)
        val (s4, bonus) = DailyMissionManager.claimDailyChestBonus(s3, dayKey = "2026-11-29")!!
        assertEquals(100, bonus)
        assertEquals(415, s4.guildCoins)
        assertEquals(1, s4.streakDays)
        assertFalse(s4.canClaimDailyChest)

        // Next calendar day refreshes missions while preserving coins and streak
        val day2 = DailyMissionManager.ensureDailyMissions(s4, dayKey = "2026-11-30", seed = 5555L)
        assertEquals("2026-11-30", day2.dayKey)
        assertEquals(415, day2.guildCoins)
        assertEquals(1, day2.streakDays)
        assertEquals(0, day2.rerollCount)
        assertFalse(day2.dailyBonusClaimed)
        assertTrue(day2.missions.all { it.progress == 0 && !it.claimed })
    }

    @Test
    fun friendsHelpersDeriveStableCodesPairIdsAndPresenceWindow() {
        val codeA1 = FirestoreFriendsRepository.deriveFriendCode("uid_alice_001")
        val codeA2 = FirestoreFriendsRepository.deriveFriendCode("uid_alice_001")
        val codeB = FirestoreFriendsRepository.deriveFriendCode("uid_bob_002")

        assertEquals(6, codeA1.length)
        assertEquals(codeA1, codeA2)
        assertTrue(codeA1.all { it in 'A'..'Z' || it in '0'..'9' })
        assertFalse(codeA1 == codeB)

        val pairAB = FirestoreFriendsRepository.friendshipPairId("uid_alice_001", "uid_bob_002")
        val pairBA = FirestoreFriendsRepository.friendshipPairId("uid_bob_002", "uid_alice_001")
        assertEquals(pairAB, pairBA)

        val now = 1_000_000L
        val activeOnline = PlayerProfileRecord(
            uid = "u1",
            friendCode = codeA1,
            displayName = "Alice",
            online = true,
            lastSeenAt = Timestamp(Date(now - 60_000L)), // 1 min ago -> online
        )
        val staleOnline = activeOnline.copy(lastSeenAt = Timestamp(Date(now - 5 * 60_000L))) // 5 min ago -> stale/offline
        val explicitlyOffline = activeOnline.copy(online = false, lastSeenAt = Timestamp(Date(now)))

        assertTrue(activeOnline.isEffectivelyOnline(now))
        assertFalse(staleOnline.isEffectivelyOnline(now))
        assertFalse(explicitlyOffline.isEffectivelyOnline(now))
    }

    @Test
    fun roomChatMessageSanitizesBoundsAndFormatsTimestamp() {
        assertEquals("", RoomChatMessage.sanitizeText("    \n\t  "))
        assertEquals("Ready to deal!", RoomChatMessage.sanitizeText("  Ready to deal!  "))
        val oversized = "A".repeat(520)
        assertEquals(RoomChatMessage.MAX_MESSAGE_LENGTH, RoomChatMessage.sanitizeText(oversized).length)
        assertEquals("", RoomChatMessage.formatTime(null))
        val formatted = RoomChatMessage.formatTime(Timestamp(Date(1_700_000_000_000L)))
        assertTrue(formatted.matches(Regex("^\\d{2}:\\d{2}$")))
    }
}

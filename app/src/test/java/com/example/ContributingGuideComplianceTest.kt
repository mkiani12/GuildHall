package com.example

import com.example.core.achievements.AchievementEvaluator
import com.example.core.achievements.AchievementId
import com.example.core.achievements.LocalAchievementState
import com.example.core.multiplayer.firebase.FirestoreOnlineRepository
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.multiplayer.nearby.NearbySeatReconciler
import com.example.core.registry.GameCatalog
import com.example.core.registry.GuildPlayMode
import com.example.games.chinatown.engine.ChinatownBoardLayout
import com.example.games.chinatown.engine.ChinatownDisconnectSupport
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.engine.ChinatownSmartBotEngine
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.LotState
import com.example.games.chinatown.model.PlayerState
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.mars.engine.MarsDisconnectManager
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsSeatConfig
import com.example.games.risk.engine.RiskEngine
import com.example.games.shelem.engine.ShelemDisconnectSupport
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSeatDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

/**
 * Automated compliance verification covering CONTRIBUTING.md platform standards
 * across GameCatalog, Chinatown 1965, Risk: Global Conquest, Terraforming Mars,
 * achievement evaluators, disconnect/bot-takeover/seat-reclaim, and roster dedup.
 */
class ContributingGuideComplianceTest {

    @Test
    fun `GameCatalog registers all ten games with EN and FA metadata and 3 modes`() {
        val ids = GameCatalog.allGames.map { it.gameId }.toSet()
        assertEquals(
            setOf(
                GameCatalog.CHINATOWN_ID,
                GameCatalog.RISK_ID,
                GameCatalog.MARS_ID,
                GameCatalog.DEAD_OF_WINTER_ID,
                GameCatalog.SHELEM_ID,
                GameCatalog.HOKM_ID,
                GameCatalog.HEARTS_ID,
                GameCatalog.HAFT_KHABIS_ID,
                GameCatalog.MONOPOLY_ID,
                GameCatalog.CATAN_ID,
            ),
            ids,
        )
        val requiredModes = listOf(
            GuildPlayMode.NEARBY_LOCAL,
            GuildPlayMode.PASS_AND_PLAY,
            GuildPlayMode.ONLINE,
        )
        GameCatalog.allGames.forEach { game ->
            assertEquals("Supported modes mismatch for ${game.gameId}", requiredModes, game.supportedModes)
            assertTrue(game.titleEn.isNotBlank())
            assertTrue(game.titleFa.isNotBlank())
            assertTrue(game.subtitleEn.isNotBlank())
            assertTrue(game.subtitleFa.isNotBlank())
            assertTrue(game.badgeEn.isNotBlank())
            assertTrue(game.badgeFa.isNotBlank())
        }
    }

    @Test
    fun `Chinatown 6-year bot simulation finishes cleanly and yields ranked winner`() {
        val seats = listOf(
            LobbySeat(id = "b1", name = "Bot 1", colorIndex = 0, isBot = true),
            LobbySeat(id = "b2", name = "Bot 2", colorIndex = 1, isBot = true),
            LobbySeat(id = "b3", name = "Bot 3", colorIndex = 2, isBot = true),
        )
        var state = ChinatownEngine.createNewGame(
            sessionId = "compliance_ct_2026",
            mode = GameMode.PASS_AND_PLAY,
            seats = seats,
            seed = 2026L,
        )
        var steps = 0
        while (state.phaseEnum() != GamePhase.GAME_OVER && steps < 1200) {
            val action = state.players.firstNotNullOfOrNull { p ->
                ChinatownSmartBotEngine.nextActionForBot(state, p.id)
            } ?: error("Bot loop stalled in year ${state.year}, phase=${state.phase}")
            state = ChinatownEngine.applyAction(state, action).getOrThrow()
            steps++
        }

        assertEquals(GamePhase.GAME_OVER, state.phaseEnum())
        assertEquals(6, state.year)
        assertTrue(steps < 1200)
        assertTrue(state.players.all { it.cash >= 0 })
        assertTrue(state.players.sumOf { it.cash } > 150_000)

        val rankedFirstPass = ChinatownEngine.rankPlayers(state)
        val rankedSecondPass = ChinatownEngine.rankPlayers(state)
        assertEquals(3, rankedFirstPass.size)
        assertEquals(rankedFirstPass.map { it.id }, rankedSecondPass.map { it.id })
        assertTrue(rankedFirstPass[0].cash >= rankedFirstPass[1].cash)
        assertTrue(rankedFirstPass[1].cash >= rankedFirstPass[2].cash)
    }

    @Test
    fun `Chinatown canonical tie-breaker ranks cash then complete chains then owned lots`() {
        val board = ChinatownBoardLayout.lots.associate { spec ->
            spec.lotId.toString() to LotState(lotId = spec.lotId)
        }.toMutableMap()

        // P2 gets 2 complete 3-lot chains in Block 1 (lots 1..3 TEA_HOUSE, 4..6 SEAFOOD) -> 6 lots, 2 chains
        listOf(1, 2, 3).forEach { board[it.toString()] = LotState(it, "p2", BusinessType.TEA_HOUSE.name) }
        listOf(4, 5, 6).forEach { board[it.toString()] = LotState(it, "p2", BusinessType.SEAFOOD.name) }

        // P3 gets 1 complete 3-lot chain in Block 4 (44..46 PHOTO_STUDIO) + 5 extra unbuilt lots -> 8 lots, 1 chain
        listOf(44, 45, 46).forEach { board[it.toString()] = LotState(it, "p3", BusinessType.PHOTO_STUDIO.name) }
        listOf(47, 48, 49, 50, 51).forEach { board[it.toString()] = LotState(it, "p3", null) }

        // P1 gets 0 complete chains and only 2 owned lots
        listOf(15, 16).forEach { board[it.toString()] = LotState(it, "p1", null) }

        val state = GameState(
            sessionId = "tie_break",
            year = 6,
            phase = GamePhase.GAME_OVER.name,
            players = listOf(
                PlayerState(id = "p1", name = "Alpha", colorIndex = 0, cash = 200_000),
                PlayerState(id = "p2", name = "Beta", colorIndex = 1, cash = 200_000),
                PlayerState(id = "p3", name = "Gamma", colorIndex = 2, cash = 200_000),
            ),
            boardLots = board,
        )

        val ranked = ChinatownEngine.rankPlayers(state)
        assertEquals(listOf("p2", "p3", "p1"), ranked.map { it.id })

        // With equal complete monopolies (0), more owned lots wins
        val noChainBoard = ChinatownBoardLayout.lots.associate { spec ->
            spec.lotId.toString() to LotState(lotId = spec.lotId)
        }.toMutableMap()
        noChainBoard["1"] = LotState(1, "p1", null)
        noChainBoard["15"] = LotState(15, "p2", null)
        noChainBoard["16"] = LotState(16, "p2", null)
        noChainBoard["44"] = LotState(44, "p3", null)
        noChainBoard["45"] = LotState(45, "p3", null)
        noChainBoard["46"] = LotState(46, "p3", null)
        val lotTieState = state.copy(boardLots = noChainBoard)
        assertEquals(listOf("p3", "p2", "p1"), ChinatownEngine.rankPlayers(lotTieState).map { it.id })
    }

    @Test
    fun `AchievementEvaluator unlocks Grand Restaurateur, Empire Architect, Block Baron and Veteran Merchant`() {
        val board = ChinatownBoardLayout.lots.associate { spec ->
            spec.lotId.toString() to LotState(lotId = spec.lotId)
        }.toMutableMap()

        // 6 orthogonal connected Restaurant lots in Block 2 (15..20) -> GRAND_RESTAURATEUR & BLOCK_BARON
        listOf(15, 16, 17, 18, 19, 20).forEach {
            board[it.toString()] = LotState(it, "p1", BusinessType.RESTAURANT.name)
        }
        // Plus 2 more complete chains in Block 1 -> total 3 complete chains -> EMPIRE_ARCHITECT
        listOf(1, 2, 3).forEach { board[it.toString()] = LotState(it, "p1", BusinessType.TEA_HOUSE.name) }
        listOf(4, 5, 6).forEach { board[it.toString()] = LotState(it, "p1", BusinessType.PHOTO_STUDIO.name) }

        val state = GameState(
            sessionId = "ach_remaining",
            year = 6,
            phase = GamePhase.GAME_OVER.name,
            players = listOf(
                PlayerState(id = "p1", name = "Mei", colorIndex = 0, cash = 120_000),
                PlayerState(id = "p2", name = "Ray", colorIndex = 1, cash = 80_000),
                PlayerState(id = "p3", name = "Lin", colorIndex = 2, cash = 70_000),
            ),
            boardLots = board,
        )

        val result = AchievementEvaluator.evaluateMatchEnd(
            gameState = state,
            targetPlayerIds = setOf("p1"),
            existingState = LocalAchievementState(matchesCompleted = AchievementEvaluator.VETERAN_MATCHES - 1),
        )
        val ids = result.newlyUnlocked.map { it.spec.id }.toSet()
        assertTrue(AchievementId.GRAND_RESTAURATEUR in ids)
        assertTrue(AchievementId.EMPIRE_ARCHITECT in ids)
        assertTrue(AchievementId.BLOCK_BARON in ids)
        assertTrue(AchievementId.VETERAN_MERCHANT in ids)
    }

    @Test
    fun `ChinatownDisconnectSupport handles 90s grace window, bot takeover and human restore`() {
        val initial = ChinatownEngine.createNewGame(
            sessionId = "ct_dc",
            mode = GameMode.ONLINE,
            seats = listOf(
                LobbySeat("p1", "Host", 0),
                LobbySeat("p2", "Guest", 1),
                LobbySeat("p3", "Rival", 2),
            ),
            seed = 9L,
        )
        val disconnected = ChinatownDisconnectSupport.markPlayerDisconnected(initial, "p2", nowMs = 1_000L)
        assertNotNull(disconnected.playerById("p2")?.disconnectedAtEpochMs)

        val beforeExpiry = ChinatownDisconnectSupport.processExpiredDisconnects(
            disconnected,
            nowMs = 1_000L + ChinatownDisconnectSupport.RECONNECT_GRACE_MS - 1L,
        )
        assertFalse(beforeExpiry.playerById("p2")!!.isBot)

        val afterExpiry = ChinatownDisconnectSupport.processExpiredDisconnects(
            disconnected,
            nowMs = 1_000L + ChinatownDisconnectSupport.RECONNECT_GRACE_MS,
        )
        val botSeat = afterExpiry.playerById("p2")!!
        assertTrue(botSeat.isBot)
        assertTrue(botSeat.replacedByBotFromHuman)
        assertNull(botSeat.disconnectedAtEpochMs)

        val restored = ChinatownEngine.restoreHumanPlayer(afterExpiry, "p2")
        val humanSeat = restored.playerById("p2")!!
        assertFalse(humanSeat.isBot)
        assertFalse(humanSeat.replacedByBotFromHuman)
        assertNull(humanSeat.disconnectedAtEpochMs)
    }

    @Test
    fun `Risk deduplicates names, unlocks all 5 badges and handles disconnect reclaim`() {
        val state = RiskEngine.createNewMatch(
            seats = listOf(
                LobbySeat("r1", "Ali", 0),
                LobbySeat("r2", "ali", 1),
                LobbySeat("r3", "Sara", 2),
            ),
            mode = GameMode.ONLINE,
            random = Random(17L),
        )
        assertEquals(listOf("Ali 1", "ali 2", "Sara"), state.players.map { it.name })

        val dc = RiskEngine.markPlayerDisconnected(state, "r2", nowEpochMs = 2_000L)
        assertNotNull(dc.playerById("r2")?.disconnectedAtEpochMs)

        val stillHuman = RiskEngine.processExpiredDisconnects(dc, nowEpochMs = 2_000L + RiskEngine.RECONNECT_GRACE_MS - 1L)
        assertFalse(stillHuman.playerById("r2")!!.isBot)

        val botTakenOver = RiskEngine.processExpiredDisconnects(dc, nowEpochMs = 2_000L + RiskEngine.RECONNECT_GRACE_MS)
        assertTrue(botTakenOver.playerById("r2")!!.isBot)
        assertNotNull(botTakenOver.playerById("r2")?.replacedByBotReason)

        val reclaimed = RiskEngine.reclaimSeatFromBot(botTakenOver, "r2")
        assertFalse(reclaimed.playerById("r2")!!.isBot)
        assertNull(reclaimed.playerById("r2")?.replacedByBotReason)

        val riskAch = AchievementEvaluator.evaluateRiskMatchEnd(
            playerName = "Ali 1",
            avatarId = 3,
            won = true,
            territoriesConquered = 5,
            battlesWon = 10,
            continentsHeldPeak = 1,
            cardSetsTraded = 2,
            existingState = LocalAchievementState(),
        )
        assertEquals(
            setOf(
                AchievementId.RISK_FIRST_CONQUEST,
                AchievementId.RISK_CONTINENT_MARSHAL,
                AchievementId.RISK_CARD_STRATEGIST,
                AchievementId.RISK_BLITZ_COMMANDER,
                AchievementId.RISK_GLOBAL_VICTOR,
            ),
            riskAch.newlyUnlocked.map { it.spec.id }.toSet(),
        )
    }

    @Test
    fun `Mars supports 1P Online Solo, name dedup, 90s disconnect reclaim and all 5 badges`() {
        val dupState = MarsRulesEngine.createMatch(
            matchId = "mars_dup",
            mode = MarsPlayMode.PASS_AND_PLAY,
            seats = listOf(
                MarsSeatConfig("m1", "Dara"),
                MarsSeatConfig("m2", "dara"),
            ),
            seed = 33L,
        )
        assertEquals(listOf("Dara 1", "dara 2"), dupState.players.map { it.name })

        // 1-player Online mode must remain valid and configure solo rules (14 TR, 14 or 12 gens)
        val soloOnline = MarsRulesEngine.createMatch(
            matchId = "mars_solo_online",
            mode = MarsPlayMode.ONLINE,
            seats = listOf(MarsSeatConfig("m_solo", "Rover")),
            preludeEnabled = false,
            seed = 44L,
        )
        assertEquals(MarsPlayMode.ONLINE, soloOnline.mode)
        assertTrue(soloOnline.isSolo)
        assertEquals(1, soloOnline.players.size)
        assertEquals(14, soloOnline.players.first().tr)
        assertEquals(14, soloOnline.maxSoloGenerations)

        val soloOnlinePrelude = MarsRulesEngine.createMatch(
            matchId = "mars_solo_online_pre",
            mode = MarsPlayMode.ONLINE,
            seats = listOf(MarsSeatConfig("m_solo", "Rover")),
            preludeEnabled = true,
            seed = 44L,
        )
        assertTrue(soloOnlinePrelude.isSolo)
        assertEquals(12, soloOnlinePrelude.maxSoloGenerations)

        // Disconnect grace -> bot takeover -> reclaim
        val dc = MarsDisconnectManager.markPlayerDisconnected(dupState, "m2", nowMs = 5_000L)
        assertNotNull(dc.playerById("m2")?.disconnectedAtEpochMs)

        val preExpiry = MarsDisconnectManager.processExpiredDisconnects(dc, nowMs = 5_000L + MarsDisconnectManager.RECONNECT_GRACE_MS - 1L)
        assertFalse(preExpiry.playerById("m2")!!.isBot)

        val botTakeover = MarsDisconnectManager.processExpiredDisconnects(dc, nowMs = 5_000L + MarsDisconnectManager.RECONNECT_GRACE_MS)
        assertTrue(botTakeover.playerById("m2")!!.isBot)
        assertTrue(botTakeover.playerById("m2")!!.replacedByBotFromHuman)

        val reclaimed = MarsDisconnectManager.reclaimSeatFromBot(botTakeover, "m2")
        assertFalse(reclaimed.playerById("m2")!!.isBot)
        assertFalse(reclaimed.playerById("m2")!!.replacedByBotFromHuman)

        val marsAch = AchievementEvaluator.evaluateMarsMatchEnd(
            playerName = "Rover",
            avatarId = 7,
            won = true,
            isSolo = true,
            localVp = 100,
            localTr = 40,
            existingState = LocalAchievementState(),
        )
        assertEquals(
            setOf(
                AchievementId.MARS_FIRST_MISSION,
                AchievementId.MARS_MILESTONE_HUNTER,
                AchievementId.MARS_SOLO_CONQUEROR,
                AchievementId.MARS_VP_CENTURY,
                AchievementId.MARS_TERRAFORM_MASTER,
            ),
            marsAch.newlyUnlocked.map { it.spec.id }.toSet(),
        )
    }

    @Test
    fun `Shared multiplayer roster deduplication preserves all seats and disambiguates colliding names`() {
        val initialNearby = listOf(LobbySeat(id = "host", name = "Kian", colorIndex = 0, host = true))
        val afterUpsert = NearbySeatReconciler.upsertLobbySeat(
            currentSeats = initialNearby,
            incomingPlayerId = "guest_1",
            incomingName = "kian",
            incomingAvatarId = 5,
            maxPlayers = 5,
        )
        assertEquals(2, afterUpsert.size)
        assertEquals(listOf("Kian 1", "kian 2"), afterUpsert.map { it.name })

        val onlineRoster = listOf(
            LobbySeat(id = "u1", name = "Nadia", colorIndex = 0, host = true),
            LobbySeat(id = "u2", name = "nadia", colorIndex = 1),
            LobbySeat(id = "u3", name = "Omid", colorIndex = 2),
        )
        val dedupedOnline = FirestoreOnlineRepository.deduplicateLobbyRoster(onlineRoster)
        assertEquals(3, dedupedOnline.size)
        assertEquals(listOf("Nadia 1", "nadia 2", "Omid"), dedupedOnline.map { it.name })
    }

    @Test
    fun `Dead of Winter deduplicates names, handles 90s disconnect reclaim and unlocks all 5 badges`() {
        val match = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat(id = "d1", name = "Mina", colorIndex = 0, host = true),
                LobbySeat(id = "d2", name = "mina", colorIndex = 1),
                LobbySeat(id = "d3", name = "Reza", colorIndex = 2),
            ),
            mode = GameMode.ONLINE,
            settings = DowGameSettings(randomSeed = 42L),
            sessionId = "dow_compliance",
        )
        assertEquals(listOf("Mina 1", "mina 2", "Reza"), match.players.map { it.name })

        val dc = DowEngine.markPlayerDisconnected(match, "d2", nowEpochMs = 4_000L)
        assertNotNull(dc.playerById("d2")?.disconnectedAtEpochMs)

        val beforeExpiry = DowEngine.processExpiredDisconnects(dc, nowEpochMs = 4_000L + DowEngine.RECONNECT_GRACE_MS - 1L)
        assertFalse(beforeExpiry.playerById("d2")!!.isBot)

        val botTakenOver = DowEngine.processExpiredDisconnects(dc, nowEpochMs = 4_000L + DowEngine.RECONNECT_GRACE_MS)
        assertTrue(botTakenOver.playerById("d2")!!.isBot)
        assertEquals("DISCONNECT_TIMEOUT", botTakenOver.playerById("d2")?.replacedByBotReason)

        val reclaimed = DowEngine.reclaimSeatFromBot(botTakenOver, "d2")
        assertFalse(reclaimed.playerById("d2")!!.isBot)
        assertNull(reclaimed.playerById("d2")?.replacedByBotReason)

        val loyalAch = AchievementEvaluator.evaluateDowMatchEnd(
            playerName = "Mina 1",
            avatarId = 2,
            won = true,
            wasBetrayer = false,
            morale = 7,
            zombiesKilled = 22,
            existingState = LocalAchievementState(),
        )
        val betrayerAch = AchievementEvaluator.evaluateDowMatchEnd(
            playerName = "Mina 1",
            avatarId = 2,
            won = true,
            wasBetrayer = true,
            morale = 1,
            zombiesKilled = 5,
            existingState = loyalAch.updatedState,
        )
        val allDowUnlocked = (loyalAch.newlyUnlocked + betrayerAch.newlyUnlocked).map { it.spec.id }.toSet()
        assertEquals(
            setOf(
                AchievementId.DOW_FIRST_SURVIVAL,
                AchievementId.DOW_COLONY_GUARDIAN,
                AchievementId.DOW_BETRAYER_VICTORY,
                AchievementId.DOW_ZOMBIE_SLAYER,
                AchievementId.DOW_EXILE_JUSTICE,
            ),
            allDowUnlocked,
        )
    }

    @Test
    fun `Shelem supports 3-5P name dedup, 90s disconnect reclaim and all 5 badges`() {
        val match = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(playerCount = ShelemPlayerCount.FIVE),
                seats = listOf(
                    ShelemSeatDraft(id = "s1", name = "Darius", avatarId = 0, isBot = false),
                    ShelemSeatDraft(id = "s2", name = "darius", avatarId = 1, isBot = false),
                    ShelemSeatDraft(id = "s3", name = "Niloofar", avatarId = 2, isBot = false),
                    ShelemSeatDraft(id = "s4", name = "Kaveh", avatarId = 3, isBot = true),
                    ShelemSeatDraft(id = "s5", name = "Parisa", avatarId = 4, isBot = true),
                ),
                mode = ShelemPlayMode.ONLINE,
            ),
            sessionId = "shelem_compliance_5p",
            random = Random(1399L),
        )
        assertEquals(5, match.players.size)
        assertEquals(listOf("Darius 1", "darius 2", "Niloofar", "Kaveh", "Parisa"), match.players.map { it.name })

        // 90-second disconnect grace -> Smart Bot takeover -> seamless human reclaim
        val dc = ShelemDisconnectSupport.markPlayerDisconnected(match, "s2", nowMs = 3_000L)
        assertNotNull(dc.playerById("s2")?.disconnectedAtEpochMs)

        val beforeExpiry = ShelemDisconnectSupport.processExpiredDisconnects(
            dc,
            nowMs = 3_000L + ShelemDisconnectSupport.RECONNECT_GRACE_MS - 1L,
        )
        assertFalse(beforeExpiry.playerById("s2")!!.isBot)

        val botTakenOver = ShelemDisconnectSupport.processExpiredDisconnects(
            dc,
            nowMs = 3_000L + ShelemDisconnectSupport.RECONNECT_GRACE_MS,
        )
        assertTrue(botTakenOver.playerById("s2")!!.isBot)
        assertTrue(botTakenOver.playerById("s2")!!.replacedByBotFromHuman)

        val reclaimed = ShelemDisconnectSupport.reclaimSeatFromBot(botTakenOver, "s2")
        assertFalse(reclaimed.playerById("s2")!!.isBot)
        assertFalse(reclaimed.playerById("s2")!!.replacedByBotFromHuman)

        // All 5 Shelem Trophy Hall badges unlock across 3P & 5P wins, Grand Slam, and Double-Negative defense
        val win3p = AchievementEvaluator.evaluateShelemMatchEnd(
            playerName = "Darius 1",
            avatarId = 0,
            won = true,
            playerCount = 3,
            madeGrandSlam = true,
            forcedDoubleNegative = true,
            existingState = LocalAchievementState(),
        )
        val win5p = AchievementEvaluator.evaluateShelemMatchEnd(
            playerName = "Darius 1",
            avatarId = 0,
            won = true,
            playerCount = 5,
            madeGrandSlam = false,
            forcedDoubleNegative = false,
            existingState = win3p.updatedState,
        )
        val allShelemUnlocked = (win3p.newlyUnlocked + win5p.newlyUnlocked).map { it.spec.id }.toSet()
        assertEquals(
            setOf(
                AchievementId.SHELEM_FIRST_VICTORY,
                AchievementId.SHELEM_GRAND_SLAM,
                AchievementId.SHELEM_TRIPLE_THREAT,
                AchievementId.SHELEM_BARCODE_BARON,
                AchievementId.SHELEM_SHARK_DEFENDER,
            ),
            allShelemUnlocked,
        )
    }

    @Test
    fun `CONTRIBUTING md codifies strict Unified Menu and HUD UI UX Standard and all 5 games adopt it`() {
        val repoRoot = resolveRepoRoot()

        val contributing = File(repoRoot, "CONTRIBUTING.md")
        assertTrue("CONTRIBUTING.md must exist at repo root", contributing.exists())
        val guideText = contributing.readText()
        listOf(
            "GuildLobbyScaffold",
            "GuildLobbySettingsSummaryCard",
            "GuildMatchSettingsSheet",
            "GuildLobbyBottomBar",
            "GuildTopHudMenuButton",
            "GuildInGameMenuSheet",
            "Zero Option Removal",
        ).forEach { token ->
            assertTrue("CONTRIBUTING.md must document $token", guideText.contains(token))
        }

        val lobbyFiles = listOf(
            "app/src/main/java/com/example/games/chinatown/ui/screens/ChinatownLobbyScreens.kt",
            "app/src/main/java/com/example/games/risk/ui/screens/RiskLobbiesAndTutorialScreens.kt",
            "app/src/main/java/com/example/games/mars/ui/screens/MarsLobbiesAndTutorialScreens.kt",
            "app/src/main/java/com/example/games/deadofwinter/ui/screens/DowLobbyScreens.kt",
            "app/src/main/java/com/example/games/shelem/ui/screens/ShelemLobbyScreens.kt",
            "app/src/main/java/com/example/games/hearts/ui/screens/HeartsLobbyScreens.kt",
            "app/src/main/java/com/example/games/haftkhabis/ui/screens/HaftKhabisLobbyScreens.kt",
            "app/src/main/java/com/example/games/monopoly/ui/screens/MonopolyLobbyScreens.kt",
            "app/src/main/java/com/example/games/catan/ui/screens/CatanLobbyScreens.kt",
        )
        lobbyFiles.forEach { relPath ->
            val src = File(repoRoot, relPath).readText()
            assertTrue("$relPath must use GuildLobbyScaffold", src.contains("GuildLobbyScaffold"))
            assertTrue("$relPath must use GuildLobbySettingsSummaryCard", src.contains("GuildLobbySettingsSummaryCard"))
            assertTrue("$relPath must use GuildMatchSettingsSheet", src.contains("GuildMatchSettingsSheet"))
        }

        val workspaceFiles = listOf(
            "app/src/main/java/com/example/games/chinatown/ui/screens/MatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/risk/ui/screens/RiskMatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/mars/ui/screens/MarsMatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/deadofwinter/ui/screens/DowMatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/shelem/ui/screens/ShelemMatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/hearts/ui/screens/HeartsMatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/haftkhabis/ui/screens/HaftKhabisMatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/monopoly/ui/screens/MonopolyMatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/catan/ui/screens/CatanMatchWorkspaceScreen.kt",
        )
        workspaceFiles.forEach { relPath ->
            val src = File(repoRoot, relPath).readText()
            assertTrue("$relPath must render GuildInGameMenuSheet", src.contains("GuildInGameMenuSheet"))
        }

        val hudFiles = listOf(
            "app/src/main/java/com/example/games/chinatown/ui/components/ChinatownLandscapeTopHud.kt",
            "app/src/main/java/com/example/games/risk/ui/components/RiskCommandPanels.kt",
            "app/src/main/java/com/example/games/mars/ui/components/MarsTelemetryHud.kt",
            "app/src/main/java/com/example/games/deadofwinter/ui/components/DowHudAndCommandDeck.kt",
            "app/src/main/java/com/example/games/shelem/ui/screens/ShelemMatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/hearts/ui/screens/HeartsMatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/haftkhabis/ui/screens/HaftKhabisMatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyLandscapeTopHud.kt",
            "app/src/main/java/com/example/games/catan/ui/components/CatanLandscapeTopHud.kt",
        )
        hudFiles.forEach { relPath ->
            val src = File(repoRoot, relPath).readText()
            assertTrue("$relPath must mount GuildTopHudMenuButton", src.contains("GuildTopHudMenuButton"))
        }

        // Enforce zero hardcoded hex colors in shared menu kit, Dead of Winter HUD/Scavenger, Shelem, Hearts, Haft Khabis, and ALL Monopoly UI files
        val hexColorRegex = Regex("""Color\s*\(\s*0x[0-9A-Fa-f]+""")
        listOf(
            "app/src/main/java/com/example/core/ui/GuildMenuComponents.kt",
            "app/src/main/java/com/example/games/deadofwinter/ui/components/DowTopMoraleMeter.kt",
            "app/src/main/java/com/example/games/deadofwinter/ui/components/DowScavengerDeckComponents.kt",
            "app/src/main/java/com/example/games/shelem/ui/theme/ShelemCosmetics.kt",
            "app/src/main/java/com/example/games/shelem/ui/components/ShelemCardUi.kt",
            "app/src/main/java/com/example/games/shelem/ui/components/ShelemTableUi.kt",
            "app/src/main/java/com/example/games/shelem/ui/components/ShelemOverlays.kt",
            "app/src/main/java/com/example/games/shelem/ui/screens/ShelemLobbyScreens.kt",
            "app/src/main/java/com/example/games/shelem/ui/screens/ShelemMatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/shelem/ui/screens/ShelemTutorialScreen.kt",
            "app/src/main/java/com/example/games/hearts/ui/components/HeartsTableUi.kt",
            "app/src/main/java/com/example/games/hearts/ui/components/HeartsOverlays.kt",
            "app/src/main/java/com/example/games/hearts/ui/screens/HeartsLobbyScreens.kt",
            "app/src/main/java/com/example/games/hearts/ui/screens/HeartsMatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/haftkhabis/ui/components/HaftKhabisTableUi.kt",
            "app/src/main/java/com/example/games/haftkhabis/ui/components/HaftKhabisOverlays.kt",
            "app/src/main/java/com/example/games/haftkhabis/ui/screens/HaftKhabisLobbyScreens.kt",
            "app/src/main/java/com/example/games/haftkhabis/ui/screens/HaftKhabisMatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyBoardCanvas.kt",
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyBoardVectorArt.kt",
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyLandscapeTopHud.kt",
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyCommandDock.kt",
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyTradeDrawer.kt",
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyTradeEquityDrawer.kt",
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyTransactionTicker.kt",
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyTableEffectsOverlay.kt",
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyWealthChartDialog.kt",
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyCardRevealDialog.kt",
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyDeedCardDialog.kt",
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyOverlays.kt",
            "app/src/main/java/com/example/games/monopoly/ui/screens/MonopolyMatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/monopoly/ui/screens/MonopolyLobbyScreens.kt",
            "app/src/main/java/com/example/games/monopoly/ui/screens/MonopolyTutorialScreen.kt",
            "app/src/main/java/com/example/games/catan/ui/components/CatanIslandCanvas.kt",
            "app/src/main/java/com/example/games/catan/ui/components/CatanLandscapeTopHud.kt",
            "app/src/main/java/com/example/games/catan/ui/components/CatanCommandDock.kt",
            "app/src/main/java/com/example/games/catan/ui/components/CatanTradeDrawer.kt",
            "app/src/main/java/com/example/games/catan/ui/components/CatanTableEffectsOverlay.kt",
            "app/src/main/java/com/example/games/catan/ui/components/CatanOverlays.kt",
            "app/src/main/java/com/example/games/catan/ui/components/CatanVictoryParchmentDialog.kt",
            "app/src/main/java/com/example/games/catan/ui/screens/CatanMatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/catan/ui/screens/CatanLobbyScreens.kt",
            "app/src/main/java/com/example/games/catan/ui/screens/CatanTutorialScreen.kt",
        ).forEach { relPath ->
            val src = File(repoRoot, relPath).readText()
            assertFalse(
                "$relPath must not contain hardcoded Color(0x...) literals",
                hexColorRegex.containsMatchIn(src),
            )
        }
    }

    @Test
    fun `Monopoly Classic unlocks all 5 Trophy Hall badges and handles 90s disconnect reclaim`() {
        val state = com.example.games.monopoly.engine.MonopolyEngine.createMatch(
            seats = listOf(
                com.example.games.monopoly.engine.MonopolySeatSpec("m1", "Aria"),
                com.example.games.monopoly.engine.MonopolySeatSpec("m2", "Bram"),
                com.example.games.monopoly.engine.MonopolySeatSpec("m3", "Cyrus"),
            ),
            matchId = "monopoly_compliance",
            seed = 77L,
        )
        val records = com.example.games.monopoly.engine.MonopolyDisconnectSupport.markDisconnected(
            emptyMap(),
            "m2",
            nowMs = 10_000L,
        )
        val beforeExpiry = com.example.games.monopoly.engine.MonopolyDisconnectSupport.evaluateTimeouts(
            state = state,
            records = records,
            nowMs = 10_000L + com.example.games.monopoly.engine.MonopolyDisconnectSupport.RECONNECT_GRACE_MS - 1L,
        )
        assertFalse(beforeExpiry.first.playerById("m2")!!.disconnectedBotTakeover)

        val afterExpiry = com.example.games.monopoly.engine.MonopolyDisconnectSupport.evaluateTimeouts(
            state = state,
            records = records,
            nowMs = 10_000L + com.example.games.monopoly.engine.MonopolyDisconnectSupport.RECONNECT_GRACE_MS,
        )
        assertTrue(afterExpiry.first.playerById("m2")!!.disconnectedBotTakeover)

        val reconnected = com.example.games.monopoly.engine.MonopolyDisconnectSupport.markReconnected(
            state = afterExpiry.first,
            records = afterExpiry.second,
            playerId = "m2",
        )
        assertFalse(reconnected.first.playerById("m2")!!.disconnectedBotTakeover)
        assertNull(reconnected.second["m2"])

        val ach = AchievementEvaluator.evaluateMonopolyMatchEnd(
            playerName = "Aria",
            avatarId = 0,
            won = true,
            auctionsWon = 3,
            highestHotelsOwned = 3,
            ownedRailroads = 4,
            everMortgaged = false,
            existingState = LocalAchievementState(),
        )
        assertEquals(
            setOf(
                AchievementId.MONOPOLY_FIRST_VICTORY,
                AchievementId.MONOPOLY_AUCTIONEER,
                AchievementId.MONOPOLY_HOTEL_MAGNATE,
                AchievementId.MONOPOLY_DEBT_FREE_VICTOR,
                AchievementId.MONOPOLY_RAILROAD_BARON,
            ),
            ach.newlyUnlocked.map { it.spec.id }.toSet(),
        )
    }

    @Test
    fun `Catan Classic unlocks all 5 Trophy Hall badges and handles 90s disconnect reclaim`() {
        val state = com.example.games.catan.engine.CatanEngine.createMatch(
            seats = listOf(
                com.example.games.catan.engine.CatanSeatSpec("c1", "Dara", 0, 0, false),
                com.example.games.catan.engine.CatanSeatSpec("c2", "dara", 1, 1, false),
                com.example.games.catan.engine.CatanSeatSpec("c3", "Laleh", 2, 2, false),
            ),
            matchId = "catan_compliance",
            seed = 99L,
        )
        assertEquals(listOf("Dara 1", "dara 2", "Laleh"), state.players.map { it.name })

        val records = com.example.games.catan.engine.CatanDisconnectSupport.markDisconnected(
            emptyMap(),
            "c2",
            nowMs = 20_000L,
        )
        val beforeExpiry = com.example.games.catan.engine.CatanDisconnectSupport.evaluateTimeouts(
            state = state,
            records = records,
            nowMs = 20_000L + com.example.games.catan.engine.CatanDisconnectSupport.RECONNECT_GRACE_MS - 1L,
        )
        assertFalse(beforeExpiry.first.playerById("c2")!!.disconnectedBotTakeover)

        val afterExpiry = com.example.games.catan.engine.CatanDisconnectSupport.evaluateTimeouts(
            state = state,
            records = records,
            nowMs = 20_000L + com.example.games.catan.engine.CatanDisconnectSupport.RECONNECT_GRACE_MS,
        )
        assertTrue(afterExpiry.first.playerById("c2")!!.disconnectedBotTakeover)

        val reconnected = com.example.games.catan.engine.CatanDisconnectSupport.markReconnected(
            state = afterExpiry.first,
            records = afterExpiry.second,
            playerId = "c2",
        )
        assertFalse(reconnected.first.playerById("c2")!!.disconnectedBotTakeover)
        assertNull(reconnected.second["c2"])

        val ach = AchievementEvaluator.evaluateCatanMatchEnd(
            playerName = "Dara 1",
            avatarId = 0,
            won = true,
            hadLongestRoad = true,
            hadLargestArmy = true,
            citiesBuilt = 3,
            tradesCompleted = 4,
            existingState = LocalAchievementState(),
        )
        assertEquals(
            setOf(
                AchievementId.CATAN_FIRST_VICTORY,
                AchievementId.CATAN_LONGEST_ROAD,
                AchievementId.CATAN_LARGEST_ARMY,
                AchievementId.CATAN_METROPOLIS_BUILDER,
                AchievementId.CATAN_HARBOR_MERCHANT,
            ),
            ach.newlyUnlocked.map { it.spec.id }.toSet(),
        )
    }

    @Test
    fun `Monopoly and Catan adopt canonical GuildHall fullscreen, haptics, HUD menu, edge-to-edge dialogs, and exit flows`() {
        val repoRoot = resolveRepoRoot()

        val workspaces = listOf(
            "app/src/main/java/com/example/games/monopoly/ui/screens/MonopolyMatchWorkspaceScreen.kt",
            "app/src/main/java/com/example/games/catan/ui/screens/CatanMatchWorkspaceScreen.kt",
        )
        workspaces.forEach { relPath ->
            val src = File(repoRoot, relPath).readText()
            assertTrue("$relPath must invoke GameImmersiveFullscreenEffect", src.contains("GameImmersiveFullscreenEffect"))
            assertTrue("$relPath must invoke rememberBoardHaptics", src.contains("rememberBoardHaptics"))
            assertTrue("$relPath must support HostLeaveOrTerminateDialog", src.contains("HostLeaveOrTerminateDialog"))
            assertTrue("$relPath must support LeaveTableConfirmDialog", src.contains("LeaveTableConfirmDialog"))
            assertFalse("$relPath must not use raw AlertDialog for leave confirmations", src.contains("AlertDialog("))
        }

        val huds = listOf(
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyLandscapeTopHud.kt",
            "app/src/main/java/com/example/games/catan/ui/components/CatanLandscapeTopHud.kt",
        )
        huds.forEach { relPath ->
            val src = File(repoRoot, relPath).readText()
            assertTrue("$relPath must mount GuildTopHudMenuButton", src.contains("GuildTopHudMenuButton"))
            assertFalse("$relPath must not override canonical guild_match_menu_btn testTag", src.contains("monopoly_hud_menu_btn") || src.contains("catan_hud_menu_btn"))
            assertTrue("$relPath must use LiveBeaconDot", src.contains("LiveBeaconDot"))
            assertTrue("$relPath must use rememberBoardHaptics", src.contains("rememberBoardHaptics"))
        }

        val overlays = listOf(
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyOverlays.kt",
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyDeedCardDialog.kt",
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyCardRevealDialog.kt",
            "app/src/main/java/com/example/games/monopoly/ui/components/MonopolyWealthChartDialog.kt",
            "app/src/main/java/com/example/games/catan/ui/components/CatanOverlays.kt",
            "app/src/main/java/com/example/games/catan/ui/components/CatanVictoryParchmentDialog.kt",
        )
        overlays.forEach { relPath ->
            val src = File(repoRoot, relPath).readText()
            assertTrue("$relPath must use GuildEdgeToEdgeDialog", src.contains("GuildEdgeToEdgeDialog"))
            assertTrue("$relPath must use BeveledLacquerCtaButton", src.contains("BeveledLacquerCtaButton"))
        }

        val catanLobby = File(repoRoot, "app/src/main/java/com/example/games/catan/ui/screens/CatanLobbyScreens.kt").readText()
        assertTrue("CatanLobbyScreens must support saved local match resume banner", catanLobby.contains("catan_resume_saved_banner"))
        assertTrue("CatanLobbyScreens must invoke rememberBoardHaptics", catanLobby.contains("rememberBoardHaptics"))
    }

    private fun resolveRepoRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            if (File(dir, "CONTRIBUTING.md").exists() && File(dir, "app").isDirectory) {
                return dir
            }
            dir = dir.parentFile
        }
        return File(".").absoluteFile
    }
}

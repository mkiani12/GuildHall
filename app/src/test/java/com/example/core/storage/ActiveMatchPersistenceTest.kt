package com.example.core.storage

import com.example.core.registry.GameCatalog
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.engine.ChinatownStateCodec
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsSeatConfig
import com.example.games.mars.viewmodel.MarsStateCodec
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.engine.RiskStateCodec
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.engine.ShelemStateCodec
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSeatDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ActiveMatchPersistenceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun roundTripLocalSaveAndLoadWorksForChinatownRiskMarsAndShelem() {
        val dir = tempFolder.newFolder("saved_matches")
        val store = ActiveMatchPersistenceStore(dir)

        // 1. Chinatown Pass & Play match
        val chinatownSeats = listOf(
            LobbySeat("p1", "Mei", 0, ready = true, host = true, isBot = false),
            LobbySeat("p2", "Ray", 1, ready = true, host = false, isBot = true),
            LobbySeat("p3", "Lin", 2, ready = true, host = false, isBot = true),
        )
        val chinatownState = ChinatownEngine.createNewGame(
            sessionId = "local_chinatown_1",
            mode = GameMode.PASS_AND_PLAY,
            seats = chinatownSeats,
            seed = 101L,
        ).copy(year = 3, revision = 14)
        val chinatownSummary = ActiveMatchPersistenceStore.buildChinatownSummary(
            state = chinatownState,
            viewingPlayerId = "p1",
            savedAtEpochMs = 1_000L,
        )
        store.saveLocalMatch(SavedLocalMatchRecord(chinatownSummary, ChinatownStateCodec.encodeState(chinatownState)))

        // 2. Risk Pass & Play match
        val riskSeats = listOf(
            LobbySeat("r1", "Commander", 0, ready = true, host = true, isBot = false),
            LobbySeat("r2", "General", 1, ready = true, host = false, isBot = true),
            LobbySeat("r3", "Marshal", 2, ready = true, host = false, isBot = true),
        )
        val riskState = RiskEngine.createNewMatch(
            seats = riskSeats,
            mode = GameMode.PASS_AND_PLAY,
            sessionId = "risk_local_2",
        ).copy(turnNumber = 7, revision = 29)
        val riskSummary = ActiveMatchPersistenceStore.buildRiskSummary(
            state = riskState,
            viewingPlayerId = "r1",
            savedAtEpochMs = 2_000L,
        )
        store.saveLocalMatch(SavedLocalMatchRecord(riskSummary, RiskStateCodec.stateToJson(riskState)))

        // 3. Terraforming Mars Solo / Pass & Play match
        val marsState = MarsRulesEngine.createMatch(
            matchId = "mars_solo_3",
            mode = MarsPlayMode.SOLO_14_GEN,
            seats = listOf(MarsSeatConfig("m1", "Director", 0, 0xFFE08E45L, isBot = false)),
            seed = 303L,
        ).copy(generation = 5, temperature = -22, oxygen = 4, revision = 41)
        val marsSummary = ActiveMatchPersistenceStore.buildMarsSummary(
            state = marsState,
            viewingPlayerId = "m1",
            savedAtEpochMs = 3_000L,
        )
        store.saveLocalMatch(SavedLocalMatchRecord(marsSummary, MarsStateCodec.encodeState(marsState)))

        // 4. Shelem Pass & Play match
        val shelemState = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(
                    playerCount = ShelemPlayerCount.FOUR,
                    deckVariant = ShelemDeckVariant.JOKERS,
                ),
                seats = listOf(
                    ShelemSeatDraft("s1", "Host", isBot = false),
                    ShelemSeatDraft("s2", "Bot 1", isBot = true),
                    ShelemSeatDraft("s3", "Bot 2", isBot = true),
                    ShelemSeatDraft("s4", "Bot 3", isBot = true),
                ),
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_local_4",
            random = kotlin.random.Random(404),
        ).copy(roundNumber = 4, revision = 17)
        val shelemSummary = ActiveMatchPersistenceStore.buildShelemSummary(
            state = shelemState,
            viewingPlayerId = "s1",
            savedAtEpochMs = 4_000L,
        )
        store.saveLocalMatch(
            SavedLocalMatchRecord(shelemSummary, ShelemStateCodec.encodeJson(shelemState)),
        )

        // Verify all summaries come back ordered newest-first
        val allSummaries = store.loadAllLocalMatchSummaries()
        assertEquals(
            listOf(
                GameCatalog.SHELEM_ID,
                GameCatalog.MARS_ID,
                GameCatalog.RISK_ID,
                GameCatalog.CHINATOWN_ID,
            ),
            allSummaries.map { it.gameId },
        )

        // Verify round-trip decoding fidelity for all 3 games
        val loadedChinatown = store.loadLocalMatch(GameCatalog.CHINATOWN_ID)
        assertNotNull(loadedChinatown)
        val decodedChinatown = ChinatownStateCodec.decodeState(loadedChinatown!!.stateJson)
        assertEquals(chinatownState, decodedChinatown)
        assertTrue(loadedChinatown.summary.progressEn.contains("Year 3/6"))

        val loadedRisk = store.loadLocalMatch(GameCatalog.RISK_ID)
        assertNotNull(loadedRisk)
        val decodedRisk = RiskStateCodec.stateFromJson(loadedRisk!!.stateJson)
        assertEquals(riskState, decodedRisk)
        assertTrue(loadedRisk.summary.progressEn.contains("Turn 7"))

        val loadedMars = store.loadLocalMatch(GameCatalog.MARS_ID)
        assertNotNull(loadedMars)
        val decodedMars = MarsStateCodec.decodeState(loadedMars!!.stateJson)
        assertEquals(marsState, decodedMars)
        assertTrue(loadedMars.summary.progressEn.contains("Gen 5"))
        assertTrue(loadedMars.summary.progressEn.contains("Solo"))

        val loadedShelem = store.loadLocalMatch(GameCatalog.SHELEM_ID)
        assertNotNull(loadedShelem)
        val decodedShelem = ShelemStateCodec.decodeJson(loadedShelem!!.stateJson)
        assertEquals(shelemState, decodedShelem)
        assertTrue(loadedShelem.summary.progressEn.contains("Hand 4"))
    }

    @Test
    fun clearLocalMatchOnlyDeletesTargetedGameAndHandlesCorruptJson() {
        val dir = tempFolder.newFolder("saved_matches_clear")
        val store = ActiveMatchPersistenceStore(dir)

        val marsState = MarsRulesEngine.createMatch(
            matchId = "mars_clear_1",
            mode = MarsPlayMode.SOLO_14_GEN,
            seats = listOf(MarsSeatConfig("m1", "Director", 0, 0xFFE08E45L, isBot = false)),
            seed = 99L,
        )
        val riskState = RiskEngine.createNewMatch(
            seats = listOf(
                LobbySeat("r1", "A", 0, isBot = false),
                LobbySeat("r2", "B", 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            sessionId = "risk_clear_1",
        )

        store.saveLocalMatch(
            SavedLocalMatchRecord(
                ActiveMatchPersistenceStore.buildMarsSummary(marsState, "m1"),
                MarsStateCodec.encodeState(marsState),
            ),
        )
        store.saveLocalMatch(
            SavedLocalMatchRecord(
                ActiveMatchPersistenceStore.buildRiskSummary(riskState, "r1"),
                RiskStateCodec.stateToJson(riskState),
            ),
        )

        store.clearLocalMatch(GameCatalog.MARS_ID)
        assertNull(store.loadLocalMatch(GameCatalog.MARS_ID))
        assertNotNull(store.loadLocalMatch(GameCatalog.RISK_ID))

        // Write corrupt JSON directly to risk_local.json -> load returns null gracefully
        File(dir, "risk_local.json").writeText("{not_valid_json!!!", Charsets.UTF_8)
        assertNull(store.loadLocalMatch(GameCatalog.RISK_ID))
    }

    @Test
    fun onlineSessionPointerRespectsExpiryAndExpectedRoomCodeClear() {
        val dir = tempFolder.newFolder("online_pointer")
        val store = ActiveMatchPersistenceStore(dir)

        store.saveActiveOnlineSession(
            ActiveOnlineSessionPointer(
                gameId = GameCatalog.MARS_ID,
                roomCode = "ab12cd",
                savedAtEpochMs = 1_000_000L,
            ),
        )

        // Fresh load normalizes roomCode to uppercase
        val loaded = store.loadActiveOnlineSession(maxAgeMs = 3_600_000L, nowEpochMs = 2_000_000L)
        assertNotNull(loaded)
        assertEquals("AB12CD", loaded!!.roomCode)
        assertEquals(GameCatalog.MARS_ID, loaded.gameId)

        // Mismatched expectedRoomCode should NOT clear the active pointer
        store.clearActiveOnlineSession(expectedRoomCode = "OTHER1")
        assertNotNull(store.loadActiveOnlineSession(maxAgeMs = 3_600_000L, nowEpochMs = 2_000_000L))

        // Expired pointer auto-clears and returns null
        assertNull(store.loadActiveOnlineSession(maxAgeMs = 3_600_000L, nowEpochMs = 5_000_000L))
    }
}

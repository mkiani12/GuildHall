package com.example.games.deadofwinter

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowDieInstance
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowLocationState
import com.example.games.deadofwinter.model.DowLogEntry
import com.example.games.deadofwinter.ui.components.DOW_SIX_CORE_LOCATION_IDS
import com.example.games.deadofwinter.ui.components.DowActivityFilter
import com.example.games.deadofwinter.ui.components.DowInjurySeverity
import com.example.games.deadofwinter.ui.components.computeInjuryProfile
import com.example.games.deadofwinter.ui.components.detectLocationIdFromLog
import com.example.games.deadofwinter.ui.components.filterActivityLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DowActivityLogAndInjuryTest {

    @Test
    fun activityLogDetectsMovementsAndAllSixOuterLocationsAndRespectsPrivacy() {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 901L),
            sessionId = "dow_activity_log_unit",
        )

        val entries = listOf(
            DowLogEntry("l1", 1, "Aria moves a survivor from The Colony to Police Station.", "MOVE"),
            DowLogEntry("l2", 1, "Aria searches Grocery Store and keeps a card.", "SEARCH"),
            DowLogEntry("l3", 1, "Bram builds a barricade at School.", "BARRICADE"),
            DowLogEntry("l4", 2, "Bram attacks a zombie at Library with a 5.", "ATTACK"),
            DowLogEntry("l5", 2, "Aria moves to Hospital.", "MOVE"),
            DowLogEntry("l6", 2, "Bram searches Gas Station and adds noise.", "SEARCH"),
            DowLogEntry("l7", 2, "Bram secretly sabotaged the crisis pile.", "CRISIS", privateToPlayerId = "p2"),
        )
        val state = base.copy(log = entries)

        // All six core locations are detected cleanly
        assertEquals(DowBoard.POLICE, detectLocationIdFromLog(entries[0]))
        assertEquals(DowBoard.GROCERY, detectLocationIdFromLog(entries[1]))
        assertEquals(DowBoard.SCHOOL, detectLocationIdFromLog(entries[2]))
        assertEquals(DowBoard.LIBRARY, detectLocationIdFromLog(entries[3]))
        assertEquals(DowBoard.HOSPITAL, detectLocationIdFromLog(entries[4]))
        assertEquals(DowBoard.GAS, detectLocationIdFromLog(entries[5]))
        assertEquals(6, DOW_SIX_CORE_LOCATION_IDS.size)

        // Loyal viewer p1 MUST NOT see p2's private entry
        val visibleToP1 = filterActivityLog(state, viewerId = "p1")
        assertEquals(6, visibleToP1.size)
        assertFalse(visibleToP1.any { it.entry.id == "l7" })
        // Newest-first ordering
        assertEquals("l6", visibleToP1.first().entry.id)

        // Betrayer p2 sees their own private entry
        val visibleToP2 = filterActivityLog(state, viewerId = "p2")
        assertEquals(7, visibleToP2.size)
        assertTrue(visibleToP2.any { it.entry.id == "l7" })

        // Filter by MOVEMENTS only
        val movesOnly = filterActivityLog(state, viewerId = "p1", filter = DowActivityFilter.MOVEMENTS)
        assertEquals(listOf("l5", "l1"), movesOnly.map { it.entry.id })

        // Filter by LOCATION_ACTIONS only
        val actionsOnly = filterActivityLog(state, viewerId = "p1", filter = DowActivityFilter.LOCATION_ACTIONS)
        assertEquals(listOf("l6", "l4", "l3", "l2"), actionsOnly.map { it.entry.id })

        // Filter by specific outer location (Hospital)
        val hospitalOnly = filterActivityLog(state, viewerId = "p1", locationFilterId = DowBoard.HOSPITAL)
        assertEquals(listOf("l5"), hospitalOnly.map { it.entry.id })
    }

    @Test
    fun injuryProfileEscalatesCrimsonParchmentWashAndFrostbiteWarning() {
        val healthy = computeInjuryProfile(wounds = 0, frostbite = 0, woundLimit = 3)
        val wounded = computeInjuryProfile(wounds = 1, frostbite = 0, woundLimit = 3)
        val frostbitten = computeInjuryProfile(wounds = 0, frostbite = 1, woundLimit = 3)
        val critical = computeInjuryProfile(wounds = 1, frostbite = 1, woundLimit = 3)
        val fallen = computeInjuryProfile(wounds = 2, frostbite = 1, woundLimit = 3)

        assertEquals(DowInjurySeverity.HEALTHY, healthy.severity)
        assertEquals(0f, healthy.crimsonWashAlpha, 0.0001f)
        assertFalse(healthy.frostbiteSpreadWarning)

        assertEquals(DowInjurySeverity.INJURED, wounded.severity)
        assertFalse(wounded.frostbiteSpreadWarning)

        assertEquals(DowInjurySeverity.INJURED, frostbitten.severity)
        assertTrue(frostbitten.frostbiteSpreadWarning)
        assertTrue(frostbitten.frostbiteTintAlpha > 0f)

        assertEquals(DowInjurySeverity.CRITICAL, critical.severity)
        assertTrue(critical.frostbiteSpreadWarning)

        assertEquals(DowInjurySeverity.FALLEN, fallen.severity)
        assertFalse(fallen.frostbiteSpreadWarning)

        // Red-tinted parchment overlay intensifies monotonically with damage
        assertTrue(healthy.crimsonWashAlpha < wounded.crimsonWashAlpha)
        assertTrue(wounded.crimsonWashAlpha < critical.crimsonWashAlpha)
        assertTrue(critical.crimsonWashAlpha < fallen.crimsonWashAlpha)
        assertTrue(wounded.edgeVignetteAlpha < critical.edgeVignetteAlpha)
        assertTrue(critical.edgeVignetteAlpha < fallen.edgeVignetteAlpha)
    }

    @Test
    fun engineZombieAttackLogIncludesOuterLocationName() {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 902L, crossroadsEnabled = false),
            sessionId = "dow_attack_log_loc",
        )
        val p1 = base.players.first()
        val surv = p1.survivors.first().copy(locationId = DowBoard.HOSPITAL)
        val highDie = DowDieInstance(id = "die_6", kindId = "standard_d6", faceId = "6", rank = 6, spent = false)
        val updatedP1 = p1.copy(
            survivors = listOf(surv) + p1.survivors.drop(1),
            dice = listOf(highDie),
            unusedDice = listOf(6),
        )
        val hospitalState = (base.locations[DowBoard.HOSPITAL] ?: DowLocationState(DowBoard.HOSPITAL)).copy(zombies = 2)
        val prepared = base.copy(
            activePlayerIndex = 0,
            players = listOf(updatedP1) + base.players.drop(1),
            locations = base.locations + (DowBoard.HOSPITAL to hospitalState),
        )

        val outcome = DowEngine.applyAction(
            prepared,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.ATTACK_ZOMBIE,
                survivorId = surv.instanceId,
                dieId = highDie.id,
            ),
        )

        val hospitalLogs = filterActivityLog(
            state = outcome.state,
            viewerId = p1.id,
            filter = DowActivityFilter.LOCATION_ACTIONS,
            locationFilterId = DowBoard.HOSPITAL,
        )
        assertTrue(
            "Expected Hospital zombie attack to be attributed to Hospital in activity log",
            hospitalLogs.any { it.entry.category == "ATTACK" && it.entry.summary.contains("Hospital") },
        )
    }
}

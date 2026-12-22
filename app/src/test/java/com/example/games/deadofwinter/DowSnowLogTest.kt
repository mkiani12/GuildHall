package com.example.games.deadofwinter

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowLogEntry
import com.example.games.deadofwinter.ui.components.DowSnowLogCategory
import com.example.games.deadofwinter.ui.components.filterSnowLog
import com.example.games.deadofwinter.ui.components.snowLogCategoryFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DowSnowLogTest {

    private val base = DowEngine.createNewMatch(
        seats = listOf(
            LobbySeat("p1", "Aria", 0, host = true),
            LobbySeat("p2", "Bram", 1),
        ),
        mode = GameMode.PASS_AND_PLAY,
        settings = DowGameSettings(randomSeed = 77L),
        sessionId = "dow_snow_log_unit",
    )

    @Test
    fun snowLogFiltersByCategoryPlayerPrivacyAndNewestFirst() {
        val entries = listOf(
            DowLogEntry("l1", 1, "Aria moves a survivor to Hospital.", "MOVE", actorPlayerId = "p1"),
            DowLogEntry("l2", 1, "Bram searches Grocery Store.", "SEARCH", actorPlayerId = "p2"),
            DowLogEntry("l3", 1, "Aria attacks a zombie at Library.", "ATTACK", actorPlayerId = "p1"),
            DowLogEntry("l4", 1, "Aria cast a vote on Crossroads: The Horde.", "CROSSROADS", actorPlayerId = "p1"),
            DowLogEntry("l5", 1, "Bram secretly sabotaged the crisis pile.", "CRISIS", privateToPlayerId = "p2", actorPlayerId = "p2"),
            DowLogEntry("l6", 2, "The bite spreads at Hospital to Carla.", "BITE", actorPlayerId = "p1"),
        )
        val state = base.copy(log = entries)

        val allForP1 = filterSnowLog(state, viewerId = "p1")
        assertEquals(listOf("l6", "l4", "l3", "l2", "l1"), allForP1.map { it.id })
        assertFalse("Private entries must stay hidden from other players", allForP1.any { it.id == "l5" })
        assertTrue(filterSnowLog(state, viewerId = "p2").any { it.id == "l5" })

        assertEquals(
            listOf("l1"),
            filterSnowLog(state, viewerId = "p1", category = DowSnowLogCategory.MOVE).map { it.id },
        )
        assertEquals(
            listOf("l3"),
            filterSnowLog(state, viewerId = "p1", category = DowSnowLogCategory.COMBAT).map { it.id },
        )
        assertEquals(
            listOf("l4"),
            filterSnowLog(state, viewerId = "p1", category = DowSnowLogCategory.CROSSROADS).map { it.id },
        )
        assertEquals(
            listOf("l6"),
            filterSnowLog(state, viewerId = "p1", category = DowSnowLogCategory.BITE).map { it.id },
        )
        assertEquals(
            listOf("l6", "l4", "l3", "l1"),
            filterSnowLog(state, viewerId = "p1", playerId = "p1").map { it.id },
        )
        assertEquals(
            listOf("l2"),
            filterSnowLog(state, viewerId = "p1", playerId = "p2").map { it.id },
        )
    }

    @Test
    fun snowLogMapsEngineCategoriesIntoReadableGroups() {
        assertEquals(DowSnowLogCategory.MOVE, snowLogCategoryFor("MOVE"))
        assertEquals(DowSnowLogCategory.COMBAT, snowLogCategoryFor("ATTACK"))
        assertEquals(DowSnowLogCategory.COMBAT, snowLogCategoryFor("BARRICADE"))
        assertEquals(DowSnowLogCategory.SEARCH, snowLogCategoryFor("SEARCH"))
        assertEquals(DowSnowLogCategory.ABILITY, snowLogCategoryFor("ABILITY"))
        assertEquals(DowSnowLogCategory.CRISIS, snowLogCategoryFor("CRISIS"))
        assertEquals(DowSnowLogCategory.CROSSROADS, snowLogCategoryFor("CROSSROADS"))
        assertEquals(DowSnowLogCategory.BITE, snowLogCategoryFor("BITE"))
        assertEquals(DowSnowLogCategory.BITE, snowLogCategoryFor("DEATH"))
        assertEquals(DowSnowLogCategory.VOTE, snowLogCategoryFor("VOTE"))
        assertEquals(DowSnowLogCategory.COLONY, snowLogCategoryFor("COLONY"))
    }
}

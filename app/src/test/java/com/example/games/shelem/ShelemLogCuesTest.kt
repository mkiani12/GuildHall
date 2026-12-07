package com.example.games.shelem

import com.example.games.shelem.model.ShelemLogEntry
import com.example.games.shelem.model.ShelemLogKind
import com.example.games.shelem.ui.screens.ShelemLogCue
import com.example.games.shelem.ui.screens.shelemLogCues
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Log cues are derived only from newly observed entries. The match screen seeds
 * its cursor with every existing id, so a resume or an online snapshot never
 * replays a flight, gather or bid token.
 */
class ShelemLogCuesTest {

    @Test
    fun realEntriesBecomeCuesInOrderAndUnknownOnesAreIgnored() {
        val entries = listOf(
            ShelemLogEntry(
                id = "bid-1",
                roundNumber = 2,
                kind = ShelemLogKind.BID,
                seat = 1,
                amount = 105,
            ),
            ShelemLogEntry(
                id = "pass-1",
                roundNumber = 2,
                kind = ShelemLogKind.PASS,
                seat = 2,
            ),
            ShelemLogEntry(
                id = "play-1",
                roundNumber = 2,
                kind = ShelemLogKind.CARD_PLAYED,
                seat = 0,
                cardId = "HA",
            ),
            ShelemLogEntry(
                id = "trick-1",
                roundNumber = 2,
                kind = ShelemLogKind.TRICK_WON,
                seat = 0,
                amount = 15,
            ),
            ShelemLogEntry(
                id = "deal-1",
                roundNumber = 2,
                kind = ShelemLogKind.DEAL,
                seat = 0,
                amount = 12,
            ),
            ShelemLogEntry(
                id = "play-bad",
                roundNumber = 2,
                kind = ShelemLogKind.CARD_PLAYED,
                seat = 1,
                cardId = "NOT_A_CARD",
            ),
        )

        val cues = shelemLogCues(entries)
        assertEquals(4, cues.size)
        assertEquals(listOf("bid-1", "pass-1", "play-1", "trick-1"), cues.map { it.id })

        val bid = cues[0] as ShelemLogCue.BidPlaced
        assertEquals(1, bid.seat)
        assertEquals(105, bid.amount)

        val pass = cues[1] as ShelemLogCue.Passed
        assertEquals(2, pass.seat)

        val play = cues[2] as ShelemLogCue.CardPlayed
        assertEquals(0, play.seat)
        assertEquals("HA", play.card.id)

        val trick = cues[3] as ShelemLogCue.TrickWon
        assertEquals(0, trick.seat)
        assertEquals(15, trick.amount)
    }

    @Test
    fun entriesWithoutRequiredFieldsDoNotProduceCues() {
        val cues = shelemLogCues(
            listOf(
                ShelemLogEntry(id = "bid", roundNumber = 1, kind = ShelemLogKind.BID, seat = 1),
                ShelemLogEntry(
                    id = "play",
                    roundNumber = 1,
                    kind = ShelemLogKind.CARD_PLAYED,
                    cardId = "HA",
                ),
                ShelemLogEntry(id = "win", roundNumber = 1, kind = ShelemLogKind.TRICK_WON),
                ShelemLogEntry(id = "pass", roundNumber = 1, kind = ShelemLogKind.PASS),
            ),
        )
        assertTrue(cues.isEmpty())
    }
}

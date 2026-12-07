package com.example.games.shelem

import com.example.games.shelem.model.ShelemDeck
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlay
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemTrick
import com.example.games.shelem.ui.screens.shelemSettledTrick
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/**
 * The completed trick must stay visible after the engine clears currentTrick.
 * This is the reduce-motion path (no gather cue) and the post-gather state.
 */
class ShelemTrickDisplayTest {

    private fun trick(index: Int = 1): ShelemTrick {
        val cards = ShelemDeck.standardCards.take(4)
        return ShelemTrick(
            index = index,
            leaderSeat = 0,
            participantSeats = listOf(0, 1, 2, 3),
            plays = cards.mapIndexed { seat, card -> ShelemPlay(seat = seat, card = card) },
            winnerSeat = 2,
            points = 7,
        )
    }

    private fun state(
        phase: ShelemPhase = ShelemPhase.PLAYING,
        currentTrick: ShelemTrick? = null,
        lastTrick: ShelemTrick? = null,
    ): ShelemMatchState = ShelemMatchState(
        sessionId = "trick-display",
        rules = ShelemRules.DEFAULT,
        mode = ShelemPlayMode.PASS_AND_PLAY,
        phase = phase,
        players = (0 until 4).map { seat ->
            ShelemPlayer(seat = seat, id = "p$seat", name = "P$seat")
        },
        currentTrick = currentTrick,
        lastTrick = lastTrick,
    )

    @Test
    fun completedTrickStaysOnTheSeatsBetweenPlays() {
        val last = trick()
        assertSame(
            last,
            shelemSettledTrick(state(lastTrick = last), gatherActive = false),
        )
    }

    @Test
    fun gatherOwnsTheSlotsWhileItRuns() {
        assertNull(
            shelemSettledTrick(state(lastTrick = trick()), gatherActive = true),
        )
    }

    @Test
    fun liveCurrentTrickWinsOverTheSettledTrick() {
        assertNull(
            shelemSettledTrick(
                state(currentTrick = trick(index = 2), lastTrick = trick()),
                gatherActive = false,
            ),
        )
    }

    @Test
    fun nonPlayingPhasesHideTheSettledTrick() {
        assertNull(
            shelemSettledTrick(
                state(phase = ShelemPhase.BIDDING, lastTrick = trick()),
                gatherActive = false,
            ),
        )
        assertNull(
            shelemSettledTrick(
                state(phase = ShelemPhase.HAND_SCORING, lastTrick = trick()),
                gatherActive = false,
            ),
        )
    }

    @Test
    fun noSettledTrickWithoutALastTrick() {
        assertNull(shelemSettledTrick(state(), gatherActive = false))
    }
}

package com.example.games.monopoly.engine

import com.example.core.audio.BoardSfx
import com.example.games.monopoly.model.MonopolyGameState

data class ScheduledMonopolySfx(
    val sfx: BoardSfx,
    val delayMs: Long = 0L,
)

/**
 * Pure state-transition detector that derives immersive vintage Monopoly audio cues
 * (dice roll, passing GO, paying rent, buying deeds, drawing Chance/Chest cards)
 * consistently across human turns, bot turns, Nearby local sync, and Online sync.
 */
object MonopolyAudioCueDetector {

    fun detectCues(
        previous: MonopolyGameState?,
        next: MonopolyGameState,
    ): List<ScheduledMonopolySfx> {
        if (previous == null || previous.matchId != next.matchId || next.revision <= previous.revision) {
            return emptyList()
        }
        val cues = mutableListOf<ScheduledMonopolySfx>()
        val prevMaxLogSeq = previous.logs.maxOfOrNull { it.seq } ?: 0
        val newLogs = next.logs.filter { it.seq > prevMaxLogSeq }

        // 1. Dice rolled
        val diceRolled = next.lastRollSeq > previous.lastRollSeq
        if (diceRolled) {
            cues.add(ScheduledMonopolySfx(BoardSfx.MONOPOLY_DICE_ROLL, delayMs = 0L))
        }

        // 2. Passed or landed on GO (salary collected)
        val passedGo = newLogs.any { entry ->
            val en = entry.textEn
            en.contains("passed GO", ignoreCase = true) ||
                en.contains("landed exactly on GO", ignoreCase = true) ||
                en.contains("passing GO", ignoreCase = true)
        }
        if (passedGo) {
            cues.add(
                ScheduledMonopolySfx(
                    sfx = BoardSfx.MONOPOLY_PASS_GO,
                    delayMs = if (diceRolled) 360L else 60L,
                ),
            )
        }

        // 3. Property purchased (direct purchase or auction win)
        val boughtProperty = next.properties.any { (idx, nextProp) ->
            val prevOwner = previous.properties[idx]?.ownerId
            prevOwner == null && nextProp.ownerId != null
        }
        if (boughtProperty) {
            cues.add(ScheduledMonopolySfx(BoardSfx.MONOPOLY_BUY_PROPERTY, delayMs = 0L))
        }

        // 4. Paid rent (owner rentCollected increased, or rent debt created/settled)
        val prevRentById = previous.players.associate { it.id to it.rentCollected }
        val rentCollectedIncreased = next.players.any { p ->
            p.rentCollected > (prevRentById[p.id] ?: 0)
        }
        val rentDebtTriggered = previous.pendingDebt == null &&
            next.pendingDebt?.reasonEn?.contains("Rent", ignoreCase = true) == true
        if (rentCollectedIncreased || rentDebtTriggered) {
            val rentDelay = when {
                diceRolled && passedGo -> 740L
                diceRolled -> 440L
                else -> 0L
            }
            cues.add(ScheduledMonopolySfx(BoardSfx.MONOPOLY_PAY_RENT, delayMs = rentDelay))
        }

        // 5. Chance or Community Chest card drawn
        val prevCardSeq = previous.lastDrawnCard?.seq ?: 0
        val nextCardSeq = next.lastDrawnCard?.seq ?: 0
        if (next.lastDrawnCard != null && nextCardSeq > prevCardSeq) {
            val cardDelay = when {
                diceRolled && passedGo -> 640L
                diceRolled -> 380L
                else -> 0L
            }
            cues.add(ScheduledMonopolySfx(BoardSfx.MONOPOLY_CARD_DRAW, delayMs = cardDelay))
        }

        return cues
    }
}

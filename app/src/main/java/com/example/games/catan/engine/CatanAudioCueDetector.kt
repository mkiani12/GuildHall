package com.example.games.catan.engine

import com.example.core.audio.BoardSfx
import com.example.games.catan.model.CatanGameState
import com.example.games.catan.model.CatanPhase

data class CatanAudioCue(
    val sfx: BoardSfx,
    val delayMs: Long = 0L,
)

/**
 * Pure state-transition detector for Catan Classic vintage sound effects.
 * Plays uniformly across Pass & Play, Nearby P2P, and Online Firestore syncs.
 */
object CatanAudioCueDetector {

    fun detectCues(prev: CatanGameState?, next: CatanGameState): List<CatanAudioCue> {
        if (prev == null || prev.matchId != next.matchId || next.revision <= prev.revision) {
            return emptyList()
        }
        val cues = mutableListOf<CatanAudioCue>()

        // 1. Victory fanfare
        if (prev.phase != CatanPhase.GAME_OVER && next.phase == CatanPhase.GAME_OVER) {
            cues.add(CatanAudioCue(BoardSfx.MILESTONE_FANFARE, 0L))
            return cues
        }

        // 2. Dice roll & harvest / robber ambush
        val rolledNew = next.lastHarvest != null && next.lastHarvest.seq != prev.lastHarvest?.seq
        if (rolledNew) {
            cues.add(CatanAudioCue(BoardSfx.CATAN_DICE_ROLL, 0L))
            val harvest = next.lastHarvest!!
            if (harvest.diceTotal == 7) {
                cues.add(CatanAudioCue(BoardSfx.CATAN_ROBBER_AMBUSH, 290L))
            } else if (harvest.gainsByPlayer.isNotEmpty()) {
                cues.add(CatanAudioCue(BoardSfx.CATAN_HARVEST, 260L))
            }
        }

        // 3. Building placement (settlement, city, road)
        val builtRoad = next.roads.size > prev.roads.size
        val builtStructure = next.buildings.size > prev.buildings.size ||
            next.buildings.values.count { it.kind.name == "CITY" } >
            prev.buildings.values.count { it.kind.name == "CITY" }
        if (builtStructure || builtRoad) {
            cues.add(CatanAudioCue(BoardSfx.CATAN_BUILD, 0L))
        }

        // 4. Special award claimed (Longest Road / Largest Army)
        val claimedRoad = next.longestRoadHolderId != null && next.longestRoadHolderId != prev.longestRoadHolderId
        val claimedArmy = next.largestArmyHolderId != null && next.largestArmyHolderId != prev.largestArmyHolderId
        if (claimedRoad || claimedArmy) {
            cues.add(CatanAudioCue(BoardSfx.MILESTONE_FANFARE, 180L))
        }

        // 5. Robber moved (without dice 7 trigger, e.g. after Knight or manual move)
        if (!rolledNew && next.robberHexId != prev.robberHexId) {
            cues.add(CatanAudioCue(BoardSfx.CATAN_ROBBER_AMBUSH, 0L))
        }

        // 6. Development Card drawn or played
        if (next.lastDevCardReveal != null && next.lastDevCardReveal.seq != prev.lastDevCardReveal?.seq) {
            cues.add(CatanAudioCue(BoardSfx.MONOPOLY_CARD_DRAW, 0L))
        }

        // 7. Completed trade (player or maritime)
        val prevTrades = prev.players.sumOf { it.tradesCompleted }
        val nextTrades = next.players.sumOf { it.tradesCompleted }
        if (nextTrades > prevTrades) {
            cues.add(CatanAudioCue(BoardSfx.CATAN_HARBOR_TRADE, 0L))
        } else if (prev.activeTrade == null && next.activeTrade != null) {
            cues.add(CatanAudioCue(BoardSfx.TRADE_PROPOSE, 0L))
        }

        return cues
    }
}

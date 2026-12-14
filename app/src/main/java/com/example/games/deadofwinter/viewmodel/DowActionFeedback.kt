package com.example.games.deadofwinter.viewmodel

import com.example.core.audio.BoardSfx
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionOutcome
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowSurvivorState

/**
 * Short-lived tabletop focus target published for the Risk-like action-focus camera.
 * Kept transport-free: it is derived in the ViewModel and consumed only by the match workspace.
 */
data class DowActionFocus(
    val sequence: Long,
    val actionType: String,
    val labelEn: String,
    val labelFa: String,
    val locationId: String?,
    val survivorId: String?,
    /**
     * True when the local viewer performed this action. The portrait workspace keeps its old
     * behavior (no blocking pulse for your own taps); the board camera animates every action.
     */
    val ownAction: Boolean = false,
)

/**
 * Pure mapping from an accepted engine action to (a) the focus target used by the optional
 * zoom/pulse camera and (b) the synthesized tabletop cues played by the ViewModel.
 */
object DowActionFeedback {

    fun label(type: String): Pair<String, String> = when (type) {
        DowActionTypes.MOVE -> "Move" to "حرکت"
        DowActionTypes.ATTACK_ZOMBIE, DowActionTypes.ATTACK_SURVIVOR, DowActionTypes.ATTACK_BANDIT ->
            "Attack" to "حمله"
        DowActionTypes.SEARCH, DowActionTypes.RESOLVE_SEARCH -> "Search" to "جست‌وجو"
        DowActionTypes.BARRICADE -> "Barricade" to "سنگر"
        DowActionTypes.CLEAN_WASTE -> "Clean Waste" to "پاک‌سازی زباله"
        DowActionTypes.PLAY_ITEM -> "Play Item" to "بازی کالا"
        DowActionTypes.ADD_TO_CRISIS -> "Crisis" to "بحران"
        DowActionTypes.SPEND_FOOD -> "Food" to "غذا"
        DowActionTypes.USE_ABILITY -> "Ability" to "توانایی"
        DowActionTypes.BUILD_IMPROVEMENT -> "Improvement" to "بهسازی"
        DowActionTypes.CONTAIN_RAXXON -> "Raxxon" to "راکسون"
        DowActionTypes.END_TURN -> "End Turn" to "پایان نوبت"
        DowActionTypes.RESOLVE_COLONY_PHASE -> "Colony Phase" to "مرحله کلنی"
        DowActionTypes.RESOLVE_CROSSROADS -> "Crossroads" to "چهارراه"
        DowActionTypes.DRAW_PANIC_CARD, DowActionTypes.RESOLVE_PANIC -> "Panic" to "وحشت"
        DowActionTypes.TOGGLE_REST -> "Rest" to "استراحت"
        DowActionTypes.DRAW_SCAVENGER_GEAR, DowActionTypes.RESOLVE_SCAVENGER_GEAR -> "Gear" to "تجهیزات"
        DowActionTypes.CHOOSE_BITE_SPREAD -> "Bite" to "گاز"
        DowActionTypes.VOTE_TO_EXILE, DowActionTypes.CAST_EXILE_VOTE -> "Vote" to "رأی"
        DowActionTypes.HAND_OFF -> "Hand Off" to "تحویل کالا"
        DowActionTypes.REQUEST_CARD -> "Request Card" to "درخواست کارت"
        DowActionTypes.RESPOND_CARD_REQUEST -> "Card Request" to "پاسخ به درخواست"
        DowActionTypes.ATTRACT -> "Attract" to "جذب"
        else -> "Action" to "اقدام"
    }

    fun focusFor(
        sequence: Long,
        previous: DowGameState?,
        next: DowGameState,
        action: DowAction?,
    ): DowActionFocus? {
        if (action == null) return null
        if (action.actionType == DowActionTypes.HEARTBEAT ||
            action.actionType == DowActionTypes.DISCONNECT ||
            action.actionType == DowActionTypes.RECLAIM_SEAT
        ) {
            return null
        }
        val actor = resolveFocusSurvivor(previous, next, action)
        val locationId = resolveFocusLocation(previous, next, action, actor)
        val (labelEn, labelFa) = label(action.actionType)
        return DowActionFocus(
            sequence = sequence,
            actionType = action.actionType,
            labelEn = labelEn,
            labelFa = labelFa,
            locationId = locationId,
            survivorId = actor?.instanceId,
        )
    }

    fun sfxFor(
        previous: DowGameState?,
        next: DowGameState,
        action: DowAction?,
        outcome: DowActionOutcome,
    ): List<BoardSfx> {
        if (previous == null && action == null) return emptyList()
        val cues = mutableListOf<BoardSfx>()
        if (action != null) {
            val fuelUsed = action.itemId?.let { DowContent.itemById(it)?.playEffect == DowPlayEffect.FUEL_MOVE } == true
            when (action.actionType) {
                DowActionTypes.MOVE -> cues += if (fuelUsed) BoardSfx.DOW_FUEL else BoardSfx.DOW_MOVE
                DowActionTypes.PLAY_ITEM -> if (fuelUsed) cues += BoardSfx.DOW_FUEL
                DowActionTypes.ATTRACT -> cues += BoardSfx.DOW_WALK
            }
        }

        val frostBefore = previous?.let(::totalFrostbite) ?: 0
        val frostAfter = totalFrostbite(next)
        if (frostAfter > frostBefore) cues += BoardSfx.DOW_FROSTBITE

        val damageBefore = previous?.let(::totalDamage) ?: 0
        if (totalDamage(next) > damageBefore && frostAfter <= frostBefore) {
            cues += BoardSfx.DOW_DAMAGE
        }

        val zombiesBefore = previous?.let(::totalZombies) ?: 0
        val zombiesAfter = totalZombies(next)
        if (zombiesAfter > zombiesBefore) cues += BoardSfx.DOW_ZOMBIE_ADDED

        if (next.activeCrossroads?.cardId != previous?.activeCrossroads?.cardId &&
            next.activeCrossroads != null
        ) {
            cues += BoardSfx.DOW_CROSSROADS
        }

        // A triggering crossroads also deserves its parchment cue even if the outcome is
        // transported separately (e.g. host-published state without a local action).
        if (outcome.triggeredCrossroadsId != null && BoardSfx.DOW_CROSSROADS !in cues) {
            cues += BoardSfx.DOW_CROSSROADS
        }
        return cues.distinct()
    }

    fun totalZombies(state: DowGameState): Int =
        state.colony.entranceZombies.sum() + (state.raxxon?.specialZombies ?: 0) +
            state.locations.values.sumOf { it.zombies + it.specialZombies + it.bandits }

    fun totalDamage(state: DowGameState): Int =
        state.players.sumOf { player ->
            player.survivors.sumOf { survivor ->
                survivor.wounds + survivor.despair + (if (survivor.isDead) 1 else 0)
            }
        }

    fun totalFrostbite(state: DowGameState): Int =
        state.players.sumOf { player -> player.survivors.sumOf { it.frostbite } }

    private fun resolveFocusSurvivor(
        previous: DowGameState?,
        next: DowGameState,
        action: DowAction,
    ): DowSurvivorState? {
        val explicitId = action.survivorId ?: action.targetSurvivorId
        if (explicitId != null) {
            val explicit = next.allSurvivors().firstOrNull { it.second.instanceId == explicitId }?.second
            if (explicit != null) return explicit
            previous?.allSurvivors()?.firstOrNull { it.second.instanceId == explicitId }?.let { return it.second }
        }
        val actorId = action.senderId
        if (actorId.isNotBlank()) {
            val actorPlayer = next.playerById(actorId) ?: previous?.playerById(actorId)
            actorPlayer?.livingSurvivors()?.firstOrNull()?.let { return it }
        }
        return next.activePlayer()?.livingSurvivors()?.firstOrNull()
    }

    private fun resolveFocusLocation(
        previous: DowGameState?,
        next: DowGameState,
        action: DowAction,
        survivor: DowSurvivorState?,
    ): String? {
        if (action.actionType == DowActionTypes.END_TURN) {
            val prior = previous?.activePlayer()?.livingSurvivors()?.firstOrNull()
            if (prior != null) return prior.locationId
        }
        if (action.actionType == DowActionTypes.RESOLVE_COLONY_PHASE ||
            action.actionType == DowActionTypes.CLEAN_WASTE ||
            action.actionType == DowActionTypes.SPEND_FOOD ||
            action.actionType == DowActionTypes.ADD_TO_CRISIS ||
            action.actionType == DowActionTypes.RESOLVE_PANIC ||
            action.actionType == DowActionTypes.DRAW_PANIC_CARD
        ) {
            return DowBoard.COLONY_ID
        }
        return survivor?.locationId
            ?: action.destinationId
            ?: action.locationId
            ?: next.activePlayer()?.livingSurvivors()?.firstOrNull()?.locationId
            ?: DowBoard.COLONY_ID
    }
}

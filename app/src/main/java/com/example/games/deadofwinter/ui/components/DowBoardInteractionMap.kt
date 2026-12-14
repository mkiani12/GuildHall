package com.example.games.deadofwinter.ui.components

import com.example.games.deadofwinter.engine.DowColonyPhaseStep
import com.example.games.deadofwinter.model.DowActionTypes

/**
 * Board region an interaction should frame and animate.
 *
 * Names follow the physical colony card and tabletop layout: the occupant band, pantry column,
 * morale rail, waste heap, crisis slot, objective plate and round track on the colony card, plus
 * the shared floor plan and its six numbered doors, and the outskirt location cards.
 */
enum class DowBoardAnimZone {
    /** The acting survivor's location card (any outskirt site). */
    LOCATION,
    /** The blue colony floor plan between the six entrances. */
    COLONY_FLOOR,
    /** The six numbered zombie entrances on the colony walls. */
    COLONY_DOORS,
    /** The survivor occupant rail and people-in-care band at the colony. */
    COLONY_OCCUPANTS,
    /** The food pantry column at the colony card's north-east corner. */
    PANTRY,
    /** The waste heap in the colony instrument band. */
    WASTE,
    /** The crisis card slot and sealed contribution stack. */
    CRISIS_SLOT,
    /** The 0..10 morale rail down the colony card's east wall. */
    MORALE_RAIL,
    /** The round track along the bottom of the colony card. */
    ROUND_TRACK,
    /** The main-objective progress plate in the instrument band. */
    OBJECTIVE,
    /** No board movement; session plumbing that must not steal the camera. */
    NONE,
}

/** Visual treatment layered on [DowBoardAnimZone] while its camera hold plays. */
enum class DowBoardEmphasis {
    /** Static hold, no flourish. */
    NONE,
    /** Soft ring pulse for ordinary, reversible survivor actions. */
    PULSE,
    /** Hard seal/stamp for committed colony instruments (crisis, exile, objective). */
    STAMP,
    /** Lateral wipe for clearing or pulling tokens across the board. */
    SWEEP,
    /** Travelling token for supplies moving from hand to instrument. */
    FLIGHT,
    /** High-salience alarm flash for violence, bites and exposure. */
    FLASH,
    /** Heavy drop/shake for zombies striking the colony doors. */
    SLAM,
}

/**
 * One camera + animation beat for an interaction.
 *
 * @property zone board region the camera frames during the hold.
 * @property holdMs how long the camera stays parked, in milliseconds.
 * @property emphasis visual treatment layered on the zone while held.
 */
data class DowBoardAnimationPlan(
    val zone: DowBoardAnimZone,
    val holdMs: Long,
    val emphasis: DowBoardEmphasis,
)

/**
 * Single source of truth for mapping Dead of Winter interactions to board animations.
 *
 * The engine stays presentation-agnostic: it emits action-type strings and a colony-phase cursor.
 * This object is the only place that turns those values into "where does the camera go and what
 * does the board do". Board screens, bot vignettes and the colony walkthrough should read from
 * here instead of keeping private action-to-zone tables, so retuning a beat is a one-file change.
 *
 * Design rules:
 * - Survivor actions resolve on the acting survivor's location card ([DowBoardAnimZone.LOCATION]).
 *   Violent or biting beats use [DowBoardEmphasis.FLASH]; ordinary beats use [DowBoardEmphasis.PULSE].
 * - Colony instruments animate on the exact colony region they mutate: pantry, waste heap, crisis
 *   slot, morale rail, occupant rail, objective plate and round track.
 * - Session plumbing (heartbeats, disconnects, seat reclaims) maps to
 *   [DowBoardAnimZone.NONE]/[DowBoardEmphasis.NONE] so it can never steal the camera.
 * - Holds stay within 800..1600ms: long enough to read after the camera glide, short enough to
 *   keep bot turns brisk and well under the 3.4s colony step auto-advance.
 *
 * Every [DowActionTypes] constant has an explicit branch in [planFor]. The `else` is only for
 * unknown wire/debug strings; it never masks a real action.
 */
object DowBoardInteractionMap {

    /** Zone + hold + emphasis for one action-type string (see [DowActionTypes]). */
    fun planFor(actionType: String): DowBoardAnimationPlan = when (actionType) {
        // --- Survivor-level actions: the camera goes to the actor's location card -------------
        DowActionTypes.MOVE -> plan(DowBoardAnimZone.LOCATION, 1_200L, DowBoardEmphasis.PULSE)
        DowActionTypes.SEARCH -> plan(DowBoardAnimZone.LOCATION, 1_300L, DowBoardEmphasis.PULSE)
        DowActionTypes.RESOLVE_SEARCH -> plan(DowBoardAnimZone.LOCATION, 1_200L, DowBoardEmphasis.PULSE)
        DowActionTypes.REPEAT_SEARCH -> plan(DowBoardAnimZone.LOCATION, 1_000L, DowBoardEmphasis.PULSE)
        DowActionTypes.BARRICADE -> plan(DowBoardAnimZone.LOCATION, 1_100L, DowBoardEmphasis.PULSE)
        DowActionTypes.ATTRACT -> plan(DowBoardAnimZone.LOCATION, 1_200L, DowBoardEmphasis.PULSE)
        DowActionTypes.PLAY_ITEM -> plan(DowBoardAnimZone.LOCATION, 1_100L, DowBoardEmphasis.PULSE)
        DowActionTypes.USE_ABILITY -> plan(DowBoardAnimZone.LOCATION, 1_200L, DowBoardEmphasis.PULSE)
        DowActionTypes.HAND_OFF -> plan(DowBoardAnimZone.LOCATION, 1_100L, DowBoardEmphasis.PULSE)
        DowActionTypes.REQUEST_CARD -> plan(DowBoardAnimZone.LOCATION, 1_100L, DowBoardEmphasis.PULSE)
        DowActionTypes.RESPOND_CARD_REQUEST -> plan(DowBoardAnimZone.LOCATION, 1_100L, DowBoardEmphasis.PULSE)
        DowActionTypes.TOGGLE_REST -> plan(DowBoardAnimZone.LOCATION, 1_000L, DowBoardEmphasis.PULSE)
        DowActionTypes.DRAW_SCAVENGER_GEAR -> plan(DowBoardAnimZone.LOCATION, 1_100L, DowBoardEmphasis.PULSE)
        DowActionTypes.RESOLVE_SCAVENGER_GEAR -> plan(DowBoardAnimZone.LOCATION, 1_100L, DowBoardEmphasis.PULSE)
        DowActionTypes.CONTAIN_RAXXON -> plan(DowBoardAnimZone.LOCATION, 1_200L, DowBoardEmphasis.PULSE)

        // --- Violent / exposure beats at the actor's site: louder flash -----------------------
        DowActionTypes.ATTACK_ZOMBIE -> plan(DowBoardAnimZone.LOCATION, 1_300L, DowBoardEmphasis.FLASH)
        DowActionTypes.ATTACK_SURVIVOR -> plan(DowBoardAnimZone.LOCATION, 1_400L, DowBoardEmphasis.FLASH)
        DowActionTypes.ATTACK_BANDIT -> plan(DowBoardAnimZone.LOCATION, 1_250L, DowBoardEmphasis.FLASH)
        DowActionTypes.CHOOSE_BITE_SPREAD -> plan(DowBoardAnimZone.LOCATION, 1_500L, DowBoardEmphasis.FLASH)
        DowActionTypes.RAID_RAXXON -> plan(DowBoardAnimZone.LOCATION, 1_400L, DowBoardEmphasis.FLASH)

        // --- Colony instruments: animate the region that actually changes ---------------------
        DowActionTypes.CLEAN_WASTE -> plan(DowBoardAnimZone.WASTE, 1_200L, DowBoardEmphasis.SWEEP)
        DowActionTypes.ADD_TO_CRISIS -> plan(DowBoardAnimZone.CRISIS_SLOT, 1_300L, DowBoardEmphasis.FLIGHT)
        DowActionTypes.SPEND_FOOD -> plan(DowBoardAnimZone.PANTRY, 1_200L, DowBoardEmphasis.FLIGHT)
        DowActionTypes.BUILD_IMPROVEMENT -> plan(DowBoardAnimZone.OBJECTIVE, 1_400L, DowBoardEmphasis.STAMP)
        DowActionTypes.DRAW_PANIC_CARD -> plan(DowBoardAnimZone.MORALE_RAIL, 1_300L, DowBoardEmphasis.PULSE)
        DowActionTypes.RESOLVE_PANIC -> plan(DowBoardAnimZone.MORALE_RAIL, 1_400L, DowBoardEmphasis.PULSE)
        DowActionTypes.VOTE_TO_EXILE -> plan(DowBoardAnimZone.COLONY_OCCUPANTS, 1_200L, DowBoardEmphasis.STAMP)
        DowActionTypes.CAST_EXILE_VOTE -> plan(DowBoardAnimZone.COLONY_OCCUPANTS, 1_000L, DowBoardEmphasis.STAMP)
        DowActionTypes.END_TURN -> plan(DowBoardAnimZone.ROUND_TRACK, 1_100L, DowBoardEmphasis.PULSE)
        DowActionTypes.RESOLVE_COLONY_PHASE -> plan(DowBoardAnimZone.COLONY_FLOOR, 1_600L, DowBoardEmphasis.FLASH)

        // --- No board movement: modals and session plumbing -----------------------------------
        DowActionTypes.RESOLVE_CROSSROADS -> plan(DowBoardAnimZone.NONE, 1_200L, DowBoardEmphasis.PULSE)
        DowActionTypes.HEARTBEAT -> plan(DowBoardAnimZone.NONE, 800L, DowBoardEmphasis.NONE)
        DowActionTypes.DISCONNECT -> plan(DowBoardAnimZone.NONE, 800L, DowBoardEmphasis.NONE)
        DowActionTypes.RECLAIM_SEAT -> plan(DowBoardAnimZone.NONE, 800L, DowBoardEmphasis.NONE)

        // Documented default for unknown/future wire values only.
        else -> plan(DowBoardAnimZone.NONE, 900L, DowBoardEmphasis.NONE)
    }

    /** Zone + hold + emphasis for one colony-phase step (Food -> Waste -> Crisis -> Zombies -> Round). */
    fun planForColonyStep(step: DowColonyPhaseStep): DowBoardAnimationPlan = when (step) {
        DowColonyPhaseStep.FOOD -> plan(DowBoardAnimZone.PANTRY, 1_500L, DowBoardEmphasis.FLIGHT)
        DowColonyPhaseStep.WASTE -> plan(DowBoardAnimZone.WASTE, 1_400L, DowBoardEmphasis.SWEEP)
        DowColonyPhaseStep.CRISIS -> plan(DowBoardAnimZone.CRISIS_SLOT, 1_500L, DowBoardEmphasis.STAMP)
        DowColonyPhaseStep.ZOMBIES -> plan(DowBoardAnimZone.COLONY_DOORS, 1_600L, DowBoardEmphasis.SLAM)
        DowColonyPhaseStep.ROUND_ADVANCE -> plan(DowBoardAnimZone.ROUND_TRACK, 1_200L, DowBoardEmphasis.PULSE)
    }

    /**
     * True when the action belongs to a colony instrument rather than to the acting survivor's
     * location. Such actions keep the camera on the colony card even when the actor stands at an
     * outskirt site.
     */
    fun isColonyInstrument(actionType: String): Boolean = when (actionType) {
        DowActionTypes.END_TURN,
        DowActionTypes.RESOLVE_COLONY_PHASE,
        DowActionTypes.CLEAN_WASTE,
        DowActionTypes.ADD_TO_CRISIS,
        DowActionTypes.SPEND_FOOD,
        DowActionTypes.VOTE_TO_EXILE,
        DowActionTypes.CAST_EXILE_VOTE,
        DowActionTypes.DRAW_PANIC_CARD,
        DowActionTypes.RESOLVE_PANIC,
        -> true
        else -> false
    }

    private fun plan(
        zone: DowBoardAnimZone,
        holdMs: Long,
        emphasis: DowBoardEmphasis,
    ): DowBoardAnimationPlan = DowBoardAnimationPlan(zone = zone, holdMs = holdMs, emphasis = emphasis)
}

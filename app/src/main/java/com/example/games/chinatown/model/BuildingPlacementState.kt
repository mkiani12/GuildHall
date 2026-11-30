package com.example.games.chinatown.model

/**
 * Immutable state manager tracking up to the last [MAX_UNDO_HISTORY] (3) unfinalized
 * building placements for a player during Chinatown's BUILD phase.
 *
 * Players can inspect, lift a specific accidental placement, or undo their most recent
 * placements back into their hand before finalizing the build phase.
 */
data class BuildingPlacementState(
    val recentActions: List<StagedBuildPlacement> = emptyList(),
) {
    init {
        require(recentActions.size <= MAX_UNDO_HISTORY) {
            "BuildingPlacementState tracks at most $MAX_UNDO_HISTORY unfinalized actions."
        }
    }

    val canUndo: Boolean
        get() = recentActions.isNotEmpty()

    val undoCount: Int
        get() = recentActions.size

    val remainingUndoSlots: Int
        get() = (MAX_UNDO_HISTORY - recentActions.size).coerceAtLeast(0)

    val latestAction: StagedBuildPlacement?
        get() = recentActions.lastOrNull()

    fun isStagedLot(lotId: Int): Boolean =
        recentActions.any { it.lotId == lotId }

    /**
     * Records a newly placed shop tile, keeping only the most recent [MAX_UNDO_HISTORY]
     * unfinalized actions available for undo.
     */
    fun recordPlacement(placement: StagedBuildPlacement): BuildingPlacementState {
        val next = (recentActions + placement).takeLast(MAX_UNDO_HISTORY)
        return copy(recentActions = next)
    }

    /**
     * Pops the most recent unfinalized building action (LIFO), returning the popped action
     * alongside the updated [BuildingPlacementState].
     */
    fun popLast(): Pair<StagedBuildPlacement?, BuildingPlacementState> {
        val last = recentActions.lastOrNull() ?: return null to this
        return last to copy(recentActions = recentActions.dropLast(1))
    }

    /**
     * Removes an unfinalized placement for a specific [lotId] (e.g., when tapping a newly
     * built plot on the board to lift an accidental placement).
     */
    fun removeForLot(lotId: Int): Pair<StagedBuildPlacement?, BuildingPlacementState> {
        val idx = recentActions.indexOfLast { it.lotId == lotId }
        if (idx < 0) return null to this
        val removed = recentActions[idx]
        val next = recentActions.toMutableList().apply { removeAt(idx) }
        return removed to copy(recentActions = next)
    }

    /**
     * Clears all tracked unfinalized building placements (e.g., on phase confirmation or reset).
     */
    fun clear(): BuildingPlacementState = copy(recentActions = emptyList())

    companion object {
        const val MAX_UNDO_HISTORY = 3

        fun fromStagedBuilds(
            stagedBuilds: List<StagedBuildPlacement>,
            playerId: String,
        ): BuildingPlacementState {
            val playerActions = stagedBuilds
                .filter { it.playerId == playerId }
                .takeLast(MAX_UNDO_HISTORY)
            return BuildingPlacementState(recentActions = playerActions)
        }
    }
}

package com.example.games.deadofwinter.engine

import androidx.compose.runtime.Immutable
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.data.DowObjectives
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowLogEntry
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSecretObjectiveEvaluation

enum class DowCoverThreatLevel {
    UNDETECTED,
    WHISPERED,
    EXPOSED,
}

@Immutable
data class DowSabotageHandCard(
    val itemId: String,
    val def: DowItemDef,
    val isCrisisSabotage: Boolean,
)

@Immutable
data class DowBetrayerDossierSnapshot(
    val player: DowPlayerState,
    val evaluation: DowSecretObjectiveEvaluation?,
    val colonyMorale: Int,
    val colonyCollapsed: Boolean,
    val sabotageCardsSlipped: Int,
    val coverCardsContributed: Int,
    val crisisFailures: Int,
    val betrayalActions: Int,
    val wasteHeapSize: Int,
    val colonyEntranceZombies: Int,
    val survivorCasualties: Int,
    val exiledOtherPlayers: Int,
    val livingSurvivorsCount: Int,
    val maxColonySuspicion: Int,
    val suspiciousRivalsCount: Int,
    val coverThreatLevel: DowCoverThreatLevel,
    val sabotageHandCards: List<DowSabotageHandCard>,
    val privateSabotageLog: List<DowLogEntry>,
) {
    /** Overall sabotage readiness percentage combining morale collapse pressure and goal progress. */
    fun overallSabotageFraction(): Float {
        val collapsePart = (1f - (colonyMorale.coerceIn(0, 10) / 10f)).coerceIn(0f, 1f)
        val goalPart = if (evaluation != null && evaluation.target > 0) {
            (evaluation.progress.toFloat() / evaluation.target.toFloat()).coerceIn(0f, 1f)
        } else {
            if (colonyCollapsed) 1f else 0f
        }
        return ((collapsePart * 0.5f) + (goalPart * 0.5f)).coerceIn(0f, 1f)
    }
}

@Immutable
data class DowHiddenObjectiveDeckSummary(
    val secretCardsInPlay: Int,
    val exiledDeckRemaining: Int,
    val betrayalEnabled: Boolean,
    val betrayalGuaranteed: Boolean,
    val isCoop: Boolean,
)

/**
 * Pure domain logic for Dead of Winter's Betrayer mechanics, access gating, covert sabotage
 * telemetry, and hidden objective deck summaries.
 */
object DowBetrayalEngine {

    /**
     * Strict access gate for the Betrayer Secret Sabotage Panel.
     * Only returns true when the current local viewer is an active Betrayer in a non-Co-op match.
     */
    fun canAccessBetrayerPanel(state: DowGameState?, viewerId: String?): Boolean {
        if (state == null || viewerId.isNullOrBlank()) return false
        if (state.isCoop()) return false
        val viewer = state.playerById(viewerId) ?: return false
        return viewer.isBetrayer && !viewer.isEliminated
    }

    /**
     * Builds the Betrayer's classified sabotage dossier, or returns null if [viewerId] is not
     * authorized to access the Betrayer panel.
     */
    fun buildDossier(state: DowGameState, viewerId: String?): DowBetrayerDossierSnapshot? {
        if (!canAccessBetrayerPanel(state, viewerId)) return null
        val player = state.playerById(viewerId) ?: return null
        val evaluation = DowEngine.evaluateSecretObjective(state, player.id)

        // Suspicion heat across bot minds watching this betrayer
        val suspicionScores = state.botMinds
            .filterKeys { it != player.id }
            .values
            .mapNotNull { mind -> mind.suspicions[player.id] }
        val maxSuspicion = suspicionScores.maxOrNull() ?: 0
        val suspiciousRivals = suspicionScores.count { it >= 3 }
        val coverThreat = when {
            player.isExiled || maxSuspicion >= 6 || state.pendingExile?.targetPlayerId == player.id -> DowCoverThreatLevel.EXPOSED
            maxSuspicion >= 3 || player.stats.crisisBadCards > 0 || player.stats.betrayalActions > 0 -> DowCoverThreatLevel.WHISPERED
            else -> DowCoverThreatLevel.UNDETECTED
        }

        val preventSymbols = state.currentCrisis()?.preventSymbols.orEmpty()
        val handCards = player.hand.mapNotNull { itemId ->
            val def = DowContent.itemById(itemId) ?: return@mapNotNull null
            val matches = preventSymbols.isNotEmpty() && def.symbols.any { it in preventSymbols }
            DowSabotageHandCard(
                itemId = itemId,
                def = def,
                isCrisisSabotage = !matches,
            )
        }

        val sabotageLogs = state.log.filter { entry ->
            entry.privateToPlayerId == player.id ||
                entry.category == "SABOTAGE" ||
                (entry.category == "EXILE" && entry.summary.contains(player.name, ignoreCase = true))
        }.takeLast(8).reversed()

        return DowBetrayerDossierSnapshot(
            player = player,
            evaluation = evaluation,
            colonyMorale = state.colony.morale,
            colonyCollapsed = state.colony.morale <= 0,
            sabotageCardsSlipped = player.stats.crisisBadCards,
            coverCardsContributed = player.stats.crisisGoodCards,
            crisisFailures = state.crisisFailures,
            betrayalActions = player.stats.betrayalActions,
            wasteHeapSize = state.colony.waste.size,
            colonyEntranceZombies = state.colony.entranceZombies.sum(),
            survivorCasualties = state.totalSurvivorsLost + state.totalHelplessLost,
            exiledOtherPlayers = state.players.count { it.isExiled && it.id != player.id },
            livingSurvivorsCount = player.livingSurvivors().size,
            maxColonySuspicion = maxSuspicion,
            suspiciousRivalsCount = suspiciousRivals,
            coverThreatLevel = coverThreat,
            sabotageHandCards = handCards,
            privateSabotageLog = sabotageLogs,
        )
    }

    fun deckSummary(state: DowGameState): DowHiddenObjectiveDeckSummary =
        DowHiddenObjectiveDeckSummary(
            secretCardsInPlay = state.players.count { !it.secretObjectiveId.isNullOrBlank() },
            exiledDeckRemaining = state.exiledObjectiveDeck.size,
            betrayalEnabled = state.isBetrayalEnabled(),
            betrayalGuaranteed = state.settings.betrayalGuaranteed && state.isBetrayalEnabled(),
            isCoop = state.isCoop(),
        )

    /** Resolves the active secret objective definition (accounting for Exiled replacement cards). */
    fun activeObjectiveFor(player: DowPlayerState) =
        DowObjectives.secretObjectiveById(if (player.isExiled) player.exileObjectiveId else player.secretObjectiveId)
}

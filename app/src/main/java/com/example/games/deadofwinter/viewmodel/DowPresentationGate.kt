package com.example.games.deadofwinter.viewmodel

/** Human decisions always stop normal play, including when motion is disabled. */
object DowPresentationGate {
    fun blocksBots(ui: DowUiState): Boolean {
        val match = ui.gameState ?: return true
        if (ui.presentationPaused || ui.manualExileDialogOpen || ui.privacyCurtainForPlayerId != null ||
            ui.colonyPhaseSequence != null || ui.colonyReport != null || ui.starvationPenaltyReport != null ||
            ui.crisisBoardOverlayRound != null || ui.moraleTargetedExilePrompt != null ||
            ui.lastExileVerdict != null) return true
        if (match.activeCrossroads?.let { match.playerById(it.playerId)?.isBot == false } == true ||
            match.activePanic?.let { match.playerById(it.triggeredByPlayerId)?.isBot == false } == true ||
            match.pendingSearch?.let { match.playerById(it.playerId)?.isBot == false } == true ||
            match.pendingCardRequest?.let { match.playerById(it.targetPlayerId)?.isBot == false } == true ||
            match.pendingBite?.let { match.playerById(it.waitingForPlayerId ?: it.targetPlayerId)?.isBot == false } == true) return true
        if (match.pendingExile?.waitingFor?.any { match.playerById(it)?.isBot == false } == true) return true
        if (ui.animationsEnabled && (ui.botActionNotices.isNotEmpty() || ui.actionFocus != null)) return true
        return false
    }
}

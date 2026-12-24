package com.example.games.hokm.engine

import com.example.core.profile.PlayerNameUtils
import com.example.games.hokm.model.HokmAceDrawCard
import com.example.games.hokm.model.HokmCard
import com.example.games.hokm.model.HokmHandOutcome
import com.example.games.hokm.model.HokmLobbyConfig
import com.example.games.hokm.model.HokmMatchState
import com.example.games.hokm.model.HokmPhase
import com.example.games.hokm.model.HokmPlay
import com.example.games.hokm.model.HokmPlayer
import com.example.games.hokm.model.HokmRank
import com.example.games.hokm.model.HokmRoundSummary
import com.example.games.hokm.model.HokmTrick
import com.example.games.hokm.model.HokmTrumpMode
import kotlin.math.max
import kotlin.random.Random

sealed class HokmAction {
    data object ConfirmHakemDraw : HokmAction()
    data class DeclareTrump(val seat: Int, val mode: HokmTrumpMode) : HokmAction()
    data class PlayCard(val seat: Int, val cardId: String) : HokmAction()
    data class DecideBaam(val seat: Int, val pushForBaam: Boolean) : HokmAction()
    data object NextHand : HokmAction()
    data class SetSeatDisconnected(val playerId: String, val disconnected: Boolean) : HokmAction()
    data class ReclaimSeat(val playerId: String) : HokmAction()
}

data class HokmResult(
    val state: HokmMatchState,
    val accepted: Boolean,
    val errorEn: String? = null,
    val errorFa: String? = null,
)

/**
 * Pure, deterministic state reducer for 4-player Persian Hokm (حُکم).
 *
 * Implements authentic Persian rules:
 * - First Hakem selected by dealing face-up cards around the 4 seats until an Ace appears.
 * - First 5 cards dealt so Hakem declares Hokm (or optional Saras / Naras), followed by the
 *   remaining 8 cards (13 cards each).
 * - Counter-clockwise play, strict follow-suit enforcement, 7-trick hand target.
 * - Kot (+2 pts for Hakem's team 7–0) and Hakem Koti (+3 pts for non-Hakem team 7–0).
 * - Optional 7–0 Push-for-Baam prompt: sweeping 13–0 wins the entire match outright (Baam / Par-Baam);
 *   losing a trick during Baam pursuit ends the hand immediately for +1 standard point.
 */
object HokmEngine {

    fun createMatch(
        config: HokmLobbyConfig,
        sessionId: String,
        random: Random = Random.Default,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): HokmMatchState {
        require(config.seats.size == HokmMatchState.SEAT_COUNT) {
            "Hokm requires exactly 4 seats, got ${config.seats.size}"
        }
        val deduplicatedSeats = PlayerNameUtils.deduplicateNames(
            items = config.seats,
            nameSelector = { it.name },
            fallbackPrefix = "Player",
            updater = { seat, finalName -> seat.copy(name = finalName) },
        )
        val players = deduplicatedSeats.mapIndexed { index, draft ->
            HokmPlayer(
                seat = index,
                id = draft.id,
                name = draft.name,
                avatarId = draft.avatarId,
                isBot = draft.isBot,
                difficulty = draft.difficulty,
                teamId = index % 2,
                hand = emptyList(),
            )
        }

        // Authentic Ace-draw to crown the first Hakem
        val drawDeck = HokmCard.fullDeck().shuffled(random)
        val drawCards = mutableListOf<HokmAceDrawCard>()
        var firstHakem = 0
        for ((idx, card) in drawDeck.withIndex()) {
            val seat = idx % HokmMatchState.SEAT_COUNT
            drawCards += HokmAceDrawCard(seat = seat, card = card)
            if (card.rank == HokmRank.ACE) {
                firstHakem = seat
                break
            }
        }
        // Keep the tail window concise if the Ace arrived very late while always preserving the winning Ace
        val visibleDrawCards = if (drawCards.size > 12) drawCards.takeLast(12) else drawCards

        return HokmMatchState(
            sessionId = sessionId,
            mode = config.mode,
            rules = config.rules,
            roundNumber = 1,
            phase = HokmPhase.HAKEM_SELECTION,
            players = players,
            hakemSeat = firstHakem,
            currentSeat = firstHakem,
            trumpMode = null,
            hakemDrawCards = visibleDrawCards,
            pendingDealHands = emptyList(),
            currentTrick = null,
            completedTricks = emptyList(),
            lastTrick = null,
            teamTricks = listOf(0, 0),
            teamScores = listOf(0, 0),
            baamPursuitActive = false,
            baamPursuitTeam = null,
            baamDecisionSeat = null,
            lastRoundSummary = null,
            roundHistory = emptyList(),
            winnerTeam = null,
            revision = 1,
            updatedAtEpochMs = nowEpochMs,
        )
    }

    fun reduce(
        state: HokmMatchState,
        action: HokmAction,
        random: Random = Random.Default,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): HokmResult = when (action) {
        HokmAction.ConfirmHakemDraw -> confirmHakemDraw(state, random, nowEpochMs)
        is HokmAction.DeclareTrump -> declareTrump(state, action.seat, action.mode, nowEpochMs)
        is HokmAction.PlayCard -> playCard(state, action.seat, action.cardId, nowEpochMs)
        is HokmAction.DecideBaam -> decideBaam(state, action.seat, action.pushForBaam, nowEpochMs)
        HokmAction.NextHand -> nextHand(state, random, nowEpochMs)
        is HokmAction.SetSeatDisconnected -> setSeatDisconnected(state, action.playerId, action.disconnected, nowEpochMs)
        is HokmAction.ReclaimSeat -> setSeatDisconnected(state, action.playerId, false, nowEpochMs)
    }

    fun confirmHakemDraw(
        state: HokmMatchState,
        random: Random = Random.Default,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): HokmResult {
        if (state.phase != HokmPhase.HAKEM_SELECTION) {
            return reject(state, "Hakem draw already completed.", "قرعه حاکم قبلاً انجام شده است.")
        }
        return HokmResult(
            state = dealOpeningFiveCards(
                state = state,
                hakemSeat = state.hakemSeat,
                roundNumber = state.roundNumber,
                random = random,
                nowEpochMs = nowEpochMs,
            ),
            accepted = true,
        )
    }

    fun declareTrump(
        state: HokmMatchState,
        seat: Int,
        mode: HokmTrumpMode,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): HokmResult {
        if (state.phase != HokmPhase.TRUMP_SELECTION) {
            return reject(state, "Trump can only be declared before play starts.", "اعلام حکم فقط در ابتدای دست مجاز است.")
        }
        if (seat != state.hakemSeat) {
            return reject(state, "Only the Hakem can declare Hokm.", "فقط حاکم می‌تواند حکم را اعلام کند.")
        }
        if (mode !in state.rules.allowedTrumpModes) {
            return reject(state, "Saras and Naras modes are disabled in Match Settings.", "حالت‌های سرس و نرس در تنظیمات بازی غیرفعال هستند.")
        }

        // Complete each seat's 13-card hand from pendingDealHands and auto-sort for the declared mode
        val updatedPlayers = state.players.mapIndexed { idx, player ->
            val extra = state.pendingDealHands.getOrElse(idx) { emptyList() }
            val fullHand = (player.hand + extra).sortedWith(
                compareBy<HokmCard> { it.suit.sortOrder }
                    .thenByDescending { it.effectiveStrength(mode) },
            )
            player.copy(hand = fullHand)
        }

        val openingTrick = HokmTrick(
            index = 0,
            leaderSeat = state.hakemSeat,
            plays = emptyList(),
            winnerSeat = null,
        )

        return HokmResult(
            state = state.copy(
                phase = HokmPhase.PLAYING,
                players = updatedPlayers,
                trumpMode = mode,
                currentSeat = state.hakemSeat,
                pendingDealHands = emptyList(),
                currentTrick = openingTrick,
                completedTricks = emptyList(),
                lastTrick = null,
                teamTricks = listOf(0, 0),
                baamPursuitActive = false,
                baamPursuitTeam = null,
                baamDecisionSeat = null,
                revision = state.revision + 1,
                updatedAtEpochMs = nowEpochMs,
            ),
            accepted = true,
        )
    }

    fun legalCards(state: HokmMatchState, seat: Int): List<HokmCard> {
        if (state.phase != HokmPhase.PLAYING || state.currentSeat != seat) return emptyList()
        val player = state.playerAt(seat) ?: return emptyList()
        val hand = player.sortedHand(state.trumpMode)
        if (hand.isEmpty()) return emptyList()
        val leadSuit = state.currentTrick?.leadSuit ?: return hand
        val matching = hand.filter { it.suit == leadSuit }
        return if (matching.isNotEmpty()) matching else hand
    }

    fun playCard(
        state: HokmMatchState,
        seat: Int,
        cardId: String,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): HokmResult {
        if (state.phase != HokmPhase.PLAYING) {
            return reject(state, "Cards can only be played during trick play.", "بازی کارت فقط در مرحله بازی مجاز است.")
        }
        if (state.currentSeat != seat) {
            return reject(state, "It is not this player's turn.", "نوبت این بازیکن نیست.")
        }
        val legal = legalCards(state, seat)
        val card = legal.firstOrNull { it.id == cardId }
            ?: return reject(
                state,
                "You must follow the led suit if you have it.",
                "اگر از خال زمین کارت دارید باید همان خال را بازی کنید.",
            )

        val trick = state.currentTrick ?: HokmTrick(index = state.completedTricks.size, leaderSeat = seat)
        val updatedPlayers = state.players.mapIndexed { idx, p ->
            if (idx == seat) p.copy(hand = p.hand.filterNot { it.id == cardId }) else p
        }
        val updatedPlays = trick.plays + HokmPlay(seat = seat, card = card)

        // Trick still in progress
        if (updatedPlays.size < HokmMatchState.SEAT_COUNT) {
            val nextSeat = (seat + 1) % HokmMatchState.SEAT_COUNT
            return HokmResult(
                state = state.copy(
                    players = updatedPlayers,
                    currentSeat = nextSeat,
                    currentTrick = trick.copy(plays = updatedPlays),
                    revision = state.revision + 1,
                    updatedAtEpochMs = nowEpochMs,
                ),
                accepted = true,
            )
        }

        // Complete 4-card trick
        val winnerPlay = state.trickWinner(updatedPlays) ?: updatedPlays.first()
        val winnerSeat = winnerPlay.seat
        val winnerTeam = winnerSeat % 2
        val completedTrick = trick.copy(plays = updatedPlays, winnerSeat = winnerSeat)
        val updatedCompleted = state.completedTricks + completedTrick
        val updatedTeamTricks = state.teamTricks.mapIndexed { teamIdx, count ->
            if (teamIdx == winnerTeam) count + 1 else count
        }

        val postTrickState = state.copy(
            players = updatedPlayers,
            currentTrick = null,
            completedTricks = updatedCompleted,
            lastTrick = completedTrick,
            teamTricks = updatedTeamTricks,
            currentSeat = winnerSeat,
        )

        // Case 1: Active Baam pursuit (tricks 8..13)
        if (state.baamPursuitActive && state.baamPursuitTeam != null) {
            val pTeam = state.baamPursuitTeam
            val otherTeam = 1 - pTeam
            if (updatedTeamTricks[otherTeam] >= 1) {
                // Opponents broke the 13-0 Baam streak — hand ends immediately with +1 standard point
                return HokmResult(
                    state = finalizeHand(
                        state = postTrickState,
                        winningTeam = pTeam,
                        outcome = HokmHandOutcome.FAILED_BAAM,
                        nowEpochMs = nowEpochMs,
                    ),
                    accepted = true,
                )
            }
            if (updatedTeamTricks[pTeam] >= HokmMatchState.TOTAL_TRICKS_IN_HAND) {
                // Full 13–0 Baam / Par-Baam — Instant Match Victory!
                val outcome = if (pTeam == state.hakemTeam) {
                    HokmHandOutcome.BAAM
                } else {
                    HokmHandOutcome.PAR_BAAM
                }
                return HokmResult(
                    state = finalizeHand(
                        state = postTrickState,
                        winningTeam = pTeam,
                        outcome = outcome,
                        nowEpochMs = nowEpochMs,
                    ),
                    accepted = true,
                )
            }
            // Continue Baam pursuit with next trick led by winnerSeat
            return HokmResult(
                state = postTrickState.copy(
                    currentTrick = HokmTrick(
                        index = updatedCompleted.size,
                        leaderSeat = winnerSeat,
                    ),
                    revision = state.revision + 1,
                    updatedAtEpochMs = nowEpochMs,
                ),
                accepted = true,
            )
        }

        // Case 2: Standard race to 7 tricks
        val loserTeam = 1 - winnerTeam
        if (updatedTeamTricks[winnerTeam] >= HokmMatchState.TRICKS_TO_WIN_HAND) {
            val isShutout = updatedTeamTricks[loserTeam] == 0
            if (isShutout && state.rules.allowBaamPush) {
                // Pause at 7–0 for the dramatic Take Kot vs Push for 13–0 Baam choice!
                val decisionSeat = if (winnerTeam == state.hakemTeam) state.hakemSeat else winnerSeat
                return HokmResult(
                    state = postTrickState.copy(
                        phase = HokmPhase.BAAM_DECISION,
                        baamDecisionSeat = decisionSeat,
                        currentSeat = decisionSeat,
                        revision = state.revision + 1,
                        updatedAtEpochMs = nowEpochMs,
                    ),
                    accepted = true,
                )
            }
            val outcome = when {
                !isShutout -> HokmHandOutcome.NORMAL
                winnerTeam == state.hakemTeam -> HokmHandOutcome.KOT
                else -> HokmHandOutcome.HAKEM_KOTI
            }
            return HokmResult(
                state = finalizeHand(
                    state = postTrickState,
                    winningTeam = winnerTeam,
                    outcome = outcome,
                    nowEpochMs = nowEpochMs,
                ),
                accepted = true,
            )
        }

        // Continue normal trick play
        return HokmResult(
            state = postTrickState.copy(
                currentTrick = HokmTrick(
                    index = updatedCompleted.size,
                    leaderSeat = winnerSeat,
                ),
                revision = state.revision + 1,
                updatedAtEpochMs = nowEpochMs,
            ),
            accepted = true,
        )
    }

    fun decideBaam(
        state: HokmMatchState,
        seat: Int,
        pushForBaam: Boolean,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): HokmResult {
        if (state.phase != HokmPhase.BAAM_DECISION) {
            return reject(state, "Baam decision is not currently active.", "تصمیم بام در این مرحله فعال نیست.")
        }
        val decisionSeat = state.baamDecisionSeat ?: state.currentSeat
        val leadingTeam = decisionSeat % 2
        if (seat != decisionSeat) {
            return reject(state, "Only the decision seat can decide Kot vs Baam.", "فقط بازیکن مسئول تصمیم می‌تواند درباره کُت یا بام تصمیم بگیرد.")
        }

        if (!pushForBaam) {
            val outcome = if (leadingTeam == state.hakemTeam) {
                HokmHandOutcome.KOT
            } else {
                HokmHandOutcome.HAKEM_KOTI
            }
            return HokmResult(
                state = finalizeHand(
                    state = state.copy(baamDecisionSeat = null),
                    winningTeam = leadingTeam,
                    outcome = outcome,
                    nowEpochMs = nowEpochMs,
                ),
                accepted = true,
            )
        }

        val leaderSeat = state.lastTrick?.winnerSeat ?: decisionSeat
        return HokmResult(
            state = state.copy(
                phase = HokmPhase.PLAYING,
                baamPursuitActive = true,
                baamPursuitTeam = leadingTeam,
                baamDecisionSeat = null,
                currentSeat = leaderSeat,
                currentTrick = HokmTrick(
                    index = state.completedTricks.size,
                    leaderSeat = leaderSeat,
                ),
                revision = state.revision + 1,
                updatedAtEpochMs = nowEpochMs,
            ),
            accepted = true,
        )
    }

    fun nextHand(
        state: HokmMatchState,
        random: Random = Random.Default,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): HokmResult {
        if (state.phase != HokmPhase.HAND_SUMMARY) {
            return reject(state, "Next hand can only start from Hand Summary.", "دست بعدی فقط پس از پایان دست فعلی شروع می‌شود.")
        }
        val nextHakem = state.lastRoundSummary?.nextHakemSeat ?: state.hakemSeat
        return HokmResult(
            state = dealOpeningFiveCards(
                state = state,
                hakemSeat = nextHakem,
                roundNumber = state.roundNumber + 1,
                random = random,
                nowEpochMs = nowEpochMs,
            ),
            accepted = true,
        )
    }

    fun setSeatDisconnected(
        state: HokmMatchState,
        playerId: String,
        disconnected: Boolean,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): HokmResult {
        val idx = state.players.indexOfFirst { it.id == playerId }
        if (idx < 0) return HokmResult(state, accepted = false)
        val current = state.players[idx]
        if (current.isBot || current.disconnectedBotTakeover == disconnected) {
            return HokmResult(state, accepted = false)
        }
        val updatedPlayers = state.players.mapIndexed { i, p ->
            if (i == idx) p.copy(disconnectedBotTakeover = disconnected) else p
        }
        return HokmResult(
            state = state.copy(
                players = updatedPlayers,
                revision = state.revision + 1,
                updatedAtEpochMs = nowEpochMs,
            ),
            accepted = true,
        )
    }

    private fun dealOpeningFiveCards(
        state: HokmMatchState,
        hakemSeat: Int,
        roundNumber: Int,
        random: Random,
        nowEpochMs: Long,
    ): HokmMatchState {
        val deck = HokmCard.fullDeck().shuffled(random)
        val firstFive = List(HokmMatchState.SEAT_COUNT) { seat ->
            val start = seat * HokmMatchState.INITIAL_DEAL_CARDS
            deck.subList(start, start + HokmMatchState.INITIAL_DEAL_CARDS).sortedWith(
                compareBy<HokmCard> { it.suit.sortOrder }
                    .thenByDescending { it.rank.strength },
            )
        }
        val remainderOffset = HokmMatchState.SEAT_COUNT * HokmMatchState.INITIAL_DEAL_CARDS
        val remainingCount = HokmMatchState.FULL_HAND_CARDS - HokmMatchState.INITIAL_DEAL_CARDS
        val pendingEight = List(HokmMatchState.SEAT_COUNT) { seat ->
            val start = remainderOffset + seat * remainingCount
            deck.subList(start, start + remainingCount).toList()
        }

        val updatedPlayers = state.players.mapIndexed { idx, player ->
            player.copy(hand = firstFive[idx])
        }

        return state.copy(
            roundNumber = roundNumber,
            phase = HokmPhase.TRUMP_SELECTION,
            players = updatedPlayers,
            hakemSeat = hakemSeat,
            currentSeat = hakemSeat,
            trumpMode = null,
            pendingDealHands = pendingEight,
            currentTrick = null,
            completedTricks = emptyList(),
            lastTrick = null,
            teamTricks = listOf(0, 0),
            baamPursuitActive = false,
            baamPursuitTeam = null,
            baamDecisionSeat = null,
            lastRoundSummary = null,
            revision = state.revision + 1,
            updatedAtEpochMs = nowEpochMs,
        )
    }

    private fun finalizeHand(
        state: HokmMatchState,
        winningTeam: Int,
        outcome: HokmHandOutcome,
        nowEpochMs: Long,
    ): HokmMatchState {
        val instantMatchWin = outcome == HokmHandOutcome.BAAM || outcome == HokmHandOutcome.PAR_BAAM
        val pointsAwarded = when (outcome) {
            HokmHandOutcome.NORMAL, HokmHandOutcome.FAILED_BAAM -> HokmMatchState.NORMAL_WIN_POINTS
            HokmHandOutcome.KOT -> HokmMatchState.KOT_POINTS
            HokmHandOutcome.HAKEM_KOTI -> HokmMatchState.HAKEM_KOTI_POINTS
            HokmHandOutcome.BAAM, HokmHandOutcome.PAR_BAAM ->
                max(state.rules.targetScore - state.teamScore(winningTeam), HokmMatchState.HAKEM_KOTI_POINTS)
        }

        val updatedScores = state.teamScores.mapIndexed { teamIdx, score ->
            if (teamIdx == winningTeam) {
                if (instantMatchWin) max(score + pointsAwarded, state.rules.targetScore) else score + pointsAwarded
            } else {
                score
            }
        }

        // Hakem keeps the crown if their team won; otherwise rotates counter-clockwise to the next seat
        val nextHakemSeat = if (winningTeam == state.hakemTeam) {
            state.hakemSeat
        } else {
            (state.hakemSeat + 1) % HokmMatchState.SEAT_COUNT
        }

        val summary = HokmRoundSummary(
            roundNumber = state.roundNumber,
            hakemSeat = state.hakemSeat,
            trumpMode = state.trumpMode ?: HokmTrumpMode.SPADES,
            winningTeam = winningTeam,
            teamATricks = state.teamTrickCount(0),
            teamBTricks = state.teamTrickCount(1),
            outcome = outcome,
            pointsAwarded = pointsAwarded,
            teamAScoreAfter = updatedScores[0],
            teamBScoreAfter = updatedScores[1],
            nextHakemSeat = nextHakemSeat,
        )

        val matchWon = instantMatchWin || updatedScores[winningTeam] >= state.rules.targetScore

        return state.copy(
            phase = if (matchWon) HokmPhase.MATCH_OVER else HokmPhase.HAND_SUMMARY,
            teamScores = updatedScores,
            baamPursuitActive = false,
            baamPursuitTeam = null,
            baamDecisionSeat = null,
            lastRoundSummary = summary,
            roundHistory = state.roundHistory + summary,
            winnerTeam = if (matchWon) winningTeam else null,
            revision = state.revision + 1,
            updatedAtEpochMs = nowEpochMs,
        )
    }

    private fun reject(state: HokmMatchState, en: String, fa: String): HokmResult =
        HokmResult(state = state, accepted = false, errorEn = en, errorFa = fa)
}

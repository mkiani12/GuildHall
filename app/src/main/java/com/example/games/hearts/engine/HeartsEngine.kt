package com.example.games.hearts.engine

import com.example.core.profile.PlayerNameUtils
import com.example.games.hearts.model.HeartsCard
import com.example.games.hearts.model.HeartsLobbyConfig
import com.example.games.hearts.model.HeartsMatchState
import com.example.games.hearts.model.HeartsMoonResolution
import com.example.games.hearts.model.HeartsPassDirection
import com.example.games.hearts.model.HeartsPhase
import com.example.games.hearts.model.HeartsPlay
import com.example.games.hearts.model.HeartsPlayer
import com.example.games.hearts.model.HeartsRoundSummary
import com.example.games.hearts.model.HeartsTrick
import kotlin.random.Random

sealed interface HeartsAction {
    data class SubmitPass(val seat: Int, val cardIds: List<String>) : HeartsAction
    data class PlayCard(val seat: Int, val cardId: String) : HeartsAction
    data class ResolveMoon(val seat: Int, val subtractFromSelf: Boolean) : HeartsAction
    data object NextHand : HeartsAction
    data class SetSeatDisconnected(val playerId: String, val disconnected: Boolean) : HeartsAction
    data class ReclaimSeat(val playerId: String) : HeartsAction
}

data class HeartsResult(
    val state: HeartsMatchState,
    val accepted: Boolean,
    val errorEn: String? = null,
    val errorFa: String? = null,
)

/**
 * Pure, deterministic 4-player classic Hearts engine implementing:
 * - 4-round passing rotation: Left -> Right -> Across -> Hold (No Pass)
 * - Mandatory 2 of Clubs opening lead on Trick 1
 * - First-trick penalty guard (no Hearts or Queen of Spades unless hand is 100% penalty cards)
 * - Hearts Broken lead rule (cannot lead Hearts until broken, unless hand holds only Hearts)
 * - Optional Omnibus Jack of Diamonds (-10 pts) bonus
 * - Interactive Shoot the Moon choice (+26 to rivals OR -26 to shooter)
 * - Lowest-score victory at 50/75/100 target with automatic tie-breaker hand
 */
object HeartsEngine {

    fun createMatch(
        config: HeartsLobbyConfig,
        sessionId: String,
        random: Random = Random.Default,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): HeartsMatchState {
        require(config.seats.size in HeartsMatchState.MIN_PLAYERS..HeartsMatchState.MAX_PLAYERS) {
            "Hearts requires between 2 and 5 players."
        }
        val safeSeats = PlayerNameUtils.deduplicateNames(
            items = config.seats,
            nameSelector = { it.name },
            fallbackPrefix = "Player",
            updater = { seat, finalName -> seat.copy(name = finalName) },
        )
        val initialPlayers = safeSeats.mapIndexed { idx, draft ->
            HeartsPlayer(
                seat = idx,
                id = draft.id,
                name = draft.name,
                avatarId = draft.avatarId,
                isBot = draft.isBot,
                difficulty = draft.difficulty,
            )
        }
        return dealRound(
            sessionId = sessionId,
            mode = config.mode,
            rules = config.rules.copy(playerCount = initialPlayers.size),
            roundNumber = 1,
            players = initialPlayers,
            roundHistory = emptyList(),
            revision = 1,
            random = random,
            nowEpochMs = nowEpochMs,
        )
    }

    fun reduce(
        state: HeartsMatchState,
        action: HeartsAction,
        random: Random = Random.Default,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): HeartsResult = when (action) {
        is HeartsAction.SubmitPass -> submitPass(state, action.seat, action.cardIds, nowEpochMs)
        is HeartsAction.PlayCard -> playCard(state, action.seat, action.cardId, nowEpochMs)
        is HeartsAction.ResolveMoon -> resolveMoon(state, action.seat, action.subtractFromSelf, nowEpochMs)
        HeartsAction.NextHand -> nextHand(state, random, nowEpochMs)
        is HeartsAction.SetSeatDisconnected -> setSeatDisconnected(state, action.playerId, action.disconnected, nowEpochMs)
        is HeartsAction.ReclaimSeat -> setSeatDisconnected(state, action.playerId, false, nowEpochMs)
    }

    private fun setSeatDisconnected(
        state: HeartsMatchState,
        playerId: String,
        disconnected: Boolean,
        nowEpochMs: Long,
    ): HeartsResult {
        val idx = state.players.indexOfFirst { it.id == playerId }
        if (idx < 0) return HeartsResult(state, accepted = false)
        val updated = state.players.mapIndexed { i, p ->
            if (i == idx) p.copy(disconnectedBotTakeover = disconnected) else p
        }
        return HeartsResult(
            state = state.copy(
                players = updated,
                revision = state.revision + 1,
                updatedAtEpochMs = nowEpochMs,
            ),
            accepted = true,
        )
    }

    fun submitPass(
        state: HeartsMatchState,
        seat: Int,
        cardIds: List<String>,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): HeartsResult {
        if (state.phase != HeartsPhase.PASSING || state.passDirection == HeartsPassDirection.HOLD) {
            return reject(state, "Card passing is not active in this round.", "پاس دادن کارت در این دور فعال نیست.")
        }
        val player = state.playerAt(seat)
            ?: return reject(state, "Invalid player seat.", "صندلی بازیکن نامعتبر است.")
        if (player.hasSubmittedPass) {
            return reject(state, "You already submitted your 3 pass cards.", "شما قبلاً ۳ کارت پاس خود را ثبت کرده‌اید.")
        }
        val distinctIds = cardIds.distinct()
        if (distinctIds.size != HeartsMatchState.PASS_CARD_COUNT) {
            return reject(state, "Select exactly 3 distinct cards to pass.", "دقیقاً ۳ کارت متفاوت برای پاس انتخاب کنید.")
        }
        val ownedIds = player.hand.map { it.id }.toSet()
        if (!distinctIds.all { it in ownedIds }) {
            return reject(state, "All passed cards must be in your hand.", "همه کارت‌های پاس باید در دست شما باشند.")
        }

        val withSubmission = state.players.mapIndexed { idx, p ->
            if (idx == seat) p.copy(pendingPassCardIds = distinctIds) else p
        }

        // Wait until all 4 seats submit their 3 pass cards
        if (!withSubmission.all { it.hasSubmittedPass }) {
            val nextPendingSeat = withSubmission.firstOrNull { !it.hasSubmittedPass }?.seat ?: state.currentSeat
            return HeartsResult(
                state = state.copy(
                    players = withSubmission,
                    currentSeat = nextPendingSeat,
                    revision = state.revision + 1,
                    updatedAtEpochMs = nowEpochMs,
                ),
                accepted = true,
            )
        }

        // Execute atomic N-seat swap!
        val seatCount = state.seatCount
        val outgoingByRecipient = Array(seatCount) { mutableListOf<HeartsCard>() }
        withSubmission.forEach { sender ->
            val targetSeat = state.passDirection.recipientSeat(sender.seat, seatCount)
            val passSet = sender.pendingPassCardIds.toSet()
            val passingCards = sender.hand.filter { it.id in passSet }
            outgoingByRecipient[targetSeat].addAll(passingCards)
        }

        val swappedPlayers = withSubmission.map { p ->
            val passSet = p.pendingPassCardIds.toSet()
            val kept = p.hand.filterNot { it.id in passSet }
            val received = outgoingByRecipient[p.seat]
            val combined = (kept + received).sortedWith(
                compareBy<HeartsCard> { it.suit.sortOrder }.thenBy { it.rank.strength },
            )
            p.copy(
                hand = combined,
                pendingPassCardIds = emptyList(),
                receivedPassCardIds = received.map { it.id },
            )
        }

        val starterSeat = swappedPlayers.indexOfFirst { p -> p.hand.any { it.id == state.openingLeadCardId } }
            .takeIf { it >= 0 } ?: ((state.roundNumber - 1) % seatCount)

        return HeartsResult(
            state = state.copy(
                phase = HeartsPhase.PLAYING,
                players = swappedPlayers,
                currentSeat = starterSeat,
                currentTrick = HeartsTrick(index = 0, leaderSeat = starterSeat),
                heartsBroken = false,
                revision = state.revision + 1,
                updatedAtEpochMs = nowEpochMs,
            ),
            accepted = true,
        )
    }

    fun legalCards(state: HeartsMatchState, seat: Int): List<HeartsCard> {
        if (state.phase != HeartsPhase.PLAYING || state.currentSeat != seat) return emptyList()
        val player = state.playerAt(seat) ?: return emptyList()
        val hand = player.sortedHand()
        if (hand.isEmpty()) return emptyList()

        val trick = state.currentTrick ?: HeartsTrick(index = state.completedTricks.size, leaderSeat = seat)
        val isFirstTrick = trick.index == 0

        // Leading a trick
        if (trick.plays.isEmpty()) {
            if (isFirstTrick) {
                val opener = hand.firstOrNull { it.id == state.openingLeadCardId }
                if (opener != null) return listOf(opener)
                // In 2-player Draw Stock when 2♣ is still inside the stock, enforce Trick-1 & unbroken-Hearts lock!
                val safeOpening = hand.filterNot { it.isPenaltyCard }
                if (safeOpening.isNotEmpty()) return safeOpening
            }
            // Strict unbroken-Hearts rule: cannot lead Hearts until Hearts have been broken (unless hand is 100% Hearts)
            if (!state.heartsBroken) {
                val nonHearts = hand.filterNot { it.isHeart }
                if (nonHearts.isNotEmpty()) return nonHearts
            }
            return hand
        }

        // Following a trick
        val leadSuit = trick.leadSuit!!
        val matchingSuit = hand.filter { it.suit == leadSuit }
        if (matchingSuit.isNotEmpty()) return matchingSuit

        // Void in led suit: on Trick 1, cannot dump Hearts or Queen of Spades unless hand has only penalty cards
        if (isFirstTrick) {
            val safeCards = hand.filterNot { it.isPenaltyCard }
            if (safeCards.isNotEmpty()) return safeCards
        }
        return hand
    }

    fun playCard(
        state: HeartsMatchState,
        seat: Int,
        cardId: String,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): HeartsResult {
        if (state.phase != HeartsPhase.PLAYING) {
            return reject(state, "Cards can only be played during trick play.", "بازی کارت فقط در مرحله بازی مجاز است.")
        }
        if (state.currentSeat != seat) {
            return reject(state, "It is not this player's turn.", "نوبت این بازیکن نیست.")
        }
        val legal = legalCards(state, seat)
        val card = legal.firstOrNull { it.id == cardId }
            ?: return reject(
                state,
                buildIllegalReasonEn(state, seat, cardId),
                buildIllegalReasonFa(state, seat, cardId),
            )

        val trick = state.currentTrick ?: HeartsTrick(index = state.completedTricks.size, leaderSeat = seat)
        val updatedPlayers = state.players.mapIndexed { idx, p ->
            if (idx == seat) {
                p.copy(
                    hand = p.hand.filterNot { it.id == cardId },
                    // Clear received highlight once the player starts playing cards
                    receivedPassCardIds = emptyList(),
                )
            } else {
                p
            }
        }
        val updatedPlays = trick.plays + HeartsPlay(seat = seat, card = card)
        val nowHeartsBroken = state.heartsBroken || card.isHeart

        // Trick still awaiting remaining seats
        val seatCount = state.seatCount
        if (updatedPlays.size < seatCount) {
            val nextSeat = (seat + 1) % seatCount
            return HeartsResult(
                state = state.copy(
                    players = updatedPlayers,
                    currentSeat = nextSeat,
                    heartsBroken = nowHeartsBroken,
                    currentTrick = trick.copy(plays = updatedPlays),
                    revision = state.revision + 1,
                    updatedAtEpochMs = nowEpochMs,
                ),
                accepted = true,
            )
        }

        // Resolve completed trick
        val winnerPlay = state.trickWinner(updatedPlays) ?: updatedPlays.first()
        val winnerSeat = winnerPlay.seat
        val completedTrick = trick.copy(plays = updatedPlays, winnerSeat = winnerSeat)
        val updatedCompleted = state.completedTricks + completedTrick

        val trickHearts = updatedPlays.count { it.card.isHeart }
        val trickHasQueen = updatedPlays.any { it.card.isQueenOfSpades }
        val trickHasJackDiamonds = updatedPlays.any { it.card.isJackOfDiamonds }

        var playersAfterTrick = updatedPlayers.mapIndexed { idx, p ->
            if (idx == winnerSeat) {
                val newHearts = p.capturedHeartsCount + trickHearts
                val newQueen = p.capturedQueenOfSpades || trickHasQueen
                val newJack = p.capturedJackOfDiamonds || trickHasJackDiamonds
                val rawPoints = newHearts +
                    (if (newQueen) 13 else 0) +
                    (if (state.rules.jackOfDiamondsBonus && newJack) HeartsMatchState.JACK_OF_DIAMONDS_BONUS else 0)
                p.copy(
                    capturedHeartsCount = newHearts,
                    capturedQueenOfSpades = newQueen,
                    capturedJackOfDiamonds = newJack,
                    roundPenaltyPoints = rawPoints,
                )
            } else {
                p
            }
        }

        // 2-Player Draw-Stock replenishment: trick winner draws first, then opponent draws second
        var remainingStock = state.drawStock
        if (remainingStock.isNotEmpty()) {
            val mutableStock = remainingStock.toMutableList()
            val mutablePlayers = playersAfterTrick.toMutableList()
            for (offset in 0 until seatCount) {
                if (mutableStock.isEmpty()) break
                val drawSeat = (winnerSeat + offset) % seatCount
                val drawn = mutableStock.removeAt(0)
                val target = mutablePlayers[drawSeat]
                val nextHand = (target.hand + drawn).sortedWith(
                    compareBy<HeartsCard> { it.suit.sortOrder }.thenBy { it.rank.strength },
                )
                mutablePlayers[drawSeat] = target.copy(hand = nextHand)
            }
            playersAfterTrick = mutablePlayers
            remainingStock = mutableStock
        }

        val postTrickState = state.copy(
            players = playersAfterTrick,
            drawStock = remainingStock,
            heartsBroken = nowHeartsBroken,
            currentTrick = null,
            completedTricks = updatedCompleted,
            lastTrick = completedTrick,
            currentSeat = winnerSeat,
        )

        // Hand finishes once stock is empty AND all player hands are empty
        val handFinished = remainingStock.isEmpty() && playersAfterTrick.all { it.hand.isEmpty() }

        if (!handFinished) {
            return HeartsResult(
                state = postTrickState.copy(
                    currentTrick = HeartsTrick(index = updatedCompleted.size, leaderSeat = winnerSeat),
                    revision = state.revision + 1,
                    updatedAtEpochMs = nowEpochMs,
                ),
                accepted = true,
            )
        }

        // Hand finished — check for Shoot the Moon (all 13 Hearts + Queen of Spades)
        val moonShooter = playersAfterTrick.firstOrNull { it.hasShotTheMoon }
        if (moonShooter != null) {
            return HeartsResult(
                state = postTrickState.copy(
                    phase = HeartsPhase.MOON_DECISION,
                    moonShooterSeat = moonShooter.seat,
                    currentSeat = moonShooter.seat,
                    revision = state.revision + 1,
                    updatedAtEpochMs = nowEpochMs,
                ),
                accepted = true,
            )
        }

        return HeartsResult(
            state = finalizeHand(
                state = postTrickState,
                moonShooterSeat = null,
                moonResolution = HeartsMoonResolution.NONE,
                nowEpochMs = nowEpochMs,
            ),
            accepted = true,
        )
    }

    fun resolveMoon(
        state: HeartsMatchState,
        seat: Int,
        subtractFromSelf: Boolean,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): HeartsResult {
        if (state.phase != HeartsPhase.MOON_DECISION || state.moonShooterSeat == null) {
            return reject(state, "Shoot the Moon decision is not active.", "تصمیم تسخیر ماه در این مرحله فعال نیست.")
        }
        if (seat != state.moonShooterSeat) {
            return reject(state, "Only the Moon shooter can choose the scoring option.", "فقط بازیکنی که ماه را گرفته می‌تواند انتخاب کند.")
        }
        val resolution = if (subtractFromSelf) {
            HeartsMoonResolution.SUBTRACT_FROM_SELF
        } else {
            HeartsMoonResolution.ADD_TO_RIVALS
        }
        return HeartsResult(
            state = finalizeHand(
                state = state,
                moonShooterSeat = seat,
                moonResolution = resolution,
                nowEpochMs = nowEpochMs,
            ),
            accepted = true,
        )
    }

    fun nextHand(
        state: HeartsMatchState,
        random: Random = Random.Default,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): HeartsResult {
        if (state.phase != HeartsPhase.HAND_SUMMARY) {
            return reject(state, "Next hand can only start from the hand summary.", "دست بعدی فقط پس از پایان دست فعلی شروع می‌شود.")
        }
        val dealt = dealRound(
            sessionId = state.sessionId,
            mode = state.mode,
            rules = state.rules,
            roundNumber = state.roundNumber + 1,
            players = state.players,
            roundHistory = state.roundHistory,
            revision = state.revision + 1,
            random = random,
            nowEpochMs = nowEpochMs,
        )
        return HeartsResult(state = dealt, accepted = true)
    }

    private fun finalizeHand(
        state: HeartsMatchState,
        moonShooterSeat: Int?,
        moonResolution: HeartsMoonResolution,
        nowEpochMs: Long,
    ): HeartsMatchState {
        val jackEnabled = state.rules.jackOfDiamondsBonus
        val queenSeat = state.players.firstOrNull { it.capturedQueenOfSpades }?.seat
        val jackSeat = state.players.firstOrNull { it.capturedJackOfDiamonds }?.seat

        val deltas = state.players.map { p ->
            val jackBonus = if (jackEnabled && p.capturedJackOfDiamonds) HeartsMatchState.JACK_OF_DIAMONDS_BONUS else 0
            when (moonResolution) {
                HeartsMoonResolution.NONE -> p.capturedHeartsCount + (if (p.capturedQueenOfSpades) 13 else 0) + jackBonus
                HeartsMoonResolution.ADD_TO_RIVALS -> {
                    val moonDelta = if (p.seat == moonShooterSeat) 0 else HeartsMatchState.MOON_POINTS
                    moonDelta + jackBonus
                }
                HeartsMoonResolution.SUBTRACT_FROM_SELF -> {
                    val moonDelta = if (p.seat == moonShooterSeat) -HeartsMatchState.MOON_POINTS else 0
                    moonDelta + jackBonus
                }
            }
        }

        val updatedPlayers = state.players.mapIndexed { idx, p ->
            p.copy(
                roundPenaltyPoints = deltas[idx],
                totalScore = p.totalScore + deltas[idx],
            )
        }
        val totalsAfter = updatedPlayers.map { it.totalScore }
        val maxTotal = totalsAfter.maxOrNull() ?: 0
        val minTotal = totalsAfter.minOrNull() ?: 0
        val leaders = updatedPlayers.filter { it.totalScore == minTotal }

        val reachedTarget = maxTotal >= state.rules.targetScore
        val soleWinnerSeat = if (reachedTarget && leaders.size == 1) leaders.first().seat else null
        val tieBreakerTriggered = reachedTarget && leaders.size > 1

        val summary = HeartsRoundSummary(
            roundNumber = state.roundNumber,
            passDirection = state.passDirection,
            roundDeltas = deltas,
            totalsAfter = totalsAfter,
            queenOfSpadesSeat = queenSeat,
            jackOfDiamondsSeat = if (jackEnabled) jackSeat else null,
            moonShooterSeat = moonShooterSeat,
            moonResolution = moonResolution,
            tieBreakerTriggered = tieBreakerTriggered,
        )

        return state.copy(
            phase = if (soleWinnerSeat != null) HeartsPhase.MATCH_OVER else HeartsPhase.HAND_SUMMARY,
            players = updatedPlayers,
            moonShooterSeat = null,
            lastRoundSummary = summary,
            roundHistory = state.roundHistory + summary,
            winnerSeat = soleWinnerSeat,
            revision = state.revision + 1,
            updatedAtEpochMs = nowEpochMs,
        )
    }

    private fun dealRound(
        sessionId: String,
        mode: com.example.games.hearts.model.HeartsPlayMode,
        rules: com.example.games.hearts.model.HeartsRules,
        roundNumber: Int,
        players: List<HeartsPlayer>,
        roundHistory: List<HeartsRoundSummary>,
        revision: Int,
        random: Random,
        nowEpochMs: Long,
    ): HeartsMatchState {
        val seatCount = players.size.coerceIn(HeartsMatchState.MIN_PLAYERS, HeartsMatchState.MAX_PLAYERS)
        val baseDeck = when (seatCount) {
            3 -> HeartsCard.fullDeck().filterNot { it.id == HeartsCard.TWO_OF_DIAMONDS_ID }
            5 -> HeartsCard.fullDeck().filterNot {
                it.id == HeartsCard.TWO_OF_CLUBS_ID || it.id == HeartsCard.TWO_OF_DIAMONDS_ID
            }
            else -> HeartsCard.fullDeck()
        }.shuffled(random)

        val openingLeadId = if (seatCount == 5) HeartsCard.THREE_OF_CLUBS_ID else HeartsCard.TWO_OF_CLUBS_ID
        val initialHandSize = when (seatCount) {
            2 -> 13
            3 -> 17
            5 -> 10
            else -> 13
        }
        val drawStock = if (seatCount == 2) {
            baseDeck.subList(initialHandSize * 2, baseDeck.size)
        } else {
            emptyList()
        }

        val passDir = HeartsPassDirection.forRound(roundNumber, seatCount)
        val dealtPlayers = players.mapIndexed { idx, p ->
            val hand = baseDeck.subList(idx * initialHandSize, (idx + 1) * initialHandSize)
                .sortedWith(compareBy<HeartsCard> { it.suit.sortOrder }.thenBy { it.rank.strength })
            p.copy(
                hand = hand,
                pendingPassCardIds = emptyList(),
                receivedPassCardIds = emptyList(),
                capturedHeartsCount = 0,
                capturedQueenOfSpades = false,
                capturedJackOfDiamonds = false,
                roundPenaltyPoints = 0,
            )
        }

        return if (passDir == HeartsPassDirection.HOLD) {
            val starterSeat = dealtPlayers.indexOfFirst { p -> p.hand.any { it.id == openingLeadId } }
                .takeIf { it >= 0 } ?: ((roundNumber - 1) % seatCount)
            HeartsMatchState(
                sessionId = sessionId,
                mode = mode,
                rules = rules.copy(playerCount = seatCount),
                roundNumber = roundNumber,
                phase = HeartsPhase.PLAYING,
                passDirection = passDir,
                players = dealtPlayers,
                drawStock = drawStock,
                openingLeadCardId = openingLeadId,
                currentSeat = starterSeat,
                heartsBroken = false,
                currentTrick = HeartsTrick(index = 0, leaderSeat = starterSeat),
                completedTricks = emptyList(),
                lastTrick = null,
                roundHistory = roundHistory,
                revision = revision,
                updatedAtEpochMs = nowEpochMs,
            )
        } else {
            HeartsMatchState(
                sessionId = sessionId,
                mode = mode,
                rules = rules.copy(playerCount = seatCount),
                roundNumber = roundNumber,
                phase = HeartsPhase.PASSING,
                passDirection = passDir,
                players = dealtPlayers,
                drawStock = drawStock,
                openingLeadCardId = openingLeadId,
                currentSeat = 0,
                heartsBroken = false,
                currentTrick = null,
                completedTricks = emptyList(),
                lastTrick = null,
                roundHistory = roundHistory,
                revision = revision,
                updatedAtEpochMs = nowEpochMs,
            )
        }
    }

    fun illegalReasonEn(state: HeartsMatchState, seat: Int, cardId: String): String =
        buildIllegalReasonEn(state, seat, cardId)

    fun illegalReasonFa(state: HeartsMatchState, seat: Int, cardId: String): String =
        buildIllegalReasonFa(state, seat, cardId)

    private fun buildIllegalReasonEn(state: HeartsMatchState, seat: Int, cardId: String): String {
        val player = state.playerAt(seat) ?: return "Card cannot be played."
        val card = player.hand.firstOrNull { it.id == cardId } ?: return "Card is not in your hand."
        val trick = state.currentTrick
        val openerLabel = if (state.openingLeadCardId == HeartsCard.THREE_OF_CLUBS_ID) "3 of Clubs (3♣)" else "2 of Clubs (2♣)"
        if (trick == null || trick.plays.isEmpty()) {
            if ((trick?.index ?: state.completedTricks.size) == 0 &&
                player.hand.any { it.id == state.openingLeadCardId } &&
                card.id != state.openingLeadCardId
            ) {
                return "You must lead the $openerLabel to start the hand."
            }
            if (!state.heartsBroken && card.isHeart) {
                return "Hearts cannot be led until Hearts have been broken."
            }
            if ((trick?.index ?: state.completedTricks.size) == 0 && card.isPenaltyCard) {
                return "Penalty cards cannot be led on the first trick."
            }
        } else {
            if (trick.leadSuit != null && player.hand.any { it.suit == trick.leadSuit } && card.suit != trick.leadSuit) {
                return "You must follow the led suit (${trick.leadSuit?.nameEn})."
            }
            if (trick.index == 0 && card.isPenaltyCard) {
                return "Hearts and the Queen of Spades cannot be played on the first trick."
            }
        }
        return "That card cannot be played right now."
    }

    private fun buildIllegalReasonFa(state: HeartsMatchState, seat: Int, cardId: String): String {
        val player = state.playerAt(seat) ?: return "این کارت قابل بازی نیست."
        val card = player.hand.firstOrNull { it.id == cardId } ?: return "این کارت در دست شما نیست."
        val trick = state.currentTrick
        val openerLabel = if (state.openingLeadCardId == HeartsCard.THREE_OF_CLUBS_ID) "۳ گشنیز (3♣)" else "۲ گشنیز (2♣)"
        if (trick == null || trick.plays.isEmpty()) {
            if ((trick?.index ?: state.completedTricks.size) == 0 &&
                player.hand.any { it.id == state.openingLeadCardId } &&
                card.id != state.openingLeadCardId
            ) {
                return "شروع دست اول حتماً باید با $openerLabel باشد."
            }
            if (!state.heartsBroken && card.isHeart) {
                return "تا زمانی که دل شکسته نشده نمی‌توانید دست را با دل شروع کنید."
            }
            if ((trick?.index ?: state.completedTricks.size) == 0 && card.isPenaltyCard) {
                return "در دست اول نمی‌توانید کارت جریمه شروع کنید."
            }
        } else {
            if (trick.leadSuit != null && player.hand.any { it.suit == trick.leadSuit } && card.suit != trick.leadSuit) {
                return "باید همان خال زمین (${trick.leadSuit?.nameFa}) را بازی کنید."
            }
            if (trick.index == 0 && card.isPenaltyCard) {
                return "در دست اول نمی‌توانید کارت دل یا بی‌بی پیک بیندازید."
            }
        }
        return "در حال حاضر نمی‌توانید این کارت را بازی کنید."
    }

    private fun reject(state: HeartsMatchState, en: String, fa: String): HeartsResult =
        HeartsResult(state = state, accepted = false, errorEn = en, errorFa = fa)
}

package com.example.games.shelem.engine

import com.example.core.profile.PlayerNameUtils
import com.example.games.shelem.model.ShelemBidEntry
import com.example.games.shelem.model.ShelemBiddingState
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemDeck
import com.example.games.shelem.model.ShelemForcedPlay
import com.example.games.shelem.model.ShelemLogEntry
import com.example.games.shelem.model.ShelemLogKind
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPartnerState
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlay
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemRoundSummary
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemRulesText
import com.example.games.shelem.model.ShelemSeatDraft
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.model.ShelemTrick
import java.util.UUID
import kotlin.random.Random

data class ShelemMoveResult(
    val state: ShelemMatchState,
    val accepted: Boolean,
    val errorEn: String? = null,
    val errorFa: String? = null,
) {
    companion object {
        fun accepted(state: ShelemMatchState): ShelemMoveResult =
            ShelemMoveResult(state = state, accepted = true)

        fun rejected(
            state: ShelemMatchState,
            errorEn: String,
            errorFa: String,
        ): ShelemMoveResult = ShelemMoveResult(
            state = state,
            accepted = false,
            errorEn = errorEn,
            errorFa = errorFa,
        )
    }
}

sealed interface ShelemAction {
    val seat: Int?

    data class Bid(override val seat: Int, val amount: Int) : ShelemAction
    data class Pass(override val seat: Int) : ShelemAction
    data class ProposePartner(override val seat: Int, val candidateSeat: Int) : ShelemAction
    data class RespondPartner(override val seat: Int, val accept: Boolean) : ShelemAction
    data class GoSolo(override val seat: Int) : ShelemAction
    data class DiscardWidow(override val seat: Int, val cardIds: List<String>) : ShelemAction
    data class DeclareTrump(override val seat: Int, val suit: ShelemSuit) : ShelemAction
    data class PlayCard(override val seat: Int, val cardId: String) : ShelemAction
    data object NextHand : ShelemAction {
        override val seat: Int? = null
    }

    data object Redeal : ShelemAction {
        override val seat: Int? = null
    }
}

/**
 * Pure rules engine. Every public entry point returns a new immutable state;
 * the ViewModel and the online host both apply the exact same functions.
 */
object ShelemEngine {

    fun createMatch(
        config: ShelemLobbyConfig,
        sessionId: String,
        nowEpochMs: Long = System.currentTimeMillis(),
        random: Random = Random.Default,
    ): ShelemMatchState {
        val rules = config.rules
        val seats = PlayerNameUtils.deduplicateNames(
            items = normalizedSeats(config.seats, rules.seats),
            nameSelector = { it.name },
            fallbackPrefix = "Player",
            updater = { draft, cleanName -> draft.copy(name = cleanName) },
        )
        val players = seats.mapIndexed { index, draft ->
            ShelemPlayer(
                seat = index,
                id = draft.id.ifBlank { "seat-$index" },
                name = draft.name.ifBlank { "Player ${index + 1}" },
                avatarId = draft.avatarId,
                isBot = draft.isBot,
                difficulty = draft.difficulty,
                teamId = initialTeamId(index, rules.playerCount),
            )
        }
        val base = ShelemMatchState(
            sessionId = sessionId,
            rules = rules,
            mode = config.mode,
            players = players,
            createdAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs,
        )
        val firstDealer = 0
        return dealHand(
            state = base,
            roundNumber = 1,
            dealerSeat = firstDealer,
            nowEpochMs = nowEpochMs,
            random = random,
            redeal = false,
        )
    }

    /** Host-only felt theme synchronization inside authoritative match rules. */
    fun updateTableFelt(
        state: ShelemMatchState,
        tableFeltId: String,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): ShelemMatchState {
        if (state.rules.tableFeltId.equals(tableFeltId, ignoreCase = true)) return state
        return bump(
            state.copy(rules = state.rules.copy(tableFeltId = tableFeltId)),
            nowEpochMs,
        )
    }

    fun reduce(
        state: ShelemMatchState,
        action: ShelemAction,
        nowEpochMs: Long = System.currentTimeMillis(),
        random: Random = Random.Default,
    ): ShelemMoveResult = when (action) {
        is ShelemAction.Bid -> placeBid(state, action.seat, action.amount, nowEpochMs)
        is ShelemAction.Pass -> passBid(state, action.seat, nowEpochMs, random)
        is ShelemAction.ProposePartner -> proposePartner(
            state,
            action.seat,
            action.candidateSeat,
            nowEpochMs,
        )
        is ShelemAction.RespondPartner -> respondPartner(
            state,
            action.seat,
            action.accept,
            nowEpochMs,
        )
        is ShelemAction.GoSolo -> goSolo(state, action.seat, nowEpochMs)
        is ShelemAction.DiscardWidow -> discardWidow(
            state,
            action.seat,
            action.cardIds,
            nowEpochMs,
        )
        is ShelemAction.DeclareTrump -> declareSoloTrump(
            state,
            action.seat,
            action.suit,
            nowEpochMs,
        )
        is ShelemAction.PlayCard -> playCard(
            state,
            action.seat,
            action.cardId,
            nowEpochMs,
        )
        ShelemAction.NextHand -> nextHand(state, nowEpochMs, random)
        ShelemAction.Redeal -> redeal(state, nowEpochMs, random)
    }

    fun placeBid(
        state: ShelemMatchState,
        seat: Int,
        amount: Int,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): ShelemMoveResult {
        val bidding = state.bidding
            ?: return reject(state, "Bidding is not open.", "حراج باز نیست.")
        if (state.phase != ShelemPhase.BIDDING) {
            return reject(state, "Bidding is closed.", "حراج بسته شده است.")
        }
        if (bidding.currentSeat != seat) {
            return reject(state, "It is not your turn to bid.", "نوبت پیشنهاد شما نیست.")
        }
        val player = state.playerAt(seat) ?: return reject(
            state,
            "Unknown seat.",
            "صندلی نامعتبر.",
        )
        if (bidding.hasPassed(seat) || player.hasPassed) {
            return reject(state, "You have already passed.", "شما قبلاً پاس کرده‌اید.")
        }
        if (amount <= bidding.highestBid) {
            return reject(
                state,
                "A bid must beat ${bidding.highestBid}.",
                "پیشنهاد باید از ${persian(bidding.highestBid)} بیشتر باشد.",
            )
        }
        if (amount < state.rules.minimumBid) {
            return reject(
                state,
                "The opening bid is at least ${state.rules.minimumBid}.",
                "کمترین پیشنهاد ${persian(state.rules.minimumBid)} است.",
            )
        }
        if (amount > state.rules.maxBid) {
            return reject(
                state,
                "The maximum contract is ${state.rules.maxBid}.",
                "بیشترین تعهد ${persian(state.rules.maxBid)} است.",
            )
        }
        if (state.rules.bidStep <= 0 || amount % state.rules.bidStep != 0) {
            return reject(
                state,
                "Bids move in steps of ${state.rules.bidStep}.",
                "پیشنهادها پله‌پله با گام ${persian(state.rules.bidStep)} هستند.",
            )
        }

        val priorHighest = bidding.highestBidderSeat
        val entries = bidding.bids + ShelemBidEntry(
            seat = seat,
            amount = amount,
            sequence = bidding.bids.size,
        )
        val newBidding = bidding.copy(
            highestBid = amount,
            highestBidderSeat = seat,
            previousHighestBidderSeat = if (priorHighest != null && priorHighest != seat) {
                priorHighest
            } else {
                bidding.previousHighestBidderSeat
            },
            bids = entries,
        )
        val updatedPlayers = state.players.map { p ->
            if (p.seat == seat) p.copy(bid = amount, hasPassed = false) else p
        }
        val logged = state.copy(
            players = updatedPlayers,
            bidding = newBidding,
        ).withLog(
            ShelemLogEntry(
                id = newLogId(),
                roundNumber = state.roundNumber,
                kind = ShelemLogKind.BID,
                seat = seat,
                amount = amount,
            ),
        )

        if (amount >= state.rules.maxBid) {
            return finishBidding(logged, nowEpochMs)
        }

        val nextSeat = nextActiveBidder(logged, newBidding, seat)
        if (nextSeat == null) {
            return finishBidding(logged, nowEpochMs)
        }
        return ShelemMoveResult.accepted(
            bump(
                logged.copy(
                    bidding = newBidding.copy(currentSeat = nextSeat),
                    currentSeat = nextSeat,
                ),
                nowEpochMs,
            ),
        )
    }

    fun passBid(
        state: ShelemMatchState,
        seat: Int,
        nowEpochMs: Long = System.currentTimeMillis(),
        rng: Random = Random.Default,
    ): ShelemMoveResult {
        val bidding = state.bidding
            ?: return reject(state, "Bidding is not open.", "حراج باز نیست.")
        if (state.phase != ShelemPhase.BIDDING) {
            return reject(state, "Bidding is closed.", "حراج بسته شده است.")
        }
        if (bidding.currentSeat != seat) {
            return reject(state, "It is not your turn to bid.", "نوبت پیشنهاد شما نیست.")
        }
        if (bidding.hasPassed(seat) || state.playerAt(seat)?.hasPassed == true) {
            return reject(state, "You have already passed.", "شما قبلاً پاس کرده‌اید.")
        }
        if (bidding.highestBid > 0 && bidding.highestBidderSeat == seat) {
            return reject(state, "The highest bidder cannot pass.", "بالاترین پیشنهاددهنده نمی‌تواند پاس کند.")
        }

        val passed = bidding.passedSeats + seat
        val entries = bidding.bids + ShelemBidEntry(
            seat = seat,
            passed = true,
            sequence = bidding.bids.size,
        )
        val updatedPlayers = state.players.map { p ->
            if (p.seat == seat) p.copy(hasPassed = true) else p
        }
        val logged = state.copy(players = updatedPlayers).withLog(
            ShelemLogEntry(
                id = newLogId(),
                roundNumber = state.roundNumber,
                kind = ShelemLogKind.PASS,
                seat = seat,
            ),
        )

        if (passed.size >= state.seatCount) {
            return ShelemMoveResult.accepted(
                redeal(
                    logged.copy(bidding = bidding.copy(passedSeats = passed, bids = entries)),
                    nowEpochMs,
                    rng,
                ).state,
            )
        }

        val highestBidder = bidding.highestBidderSeat
        // The current highest bidder wins immediately once every other seat has passed.
        if (bidding.highestBid > 0 && highestBidder != null) {
            val others = state.players.filter { it.seat != highestBidder }
            if (others.all { it.seat in passed }) {
                val biddingDone = bidding.copy(
                    passedSeats = passed,
                    bids = entries,
                    currentSeat = highestBidder,
                )
                return finishBidding(
                    logged.copy(bidding = biddingDone),
                    nowEpochMs,
                )
            }
        }

        val updatedBidding = bidding.copy(passedSeats = passed, bids = entries)
        val nextSeat = nextActiveBidder(
            state = logged,
            bidding = updatedBidding,
            fromSeat = seat,
        )
        if (nextSeat == null) {
            if (bidding.highestBid > 0 && highestBidder != null) {
                return finishBidding(
                    logged.copy(bidding = updatedBidding.copy(currentSeat = highestBidder)),
                    nowEpochMs,
                )
            }
            return ShelemMoveResult.accepted(
                redeal(
                    logged.copy(bidding = updatedBidding),
                    nowEpochMs,
                    rng,
                ).state,
            )
        }
        return ShelemMoveResult.accepted(
            bump(
                logged.copy(
                    bidding = updatedBidding.copy(currentSeat = nextSeat),
                    currentSeat = nextSeat,
                ),
                nowEpochMs,
            ),
        )
    }

    fun proposePartner(
        state: ShelemMatchState,
        seat: Int,
        candidateSeat: Int,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): ShelemMoveResult {
        if (state.phase != ShelemPhase.PARTNER_SELECTION) {
            return reject(state, "Partner selection is not open.", "انتخاب شریک باز نیست.")
        }
        val partnerState = state.partnerState
            ?: return reject(state, "No partner phase is active.", "مرحله شریک فعال نیست.")
        if (state.declarerSeat != seat || partnerState.declarerSeat != seat) {
            return reject(state, "Only the declarer chooses a partner.", "فقط حاکم شریک انتخاب می‌کند.")
        }
        if (!partnerState.isEligible(candidateSeat)) {
            return reject(state, "That player cannot be your partner.", "این بازیکن نمی‌تواند شریک شما باشد.")
        }
        val candidate = state.playerAt(candidateSeat)
            ?: return reject(state, "Unknown candidate.", "بازیکن نامعتبر.")

        val pending = partnerState.copy(
            pendingCandidateSeat = candidate.seat,
            askedSeats = partnerState.askedSeats + candidateSeat,
        )
        val logged = state.copy(partnerState = pending).withLog(
            ShelemLogEntry(
                id = newLogId(),
                roundNumber = state.roundNumber,
                kind = ShelemLogKind.PARTNER_ASK,
                seat = seat,
                targetSeat = candidateSeat,
            ),
        )
        return ShelemMoveResult.accepted(
            bump(
                logged.copy(
                    phase = ShelemPhase.PARTNER_RESPONSE,
                    currentSeat = candidateSeat,
                    partnerState = pending,
                ),
                nowEpochMs,
            ),
        )
    }

    fun respondPartner(
        state: ShelemMatchState,
        seat: Int,
        accept: Boolean,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): ShelemMoveResult {
        if (state.phase != ShelemPhase.PARTNER_RESPONSE) {
            return reject(state, "No partner request is waiting.", "درخواست شریک در انتظار نیست.")
        }
        val partnerState = state.partnerState
            ?: return reject(state, "No partner phase is active.", "مرحله شریک فعال نیست.")
        if (partnerState.pendingCandidateSeat != seat) {
            return reject(state, "This request is not for you.", "این درخواست برای شما نیست.")
        }
        val declarerSeat = state.declarerSeat
            ?: return reject(state, "The declarer is missing.", "حاکم مشخص نیست.")

        if (accept) {
            val partners = assignPartnership(
                state = state,
                declarerSeat = declarerSeat,
                partnerSeat = seat,
                solo = false,
            )
            val accepted = partners.copy(
                partnerSeat = seat,
                solo = false,
                partnerState = partnerState.copy(
                    pendingCandidateSeat = null,
                    partnerSeat = seat,
                    solo = false,
                ),
            ).withLog(
                ShelemLogEntry(
                    id = newLogId(),
                    roundNumber = state.roundNumber,
                    kind = ShelemLogKind.PARTNER_ACCEPT,
                    seat = seat,
                    targetSeat = declarerSeat,
                ),
            )
            // The bury already happened, so accepting a partner starts play at once.
            return ShelemMoveResult.accepted(
                bump(
                    accepted.copy(
                        phase = ShelemPhase.PLAYING,
                        currentSeat = declarerSeat,
                        partnerState = partnerState.copy(
                            pendingCandidateSeat = null,
                            partnerSeat = seat,
                            solo = false,
                        ),
                        firstLeadPending = true,
                        trumpSuit = null,
                        trumpEstablished = false,
                        currentTrick = null,
                        lastTrick = null,
                    ),
                    nowEpochMs,
                ),
            )
        }

        val declined = partnerState.copy(
            pendingCandidateSeat = null,
            partnerSeat = null,
            declinedSeats = partnerState.declinedSeats + seat,
        )
        val allDeclined = state.players
            .filter { it.seat != declarerSeat }
            .all { it.seat in declined.declinedSeats }
        val logged = state.copy(partnerState = declined).withLog(
            ShelemLogEntry(
                id = newLogId(),
                roundNumber = state.roundNumber,
                kind = ShelemLogKind.PARTNER_DECLINE,
                seat = seat,
                targetSeat = declarerSeat,
            ),
        )
        if (allDeclined) {
            return beginSolo(
                state = logged,
                declarerSeat = declarerSeat,
                nowEpochMs = nowEpochMs,
            )
        }
        return ShelemMoveResult.accepted(
            bump(
                logged.copy(
                    phase = ShelemPhase.PARTNER_SELECTION,
                    currentSeat = declarerSeat,
                    partnerState = declined,
                ),
                nowEpochMs,
            ),
        )
    }

    fun goSolo(
        state: ShelemMatchState,
        seat: Int,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): ShelemMoveResult {
        if (state.rules.playerCount != ShelemPlayerCount.FIVE) {
            return reject(
                state,
                "Going solo is only available in 5-player Shelem.",
                "تنها بازی فقط در شلم ۵ نفره امکان‌پذیر است.",
            )
        }
        if (
            state.phase != ShelemPhase.PARTNER_SELECTION &&
            state.phase != ShelemPhase.PARTNER_RESPONSE &&
            state.phase != ShelemPhase.WIDOW_DISCARD
        ) {
            return reject(state, "Solo can be declared only around the widow and partner call.", "تنها بازی فقط در مرحله زمین و انتخاب شریک ممکن است.")
        }
        val declarerSeat = state.declarerSeat
            ?: return reject(state, "The declarer is missing.", "حاکم مشخص نیست.")
        if (seat != declarerSeat) {
            return reject(state, "Only the declarer can go solo.", "فقط حاکم می‌تواند تنها بازی کند.")
        }
        if (state.phase == ShelemPhase.WIDOW_DISCARD) {
            // Solo declared after seeing the widow: mark it, then finish the bury.
            val partnership = assignPartnership(
                state = state,
                declarerSeat = declarerSeat,
                partnerSeat = null,
                solo = true,
            )
            return ShelemMoveResult.accepted(
                bump(
                    partnership.copy(
                        phase = ShelemPhase.WIDOW_DISCARD,
                        currentSeat = declarerSeat,
                    ).withLog(
                        ShelemLogEntry(
                            id = newLogId(),
                            roundNumber = state.roundNumber,
                            kind = ShelemLogKind.SOLO,
                            seat = declarerSeat,
                        ),
                    ),
                    nowEpochMs,
                ),
            )
        }
        return beginSolo(state, declarerSeat, nowEpochMs)
    }

    fun discardWidow(
        state: ShelemMatchState,
        seat: Int,
        cardIds: List<String>,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): ShelemMoveResult {
        if (state.phase != ShelemPhase.WIDOW_DISCARD) {
            return reject(state, "The widow is not waiting for a discard.", "زمین در انتظار دفن کارت نیست.")
        }
        val declarerSeat = state.declarerSeat
            ?: return reject(state, "The declarer is missing.", "حاکم مشخص نیست.")
        if (seat != declarerSeat) {
            return reject(state, "Only the declarer buries cards.", "فقط حاکم کارت‌ها را دفن می‌کند.")
        }
        if (cardIds.size != state.rules.widowSize) {
            return reject(
                state,
                "Choose exactly ${state.rules.widowSize} cards.",
                "دقیقاً ${persian(state.rules.widowSize)} کارت انتخاب کنید.",
            )
        }
        if (cardIds.toSet().size != cardIds.size) {
            return reject(state, "Duplicate cards are not allowed.", "کارت تکراری مجاز نیست.")
        }
        val declarer = state.playerAt(declarerSeat) ?: return reject(
            state,
            "The declarer is missing.",
            "حاکم مشخص نیست.",
        )
        val handById = declarer.hand.associateBy { it.id }
        val chosen = cardIds.mapNotNull { handById[it] }
        if (chosen.size != cardIds.size) {
            return reject(state, "One or more cards are not in your hand.", "یک یا چند کارت در دست شما نیست.")
        }

        val chosenIds = chosen.map { it.id }.toSet()
        val remainingHand = declarer.hand.filterNot { it.id in chosenIds }
        val pickedWidowIds = if (state.widowPickedCardIds.isNotEmpty()) {
            state.widowPickedCardIds
        } else {
            state.dealtWidow.map { it.id }.toSet()
        }
        val updatedDeclarer = declarer.copy(
            hand = remainingHand,
            captured = declarer.captured + chosen,
        )
        val updatedPlayers = state.players.map {
            if (it.seat == declarerSeat) updatedDeclarer else it
        }
        val remainingWidowIds = state.widowCardIds.filterNot { it in chosenIds }
        val logged = state.copy(
            players = updatedPlayers,
            discard = chosen,
            widowPickedCardIds = pickedWidowIds - chosenIds,
            widowCardIds = remainingWidowIds,
        ).withLog(
            ShelemLogEntry(
                id = newLogId(),
                roundNumber = state.roundNumber,
                kind = ShelemLogKind.DISCARD,
                seat = declarerSeat,
                amount = chosen.size,
            ),
        )

        // Five-player Solo is the only table that names Hokm up front. Every
        // other table starts playing immediately with Hokm unset: the first
        // suit card led becomes trump (specials cannot open that lead).
        val fivePlayer = state.rules.playerCount == ShelemPlayerCount.FIVE
        val needsPartnerCall = fivePlayer &&
            state.rules.fivePlayerCouldPartner &&
            !state.solo &&
            state.partnerSeat == null
        val nextPhase = when {
            fivePlayer && state.solo -> ShelemPhase.SOLO_TRUMP
            needsPartnerCall -> ShelemPhase.PARTNER_SELECTION
            else -> ShelemPhase.PLAYING
        }
        return ShelemMoveResult.accepted(
            bump(
                logged.copy(
                    phase = nextPhase,
                    currentSeat = declarerSeat,
                    partnerState = if (needsPartnerCall) {
                        ShelemPartnerState(declarerSeat = declarerSeat)
                    } else {
                        state.partnerState
                    },
                    firstLeadPending = true,
                    trumpSuit = null,
                    trumpEstablished = false,
                    currentTrick = null,
                    lastTrick = null,
                ),
                nowEpochMs,
            ),
        )
    }

    fun declareSoloTrump(
        state: ShelemMatchState,
        seat: Int,
        suit: ShelemSuit,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): ShelemMoveResult {
        if (state.phase != ShelemPhase.SOLO_TRUMP) {
            return reject(state, "Trump is not waiting to be declared.", "حکم در انتظار اعلام نیست.")
        }
        val declarerSeat = state.declarerSeat
            ?: return reject(state, "The declarer is missing.", "حاکم مشخص نیست.")
        if (seat != declarerSeat) {
            return reject(state, "Only the declarer announces trump.", "فقط حاکم حکم را اعلام می‌کند.")
        }
        val declarer = state.playerAt(declarerSeat)
            ?: return reject(state, "The declarer is missing.", "حاکم مشخص نیست.")
        val hasStandardCards = declarer.hand.any { !it.isSpecial }
        if (hasStandardCards && declarer.hand.none { it.suit == suit }) {
            return reject(
                state,
                "Choose a Hokm suit that you hold in your hand so you can lead it.",
                "خال حکمی را انتخاب کنید که در دست خود کارت آن را داشته باشید.",
            )
        }

        val isFivePlayerSolo = state.rules.playerCount == ShelemPlayerCount.FIVE && state.solo
        val declarerTeam = declarer.teamId
        // Solo trump declaration only REVEALS an opponent's lone trump; the card
        // stays in that hand and is played normally. Taking it would leave seats
        // with unequal hand sizes, so the last tricks would run with fewer players.
        val revealed = mutableListOf<ShelemForcedPlay>()
        val updatedPlayers = if (isFivePlayerSolo) {
            state.players.map { player ->
                if (player.teamId == declarerTeam) return@map player
                val matching = player.hand.filter { it.suit == suit }
                if (matching.size != 1) return@map player
                val single = matching.first()
                revealed += ShelemForcedPlay(seat = player.seat, card = single)
                player.copy(revealedSingletonCardId = single.id)
            }
        } else {
            state.players
        }
        var nextState = state.copy(
            players = updatedPlayers,
            trumpSuit = suit,
            trumpEstablished = true,
            firstLeadPending = true,
            forcedPlays = emptyList(),
            phase = ShelemPhase.PLAYING,
            currentSeat = declarerSeat,
            currentTrick = null,
            lastTrick = null,
        ).withLog(
            ShelemLogEntry(
                id = newLogId(),
                roundNumber = state.roundNumber,
                kind = ShelemLogKind.TRUMP_DECLARED,
                seat = declarerSeat,
                suit = suit,
            ),
        )
        revealed.forEach { forcedPlay ->
            nextState = nextState.withLog(
                ShelemLogEntry(
                    id = newLogId(),
                    roundNumber = state.roundNumber,
                    kind = ShelemLogKind.FORCED_REVEAL,
                    seat = forcedPlay.seat,
                    cardId = forcedPlay.card.id,
                    suit = suit,
                ),
            )
        }
        return ShelemMoveResult.accepted(bump(nextState, nowEpochMs))
    }

    fun playCard(
        state: ShelemMatchState,
        seat: Int,
        cardId: String,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): ShelemMoveResult {
        if (state.phase != ShelemPhase.PLAYING) {
            return reject(state, "The hand is not in play.", "دست در حال بازی نیست.")
        }
        if (state.currentSeat != seat) {
            return reject(state, "It is not your turn.", "نوبت شما نیست.")
        }
        val player = state.playerAt(seat)
            ?: return reject(state, "Unknown seat.", "صندلی نامعتبر.")
        val card = player.hand.firstOrNull { it.id == cardId }
            ?: return reject(state, "That card is not in your hand.", "این کارت در دست شما نیست.")

        val firstLead = state.currentTrick == null
        if (firstLead && state.firstLeadPending) {
            val declaredTrump = state.trumpSuit
            if (!ShelemRulesText.canLeadOpening(card, player.hand, declaredTrump)) {
                if (declaredTrump != null) {
                    return reject(
                        state,
                        "Your opening lead must be the declared Hokm (${declaredTrump.nameEn}).",
                        "کارت شروع باید از خال حکم اعلام‌شده (${declaredTrump.nameFa}) باشد.",
                    )
                }
                return reject(
                    state,
                    "The opening lead must be a suit card so it can set trump.",
                    "کارت شروع باید از یک خال باشد تا حکم مشخص شود.",
                )
            }
        }
        val trick = state.currentTrick
        if (trick != null && trick.plays.isNotEmpty()) {
            val leadId = trick.leadSuit
            if (
                !ShelemRulesText.canPlayOnLedTrick(
                    card,
                    player.hand,
                    leadId,
                    trick.specialLead,
                    trumpSuit = state.trumpSuit,
                )
            ) {
                return reject(
                    state,
                    "You must follow ${leadId?.nameEn.orEmpty()}.",
                    "باید ${leadId?.nameFa.orEmpty()} بازی کنید.",
                )
            }
        }

        val remainingHand = player.hand.filterNot { it.id == card.id }
        val updatedPlayers = state.players.map {
            if (it.seat == seat) {
                it.copy(
                    hand = remainingHand,
                    revealedSingletonCardId = if (it.revealedSingletonCardId == card.id) null else it.revealedSingletonCardId,
                )
            } else {
                it
            }
        }

        var trumpSuit = state.trumpSuit
        var trumpEstablished = state.trumpEstablished
        var firstLeadPending = state.firstLeadPending
        var working = state

        val baseTrick = trick ?: ShelemTrick(
            index = state.completedTricks.size,
            leaderSeat = seat,
            participantSeats = participantSeats(state, seat),
        )
        val isSpecialLead = baseTrick.plays.isEmpty() && card.isSpecial
        // Jokers and the Barcode ARE trumps. Once trump exists, leading one is a trump
        // lead: followers must play trump when they hold it, instead of being free to
        // discard anything. Only a special led before trump exists leaves a suitless trick.
        val specialCountsAsTrumpLead = isSpecialLead && trumpSuit != null
        val leadSuit = when {
            !baseTrick.plays.isEmpty() -> baseTrick.leadSuit
            specialCountsAsTrumpLead -> trumpSuit
            card.isSpecial -> null
            else -> card.suit
        }
        val leadIsSuitlessSpecial = isSpecialLead && !specialCountsAsTrumpLead
        val play = ShelemPlay(seat = seat, card = card)
        val withPlay = baseTrick.copy(
            plays = baseTrick.plays + play,
            leadSuit = leadSuit,
            specialLead = baseTrick.specialLead || leadIsSuitlessSpecial,
        )

        if (firstLead && firstLeadPending) {
            if (trumpSuit == null) {
                if (card.suit == null) {
                    return reject(
                        state,
                        "The opening lead must be a suit card.",
                        "کارت شروع باید از یک خال باشد.",
                    )
                }
                trumpSuit = card.suit
                trumpEstablished = true
                working = working.withLog(
                    ShelemLogEntry(
                        id = newLogId(),
                        roundNumber = state.roundNumber,
                        kind = ShelemLogKind.TRUMP_DECLARED,
                        seat = seat,
                        suit = card.suit,
                    ),
                )
            }
            firstLeadPending = false
        }

        working = working.copy(
            players = updatedPlayers,
            widowCardIds = if (seat == state.declarerSeat) {
                state.widowCardIds.filterNot { it == card.id }
            } else {
                state.widowCardIds
            },
            trumpSuit = trumpSuit,
            trumpEstablished = trumpEstablished,
            firstLeadPending = firstLeadPending,
        ).withLog(
            ShelemLogEntry(
                id = newLogId(),
                roundNumber = state.roundNumber,
                kind = ShelemLogKind.CARD_PLAYED,
                seat = seat,
                cardId = card.id,
                suit = card.suit,
            ),
        )

        if (!withPlay.isComplete) {
            val nextSeat = withPlay.nextSeat
                ?: state.nextSeatWithCards(seat)
            return ShelemMoveResult.accepted(
                bump(
                    working.copy(
                        currentTrick = withPlay,
                        currentSeat = nextSeat,
                    ),
                    nowEpochMs,
                ),
            )
        }

        val winnerPlay = trickWinner(
            plays = withPlay.plays,
            leadSuit = withPlay.leadSuit,
            specialLead = withPlay.specialLead,
            trumpSuit = trumpSuit,
        ) ?: return reject(state, "Could not resolve the trick.", "تشخیص برنده دست ممکن نشد.")
        val completed = withPlay.copy(
            winnerSeat = winnerPlay.seat,
            points = withPlay.plays.sumOf { it.card.points } + 5,
        )
        val winner = state.playerAt(winnerPlay.seat)
            ?: return reject(state, "Trick winner is missing.", "برنده دست مشخص نیست.")
        val playersAfterTrick = updatedPlayers.map {
            if (it.seat == winner.seat) {
                it.copy(captured = it.captured + completed.plays.map { p -> p.card })
            } else {
                it
            }
        }
        val tricks = state.completedTricks + completed
        val nextLeader = if (playersAfterTrick.firstOrNull { it.seat == winnerPlay.seat }?.hand?.isNotEmpty() == true) {
            winnerPlay.seat
        } else {
            nextSeatWithCards(playersAfterTrick, winnerPlay.seat) ?: winnerPlay.seat
        }
        val scored = working.copy(
            players = playersAfterTrick,
            completedTricks = tricks,
            currentTrick = null,
            lastTrick = completed,
            currentSeat = nextLeader,
        ).withLog(
            ShelemLogEntry(
                id = newLogId(),
                roundNumber = state.roundNumber,
                kind = ShelemLogKind.TRICK_WON,
                seat = winnerPlay.seat,
                trickIndex = completed.index,
                amount = completed.points,
            ),
        )

        if (playersAfterTrick.none { it.hand.isNotEmpty() }) {
            return finishHand(scored, nowEpochMs)
        }
        return ShelemMoveResult.accepted(bump(scored, nowEpochMs))
    }

    fun nextHand(
        state: ShelemMatchState,
        nowEpochMs: Long = System.currentTimeMillis(),
        random: Random = Random.Default,
    ): ShelemMoveResult {
        if (state.phase != ShelemPhase.HAND_SCORING) {
            return reject(state, "The hand is not ready for the next deal.", "دست آماده شروع بعدی نیست.")
        }
        val nextDealer = (state.dealerSeat + 1) % state.seatCount
        val next = dealHand(
            state = state.copy(roundNumber = state.roundNumber + 1),
            roundNumber = state.roundNumber + 1,
            dealerSeat = nextDealer,
            nowEpochMs = nowEpochMs,
            random = random,
            redeal = false,
        )
        return ShelemMoveResult.accepted(next)
    }

    fun redeal(
        state: ShelemMatchState,
        nowEpochMs: Long = System.currentTimeMillis(),
        random: Random = Random.Default,
    ): ShelemMoveResult {
        if (state.phase != ShelemPhase.BIDDING || (state.bidding?.highestBid ?: 0) > 0) {
            return reject(state, "Only an unopened auction can be redealt.", "فقط حراج بازنشده دوباره پخش می‌شود.")
        }
        val redealt = dealHand(
            state = state,
            roundNumber = state.roundNumber,
            dealerSeat = state.dealerSeat,
            nowEpochMs = nowEpochMs,
            random = random,
            redeal = true,
        )
        return ShelemMoveResult.accepted(redealt)
    }

    fun replacePlayerWithBot(
        state: ShelemMatchState,
        seat: Int,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): ShelemMatchState {
        val player = state.playerAt(seat) ?: return state
        if (player.isBot) return state
        return bump(
            state.copy(
                players = state.players.map {
                    if (it.seat == seat) {
                        it.copy(isBot = true, difficulty = com.example.games.shelem.model.ShelemDifficulty.MEDIUM)
                    } else {
                        it
                    }
                },
            ),
            nowEpochMs,
        )
    }

    fun reclaimPlayerFromBot(
        state: ShelemMatchState,
        seat: Int,
        name: String,
        avatarId: Int,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): ShelemMatchState {
        val player = state.playerAt(seat) ?: return state
        return bump(
            state.copy(
                players = state.players.map {
                    if (it.seat == seat) {
                        it.copy(
                            name = name.ifBlank { it.name },
                            avatarId = avatarId,
                            isBot = false,
                            disconnectedAtEpochMs = null,
                            replacedByBotFromHuman = false,
                        )
                    } else {
                        it
                    }
                },
            ),
            nowEpochMs,
        )
    }

    fun legalCards(state: ShelemMatchState, seat: Int): List<ShelemCard> {
        if (state.phase != ShelemPhase.PLAYING || state.currentSeat != seat) return emptyList()
        val player = state.playerAt(seat) ?: return emptyList()
        if (player.hand.isEmpty()) return emptyList()
        val trick = state.currentTrick
        if (trick == null || trick.plays.isEmpty()) {
            if (!state.firstLeadPending) return player.hand
            val declaredTrump = state.trumpSuit
            if (declaredTrump != null) {
                val hokmCards = player.hand.filter { !it.isSpecial && it.suit == declaredTrump }
                if (hokmCards.isNotEmpty()) return hokmCards
                // Five-player solo declarer void in the declared Hokm may open
                // with any card (the engine permits specials here too).
                return player.hand
            }
            return player.hand.filter { !it.isSpecial }.ifEmpty { player.hand }
        }
        return ShelemRulesText.legalFollowCards(
            hand = player.hand,
            leadSuit = trick.leadSuit,
            specialLead = trick.specialLead,
            trumpSuit = state.trumpSuit,
        )
    }

    fun canAct(state: ShelemMatchState, seat: Int): Boolean = when (state.phase) {
        ShelemPhase.BIDDING -> state.bidding?.currentSeat == seat &&
            state.bidding.hasPassed(seat) != true &&
            state.playerAt(seat)?.hasPassed != true
        ShelemPhase.PARTNER_SELECTION -> state.declarerSeat == seat
        ShelemPhase.PARTNER_RESPONSE -> state.partnerState?.pendingCandidateSeat == seat
        ShelemPhase.WIDOW_DISCARD,
        ShelemPhase.SOLO_TRUMP,
        ShelemPhase.PLAYING,
        -> state.currentSeat == seat
        ShelemPhase.HAND_SCORING -> true
        ShelemPhase.MATCH_OVER -> false
    }

    /**
     * Older local saves could leave a non-solo table waiting in SOLO_TRUMP
     * after the bury. Current rules start play immediately and let the first
     * suit lead name Hokm, so migrate those saves instead of stranding them.
     */
    fun migrateLegacyTrumpPhase(state: ShelemMatchState): ShelemMatchState {
        val fivePlayerSolo = state.rules.playerCount == ShelemPlayerCount.FIVE && state.solo
        if (state.phase != ShelemPhase.SOLO_TRUMP || fivePlayerSolo) return state
        return state.copy(
            phase = ShelemPhase.PLAYING,
            currentSeat = state.declarerSeat,
            firstLeadPending = true,
            trumpSuit = null,
            trumpEstablished = false,
            currentTrick = null,
            lastTrick = null,
        )
    }

    private fun finishBidding(
        state: ShelemMatchState,
        nowEpochMs: Long,
    ): ShelemMoveResult {
        val bidding = state.bidding
            ?: return reject(state, "Bidding is not open.", "حراج باز نیست.")
        val declarerSeat = bidding.highestBidderSeat
            ?: return reject(state, "Nobody bid.", "هیچ‌کس پیشنهاد نداد.")
        val declarer = state.playerAt(declarerSeat)
            ?: return reject(state, "The declarer is missing.", "حاکم مشخص نیست.")

        var updatedPlayers = state.players.map { p ->
            p.copy(isDeclarer = p.seat == declarerSeat)
        }
        var updated = state.copy(
            players = updatedPlayers,
            declarerSeat = declarerSeat,
            partnerSeat = null,
            solo = false,
        ).withLog(
            ShelemLogEntry(
                id = newLogId(),
                roundNumber = state.roundNumber,
                kind = ShelemLogKind.DECLARER,
                seat = declarerSeat,
                amount = bidding.highestBid,
            ),
        )

        when (state.rules.playerCount) {
            ShelemPlayerCount.THREE -> {
                updated = assignPartnership(
                    state = updated,
                    declarerSeat = declarerSeat,
                    partnerSeat = null,
                    solo = true,
                )
                return beginWidow(updated, nowEpochMs)
            }

            ShelemPlayerCount.FOUR -> {
                updated = assignPartnership(
                    state = updated,
                    declarerSeat = declarerSeat,
                    partnerSeat = oppositeSeat(declarerSeat, state.seatCount),
                    solo = false,
                    preserveSeatTeams = true,
                )
                return beginWidow(updated, nowEpochMs)
            }

            ShelemPlayerCount.FIVE -> {
                // Five-player order: the declarer takes and buries the widow first,
                // then decides whether to call a partner or play solo.
                updated = assignPartnership(
                    state = updated,
                    declarerSeat = declarerSeat,
                    partnerSeat = null,
                    solo = false,
                )
                return beginWidow(updated, nowEpochMs)}
        }
    }

    private fun beginSolo(
        state: ShelemMatchState,
        declarerSeat: Int,
        nowEpochMs: Long,
    ): ShelemMoveResult {
        val partnership = assignPartnership(
            state = state,
            declarerSeat = declarerSeat,
            partnerSeat = null,
            solo = true,
        )
        val logged = partnership.withLog(
            ShelemLogEntry(
                id = newLogId(),
                roundNumber = state.roundNumber,
                kind = ShelemLogKind.SOLO,
                seat = declarerSeat,
            ),
        )
        if (!state.widowTaken) return beginWidow(logged, nowEpochMs)
        val fiveSolo = state.rules.playerCount == ShelemPlayerCount.FIVE
        return ShelemMoveResult.accepted(
            bump(
                logged.copy(
                    phase = if (fiveSolo) ShelemPhase.SOLO_TRUMP else ShelemPhase.PLAYING,
                    currentSeat = declarerSeat,
                    partnerState = state.partnerState?.copy(
                        pendingCandidateSeat = null,
                        partnerSeat = null,
                        solo = true,
                    ),
                    firstLeadPending = true,
                    trumpSuit = null,
                    trumpEstablished = false,
                    currentTrick = null,
                    lastTrick = null,
                ),
                nowEpochMs,
            ),
        )
    }

    private fun beginWidow(
        state: ShelemMatchState,
        nowEpochMs: Long,
    ): ShelemMoveResult {
        val declarerSeat = state.declarerSeat
            ?: return reject(state, "The declarer is missing.", "حاکم مشخص نیست.")
        val declarer = state.playerAt(declarerSeat)
            ?: return reject(state, "The declarer is missing.", "حاکم مشخص نیست.")
        val updatedPlayers = state.players.map {
            if (it.seat == declarerSeat) {
                it.copy(hand = it.hand + state.widow)
            } else {
                it
            }
        }
        val dealtWidow = state.dealtWidow.ifEmpty { state.widow }
        return ShelemMoveResult.accepted(
            bump(
                state.copy(
                    players = updatedPlayers,
                    widow = emptyList(),
                    dealtWidow = dealtWidow,
                    widowPickedCardIds = dealtWidow.map { it.id }.toSet(),
                    widowTaken = true,
                    widowCardIds = state.widow.map { it.id },
                    phase = ShelemPhase.WIDOW_DISCARD,
                    currentSeat = declarerSeat,
                ),
                nowEpochMs,
            ),
        )
    }

    private fun assignPartnership(
        state: ShelemMatchState,
        declarerSeat: Int,
        partnerSeat: Int?,
        solo: Boolean,
        preserveSeatTeams: Boolean = false,
    ): ShelemMatchState {
        val declaringSeats = buildSet {
            add(declarerSeat)
            partnerSeat?.let(::add)
        }
        val players = state.players.map { p ->
            p.copy(
                teamId = if (preserveSeatTeams) {
                    p.teamId
                } else if (p.seat in declaringSeats) {
                    0
                } else {
                    1
                },
                isDeclarer = p.seat == declarerSeat,
                isPartner = partnerSeat != null && p.seat == partnerSeat,
            )
        }
        return state.copy(
            players = players,
            partnerSeat = partnerSeat,
            solo = solo,
            partnerState = state.partnerState?.copy(
                partnerSeat = partnerSeat,
                solo = solo,
                pendingCandidateSeat = if (solo) null else state.partnerState.pendingCandidateSeat,
            ),
        )
    }

    private fun dealHand(
        state: ShelemMatchState,
        roundNumber: Int,
        dealerSeat: Int,
        nowEpochMs: Long,
        random: Random,
        redeal: Boolean,
    ): ShelemMatchState {
        val rules = state.rules
        val deck = ShelemDeck.cardsFor(rules).shuffled(random)
        val hands = MutableList(state.seatCount) { mutableListOf<ShelemCard>() }
        val startSeat = (dealerSeat + 1) % state.seatCount
        var index = 0
        repeat(rules.cardsPerPlayer) {
            repeat(state.seatCount) { offset ->
                val seat = (startSeat + offset) % state.seatCount
                hands[seat] += deck[index]
                index++
            }
        }
        val widow = deck.drop(index).take(rules.widowSize)
        val players = state.players.mapIndexed { seat, player ->
            player.copy(
                teamId = initialTeamId(seat, rules.playerCount),
                hand = hands[seat].toList(),
                captured = emptyList(),
                bid = 0,
                hasPassed = false,
                isDeclarer = false,
                isPartner = false,
                revealedSingletonCardId = null,
            )
        }
        val bidding = ShelemBiddingState(
            currentSeat = startSeat,
            highestBid = 0,
            highestBidderSeat = null,
            passedSeats = emptySet(),
            bids = emptyList(),
            previousHighestBidderSeat = null,
            startingSeat = startSeat,
            minimumBid = rules.minimumBid,
            bidStep = rules.bidStep,
        )
        val built = state.copy(
            roundNumber = roundNumber,
            dealerSeat = dealerSeat,
            phase = ShelemPhase.BIDDING,
            players = players,
            bidding = bidding,
            partnerState = null,
            declarerSeat = null,
            partnerSeat = null,
            solo = false,
            widow = widow.toList(),
            dealtWidow = widow.toList(),
            widowPickedCardIds = emptySet(),
            discard = emptyList(),
            widowTaken = false,
            widowCardIds = emptyList(),
            trumpSuit = null,
            trumpEstablished = false,
            firstLeadPending = false,
            currentSeat = startSeat,
            currentTrick = null,
            lastTrick = null,
            completedTricks = emptyList(),
            forcedPlays = emptyList(),
            seatScores = if (state.seatScores.size == players.size) {
                state.seatScores
            } else {
                List(players.size) { 0 }
            },
            lastRoundSummary = if (redeal) state.lastRoundSummary else null,
            winnerTeam = null,
            winnerSeat = null,
        ).withLog(
            ShelemLogEntry(
                id = newLogId(),
                roundNumber = roundNumber,
                kind = if (redeal) ShelemLogKind.REDEAL else ShelemLogKind.DEAL,
                seat = dealerSeat,
                amount = rules.cardsPerPlayer,
            ),
        )
        return bump(built, nowEpochMs)
    }

    private fun finishHand(
        state: ShelemMatchState,
        nowEpochMs: Long,
    ): ShelemMoveResult {
        val rules = state.rules
        val declarerSeat = state.declarerSeat
            ?: return reject(state, "The declarer is missing.", "حاکم مشخص نیست.")
        val declaringTeam = state.playerAt(declarerSeat)?.teamId ?: 0
        val defendingTeam = 1 - declaringTeam
        val teamCardPoints = (0..1).map { team ->
            state.players.filter { it.teamId == team }.sumOf { it.capturedCardPoints }
        }
        val teamTricks = (0..1).map { team ->
            state.completedTricks.count { trick ->
                trick.winnerSeat?.let { state.teamOf(it) == team } == true
            } + if (
                team == declaringTeam &&
                state.discard.isNotEmpty() &&
                rules.discardCountsAsTrick
            ) {
                1
            } else {
                0
            }
        }
        val teamEarned = (0..1).map { team -> teamCardPoints[team] + teamTricks[team] * 5 }
        val bid = state.bidding?.highestBid ?: 0
        val declaringEarned = teamEarned[declaringTeam]
        val defendingEarned = teamEarned[defendingTeam]
        val contractMade = declaringEarned >= bid
        val bidSlam = bid > 0 && bid == rules.slamBid
        val sweptAllPoints = declaringEarned >= rules.totalPoints && defendingEarned == 0
        val individual = state.rules.playerCount == ShelemPlayerCount.THREE ||
            state.rules.playerCount == ShelemPlayerCount.FIVE
        val declaringSeatCount = state.players.count { it.teamId == declaringTeam }
        // Optional Double Penalty: defenders collected strictly more than half the table.
        // A Super Shelem (all-points contract) always doubles below half on every table,
        // including 5P Solo. Other contracts: 4P teams, 5P partnered sides, and 3P bids 110+.
        val doubleNegative = doubleNegativeApplies(state, contractMade, defendingEarned)
        val declaringDelta = declaringSideDelta(
            bid = bid,
            earned = declaringEarned,
            totalPoints = rules.totalPoints,
            bidSlam = bidSlam,
            sweptAllPoints = sweptAllPoints,
            contractOnlyScoringEnabled = rules.contractOnlyScoringEnabled,
            contractMade = contractMade,
            doubleNegative = doubleNegative,
        )
        val contractOnlyCapped = contractMade &&
            rules.contractOnlyScoringEnabled &&
            !bidSlam &&
            ((!sweptAllPoints && declaringEarned > bid) || (sweptAllPoints && bid < rules.totalPoints))

        val deltas = MutableList(2) { 0 }
        deltas[defendingTeam] = defendingEarned
        deltas[declaringTeam] = if (individual) {
            declaringDelta * declaringSeatCount
        } else {
            declaringDelta
        }

        var frozenBlockedTeam: Int? = null
        val frozenBlockedSeats = mutableSetOf<Int>()

        // 4-player team Freezing: defending team frozen at >= (targetScore - 200)
        // cannot collect defending points; they must win the bid to score.
        if (!individual && rules.isFrozen(state.teamScore(defendingTeam)) && deltas[defendingTeam] > 0) {
            deltas[defendingTeam] = 0
            frozenBlockedTeam = defendingTeam
            state.players.filter { it.teamId == defendingTeam }.forEach { frozenBlockedSeats += it.seat }
        }

        val cumulative = state.teamScores.mapIndexed { team, score -> score + deltas[team] }
        val priorSeatScores = if (state.seatScores.size == state.seatCount) {
            state.seatScores
        } else {
            List(state.seatCount) { 0 }
        }
        val rawSeatDeltas = if (individual) {
            allocateSeatDeltas(state, declaringDelta, declaringTeam)
        } else {
            state.players.map { player -> deltas.getOrElse(player.teamId) { 0 } }
        }
        // 3P / 5P individual Freezing: frozen defending seats get 0; declaring side
        // (declarer AND chosen 5P partner) scores normally and still takes failed penalties.
        val seatDeltas = rawSeatDeltas.mapIndexed { seat, delta ->
            val onDeclaringSide = state.teamOf(seat) == declaringTeam
            if (individual && !onDeclaringSide && rules.isFrozen(priorSeatScores.getOrElse(seat) { 0 }) && delta > 0) {
                frozenBlockedSeats += seat
                0
            } else {
                delta
            }
        }
        val seatCumulative = priorSeatScores.mapIndexed { seat, score ->
            score + seatDeltas.getOrElse(seat) { 0 }
        }
        var endedByScoreSpread = false
        val winnerSeat = if (individual) {
            val best = seatCumulative.maxOrNull() ?: 0
            val worst = seatCumulative.minOrNull() ?: 0
            val spreadTrigger = rules.scoreSpreadWinEnabled && (best - worst) > rules.targetScore
            if (best >= rules.targetScore || spreadTrigger) {
                if (best < rules.targetScore && spreadTrigger) {
                    endedByScoreSpread = true
                }
                val leaders = seatCumulative.indices.filter { seatCumulative[it] == best }
                // Teammates share a side result, so ties are resolved by their
                // own captured cards in the deciding hand, then seat order.
                leaders.sortedWith(
                    compareByDescending<Int> { seat ->
                        state.playerAt(seat)?.capturedCardPoints ?: 0
                    }.thenBy { it },
                ).firstOrNull()
            } else {
                null
            }
        } else {
            null
        }
        val winnerTeam = if (individual) {
            null
        } else {
            val spread = kotlin.math.abs(cumulative[0] - cumulative[1])
            val spreadTrigger = rules.scoreSpreadWinEnabled && spread > rules.targetScore
            when {
                cumulative[0] >= rules.targetScore && cumulative[0] > cumulative[1] -> 0
                cumulative[1] >= rules.targetScore && cumulative[1] > cumulative[0] -> 1
                spreadTrigger && cumulative[0] > cumulative[1] -> {
                    endedByScoreSpread = true
                    0
                }
                spreadTrigger && cumulative[1] > cumulative[0] -> {
                    endedByScoreSpread = true
                    1
                }
                else -> null
            }
        }
        val summary = ShelemRoundSummary(
            roundNumber = state.roundNumber,
            declarerSeat = declarerSeat,
            partnerSeat = state.partnerSeat,
            solo = state.solo,
            bid = bid,
            trumpSuit = state.trumpSuit,
            declaringTeam = declaringTeam,
            teamCardPoints = teamCardPoints,
            teamTrickCounts = teamTricks,
            teamEarnedPoints = teamEarned,
            teamScoreDelta = deltas,
            contractMade = contractMade,
            slam = bidSlam,
            doubleNegative = doubleNegative,
            cumulativeScores = cumulative,
            seatScoreDeltas = seatDeltas,
            cumulativeSeatScores = seatCumulative,
            frozenBlockedTeam = frozenBlockedTeam,
            frozenBlockedSeats = frozenBlockedSeats,
            endedByScoreSpread = endedByScoreSpread,
            sweptAllPoints = sweptAllPoints,
            contractOnlyCapped = contractOnlyCapped,
        )
        val phaseFinished = winnerTeam != null || winnerSeat != null
        val nextPhase = if (phaseFinished) ShelemPhase.MATCH_OVER else ShelemPhase.HAND_SCORING
        val updatedHistory = (state.roundHistory.filterNot { it.roundNumber == summary.roundNumber } + summary).takeLast(40)
        var scored = state.copy(
            teamScores = cumulative,
            seatScores = seatCumulative,
            lastRoundSummary = summary,
            roundHistory = updatedHistory,
            phase = nextPhase,
            currentSeat = null,
            currentTrick = null,
            winnerTeam = winnerTeam,
            winnerSeat = winnerSeat,
        ).withLog(
            ShelemLogEntry(
                id = newLogId(),
                roundNumber = state.roundNumber,
                kind = ShelemLogKind.HAND_SCORING,
                seat = declarerSeat,
                amount = bid,
            ),
        )
        if (phaseFinished) {
            scored = scored.withLog(
                ShelemLogEntry(
                    id = newLogId(),
                    roundNumber = state.roundNumber,
                    kind = ShelemLogKind.MATCH_OVER,
                    seat = winnerSeat ?: winnerTeam,
                ),
            )
        }
        return ShelemMoveResult.accepted(bump(scored, nowEpochMs))
    }

    private fun nextSeatWithCards(players: List<ShelemPlayer>, fromSeat: Int): Int? {
        if (players.isEmpty()) return null
        for (offset in 1..players.size) {
            val seat = (fromSeat + offset) % players.size
            if (players.firstOrNull { it.seat == seat }?.hand?.isNotEmpty() == true) return seat
        }
        return null
    }

    /**
     * Whether a failed contract carries the doubled penalty.
     *
     * A Super Shelem (`bid == slamBid`) is eligible on every table, including 5P Solo,
     * and doubles whenever the declaring side fails to reach half the table. For other
     * contracts: 4P teams, a 5P declarer with a recruited partner, and any 3P player
     * bidding 110 or more are eligible; a 5P solo declarer and 3P bids below 110 stay exempt.
     */
    internal fun doubleNegativeApplies(
        state: ShelemMatchState,
        contractMade: Boolean,
        defendingEarned: Int,
    ): Boolean {
        if (!state.rules.doubleNegativeEnabled || contractMade) return false
        val bid = state.bidding?.highestBid ?: 0
        val superShelem = bid > 0 && bid == state.rules.slamBid
        val eligible = superShelem || when (state.rules.playerCount) {
            ShelemPlayerCount.FOUR -> true
            ShelemPlayerCount.THREE -> bid >=
                ShelemRules.THREE_PLAYER_DOUBLE_NEGATIVE_MINIMUM_BID
            ShelemPlayerCount.FIVE -> !state.solo && state.partnerSeat != null
        }
        return eligible && defendingEarned * 2 > state.rules.totalPoints
    }

    /**
     * Unified declaring-side score delta across 3P, 4P, and 5P tables:
     *  - Super Shelem (`bid == totalPoints`):
     *      - All tricks won: `+3 × totalPoints` (triple! e.g. +600 on a 200-pt table).
     *      - Any trick lost: `-1 × totalPoints` (e.g. -200), or `-2 × totalPoints` (-400)
     *        when the declaring side fails to reach half the table (Double Negative).
     *  - Normal-bid Shelem sweep (any normal bid, declaring side wins every trick):
     *      - `+2 × bid` (e.g. 120 -> +240, 140 -> +280).
     *  - Normal made contract (not a sweep):
     *      - Contract-Only ON: `+bid`.
     *      - Contract-Only OFF: `+earned`.
     *  - Normal failed contract: `-bid` (or `-2 × bid` on Double Negative).
     */
    internal fun declaringSideDelta(
        bid: Int,
        earned: Int,
        totalPoints: Int,
        bidSlam: Boolean,
        sweptAllPoints: Boolean,
        contractOnlyScoringEnabled: Boolean,
        contractMade: Boolean,
        doubleNegative: Boolean,
    ): Int {
        if (contractMade) {
            return when {
                bidSlam -> totalPoints * 3
                sweptAllPoints -> bid * 2
                contractOnlyScoringEnabled -> bid
                else -> earned
            }
        }
        val basePenalty = if (bidSlam) totalPoints else bid
        return -basePenalty * if (doubleNegative) 2 else 1
    }

    /**
     * Legacy convenience wrapper for tests checking individual declaring-seat deltas.
     */
    internal fun individualDeclaringSeatDelta(
        bid: Int,
        slam: Boolean,
        contractMade: Boolean,
        doubleNegative: Boolean,
        earned: Int = bid,
        totalPoints: Int = if (slam) bid else maxOf(bid, earned),
        sweptAllPoints: Boolean = slam && contractMade,
        contractOnlyScoringEnabled: Boolean = false,
    ): Int = declaringSideDelta(
        bid = bid,
        earned = earned,
        totalPoints = totalPoints,
        bidSlam = slam,
        sweptAllPoints = sweptAllPoints,
        contractOnlyScoringEnabled = contractOnlyScoringEnabled,
        contractMade = contractMade,
        doubleNegative = doubleNegative,
    )

    internal fun allocateSeatDeltas(
        state: ShelemMatchState,
        declaringSeatDelta: Int,
        declaringTeam: Int,
    ): List<Int> {
        val result = MutableList(state.seatCount) { 0 }
        // Each declaring seat gets the same contract result independently; it is never
        // split between a declarer and a partner. Each defender keeps its own capture.
        state.players.filter { it.teamId == declaringTeam }.forEach { player ->
            result[player.seat] = declaringSeatDelta
        }
        state.players.filter { it.teamId != declaringTeam }.forEach { player ->
            result[player.seat] = seatEarnedPoints(state, player.seat)
        }
        return result
    }

    /** Card points plus 5 per trick won, for one seat (already a multiple of 5). */
    internal fun seatEarnedPoints(state: ShelemMatchState, seat: Int): Int {
        val player = state.playerAt(seat) ?: return 0
        val tricks = state.completedTricks.count { it.winnerSeat == seat }
        return player.capturedCardPoints + tricks * 5
    }

    private fun participantSeats(state: ShelemMatchState, leaderSeat: Int): List<Int> {
        if (state.seatCount == 0) return emptyList()
        val seats = buildList {
            for (offset in 0 until state.seatCount) {
                val seat = (leaderSeat + offset) % state.seatCount
                if (state.playerAt(seat)?.hand?.isNotEmpty() == true) add(seat)
            }
        }
        return seats
    }

    private fun nextActiveBidder(
        state: ShelemMatchState,
        bidding: ShelemBiddingState,
        fromSeat: Int,
    ): Int? {
        val highest = bidding.highestBidderSeat
        val activeSeats = state.players.filter { player ->
            player.seat !in bidding.passedSeats && !player.hasPassed
        }
        if (activeSeats.isEmpty()) return null
        if (highest != null && bidding.highestBid > 0) {
            val challengers = activeSeats.filter { it.seat != highest }
            if (challengers.isEmpty()) return null
        }
        for (offset in 1..state.seatCount) {
            val seat = (fromSeat + offset) % state.seatCount
            val eligible = activeSeats.any { it.seat == seat }
            if (eligible) {
                return seat
            }
        }
        return null
    }

    private fun trickWinner(
        plays: List<ShelemPlay>,
        leadSuit: ShelemSuit?,
        specialLead: Boolean,
        trumpSuit: ShelemSuit?,
    ): ShelemPlay? {
        var best: ShelemPlay? = null
        var bestStrength = Int.MIN_VALUE
        plays.forEach { play ->
            val strength = ShelemRulesText.compareTrickCards(
                card = play.card,
                leadSuit = leadSuit,
                specialLead = specialLead,
                trumpSuit = trumpSuit,
            )
            if (strength > bestStrength) {
                bestStrength = strength
                best = play
            }
        }
        return best
    }

    private fun normalizedSeats(
        seats: List<ShelemSeatDraft>,
        required: Int,
    ): List<ShelemSeatDraft> = buildList {
        addAll(seats.take(required))
        while (size < required) {
            val index = size
            add(
                ShelemSeatDraft(
                    name = "Player ${index + 1}",
                    isBot = true,
                    difficulty = com.example.games.shelem.model.ShelemDifficulty.MEDIUM,
                ),
            )
        }
    }

    private fun initialTeamId(seat: Int, playerCount: ShelemPlayerCount): Int =
        if (playerCount == ShelemPlayerCount.FOUR) seat % 2 else 0

    private fun oppositeSeat(seat: Int, seatCount: Int): Int =
        (seat + seatCount / 2) % seatCount

    private fun bump(state: ShelemMatchState, nowEpochMs: Long): ShelemMatchState =
        state.copy(
            revision = state.revision + 1,
            updatedAtEpochMs = nowEpochMs,
        )

    private fun reject(
        state: ShelemMatchState,
        errorEn: String,
        errorFa: String,
    ): ShelemMoveResult = ShelemMoveResult.rejected(state, errorEn, errorFa)

    private fun ShelemMatchState.withLog(entry: ShelemLogEntry): ShelemMatchState =
        copy(log = (log + entry).takeLast(160))

    private var logCounter = 0

    private fun newLogId(): String = "shelem-${System.nanoTime()}-${logCounter++}-${UUID.randomUUID().toString().take(6)}"

    private fun persian(value: Int): String = ShelemRulesText.toPersianDigits(value)
}

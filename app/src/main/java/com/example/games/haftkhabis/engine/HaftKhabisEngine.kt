package com.example.games.haftkhabis.engine

import com.example.core.profile.PlayerNameUtils
import com.example.games.haftkhabis.model.HaftKhabisCard
import com.example.games.haftkhabis.model.HaftKhabisEventKind
import com.example.games.haftkhabis.model.HaftKhabisLastEvent
import com.example.games.haftkhabis.model.HaftKhabisLobbyConfig
import com.example.games.haftkhabis.model.HaftKhabisMatchMode
import com.example.games.haftkhabis.model.HaftKhabisMatchState
import com.example.games.haftkhabis.model.HaftKhabisPhase
import com.example.games.haftkhabis.model.HaftKhabisPlayer
import com.example.games.haftkhabis.model.HaftKhabisRank
import com.example.games.haftkhabis.model.HaftKhabisRoundSummary
import com.example.games.haftkhabis.model.HaftKhabisSuit
import java.util.UUID
import kotlin.random.Random

sealed interface HaftKhabisAction {
    data class PlayCard(val seat: Int, val cardId: String) : HaftKhabisAction

    data class DrawFromStock(val seat: Int) : HaftKhabisAction

    data class PassAfterDraw(val seat: Int) : HaftKhabisAction

    data class EndBonusPlay(val seat: Int) : HaftKhabisAction

    data class ChooseSuit(val seat: Int, val suit: HaftKhabisSuit) : HaftKhabisAction

    data class ChooseTarget(val seat: Int, val targetSeat: Int) : HaftKhabisAction

    data class DeclareTakKart(val seat: Int) : HaftKhabisAction

    data class CatchTakKart(val catcherSeat: Int, val targetSeat: Int) : HaftKhabisAction

    data object NextRound : HaftKhabisAction
}

sealed interface HaftKhabisMoveResult {
    data class Accepted(val state: HaftKhabisMatchState) : HaftKhabisMoveResult
    data class Rejected(val reasonEn: String, val reasonFa: String) : HaftKhabisMoveResult
}

/**
 * Pure, deterministic rules engine for Classic Iranian Haft Khabis Royal (هفت خبیث سلطنتی, 2–5P).
 *
 * Confirmed Classic Iran Special Card Rules:
 * - 7 (هفت خبیث): Stackable +2 draw penalty (+2 → +4 → +6 → +8). Next player must play a 7 or draw stack.
 * - 2 (کارت ۲): Choose any opponent to draw 1 card (auto-targets rival in 2P).
 * - 8 (جایزه): Immediate bonus extra play (same suit, another 8, or wild Jack) or tap End Bonus.
 * - 10 (برعکس): Reverses turn direction (in 2P acts as Skip so player goes again).
 * - Ace (آس): Skips the next player's turn.
 * - Jack (سرباز): Wild on any non-penalty turn; opens 4-Suit Picker (♠ ♥ ♣ ♦) to set active suit.
 * - Tak-Kart (تک‌کارت): Call at 2 cards (pre-arm) or at 1 card before an opponent catches you (+2 penalty).
 */
object HaftKhabisEngine {

    fun createMatch(
        config: HaftKhabisLobbyConfig,
        seed: Long = Random.nextLong(),
        sessionId: String = UUID.randomUUID().toString(),
    ): HaftKhabisMatchState {
        require(config.seats.size in HaftKhabisMatchState.MIN_PLAYERS..HaftKhabisMatchState.MAX_PLAYERS) {
            "Haft Khabis requires 2 to 5 seats (got ${config.seats.size})"
        }
        val seatCount = config.seats.size
        val deduplicatedSeats = PlayerNameUtils.deduplicateNames(
            items = config.seats,
            nameSelector = { it.name.ifBlank { "Player ${it.seat + 1}" } },
            updater = { seat, uniqueName -> seat.copy(name = uniqueName) },
        )
        val basePlayers = deduplicatedSeats.mapIndexed { idx, draft ->
            HaftKhabisPlayer(
                seat = idx,
                playerId = draft.playerId,
                name = draft.name.ifBlank { "Player ${idx + 1}" },
                avatarId = draft.avatarId,
                isBot = draft.isBot,
                difficulty = draft.difficulty,
                connected = true,
            )
        }
        val initial = HaftKhabisMatchState(
            sessionId = sessionId,
            mode = config.mode,
            rules = config.rules.copy(playerCount = seatCount),
            players = basePlayers,
            roundNumber = 1,
            currentSeat = 0,
            stateVersion = 1L,
        )
        return dealRound(initial, roundNumber = 1, startingSeat = 0, rng = Random(seed))
    }

    fun dealRound(
        state: HaftKhabisMatchState,
        roundNumber: Int,
        startingSeat: Int,
        rng: Random = Random.Default,
    ): HaftKhabisMatchState {
        val seatCount = state.seatCount
        val deck = HaftKhabisCard.fullDeck().shuffled(rng).toMutableList()

        // Select guaranteed non-special starter discard card BEFORE dealing so 5-player hands
        // (35 cards dealt) can never exhaust all 28 non-special cards from the deck.
        val starterIdx = deck.indexOfFirst { !it.isSpecial }.let { if (it >= 0) it else 0 }
        val starterCard = deck.removeAt(starterIdx)

        // Deal 7 cards to each player
        val hands = List(seatCount) { mutableListOf<HaftKhabisCard>() }
        repeat(HaftKhabisMatchState.INITIAL_HAND_SIZE) {
            for (s in 0 until seatCount) {
                hands[s].add(deck.removeAt(0))
            }
        }

        val resetPlayers = state.players.mapIndexed { idx, player ->
            player.copy(
                hand = hands[idx].sortedWith(compareBy<HaftKhabisCard> { it.suit.ordinal }.thenBy { it.rank.sortOrder }),
                takKartArmed = false,
                takKartDeclared = false,
                takKartVulnerable = false,
            )
        }

        return state.copy(
            players = resetPlayers,
            phase = HaftKhabisPhase.PLAYING,
            roundNumber = roundNumber,
            currentSeat = startingSeat.coerceIn(0, seatCount - 1),
            direction = 1,
            drawStock = deck.toList(),
            discardPile = listOf(starterCard),
            activeSuit = starterCard.suit,
            pendingDrawPenalty = 0,
            bonusPlayActive = false,
            drawnPlayableCardId = null,
            pendingActorSeat = null,
            maxSevenStackThisRound = 0,
            lastEvent = HaftKhabisLastEvent(),
            lastPlayedBySeat = null,
            lastRoundSummary = null,
            winnerSeat = null,
            stateVersion = state.stateVersion + 1L,
            shuffleCounter = state.shuffleCounter + 1,
        )
    }

    fun legalCards(state: HaftKhabisMatchState, seat: Int): List<HaftKhabisCard> {
        if (state.phase != HaftKhabisPhase.PLAYING || state.currentSeat != seat) return emptyList()
        val player = state.playerAt(seat) ?: return emptyList()
        val top = state.topDiscard ?: return emptyList()

        // If player just drew a playable card, they may ONLY play that drawn card (or PassAfterDraw)
        val drawnOnly = state.drawnPlayableCardId
        if (drawnOnly != null) {
            return player.hand.filter { it.id == drawnOnly && isCardPlayable(state, it, top) }
        }

        return player.hand.filter { isCardPlayable(state, it, top) }
    }

    fun isCardPlayable(
        state: HaftKhabisMatchState,
        card: HaftKhabisCard,
        topDiscard: HaftKhabisCard? = state.topDiscard,
    ): Boolean {
        val top = topDiscard ?: return false
        if (state.pendingDrawPenalty > 0) {
            // Evil Seven stack active: ONLY a 7 can counter-stack! (Jack cannot deflect a 7)
            return card.rank == HaftKhabisRank.SEVEN
        }
        if (state.bonusPlayActive) {
            // Bonus turn after playing 8: same suit, another 8, or wild Jack
            return card.suit == state.activeSuit ||
                card.rank == HaftKhabisRank.EIGHT ||
                card.rank == HaftKhabisRank.JACK
        }
        if (card.rank == HaftKhabisRank.JACK) {
            return true
        }
        return card.suit == state.activeSuit || card.rank == top.rank
    }

    fun canDeclareTakKart(state: HaftKhabisMatchState, seat: Int): Boolean {
        if (state.phase != HaftKhabisPhase.PLAYING) return false
        val player = state.playerAt(seat) ?: return false
        // Can pre-arm at 2 cards on your own turn, or declare at 1 card if vulnerable
        val canPreArm = state.currentSeat == seat && player.hand.size == 2 && !player.takKartArmed
        val canSaveVulnerable = player.hand.size == 1 && player.takKartVulnerable && !player.takKartDeclared
        return canPreArm || canSaveVulnerable
    }

    fun catchableTargets(state: HaftKhabisMatchState, catcherSeat: Int): List<HaftKhabisPlayer> {
        if (state.phase != HaftKhabisPhase.PLAYING && state.phase != HaftKhabisPhase.CHOOSE_SUIT && state.phase != HaftKhabisPhase.CHOOSE_TARGET) {
            return emptyList()
        }
        return state.players.filter { it.seat != catcherSeat && it.hand.size == 1 && it.takKartVulnerable && !it.takKartDeclared }
    }

    fun reduce(
        state: HaftKhabisMatchState,
        action: HaftKhabisAction,
        rng: Random = Random(state.stateVersion * 7919L + state.shuffleCounter * 31L),
    ): HaftKhabisMoveResult = applyAction(state, action, rng)

    fun applyAction(
        state: HaftKhabisMatchState,
        action: HaftKhabisAction,
        rng: Random = Random(state.stateVersion * 7919L + state.shuffleCounter * 31L),
    ): HaftKhabisMoveResult = when (action) {
        is HaftKhabisAction.PlayCard -> handlePlayCard(state, action.seat, action.cardId, rng)
        is HaftKhabisAction.DrawFromStock -> handleDrawFromStock(state, action.seat, rng)
        is HaftKhabisAction.PassAfterDraw -> handlePassAfterDraw(state, action.seat)
        is HaftKhabisAction.EndBonusPlay -> handleEndBonusPlay(state, action.seat)
        is HaftKhabisAction.ChooseSuit -> handleChooseSuit(state, action.seat, action.suit)
        is HaftKhabisAction.ChooseTarget -> handleChooseTarget(state, action.seat, action.targetSeat, rng)
        is HaftKhabisAction.DeclareTakKart -> handleDeclareTakKart(state, action.seat)
        is HaftKhabisAction.CatchTakKart -> handleCatchTakKart(state, action.catcherSeat, action.targetSeat, rng)
        is HaftKhabisAction.NextRound -> handleNextRound(state, rng)
    }

    private fun handlePlayCard(
        state: HaftKhabisMatchState,
        seat: Int,
        cardId: String,
        rng: Random,
    ): HaftKhabisMoveResult {
        if (state.phase != HaftKhabisPhase.PLAYING) {
            return HaftKhabisMoveResult.Rejected(
                "Finish the current choice before playing another card.",
                "ابتدا انتخاب فعلی را کامل کنید.",
            )
        }
        if (state.currentSeat != seat) {
            return HaftKhabisMoveResult.Rejected("It is not your turn.", "نوبت شما نیست.")
        }
        val player = state.playerAt(seat) ?: return HaftKhabisMoveResult.Rejected("Invalid seat.", "صندلی نامعتبر است.")
        val card = player.hand.firstOrNull { it.id == cardId }
            ?: return HaftKhabisMoveResult.Rejected("Card is not in your hand.", "این کارت در دست شما نیست.")
        val top = state.topDiscard ?: return HaftKhabisMoveResult.Rejected("Table discard pile is empty.", "میز کارت خالی است.")

        if (state.drawnPlayableCardId != null && state.drawnPlayableCardId != cardId) {
            return HaftKhabisMoveResult.Rejected(
                "Play the drawn card or pass your turn.",
                "کارت کشیده‌شده را بازی کنید یا نوبت را رد کنید.",
            )
        }

        if (!isCardPlayable(state, card, top)) {
            return if (state.pendingDrawPenalty > 0) {
                HaftKhabisMoveResult.Rejected(
                    "Evil 7 stack (+${state.pendingDrawPenalty}) active! Play a 7 or draw the penalty.",
                    "جریمه هفت خبیث (+${state.pendingDrawPenalty}) فعال است! فقط ۷ بازی کنید یا جریمه را بکشید.",
                )
            } else if (state.bonusPlayActive) {
                HaftKhabisMoveResult.Rejected(
                    "Bonus play: match ${state.activeSuit.symbol}, play another 8/J, or tap End Bonus.",
                    "نوبت جایزه ۸: خال ${state.activeSuit.symbol} یا ۸/سرباز بازی کنید یا پایان جایزه را بزنید.",
                )
            } else {
                HaftKhabisMoveResult.Rejected(
                    "Match ${state.activeSuit.symbol} (${state.activeSuit.titleEn}), rank ${top.rank.labelEn}, or play a wild Jack.",
                    "خال ${state.activeSuit.symbol} یا عدد ${top.rank.labelFa} یا سرباز (حکم) بازی کنید.",
                )
            }
        }

        val remainingHand = player.hand.filterNot { it.id == cardId }
        val becameOneCard = remainingHand.size == 1
        val armedTakKart = becameOneCard && player.takKartArmed
        val vulnerableNow = becameOneCard && !player.takKartArmed

        val updatedPlayer = player.copy(
            hand = remainingHand,
            takKartArmed = false,
            takKartDeclared = if (becameOneCard) armedTakKart else false,
            takKartVulnerable = vulnerableNow,
            sevenStacksPlayed = player.sevenStacksPlayed + if (card.rank == HaftKhabisRank.SEVEN) 1 else 0,
            jacksPlayed = player.jacksPlayed + if (card.rank == HaftKhabisRank.JACK) 1 else 0,
        )
        // Clear any earlier stale vulnerability on players who no longer have 1 card
        val updatedPlayers = state.players.map { p ->
            if (p.seat == seat) updatedPlayer else p
        }
        val newDiscard = state.discardPile + card

        // Immediate Round Win if hand is now empty!
        if (remainingHand.isEmpty()) {
            val baseWinState = state.copy(
                players = updatedPlayers,
                discardPile = newDiscard,
                activeSuit = card.suit,
                pendingDrawPenalty = 0,
                bonusPlayActive = false,
                drawnPlayableCardId = null,
                pendingActorSeat = null,
                lastPlayedBySeat = seat,
            )
            return HaftKhabisMoveResult.Accepted(finishRound(baseWinState, winnerSeat = seat, winningCardId = card.id))
        }

        // Apply Classic Iran Special Card Effects
        return when (card.rank) {
            HaftKhabisRank.SEVEN -> {
                val newPenalty = state.pendingDrawPenalty + HaftKhabisMatchState.SEVEN_STACK_INCREMENT
                val nextSeat = state.nextSeatFrom(seat, 1)
                val nextMaxRound = maxOf(state.maxSevenStackThisRound, newPenalty)
                val nextMaxMatch = maxOf(state.maxSevenStackThisMatch, newPenalty)
                HaftKhabisMoveResult.Accepted(
                    state.copy(
                        players = updatedPlayers,
                        discardPile = newDiscard,
                        activeSuit = card.suit,
                        pendingDrawPenalty = newPenalty,
                        bonusPlayActive = false,
                        drawnPlayableCardId = null,
                        pendingActorSeat = null,
                        currentSeat = nextSeat,
                        maxSevenStackThisRound = nextMaxRound,
                        maxSevenStackThisMatch = nextMaxMatch,
                        lastEvent = HaftKhabisLastEvent(
                            kind = if (armedTakKart) HaftKhabisEventKind.TAK_KART_DECLARED else HaftKhabisEventKind.SEVEN_STACKED,
                            actorSeat = seat,
                            targetSeat = nextSeat,
                            detailValue = newPenalty,
                        ),
                        lastPlayedBySeat = seat,
                        stateVersion = state.stateVersion + 1L,
                    ),
                )
            }

            HaftKhabisRank.TWO -> {
                if (state.seatCount == 2) {
                    // 2-player match: automatically force the single opponent to draw 1 card
                    val opponentSeat = (seat + 1) % 2
                    val (afterDrawPlayers, newStock, trimmedDiscard, reshuffled) = drawCardsForSeat(
                        players = updatedPlayers,
                        targetSeat = opponentSeat,
                        count = 1,
                        stock = state.drawStock,
                        discard = newDiscard,
                        rng = rng,
                    )
                    val creditedPlayers = afterDrawPlayers.map { p ->
                        if (p.seat == seat) p.copy(twosTargeted = p.twosTargeted + 1) else p
                    }
                    HaftKhabisMoveResult.Accepted(
                        state.copy(
                            players = creditedPlayers,
                            drawStock = newStock,
                            discardPile = trimmedDiscard,
                            activeSuit = card.suit,
                            pendingDrawPenalty = 0,
                            bonusPlayActive = false,
                            drawnPlayableCardId = null,
                            pendingActorSeat = null,
                            currentSeat = opponentSeat,
                            lastEvent = HaftKhabisLastEvent(
                                kind = if (reshuffled) HaftKhabisEventKind.STOCK_RESHUFFLED else HaftKhabisEventKind.TWO_TARGETED,
                                actorSeat = seat,
                                targetSeat = opponentSeat,
                                detailValue = 1,
                            ),
                            lastPlayedBySeat = seat,
                            stateVersion = state.stateVersion + 1L,
                            shuffleCounter = state.shuffleCounter + if (reshuffled) 1 else 0,
                        ),
                    )
                } else {
                    // 3–5 players: let actor pick ANY opponent to draw 1 card!
                    HaftKhabisMoveResult.Accepted(
                        state.copy(
                            players = updatedPlayers,
                            phase = HaftKhabisPhase.CHOOSE_TARGET,
                            discardPile = newDiscard,
                            activeSuit = card.suit,
                            pendingDrawPenalty = 0,
                            bonusPlayActive = false,
                            drawnPlayableCardId = null,
                            pendingActorSeat = seat,
                            lastEvent = HaftKhabisLastEvent(
                                kind = if (armedTakKart) HaftKhabisEventKind.TAK_KART_DECLARED else HaftKhabisEventKind.NONE,
                                actorSeat = seat,
                            ),
                            lastPlayedBySeat = seat,
                            stateVersion = state.stateVersion + 1L,
                        ),
                    )
                }
            }

            HaftKhabisRank.EIGHT -> {
                // Bonus play: stay on actor's turn with bonusPlayActive = true!
                HaftKhabisMoveResult.Accepted(
                    state.copy(
                        players = updatedPlayers,
                        discardPile = newDiscard,
                        activeSuit = card.suit,
                        pendingDrawPenalty = 0,
                        bonusPlayActive = true,
                        drawnPlayableCardId = null,
                        pendingActorSeat = null,
                        currentSeat = seat,
                        lastEvent = HaftKhabisLastEvent(
                            kind = HaftKhabisEventKind.EIGHT_BONUS,
                            actorSeat = seat,
                        ),
                        lastPlayedBySeat = seat,
                        stateVersion = state.stateVersion + 1L,
                    ),
                )
            }

            HaftKhabisRank.TEN -> {
                val reversedDirection = -state.direction
                // In 2-player mode, reversing direction acts as a Skip (actor goes again)
                val nextSeat = if (state.seatCount == 2) {
                    seat
                } else {
                    val n = state.seatCount
                    ((seat + reversedDirection) % n + n) % n
                }
                HaftKhabisMoveResult.Accepted(
                    state.copy(
                        players = updatedPlayers,
                        discardPile = newDiscard,
                        activeSuit = card.suit,
                        direction = reversedDirection,
                        pendingDrawPenalty = 0,
                        bonusPlayActive = false,
                        drawnPlayableCardId = null,
                        pendingActorSeat = null,
                        currentSeat = nextSeat,
                        lastEvent = HaftKhabisLastEvent(
                            kind = HaftKhabisEventKind.TEN_REVERSED,
                            actorSeat = seat,
                            detailValue = reversedDirection,
                        ),
                        lastPlayedBySeat = seat,
                        stateVersion = state.stateVersion + 1L,
                    ),
                )
            }

            HaftKhabisRank.ACE -> {
                val skippedSeat = state.nextSeatFrom(seat, 1)
                val nextSeat = state.nextSeatFrom(seat, 2)
                HaftKhabisMoveResult.Accepted(
                    state.copy(
                        players = updatedPlayers,
                        discardPile = newDiscard,
                        activeSuit = card.suit,
                        pendingDrawPenalty = 0,
                        bonusPlayActive = false,
                        drawnPlayableCardId = null,
                        pendingActorSeat = null,
                        currentSeat = nextSeat,
                        lastEvent = HaftKhabisLastEvent(
                            kind = HaftKhabisEventKind.ACE_SKIPPED,
                            actorSeat = seat,
                            targetSeat = skippedSeat,
                        ),
                        lastPlayedBySeat = seat,
                        stateVersion = state.stateVersion + 1L,
                    ),
                )
            }

            HaftKhabisRank.JACK -> {
                // Wild Jack: open 4-Suit Picker
                HaftKhabisMoveResult.Accepted(
                    state.copy(
                        players = updatedPlayers,
                        phase = HaftKhabisPhase.CHOOSE_SUIT,
                        discardPile = newDiscard,
                        activeSuit = card.suit,
                        pendingDrawPenalty = 0,
                        bonusPlayActive = false,
                        drawnPlayableCardId = null,
                        pendingActorSeat = seat,
                        lastEvent = HaftKhabisLastEvent(
                            kind = if (armedTakKart) HaftKhabisEventKind.TAK_KART_DECLARED else HaftKhabisEventKind.NONE,
                            actorSeat = seat,
                        ),
                        lastPlayedBySeat = seat,
                        stateVersion = state.stateVersion + 1L,
                    ),
                )
            }

            else -> {
                val nextSeat = state.nextSeatFrom(seat, 1)
                HaftKhabisMoveResult.Accepted(
                    state.copy(
                        players = updatedPlayers,
                        discardPile = newDiscard,
                        activeSuit = card.suit,
                        pendingDrawPenalty = 0,
                        bonusPlayActive = false,
                        drawnPlayableCardId = null,
                        pendingActorSeat = null,
                        currentSeat = nextSeat,
                        lastEvent = if (armedTakKart) {
                            HaftKhabisLastEvent(kind = HaftKhabisEventKind.TAK_KART_DECLARED, actorSeat = seat)
                        } else {
                            HaftKhabisLastEvent()
                        },
                        lastPlayedBySeat = seat,
                        stateVersion = state.stateVersion + 1L,
                    ),
                )
            }
        }
    }

    private fun handleDrawFromStock(
        state: HaftKhabisMatchState,
        seat: Int,
        rng: Random,
    ): HaftKhabisMoveResult {
        if (state.phase != HaftKhabisPhase.PLAYING) {
            return HaftKhabisMoveResult.Rejected("Cannot draw right now.", "در این مرحله نمی‌توان کارت کشید.")
        }
        if (state.currentSeat != seat) {
            return HaftKhabisMoveResult.Rejected("It is not your turn.", "نوبت شما نیست.")
        }
        if (state.bonusPlayActive) {
            return HaftKhabisMoveResult.Rejected(
                "Tap End Bonus to finish your 8 bonus turn without drawing.",
                "برای پایان نوبت جایزه ۸، دکمه «پایان جایزه» را بزنید.",
            )
        }
        if (state.drawnPlayableCardId != null) {
            return HaftKhabisMoveResult.Rejected(
                "You already drew a card — play it or pass your turn.",
                "شما یک کارت کشیده‌اید؛ آن را بازی کنید یا نوبت را رد کنید.",
            )
        }

        val penalty = state.pendingDrawPenalty
        val drawCount = if (penalty > 0) penalty else 1
        val (updatedPlayers, newStock, trimmedDiscard, reshuffled) = drawCardsForSeat(
            players = state.players,
            targetSeat = seat,
            count = drawCount,
            stock = state.drawStock,
            discard = state.discardPile,
            rng = rng,
        )

        if (penalty > 0) {
            val trackedPlayers = updatedPlayers.map { p ->
                if (p.seat == seat) {
                    p.copy(maxSevenPenaltySurvived = maxOf(p.maxSevenPenaltySurvived, penalty))
                } else {
                    p
                }
            }
            val nextSeat = state.nextSeatFrom(seat, 1)
            return HaftKhabisMoveResult.Accepted(
                state.copy(
                    players = trackedPlayers,
                    drawStock = newStock,
                    discardPile = trimmedDiscard,
                    pendingDrawPenalty = 0,
                    bonusPlayActive = false,
                    drawnPlayableCardId = null,
                    currentSeat = nextSeat,
                    lastEvent = HaftKhabisLastEvent(
                        kind = HaftKhabisEventKind.SEVEN_PENALTY_DRAWN,
                        actorSeat = seat,
                        detailValue = penalty,
                    ),
                    stateVersion = state.stateVersion + 1L,
                    shuffleCounter = state.shuffleCounter + if (reshuffled) 1 else 0,
                ),
            )
        }

        // Standard 1-card draw: check if the drawn card is immediately playable
        val beforeIds = state.playerAt(seat)?.hand?.map { it.id }?.toSet().orEmpty()
        val afterHand = updatedPlayers.getOrNull(seat)?.hand.orEmpty()
        val drawnCard = afterHand.firstOrNull { it.id !in beforeIds }
        val top = trimmedDiscard.lastOrNull()
        val canPlayDrawn = drawnCard != null && top != null && isCardPlayable(
            state.copy(pendingDrawPenalty = 0, bonusPlayActive = false),
            drawnCard,
            top,
        )

        return if (canPlayDrawn) {
            HaftKhabisMoveResult.Accepted(
                state.copy(
                    players = updatedPlayers,
                    drawStock = newStock,
                    discardPile = trimmedDiscard,
                    drawnPlayableCardId = drawnCard.id,
                    lastEvent = if (reshuffled) {
                        HaftKhabisLastEvent(kind = HaftKhabisEventKind.STOCK_RESHUFFLED, actorSeat = seat)
                    } else {
                        HaftKhabisLastEvent()
                    },
                    stateVersion = state.stateVersion + 1L,
                    shuffleCounter = state.shuffleCounter + if (reshuffled) 1 else 0,
                ),
            )
        } else {
            val nextSeat = state.nextSeatFrom(seat, 1)
            HaftKhabisMoveResult.Accepted(
                state.copy(
                    players = updatedPlayers,
                    drawStock = newStock,
                    discardPile = trimmedDiscard,
                    drawnPlayableCardId = null,
                    currentSeat = nextSeat,
                    lastEvent = if (reshuffled) {
                        HaftKhabisLastEvent(kind = HaftKhabisEventKind.STOCK_RESHUFFLED, actorSeat = seat)
                    } else {
                        HaftKhabisLastEvent()
                    },
                    stateVersion = state.stateVersion + 1L,
                    shuffleCounter = state.shuffleCounter + if (reshuffled) 1 else 0,
                ),
            )
        }
    }

    private fun handlePassAfterDraw(state: HaftKhabisMatchState, seat: Int): HaftKhabisMoveResult {
        if (state.phase != HaftKhabisPhase.PLAYING || state.currentSeat != seat || state.drawnPlayableCardId == null) {
            return HaftKhabisMoveResult.Rejected("Cannot pass right now.", "الان نمی‌توان نوبت را رد کرد.")
        }
        return HaftKhabisMoveResult.Accepted(
            state.copy(
                drawnPlayableCardId = null,
                currentSeat = state.nextSeatFrom(seat, 1),
                stateVersion = state.stateVersion + 1L,
            ),
        )
    }

    private fun handleEndBonusPlay(state: HaftKhabisMatchState, seat: Int): HaftKhabisMoveResult {
        if (state.phase != HaftKhabisPhase.PLAYING || state.currentSeat != seat || !state.bonusPlayActive) {
            return HaftKhabisMoveResult.Rejected("No active bonus play to end.", "نوبت جایزه‌ای فعال نیست.")
        }
        return HaftKhabisMoveResult.Accepted(
            state.copy(
                bonusPlayActive = false,
                drawnPlayableCardId = null,
                currentSeat = state.nextSeatFrom(seat, 1),
                stateVersion = state.stateVersion + 1L,
            ),
        )
    }

    private fun handleChooseSuit(
        state: HaftKhabisMatchState,
        seat: Int,
        suit: HaftKhabisSuit,
    ): HaftKhabisMoveResult {
        if (state.phase != HaftKhabisPhase.CHOOSE_SUIT || state.pendingActorSeat != seat) {
            return HaftKhabisMoveResult.Rejected("Not waiting for your suit choice.", "نوبت انتخاب خال نیست.")
        }
        val nextSeat = state.nextSeatFrom(seat, 1)
        return HaftKhabisMoveResult.Accepted(
            state.copy(
                phase = HaftKhabisPhase.PLAYING,
                activeSuit = suit,
                pendingActorSeat = null,
                currentSeat = nextSeat,
                lastEvent = HaftKhabisLastEvent(
                    kind = HaftKhabisEventKind.JACK_SUIT_CHANGED,
                    actorSeat = seat,
                    chosenSuit = suit,
                ),
                stateVersion = state.stateVersion + 1L,
            ),
        )
    }

    private fun handleChooseTarget(
        state: HaftKhabisMatchState,
        seat: Int,
        targetSeat: Int,
        rng: Random,
    ): HaftKhabisMoveResult {
        if (state.phase != HaftKhabisPhase.CHOOSE_TARGET || state.pendingActorSeat != seat) {
            return HaftKhabisMoveResult.Rejected("Not waiting for a target choice.", "نوبت انتخاب حریف نیست.")
        }
        if (targetSeat == seat || targetSeat !in 0 until state.seatCount) {
            return HaftKhabisMoveResult.Rejected("Choose a valid opponent.", "یک حریف معتبر انتخاب کنید.")
        }
        val (afterDrawPlayers, newStock, trimmedDiscard, reshuffled) = drawCardsForSeat(
            players = state.players,
            targetSeat = targetSeat,
            count = 1,
            stock = state.drawStock,
            discard = state.discardPile,
            rng = rng,
        )
        val creditedPlayers = afterDrawPlayers.map { p ->
            if (p.seat == seat) p.copy(twosTargeted = p.twosTargeted + 1) else p
        }
        val nextSeat = state.nextSeatFrom(seat, 1)
        return HaftKhabisMoveResult.Accepted(
            state.copy(
                players = creditedPlayers,
                phase = HaftKhabisPhase.PLAYING,
                drawStock = newStock,
                discardPile = trimmedDiscard,
                pendingActorSeat = null,
                currentSeat = nextSeat,
                lastEvent = HaftKhabisLastEvent(
                    kind = HaftKhabisEventKind.TWO_TARGETED,
                    actorSeat = seat,
                    targetSeat = targetSeat,
                    detailValue = 1,
                ),
                stateVersion = state.stateVersion + 1L,
                shuffleCounter = state.shuffleCounter + if (reshuffled) 1 else 0,
            ),
        )
    }

    private fun handleDeclareTakKart(state: HaftKhabisMatchState, seat: Int): HaftKhabisMoveResult {
        if (!canDeclareTakKart(state, seat)) {
            return HaftKhabisMoveResult.Rejected(
                "Call Last Card (Tak-Kart!) when holding 2 cards on your turn or 1 card.",
                "اعلام «تک‌کارت!» هنگام داشتن ۲ کارت در نوبت خود یا ۱ کارت فعال است.",
            )
        }
        val updatedPlayers = state.players.map { p ->
            if (p.seat != seat) p
            else if (p.hand.size == 2) p.copy(takKartArmed = true)
            else p.copy(takKartDeclared = true, takKartVulnerable = false, takKartArmed = false)
        }
        return HaftKhabisMoveResult.Accepted(
            state.copy(
                players = updatedPlayers,
                lastEvent = HaftKhabisLastEvent(
                    kind = HaftKhabisEventKind.TAK_KART_DECLARED,
                    actorSeat = seat,
                ),
                stateVersion = state.stateVersion + 1L,
            ),
        )
    }

    private fun handleCatchTakKart(
        state: HaftKhabisMatchState,
        catcherSeat: Int,
        targetSeat: Int,
        rng: Random,
    ): HaftKhabisMoveResult {
        if (state.phase == HaftKhabisPhase.ROUND_SUMMARY || state.phase == HaftKhabisPhase.MATCH_OVER) {
            return HaftKhabisMoveResult.Rejected(
                "The round has already ended.",
                "این دور به پایان رسیده است.",
            )
        }
        if (state.playerAt(catcherSeat) == null) {
            return HaftKhabisMoveResult.Rejected("Invalid player.", "بازیکن نامعتبر است.")
        }
        if (catcherSeat == targetSeat) {
            return HaftKhabisMoveResult.Rejected("You cannot catch yourself.", "نمی‌توانید مچ خودتان را بگیرید.")
        }
        val target = state.playerAt(targetSeat)
            ?: return HaftKhabisMoveResult.Rejected("Invalid player.", "بازیکن نامعتبر است.")
        if (catchableTargets(state, catcherSeat).none { it.seat == targetSeat }) {
            return HaftKhabisMoveResult.Rejected(
                "${target.name} is already safe!",
                "${target.name} قبلاً تک‌کارت را اعلام کرده است!",
            )
        }

        val (afterDrawPlayers, newStock, trimmedDiscard, reshuffled) = drawCardsForSeat(
            players = state.players,
            targetSeat = targetSeat,
            count = HaftKhabisMatchState.TAK_KART_CATCH_PENALTY,
            stock = state.drawStock,
            discard = state.discardPile,
            rng = rng,
        )
        val creditedPlayers = afterDrawPlayers.map { p ->
            if (p.seat == catcherSeat) p.copy(catchesMade = p.catchesMade + 1) else p
        }
        return HaftKhabisMoveResult.Accepted(
            state.copy(
                players = creditedPlayers,
                drawStock = newStock,
                discardPile = trimmedDiscard,
                lastEvent = HaftKhabisLastEvent(
                    kind = HaftKhabisEventKind.TAK_KART_CAUGHT,
                    actorSeat = catcherSeat,
                    targetSeat = targetSeat,
                    detailValue = HaftKhabisMatchState.TAK_KART_CATCH_PENALTY,
                ),
                stateVersion = state.stateVersion + 1L,
                shuffleCounter = state.shuffleCounter + if (reshuffled) 1 else 0,
            ),
        )
    }

    private fun handleNextRound(state: HaftKhabisMatchState, rng: Random): HaftKhabisMoveResult {
        if (state.phase != HaftKhabisPhase.ROUND_SUMMARY) {
            return HaftKhabisMoveResult.Rejected("Round is not finished yet.", "دور فعلی هنوز تمام نشده است.")
        }
        val nextStart = state.lastRoundSummary?.winnerSeat ?: ((state.roundNumber) % state.seatCount)
        return HaftKhabisMoveResult.Accepted(
            dealRound(state, roundNumber = state.roundNumber + 1, startingSeat = nextStart, rng = rng),
        )
    }

    private fun finishRound(
        state: HaftKhabisMatchState,
        winnerSeat: Int,
        winningCardId: String,
    ): HaftKhabisMatchState {
        val roundPenalties = state.players.map { p ->
            if (p.seat == winnerSeat) 0 else p.hand.sumOf { it.penaltyPoints }
        }
        val updatedPlayers = state.players.map { p ->
            p.copy(
                totalPoints = p.totalPoints + roundPenalties[p.seat],
                roundsWon = p.roundsWon + if (p.seat == winnerSeat) 1 else 0,
                takKartArmed = false,
                takKartDeclared = false,
                takKartVulnerable = false,
            )
        }
        val totalsAfter = updatedPlayers.map { it.totalPoints }
        val summary = HaftKhabisRoundSummary(
            roundNumber = state.roundNumber,
            winnerSeat = winnerSeat,
            roundPenalties = roundPenalties,
            totalsAfter = totalsAfter,
            winningCardId = winningCardId,
            maxSevenStackReached = state.maxSevenStackThisRound,
        )

        val matchFinished = when (state.rules.matchMode) {
            HaftKhabisMatchMode.SINGLE_ROUND -> true
            HaftKhabisMatchMode.POINTS_100, HaftKhabisMatchMode.POINTS_200 ->
                totalsAfter.any { it >= state.rules.targetPoints }
        }

        val finalWinnerSeat = if (!matchFinished) {
            null
        } else if (state.rules.matchMode == HaftKhabisMatchMode.SINGLE_ROUND) {
            winnerSeat
        } else {
            updatedPlayers.sortedWith(
                compareBy<HaftKhabisPlayer> { it.totalPoints }
                    .thenByDescending { it.roundsWon }
                    .thenBy { it.seat },
            ).firstOrNull()?.seat ?: winnerSeat
        }

        return state.copy(
            players = updatedPlayers,
            phase = if (matchFinished) HaftKhabisPhase.MATCH_OVER else HaftKhabisPhase.ROUND_SUMMARY,
            roundHistory = state.roundHistory + summary,
            lastRoundSummary = summary,
            winnerSeat = finalWinnerSeat,
            stateVersion = state.stateVersion + 1L,
        )
    }

    private data class DrawResult(
        val players: List<HaftKhabisPlayer>,
        val stock: List<HaftKhabisCard>,
        val discard: List<HaftKhabisCard>,
        val reshuffled: Boolean,
    )

    private fun drawCardsForSeat(
        players: List<HaftKhabisPlayer>,
        targetSeat: Int,
        count: Int,
        stock: List<HaftKhabisCard>,
        discard: List<HaftKhabisCard>,
        rng: Random,
    ): DrawResult {
        val mutableStock = stock.toMutableList()
        var mutableDiscard = discard
        var reshuffled = false
        val drawn = mutableListOf<HaftKhabisCard>()

        repeat(count) {
            if (mutableStock.isEmpty() && mutableDiscard.size > 1) {
                val top = mutableDiscard.last()
                val recycled = mutableDiscard.dropLast(1).shuffled(rng)
                mutableStock.addAll(recycled)
                mutableDiscard = listOf(top)
                reshuffled = true
            }
            if (mutableStock.isNotEmpty()) {
                drawn.add(mutableStock.removeAt(0))
            }
        }

        val updatedPlayers = players.map { p ->
            if (p.seat != targetSeat) {
                p
            } else {
                val newHand = (p.hand + drawn).sortedWith(
                    compareBy<HaftKhabisCard> { it.suit.ordinal }.thenBy { it.rank.sortOrder },
                )
                p.copy(
                    hand = newHand,
                    takKartArmed = false,
                    takKartDeclared = if (newHand.size == 1) p.takKartDeclared else false,
                    takKartVulnerable = if (newHand.size == 1) p.takKartVulnerable else false,
                )
            }
        }

        return DrawResult(
            players = updatedPlayers,
            stock = mutableStock.toList(),
            discard = mutableDiscard,
            reshuffled = reshuffled,
        )
    }
}

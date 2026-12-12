package com.example.games.shelem.engine

import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemDeck
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPlay
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemSuit
import kotlin.random.Random

/**
 * Everything a bot is allowed to know. This deliberately reads only public
 * information plus the bot's own hand:
 *  - cards already played / revealed
 *  - voids inferred from failing to follow suit
 *  - hand sizes
 *  - the bot's own cards
 *
 * Face-down discard cards are unknown to the defending team. The hard bot
 * samples those cards rather than looking at the real discard pile.
 */
data class ShelemBotKnowledge(
    val botSeat: Int,
    val botTeam: Int,
    val ownHand: List<ShelemCard>,
    val handSizes: Map<Int, Int>,
    val voids: Map<Int, Set<ShelemSuit>>,
    val knownCardIds: Set<String>,
    val unseenCards: List<ShelemCard>,
    val hiddenDiscardCount: Int,
    val discardKnownToBot: Boolean,
) {
    val ownHandIds: Set<String> = ownHand.map { it.id }.toSet()

    fun isVoid(seat: Int, suit: ShelemSuit): Boolean =
        voids[seat]?.contains(suit) == true

    /**
     * Build one complete world consistent with the bot's information.
     * The sampled world is only used for perfect-information Monte Carlo
     * rollouts; the real decision code never reads another player's hand.
     */
    fun sampleWorld(state: ShelemMatchState, random: Random): ShelemMatchState? {
        val seats = state.players.map { it.seat }
        val otherSeats = seats.filter { it != botSeat }
        val deadKnown = if (discardKnownToBot) state.discard else emptyList()
        val deadCount = if (discardKnownToBot) 0 else hiddenDiscardCount

        val pool = unseenCards.toMutableList()
        var deadCards = deadKnown.toMutableList()

        var attempt = 0
        while (attempt < 160) {
            attempt++
            val shuffled = pool.shuffled(random).toMutableList()
            val candidateDead = if (deadCount > 0) {
                val dead = shuffled.take(deadCount).toList()
                shuffled.subList(0, deadCount).clear()
                dead
            } else {
                emptyList()
            }
            val assignments = mutableMapOf<Int, MutableList<ShelemCard>>()
            var cursor = 0
            var valid = true
            for (seat in otherSeats) {
                val size = handSizes[seat] ?: 0
                if (cursor + size > shuffled.size) {
                    valid = false
                    break
                }
                val hand = shuffled.subList(cursor, cursor + size).toMutableList()
                cursor += size
                val seatVoids = voids[seat].orEmpty()
                if (hand.any { card -> card.suit != null && card.suit in seatVoids }) {
                    valid = false
                    break
                }
                assignments[seat] = hand
            }
            if (!valid || cursor != shuffled.size) continue

            val worldDead = if (discardKnownToBot) deadCards else candidateDead
            val rebuiltCaptured = rebuildCaptured(state, worldDead)
            val sampledPlayers = state.players.map { player ->
                when {
                    player.seat == botSeat -> player.copy(
                        hand = ownHand,
                        captured = rebuiltCaptured[player.seat].orEmpty(),
                    )
                    else -> player.copy(
                        hand = assignments[player.seat].orEmpty(),
                        captured = rebuiltCaptured[player.seat].orEmpty(),
                    )
                }
            }
            return state.copy(
                players = sampledPlayers,
                widow = emptyList(),
                discard = worldDead.toList(),
                log = emptyList(),
                lastRoundSummary = null,
            )
        }
        return null
    }

    /**
     * Determinization used for bidding. We only fix the bot's hand; every
     * other card is assigned randomly with normal hand sizes. No live state
     * from opponents is consulted.
     */
    fun sampleBiddingWorld(
        state: ShelemMatchState,
        random: Random,
        declarerSeat: Int = botSeat,
    ): ShelemMatchState {
        val rules = state.rules
        val deck = ShelemDeck.cardsFor(rules)
            .filterNot { it.id in ownHandIds }
            .shuffled(random)
            .toMutableList()
        val players = state.players.map { player ->
            when (player.seat) {
                botSeat -> player.copy(
                    hand = ownHand,
                    captured = emptyList(),
                    teamId = if (player.seat == declarerSeat || state.partnerSeat == player.seat) 0 else 1,
                )
                else -> {
                    val hand = deck.take(rules.cardsPerPlayer)
                    repeat(hand.size) {
                        if (deck.isNotEmpty()) deck.removeAt(0)
                    }
                    player.copy(
                        hand = hand,
                        captured = emptyList(),
                        teamId = if (player.seat == declarerSeat || state.partnerSeat == player.seat) 0 else 1,
                    )
                }
            }
        }
        return state.copy(
            players = players,
            declarerSeat = declarerSeat,
            widow = emptyList(),
            discard = emptyList(),
            currentTrick = null,
            lastTrick = null,
            completedTricks = emptyList(),
            forcedPlays = emptyList(),
            trumpSuit = null,
            trumpEstablished = false,
            firstLeadPending = false,
            phase = com.example.games.shelem.model.ShelemPhase.PLAYING,
            currentSeat = declarerSeat,
            log = emptyList(),
        )
    }

    private fun rebuildCaptured(
        state: ShelemMatchState,
        sampledDeadCards: List<ShelemCard>,
    ): Map<Int, List<ShelemCard>> {
        val captured = mutableMapOf<Int, MutableList<ShelemCard>>()
        state.players.forEach { captured[it.seat] = mutableListOf() }
        state.completedTricks.forEach { trick ->
            trick.winnerSeat?.let { winner ->
                captured.getOrPut(winner) { mutableListOf() }.addAll(trick.plays.map { it.card })
            }
        }
        val declarerSeat = state.declarerSeat
        if (declarerSeat != null) {
            captured.getOrPut(declarerSeat) { mutableListOf() }.addAll(
                state.forcedPlays.map { it.card },
            )
            captured.getOrPut(declarerSeat) { mutableListOf() }.addAll(sampledDeadCards)
        }
        return captured.mapValues { it.value.toList() }
    }

    companion object {
        fun fromState(state: ShelemMatchState, seat: Int): ShelemBotKnowledge {
            val bot = state.playerAt(seat)
                ?: return ShelemBotKnowledge(
                    botSeat = seat,
                    botTeam = 0,
                    ownHand = emptyList(),
                    handSizes = emptyMap(),
                    voids = emptyMap(),
                    knownCardIds = emptySet(),
                    unseenCards = emptyList(),
                    hiddenDiscardCount = 0,
                    discardKnownToBot = false,
                )
            val botTeam = bot.teamId
            val known = mutableSetOf<String>()
            known += bot.hand.map { it.id }
            state.completedTricks.forEach { trick ->
                trick.plays.forEach { known += it.card.id }
            }
            state.currentTrick?.plays?.forEach { known += it.card.id }
            state.forcedPlays.forEach { known += it.card.id }
            state.players.forEach { player ->
                player.revealedSingletonCardId?.let { known += it }
            }

            // Only the declarer sees the face-down bury. A partner shares the
            // contract but not the hidden widow exchange.
            val discardKnown = state.declarerSeat == seat
            if (discardKnown) {
                known += state.discard.map { it.id }
            }

            val voids = mutableMapOf<Int, MutableSet<ShelemSuit>>()
            fun markTrick(trick: com.example.games.shelem.model.ShelemTrick) {
                if (trick.specialLead || trick.leadSuit == null) return
                val lead = trick.leadSuit
                // Jokers and the Barcode are trumps: following a trump-led
                // trick with a special is NOT a void in trump. Against any
                // other lead a special still proves a void in the led suit.
                val leadIsTrump = state.trumpSuit != null && state.trumpSuit == lead
                trick.plays.drop(1).forEach { play ->
                    val specialFollowsTrump = play.card.isSpecial && leadIsTrump
                    if (!specialFollowsTrump &&
                        (play.card.isSpecial || play.card.suit != lead)
                    ) {
                        voids.getOrPut(play.seat) { mutableSetOf() }.add(lead)
                    }
                }
            }
            state.completedTricks.forEach(::markTrick)
            state.currentTrick?.let(::markTrick)
            state.forcedPlays.forEach { forced ->
                forced.card.suit?.let { suit ->
                    voids.getOrPut(forced.seat) { mutableSetOf() }.add(suit)
                }
            }

            val deck = ShelemDeck.cardsFor(state.rules)
            val unseen = deck.filterNot { it.id in known }
            return ShelemBotKnowledge(
                botSeat = seat,
                botTeam = botTeam,
                ownHand = bot.hand,
                handSizes = state.players.associate { it.seat to it.hand.size },
                voids = voids.mapValues { it.value.toSet() },
                knownCardIds = known,
                unseenCards = unseen,
                hiddenDiscardCount = if (discardKnown) 0 else state.discard.size,
                discardKnownToBot = discardKnown,
            )
        }
    }
}

/** Shared public-card helper used by the medium bot and for lead safety. */
internal fun ShelemBotKnowledge.knownVoidSeatsFor(suit: ShelemSuit): Set<Int> =
    voids.filterValues { suit in it }.keys

internal fun ShelemBotKnowledge.cardsOfSuitRemaining(suit: ShelemSuit): Int =
    unseenCards.count { it.suit == suit }

internal fun ShelemBotKnowledge.remainingSpecialCount(): Int =
    unseenCards.count { it.isSpecial }

internal fun ShelemPlay.isSameLeadSuit(lead: ShelemSuit?): Boolean =
    lead != null && card.suit == lead

internal fun ShelemPlayer.hasCardsIn(suit: ShelemSuit): Boolean =
    hand.any { it.suit == suit }

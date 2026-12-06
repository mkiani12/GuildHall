package com.example.games.mars.engine

import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCardSpec
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.model.MarsLogCategory
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsTag

/**
 * Single played project or red event card in a player's tableau history, annotated with
 * generation played (when present in telemetry logs) and chronological play order.
 */
data class MarsPlayedCardHistoryItem(
    val cardId: String,
    val spec: MarsCardSpec,
    val generationPlayed: Int?,
    val isEvent: Boolean,
    val storedResources: Int,
    val sequenceOrder: Int,
)

/**
 * Complete snapshot of a single player's played cards, red events, corporation tags, and
 * active tag counts (Jovian, Earth, Building, Science, Space, Power, Plant, Microbe, Animal, City, Event).
 */
data class MarsPlayerTableauSnapshot(
    val playerId: String,
    val corporationId: String,
    val corporationTags: List<MarsTag>,
    val activeTagCounts: Map<MarsTag, Int>,
    val eventCount: Int,
    val totalActiveTags: Int,
    val totalPlayedCards: Int,
    val playedCardsHistory: List<MarsPlayedCardHistoryItem>,
) {
    fun countForTag(tag: MarsTag): Int =
        if (tag == MarsTag.EVENT) eventCount else (activeTagCounts[tag] ?: 0)

    fun nonZeroTags(): List<Pair<MarsTag, Int>> = buildList {
        MarsTableauIntelHelper.TABLEAU_TAGS.forEach { tag ->
            val count = activeTagCounts[tag] ?: 0
            if (count > 0) add(tag to count)
        }
        if (eventCount > 0) add(MarsTag.EVENT to eventCount)
    }

    fun allTagCounts(): List<Pair<MarsTag, Int>> =
        MarsTag.entries.map { tag -> tag to countForTag(tag) }

    fun corporationProvidesTag(tag: MarsTag): Boolean =
        tag in corporationTags

    fun cardsContributingTag(tag: MarsTag): List<MarsPlayedCardHistoryItem> =
        if (tag == MarsTag.EVENT) {
            playedCardsHistory.filter { it.isEvent }
        } else {
            playedCardsHistory.filter { !it.isEvent && tag in it.spec.tags }
        }
}

/**
 * Pure engine helper computing played-card histories, per-tag counts, and table-wide tag totals
 * consistently across Action, Draft, Research Buy, and HUD views.
 */
object MarsTableauIntelHelper {

    /**
     * Ongoing tableau tags (excludes [MarsTag.EVENT] because Red Events are turned face-down after play
     * and only count toward [MarsPlayerState.playedEventIds] / Event tag count per TM rules).
     */
    val TABLEAU_TAGS: List<MarsTag> = MarsTag.entries.filter { it != MarsTag.EVENT }

    fun buildPlayerSnapshot(
        state: MarsMatchState,
        player: MarsPlayerState,
    ): MarsPlayerTableauSnapshot {
        val corpSpec = MarsCorpCatalog.get(player.corporationId)
        val activeTagCounts = TABLEAU_TAGS.associateWith { tag ->
            MarsRulesEngine.countPlayerTags(player, tag, includeEvents = false)
        }
        val eventCount = player.playedEventIds.size

        val logOccurrencesByCard = mutableMapOf<String, ArrayDeque<Pair<Int, Int>>>()
        state.structuredLog.forEachIndexed { idx, entry ->
            if (entry.category == MarsLogCategory.CARD_PLAYED && entry.actorPlayerId == player.id) {
                val cid = entry.cardId
                if (!cid.isNullOrBlank()) {
                    val queue = logOccurrencesByCard.getOrPut(cid) { ArrayDeque() }
                    queue.addLast(entry.generation.takeIf { it > 0 }?.let { it to idx } ?: (1 to idx))
                }
            }
        }

        val combined = buildList {
            player.playedCardIds.forEach { add(it to false) }
            player.playedEventIds.forEach { add(it to true) }
        }

        val items = combined.mapIndexedNotNull { fallbackIdx, (cid, isEvent) ->
            val spec = MarsCardCatalog.get(cid) ?: return@mapIndexedNotNull null
            val logged = logOccurrencesByCard[cid]?.removeFirstOrNull()
            MarsPlayedCardHistoryItem(
                cardId = cid,
                spec = spec,
                generationPlayed = logged?.first,
                isEvent = isEvent,
                storedResources = player.cardResources[cid] ?: 0,
                sequenceOrder = logged?.second ?: (10_000 + fallbackIdx),
            )
        }.sortedBy { it.sequenceOrder }

        return MarsPlayerTableauSnapshot(
            playerId = player.id,
            corporationId = player.corporationId,
            corporationTags = corpSpec.tags,
            activeTagCounts = activeTagCounts,
            eventCount = eventCount,
            totalActiveTags = activeTagCounts.values.sum(),
            totalPlayedCards = player.playedCardIds.size + player.playedEventIds.size,
            playedCardsHistory = items,
        )
    }

    fun tableWideTagCounts(state: MarsMatchState): Map<MarsTag, Int> =
        MarsTag.entries.associateWith { tag ->
            if (tag == MarsTag.EVENT) {
                state.players.sumOf { it.playedEventIds.size }
            } else {
                state.players.sumOf { MarsRulesEngine.countPlayerTags(it, tag, includeEvents = false) }
            }
        }
}

package com.example.games.catan.engine

import com.example.games.catan.model.CatanBuildingKind
import com.example.games.catan.model.CatanGameState
import com.example.games.catan.model.CatanPlayerState
import com.example.games.catan.model.CatanResource

enum class CatanMvpAwardKind {
    MASTER_HARVESTER,
    MASTER_TRADER,
    ROAD_ARCHITECT,
    ISLAND_WARLORD,
    METROPOLIS_BUILDER,
}

data class CatanVpBreakdown(
    val settlementsVp: Int,
    val citiesVp: Int,
    val longestRoadVp: Int,
    val largestArmyVp: Int,
    val hiddenDevVp: Int,
    val harborMasterVp: Int = 0,
) {
    val total: Int
        get() = settlementsVp + citiesVp + longestRoadVp + largestArmyVp + hiddenDevVp + harborMasterVp
}

data class CatanPlayerMatchStat(
    val player: CatanPlayerState,
    val rank: Int,
    val vpBreakdown: CatanVpBreakdown,
    val settlementsCount: Int,
    val citiesCount: Int,
    val roadsBuilt: Int,
    val longestRoadLength: Int,
    val harborsControlled: Int,
    val effectiveHarvestByResource: Map<CatanResource, Int>,
    val effectiveTotalHarvested: Int,
)

data class CatanMvpAward(
    val kind: CatanMvpAwardKind,
    val player: CatanPlayerState,
    val metricValue: Int,
)

data class CatanMatchSummaryReport(
    val winner: CatanPlayerState,
    val rankedStats: List<CatanPlayerMatchStat>,
    val islandHarvestByResource: Map<CatanResource, Int>,
    val winnerHarvestByResource: Map<CatanResource, Int>,
    val totalIslandHarvested: Int,
    val mvpAwards: List<CatanMvpAward>,
)

/**
 * Pure post-match analytics & MVP evaluator powering the vintage GuildHall
 * parchment victory celebration modal for Catan Classic.
 */
object CatanMatchAnalytics {

    fun buildReport(state: CatanGameState): CatanMatchSummaryReport {
        val rankedPlayers = CatanEngine.rankPlayers(state)
        val winner = rankedPlayers.firstOrNull() ?: state.activePlayer

        val stats = rankedPlayers.mapIndexed { idx, player ->
            val settlements = state.buildings.values.count {
                it.ownerId == player.id && it.kind == CatanBuildingKind.SETTLEMENT
            }
            val cities = state.buildings.values.count {
                it.ownerId == player.id && it.kind == CatanBuildingKind.CITY
            }
            val longestRoadVp = if (state.longestRoadHolderId == player.id) 2 else 0
            val largestArmyVp = if (state.largestArmyHolderId == player.id) 2 else 0
            val harborMasterVp = if (state.rules.harborMasterEnabled && state.harborMasterHolderId == player.id) 2 else 0
            val hiddenDevVp = player.hiddenVpCardCount()
            val roadLen = CatanEngine.longestRoadLengthForPlayer(state, player.id)
            val roadsBuilt = state.roads.values.count { it.ownerId == player.id }
            val harbors = CatanEngine.unlockedHarborsForPlayer(state, player.id).size

            // Prefer accumulated per-resource harvest counters; fall back to current hand
            // if a synthetic/legacy match state has zeroed harvest counters.
            val recordedSum = player.harvestedByResource.values.sum()
            val effectiveHarvest = if (recordedSum > 0) {
                CatanResource.entries.associateWith { res -> player.harvestedCount(res) }
            } else {
                CatanResource.entries.associateWith { res -> player.resourceCount(res) }
            }
            val effectiveTotal = maxOf(player.totalCardsHarvested, effectiveHarvest.values.sum())

            CatanPlayerMatchStat(
                player = player,
                rank = idx + 1,
                vpBreakdown = CatanVpBreakdown(
                    settlementsVp = settlements,
                    citiesVp = cities * 2,
                    longestRoadVp = longestRoadVp,
                    largestArmyVp = largestArmyVp,
                    hiddenDevVp = hiddenDevVp,
                    harborMasterVp = harborMasterVp,
                ),
                settlementsCount = settlements,
                citiesCount = cities,
                roadsBuilt = roadsBuilt,
                longestRoadLength = roadLen,
                harborsControlled = harbors,
                effectiveHarvestByResource = effectiveHarvest,
                effectiveTotalHarvested = effectiveTotal,
            )
        }

        val islandHarvest = CatanResource.entries.associateWith { res ->
            stats.sumOf { it.effectiveHarvestByResource[res] ?: 0 }
        }
        val winnerStat = stats.firstOrNull { it.player.id == winner.id } ?: stats.first()
        val totalIslandHarvested = islandHarvest.values.sum()

        val awards = buildList {
            // 1. Master Harvester (most resources harvested across the match)
            stats.maxByOrNull { it.effectiveTotalHarvested }
                ?.takeIf { it.effectiveTotalHarvested > 0 }
                ?.let {
                    add(CatanMvpAward(CatanMvpAwardKind.MASTER_HARVESTER, it.player, it.effectiveTotalHarvested))
                }

            // 2. Master Trader (most trades completed)
            stats.maxByOrNull { it.player.tradesCompleted }
                ?.takeIf { it.player.tradesCompleted > 0 }
                ?.let {
                    add(CatanMvpAward(CatanMvpAwardKind.MASTER_TRADER, it.player, it.player.tradesCompleted))
                }

            // 3. Road Architect (Longest Road holder or longest continuous road)
            val roadLeader = state.longestRoadHolderId
                ?.let { id -> stats.firstOrNull { it.player.id == id } }
                ?: stats.maxByOrNull { it.longestRoadLength }
            roadLeader?.takeIf { it.longestRoadLength > 0 }?.let {
                add(CatanMvpAward(CatanMvpAwardKind.ROAD_ARCHITECT, it.player, it.longestRoadLength))
            }

            // 4. Island Warlord (Largest Army holder or most Knights played)
            val armyLeader = state.largestArmyHolderId
                ?.let { id -> stats.firstOrNull { it.player.id == id } }
                ?: stats.maxByOrNull { it.player.knightsPlayed }
            armyLeader?.takeIf { it.player.knightsPlayed > 0 }?.let {
                add(CatanMvpAward(CatanMvpAwardKind.ISLAND_WARLORD, it.player, it.player.knightsPlayed))
            }

            // 5. Metropolis Builder (most Cities built)
            stats.maxByOrNull { it.citiesCount }
                ?.takeIf { it.citiesCount > 0 }
                ?.let {
                    add(CatanMvpAward(CatanMvpAwardKind.METROPOLIS_BUILDER, it.player, it.citiesCount))
                }
        }.take(4)

        return CatanMatchSummaryReport(
            winner = winner,
            rankedStats = stats,
            islandHarvestByResource = islandHarvest,
            winnerHarvestByResource = winnerStat.effectiveHarvestByResource,
            totalIslandHarvested = totalIslandHarvested,
            mvpAwards = awards,
        )
    }
}

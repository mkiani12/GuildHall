package com.example.games.deadofwinter.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAbilityKind
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState

/**
 * Pure, deterministic geographic atlas and tactical vision model for the Dead of Winter
 * fullscreen landscape Snowbound Town Map (`1600 x 900` logical coordinate space matching the
 * 16:9 illustrated winter town backdrop `img_dow_snowbound_town_map`).
 */
object DowSnowboundMapAtlas {
    const val MAP_WIDTH = 1600f
    const val MAP_HEIGHT = 900f
    const val MAP_ASPECT = MAP_WIDTH / MAP_HEIGHT

    const val COLONY_GATE_CAPACITY = 3

    enum class ThreatSeverity { SAFE, PRESSURED, OVERRUN_RISK }

    @Immutable
    data class NodePlacement(
        val locationId: String,
        val centerX: Float,
        val centerY: Float,
        val width: Float,
        val height: Float,
        val isColony: Boolean = false,
        val isExpansion: Boolean = false,
    ) {
        val left: Float get() = centerX - width * 0.5f
        val top: Float get() = centerY - height * 0.5f
        val right: Float get() = centerX + width * 0.5f
        val bottom: Float get() = centerY + height * 0.5f
        val center: Offset get() = Offset(centerX, centerY)
        val rect: Rect get() = Rect(left, top, right, bottom)
        val nx: Float get() = centerX / MAP_WIDTH
        val ny: Float get() = centerY / MAP_HEIGHT
    }

    @Immutable
    data class RoadLink(
        val fromId: String,
        val toId: String,
        val controlX: Float,
        val controlY: Float,
    )

    @Immutable
    data class ColonyGateVision(
        val gateIndex: Int,
        val zombies: Int,
        val barricades: Int,
        val severity: ThreatSeverity,
    ) {
        val isFull: Boolean get() = zombies + barricades >= COLONY_GATE_CAPACITY
        val isOverrunRisk: Boolean get() = zombies >= COLONY_GATE_CAPACITY
    }

    @Immutable
    data class LocationVision(
        val locationId: String,
        val zombies: Int,
        val zombieCapacity: Int,
        val barricades: Int,
        val noise: Int,
        val deckCount: Int,
        val specialZombies: Int,
        val bandits: Int,
        val occupantCount: Int,
        val survivorCapacity: Int,
        val severity: ThreatSeverity,
        val isLegalMoveTarget: Boolean,
        val hasFuelSafeMove: Boolean,
        val hasSafeAbilityMove: Boolean,
        val hasSelectedSurvivor: Boolean,
    )

    @Immutable
    data class MapVisionSnapshot(
        val placements: List<NodePlacement>,
        val placementById: Map<String, NodePlacement>,
        val roads: List<RoadLink>,
        val locationVisions: Map<String, LocationVision>,
        val colonyGates: List<ColonyGateVision>,
        val colonyTotalZombies: Int,
        val colonyTotalBarricades: Int,
        val colonyOverrunGateCount: Int,
        val selectedSurvivorLocationId: String?,
        val canSelectedSurvivorMove: Boolean,
        val viewerFuelItemId: String?,
        val fuelSafeMoveCount: Int,
        val legalMoveTargetIds: Set<String>,
    )

    // Coordinates aligned precisely to the snowbound clearings and central palisade compound of
    // `img_dow_snowbound_town_map.jpg`. Base sites use a 256-unit circular clearing medallion and
    // expansion sites fit the 188-unit backcountry clearings; every rect stays in bounds and
    // non-overlapping so the illustrated snow fields remain the hero of the map while tokens
    // inside each medallion stay fully visible.
    private val allNodeTemplates: Map<String, NodePlacement> = mapOf(
        DowBoard.COLONY_ID to NodePlacement(
            locationId = DowBoard.COLONY_ID,
            centerX = 800f,
            centerY = 450f,
            width = 400f,
            height = 320f,
            isColony = true,
        ),
        DowBoard.POLICE to NodePlacement(
            locationId = DowBoard.POLICE,
            centerX = 356f,
            centerY = 226f,
            width = 256f,
            height = 256f,
        ),
        DowBoard.HOSPITAL to NodePlacement(
            locationId = DowBoard.HOSPITAL,
            centerX = 800f,
            centerY = 148f,
            width = 256f,
            height = 256f,
        ),
        DowBoard.LIBRARY to NodePlacement(
            locationId = DowBoard.LIBRARY,
            centerX = 1244f,
            centerY = 226f,
            width = 256f,
            height = 256f,
        ),
        DowBoard.GAS to NodePlacement(
            locationId = DowBoard.GAS,
            centerX = 356f,
            centerY = 674f,
            width = 256f,
            height = 256f,
        ),
        DowBoard.GROCERY to NodePlacement(
            locationId = DowBoard.GROCERY,
            centerX = 800f,
            centerY = 752f,
            width = 256f,
            height = 256f,
        ),
        DowBoard.SCHOOL to NodePlacement(
            locationId = DowBoard.SCHOOL,
            centerX = 1244f,
            centerY = 674f,
            width = 256f,
            height = 256f,
        ),
        // Dynamic Long Night & Warring Colonies expansion sites tucked along the backcountry trails
        DowBoard.RAXXON to NodePlacement(
            locationId = DowBoard.RAXXON,
            centerX = 122f,
            centerY = 450f,
            width = 188f,
            height = 188f,
            isExpansion = true,
        ),
        DowBoard.BANDIT_HIDEOUT to NodePlacement(
            locationId = DowBoard.BANDIT_HIDEOUT,
            centerX = 1350f,
            centerY = 450f,
            width = 188f,
            height = 188f,
            isExpansion = true,
        ),
        DowBoard.GRAVEYARD to NodePlacement(
            locationId = DowBoard.GRAVEYARD,
            centerX = 474f,
            centerY = 450f,
            width = 188f,
            height = 188f,
            isExpansion = true,
        ),
        DowBoard.LONE_WOLF_DEN to NodePlacement(
            locationId = DowBoard.LONE_WOLF_DEN,
            centerX = 1126f,
            centerY = 450f,
            width = 188f,
            height = 188f,
            isExpansion = true,
        ),
    )

    private val roadCurves: List<RoadLink> = listOf(
        // Primary highways radiating from the central Colony compound
        RoadLink(DowBoard.COLONY_ID, DowBoard.POLICE, 596f, 344f),
        RoadLink(DowBoard.COLONY_ID, DowBoard.HOSPITAL, 800f, 294f),
        RoadLink(DowBoard.COLONY_ID, DowBoard.LIBRARY, 1004f, 344f),
        RoadLink(DowBoard.COLONY_ID, DowBoard.GAS, 596f, 556f),
        RoadLink(DowBoard.COLONY_ID, DowBoard.GROCERY, 800f, 606f),
        RoadLink(DowBoard.COLONY_ID, DowBoard.SCHOOL, 1004f, 556f),
        // Perimeter ring trails
        RoadLink(DowBoard.POLICE, DowBoard.GAS, 250f, 450f),
        RoadLink(DowBoard.LIBRARY, DowBoard.SCHOOL, 1350f, 450f),
        RoadLink(DowBoard.POLICE, DowBoard.HOSPITAL, 578f, 152f),
        RoadLink(DowBoard.HOSPITAL, DowBoard.LIBRARY, 1022f, 152f),
        RoadLink(DowBoard.GAS, DowBoard.GROCERY, 578f, 748f),
        RoadLink(DowBoard.GROCERY, DowBoard.SCHOOL, 1022f, 748f),
        // Expansion backcountry links
        RoadLink(DowBoard.RAXXON, DowBoard.POLICE, 174f, 314f),
        RoadLink(DowBoard.RAXXON, DowBoard.GAS, 174f, 586f),
        RoadLink(DowBoard.RAXXON, DowBoard.GRAVEYARD, 298f, 450f),
        RoadLink(DowBoard.GRAVEYARD, DowBoard.COLONY_ID, 620f, 450f),
        RoadLink(DowBoard.BANDIT_HIDEOUT, DowBoard.LIBRARY, 1426f, 314f),
        RoadLink(DowBoard.BANDIT_HIDEOUT, DowBoard.SCHOOL, 1426f, 586f),
        RoadLink(DowBoard.BANDIT_HIDEOUT, DowBoard.LONE_WOLF_DEN, 1302f, 450f),
        RoadLink(DowBoard.LONE_WOLF_DEN, DowBoard.COLONY_ID, 980f, 450f),
    )

    fun placementsFor(state: DowGameState): List<NodePlacement> {
        val activeIds = buildList {
            add(DowBoard.COLONY_ID)
            DowBoard.locationsFor(state.settings).forEach { def ->
                if (state.locations.containsKey(def.id) || def.id == DowBoard.LONE_WOLF_DEN) {
                    add(def.id)
                }
            }
            state.locations.keys.forEach { key ->
                if (key !in this && allNodeTemplates.containsKey(key)) add(key)
            }
        }
        return activeIds.mapNotNull { allNodeTemplates[it] }
    }

    fun placementFor(locationId: String): NodePlacement? = allNodeTemplates[locationId]

    fun roadsFor(activeNodeIds: Set<String>): List<RoadLink> =
        roadCurves.filter { it.fromId in activeNodeIds && it.toId in activeNodeIds }

    fun threatSeverity(zombies: Int, capacity: Int): ThreatSeverity {
        if (capacity <= 0 || zombies <= 0) return ThreatSeverity.SAFE
        return when {
            zombies >= capacity -> ThreatSeverity.OVERRUN_RISK
            zombies >= capacity - 1 -> ThreatSeverity.PRESSURED
            else -> ThreatSeverity.SAFE
        }
    }

    fun evaluateVision(
        state: DowGameState,
        viewer: DowPlayerState?,
        selectedSurvivor: DowSurvivorState?,
        isMyTurn: Boolean,
    ): MapVisionSnapshot {
        val placements = placementsFor(state)
        val placementById = placements.associateBy { it.locationId }
        val activeIds = placementById.keys

        val colonyGates = (0 until 6).map { idx ->
            val z = state.colony.entranceZombies.getOrElse(idx) { 0 }
            val b = state.colony.entranceBarricades.getOrElse(idx) { 0 }
            ColonyGateVision(
                gateIndex = idx,
                zombies = z,
                barricades = b,
                severity = threatSeverity(z, COLONY_GATE_CAPACITY),
            )
        }
        val colonyTotalZombies = colonyGates.sumOf { it.zombies }
        val colonyTotalBarricades = colonyGates.sumOf { it.barricades }
        val colonyOverrunGateCount = colonyGates.count { it.isOverrunRisk }

        val activeSurvivor = selectedSurvivor?.takeIf { !it.isDead }
        val canMove = isMyTurn &&
            activeSurvivor != null &&
            viewer != null &&
            viewer.survivorById(activeSurvivor.instanceId) != null &&
            (!activeSurvivor.movedThisTurn || viewer.freeMoves > 0)

        val viewerFuelCards = viewer?.hand.orEmpty().filter { itemId ->
            DowContent.itemById(itemId)?.playEffect == DowPlayEffect.FUEL_MOVE
        }
        val viewerFuelItemId = viewerFuelCards.firstOrNull()
        val fuelSafeMoveCount = viewerFuelCards.size
        val survivorDef = activeSurvivor?.let { state.survivorCard(it.cardId) }
        val hasSafeAbilityMove = survivorDef?.abilityKind == DowAbilityKind.MOVE_NO_EXPOSURE

        val legalMoves = mutableSetOf<String>()
        val visions = mutableMapOf<String, LocationVision>()

        placements.forEach { placement ->
            val locId = placement.locationId
            val occupants = state.survivorsAt(locId)
            val isSelectedHere = activeSurvivor?.locationId == locId

            val (zombies, zCap, barricades, noise, deckCount, specialZ, bandits, sCap, severity) =
                if (placement.isColony) {
                    val colSeverity = when {
                        colonyOverrunGateCount > 0 -> ThreatSeverity.OVERRUN_RISK
                        colonyGates.any { it.severity == ThreatSeverity.PRESSURED } -> ThreatSeverity.PRESSURED
                        else -> ThreatSeverity.SAFE
                    }
                    NodeMetrics(
                        zombies = colonyTotalZombies,
                        zCap = 6 * COLONY_GATE_CAPACITY,
                        barricades = colonyTotalBarricades,
                        noise = state.colony.noise,
                        deckCount = 0,
                        specialZ = 0,
                        bandits = 0,
                        sCap = 99,
                        severity = colSeverity,
                    )
                } else {
                    val def = DowBoard.locationById(locId)
                    val locState = state.locations[locId]
                    val z = locState?.zombies ?: 0
                    val cap = def?.zombieCapacity ?: 3
                    NodeMetrics(
                        zombies = z,
                        zCap = cap,
                        barricades = locState?.barricades ?: 0,
                        noise = locState?.noise ?: 0,
                        deckCount = locState?.itemDeck?.size ?: 0,
                        specialZ = locState?.specialZombies ?: 0,
                        bandits = locState?.bandits ?: 0,
                        sCap = def?.survivorCapacity ?: 4,
                        severity = threatSeverity(z, cap),
                    )
                }

            val allowedForViewer = locId != DowBoard.LONE_WOLF_DEN || viewer?.isLoneWolf == true
            val hasRoom = placement.isColony || !DowEngine.destinationIsFull(state, locId)
            val isLegalMove = canMove && !isSelectedHere && allowedForViewer && hasRoom
            if (isLegalMove) legalMoves += locId

            visions[locId] = LocationVision(
                locationId = locId,
                zombies = zombies,
                zombieCapacity = zCap,
                barricades = barricades,
                noise = noise,
                deckCount = deckCount,
                specialZombies = specialZ,
                bandits = bandits,
                occupantCount = occupants.size,
                survivorCapacity = sCap,
                severity = severity,
                isLegalMoveTarget = isLegalMove,
                hasFuelSafeMove = isLegalMove && viewerFuelItemId != null,
                hasSafeAbilityMove = isLegalMove && hasSafeAbilityMove,
                hasSelectedSurvivor = isSelectedHere,
            )
        }

        return MapVisionSnapshot(
            placements = placements,
            placementById = placementById,
            roads = roadsFor(activeIds),
            locationVisions = visions,
            colonyGates = colonyGates,
            colonyTotalZombies = colonyTotalZombies,
            colonyTotalBarricades = colonyTotalBarricades,
            colonyOverrunGateCount = colonyOverrunGateCount,
            selectedSurvivorLocationId = activeSurvivor?.locationId,
            canSelectedSurvivorMove = canMove,
            viewerFuelItemId = viewerFuelItemId,
            fuelSafeMoveCount = fuelSafeMoveCount,
            legalMoveTargetIds = legalMoves,
        )
    }

    private data class NodeMetrics(
        val zombies: Int,
        val zCap: Int,
        val barricades: Int,
        val noise: Int,
        val deckCount: Int,
        val specialZ: Int,
        val bandits: Int,
        val sCap: Int,
        val severity: ThreatSeverity,
    )
}

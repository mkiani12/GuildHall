package com.example.games.powergrid.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.engine.PowerGridBotAi
import com.example.games.powergrid.engine.PowerGridBuildOption
import com.example.games.powergrid.engine.PowerGridMapGraph
import com.example.games.powergrid.engine.PowerGridNetwork
import com.example.games.powergrid.model.PowerGridAction
import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.model.PowerGridPlantType
import com.example.games.powergrid.model.PowerGridPlayer
import com.example.games.powergrid.model.PowerGridResource
import com.example.games.powergrid.model.PowerGridRules
import com.example.games.powergrid.ui.PowerGridStrings
import com.example.games.powergrid.ui.theme.PowerGridTokens

@Composable
fun PowerGridPlayerStrip(
    state: PowerGridMatchState,
    strings: PowerGridStrings,
    viewerPlayerId: String?,
    disconnectedRecords: Map<String, Int>,
    modifier: Modifier = Modifier,
) {
    val activeId = remember(state) { PowerGridBotAi.currentActorId(state) }
    val scores = remember(state.players, state.modules) {
        state.players.associate { player ->
            player.id to PowerGridNetwork.powerPlan(state, player).poweredCities
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("powergrid_player_strip"),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        state.players.forEach { player ->
            val isActive = player.id == activeId
            val isViewer = player.id == viewerPlayerId
            val color = PowerGridTokens.playerColor(player.colorHex)
            val grace = disconnectedRecords[player.id]
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isViewer) PowerGridTokens.uiSurfaceAlt else PowerGridTokens.uiSurface.copy(alpha = 0.9f),
                border = BorderStroke(
                    width = if (isActive) 1.8.dp else 1.dp,
                    color = if (isActive) PowerGridTokens.accentGold else color.copy(alpha = 0.45f),
                ),
                modifier = Modifier.width(144.dp),
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PixelAvatarMedallion(
                            avatarId = player.avatarId,
                            ringColor = color,
                            size = 30.dp,
                            isActive = isActive,
                            isBot = player.isBot,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = player.name,
                                color = PowerGridTokens.uiTextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = when {
                                    player.isBot -> strings.botSeat
                                    isActive && isViewer -> strings.yourTurn
                                    isViewer -> strings.t("You", "شما")
                                    else -> strings.humanSeat
                                },
                                color = if (isActive) PowerGridTokens.accentGold else PowerGridTokens.uiTextMuted,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.money(player.money),
                            color = PowerGridTokens.accentGold,
                            fontFamily = PowerGridTokens.monoFont(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            text = strings.t("${player.cityCount} cities", "${strings.digits(player.cityCount)} شهر"),
                            color = PowerGridTokens.uiTextPrimary,
                            fontFamily = PowerGridTokens.monoFont(),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
                            Text(
                                text = "${scores[player.id] ?: 0}/${player.cityCount}",
                                color = PowerGridTokens.uiTextMuted,
                                fontFamily = PowerGridTokens.monoFont(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (grace != null) {
                            Text(
                                text = "${strings.reconnectGraceLabel} ${grace}s",
                                color = PowerGridTokens.warningText,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                            )
                        } else if (isActive) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(PowerGridTokens.positiveText.copy(alpha = 0.18f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = strings.t("ACTIVE", "فعال"),
                                    color = PowerGridTokens.positiveText,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PowerGridOwnPlantsPanel(
    state: PowerGridMatchState,
    player: PowerGridPlayer,
    strings: PowerGridStrings,
    canUseTools: Boolean,
    onAction: (PowerGridAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rules = remember(state.map) { com.example.games.powergrid.data.PowerGridMapCatalog.specFor(state.map).rules }
    val powerPlan = remember(state.actionCounter, state.phase, player) { PowerGridNetwork.powerPlan(state, player) }
    PowerGridPanelSurface(modifier = modifier, accent = PowerGridTokens.Copper) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            val maxPlants = PowerGridRules.maxPlantsForPlayerCount(state.players.size)
            PowerGridSectionLabel(
                text = strings.ownedPlantsTitle,
                trailing = strings.t("${player.plants.size}/$maxPlants", "${strings.digits(player.plants.size)}/${strings.digits(maxPlants)}"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(0.8f)) {
                    Text(
                        text = strings.cashLabel.uppercase(),
                        color = PowerGridTokens.uiTextFaint,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        text = strings.money(player.money),
                        color = PowerGridTokens.accentGold,
                        fontFamily = PowerGridTokens.monoFont(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
                PowerGridEnergyBar(
                    label = strings.citiesLabel,
                    value = "${player.cityCount}/${PowerGridRules.END_GAME_CITIES}",
                    progress = player.cityCount.toFloat() / PowerGridRules.END_GAME_CITIES,
                    modifier = Modifier.weight(1f),
                    accent = PowerGridTokens.accentGold,
                )
                PowerGridEnergyBar(
                    label = strings.powerCapacityLabel,
                    value = "${powerPlan.poweredCities}/${player.cityCount}",
                    progress = if (player.cityCount > 0) powerPlan.poweredCities.toFloat() / player.cityCount else 0f,
                    modifier = Modifier.weight(1f),
                    accent = PowerGridTokens.positiveText,
                )
            }
            if (player.plants.isEmpty()) {
                PowerGridEmptyState(strings.noPlantsLabel)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    player.plants.forEach { owned ->
                        val plant = PowerGridPlantCatalog.plantById(owned.plantId) ?: return@forEach
                        val accent = PowerGridTokens.plantTypeColor(plant.type)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PowerGridTokens.uiSurfaceAlt.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                            modifier = Modifier.width(150.dp),
                        ) {
                            Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = strings.plantName(plant),
                                        color = accent,
                                        fontFamily = PowerGridTokens.monoFont(),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                    )
                                    Text(
                                        text = strings.plantType(plant.type),
                                        color = PowerGridTokens.uiTextMuted,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    text = strings.plantSummary(plant),
                                    color = PowerGridTokens.uiTextPrimary,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val bonus = owned.umspannwerkBonus + owned.storageTokens
                                if (bonus > 0) {
                                    PowerGridPill(
                                        text = strings.t("+$bonus capacity", "+${strings.digits(bonus)} ظرفیت"),
                                        accent = PowerGridTokens.positiveText,
                                    )
                                }
                                if (plant.type.acceptsResource) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        val compatible = PowerGridResource.entries.filter { plant.type.accepts(it) }
                                        if (compatible.isEmpty()) {
                                            Text(strings.storedFuelLabel, color = PowerGridTokens.uiTextFaint, fontSize = 8.sp)
                                        } else {
                                            compatible.forEach { resource ->
                                                val stored = owned.stored[resource] ?: 0
                                                if (stored > 0 || compatible.size == 1) {
                                                    PowerGridResourceToken(resource = resource, size = 20.dp, count = stored.takeIf { it > 0 })
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    PowerGridPill(text = strings.t("NO FUEL", "بدون سوخت"), accent = accent)
                                }
                                if (canUseTools) {
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        if (PowerGridModule.UMSPANNWERK in state.modules && owned.umspannwerkBonus == 0) {
                                            PowerGridMiniActionButton(
                                                text = strings.buySubstationLabel,
                                                onClick = { onAction(PowerGridAction.BuySubstation(player.id, owned.plantId)) },
                                                enabled = player.money >= PowerGridRules.SUBSTATION_COST,
                                                modifier = Modifier.fillMaxWidth(),
                                                testTag = "powergrid_tool_substation_${owned.plantId}",
                                            )
                                        }
                                        if (PowerGridModule.SPEICHERKRAFTWERK in state.modules &&
                                            player.plants.sumOf { it.storageTokens } < 2
                                        ) {
                                            PowerGridMiniActionButton(
                                                text = strings.buyStorageTokenLabel,
                                                onClick = { onAction(PowerGridAction.BuyStorageToken(player.id, owned.plantId)) },
                                                enabled = player.money >= PowerGridRules.STORAGE_TOKEN_COST,
                                                modifier = Modifier.fillMaxWidth(),
                                                testTag = "powergrid_tool_storage_${owned.plantId}",
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (canUseTools) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    if (PowerGridModule.INDUSTRIESSPIONAGE in state.modules) {
                        PowerGridMiniActionButton(
                            text = if (player.hasUsedEspionage) strings.t("Espionage used", "جاسوسی استفاده شد") else strings.useEspionageLabel,
                            onClick = { onAction(PowerGridAction.UseEspionage(player.id)) },
                            enabled = !player.hasUsedEspionage && player.money >= PowerGridRules.ESPIONAGE_COST,
                            modifier = Modifier.weight(1f),
                            testTag = "powergrid_tool_espionage_btn",
                        )
                    }
                    if (PowerGridModule.STOCK_COMPANIES in state.modules) {
                        PowerGridMiniActionButton(
                            text = "${strings.buyShareLabel} · ${strings.shareLabel}: ${player.shares}",
                            onClick = { onAction(PowerGridAction.BuyShare(player.id)) },
                            enabled = player.money >= PowerGridRules.SHARE_COST,
                            modifier = Modifier.weight(1f),
                            testTag = "powergrid_tool_share_btn",
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                PowerGridResource.entries.forEach { resource ->
                    val stored = player.totalStored(resource)
                    val capacity = PowerGridRules.storageCapacityForResource(player, resource, state.modules)
                    if (capacity > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            PowerGridResourceToken(resource = resource, size = 17.dp)
                            Text(
                                text = "${stored}/${capacity}",
                                color = PowerGridTokens.uiTextMuted,
                                fontFamily = PowerGridTokens.monoFont(),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                if (rules.biogas) {
                    PowerGridPill(text = strings.t("Biogas map", "نقشه بیوگاز"), accent = PowerGridTokens.positiveText)
                }
            }
        }
    }
}

@Composable
fun PowerGridBuildPanel(
    state: PowerGridMatchState,
    player: PowerGridPlayer,
    strings: PowerGridStrings,
    selectedCityId: String?,
    previewOption: PowerGridBuildOption?,
    startNewNetwork: Boolean,
    onToggleNewNetwork: () -> Unit,
    onSelectCity: (String) -> Unit,
    onBuild: () -> Unit,
    onEndTurn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val graph = remember(state.map) { PowerGridMapGraph.forMap(state.map) }
    val legalOptions = remember(state.actionCounter, state.phase, player.id) {
        PowerGridNetwork.legalBuildOptions(state, player).sortedWith(
            compareBy<PowerGridBuildOption> { it.cost }.thenBy { if (it.newNetwork) 1 else 0 }.thenBy { it.cityName },
        )
    }
    PowerGridPanelSurface(modifier = modifier, accent = PowerGridTokens.GridGreenBright) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            PowerGridSectionLabel(
                text = "${strings.cityInspectorLabel} · ${strings.buildTitle}",
                trailing = "${strings.citiesLabel}: ${player.cityCount}/${PowerGridRules.END_GAME_CITIES}",
            )
            Text(
                text = strings.buildHint,
                color = PowerGridTokens.uiTextMuted,
                style = MaterialTheme.typography.bodySmall,
            )
            if (previewOption == null) {
                Text(
                    text = strings.t("Select a city node on the blueprint.", "یک گره شهر را روی نقشه انتخاب کنید."),
                    color = PowerGridTokens.uiTextFaint,
                    fontSize = 10.sp,
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PowerGridTokens.uiSurfaceAlt.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, if (previewOption.legal) PowerGridTokens.GridGreenBright.copy(alpha = 0.55f) else PowerGridTokens.dangerText.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = previewOption.cityName,
                                color = PowerGridTokens.uiTextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                            )
                            Text(
                                text = if (previewOption.legal) strings.money(previewOption.cost) else strings.t("Unavailable", "ناموجود"),
                                color = if (previewOption.legal) PowerGridTokens.accentGold else PowerGridTokens.dangerText,
                                fontFamily = PowerGridTokens.monoFont(),
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                            )
                        }
                        if (previewOption.legal) {
                            val pathNames = previewOption.pathCityIds.mapNotNull { id -> graph.cityById[id]?.name }
                            Text(
                                text = "${strings.inspectorPathLabel}: " +
                                    if (pathNames.size >= 2) pathNames.joinToString(" → ") else (pathNames.firstOrNull() ?: strings.inspectorNoPathLabel),
                                color = PowerGridTokens.warningText,
                                fontSize = 9.5.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${strings.connectionCostLabel}: ${strings.money(previewOption.connectionCost)}",
                                    color = PowerGridTokens.uiTextMuted,
                                    fontSize = 9.5.sp,
                                )
                                Text(
                                    text = "${strings.citySlotCostLabel}: ${strings.money(previewOption.slotCost)}",
                                    color = PowerGridTokens.uiTextMuted,
                                    fontSize = 9.5.sp,
                                )
                            }
                            if (previewOption.newNetwork) {
                                Text(
                                    text = strings.t("New grid connection", "اتصال شبکه جدید"),
                                    color = PowerGridTokens.warningText,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        } else {
                            Text(
                                text = previewOption.reason ?: strings.t("Cannot build here.", "ساخت در اینجا ممکن نیست."),
                                color = PowerGridTokens.dangerText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                if (selectedCityId != null && previewOption.legal) {
                    val requiresNewNetwork = previewOption.newNetwork
                    if (requiresNewNetwork) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onToggleNewNetwork()
                            },
                            border = BorderStroke(1.dp, PowerGridTokens.warningText.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("powergrid_new_network_toggle"),
                        ) {
                            Text(
                                text = if (startNewNetwork) "✓ ${strings.startNewGridLabel}" else strings.startNewGridLabel,
                                color = PowerGridTokens.warningText,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    val canBuild = previewOption.cost <= player.money && (!requiresNewNetwork || startNewNetwork)
                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.tilePlace()
                            onBuild()
                        },
                        enabled = canBuild,
                        cornerRadius = 14.dp,
                        contentPaddingVertical = 10.dp,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("powergrid_build_city_btn"),
                    ) {
                        Text(strings.buildHereLabel, color = PowerGridTokens.WarmIvory, fontWeight = FontWeight.Black)
                    }
                }
            }
            OutlinedButton(
                onClick = {
                    haptics.cardTap()
                    onEndTurn()
                },
                border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("powergrid_end_build_btn"),
            ) {
                Text(strings.endBuildTurnLabel, color = PowerGridTokens.uiTextPrimary, fontWeight = FontWeight.Bold)
            }
            if (legalOptions.isNotEmpty()) {
                PowerGridSectionLabel(
                    text = strings.t("Accessible City List", "فهرست دسترس‌پذیر شهرها"),
                    trailing = strings.t("${legalOptions.size} reachable", "${strings.digits(legalOptions.size)} قابل اتصال"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    legalOptions.forEach { option ->
                        PowerGridMiniActionButton(
                            text = "${option.cityName} · ${strings.money(option.cost)}",
                            onClick = { onSelectCity(option.cityId) },
                            enabled = option.cost <= player.money,
                            accent = if (option.cityId == selectedCityId) PowerGridTokens.accentGold else PowerGridTokens.positiveText,
                            modifier = Modifier,
                            testTag = "powergrid_city_option_${option.cityId}",
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PowerGridBureaucracyPanel(
    state: PowerGridMatchState,
    player: PowerGridPlayer,
    strings: PowerGridStrings,
    onCollect: () -> Unit,
    onProduce: ((List<String>, Map<String, Map<PowerGridResource, Int>>, Int?) -> Unit)? = null,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = true,
) {
    val haptics = rememberBoardHaptics()
    val defaultPlan = remember(state.actionCounter, state.phase, player) { PowerGridNetwork.powerPlan(state, player) }
    val runnablePlants = remember(player) {
        player.plants.mapNotNull { owned ->
            val plant = PowerGridPlantCatalog.plantById(owned.plantId) ?: return@mapNotNull null
            if (PowerGridNetwork.plantIsRunnable(owned, plant)) owned to plant else null
        }
    }
    var selectedIds by remember(state.actionCounter, player.id) {
        mutableStateOf(defaultPlan.activatedPlantIds.toSet())
    }
    var hybridCoalSelection by remember(state.actionCounter, player.id) {
        mutableStateOf(
            runnablePlants.mapNotNull { (owned, plant) ->
                if (plant.type != PowerGridPlantType.HYBRID) return@mapNotNull null
                val storedCoal = owned.stored[PowerGridResource.COAL] ?: 0
                val storedOil = owned.stored[PowerGridResource.OIL] ?: 0
                val defaultCoal = minOf(storedCoal, plant.resourceCost)
                val minCoal = (plant.resourceCost - storedOil).coerceAtLeast(0)
                owned.plantId to defaultCoal.coerceIn(minCoal, minOf(storedCoal, plant.resourceCost))
            }.toMap(),
        )
    }
    val customFuelMix = remember(selectedIds, hybridCoalSelection, runnablePlants) {
        buildMap<String, Map<PowerGridResource, Int>> {
            runnablePlants.forEach { (owned, plant) ->
                if (owned.plantId in selectedIds && plant.type == PowerGridPlantType.HYBRID) {
                    val coal = hybridCoalSelection[owned.plantId] ?: 0
                    val oil = (plant.resourceCost - coal).coerceAtLeast(0)
                    put(
                        owned.plantId,
                        buildMap {
                            if (coal > 0) put(PowerGridResource.COAL, coal)
                            if (oil > 0) put(PowerGridResource.OIL, oil)
                        },
                    )
                }
            }
        }
    }
    val maxPlan = remember(player, selectedIds, customFuelMix) {
        PowerGridNetwork.validateCustomPowerPlan(
            player = player,
            activatedPlantIds = runnablePlants.map { it.first.plantId }.filter { it in selectedIds },
            fuelBurnByPlant = customFuelMix,
        ).first ?: defaultPlan
    }
    var poweredOverride by remember(state.actionCounter, player.id, maxPlan.poweredCities) {
        mutableStateOf<Int?>(null)
    }
    val effectivePoweredOverride = poweredOverride?.coerceIn(0, maxPlan.poweredCities)
    val plan = remember(player, selectedIds, customFuelMix, effectivePoweredOverride, maxPlan) {
        if (effectivePoweredOverride == null) {
            maxPlan
        } else {
            PowerGridNetwork.validateCustomPowerPlan(
                player = player,
                activatedPlantIds = runnablePlants.map { it.first.plantId }.filter { it in selectedIds },
                fuelBurnByPlant = customFuelMix,
                poweredCitiesOverride = effectivePoweredOverride,
            ).first ?: maxPlan
        }
    }
    val payoutPulse = remember { Animatable(1f) }
    LaunchedEffect(state.actionCounter, animationsEnabled) {
        if (animationsEnabled) {
            payoutPulse.snapTo(1.2f)
            payoutPulse.animateTo(1f, tween(durationMillis = 600))
        }
    }
    PowerGridPanelSurface(modifier = modifier, accent = PowerGridTokens.accentGold) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            PowerGridSectionLabel(
                text = strings.bureaucracyTitle,
                trailing = player.name,
            )
            Text(
                text = strings.t(
                    "Choose which plants to fire and burn stored fuel, or save fuel for later rounds.",
                    "انتخاب کنید کدام نیروگاه‌ها روشن شوند و سوخت بسوزانند، یا سوخت را برای دورهای بعد نگه دارید.",
                ),
                color = PowerGridTokens.uiTextMuted,
                style = MaterialTheme.typography.bodySmall,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = PowerGridTokens.uiSurfaceAlt.copy(alpha = 0.8f),
                    border = BorderStroke(0.9.dp, PowerGridTokens.Brass.copy(alpha = 0.4f)),
                ) {
                    Column(modifier = Modifier.padding(9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.poweredCitiesLabel, color = PowerGridTokens.uiTextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${plan.poweredCities}/${player.cityCount}",
                            color = PowerGridTokens.accentGold,
                            fontFamily = PowerGridTokens.monoFont(),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = PowerGridTokens.uiSurfaceAlt.copy(alpha = 0.8f),
                    border = BorderStroke(0.9.dp, PowerGridTokens.GridGreenBright.copy(alpha = 0.4f)),
                ) {
                    Column(modifier = Modifier.padding(9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.incomeLabel, color = PowerGridTokens.uiTextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        val dividend = if (PowerGridModule.STOCK_COMPANIES in state.modules) player.shares * PowerGridRules.SHARE_DIVIDEND else 0
                        Text(
                            text = strings.money(plan.payout + dividend),
                            color = PowerGridTokens.positiveText,
                            fontFamily = PowerGridTokens.monoFont(),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.graphicsLayer {
                                scaleX = payoutPulse.value
                                scaleY = payoutPulse.value
                                transformOrigin = TransformOrigin(0.5f, 0.5f)
                            },
                        )
                    }
                }
            }
            if (runnablePlants.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    runnablePlants.forEach { (owned, plant) ->
                        val active = owned.plantId in selectedIds
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                selectedIds = if (active) selectedIds - owned.plantId else selectedIds + owned.plantId
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) PowerGridTokens.accentGold.copy(alpha = 0.18f) else PowerGridTokens.uiSurfaceAlt,
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) PowerGridTokens.accentGold else PowerGridTokens.uiBorder,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("powergrid_bureaucracy_toggle_${owned.plantId}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "#${plant.number} · ${if (active) strings.t("ON", "روشن") else strings.t("OFF", "خاموش")}",
                                    color = if (active) PowerGridTokens.accentGold else PowerGridTokens.uiTextMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                )
                                Text(
                                    text = "+${PowerGridNetwork.effectiveProduction(owned, plant)} ${strings.citiesLabel}",
                                    color = PowerGridTokens.uiTextPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
                // Hybrid fuel mix choice when a selected hybrid plant holds both Coal and Oil.
                runnablePlants.forEach { (owned, plant) ->
                    if (owned.plantId in selectedIds && plant.type == PowerGridPlantType.HYBRID) {
                        val storedCoal = owned.stored[PowerGridResource.COAL] ?: 0
                        val storedOil = owned.stored[PowerGridResource.OIL] ?: 0
                        val minCoal = (plant.resourceCost - storedOil).coerceAtLeast(0)
                        val maxCoal = minOf(storedCoal, plant.resourceCost)
                        if (maxCoal > minCoal) {
                            val chosenCoal = (hybridCoalSelection[owned.plantId] ?: maxCoal).coerceIn(minCoal, maxCoal)
                            val chosenOil = plant.resourceCost - chosenCoal
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = strings.t(
                                        "#${plant.number} mix: ${chosenCoal}C / ${chosenOil}O",
                                        "ترکیب #${strings.digits(plant.number)}: ${strings.digits(chosenCoal)} زغال / ${strings.digits(chosenOil)} نفت",
                                    ),
                                    color = PowerGridTokens.uiTextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                OutlinedButton(
                                    onClick = {
                                        haptics.sliderTick()
                                        val nextCoal = if (chosenCoal > minCoal) chosenCoal - 1 else maxCoal
                                        hybridCoalSelection = hybridCoalSelection + (owned.plantId to nextCoal)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("powergrid_bureaucracy_hybrid_mix_${owned.plantId}"),
                                ) {
                                    Text(
                                        text = strings.t("Cycle Mix", "تغییر ترکیب"),
                                        color = PowerGridTokens.uiTextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (maxPlan.poweredCities > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.t(
                            "Cities to supply (0–${maxPlan.poweredCities})",
                            "شهرهای تأمین‌شده (۰ تا ${strings.digits(maxPlan.poweredCities)})",
                        ),
                        color = PowerGridTokens.uiTextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val currentCount = plan.poweredCities
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                poweredOverride = (currentCount - 1).coerceAtLeast(0)
                            },
                            enabled = currentCount > 0,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .widthIn(min = 48.dp)
                                .testTag("powergrid_powered_cities_dec_btn"),
                        ) {
                            Text("−", fontWeight = FontWeight.Black, fontSize = 16.sp)
                        }
                        Text(
                            text = strings.digits(currentCount),
                            color = PowerGridTokens.accentGold,
                            fontFamily = PowerGridTokens.monoFont(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.testTag("powergrid_powered_cities_value"),
                        )
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                val next = (currentCount + 1).coerceAtMost(maxPlan.poweredCities)
                                poweredOverride = if (next == maxPlan.poweredCities) null else next
                            },
                            enabled = currentCount < maxPlan.poweredCities,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .widthIn(min = 48.dp)
                                .testTag("powergrid_powered_cities_inc_btn"),
                        ) {
                            Text("+", fontWeight = FontWeight.Black, fontSize = 16.sp)
                        }
                    }
                }
            }
            if (plan.resourcesToBurn.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.fuelBurnedLabel, color = PowerGridTokens.uiTextFaint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    plan.resourcesToBurn.forEach { (resource, qty) ->
                        PowerGridResourceToken(resource = resource, size = 20.dp, count = qty)
                    }
                }
            }
            BeveledLacquerCtaButton(
                onClick = {
                    haptics.milestoneConfirm()
                    if (onProduce != null) {
                        if (plan.poweredCities == 0) {
                            onProduce(emptyList(), emptyMap(), 0)
                        } else {
                            onProduce(plan.activatedPlantIds, customFuelMix, effectivePoweredOverride)
                        }
                    } else {
                        onCollect()
                    }
                },
                cornerRadius = 14.dp,
                contentPaddingVertical = 10.dp,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("powergrid_collect_payout_btn"),
            ) {
                Text(strings.collectPayoutsLabel, color = PowerGridTokens.WarmIvory, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun PowerGridNetworkSummary(
    state: PowerGridMatchState,
    player: PowerGridPlayer,
    strings: PowerGridStrings,
    modifier: Modifier = Modifier,
) {
    val graph = remember(state.map) { com.example.games.powergrid.engine.PowerGridMapGraph.forMap(state.map) }
    PowerGridPanelSurface(modifier = modifier, accent = PowerGridTokens.SkyBlue) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PowerGridSectionLabel(
                text = strings.networkLabel,
                trailing = strings.t("${player.cities.size} connected", "${strings.digits(player.cities.size)} متصل"),
            )
            if (player.cities.isEmpty()) {
                PowerGridEmptyState(strings.t("No cities connected yet. Your first city costs 10 Elektro.", "هنوز شهری متصل نشده. شهر اول ۱۰ الکترو هزینه دارد."))
            } else {
                val names = player.cities.mapNotNull { graph.cityById[it]?.name }.sorted()
                Text(
                    text = names.joinToString(" · "),
                    color = PowerGridTokens.uiTextPrimary,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                )
            }
        }
    }
}

@Composable
fun PowerGridLogPanel(
    state: PowerGridMatchState,
    strings: PowerGridStrings,
    modifier: Modifier = Modifier,
) {
    PowerGridPanelSurface(modifier = modifier, accent = PowerGridTokens.SkyBlue) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PowerGridSectionLabel(text = strings.logTitle, trailing = strings.roundStep(state.round, state.step))
            state.log.takeLast(6).reversed().forEach { entry ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                when (entry.tone) {
                                    com.example.games.powergrid.model.PowerGridLogTone.AUCTION -> PowerGridTokens.warningText
                                    com.example.games.powergrid.model.PowerGridLogTone.BUILD -> PowerGridTokens.positiveText
                                    com.example.games.powergrid.model.PowerGridLogTone.BUREAUCRACY -> PowerGridTokens.accentGold
                                    com.example.games.powergrid.model.PowerGridLogTone.RESOURCE -> PowerGridTokens.SkyBlue
                                    else -> PowerGridTokens.uiTextMuted
                                },
                            ),
                    )
                    Text(
                        text = if (strings.isPersian) entry.messageFa.ifBlank { entry.messageEn } else entry.messageEn,
                        color = PowerGridTokens.uiTextMuted,
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp,
                    )
                }
            }
        }
    }
}

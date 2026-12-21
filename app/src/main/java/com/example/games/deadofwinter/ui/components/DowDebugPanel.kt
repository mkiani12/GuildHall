package com.example.games.deadofwinter.ui.components

import com.example.core.theme.DeadOfWinterArtPalette

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.debug.DowDebug
import com.example.games.deadofwinter.debug.DowDebugCategory
import com.example.games.deadofwinter.debug.DowDebugScenarios
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.engine.DowStateCodec
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState

private val DebugTabs = listOf("STATE", "LOGS", "SCENARIOS", "SYSTEMS")

/**
 * Developer debug overlay: live per-subsystem logs, full state visualizer, scenario fixture
 * browser/loader/runner and logging toggles. Wrapped in a full-screen Dialog so it can be opened
 * over victory overlays and any other modal during debugging.
 */
@Composable
fun DowDebugPanelDialog(
    uiState: DowUiState,
    viewModel: DowSessionViewModel,
    strings: DowStrings,
    initialTab: String = "STATE",
    onClose: () -> Unit,
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        DowDebugPanel(
            uiState = uiState,
            viewModel = viewModel,
            strings = strings,
            initialTab = initialTab,
            onClose = onClose,
        )
    }
}

@Composable
fun DowDebugPanel(
    uiState: DowUiState,
    viewModel: DowSessionViewModel,
    strings: DowStrings,
    initialTab: String = "STATE",
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(if (initialTab in DebugTabs) initialTab else "STATE") }
    val enabled by DowDebug.enabled.collectAsState()
    val verboseState by DowDebug.verboseState.collectAsState()
    val categoryStates by DowDebug.categoryStates.collectAsState()
    val version by DowDebug.version.collectAsState()

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dow_debug_panel"),
        color = DeadOfWinterArtPalette.C_F20B121A,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "DOW DEBUG MODE",
                        color = BurnishedGoldBright,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                    )
                    Text(
                        text = if (DowDebug.isDebugBuild) "DEV BUILD" else "RELEASE",
                        color = DeadOfWinterPalette.GlacierIce,
                        fontSize = 8.5.sp,
                        modifier = Modifier
                            .background(DeadOfWinterArtPalette.C_FF1D2C38, RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("dow_debug_close"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close debug", tint = DeadOfWinterPalette.SnowdriftPaper)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    DebugTabChip("STATE", tab) { tab = it }
                    DebugTabChip("LOGS", tab) { tab = it }
                    DebugTabChip("SCENARIOS", tab) { tab = it }
                    DebugTabChip("SYSTEMS", tab) { tab = it }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                when (tab) {
                    "LOGS" -> DebugLogsTab(version, categoryStates)
                    "SCENARIOS" -> DebugScenariosTab(uiState, viewModel, onClose)
                    "SYSTEMS" -> DebugSystemsTab(enabled, verboseState, categoryStates, version, context)
                    else -> DebugStateTab(uiState)
                }
            }
        }
    }
}

@Composable
private fun DebugTabChip(label: String, selected: String, onSelect: (String) -> Unit) {
    val active = label == selected
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (active) BurnishedGold.copy(alpha = 0.88f) else DeadOfWinterArtPalette.C_FF1A2834,
        border = BorderStroke(1.dp, if (active) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.35f)),
        modifier = Modifier
            .clickable { onSelect(label) }
            .testTag("dow_debug_tab_${label.lowercase()}"),
    ) {
        Text(
            text = label,
            color = if (active) DeadOfWinterArtPalette.C_FF1A1206 else DeadOfWinterPalette.SnowdriftPaper,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun DebugLogsTab(
    version: Long,
    categoryStates: Map<DowDebugCategory, Boolean>,
) {
    val context = LocalContext.current
    val entries = remember(version) { DowDebug.snapshot() }
    var filter by remember { mutableStateOf<DowDebugCategory?>(null) }
    var showDetails by remember { mutableStateOf(true) }
    val filtered = remember(entries, filter) {
        (if (filter == null) entries else entries.filter { it.category == filter }).takeLast(350).reversed()
    }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DebugActionButton("All") { filter = null }
            DowDebugCategory.entries.forEach { cat ->
                if (categoryStates[cat] != false) {
                    DebugActionButton(cat.label, active = filter == cat) { filter = cat }
                }
            }
            DebugActionButton("Copy") {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("DOW debug log", DowDebug.exportText()))
                Toast.makeText(context, "Debug log copied", Toast.LENGTH_SHORT).show()
            }
            DebugActionButton("Save") {
                val file = DowDebug.writeExportFile(context)
                Toast.makeText(context, "Saved ${file.absolutePath}", Toast.LENGTH_LONG).show()
            }
            DebugActionButton("Details: ${if (showDetails) "ON" else "OFF"}", active = showDetails) { showDetails = !showDetails }
            DebugActionButton("Clear") { DowDebug.clear() }
        }
        Text(
            text = "${filtered.size} entries (${entries.size} buffered) — newest first",
            color = DeadOfWinterPalette.GlacierIce,
            fontSize = 9.sp,
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).testTag("dow_debug_log_list"),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            items(filtered, key = { it.seq }) { entry ->
                val tint = when (entry.category) {
                    DowDebugCategory.ACTION -> DeadOfWinterPalette.GlacierIce
                    DowDebugCategory.DICE, DowDebugCategory.EXPOSURE -> DeadOfWinterPalette.FrostbiteCyan
                    DowDebugCategory.ABILITY -> BurnishedGoldBright
                    DowDebugCategory.ITEM -> DeadOfWinterPalette.SymbolTool
                    DowDebugCategory.CRISIS -> DeadOfWinterPalette.BiohazardCrimson
                    DowDebugCategory.BOT -> DeadOfWinterPalette.CrossroadsHeaderAmber
                    DowDebugCategory.SCENARIO -> DeadOfWinterPalette.MoraleSafeJade
                    else -> DeadOfWinterPalette.SnowdriftPaper
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DeadOfWinterArtPalette.C_FF101B25, RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "+${entry.elapsedMs}ms  [${entry.category.label.uppercase()}]  ${entry.message}",
                        color = tint,
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (showDetails && entry.details.isNotBlank()) {
                        Text(
                            text = entry.details,
                            color = DeadOfWinterPalette.GlacierIce.copy(alpha = 0.85f),
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 14,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DebugActionButton(label: String, active: Boolean = false, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = if (active) BurnishedGold.copy(alpha = 0.8f) else DeadOfWinterArtPalette.C_FF1D3040,
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            color = if (active) DeadOfWinterArtPalette.C_FF171006 else DeadOfWinterPalette.SnowdriftPaper,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun DebugStateTab(uiState: DowUiState) {
    val state = uiState.gameState
    val context = LocalContext.current
    if (state == null) {
        Text("No active match.", color = DeadOfWinterPalette.SnowdriftPaper, modifier = Modifier.padding(12.dp))
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("dow_debug_state_tab"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DebugActionButton("Copy state JSON") {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("DOW state JSON", DowStateCodec.stateToJson(state)))
                Toast.makeText(context, "State JSON copied", Toast.LENGTH_SHORT).show()
            }
        }
        Text(
            "session=${state.sessionId} rev=${state.revision} mode=${state.mode} phase=${state.phase} round=${state.round}/${state.maxRounds} active=${state.activePlayer()?.name} secretId=${uiState.selectedSurvivorId ?: "-"} storyQueue=${uiState.actionStories.size} paused=${uiState.presentationPaused}",
            color = DeadOfWinterPalette.GlacierIce,
            fontSize = 8.5.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.fillMaxWidth(),
        )
        val mainEval = remember(state) { DowEngine.evaluateMainObjective(state) }
        DebugSection("STORY / MAIN OBJECTIVE") {
            DebugLine("Scenario", "${mainEval.objective.titleEn} (${mainEval.objective.id})")
            DebugLine("Goal", "${mainEval.objective.goal.descriptionEn} · progress ${mainEval.progress}/${mainEval.target} · complete=${mainEval.complete}")
            DebugLine("Victory", "type=${state.victoryType ?: "-"} winners=${state.winnerIds} title=${state.victoryTitleEn ?: "-"}")
            DebugLine("Crossroads", "armed=${state.drawnCrossroadsId ?: "-"} active=${state.activeCrossroads?.cardId ?: "-"} by=${state.activeCrossroads?.playerId ?: "-"}")
            DebugLine("Pending", "search=${state.pendingSearch?.survivorId ?: "-"} scavenge=${state.pendingScavenge?.survivorId ?: "-"} bite=${state.pendingBite?.targetSurvivorId ?: "-"} exile=${state.pendingExile?.targetPlayerId ?: "-"} cardReq=${state.pendingCardRequest?.targetPlayerId ?: "-"} panic=${state.activePanic?.cardId ?: "-"}")
            DebugLine("Decks", "crisis=${state.crisisDeck.size}+${state.currentCrisisId ?: "-"} discard=${state.crisisDiscard.size} crossroads=${state.crossroadsDeck.size} survivors=${state.survivorDeck.size} scavenger=${state.scavengerDeck.size} panic=${state.panicDeck.size}")
        }
        DebugSection("COLONY") {
            val col = state.colony
            DebugLine("Vitals", "morale=${col.morale} food=${col.food}/${DowEngine.requiredFood(state)} starvation=${col.starvation} waste=${col.waste.size}/10 bullets=${col.bullets} inCare=${col.inCareCount()} noise=${col.noise}")
            DebugLine("Zombies", "gates=${col.entranceZombies} total=${col.entranceZombies.sum()}")
            DebugLine("Barricades", "gates=${col.entranceBarricades} total=${col.entranceBarricades.sum()}")
            DebugLine("Improvements", col.improvements.joinToString { "${it.improvementId}:${it.advancement}${if (it.completed) "✓" else ""}" }.ifBlank { "-" })
            val crisis = state.currentCrisis()
            DebugLine("Crisis", crisis?.let { "${it.titleEn} [${it.id}] prevent=${it.preventSymbols} score=${DowEngine.crisisScore(state)}/${DowEngine.crisisNeeded(state)} failureMorale=${it.failureMorale} zombies=${it.failureZombiesColony}/${it.failureZombiesLocations} waste=${it.failureWaste} despair=${it.failureDespair}" } ?: "none")
            DebugLine("Contributions", state.crisisContributions.joinToString { "${it.playerId}:${it.itemIds.size}" }.ifBlank { "-" })
            state.raxxon?.let { r ->
                DebugLine("Raxxon", "experiment=${r.currentExperimentId ?: "-"} deck=${r.experimentDeck.size} code=${r.containmentCode} placed=${r.placedDice} specialZombies=${r.specialZombies}")
            }
            state.loneWolf?.let { lw ->
                DebugLine("Lone Wolf", "morale=${lw.morale} food=${lw.food} waste=${lw.waste.size} missions=${lw.completedMissions}/${lw.missionIds.size}")
            }
        }
        state.players.forEach { player ->
            val eval = remember(state, player.id) { DowEngine.evaluateSecretObjective(state, player.id) }
            DebugSection("PLAYER ${player.name} (${player.id})${if (player.isBot) " · BOT" else " · HUMAN"}") {
                DebugLine("Role", "color=${player.colorIndex} betrayer=${player.isBetrayer} exiled=${player.isExiled} loneWolf=${player.isLoneWolf} eliminated=${player.isEliminated} freeMoves=${player.freeMoves} hand=${player.hand.size} requested=${player.requestedThisTurn}")
                DebugLine("Dice", "unused=${player.unusedDice} used=${player.usedDice} instances=${player.dice.joinToString { "${it.id}:${it.rank}${if (it.spent) "x" else ""}" }}")
                DebugLine("Hand", player.hand.joinToString { id -> DowDebugScenarios.uniqueItems.firstOrNull { it.id == id }?.name ?: id }.ifBlank { "-" })
                DebugLine("Secret", if (eval == null) "MISSING / NONE (secretObjectiveId=${player.secretObjectiveId ?: "null"})" else "${eval.objective.titleEn} [${eval.objective.id}] progress=${eval.progress}/${eval.target} main=${eval.mainObjectiveComplete} complete=${eval.complete} betrayal=${eval.objective.isBetrayal}")
                DebugLine("Stats", "turns=${player.stats.turnsTaken} moves=${player.stats.moves} searches=${player.stats.searches} kills=${player.stats.zombiesKilled} barricades=${player.stats.barricadesBuilt} itemsFound=${player.stats.itemsFound} itemsPlayed=${player.stats.itemsPlayed} abilities=${player.stats.abilitiesUsed} crisisGood=${player.stats.crisisGoodCards} crisisBad=${player.stats.crisisBadCards} waste=${player.stats.wasteCleaned}")
                player.survivors.forEach { surv ->
                    val def = state.survivorCard(surv.cardId)
                    DebugLine(
                        "Survivor ${def?.name ?: surv.cardId} [${surv.instanceId}]",
                        "loc=${surv.locationId} wounds=${surv.wounds}/${surv.woundLimit} frost=${surv.frostbite} despair=${surv.despair} dead=${surv.isDead} leader=${surv.isLeader} resting=${surv.isResting} moved=${surv.movedThisTurn} abilityUsed=${surv.abilityUsedThisRound} ability=${def?.abilityKind}/${def?.abilityCost}(${def?.passive}) equipped=${surv.equippedItemIds}",
                    )
                }
            }
        }
        DebugSection("LOCATIONS") {
            state.locations.forEach { (locId, loc) ->
                val def = com.example.games.deadofwinter.data.DowBoard.locationById(locId)
                val occ = state.survivorsAt(locId)
                DebugLine(
                    "${def?.nameEn ?: locId} [${locId}]",
                    "zombies=${loc.zombies}/${def?.zombieCapacity ?: "?"} barricades=${loc.barricades} noise=${loc.noise} bandits=${loc.bandits} special=${loc.specialZombies} deck=${loc.itemDeck.size} discard=${loc.itemDiscard.size} traps=${loc.traps} occupants=${occ.size}/${def?.survivorCapacity ?: "?"} [${occ.joinToString { (_, s) -> s.cardId }}]",
                )
            }
        }
        DebugSection("QUEUES & PACING") {
            DebugLine("Story queue", uiState.actionStories.joinToString(" | ") { "${it.id}:${it.actionType}:${it.headlineEn}" }.ifBlank { "empty" })
            DebugLine("UI flags", "curtain=${uiState.privacyCurtainForPlayerId ?: "-"} focus=${uiState.actionFocus?.actionType ?: "-"} botBeat=${uiState.activeBotBeat?.kind ?: "-"} isBotThinking=${uiState.isBotThinking} colonySeq=${uiState.colonyPhaseSequence != null} botNotices=${uiState.botActionNotices.size} actionFocusEnabled=${uiState.settings.actionFocusEnabled} animations=${uiState.animationsEnabled}")
            DebugLine("Last rolls", uiState.lastRolls.joinToString("; ") { "${it.label}:${it.values}/${it.face}" }.ifBlank { "-" })
        }
    }
}

@Composable
private fun DebugSection(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DeadOfWinterArtPalette.C_FF101B25, RoundedCornerShape(7.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(title, color = BurnishedGoldBright, fontSize = 9.5.sp, fontWeight = FontWeight.Black, letterSpacing = 0.7.sp)
        content()
    }
}

@Composable
private fun DebugLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            color = DeadOfWinterPalette.GlacierIce,
            fontSize = 8.5.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.widthIn(min = 90.dp, max = 150.dp),
        )
        Text(
            text = value,
            color = DeadOfWinterPalette.SnowdriftPaper,
            fontSize = 8.5.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DebugScenariosTab(
    uiState: DowUiState,
    viewModel: DowSessionViewModel,
    onClose: () -> Unit,
) {
    var group by remember { mutableStateOf(DowDebugScenarios.GROUP_OVERVIEW) }
    val infos = remember(group) { DowDebugScenarios.infosForGroup(group) }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DebugActionButton("ALL", active = group == "ALL") { group = "ALL" }
            DowDebugScenarios.groups.forEach { g ->
                DebugActionButton(g, active = group == g) { group = g }
            }
            OutlinedButton(
                onClick = {
                    DowDebug.log(DowDebugCategory.SCENARIO, "Debug panel requested autoplay")
                    viewModel.debugAutoPlayToEnd()
                    onClose()
                },
                modifier = Modifier.height(26.dp).testTag("dow_debug_autoplay_btn"),
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(13.dp))
                Text("Auto-play to end", color = DeadOfWinterPalette.SnowdriftPaper, fontSize = 8.5.sp)
            }
        }
        Text(
            text = "${infos.size} scenarios · ${DowDebugScenarios.catalog.size} total · current=${uiState.gameState?.mainObjectiveId ?: "-"}",
            color = DeadOfWinterPalette.GlacierIce,
            fontSize = 9.sp,
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).testTag("dow_debug_scenario_list"),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            items(infos, key = { it.id }) { info ->
                val scenario = remember(info.id) { DowDebugScenarios.build(info.id) }
                val scripted = scenario?.scriptedAction
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DeadOfWinterArtPalette.C_FF101B25, RoundedCornerShape(6.dp))
                        .clickable {
                            viewModel.loadDebugScenario(info.id)
                            onClose()
                        }
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                        .testTag("dow_debug_scenario_${info.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = info.titleEn,
                            color = DeadOfWinterPalette.SnowdriftPaper,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${info.id} · ${info.summaryEn}",
                            color = DeadOfWinterPalette.GlacierIce,
                            fontSize = 8.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (scripted != null) {
                        Button(
                            onClick = {
                                viewModel.loadDebugScenario(info.id)
                                viewModel.debugRunScriptedAction(scripted)
                                onClose()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 7.dp, vertical = 3.dp),
                            modifier = Modifier.height(26.dp).testTag("dow_debug_scenario_run_${info.id}"),
                        ) {
                            Text("Load + Run", color = DeadOfWinterArtPalette.C_FF1A1206, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DebugSystemsTab(
    enabled: Boolean,
    verboseState: Boolean,
    categoryStates: Map<DowDebugCategory, Boolean>,
    version: Long,
    context: Context,
) {
    val entries = remember(version) { DowDebug.snapshot() }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DebugSection("GLOBAL") {
            DebugToggleRow("Debug logging enabled", enabled) { DowDebug.setEnabled(it) }
            DebugToggleRow("Verbose full-state JSON snapshots on every action", verboseState) {
                DowDebug.setVerboseStateSnapshots(it)
            }
            DebugLine("Buffer", "${entries.size} entries · export = ${DowDebug.exportText().length} chars")
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                DebugActionButton("Enable all categories") { DowDebug.setAllCategories(true) }
                DebugActionButton("Disable all categories") { DowDebug.setAllCategories(false) }
                DebugActionButton("Copy logs") {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("DOW debug log", DowDebug.exportText()))
                }
                DebugActionButton("Write log file") { DowDebug.writeExportFile(context) }
                DebugActionButton("Clear") { DowDebug.clear() }
            }
        }
        DebugSection("SUBSYSTEM LOGGING — ENABLE ANY PART") {
            DowDebugCategory.entries.forEach { cat ->
                DebugToggleRow(cat.label, categoryStates[cat] != false) {
                    DowDebug.setCategoryEnabled(cat, it)
                    DowDebug.log(cat, "Logging category ${if (it) "enabled" else "disabled"}")
                }
            }
        }
        DebugSection("ABOUT DEBUG MODE") {
            DebugLine("Build", if (DowDebug.isDebugBuild) "debug (panel available)" else "release (logging disabled)")
            DebugLine("Coverage", "Engine actions, abilities, items, crises, crossroads, bot AI, dice/exposure, UI taps, story popups, scenarios")
            DebugLine("Export", "Logs → clipboard or app external files /dow_debug/dow_debug_*.log")
        }
    }
}

@Composable
private fun DebugToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = DeadOfWinterPalette.SnowdriftPaper, fontSize = 9.5.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.height(28.dp))
    }
}

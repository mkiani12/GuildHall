package com.example.games.powergrid.ui.components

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.core.theme.PowerGridPalette
import com.example.games.powergrid.debug.PowerGridDebug
import com.example.games.powergrid.debug.PowerGridDebugCategory
import com.example.games.powergrid.debug.PowerGridDebugScenarios
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.ui.theme.PowerGridTokens
import com.example.games.powergrid.viewmodel.PowerGridSessionViewModel
import com.example.games.powergrid.viewmodel.PowerGridUiState

private val PowerGridDebugTabs = listOf("STATE", "LOGS", "SCENARIOS", "AUTOPLAY", "SYSTEMS")

@Composable
fun PowerGridDebugPanelDialog(
    uiState: PowerGridUiState,
    viewModel: PowerGridSessionViewModel,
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
        PowerGridDebugPanel(
            uiState = uiState,
            viewModel = viewModel,
            initialTab = initialTab,
            onClose = onClose,
        )
    }
}

@Composable
fun PowerGridDebugPanel(
    uiState: PowerGridUiState,
    viewModel: PowerGridSessionViewModel,
    initialTab: String = "STATE",
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(if (initialTab in PowerGridDebugTabs) initialTab else "STATE") }
    val enabled by PowerGridDebug.enabled.collectAsState()
    val verboseState by PowerGridDebug.verboseState.collectAsState()
    val categoryStates by PowerGridDebug.categoryStates.collectAsState()
    val version by PowerGridDebug.version.collectAsState()
    val issues by PowerGridDebug.issues.collectAsState()

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("powergrid_debug_panel"),
        color = PowerGridPalette.DispatchTable,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "POWER GRID DEBUG ENGINE",
                    color = PowerGridPalette.BrassBright,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                )
                Text(
                    text = if (PowerGridDebug.isDebugBuild) "DEV BUILD" else "RELEASE",
                    color = PowerGridPalette.SignalJadeBright,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(PowerGridPalette.PanelSteelRaised, RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                )
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("powergrid_debug_close"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close debug panel",
                        tint = PowerGridPalette.WarmIvory,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PowerGridDebugTabs.forEach { label ->
                    PgDebugChip(
                        label = label,
                        active = tab == label,
                        tag = "powergrid_debug_tab_${label.lowercase()}",
                    ) { tab = label }
                }
                if (issues.isNotEmpty()) {
                    Text(
                        text = "${issues.size} ISSUE${if (issues.size == 1) "" else "S"}",
                        color = PowerGridPalette.DangerRedBright,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }

            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                when (tab) {
                    "STATE" -> PgDebugStateTab(uiState = uiState, issues = issues, viewModel = viewModel)
                    "LOGS" -> PgDebugLogsTab(version = version, context = context)
                    "SCENARIOS" -> PgDebugScenariosTab(viewModel = viewModel, onLoaded = onClose)
                    "AUTOPLAY" -> PgDebugAutoplayTab(uiState = uiState, viewModel = viewModel)
                    "SYSTEMS" -> PgDebugSystemsTab(
                        enabled = enabled,
                        verboseState = verboseState,
                        categoryStates = categoryStates,
                    )
                }
            }
        }
    }
}

@Composable
private fun PgDebugStateTab(
    uiState: PowerGridUiState,
    issues: List<com.example.games.powergrid.debug.PowerGridDebugIssue>,
    viewModel: PowerGridSessionViewModel,
) {
    val state = uiState.matchState
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PgDebugActionButton(
                label = "Check Invariants",
                tag = "powergrid_debug_check_invariants",
                modifier = Modifier.weight(1f),
            ) { viewModel.debugCheckInvariants() }
            PgDebugActionButton(
                label = "Clear Issues",
                tag = "powergrid_debug_clear_issues",
                modifier = Modifier.weight(1f),
            ) { PowerGridDebug.clear() }
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = PowerGridPalette.PanelSteel,
            border = BorderStroke(1.dp, PowerGridPalette.BorderDark),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = if (state != null) PowerGridDebug.stateDetails(state) else "No active match loaded.",
                color = PowerGridPalette.WarmIvory,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                modifier = Modifier.padding(10.dp),
            )
        }
        if (issues.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = PowerGridPalette.SignalRedDeep.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, PowerGridPalette.DangerRedBright),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "INVARIANT ISSUES (${issues.size})",
                        color = PowerGridPalette.DangerRedBright,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                    )
                    issues.asReversed().take(20).forEach { issue ->
                        Text(
                            text = "#${issue.seq} [${issue.code}] ${issue.message}",
                            color = PowerGridPalette.WarmIvory,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.5.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PgDebugLogsTab(version: Long, context: Context) {
    val entries = remember(version) { PowerGridDebug.snapshot().asReversed() }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PgDebugActionButton("Copy Log", "powergrid_debug_copy_log", Modifier.weight(1f)) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("PowerGridDebug", PowerGridDebug.exportText()))
                Toast.makeText(context, "Power Grid debug log copied", Toast.LENGTH_SHORT).show()
            }
            PgDebugActionButton("Export File", "powergrid_debug_export_file", Modifier.weight(1f)) {
                val file = PowerGridDebug.writeExportFile(context)
                Toast.makeText(context, "Saved ${file.name}", Toast.LENGTH_SHORT).show()
            }
            PgDebugActionButton("Clear", "powergrid_debug_clear_log", Modifier.weight(0.8f)) {
                PowerGridDebug.clear()
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(entries, key = { it.seq }) { entry ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PowerGridPalette.PanelSteel,
                    border = BorderStroke(0.6.dp, PowerGridPalette.HairlineDark),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "[${entry.category.label}] ${entry.message}",
                            color = PowerGridPalette.BrassBright,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        if (entry.details.isNotBlank()) {
                            Text(
                                text = entry.details,
                                color = PowerGridPalette.WarmIvoryMuted,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.5.sp,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PgDebugScenariosTab(
    viewModel: PowerGridSessionViewModel,
    onLoaded: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(PowerGridDebugScenarios.catalog, key = { it.id }) { spec ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = PowerGridPalette.PanelSteel,
                border = BorderStroke(1.dp, PowerGridPalette.BezelBrass.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable {
                        PowerGridDebugScenarios.build(spec.id)?.let { built ->
                            viewModel.debugLoadState(built)
                            PowerGridDebug.log(PowerGridDebugCategory.SCENARIO, "Loaded scenario ${spec.id}")
                            onLoaded()
                        }
                    }
                    .testTag("powergrid_debug_scenario_${spec.id}"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = spec.title,
                            color = PowerGridPalette.WarmIvory,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            text = spec.description,
                            color = PowerGridPalette.WarmIvoryMuted,
                            fontSize = 9.5.sp,
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Load ${spec.title}",
                        tint = PowerGridPalette.BrassBright,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PgDebugAutoplayTab(
    uiState: PowerGridUiState,
    viewModel: PowerGridSessionViewModel,
) {
    val state = uiState.matchState
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = PowerGridPalette.PanelSteel,
            border = BorderStroke(1.dp, PowerGridPalette.BorderDark),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (uiState.debugAutoplayRunning) "AUTOPLAY RUNNING…" else "AUTOPLAY IDLE",
                    color = if (uiState.debugAutoplayRunning) PowerGridPalette.SignalJadeBright else PowerGridPalette.BrassBright,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    text = uiState.debugAutoplayStatus ?: state?.let { PowerGridDebug.stateSummary(it) } ?: "No match active",
                    color = PowerGridPalette.WarmIvoryMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.5.sp,
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PgDebugActionButton("+1 Action", "powergrid_debug_step_action", Modifier.weight(1f)) {
                viewModel.debugStepSingleAction()
            }
            PgDebugActionButton("+1 Phase", "powergrid_debug_step_phase", Modifier.weight(1f)) {
                viewModel.debugAdvancePhase()
            }
            PgDebugActionButton("+1 Round", "powergrid_debug_step_round", Modifier.weight(1f)) {
                viewModel.debugAdvanceRound()
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PgDebugActionButton(
                label = "Play Full Game to Finish",
                tag = "powergrid_debug_run_full_game",
                modifier = Modifier.weight(1f),
                accent = PowerGridPalette.SignalJade,
            ) {
                viewModel.debugRunFullMatchToFinish()
            }
            if (uiState.debugAutoplayRunning) {
                PgDebugActionButton(
                    label = "Stop",
                    tag = "powergrid_debug_stop_autoplay",
                    modifier = Modifier.weight(0.55f),
                    accent = PowerGridPalette.SignalRed,
                ) {
                    viewModel.stopDebugAutoplay()
                }
            }
        }

        Text(
            text = "FRESH FULL-GAME PLAYTHROUGH LAUNCHERS",
            color = PowerGridPalette.BrassBright,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PgDebugActionButton("Fresh Germany", "powergrid_debug_fresh_germany", Modifier.weight(1f)) {
                viewModel.debugLoadState(PowerGridDebugScenarios.freshDebugMatch(PowerGridMap.GERMANY))
            }
            PgDebugActionButton("Fresh USA", "powergrid_debug_fresh_usa", Modifier.weight(1f)) {
                viewModel.debugLoadState(PowerGridDebugScenarios.freshDebugMatch(PowerGridMap.USA))
            }
        }
    }
}

@Composable
private fun PgDebugSystemsTab(
    enabled: Boolean,
    verboseState: Boolean,
    categoryStates: Map<PowerGridDebugCategory, Boolean>,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PgDebugToggleRow("Master Debug Logging", enabled) { PowerGridDebug.setEnabled(it) }
        PgDebugToggleRow("Verbose State Snapshots", verboseState) { PowerGridDebug.setVerboseStateSnapshots(it) }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PgDebugActionButton("All Categories On", "powergrid_debug_cats_all", Modifier.weight(1f)) {
                PowerGridDebug.setAllCategories(true)
            }
            PgDebugActionButton("All Categories Off", "powergrid_debug_cats_none", Modifier.weight(1f)) {
                PowerGridDebug.setAllCategories(false)
            }
        }
        PowerGridDebugCategory.entries.forEach { category ->
            PgDebugToggleRow(category.label, categoryStates[category] != false) {
                PowerGridDebug.setCategoryEnabled(category, it)
            }
        }
    }
}

@Composable
private fun PgDebugToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = PowerGridPalette.PanelSteel,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, color = PowerGridPalette.WarmIvory, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun PgDebugChip(label: String, active: Boolean, tag: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (active) PowerGridPalette.BezelBrass else PowerGridPalette.PanelSteelRaised,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                color = if (active) PowerGridPalette.DispatchTable else PowerGridPalette.WarmIvory,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
            )
        }
    }
}

@Composable
private fun PgDebugActionButton(
    label: String,
    tag: String,
    modifier: Modifier = Modifier,
    accent: Color = PowerGridPalette.PanelSteelRaised,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent,
        border = BorderStroke(1.dp, PowerGridPalette.BezelBrass.copy(alpha = 0.65f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(
                text = label,
                color = PowerGridPalette.WarmIvory,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

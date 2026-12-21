package com.example.games.wingspan.ui.components

import com.example.core.theme.WingspanArtPalette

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.games.wingspan.debug.WingspanDebug
import com.example.games.wingspan.debug.WingspanDebugCategory
import com.example.games.wingspan.debug.WingspanDebugScenarios
import com.example.games.wingspan.ui.theme.WingspanTokens
import com.example.games.wingspan.viewmodel.WingspanSessionViewModel
import com.example.games.wingspan.viewmodel.WingspanUiState

private val DebugTabs = listOf("STATE", "LOGS", "SCENARIOS", "AUTOPLAY", "SYSTEMS")
private val DebugBg = WingspanArtPalette.C_F70B1512
private val DebugPanel = WingspanArtPalette.C_FF10201B
private val DebugPanelAlt = WingspanArtPalette.C_FF172E27
private val DebugText = WingspanArtPalette.C_FFF1E8D7
private val DebugMuted = WingspanArtPalette.C_FFB8C8BC

@Composable
fun WingspanDebugPanelDialog(
    uiState: WingspanUiState,
    viewModel: WingspanSessionViewModel,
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
        WingspanDebugPanel(
            uiState = uiState,
            viewModel = viewModel,
            initialTab = initialTab,
            onClose = onClose,
        )
    }
}

@Composable
fun WingspanDebugPanel(
    uiState: WingspanUiState,
    viewModel: WingspanSessionViewModel,
    initialTab: String = "STATE",
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(if (initialTab in DebugTabs) initialTab else "STATE") }
    val enabled by WingspanDebug.enabled.collectAsState()
    val verboseState by WingspanDebug.verboseState.collectAsState()
    val categoryStates by WingspanDebug.categoryStates.collectAsState()
    val version by WingspanDebug.version.collectAsState()
    val issues by WingspanDebug.issues.collectAsState()

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("wingspan_debug_panel"),
        color = DebugBg,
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
                    text = "WINGSPAN DEBUG ENGINE",
                    color = WingspanTokens.GoldBright,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.1.sp,
                    maxLines = 1,
                )
                Text(
                    text = if (WingspanDebug.isDebugBuild) "DEV BUILD" else "RELEASE",
                    color = WingspanTokens.TealLight,
                    fontSize = 8.sp,
                    modifier = Modifier
                        .background(DebugPanelAlt, RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                )
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("wingspan_debug_close"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close debug",
                        tint = DebugText,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                DebugTabs.forEach { label ->
                    DebugChip(label, active = tab == label, tag = "wingspan_debug_tab_${label.lowercase()}") { tab = label }
                }
                if (issues.isNotEmpty()) {
                    Text(
                        text = "${issues.size} ISSUE${if (issues.size == 1) "" else "S"}",
                        color = WingspanTokens.GoldBright,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                when (tab) {
                    "LOGS" -> DebugLogsTab(version, categoryStates, context)
                    "SCENARIOS" -> DebugScenariosTab(uiState, viewModel, onClose)
                    "AUTOPLAY" -> DebugAutoplayTab(uiState, viewModel, issues)
                    "SYSTEMS" -> DebugSystemsTab(enabled, verboseState, categoryStates, version, context, issues)
                    else -> DebugStateTab(uiState, issues)
                }
            }
        }
    }
}

@Composable
private fun DebugChip(label: String, active: Boolean, tag: String? = null, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (active) WingspanTokens.Gold.copy(alpha = 0.9f) else DebugPanelAlt,
        border = BorderStroke(1.dp, if (active) WingspanTokens.GoldBright else WingspanTokens.Gold.copy(alpha = 0.4f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            color = if (active) WingspanArtPalette.C_FF1A1206 else DebugText,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun DebugButton(label: String, active: Boolean = false, tag: String? = null, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (active) WingspanTokens.Gold.copy(alpha = 0.82f) else DebugPanelAlt,
        border = BorderStroke(1.dp, WingspanTokens.Gold.copy(alpha = 0.5f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            color = if (active) WingspanArtPalette.C_FF171006 else DebugText,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun DebugSection(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DebugPanel, RoundedCornerShape(7.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = title,
            color = WingspanTokens.GoldBright,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.7.sp,
        )
        content()
    }
}

@Composable
private fun DebugLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            color = WingspanTokens.TealLight,
            fontSize = 8.5.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.widthIn(min = 74.dp, max = 130.dp),
        )
        Text(
            text = value,
            color = DebugText,
            fontSize = 8.5.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DebugStateTab(uiState: WingspanUiState, issues: List<com.example.games.wingspan.debug.WingspanDebugIssue>) {
    val state = uiState.matchState
    val context = LocalContext.current
    if (state == null) {
        Text("No active match.", color = DebugText, modifier = Modifier.padding(12.dp))
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("wingspan_debug_state_tab"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            DebugButton("Copy state") {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Wingspan state", WingspanDebug.stateDetails(state)))
                Toast.makeText(context, "State copied", Toast.LENGTH_SHORT).show()
            }
            DebugButton("Run invariant checks") {
                val found = WingspanDebug.checkInvariants(state, origin = "debug_panel")
                Toast.makeText(
                    context,
                    if (found.isEmpty()) "No invariant violations" else "${found.size} violation(s) logged",
                    Toast.LENGTH_SHORT,
                ).show()
            }
            DebugButton("Copy log") {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Wingspan log", WingspanDebug.exportText()))
                Toast.makeText(context, "Debug log copied", Toast.LENGTH_SHORT).show()
            }
        }
        Text(
            text = "scenario=${uiState.debugScenarioId ?: "-"} autoplay=${uiState.debugAutoplayActive} " +
                "speed=${uiState.debugAutoplaySpeedMs}ms steps=${uiState.debugStepsPlayed} rejected=${uiState.debugRejected} " +
                "botThinking=${uiState.isBotThinking}",
            color = WingspanTokens.TealLight,
            fontSize = 8.5.sp,
            fontFamily = FontFamily.Monospace,
        )
        if (issues.isNotEmpty()) {
            DebugSection("ISSUES (${issues.size})") {
                issues.takeLast(12).reversed().forEach { i ->
                    Text(
                        text = "#${i.seq} [${i.code}] ${i.message}",
                        color = WingspanTokens.GoldBright,
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
        val details = remember(state.actionCounter, state.phase, state.round) { WingspanDebug.stateDetails(state) }
        Text(
            text = details,
            color = DebugText,
            fontSize = 8.5.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = 11.5.sp,
            modifier = Modifier
                .fillMaxWidth()
                .background(DebugPanel, RoundedCornerShape(7.dp))
                .padding(8.dp),
        )
    }
}

@Composable
private fun DebugLogsTab(
    version: Long,
    categoryStates: Map<WingspanDebugCategory, Boolean>,
    context: Context,
) {
    val entries = remember(version) { WingspanDebug.snapshot() }
    var filter by remember { mutableStateOf<WingspanDebugCategory?>(null) }
    var showDetails by remember { mutableStateOf(true) }
    val filtered = remember(entries, filter) {
        (if (filter == null) entries else entries.filter { it.category == filter }).takeLast(400).reversed()
    }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DebugButton("All", active = filter == null) { filter = null }
            WingspanDebugCategory.entries.forEach { cat ->
                if (categoryStates[cat] != false) {
                    DebugButton(cat.label, active = filter == cat) { filter = cat }
                }
            }
            DebugButton("Copy") {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Wingspan debug log", WingspanDebug.exportText()))
                Toast.makeText(context, "Debug log copied", Toast.LENGTH_SHORT).show()
            }
            DebugButton("Save") {
                val file = WingspanDebug.writeExportFile(context)
                Toast.makeText(context, "Saved ${file.absolutePath}", Toast.LENGTH_LONG).show()
            }
            DebugButton("Details:${if (showDetails) "ON" else "OFF"}", active = showDetails) { showDetails = !showDetails }
            DebugButton("Clear") { WingspanDebug.clear() }
        }
        Text(
            text = "${filtered.size} entries (${entries.size} buffered) — newest first",
            color = WingspanTokens.TealLight,
            fontSize = 8.5.sp,
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).testTag("wingspan_debug_log_list"),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            items(filtered, key = { it.seq }) { entry ->
                val tint = when (entry.category) {
                    WingspanDebugCategory.ACTION -> WingspanTokens.TealLight
                    WingspanDebugCategory.ROUND -> WingspanTokens.GoldBright
                    WingspanDebugCategory.SCORING -> WingspanTokens.GoldBright
                    WingspanDebugCategory.BOT -> WingspanArtPalette.C_FFF0B37A
                    WingspanDebugCategory.INVARIANT -> WingspanArtPalette.C_FFFF8A75
                    WingspanDebugCategory.SCENARIO -> WingspanArtPalette.C_FF8FE3B7
                    else -> DebugText
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DebugPanel, RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "+${entry.elapsedMs}ms [${entry.category.label.uppercase()}] ${entry.message}",
                        color = tint,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (showDetails && entry.details.isNotBlank()) {
                        Text(
                            text = entry.details,
                            color = DebugMuted,
                            fontSize = 8.sp,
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
private fun DebugScenariosTab(
    uiState: WingspanUiState,
    viewModel: WingspanSessionViewModel,
    onClose: () -> Unit,
) {
    var group by remember { mutableStateOf(WingspanDebugScenarios.GROUP_FULL) }
    val infos = remember(group) { WingspanDebugScenarios.infosForGroup(group) }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DebugButton("ALL", active = group == "ALL", tag = "wingspan_debug_group_ALL") { group = "ALL" }
            WingspanDebugScenarios.groups.forEach { g ->
                DebugButton(g, active = group == g, tag = "wingspan_debug_group_$g") { group = g }
            }
            DebugButton("Auto-play", tag = "wingspan_debug_autoplay_btn") {
                WingspanDebug.log(WingspanDebugCategory.SCENARIO, "Debug panel requested live autoplay")
                viewModel.debugAutoPlayToEnd()
                onClose()
            }
            DebugButton("Stop") { viewModel.debugStopAutoPlay() }
        }
        Text(
            text = "${infos.size} scenarios · current=${uiState.debugScenarioId ?: "-"} · autoplay=${uiState.debugAutoplayActive}",
            color = WingspanTokens.TealLight,
            fontSize = 8.5.sp,
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).testTag("wingspan_debug_scenario_list"),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            items(infos, key = { it.id }) { info ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .background(DebugPanel, RoundedCornerShape(6.dp))
                        .clickable {
                            viewModel.loadDebugScenario(info.id)
                            onClose()
                        }
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                        .testTag("wingspan_debug_scenario_${info.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = info.titleEn,
                            color = DebugText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${info.id} · ${info.summaryEn}",
                            color = DebugMuted,
                            fontSize = 8.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Load scenario",
                        tint = WingspanTokens.GoldBright,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DebugAutoplayTab(
    uiState: WingspanUiState,
    viewModel: WingspanSessionViewModel,
    issues: List<com.example.games.wingspan.debug.WingspanDebugIssue>,
) {
    val state = uiState.matchState
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("wingspan_debug_autoplay_tab"),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        DebugSection("AUTOPLAY CONTROLS") {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DebugButton("Step once", tag = "wingspan_debug_step_btn") {
                    WingspanDebug.logUi("Debug step once requested")
                    viewModel.debugStepOnce()
                }
                DebugButton(
                    label = if (uiState.debugAutoplayActive) "Pause autoplay" else "Auto-play to end",
                    active = uiState.debugAutoplayActive,
                    tag = "wingspan_debug_autoplay_toggle",
                ) {
                    if (uiState.debugAutoplayActive) {
                        viewModel.debugStopAutoPlay()
                    } else {
                        WingspanDebug.log(
                            WingspanDebugCategory.SCENARIO,
                            "Debug panel start autoplay",
                            "speed=${uiState.debugAutoplaySpeedMs}",
                        )
                        viewModel.debugAutoPlayToEnd()
                    }
                }
                listOf(30L, 90L, 250L).forEach { speed ->
                    DebugButton(
                        label = "${speed}ms",
                        active = uiState.debugAutoplaySpeedMs == speed,
                        tag = "wingspan_debug_speed_$speed",
                    ) { viewModel.setDebugAutoplaySpeed(speed) }
                }
            }
            DebugLine("active", "${uiState.debugAutoplayActive} · scenario=${uiState.debugScenarioId ?: "-"}")
            DebugLine("progress", "steps=${uiState.debugStepsPlayed} rejected=${uiState.debugRejected} speed=${uiState.debugAutoplaySpeedMs}ms")
            DebugLine("phase", state?.let { "${it.phase} · round ${it.round}/4 · action#${it.actionCounter}" } ?: "no match")
            DebugLine("lastSummary", uiState.debugLastSummary ?: "-")
            if (state != null) {
                DebugLine("scores", com.example.games.wingspan.engine.WingspanEngine.scoreMatch(state).joinToString(" | ") { "#${it.rank} ${it.playerName}=${it.total}" })
            }
        }
        DebugSection("ISSUES (${issues.size})") {
            if (issues.isEmpty()) {
                Text("No issues recorded.", color = DebugMuted, fontSize = 9.sp)
            } else {
                issues.takeLast(20).reversed().forEach { i ->
                    Text(
                        text = "#${i.seq} [${i.code}] ${i.message}",
                        color = WingspanTokens.GoldBright,
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
        Text(
            text = "Tip: open LOGS after autoplay to inspect every accepted/rejected action, round-end tally and final standings.",
            color = DebugMuted,
            fontSize = 8.5.sp,
        )
    }
}

@Composable
private fun DebugSystemsTab(
    enabled: Boolean,
    verboseState: Boolean,
    categoryStates: Map<WingspanDebugCategory, Boolean>,
    version: Long,
    context: Context,
    issues: List<com.example.games.wingspan.debug.WingspanDebugIssue>,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("wingspan_debug_systems_tab"),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        DebugSection("LOGGING") {
            DebugLine("debugBuild", WingspanDebug.isDebugBuild.toString())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Logging enabled", color = DebugText, fontSize = 10.sp, modifier = Modifier.weight(1f))
                Switch(checked = enabled, onCheckedChange = { WingspanDebug.setEnabled(it) })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Verbose state in action logs", color = DebugText, fontSize = 10.sp, modifier = Modifier.weight(1f))
                Switch(checked = verboseState, onCheckedChange = { WingspanDebug.setVerboseStateSnapshots(it) })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                DebugButton("All categories ON") { WingspanDebug.setAllCategories(true) }
                DebugButton("All OFF") { WingspanDebug.setAllCategories(false) }
            }
        }
        DebugSection("CATEGORIES") {
            WingspanDebugCategory.entries.forEach { cat ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(cat.label, color = DebugText, fontSize = 10.sp, modifier = Modifier.weight(1f))
                    Switch(
                        checked = categoryStates[cat] != false,
                        onCheckedChange = { WingspanDebug.setCategoryEnabled(cat, it) },
                    )
                }
            }
        }
        DebugSection("EXPORT (${version} events · ${issues.size} issues)") {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                DebugButton("Copy log") {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Wingspan debug log", WingspanDebug.exportText()))
                    Toast.makeText(context, "Debug log copied", Toast.LENGTH_SHORT).show()
                }
                DebugButton("Save to file") {
                    val file = WingspanDebug.writeExportFile(context)
                    Toast.makeText(context, "Saved ${file.absolutePath}", Toast.LENGTH_LONG).show()
                }
                DebugButton("Clear") { WingspanDebug.clear() }
            }
        }
    }
}

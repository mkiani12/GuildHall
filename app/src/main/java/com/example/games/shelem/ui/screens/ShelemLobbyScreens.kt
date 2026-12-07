package com.example.games.shelem.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.nearby.DiscoveredTable
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.games.shelem.model.ShelemDeck
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.components.ShelemCardBack
import com.example.games.shelem.ui.components.ShelemCardFace
import com.example.games.shelem.ui.components.ShelemCarpetBackdrop
import com.example.games.shelem.ui.components.ShelemDesignStudioDialog
import com.example.games.shelem.ui.components.ShelemErrorBanner
import com.example.games.shelem.ui.components.ShelemMiniScoreRow
import com.example.games.shelem.ui.components.ShelemTableThemeSwatch
import com.example.games.shelem.ui.theme.ShelemCosmetics
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemTableTheme
import com.example.games.shelem.viewmodel.ShelemUiState

@Composable
fun ShelemPassAndPlaySetupScreen(
    uiState: ShelemUiState,
    onPlayerCountChange: (ShelemPlayerCount) -> Unit,
    onDeckVariantChange: (ShelemDeckVariant) -> Unit,
    onTargetScoreChange: (Int) -> Unit,
    onSeatNameChange: (Int, String) -> Unit,
    onToggleSeatBot: (Int) -> Unit,
    onSeatDifficultyChange: (Int, ShelemDifficulty) -> Unit,
    onStartMatch: () -> Unit,
    onResumeSavedMatch: () -> Unit,
    onDiscardSavedMatch: () -> Unit,
    onDeckSkinChange: (ShelemDeckSkin) -> Unit,
    onTableThemeChange: (ShelemTableTheme) -> Unit,
    onOpenTutorial: () -> Unit,
    onClearError: () -> Unit = {},
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { ShelemStringBundle(appStrings.isPersian) }
    val rules = uiState.rules
    var showDesign by rememberSaveable { mutableStateOf(false) }
    var showRules by rememberSaveable { mutableStateOf(false) }

    ShelemLobbyScaffold(
        strings = strings,
        theme = uiState.tableTheme,
        onBack = onBack,
        onOpenTutorial = onOpenTutorial,
        onOpenRules = { showRules = true },
    ) {
        ShelemLobbyHero(strings = strings, rules = rules, deckSkin = uiState.deckSkin)
        val errorText = if (strings.isPersian) uiState.lastErrorFa else uiState.lastErrorEn
        if (!errorText.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            ShelemErrorBanner(message = errorText, onDismiss = onClearError)
        }

        if (uiState.savedLocalMatch != null) {
            ShelemSavedMatchCard(
                strings = strings,
                progressEn = uiState.savedLocalMatch.progressEn,
                progressFa = uiState.savedLocalMatch.progressFa,
                onResume = onResumeSavedMatch,
                onDiscard = onDiscardSavedMatch,
            )
        }

        ShelemSectionCard(strings = strings, title = strings.tableRules) {
            ShelemLabeledRow(strings = strings, label = strings.playerCount) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ShelemPlayerCount.entries.forEach { count ->
                        ShelemChoiceChip(
                            label = strings.playerCountLabel(count),
                            selected = count == uiState.selectedPlayerCount,
                            onClick = { onPlayerCountChange(count) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            ShelemLabeledRow(strings = strings, label = strings.deckPreview) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShelemChoiceChip(
                        label = strings.classicDeck,
                        selected = uiState.selectedDeckVariant == ShelemDeckVariant.CLASSIC,
                        onClick = { onDeckVariantChange(ShelemDeckVariant.CLASSIC) },
                    )
                    ShelemChoiceChip(
                        label = strings.jokerDeck,
                        selected = uiState.selectedDeckVariant == ShelemDeckVariant.JOKERS,
                        onClick = { onDeckVariantChange(ShelemDeckVariant.JOKERS) },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            ShelemLabeledRow(strings = strings, label = strings.targetScore) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rules.recommendedTargetScores.forEach { score ->
                        ShelemChoiceChip(
                            label = strings.digits(score),
                            selected = uiState.selectedTargetScore == score,
                            onClick = { onTargetScoreChange(score) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = strings.scoreSummaryLine(rules),
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 9.sp,
                lineHeight = 13.sp,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
        }

        ShelemSectionCard(strings = strings, title = strings.seats) {
            uiState.passAndPlaySeats.forEachIndexed { index, seat ->
                ShelemSeatEditorRow(
                    strings = strings,
                    index = index,
                    seat = seat,
                    isLocal = index == 0,
                    onNameChange = { onSeatNameChange(index, it) },
                    onToggleBot = { onToggleSeatBot(index) },
                    onDifficulty = { onSeatDifficultyChange(index, it) },
                )
                if (index < uiState.passAndPlaySeats.lastIndex) {
                    Spacer(Modifier.height(7.dp))
                }
            }
        }

        ShelemSectionCard(strings = strings, title = strings.designStudio) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy((-14).dp)) {
                    val ace = remember { ShelemDeck.standardCards.first { it.id == "HA" } }
                    ShelemCardFace(
                        card = ace,
                        skin = uiState.deckSkin,
                        isPersian = strings.isPersian,
                        modifier = Modifier.width(46.dp),
                        showPointBadge = false,
                    )
                    ShelemCardBack(
                        skin = uiState.deckSkin,
                        modifier = Modifier.width(46.dp),
                    )
                    ShelemCardFace(
                        card = com.example.games.shelem.model.ShelemCard.JOKER_RED,
                        skin = uiState.deckSkin,
                        isPersian = strings.isPersian,
                        modifier = Modifier.width(46.dp),
                        showPointBadge = false,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = strings.deckSkinName(uiState.deckSkin),
                        color = Color(0xFFFFF1D4),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                    )
                    Text(
                        text = "${strings.deckSkinName(uiState.deckSkin)} · ${strings.tableThemeName(uiState.tableTheme)}",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 9.sp,
                        maxLines = 2,
                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                    )
                }
                ShelemChoiceChip(
                    label = strings.designStudio,
                    selected = false,
                    onClick = { showDesign = true },
                )
            }
        }

        if (uiState.selectedDeckVariant == ShelemDeckVariant.CLASSIC &&
            uiState.selectedPlayerCount == ShelemPlayerCount.THREE
        ) {
            ShelemInfoCard(strings = strings) {
                Text(
                    text = strings.threePlayerClassicNote,
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 9.sp,
                    lineHeight = 14.sp,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
            }
        }
        if (uiState.selectedDeckVariant == ShelemDeckVariant.CLASSIC &&
            uiState.selectedPlayerCount == ShelemPlayerCount.FIVE
        ) {
            ShelemInfoCard(strings = strings) {
                Text(
                    text = strings.fivePlayerClassicNote,
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 9.sp,
                    lineHeight = 14.sp,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
            }
        }
        if (uiState.selectedDeckVariant == ShelemDeckVariant.JOKERS) {
            ShelemInfoCard(strings = strings) {
                Text(
                    text = if (rules.usesBarcode) strings.barcodeHelp else strings.jokerDeck,
                    color = Color.White.copy(alpha = 0.66f),
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.barcodeHelp,
                    color = Color.White.copy(alpha = 0.42f),
                    fontSize = 9.sp,
                    lineHeight = 13.sp,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
            }
        }

        Button(
            onClick = onStartMatch,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFC99A44),
                contentColor = Color(0xFF211307),
            ),
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = strings.startMatch,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
        }
        Spacer(Modifier.height(18.dp))
    }

    if (showDesign) {
        ShelemDesignStudioDialog(
            strings = strings,
            initialDeck = uiState.deckSkin,
            initialTable = uiState.tableTheme,
            onDismiss = { showDesign = false },
            onApply = { deck, table ->
                onDeckSkinChange(deck)
                onTableThemeChange(table)
                showDesign = false
            },
        )
    }
    if (showRules) {
        ShelemRulesDialog(strings = strings, rules = rules, onDismiss = { showRules = false })
    }
}

@Composable
fun ShelemNearbyLobbyScreen(
    uiState: ShelemUiState,
    nearbyState: NearbyConnectionUiState,
    onHost: () -> Unit,
    onScan: () -> Unit,
    onConnect: (String, String, String?) -> Unit,
    onAddBot: () -> Unit,
    onRemoveBot: () -> Unit,
    onStartMatch: () -> Unit,
    onStop: () -> Unit,
    onDeckVariantChange: (ShelemDeckVariant) -> Unit = {},
    onTargetScoreChange: (Int) -> Unit = {},
    onDeckSkinChange: (ShelemDeckSkin) -> Unit,
    onTableThemeChange: (ShelemTableTheme) -> Unit,
    onOpenTutorial: () -> Unit,
    onClearError: () -> Unit = {},
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { ShelemStringBundle(appStrings.isPersian) }
    val rules = uiState.rules
    var showDesign by rememberSaveable { mutableStateOf(false) }
    var showRules by rememberSaveable { mutableStateOf(false) }
    val isHost = nearbyState.role == NearbyRole.HOST
    val canStart = isHost && (uiState.nearbyRoster.size + 1) in 3..5
    BackHandler {
        onStop()
        onBack()
    }

    ShelemLobbyScaffold(
        strings = strings,
        theme = uiState.tableTheme,
        onBack = onBack,
        onOpenTutorial = onOpenTutorial,
        onOpenRules = { showRules = true },
    ) {
        ShelemLobbyHero(strings = strings, rules = rules, deckSkin = uiState.deckSkin)
        val errorText = if (strings.isPersian) uiState.lastErrorFa else uiState.lastErrorEn
        if (!errorText.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            ShelemErrorBanner(message = errorText, onDismiss = onClearError)
        }

        if (isHost) {
            ShelemSectionCard(strings = strings, title = strings.tableRules) {
                ShelemLabeledRow(strings = strings, label = strings.deckPreview) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShelemChoiceChip(
                            label = strings.classicDeck,
                            selected = uiState.selectedDeckVariant == ShelemDeckVariant.CLASSIC,
                            onClick = { onDeckVariantChange(ShelemDeckVariant.CLASSIC) },
                        )
                        ShelemChoiceChip(
                            label = strings.jokerDeck,
                            selected = uiState.selectedDeckVariant == ShelemDeckVariant.JOKERS,
                            onClick = { onDeckVariantChange(ShelemDeckVariant.JOKERS) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                ShelemLabeledRow(strings = strings, label = strings.targetScore) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rules.recommendedTargetScores.forEach { score ->
                            ShelemChoiceChip(
                                label = strings.digits(score),
                                selected = uiState.selectedTargetScore == score,
                                onClick = { onTargetScoreChange(score) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.scoreSummaryLine(rules),
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 9.sp,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
            }
        }

        ShelemSectionCard(strings = strings, title = strings.nearby) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onHost,
                    enabled = nearbyState.role != NearbyRole.HOST,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFC99A44),
                        contentColor = Color(0xFF211307),
                    ),
                    shape = RoundedCornerShape(11.dp),
                ) {
                    Text(strings.hostNearby, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onScan) {
                    Text(strings.scan, color = Color(0xFFE4BD72), fontSize = 10.sp)
                }
                if (nearbyState.role != NearbyRole.IDLE) {
                    TextButton(onClick = onStop) {
                        Text(strings.cancel, color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = nearbyState.errorMessage ?: nearbyState.statusMessage,
                color = if (nearbyState.errorMessage != null) Color(0xFFFF9C9C) else Color.White.copy(alpha = 0.55f),
                fontSize = 9.sp,
                lineHeight = 13.sp,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
            if (nearbyState.discoveredTables.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.scan,
                    color = Color(0xFFE4BD72),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
                nearbyState.discoveredTables.forEach { table ->
                    DiscoveredTableRow(table, strings, onConnect)
                }
            }
        }

        ShelemSectionCard(strings = strings, title = strings.players) {
            val syncedHost = uiState.nearbyRoster.firstOrNull { it.host }
            val hostRow = syncedHost ?: com.example.games.chinatown.model.LobbySeat(
                id = nearbyState.connectedHostPlayerId ?: uiState.localPlayerId,
                name = nearbyState.connectedHostName ?: uiState.localDisplayName,
                colorIndex = 0,
                ready = true,
                host = true,
                avatarId = uiState.localAvatarId,
            )
            val roster = (listOf(hostRow) + uiState.nearbyRoster.filterNot { it.id == hostRow.id || it.host })
            roster.forEach { seat ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (seat.isBot) Color(0xFFE4BD72) else Color(0xFF9FE0B4)),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = seat.name,
                        color = Color(0xFFFFF1D4),
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                    )
                    Text(
                        text = when {
                            seat.host -> strings.host
                            seat.isBot -> strings.bot
                            else -> strings.guest
                        },
                        color = Color.White.copy(alpha = 0.42f),
                        fontSize = 8.sp,
                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                    )
                }
                Spacer(Modifier.height(5.dp))
            }
            if (isHost) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onAddBot, enabled = roster.size < 5) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color(0xFFE4BD72))
                        Text(strings.addSeat, color = Color(0xFFE4BD72), fontSize = 9.sp)
                    }
                    if (roster.any { it.isBot }) {
                        TextButton(onClick = onRemoveBot) {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = Color.White.copy(alpha = 0.5f))
                            Text(strings.removeSeat, color = Color.White.copy(alpha = 0.5f), fontSize = 9.sp)
                        }
                    }
                }
            }
        }

        ShelemSectionCard(strings = strings, title = strings.deckPreview) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShelemDeckPreview(uiState.deckSkin, strings, modifier = Modifier.weight(1f))
                ShelemChoiceChip(
                    label = strings.designStudio,
                    selected = false,
                    onClick = { showDesign = true },
                )
            }
        }

        if (isHost) {
            Button(
                onClick = onStartMatch,
                enabled = canStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFC99A44),
                    contentColor = Color(0xFF211307),
                ),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.startMatch, fontWeight = FontWeight.Bold)
            }
            if (!canStart) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.playerCount,
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else if (nearbyState.role == NearbyRole.GUEST) {
            Text(
                text = strings.waitingForOthers,
                color = Color(0xFFE4BD72),
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(18.dp))
    }

    if (showDesign) {
        ShelemDesignStudioDialog(
            strings = strings,
            initialDeck = uiState.deckSkin,
            initialTable = uiState.tableTheme,
            onDismiss = { showDesign = false },
            onApply = { deck, table ->
                onDeckSkinChange(deck)
                onTableThemeChange(table)
                showDesign = false
            },
        )
    }
    if (showRules) {
        ShelemRulesDialog(strings = strings, rules = rules, onDismiss = { showRules = false })
    }
}

@Composable
private fun DiscoveredTableRow(
    table: DiscoveredTable,
    strings: ShelemStringBundle,
    onConnect: (String, String, String?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 5.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .clickable { onConnect(table.endpointId, table.tableName, table.hostPlayerId) }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = table.tableName,
                color = Color(0xFFFFF1D4),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (table.inMatch) strings.playing else strings.open,
                color = if (table.inMatch) Color(0xFFFF9C9C) else Color(0xFF9FE0B4),
                fontSize = 8.sp,
            )
        }
        Text(
            text = strings.join,
            color = Color(0xFFE4BD72),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun ShelemLobbyScaffold(
    strings: ShelemStringBundle,
    theme: ShelemTableTheme,
    onBack: () -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenRules: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        ShelemCarpetBackdrop(theme = theme, modifier = Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xAA0C0508))
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = strings.back, tint = Color(0xFFFFF1D4))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = strings.title,
                            color = Color(0xFFFFF3D8),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                        )
                        Text(
                            text = strings.subtitle,
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                        )
                    }
                    IconButton(onClick = onOpenRules) {
                        Icon(Icons.Filled.MenuBook, contentDescription = strings.rules, tint = Color(0xFFE4BD72))
                    }
                    IconButton(onClick = onOpenTutorial) {
                        Icon(Icons.Filled.Style, contentDescription = strings.tutorial, tint = Color(0xFFFFF1D4))
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun ShelemLobbyHero(
    strings: ShelemStringBundle,
    rules: ShelemRules,
    deckSkin: ShelemDeckSkin,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xD916090E),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Color(0xFFE4BD72).copy(alpha = 0.36f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = strings.title,
                    color = Color(0xFFFFF3D8),
                    fontSize = 32.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                )
                Text(
                    text = strings.tagline,
                    color = Color(0xFFE4BD72),
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = rules.tableSummaryEn().takeIf { !strings.isPersian }
                        ?: rules.tableSummaryFa(),
                    color = Color.White.copy(alpha = 0.52f),
                    fontSize = 8.sp,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy((-18).dp)) {
                val ace = remember { ShelemDeck.standardCards.first { it.id == "SA" } }
                ShelemCardFace(
                    card = ace,
                    skin = deckSkin,
                    isPersian = strings.isPersian,
                    modifier = Modifier.width(52.dp),
                    showPointBadge = false,
                )
                ShelemCardFace(
                    card = com.example.games.shelem.model.ShelemCard.JOKER_RED,
                    skin = deckSkin,
                    isPersian = strings.isPersian,
                    modifier = Modifier.width(52.dp),
                    showPointBadge = false,
                )
                ShelemCardBack(
                    skin = deckSkin,
                    modifier = Modifier.width(52.dp),
                )
            }
        }
    }
}

@Composable
private fun ShelemSectionCard(
    strings: ShelemStringBundle,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Spacer(Modifier.height(10.dp))
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xCC14080C),
        border = androidx.compose.foundation.BorderStroke(
            0.8.dp,
            Color.White.copy(alpha = 0.10f),
        ),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = title,
                color = Color(0xFFE4BD72),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
            Spacer(Modifier.height(7.dp))
            content()
        }
    }
}

@Composable
private fun ShelemLabeledRow(
    strings: ShelemStringBundle,
    label: String,
    content: @Composable () -> Unit,
) {
    Column {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.45f),
            fontSize = 8.sp,
            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
        )
        Spacer(Modifier.height(3.dp))
        content()
    }
}

@Composable
private fun ShelemChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) Color(0xFFC99A44) else Color.White.copy(alpha = 0.05f))
            .border(
                0.8.dp,
                if (selected) Color(0xFFFFE1A3) else Color.White.copy(alpha = 0.14f),
                RoundedCornerShape(9.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF211307) else Color(0xFFFFF1D4).copy(alpha = 0.8f),
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

@Composable
private fun ShelemSeatEditorRow(
    strings: ShelemStringBundle,
    index: Int,
    seat: com.example.games.shelem.model.ShelemSeatDraft,
    isLocal: Boolean,
    onNameChange: (String) -> Unit,
    onToggleBot: () -> Unit,
    onDifficulty: (ShelemDifficulty) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.035f))
            .padding(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isLocal) Color(0xFFC99A44) else Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = strings.digits(index + 1),
                    color = if (isLocal) Color(0xFF211307) else Color.White.copy(alpha = 0.7f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(8.dp))
            OutlinedTextField(
                value = seat.name,
                onValueChange = onNameChange,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                singleLine = true,
                enabled = !isLocal,
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = Color(0xFFFFF1D4),
                    fontSize = 11.sp,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFFE4BD72),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                    disabledBorderColor = Color.White.copy(alpha = 0.07f),
                    focusedContainerColor = Color.White.copy(alpha = 0.03f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.03f),
                    disabledContainerColor = Color.White.copy(alpha = 0.02f),
                ),
            )
            Spacer(Modifier.width(8.dp))
            if (isLocal) {
                Text(
                    text = strings.you,
                    color = Color(0xFF9FE0B4),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                Switch(
                    checked = seat.isBot,
                    onCheckedChange = { onToggleBot() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF211307),
                        checkedTrackColor = Color(0xFFC99A44),
                        uncheckedThumbColor = Color.White.copy(alpha = 0.6f),
                        uncheckedTrackColor = Color.White.copy(alpha = 0.12f),
                    ),
                    modifier = Modifier.size(42.dp, 28.dp),
                )
            }
        }
        if (seat.isBot && !isLocal) {
            Spacer(Modifier.height(5.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ShelemDifficulty.entries.forEach { difficulty ->
                    ShelemChoiceChip(
                        label = strings.difficultyLabel(difficulty),
                        selected = seat.difficulty == difficulty,
                        onClick = { onDifficulty(difficulty) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ShelemDeckPreview(
    deckSkin: ShelemDeckSkin,
    strings: ShelemStringBundle,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy((-12).dp)) {
        val ace = remember { ShelemDeck.standardCards.first { it.id == "DA" } }
        ShelemCardFace(
            card = ace,
            skin = deckSkin,
            isPersian = strings.isPersian,
            modifier = Modifier.width(44.dp),
            showPointBadge = false,
        )
        ShelemCardBack(skin = deckSkin, modifier = Modifier.width(44.dp))
        ShelemCardFace(
            card = com.example.games.shelem.model.ShelemCard.BARCODE,
            skin = deckSkin,
            isPersian = strings.isPersian,
            modifier = Modifier.width(44.dp),
            showPointBadge = false,
        )
    }
}

@Composable
private fun ShelemSavedMatchCard(
    strings: ShelemStringBundle,
    progressEn: String,
    progressFa: String,
    onResume: () -> Unit,
    onDiscard: () -> Unit,
) {
    Spacer(Modifier.height(10.dp))
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xCC1B2A1B),
        border = androidx.compose.foundation.BorderStroke(
            0.8.dp,
            Color(0xFF9FE0B4).copy(alpha = 0.4f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF9FE0B4))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = strings.savedMatch,
                    color = Color(0xFF9FE0B4),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (strings.isPersian) progressFa else progressEn,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 9.sp,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
            }
            TextButton(onClick = onResume) {
                Text(strings.resume, color = Color(0xFF9FE0B4), fontSize = 10.sp)
            }
            TextButton(onClick = onDiscard) {
                Text(strings.discardSaved, color = Color.White.copy(alpha = 0.4f), fontSize = 8.sp)
            }
        }
    }
}

@Composable
private fun ShelemInfoCard(
    strings: ShelemStringBundle,
    content: @Composable ColumnScope.() -> Unit,
) {
    Spacer(Modifier.height(10.dp))
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xCC1A0D11),
        border = androidx.compose.foundation.BorderStroke(
            0.8.dp,
            Color(0xFFE4BD72).copy(alpha = 0.24f),
        ),
    ) {
        Column(Modifier.padding(12.dp)) {
            content()
        }
    }
}

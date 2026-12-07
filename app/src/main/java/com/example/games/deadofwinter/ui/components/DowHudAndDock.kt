package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.profile.PixelAvatarImage
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowSymbol
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.viewmodel.DowUiState

@Composable
fun DowGameHud(
    uiState: DowUiState,
    strings: DowStrings,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenLog: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRoster: () -> Unit,
    onOpenCrisis: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = uiState.gameState ?: return
    val objective = state.mainObjective()
    val eval = com.example.games.deadofwinter.engine.DowEngine.evaluateMainObjective(state)
    val crisis = state.currentCrisis()
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xFF17130F), Color(0xFF0C0A08))))
            .border(1.dp, DowTokens.Brass.copy(alpha = 0.22f)),
    ) {
        val narrowTitle = maxWidth < 620.dp
        if (maxWidth < 480.dp) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    HudIcon(Icons.Outlined.Close, strings.t("Leave", "خروج"), onExit)
                    Column(Modifier.weight(1f)) {
                        Text(
                            strings.title.uppercase(),
                            color = DowTokens.ParchmentLight,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            letterSpacing = 1.1.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            if (strings.isPersian) objective.titleFa else objective.titleEn,
                            color = DowTokens.Parchment.copy(alpha = 0.58f),
                            fontSize = 7.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    HudRound(state.round, state.maxRounds, strings)
                    HudResourceCompact(strings.morale, state.colony.morale, if (state.colony.morale <= 2) DowTokens.Oxblood else DowTokens.Moss)
                    HudResourceCompact(strings.food, state.colony.food, DowTokens.Moss)
                    HudResourceCompact(strings.waste, state.colony.waste.size, DowTokens.Rust)
                    HudResourceCompact(strings.helpless, state.colony.helpless, DowTokens.Frost)
                }
                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(30.dp).horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (crisis != null) {
                        CrisisMiniCard(
                            title = if (strings.isPersian) crisis.titleFa else crisis.titleEn,
                            symbols = crisis.preventSymbols.joinToString(" · ") { symbolLabel(it, strings) },
                            strings = strings,
                            onClick = onOpenCrisis,
                        )
                    }
                    HudObjective(eval.progress, eval.target, strings)
                    RosterMini(state, strings, onOpenRoster)
                    HudIcon(if (soundEnabled) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff, strings.t("Sound", "صدا"), onToggleSound)
                    HudIcon(Icons.Outlined.MilitaryTech, strings.stats, onOpenStats)
                    HudIcon(Icons.Outlined.Campaign, strings.log, onOpenLog)
                    HudIcon(Icons.Outlined.MenuBook, strings.rules, onOpenRules)
                    HudIcon(Icons.Outlined.Inventory2, strings.t("Stories", "داستان‌ها"), onOpenArchive)
                    HudIcon(Icons.Outlined.MoreHoriz, strings.settings, onOpenSettings)
                }
            }
        } else if (maxWidth < 1100.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                HudIcon(Icons.Outlined.Close, strings.t("Leave", "خروج"), onExit)
                Column(Modifier.width(if (narrowTitle) 116.dp else 148.dp)) {
                    Text(
                        strings.title.uppercase(),
                        color = DowTokens.ParchmentLight,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.0.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (strings.isPersian) objective.titleFa else objective.titleEn,
                        color = DowTokens.Parchment.copy(alpha = 0.58f),
                        fontSize = 7.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                HudRound(state.round, state.maxRounds, strings)
                HudResourceCompact(strings.morale, state.colony.morale, if (state.colony.morale <= 2) DowTokens.Oxblood else DowTokens.Moss)
                HudResourceCompact(strings.food, state.colony.food, DowTokens.Moss)
                HudResourceCompact(strings.waste, state.colony.waste.size, DowTokens.Rust)
                HudResourceCompact(strings.helpless, state.colony.helpless, DowTokens.Frost)
                Row(
                    modifier = Modifier.weight(1f).height(32.dp).horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (crisis != null) {
                        CrisisMiniCard(
                            title = if (strings.isPersian) crisis.titleFa else crisis.titleEn,
                            symbols = crisis.preventSymbols.joinToString(" · ") { symbolLabel(it, strings) },
                            strings = strings,
                            onClick = onOpenCrisis,
                        )
                    }
                    HudObjective(eval.progress, eval.target, strings)
                    RosterMini(state, strings, onOpenRoster)
                    HudIcon(if (soundEnabled) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff, strings.t("Sound", "صدا"), onToggleSound)
                    HudIcon(Icons.Outlined.MilitaryTech, strings.stats, onOpenStats)
                    HudIcon(Icons.Outlined.Campaign, strings.log, onOpenLog)
                    HudIcon(Icons.Outlined.MenuBook, strings.rules, onOpenRules)
                    HudIcon(Icons.Outlined.Inventory2, strings.t("Stories", "داستان‌ها"), onOpenArchive)
                    HudIcon(Icons.Outlined.MoreHoriz, strings.settings, onOpenSettings)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HudIcon(Icons.Outlined.Close, strings.t("Leave", "خروج"), onExit)
                Column(Modifier.width(178.dp)) {
                    Text(
                        strings.title.uppercase(),
                        color = DowTokens.ParchmentLight,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        letterSpacing = 1.6.sp,
                        maxLines = 1,
                    )
                    Text(
                        if (strings.isPersian) objective.titleFa else objective.titleEn,
                        color = DowTokens.Parchment.copy(alpha = 0.58f),
                        fontSize = 8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                HudRound(state.round, state.maxRounds, strings)
                HudResource(strings.morale, state.colony.morale, if (state.colony.morale <= 2) DowTokens.Oxblood else DowTokens.Moss)
                HudResource(strings.food, state.colony.food, DowTokens.Moss)
                HudResource(strings.waste, state.colony.waste.size, DowTokens.Rust)
                HudResource(strings.helpless, state.colony.helpless, DowTokens.Frost)
                HudObjective(eval.progress, eval.target, strings)
                if (crisis != null) {
                    CrisisMiniCard(
                        title = if (strings.isPersian) crisis.titleFa else crisis.titleEn,
                        symbols = crisis.preventSymbols.joinToString(" · ") { symbolLabel(it, strings) },
                        strings = strings,
                        onClick = onOpenCrisis,
                    )
                }
                Spacer(Modifier.weight(1f))
                RosterMini(state, strings, onOpenRoster)
                HudIcon(if (soundEnabled) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff, strings.t("Sound", "صدا"), onToggleSound)
                HudIcon(Icons.Outlined.MilitaryTech, strings.stats, onOpenStats)
                HudIcon(Icons.Outlined.Campaign, strings.log, onOpenLog)
                HudIcon(Icons.Outlined.MenuBook, strings.rules, onOpenRules)
                HudIcon(Icons.Outlined.Inventory2, strings.t("Stories", "داستان‌ها"), onOpenArchive)
                HudIcon(Icons.Outlined.MoreHoriz, strings.settings, onOpenSettings)
            }
        }
    }
}

@Composable
private fun HudIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(DowTokens.Parchment.copy(alpha = 0.06f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = DowTokens.Parchment.copy(alpha = 0.78f), modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun HudRound(round: Int, max: Int, strings: DowStrings) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(strings.round.uppercase(), color = DowTokens.Parchment.copy(alpha = 0.48f), fontSize = 6.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        Text("${strings.digit(round)}/${strings.digit(max)}", color = DowTokens.Bone, fontSize = 13.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun HudResource(label: String, value: Int, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label.uppercase(), color = DowTokens.Parchment.copy(alpha = 0.45f), fontSize = 6.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(3.dp))
            Text(value.toString(), color = DowTokens.Bone, fontSize = 13.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun HudResourceCompact(label: String, value: Int, accent: Color) {
    Column(Modifier.width(31.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label.uppercase(),
            color = DowTokens.Parchment.copy(alpha = 0.45f),
            fontSize = 5.4.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.3.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(3.dp))
            Text(value.toString(), color = DowTokens.Bone, fontSize = 12.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun HudObjective(progress: Int, target: Int, strings: DowStrings) {
    Column(Modifier.width(64.dp)) {
        Text(
            "${strings.objective.uppercase()} ${strings.digit(progress)}/${strings.digit(target)}",
            color = DowTokens.Parchment.copy(alpha = 0.5f),
            fontSize = 6.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
            maxLines = 1,
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(DowTokens.Parchment.copy(alpha = 0.12f)),
        ) {
            val fraction = if (target <= 0) 0f else (progress.toFloat() / target).coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth(fraction).height(4.dp).background(if (progress >= target) DowTokens.Moss else DowTokens.Hazard))
        }
    }
}

@Composable
private fun CrisisMiniCard(title: String, symbols: String, strings: DowStrings, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .width(172.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(DowTokens.Oxblood.copy(alpha = 0.42f))
            .border(1.dp, DowTokens.Oxblood.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(Icons.Outlined.Warning, strings.crisis, tint = DowTokens.Bone, modifier = Modifier.size(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = DowTokens.Bone, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(symbols, color = DowTokens.Hazard, fontSize = 6.sp, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }
}

@Composable
private fun RosterMini(state: DowGameState, strings: DowStrings, onOpen: () -> Unit) {
    Row(
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onOpen).padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        state.players.take(5).forEach { player ->
            val active = state.activePlayer()?.id == player.id
            Box(
                modifier = Modifier
                    .size(if (active) 28.dp else 23.dp)
                    .clip(CircleShape)
                    .border(
                        if (active) 2.dp else 1.dp,
                        if (active) DowTokens.Gold else DowTokens.PlayerColors[player.colorIndex.coerceIn(0, 4)],
                        CircleShape,
                    ),
            ) {
                PixelAvatarImage(player.avatarId, Modifier.size(if (active) 28.dp else 23.dp).clip(CircleShape))
            }
        }
    }
}

@Composable
fun DowCommandDeck(
    state: DowGameState,
    strings: DowStrings,
    selectedSurvivorId: String?,
    selectedDieIndex: Int,
    isMyTurn: Boolean,
    canResolveColony: Boolean,
    onSelectSurvivor: (String) -> Unit,
    onSelectDie: (Int) -> Unit,
    onMove: () -> Unit,
    onSearch: () -> Unit,
    onAttack: () -> Unit,
    onBarricade: () -> Unit,
    onAbility: (String) -> Unit,
    onOpenHand: () -> Unit,
    onMore: () -> Unit,
    onEndTurn: () -> Unit,
    onResolveColony: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = state.activePlayer() ?: return
    val survivor = active.survivorById(selectedSurvivorId)?.takeIf { !it.isDead }
        ?: active.livingSurvivors().firstOrNull()
    val locationId = survivor?.locationId.orEmpty()
    val location = state.locations[locationId]
    val zombiesHere = if (locationId == com.example.games.deadofwinter.data.DowBoard.COLONY_ID) {
        state.colony.entranceZombies.sum()
    } else {
        (location?.zombies ?: 0) + (location?.specialZombies ?: 0)
    }
    val enemiesHere = state.players.filter { it.id != active.id }.any { p ->
        p.livingSurvivors().any { it.locationId == locationId }
    }
    val banditsHere = location?.bandits ?: 0
    val attackReq = if (survivor != null) com.example.games.deadofwinter.engine.DowEngine.effectiveAttack(state, active, survivor) else 6
    val searchReq = if (survivor != null) com.example.games.deadofwinter.engine.DowEngine.effectiveSearch(state, active, survivor) else 6
    val canSearchHere = survivor != null && locationId != com.example.games.deadofwinter.data.DowBoard.COLONY_ID &&
        (location?.itemDeck?.isNotEmpty() == true) && active.unusedDice.any { it >= searchReq }
    val canAttack = survivor != null && (zombiesHere > 0 || banditsHere > 0 || enemiesHere) && active.unusedDice.any { it >= attackReq }
    val canBarricade = survivor != null && active.unusedDice.isNotEmpty() && if (locationId == com.example.games.deadofwinter.data.DowBoard.COLONY_ID) {
        state.colony.entranceZombies.indices.any { state.colony.entranceZombies[it] + state.colony.entranceBarricades[it] < 3 }
    } else {
        location != null && location.zombies + location.specialZombies + location.barricades < 3
    }
    val abilityAvailable = survivor?.let { sv ->
        val def = DowContent.survivorById(sv.cardId)
        def != null && !def.passive && def.abilityKind != com.example.games.deadofwinter.model.DowAbilityKind.NONE &&
            def.abilityKind != com.example.games.deadofwinter.model.DowAbilityKind.FLAVOR &&
            (!def.abilityOncePerRound || !sv.abilityUsedThisRound) &&
            (def.abilityCost == 0 || active.unusedDice.any { it >= def.abilityCost })
    } ?: false

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xFF17130F).copy(alpha = 0.98f), Color(0xFF0A0907))))
            .border(1.dp, DowTokens.Brass.copy(alpha = 0.26f)),
    ) {
        if (maxWidth < 760.dp) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        Modifier.size(32.dp).clip(CircleShape)
                            .border(2.dp, DowTokens.PlayerColors[active.colorIndex.coerceIn(0, 4)], CircleShape),
                    ) {
                        PixelAvatarImage(active.avatarId, Modifier.size(32.dp).clip(CircleShape))
                    }
                    Column(Modifier.width(104.dp)) {
                        Text(active.name, color = DowTokens.Bone, fontSize = 10.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            buildString {
                                append(
                                    if (locationId == com.example.games.deadofwinter.data.DowBoard.COLONY_ID) {
                                        strings.t("The Colony", "کلنی")
                                    } else {
                                        DowContent.locationById(locationId)?.let { if (strings.isPersian) it.nameFa else it.nameEn }
                                            ?: strings.t("On the road", "در راه")
                                    },
                                )
                                if (zombiesHere > 0) append(" · ${zombiesHere}☠")
                                if (banditsHere > 0) append(" · ${banditsHere}⚑")
                            },
                            color = if (active.isBot) DowTokens.Frost else DowTokens.Moss,
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.4.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        active.livingSurvivors().take(4).forEach { sv ->
                            val def = DowContent.survivorById(sv.cardId)
                            DowStandee(
                                playerColor = DowTokens.playerColor(active.colorIndex),
                                label = def?.name ?: "?",
                                avatarId = active.avatarId,
                                selected = survivor?.instanceId == sv.instanceId,
                                wounds = sv.totalWounds(),
                                frostbite = sv.frostbite > 0,
                                onClick = { onSelectSurvivor(sv.instanceId) },
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Box(Modifier.width(1.dp).height(24.dp).background(DowTokens.Parchment.copy(alpha = 0.14f)))
                        active.unusedDice.forEachIndexed { index, value ->
                            DowDie(
                                value = value,
                                selected = selectedDieIndex == index,
                                enabled = isMyTurn,
                                onClick = { onSelectDie(index) },
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        active.usedDice.forEach { value -> DowDie(value, spent = true, enabled = false, modifier = Modifier.size(20.dp)) }
                        if (active.unusedDice.isEmpty()) {
                            Text("—", color = DowTokens.Parchment.copy(alpha = 0.35f), fontSize = 10.sp)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CommandButton(Icons.Outlined.Groups, strings.move, isMyTurn && survivor?.movedThisTurn == false, onMove)
                        CommandButton(Icons.Outlined.Inventory2, strings.search, isMyTurn && canSearchHere, onSearch)
                        CommandButton(Icons.Outlined.Warning, strings.attack, isMyTurn && canAttack, onAttack)
                        CommandButton(Icons.Outlined.Shield, strings.barricade, isMyTurn && canBarricade, onBarricade)
                        CommandButton(Icons.Outlined.MilitaryTech, strings.ability, isMyTurn && abilityAvailable, {
                            if (survivor != null) onAbility(survivor.instanceId)
                        })
                        CommandButton(Icons.Outlined.Handshake, strings.playItem, isMyTurn, onOpenHand)
                        CommandButton(Icons.Outlined.MoreHoriz, strings.t("More", "بیشتر"), isMyTurn, onMore, accent = DowTokens.Steel)
                    }
                    if (state.phaseEnum() == DowPhase.COLONY_PHASE) {
                        CommandButton(Icons.Outlined.PlayArrow, strings.resolveColonyPhase, canResolveColony, onResolveColony, accent = DowTokens.Moss, wide = true)
                    } else {
                        CommandButton(Icons.Outlined.PlayArrow, strings.endTurn, isMyTurn, onEndTurn, accent = DowTokens.Oxblood, wide = true)
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.width(228.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape)
                            .border(2.dp, DowTokens.PlayerColors[active.colorIndex.coerceIn(0, 4)], CircleShape),
                    ) {
                        PixelAvatarImage(active.avatarId, Modifier.size(38.dp).clip(CircleShape))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(active.name, color = DowTokens.Bone, fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (active.isBot) strings.t("BOT", "ربات") else strings.t("YOUR TURN", "نوبت شما"),
                            color = if (active.isBot) DowTokens.Frost else DowTokens.Moss,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(0.dp), verticalAlignment = Alignment.CenterVertically) {
                    active.livingSurvivors().take(4).forEach { sv ->
                        val def = DowContent.survivorById(sv.cardId)
                        DowStandee(
                            playerColor = DowTokens.playerColor(active.colorIndex),
                            label = def?.name ?: "?",
                            avatarId = active.avatarId,
                            selected = survivor?.instanceId == sv.instanceId,
                            wounds = sv.totalWounds(),
                            frostbite = sv.frostbite > 0,
                            onClick = { onSelectSurvivor(sv.instanceId) },
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.t("DICE", "تاس"), color = DowTokens.Parchment.copy(alpha = 0.4f), fontSize = 6.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        active.unusedDice.forEachIndexed { index, value ->
                            DowDie(
                                value = value,
                                selected = selectedDieIndex == index,
                                enabled = isMyTurn,
                                onClick = { onSelectDie(index) },
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        active.usedDice.forEach { value -> DowDie(value, spent = true, enabled = false, modifier = Modifier.size(24.dp)) }
                        if (active.unusedDice.isEmpty()) {
                            Text("—", color = DowTokens.Parchment.copy(alpha = 0.35f), fontSize = 10.sp)
                        }
                    }
                }
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CommandButton(Icons.Outlined.Groups, strings.move, isMyTurn && survivor?.movedThisTurn == false, onMove)
                    CommandButton(Icons.Outlined.Inventory2, strings.search, isMyTurn && canSearchHere, onSearch)
                    CommandButton(Icons.Outlined.Warning, strings.attack, isMyTurn && canAttack, onAttack)
                    CommandButton(Icons.Outlined.Shield, strings.barricade, isMyTurn && canBarricade, onBarricade)
                    CommandButton(Icons.Outlined.MilitaryTech, strings.ability, isMyTurn && abilityAvailable, {
                        if (survivor != null) onAbility(survivor.instanceId)
                    })
                    CommandButton(Icons.Outlined.Handshake, strings.playItem, isMyTurn, onOpenHand)
                    CommandButton(Icons.Outlined.MoreHoriz, strings.t("More", "بیشتر"), isMyTurn, onMore, accent = DowTokens.Steel)
                }
                if (state.phaseEnum() == DowPhase.COLONY_PHASE) {
                    CommandButton(Icons.Outlined.PlayArrow, strings.resolveColonyPhase, canResolveColony, onResolveColony, accent = DowTokens.Moss, wide = true)
                } else {
                    CommandButton(Icons.Outlined.PlayArrow, strings.endTurn, isMyTurn, onEndTurn, accent = DowTokens.Oxblood, wide = true)
                }
            }
        }
    }
}

@Composable
private fun CommandButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    accent: Color = DowTokens.Brass,
    wide: Boolean = false,
) {
    Column(
        modifier = Modifier
            .width(if (wide) 86.dp else 58.dp)
            .height(54.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(
                if (enabled) {
                    if (wide) accent.copy(alpha = 0.92f) else DowTokens.Parchment.copy(alpha = 0.92f)
                } else {
                    DowTokens.Parchment.copy(alpha = 0.08f)
                },
            )
            .border(
                1.dp,
                if (enabled) DowTokens.Ink.copy(alpha = 0.55f) else DowTokens.Parchment.copy(alpha = 0.08f),
                RoundedCornerShape(5.dp),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 3.dp)
            .testTag("dow_action_$label"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            icon,
            label,
            tint = when {
                !enabled -> DowTokens.Parchment.copy(alpha = 0.22f)
                wide -> DowTokens.Bone
                else -> DowTokens.Ink
            },
            modifier = Modifier.size(17.dp),
        )
        Text(
            label,
            color = when {
                !enabled -> DowTokens.Parchment.copy(alpha = 0.22f)
                wide -> DowTokens.Bone
                else -> DowTokens.Ink
            },
            fontSize = if (wide) 7.5.sp else 7.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun DowItemCardFace(
    item: DowItemDef,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val kindColor = when (item.kind) {
        DowItemKind.FOOD -> DowTokens.Moss
        DowItemKind.FUEL -> DowTokens.Rust
        DowItemKind.MEDICINE -> DowTokens.Crimson
        DowItemKind.WEAPON -> DowTokens.Oxblood
        DowItemKind.TOOL -> DowTokens.Hazard
        DowItemKind.SURVIVOR -> DowTokens.Frost
        DowItemKind.BULLET -> DowTokens.Charcoal
        DowItemKind.EXPERIMENT -> DowTokens.Moss
        DowItemKind.JUNK -> DowTokens.ParchmentDark
    }
    val headerHeight = if (compact) 56.dp else 84.dp
    val rulesText = (if (strings.isPersian) item.textFa else item.text)
        .ifBlank { if (strings.isPersian) item.equipTextFa else item.equipText }
        .ifBlank { if (strings.isPersian) item.nameFa else item.name }
    Column(
        modifier = modifier
            .shadow(if (selected) 10.dp else 5.dp, RoundedCornerShape(5.dp))
            .clip(RoundedCornerShape(5.dp))
            .background(Brush.verticalGradient(listOf(DowTokens.ParchmentLight, DowTokens.Parchment, DowTokens.ParchmentWarm)))
            .border(if (selected) 2.dp else 1.dp, if (selected) DowTokens.Oxblood else DowTokens.Ink.copy(alpha = 0.62f), RoundedCornerShape(5.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight)
                .background(Brush.linearGradient(listOf(kindColor.copy(alpha = 0.82f), DowTokens.Charcoal))),
        ) {
            Image(
                painter = painterResource(itemPhotoRes(item.kind)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Canvas(Modifier.fillMaxSize()) {
                drawRect(kindColor.copy(alpha = 0.28f))
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.08f), Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                    ),
                )
                repeat(34) { i ->
                    val x = ((i * 61 + 13) % 200) / 200f * size.width
                    val y = ((i * 37 + 7) % 100) / 100f * size.height
                    drawCircle(Color.White.copy(alpha = 0.05f), 1f + (i % 3), Offset(x, y))
                }
                // Engraved halo behind the kind icon.
                drawCircle(
                    Color.Black.copy(alpha = 0.25f),
                    size.minDimension * 0.28f,
                    Offset(size.width * 0.5f, size.height * 0.45f),
                    style = Stroke(1.5f),
                )
                drawCircle(
                    DowTokens.Bone.copy(alpha = 0.10f),
                    size.minDimension * 0.21f,
                    Offset(size.width * 0.5f, size.height * 0.45f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    itemKindLabel(item.kind, strings),
                    color = DowTokens.Bone.copy(alpha = 0.8f),
                    fontSize = 6.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.32f), RoundedCornerShape(2.dp))
                        .padding(horizontal = 4.dp, vertical = 1.5.dp),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "✦",
                    color = DowTokens.Bone.copy(alpha = 0.45f),
                    fontSize = 9.sp,
                )
            }
            Icon(
                kindIcon(item.kind),
                null,
                tint = DowTokens.Bone.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.Center).size(if (compact) 26.dp else 36.dp),
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(headerHeight)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.72f)))),
            )
            Text(
                if (strings.isPersian) item.nameFa else item.name,
                color = DowTokens.Bone,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Black,
                fontSize = if (compact) 11.sp else 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 7.dp, vertical = 4.dp),
            )
        }
        Box(Modifier.fillMaxWidth().height(3.dp).background(kindColor))
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                item.symbols.take(4).forEach { symbol -> SymbolChip(symbol, strings, compact) }
                if (item.symbols.isEmpty()) {
                    Text(
                        strings.t("NO SYMBOL", "بدون نماد"),
                        color = DowTokens.Ink.copy(alpha = 0.38f),
                        fontSize = 6.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp,
                    )
                }
            }
            if (!compact) {
                Spacer(Modifier.height(4.dp))
                Text(
                    rulesText,
                    color = DowTokens.Ink.copy(alpha = 0.84f),
                    fontSize = 9.sp,
                    lineHeight = 12.5.sp,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.weight(1f))
            Icon(
                kindIcon(item.kind),
                null,
                tint = DowTokens.Ink.copy(alpha = 0.055f),
                modifier = Modifier.align(Alignment.End).size(if (compact) 34.dp else 52.dp),
            )
            if (!compact && item.tags.isNotEmpty()) {
                Text(
                    item.tags.take(3).joinToString(" · ") { it.uppercase() },
                    color = DowTokens.Ink.copy(alpha = 0.38f),
                    fontSize = 5.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DowTokens.Ink)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (item.equippable) {
                    strings.t("EQUIPPABLE", "قابل تجهیز")
                } else {
                    strings.t("DISCARD TO USE", "برای استفاده دور بینداز")
                },
                color = DowTokens.Parchment.copy(alpha = 0.7f),
                fontSize = 6.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.9.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun itemPhotoRes(kind: DowItemKind): Int = when (kind) {
    DowItemKind.FOOD -> R.drawable.img_dow_loc_grocery
    DowItemKind.FUEL -> R.drawable.img_dow_loc_gas
    DowItemKind.MEDICINE -> R.drawable.img_dow_loc_hospital
    DowItemKind.WEAPON -> R.drawable.img_dow_loc_police
    DowItemKind.BULLET -> R.drawable.img_dow_loc_police
    DowItemKind.TOOL -> R.drawable.img_dow_loc_school
    DowItemKind.SURVIVOR -> R.drawable.img_dow_loc_library
    DowItemKind.EXPERIMENT -> R.drawable.img_dow_loc_hospital
    DowItemKind.JUNK -> R.drawable.img_dow_loc_library
}

@Composable
private fun SymbolChip(symbol: DowSymbol, strings: DowStrings, compact: Boolean) {
    val color = when (symbol) {
        DowSymbol.FOOD -> DowTokens.Moss
        DowSymbol.FUEL -> DowTokens.Rust
        DowSymbol.MEDICINE -> DowTokens.Crimson
        DowSymbol.TOOL -> DowTokens.Hazard
        DowSymbol.WEAPON -> DowTokens.Oxblood
        DowSymbol.SURVIVOR -> DowTokens.Frost
        DowSymbol.BULLET -> DowTokens.Charcoal
        DowSymbol.JUNK -> DowTokens.ParchmentDark
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .background(color.copy(alpha = 0.22f))
            .border(0.5.dp, color.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
            .padding(horizontal = 3.dp, vertical = 1.dp),
    ) {
        Text(symbolLabel(symbol, strings), color = DowTokens.Ink, fontSize = if (compact) 6.sp else 7.sp, fontWeight = FontWeight.Bold)
    }
}

fun kindIcon(kind: DowItemKind): ImageVector = when (kind) {
    DowItemKind.FOOD -> Icons.Outlined.Restaurant
    DowItemKind.FUEL -> Icons.Outlined.LocalGasStation
    DowItemKind.MEDICINE -> Icons.Outlined.HealthAndSafety
    DowItemKind.WEAPON -> Icons.Outlined.Warning
    DowItemKind.TOOL -> Icons.Outlined.Build
    DowItemKind.SURVIVOR -> Icons.Outlined.Person
    DowItemKind.BULLET -> Icons.Outlined.Shield
    DowItemKind.EXPERIMENT -> Icons.Outlined.Science
    DowItemKind.JUNK -> Icons.Outlined.Delete
}

fun symbolLabel(symbol: DowSymbol, strings: DowStrings): String = when (symbol) {
    DowSymbol.FOOD -> strings.t("Food", "غذا")
    DowSymbol.FUEL -> strings.t("Fuel", "سوخت")
    DowSymbol.MEDICINE -> strings.t("Medicine", "دارو")
    DowSymbol.TOOL -> strings.t("Tool", "ابزار")
    DowSymbol.WEAPON -> strings.t("Weapon", "سلاح")
    DowSymbol.SURVIVOR -> strings.t("Survivor", "بازمانده")
    DowSymbol.BULLET -> strings.t("Bullet", "گلوله")
    DowSymbol.JUNK -> strings.t("Junk", "آشغال")
}

fun itemKindLabel(kind: DowItemKind, strings: DowStrings): String = when (kind) {
    DowItemKind.FOOD -> strings.t("Food", "غذا")
    DowItemKind.FUEL -> strings.t("Fuel", "سوخت")
    DowItemKind.MEDICINE -> strings.t("Medicine", "دارو")
    DowItemKind.WEAPON -> strings.t("Weapon", "سلاح")
    DowItemKind.TOOL -> strings.t("Tool", "ابزار")
    DowItemKind.SURVIVOR -> strings.t("Survivor", "بازمانده")
    DowItemKind.BULLET -> strings.t("Bullet", "گلوله")
    DowItemKind.EXPERIMENT -> strings.t("Experiment", "آزمایش")
    DowItemKind.JUNK -> strings.t("Junk", "آشغال")
}

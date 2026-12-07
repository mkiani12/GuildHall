package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.Gavel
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.profile.PixelAvatarImage
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSymbol
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.viewmodel.DowUiState

@Composable
fun DowTopHud(
    uiState: DowUiState,
    strings: DowStrings,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenLog: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenSettings: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = uiState.gameState ?: return
    val objective = state.mainObjective()
    val eval = com.example.games.deadofwinter.engine.DowEngine.evaluateMainObjective(state)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(DowTokens.Ink.copy(alpha = 0.96f), DowTokens.Charcoal.copy(alpha = 0.92f)),
                ),
            )
            .border(1.dp, DowTokens.Gold.copy(alpha = 0.28f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(
                text = strings.title.uppercase(),
                color = DowTokens.ParchmentLight,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                letterSpacing = 1.4.sp,
            )
            Text(
                text = if (strings.isPersian) objective.titleFa else objective.titleEn,
                color = DowTokens.Parchment.copy(alpha = 0.68f),
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HudChip(strings.round, "${strings.digit(state.round)}/${strings.digit(state.maxRounds)}", DowTokens.Hazard)
        HudChip(strings.morale, strings.digit(state.colony.morale), if (state.colony.morale <= 2) DowTokens.Oxblood else DowTokens.Green)
        HudChip(strings.food, strings.digit(state.colony.food), DowTokens.Moss)
        HudChip(strings.waste, strings.digit(state.colony.waste.size), DowTokens.Rust)
        HudChip(strings.helpless, strings.digit(state.colony.helpless), DowTokens.Frost)
        HudChip(
            strings.objective,
            "${strings.digit(eval.progress)}/${strings.digit(eval.target)}",
            if (eval.complete) DowTokens.Green else DowTokens.Gold,
        )
        IconHeaderButton(if (soundEnabled) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff, onToggleSound)
        IconHeaderButton(Icons.Outlined.MilitaryTech, onOpenStats)
        IconHeaderButton(Icons.Outlined.Campaign, onOpenLog)
        IconHeaderButton(Icons.Outlined.MenuBook, onOpenRules)
        IconHeaderButton(Icons.Outlined.Inventory2, onOpenArchive)
        IconHeaderButton(Icons.Outlined.MoreHoriz, onOpenSettings)
        IconHeaderButton(Icons.Outlined.Close, onExit)
    }
}

@Composable
private fun HudChip(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(color.copy(alpha = 0.17f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(7.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, color = DowTokens.Parchment.copy(alpha = 0.68f), fontSize = 7.5.sp, maxLines = 1)
        Text(value, color = DowTokens.ParchmentLight, fontWeight = FontWeight.Black, fontSize = 11.sp)
    }
}

@Composable
private fun IconHeaderButton(icon: ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(DowTokens.Parchment.copy(alpha = 0.08f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = DowTokens.ParchmentLight, modifier = Modifier.size(17.dp))
    }
}

@Composable
fun DowPlayerRail(
    uiState: DowUiState,
    strings: DowStrings,
    canKickPlayers: Boolean,
    onViewPlayerProfile: (String) -> Unit,
    onKickPlayer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = uiState.gameState ?: return
    Column(
        modifier = modifier
            .width(184.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(DowTokens.Ink.copy(alpha = 0.88f))
            .border(1.dp, DowTokens.Gold.copy(alpha = 0.26f), RoundedCornerShape(12.dp))
            .padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            strings.survivors.uppercase(),
            color = DowTokens.Gold,
            fontWeight = FontWeight.Black,
            fontSize = 9.sp,
            letterSpacing = 1.sp,
        )
        state.players.forEach { player ->
            val active = state.activePlayer()?.id == player.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (active) DowTokens.Crimson.copy(alpha = 0.20f) else Color.Transparent)
                    .clickable { onViewPlayerProfile(player.id) }
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .border(if (active) 2.dp else 1.dp, DowTokens.playerColor(player.colorIndex), CircleShape),
                ) {
                    PixelAvatarImage(player.avatarId, Modifier.size(28.dp).clip(CircleShape))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        player.name,
                        color = if (player.isEliminated) DowTokens.Parchment.copy(alpha = 0.38f) else DowTokens.ParchmentLight,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        buildString {
                            append(strings.digit(player.livingSurvivors().size))
                            append(" ")
                            append(strings.survivors)
                            if (player.isBot) append(" · " + strings.t("BOT", "ربات"))
                            if (player.isExiled) append(" · ${strings.exile}")
                        },
                        color = DowTokens.Parchment.copy(alpha = 0.55f),
                        fontSize = 7.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (active) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(DowTokens.Hazard))
                }
                if (canKickPlayers && !player.isBot && player.disconnectedAtEpochMs != null) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(DowTokens.Oxblood.copy(alpha = 0.5f))
                            .clickable { onKickPlayer(player.id) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Close, null, tint = DowTokens.ParchmentLight, modifier = Modifier.size(12.dp))
                    }
                }
            }
        }
        val own = state.playerById(uiState.viewingPlayerId)
        if (own?.secretObjectiveId != null && !state.isCoop()) {
            Spacer(Modifier.height(2.dp))
            val objective = DowContent.secretObjectiveById(if (own.isExiled) own.exileObjectiveId else own.secretObjectiveId)
            if (objective != null) {
                Text(
                    text = strings.t("SECRET: ", "پنهان: ") + if (strings.isPersian) objective.titleFa else objective.titleEn,
                    color = if (own.isBetrayer) DowTokens.Crimson else DowTokens.Gold,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = strings.t("Your secret objective is hidden", "هدف پنهان شما مخفی است"),
                    color = DowTokens.Parchment.copy(alpha = 0.45f),
                    fontSize = 7.5.sp,
                )
            }
        }
    }
}

@Composable
fun DowActionDock(
    state: DowGameState,
    strings: DowStrings,
    selectedSurvivorId: String?,
    selectedDieIndex: Int,
    isMyTurn: Boolean,
    canResolveColony: Boolean,
    onSelectDie: (Int) -> Unit,
    onOpenMove: () -> Unit,
    onSearch: (Int) -> Unit,
    onOpenAttack: () -> Unit,
    onBarricade: () -> Unit,
    onCleanWaste: () -> Unit,
    canBuildImprovement: Boolean,
    onBuildImprovement: () -> Unit,
    canContainRaxxon: Boolean,
    onContainRaxxon: () -> Unit,
    onOpenAttract: () -> Unit,
    onUseAbility: (String) -> Unit,
    onOpenHand: () -> Unit,
    onOpenCrisis: () -> Unit,
    onOpenVote: () -> Unit,
    onEndTurn: () -> Unit,
    onResolveColony: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = state.activePlayer() ?: return
    val survivor = active.survivorById(selectedSurvivorId)?.takeIf { !it.isDead }
        ?: active.livingSurvivors().firstOrNull()
    val locationId = survivor?.locationId ?: ""
    val location = state.locations[locationId]
    val zombiesHere = if (locationId == com.example.games.deadofwinter.data.DowBoard.COLONY_ID) {
        state.colony.entranceZombies.sum()
    } else {
        (location?.zombies ?: 0) + (location?.specialZombies ?: 0)
    }
    val banditsHere = location?.bandits ?: 0
    val die = active.unusedDice.getOrNull(selectedDieIndex)
    val attackReq = if (survivor != null) com.example.games.deadofwinter.engine.DowEngine.effectiveAttack(state, active, survivor) else 6
    val searchReq = if (survivor != null) com.example.games.deadofwinter.engine.DowEngine.effectiveSearch(state, active, survivor) else 6
    val hasDie = active.unusedDice.isNotEmpty()
    val canSearchHere = survivor != null && locationId != com.example.games.deadofwinter.data.DowBoard.COLONY_ID &&
        (location?.itemDeck?.isNotEmpty() == true) && active.unusedDice.any { it >= searchReq }
    val enemySurvivorsHere = state.players.filter { it.id != active.id }.any { p ->
        p.livingSurvivors().any { it.locationId == locationId }
    }
    val canAttackHere = survivor != null && (zombiesHere > 0 || enemySurvivorsHere || banditsHere > 0) &&
        active.unusedDice.any { it >= attackReq }
    val canBandit = survivor != null && banditsHere > 0 && active.unusedDice.any { it >= 4 }
    val abilityAvailable = survivor?.let { sv ->
        val def = DowContent.survivorById(sv.cardId)
        def != null && !def.passive && def.abilityKind != com.example.games.deadofwinter.model.DowAbilityKind.NONE &&
            def.abilityKind != com.example.games.deadofwinter.model.DowAbilityKind.FLAVOR &&
            (!def.abilityOncePerRound || !sv.abilityUsedThisRound) &&
            (def.abilityCost == 0 || active.unusedDice.any { it >= def.abilityCost })
    } ?: false
    val canBarricade = survivor != null && hasDie && if (locationId == com.example.games.deadofwinter.data.DowBoard.COLONY_ID) {
        state.colony.entranceZombies.indices.any { state.colony.entranceZombies[it] + state.colony.entranceBarricades[it] < 3 }
    } else {
        location != null && location.zombies + location.specialZombies + location.barricades < 3
    }
    val canClean = survivor != null && locationId == com.example.games.deadofwinter.data.DowBoard.COLONY_ID && hasDie
    val canAttract = survivor != null && hasDie && state.locations.any { (id, l) -> id != locationId && l.zombies > 0 }
    val canVote = !state.isCoop() && !state.settings.isPrisonersDilemma() && !active.votedThisTurn &&
        state.players.count { !it.isEliminated && !it.isExiled } > 1

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(DowTokens.Charcoal.copy(alpha = 0.96f), DowTokens.Ink.copy(alpha = 0.98f)),
                ),
            )
            .border(1.dp, DowTokens.Gold.copy(alpha = 0.24f))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = active.name,
                color = DowTokens.ParchmentLight,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = "· ${strings.turn}",
                color = DowTokens.Parchment.copy(alpha = 0.55f),
                fontSize = 8.sp,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = strings.t("Action dice", "تاس‌های عمل"),
                color = DowTokens.Parchment.copy(alpha = 0.55f),
                fontSize = 7.5.sp,
            )
            active.unusedDice.forEachIndexed { index, value ->
                DiceChip(
                    value = value,
                    selected = selectedDieIndex == index,
                    used = false,
                    enabled = isMyTurn,
                    onClick = { onSelectDie(index) },
                )
            }
            active.usedDice.forEach { value -> DiceChip(value, false, true, false) {} }
            if (active.unusedDice.isEmpty()) {
                Text("—", color = DowTokens.Parchment.copy(alpha = 0.4f), fontSize = 10.sp)
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            ActionButton(Icons.Outlined.Groups, strings.move, isMyTurn && survivor?.movedThisTurn == false, onOpenMove)
            ActionButton(Icons.Outlined.Inventory2, strings.search, isMyTurn && canSearchHere, { onSearch(0) })
            ActionButton(Icons.Outlined.Warning, strings.attack, isMyTurn && (canAttackHere || canBandit), onOpenAttack)
            ActionButton(Icons.Outlined.Shield, strings.barricade, isMyTurn && canBarricade, onBarricade)
            ActionButton(Icons.Outlined.Delete, strings.cleanWaste, isMyTurn && canClean, onCleanWaste)
            ActionButton(Icons.Outlined.Campaign, strings.attract, isMyTurn && canAttract, onOpenAttract)
            ActionButton(Icons.Outlined.MilitaryTech, strings.ability, isMyTurn && abilityAvailable, {
                if (survivor != null) onUseAbility(survivor.instanceId)
            })
            if (state.settings.hasModule(com.example.games.deadofwinter.model.DowModule.IMPROVEMENTS)) {
                ActionButton(Icons.Outlined.Build, strings.buildImprovement, isMyTurn && canBuildImprovement, onBuildImprovement)
            }
            if (state.raxxon != null) {
                ActionButton(Icons.Outlined.Science, strings.containRaxxon, isMyTurn && canContainRaxxon, onContainRaxxon)
            }
            ActionButton(Icons.Outlined.Handshake, strings.playItem, isMyTurn, onOpenHand)
            ActionButton(Icons.Outlined.HealthAndSafety, strings.crisis, isMyTurn && active.hand.isNotEmpty() && !active.isExiled, onOpenCrisis)
            ActionButton(Icons.Outlined.Campaign, strings.vote, isMyTurn && canVote, onOpenVote)
            Spacer(Modifier.width(4.dp))
            if (state.phaseEnum() == DowPhase.COLONY_PHASE) {
                ActionButton(Icons.Outlined.PlayArrow, strings.resolveColonyPhase, canResolveColony, onResolveColony)
            } else {
                ActionButton(Icons.Outlined.PlayArrow, strings.endTurn, isMyTurn, onEndTurn)
            }
        }
    }
}

@Composable
private fun DiceChip(value: Int, selected: Boolean, used: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(if (selected) 28.dp else 24.dp)
            .clip(CircleShape)
            .background(
                when {
                    used -> DowTokens.Ink.copy(alpha = 0.6f)
                    value >= 5 -> DowTokens.Green.copy(alpha = 0.8f)
                    value >= 3 -> DowTokens.Hazard.copy(alpha = 0.8f)
                    else -> DowTokens.Frost.copy(alpha = 0.8f)
                },
            )
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) DowTokens.ParchmentLight else DowTokens.Ink.copy(alpha = 0.5f),
                CircleShape,
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(value.toString(), color = if (used) DowTokens.Parchment.copy(alpha = 0.3f) else DowTokens.Ink, fontWeight = FontWeight.Black, fontSize = 11.sp)
    }
}

@Composable
private fun ActionButton(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(59.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (enabled) DowTokens.Parchment.copy(alpha = 0.13f) else DowTokens.Ink.copy(alpha = 0.35f))
            .border(
                1.dp,
                if (enabled) DowTokens.Gold.copy(alpha = 0.35f) else DowTokens.Parchment.copy(alpha = 0.08f),
                RoundedCornerShape(7.dp),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 3.dp)
            .testTag("dow_action_$label"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Icon(
            icon,
            label,
            tint = if (enabled) DowTokens.ParchmentLight else DowTokens.Parchment.copy(alpha = 0.24f),
            modifier = Modifier.size(16.dp),
        )
        Text(
            label,
            color = if (enabled) DowTokens.Parchment.copy(alpha = 0.85f) else DowTokens.Parchment.copy(alpha = 0.24f),
            fontSize = 7.sp,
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
        DowItemKind.EXPERIMENT -> DowTokens.Green
        DowItemKind.JUNK -> DowTokens.ParchmentDark
    }
    val shape = RoundedCornerShape(11.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(DowTokens.ParchmentLight)
            .border(if (selected) 2.5.dp else 1.dp, if (selected) DowTokens.Crimson else DowTokens.Ink.copy(alpha = 0.55f), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 56.dp else 74.dp)
                .background(Brush.linearGradient(listOf(kindColor.copy(alpha = 0.82f), DowTokens.Charcoal))),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxWidth().height(if (compact) 56.dp else 74.dp)) {
                repeat(34) { i ->
                    val x = ((i * 47 + 11) % 200) / 200f * size.width
                    val y = ((i * 31 + 7) % 100) / 100f * size.height
                    drawCircle(Color.White.copy(alpha = 0.08f), (i % 3 + 1).toFloat(), androidx.compose.ui.geometry.Offset(x, y))
                }
            }
            Icon(kindIcon(item.kind), null, tint = DowTokens.ParchmentLight.copy(alpha = 0.92f), modifier = Modifier.size(if (compact) 26.dp else 34.dp))
        }
        Column(Modifier.padding(horizontal = 7.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = if (strings.isPersian) item.nameFa else item.name,
                color = DowTokens.Ink,
                fontWeight = FontWeight.Black,
                fontSize = if (compact) 10.sp else 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                item.symbols.take(3).forEach { symbol -> SymbolChip(symbol, compact) }
            }
            if (!compact) {
                Text(
                    text = if (strings.isPersian) item.textFa else item.text,
                    color = DowTokens.Ink.copy(alpha = 0.78f),
                    fontSize = 8.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = if (item.equippable) strings.equipped else strings.t("Discard to use", "برای استفاده دور بینداز"),
                color = DowTokens.Ink.copy(alpha = 0.5f),
                fontSize = 6.5.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DowTokens.ParchmentDark.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SymbolChip(symbol: DowSymbol, compact: Boolean) {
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
            .clip(RoundedCornerShape(3.dp))
            .background(color.copy(alpha = 0.25f))
            .border(0.5.dp, color.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
            .padding(horizontal = 3.dp, vertical = 1.dp),
    ) {
        Text(symbol.name.take(3), color = DowTokens.Ink, fontSize = if (compact) 5.5.sp else 6.5.sp, fontWeight = FontWeight.Bold)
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

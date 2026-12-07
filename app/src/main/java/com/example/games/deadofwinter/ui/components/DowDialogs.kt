package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.core.profile.PixelAvatarImage
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowCrossroadsDef
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.model.DowLocationState
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.viewmodel.DowUiState

@Composable
private fun DowDialogFrame(
    title: String,
    subtitle: String? = null,
    strings: DowStrings,
    onDismiss: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = { onDismiss?.invoke() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.94f)
                    .shadow(18.dp, RoundedCornerShape(6.dp))
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(DowTokens.ParchmentLight, DowTokens.Parchment, DowTokens.ParchmentWarm),
                        ),
                    )
                    .border(2.dp, DowTokens.Ink.copy(alpha = 0.82f), RoundedCornerShape(6.dp)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color(0xFF1B1611), Color(0xFF0C0A08))))
                        .border(0.dp, Color.Transparent)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DowWaxSeal("★", Modifier.size(28.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            title,
                            color = DowTokens.Bone,
                            fontWeight = FontWeight.Black,
                            fontSize = 19.sp,
                            letterSpacing = 1.sp,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(subtitle, color = DowTokens.Parchment.copy(alpha = 0.66f), fontSize = 9.sp)
                        }
                    }
                    if (onDismiss != null) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(DowTokens.Oxblood)
                                .border(1.dp, DowTokens.Bone.copy(alpha = 0.3f), CircleShape)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.Close, strings.close, tint = DowTokens.Bone, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    content()
                }
            }
        }
    }
}

@Composable
fun DowHandDialog(
    uiState: DowUiState,
    strings: DowStrings,
    onDismiss: () -> Unit,
    onPlayItem: (itemId: String, targetSurvivorId: String?, locationId: String?) -> Unit,
    onToggleCardSelection: (String) -> Unit,
    onClearSelection: () -> Unit,
    onAddToCrisis: () -> Unit,
    onHandOff: (fromSurvivorId: String, toSurvivorId: String, itemId: String) -> Unit,
) {
    val state = uiState.gameState ?: return
    val player = state.playerById(uiState.viewingPlayerId) ?: return
    val selectedCards = uiState.selectedCardIds
    var selectedItem by remember { mutableStateOf<DowItemDef?>(null) }
    var crisisMode by remember { mutableStateOf(false) }
    var handOffItem by remember { mutableStateOf<Pair<DowSurvivorState, String>?>(null) }
    val objective = DowContent.secretObjectiveById(if (player.isExiled) player.exileObjectiveId else player.secretObjectiveId)

    DowDialogFrame(
        title = strings.t("Hand & Equipment", "دست و تجهیزات"),
        subtitle = "${player.name} · ${strings.digit(player.hand.size)} ${strings.items}",
        strings = strings,
        onDismiss = onDismiss,
    ) {
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (objective != null && !state.isCoop()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFD9C7A0))
                        .border(1.dp, DowTokens.Ink.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DowWaxSeal("★", Modifier.size(30.dp), DowTokens.Oxblood)
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = strings.secretObjective.uppercase(),
                            color = DowTokens.Oxblood,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.sp,
                            letterSpacing = 1.2.sp,
                        )
                        Text(
                            text = if (strings.isPersian) objective.titleFa else objective.titleEn,
                            color = DowTokens.Ink,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                        )
                    }
                    Text(
                        text = if (strings.isPersian) objective.goal.descriptionFa else objective.goal.descriptionEn,
                        color = DowTokens.Ink.copy(alpha = 0.7f),
                        fontSize = 8.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(220.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (crisisMode) DowTokens.Crimson else DowTokens.Ink)
                        .border(1.dp, DowTokens.Bone.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                        .clickable {
                            crisisMode = !crisisMode
                            onClearSelection()
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (crisisMode) strings.t("CANCEL CRISIS", "لغو بحران") else strings.addToCrisis.uppercase(),
                        color = DowTokens.Bone,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp,
                    )
                }
                Text(
                    strings.t("Select cards to contribute face-down to this round's crisis.", "کارت‌هایی را برای کمک پنهانی به بحران این دور انتخاب کنید."),
                    color = DowTokens.Ink.copy(alpha = 0.62f),
                    fontSize = 8.5.sp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "${strings.digit(player.hand.size)} ${strings.items}",
                    color = DowTokens.Ink.copy(alpha = 0.45f),
                    fontSize = 8.sp,
                )
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(148.dp),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                items(player.hand, key = { it }) { itemId ->
                    val item = DowContent.itemById(itemId) ?: return@items
                    Box {
                        DowItemCardFace(
                            item = item,
                            strings = strings,
                            modifier = Modifier.fillMaxWidth().height(212.dp),
                            selected = itemId in selectedCards,
                            onClick = {
                                if (crisisMode) onToggleCardSelection(itemId) else selectedItem = item
                            },
                        )
                        if (crisisMode && itemId in selectedCards) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                null,
                                tint = DowTokens.Crimson,
                                modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).size(20.dp),
                            )
                        }
                    }
                }
            }
            if (crisisMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = onAddToCrisis,
                        enabled = selectedCards.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Crimson),
                    ) {
                        Text("${strings.addToCrisis} (${strings.digit(selectedCards.size)})", fontSize = 10.sp)
                    }
                    TextButton(onClick = onClearSelection) { Text(strings.cancel, fontSize = 10.sp) }
                    Spacer(Modifier.weight(1f))
                    Text(
                        strings.t("${player.hand.size} cards in hand", "${strings.digit(player.hand.size)} کارت در دست"),
                        color = DowTokens.Ink.copy(alpha = 0.55f),
                        fontSize = 8.sp,
                    )
                }
            }
            val equipped = player.survivors.flatMap { survivor ->
                survivor.equippedItemIds.map { survivor to it }
            }
            if (equipped.isNotEmpty()) {
                Text(strings.equipped, color = DowTokens.Oxblood, fontWeight = FontWeight.Black, fontSize = 9.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    equipped.forEach { (survivor, itemId) ->
                        val item = DowContent.itemById(itemId) ?: return@forEach
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(DowTokens.ParchmentDark.copy(alpha = 0.6f))
                                .clickable { handOffItem = survivor to itemId }
                                .padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                (DowContent.survivorById(survivor.cardId)?.name ?: "?").split(" ").firstOrNull() ?: "?",
                                color = DowTokens.Ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                            )
                            Text(if (strings.isPersian) item.nameFa else item.name, color = DowTokens.Ink, fontSize = 8.sp)
                        }
                    }
                }
            }
        }
    }

    handOffItem?.let { (from, itemId) ->
        DowHandOffDialog(
            player = player,
            from = from,
            itemId = itemId,
            strings = strings,
            onDismiss = { handOffItem = null },
            onPick = { toId ->
                handOffItem = null
                onDismiss()
                onHandOff(from.instanceId, toId, itemId)
            },
        )
    }

    selectedItem?.let { item ->
        DowPlayItemDialog(
            item = item,
            state = state,
            playerId = player.id,
            strings = strings,
            onDismiss = { selectedItem = null },
            onConfirm = { targetSurvivorId, locationId ->
                selectedItem = null
                onDismiss()
                onPlayItem(item.id, targetSurvivorId, locationId)
            },
        )
    }
}

@Composable
private fun DowHandOffDialog(
    player: com.example.games.deadofwinter.model.DowPlayerState,
    from: DowSurvivorState,
    itemId: String,
    strings: DowStrings,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val item = DowContent.itemById(itemId)
    val targets = player.livingSurvivors().filter { it.instanceId != from.instanceId && it.locationId == from.locationId }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DowTokens.Parchment,
        title = { Text(strings.handOff, color = DowTokens.Ink, fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "${if (strings.isPersian) item?.nameFa else item?.name} · ${DowContent.survivorById(from.cardId)?.name}",
                    color = DowTokens.Ink.copy(alpha = 0.7f),
                    fontSize = 9.sp,
                )
                if (targets.isEmpty()) {
                    Text(strings.t("No other survivor of yours shares this location.", "بازمانده دیگری از شما در این مکان نیست."), color = DowTokens.Oxblood, fontSize = 9.sp)
                }
                targets.forEach { target ->
                    val def = DowContent.survivorById(target.cardId)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(DowTokens.ParchmentDark.copy(alpha = 0.4f))
                            .clickable { onPick(target.instanceId) }
                            .padding(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(def?.name ?: "?", color = DowTokens.Ink, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.weight(1f))
                        Text("ATK ${def?.attack ?: "-"} · SRC ${def?.search ?: "-"}", color = DowTokens.Ink.copy(alpha = 0.55f), fontSize = 7.5.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(strings.cancel, color = DowTokens.Ink) } },
    )
}

@Composable
private fun DowPlayItemDialog(
    item: DowItemDef,
    state: DowGameState,
    playerId: String,
    strings: DowStrings,
    onDismiss: () -> Unit,
    onConfirm: (targetSurvivorId: String?, locationId: String?) -> Unit,
) {
    val player = state.playerById(playerId) ?: return
    var targetSurvivor by remember { mutableStateOf(player.livingSurvivors().firstOrNull()?.instanceId) }
    val drawLocation = remember(item) {
        if (item.playEffect == DowPlayEffect.DRAW_ITEM) {
            player.livingSurvivors().firstOrNull()?.locationId?.takeIf { it != DowBoard.COLONY_ID }
                ?: state.locations.keys.firstOrNull()
        } else null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DowTokens.Parchment,
        title = {
            Text(
                if (strings.isPersian) item.nameFa else item.name,
                color = DowTokens.Ink,
                fontWeight = FontWeight.Black,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (strings.isPersian) item.textFa else item.text,
                    color = DowTokens.Ink.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                )
                if (item.equippable) {
                    Text(strings.t("Equip to:", "تجهیز به:"), color = DowTokens.Oxblood, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    player.livingSurvivors().forEach { survivor ->
                        val def = DowContent.survivorById(survivor.cardId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (targetSurvivor == survivor.instanceId) DowTokens.Crimson.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable { targetSurvivor = survivor.instanceId }
                                .padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(if (targetSurvivor == survivor.instanceId) DowTokens.Crimson else DowTokens.ParchmentDark))
                            Text(def?.name ?: "?", color = DowTokens.Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("ATK ${def?.attack ?: "-"} · SRCH ${def?.search ?: "-"}", color = DowTokens.Ink.copy(alpha = 0.55f), fontSize = 8.sp)
                        }
                    }
                }
                if (drawLocation != null) {
                    Text(strings.t("Draw from: ${DowBoard.nameFor(drawLocation, false)}", "کشیدن از: ${DowBoard.nameFor(drawLocation, true)}"), color = DowTokens.Ink.copy(alpha = 0.65f), fontSize = 9.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(targetSurvivor, drawLocation) },
                colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Oxblood),
            ) { Text(strings.confirm, fontSize = 10.sp) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel, color = DowTokens.Ink) } },
    )
}

@Composable
fun DowCrisisDialog(
    uiState: DowUiState,
    strings: DowStrings,
    onDismiss: () -> Unit,
    onAddCards: (List<String>) -> Unit,
) {
    val state = uiState.gameState ?: return
    val crisis = state.currentCrisis() ?: return
    val player = state.playerById(uiState.viewingPlayerId)
    var selected by remember { mutableStateOf(setOf<String>()) }
    val eligible = state.players.count { !it.isExiled && !it.isEliminated && !it.isLoneWolf }.coerceAtLeast(1)
    val contributed = state.crisisContributions.sumOf { it.itemIds.size }
    DowDialogFrame(
        title = if (strings.isPersian) crisis.titleFa else crisis.titleEn,
        subtitle = "${strings.crisis} · ${strings.digit(eligible)} ${strings.t("needed", "لازم")}",
        strings = strings,
        onDismiss = onDismiss,
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(DowTokens.Oxblood.copy(alpha = 0.10f))
                    .border(1.dp, DowTokens.Oxblood.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DowWaxSeal("!", Modifier.size(30.dp), DowTokens.Crimson)
                Column(Modifier.weight(1f)) {
                    Text(
                        if (strings.isPersian) crisis.narrativeFa else crisis.narrativeEn,
                        color = DowTokens.Ink.copy(alpha = 0.85f),
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.t("Prevent", "جلوگیری"), color = DowTokens.Oxblood, fontWeight = FontWeight.Black, fontSize = 8.sp)
                        crisis.preventSymbols.forEach { symbol ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(DowTokens.Oxblood.copy(alpha = 0.14f))
                                    .border(1.dp, DowTokens.Oxblood.copy(alpha = 0.3f), RoundedCornerShape(3.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) { Text(symbolLabel(symbol, strings), color = DowTokens.Ink, fontSize = 8.sp, fontWeight = FontWeight.Black) }
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.digit(eligible), color = DowTokens.Oxblood, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    Text(strings.t("NEEDED", "لازم"), color = DowTokens.Oxblood.copy(alpha = 0.6f), fontSize = 6.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${strings.t("Contributed", "کمک‌شده")}: ${strings.digit(contributed)}",
                    color = DowTokens.Ink.copy(alpha = 0.7f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.weight(1f))
                if (crisis.failureMorale > 0 || crisis.failureZombiesColony > 0) {
                    Text(
                        text = strings.t(
                            "Failure: -${crisis.failureMorale} morale, +${crisis.failureZombiesColony} zombies",
                            "شکست: ${strings.digit(crisis.failureMorale)}- روحیه، ${strings.digit(crisis.failureZombiesColony)}+ زامبی",
                        ),
                        color = DowTokens.Oxblood,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (player != null && !player.isExiled) {
                Text(strings.t("Choose cards from your hand", "کارت‌هایی از دست خود انتخاب کنید"), color = DowTokens.Ink, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(140.dp),
                    modifier = Modifier.heightIn(max = 390.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(player.hand, key = { it }) { id ->
                        val item = DowContent.itemById(id) ?: return@items
                        val matches = item.symbols.any { it in crisis.preventSymbols }
                        Box {
                            DowItemCardFace(
                                item = item,
                                strings = strings,
                                modifier = Modifier.fillMaxWidth().height(212.dp),
                                selected = id in selected,
                                onClick = {
                                    selected = if (id in selected) selected - id else selected + id
                                },
                            )
                            if (matches) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(5.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(DowTokens.Green)
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                ) { Text("+1", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Black) }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { onAddCards(selected.toList()) },
                        enabled = selected.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Crimson),
                    ) { Text("${strings.addToCrisis} (${strings.digit(selected.size)})", fontSize = 10.sp) }
                    TextButton(onClick = { selected = emptySet() }) { Text(strings.cancel, color = DowTokens.Ink, fontSize = 9.sp) }
                }
            } else {
                Text(strings.t("Exiled players cannot contribute to the crisis.", "بازیکنان تبعیدی نمی‌توانند به بحران کمک کنند."), color = DowTokens.Oxblood, fontSize = 10.sp)
            }
            val counts = state.crisisContributions.map { contribution ->
                val p = state.playerById(contribution.playerId)
                "${p?.name ?: "?"}: ${contribution.itemIds.size}"
            }
            if (counts.isNotEmpty()) {
                Text(strings.t("Contributions: ", "کمک‌ها: ") + counts.joinToString(" · "), color = DowTokens.Ink.copy(alpha = 0.6f), fontSize = 8.sp)
            }
        }
    }
}

@Composable
fun DowCrossroadsDialog(
    card: DowCrossroadsDef,
    state: DowGameState,
    strings: DowStrings,
    playerId: String,
    onChoose: (Int) -> Unit,
) {
    val player = state.playerById(playerId)
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.92f)
                    .shadow(20.dp, RoundedCornerShape(6.dp))
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.verticalGradient(listOf(DowTokens.ParchmentLight, DowTokens.Parchment, DowTokens.ParchmentWarm)),
                    )
                    .border(2.dp, DowTokens.Ink.copy(alpha = 0.8f), RoundedCornerShape(6.dp)),
            ) {
                Box(Modifier.fillMaxWidth().height(104.dp).background(Brush.verticalGradient(listOf(Color(0xFF34434B), Color(0xFF12171A))))) {
                    Canvas(Modifier.fillMaxSize()) {
                        repeat(80) { i ->
                            val x = ((i * 47 + 13) % 200) / 200f * size.width
                            val y = ((i * 31 + 7) % 100) / 100f * size.height
                            drawCircle(Color.White.copy(alpha = 0.07f), (i % 3 + 1).toFloat(), androidx.compose.ui.geometry.Offset(x, y))
                        }
                        val house = androidx.compose.ui.graphics.Path().apply {
                            moveTo(size.width * 0.38f, size.height * 0.82f)
                            lineTo(size.width * 0.5f, size.height * 0.24f)
                            lineTo(size.width * 0.62f, size.height * 0.82f)
                            close()
                        }
                        drawPath(house, DowTokens.Parchment.copy(alpha = 0.12f))
                    }
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)))))
                    Row(Modifier.align(Alignment.TopStart).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        DowWaxSeal("C", Modifier.size(28.dp), DowTokens.Crimson)
                        Text(strings.crossroads.uppercase(), color = DowTokens.Bone, fontWeight = FontWeight.Black, fontSize = 9.sp, letterSpacing = 2.sp)
                    }
                    Text(
                        player?.name ?: "",
                        color = DowTokens.Parchment.copy(alpha = 0.7f),
                        fontSize = 9.sp,
                        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                    )
                    Text(
                        if (strings.isPersian) card.titleFa else card.titleEn,
                        color = DowTokens.Bone,
                        fontWeight = FontWeight.Black,
                        fontSize = 28.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        if (strings.isPersian) card.triggerFa else card.triggerEn,
                        color = DowTokens.Oxblood,
                        fontSize = 9.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(DowTokens.Ink.copy(alpha = 0.25f)),
                    )
                    Text(
                        if (strings.isPersian) card.narrativeFa else card.narrativeEn,
                        color = DowTokens.Ink.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                        lineHeight = 19.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    card.options.forEachIndexed { index, option ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(DowTokens.ParchmentDark.copy(alpha = 0.42f))
                                .border(1.dp, DowTokens.Ink.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                if (strings.isPersian) option.labelFa else option.labelEn,
                                color = DowTokens.Ink,
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                            )
                            Text(
                                if (strings.isPersian) option.resultFa else option.resultEn,
                                color = DowTokens.Ink.copy(alpha = 0.72f),
                                fontSize = 9.5.sp,
                            )
                            Button(
                                onClick = { onChoose(index) },
                                colors = ButtonDefaults.buttonColors(containerColor = if (index == 0) DowTokens.Oxblood else DowTokens.Charcoal),
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            ) {
                                Text(strings.choose.uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                            }
                        }
                    }
                    if (card.vote) {
                        Text(
                            strings.t("The table usually votes; in this digital edition the active player chooses.", "معمولاً میز رأی می‌دهد؛ در این نسخه دیجیتال بازیکن فعال انتخاب می‌کند."),
                            color = DowTokens.Ink.copy(alpha = 0.55f),
                            fontSize = 8.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DowSearchDialog(
    uiState: DowUiState,
    strings: DowStrings,
    onKeep: (Int) -> Unit,
) {
    val pending = uiState.gameState?.pendingSearch ?: return
    if (pending.playerId != uiState.viewingPlayerId) return
    DowDialogFrame(
        title = strings.t("Search result", "نتیجه جست‌وجو"),
        subtitle = "${DowBoard.nameFor(pending.locationId, strings.isPersian)} · noise ${strings.digit(pending.noiseAdded)}",
        strings = strings,
    ) {
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                strings.t("The drawer is open. Take one card — the rest go back under the deck.", "کشو باز است. یک کارت بردارید — بقیه به زیر دسته برمی‌گردند."),
                color = DowTokens.Ink.copy(alpha = 0.75f),
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                pending.drawnItemIds.forEachIndexed { index, itemId ->
                    val item = DowContent.itemById(itemId) ?: return@forEachIndexed
                    Box(
                        modifier = Modifier
                            .width(170.dp)
                            .height(250.dp)
                            .graphicsLayer { rotationZ = (index - (pending.drawnItemIds.size - 1) / 2f) * 4f },
                    ) {
                        DowItemCardFace(
                            item = item,
                            strings = strings,
                            modifier = Modifier.fillMaxSize(),
                            onClick = { onKeep(index) },
                        )
                    }
                }
            }
            Text(
                strings.t("TAP A CARD TO KEEP IT", "برای نگه داشتن روی کارت ضربه بزنید"),
                color = DowTokens.Oxblood,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
fun DowExileVoteDialog(
    uiState: DowUiState,
    strings: DowStrings,
    onVote: (Boolean) -> Unit,
) {
    val state = uiState.gameState ?: return
    val pending = state.pendingExile ?: return
    val target = state.playerById(pending.targetPlayerId) ?: return
    val isWaiting = uiState.viewingPlayerId in pending.waitingFor
    if (!isWaiting) return
    AlertDialog(
        onDismissRequest = {},
        containerColor = DowTokens.Parchment,
        title = { Text(strings.t("Vote to exile ${target.name}?", "رأی برای تبعید ${target.name}؟"), color = DowTokens.Ink, fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    strings.t(
                        "A majority exiles ${target.name}. The first player breaks ties. Exiles lose their vote and crisis help.",
                        "اکثریت ${target.name} را تبعید می‌کند. نفر اول تساوی را می‌شکند. تبعیدی حق رأی و کمک به بحران را از دست می‌دهد.",
                    ),
                    color = DowTokens.Ink.copy(alpha = 0.75f),
                    fontSize = 10.sp,
                )
                Text(
                    "${strings.t("Votes cast", "رأی‌های داده‌شده")}: ${strings.digit(pending.votes.size)} / ${strings.digit(pending.votes.size + pending.waitingFor.size)}",
                    color = DowTokens.Oxblood,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${strings.t("Yes", "بله")}: ${strings.digit(pending.votes.values.count { it })}", color = DowTokens.Green, fontSize = 9.sp)
                    Text("${strings.t("No", "خیر")}: ${strings.digit(pending.votes.values.count { !it })}", color = DowTokens.Oxblood, fontSize = 9.sp)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onVote(true) }, colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Oxblood)) {
                Text(strings.t("Exile", "تبعید"), fontSize = 10.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = { onVote(false) }) { Text(strings.t("Keep them", "بماند"), color = DowTokens.Ink, fontSize = 10.sp) }
        },
    )
}

@Composable
fun DowColonyReportDialog(
    report: com.example.games.deadofwinter.model.DowColonyReport,
    strings: DowStrings,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DowTokens.Parchment,
        title = { Text(strings.colonyPhase, color = DowTokens.Ink, fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                ReportRow(strings.food, strings.digit(report.foodPaid), strings)
                if (report.starved) Text(strings.starvation, color = DowTokens.Oxblood, fontSize = 10.sp)
                ReportRow(strings.waste, strings.digit(report.wasteMoraleLost), strings)
                ReportRow(strings.crisis, "${strings.digit(report.crisisPoints)} · ${if (report.crisisPrevented) strings.t("prevented", "جلوگیری شد") else strings.t("failed", "شکست خورد")}", strings)
                ReportRow(strings.zombies, strings.digit(report.zombiesAdded), strings)
                ReportRow(strings.survivors, strings.digit(report.survivorsLost), strings)
                if (report.objectiveCompleted) {
                    Text(strings.t("Main objective complete!", "هدف اصلی کامل شد!"), color = DowTokens.Green, fontWeight = FontWeight.Black, fontSize = 11.sp)
                }
                Spacer(Modifier.height(4.dp))
                Text(report.summary, color = DowTokens.Ink.copy(alpha = 0.72f), fontSize = 9.sp)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Charcoal)) {
                Text(strings.confirm, fontSize = 10.sp)
            }
        },
    )
}

@Composable
private fun ReportRow(label: String, value: String, strings: DowStrings) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = DowTokens.Ink.copy(alpha = 0.7f), fontSize = 9.sp)
        Text(value, color = DowTokens.Ink, fontWeight = FontWeight.Bold, fontSize = 9.sp)
    }
}

@Composable
fun DowPrivacyCurtain(
    playerName: String,
    strings: DowStrings,
    onReveal: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(listOf(DowTokens.Charcoal, DowTokens.Ink, Color.Black)),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(330.dp)
                .shadow(20.dp, RoundedCornerShape(10.dp))
                .clip(RoundedCornerShape(10.dp))
                .background(DowTokens.Parchment)
                .border(2.dp, DowTokens.Ink.copy(alpha = 0.85f), RoundedCornerShape(10.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().height(288.dp).background(DowTokens.Navy)) {
                Image(
                    painter = painterResource(R.drawable.img_dow_cardback),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Transparent, DowTokens.Ink.copy(alpha = 0.82f)),
                        ),
                    ),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .background(DowTokens.Ink.copy(alpha = 0.74f), RoundedCornerShape(2.dp))
                        .border(1.dp, DowTokens.Hazard.copy(alpha = 0.55f), RoundedCornerShape(2.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        strings.t("CLASSIFIED", "طبقه‌بندی‌شده"),
                        color = DowTokens.Hazard,
                        fontSize = 6.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.4.sp,
                    )
                }
            }
            Box(Modifier.fillMaxWidth().height(3.dp).background(DowTokens.Oxblood))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DowWaxSeal("★", Modifier.size(30.dp), DowTokens.Oxblood)
                Text(
                    strings.passDevice,
                    color = DowTokens.Ink.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                )
                Text(
                    playerName,
                    color = DowTokens.Oxblood,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    strings.t("Only this player should look at the screen.", "فقط این بازیکن باید به صفحه نگاه کند."),
                    color = DowTokens.Ink.copy(alpha = 0.62f),
                    fontSize = 8.5.sp,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onReveal,
                    colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Oxblood),
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                ) {
                    Text(strings.reveal, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
                }
            }
        }
    }
}

@Composable
fun DowLocationPickerDialog(
    state: DowGameState,
    strings: DowStrings,
    title: String,
    includeColony: Boolean = true,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DowTokens.Parchment,
        title = { Text(title, color = DowTokens.Ink, fontWeight = FontWeight.Black) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                items((if (includeColony) listOf(DowBoard.COLONY_ID) else emptyList()) + state.locations.keys.toList()) { locationId ->
                    val name = DowBoard.nameFor(locationId, strings.isPersian)
                    val location = state.locations[locationId]
                    val capacity = if (locationId == DowBoard.COLONY_ID) 8 else DowBoard.locationById(locationId)?.survivorCapacity ?: 4
                    val occupied = state.occupiedSurvivorSpaces(locationId)
                    val zombies = if (locationId == DowBoard.COLONY_ID) state.colony.entranceZombies.sum() else (location?.zombies ?: 0) + (location?.specialZombies ?: 0)
                    val full = occupied >= capacity
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (full) DowTokens.Oxblood.copy(alpha = 0.08f) else DowTokens.ParchmentDark.copy(alpha = 0.32f))
                            .clickable(enabled = !full) { onPick(locationId) }
                            .padding(9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(name, color = DowTokens.Ink, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        Text("${strings.digit(occupied)}/${strings.digit(capacity)}", color = DowTokens.Ink.copy(alpha = 0.55f), fontSize = 8.sp)
                        Text("${strings.zombie.take(1)} ${strings.digit(zombies)}", color = DowTokens.Oxblood, fontSize = 8.sp)
                        if (full) Text(strings.t("FULL", "پر"), color = DowTokens.Oxblood, fontSize = 7.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(strings.cancel, color = DowTokens.Ink) } },
    )
}

@Composable
fun DowAttackPickerDialog(
    state: DowGameState,
    strings: DowStrings,
    selectedSurvivorId: String?,
    onDismiss: () -> Unit,
    onAttackZombie: () -> Unit,
    onAttackBandit: () -> Unit,
    onAttackSurvivor: (playerId: String, survivorId: String) -> Unit,
) {
    val player = state.activePlayer() ?: return
    val survivor = player.survivorById(selectedSurvivorId) ?: player.livingSurvivors().firstOrNull() ?: return
    val locationId = survivor.locationId
    val location = state.locations[locationId]
    val zombies = if (locationId == DowBoard.COLONY_ID) state.colony.entranceZombies.sum() else (location?.zombies ?: 0) + (location?.specialZombies ?: 0)
    val bandits = location?.bandits ?: 0
    val enemies = state.players.filter { it.id != player.id && !it.isEliminated }
        .flatMap { p -> p.livingSurvivors().filter { it.locationId == locationId }.map { p to it } }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DowTokens.Parchment,
        title = { Text(strings.attack, color = DowTokens.Ink, fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (zombies > 0) {
                    Button(
                        onClick = onAttackZombie,
                        colors = ButtonDefaults.buttonColors(containerColor = DowTokens.ColonyNavy),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("${strings.attack} ${strings.zombie} (${strings.digit(zombies)})", fontSize = 10.sp) }
                }
                if (bandits > 0) {
                    Button(
                        onClick = onAttackBandit,
                        colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Oxblood),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("${strings.attack} ${strings.bandit} (${strings.digit(bandits)})", fontSize = 10.sp) }
                }
                if (enemies.isNotEmpty() && !state.isCoop()) {
                    Text(strings.t("Enemy survivors", "بازمانده‌های دشمن"), color = DowTokens.Oxblood, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                    enemies.forEach { (p, sv) ->
                        val def = DowContent.survivorById(sv.cardId)
                        Button(
                            onClick = { onAttackSurvivor(p.id, sv.instanceId) },
                            colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Charcoal),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("${def?.name ?: "?"} (${p.name})", fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (zombies == 0 && bandits == 0 && enemies.isEmpty()) {
                    Text(strings.t("No targets here.", "هیچ هدفی اینجا نیست."), color = DowTokens.Ink.copy(alpha = 0.6f), fontSize = 10.sp)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(strings.cancel, color = DowTokens.Ink) } },
    )
}

@Composable
fun DowVoteTargetPickerDialog(
    state: DowGameState,
    strings: DowStrings,
    localPlayerId: String,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DowTokens.Parchment,
        title = { Text(strings.voteToExile, color = DowTokens.Ink, fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                state.players.filter { it.id != localPlayerId && !it.isExiled && !it.isEliminated }.forEach { player ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(DowTokens.ParchmentDark.copy(alpha = 0.3f))
                            .clickable { onPick(player.id) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(Modifier.size(28.dp).clip(CircleShape)) {
                            PixelAvatarImage(player.avatarId, Modifier.size(28.dp).clip(CircleShape))
                        }
                        Text(player.name, color = DowTokens.Ink, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.weight(1f))
                        Text("${strings.digit(player.livingSurvivors().size)} ${strings.survivors}", color = DowTokens.Ink.copy(alpha = 0.55f), fontSize = 8.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(strings.cancel, color = DowTokens.Ink) } },
    )
}

@Composable
fun DowSpendFoodDialog(
    state: DowGameState,
    strings: DowStrings,
    onDismiss: () -> Unit,
    onSpend: (amount: Int, dieIndex: Int) -> Unit,
) {
    val player = state.activePlayer() ?: return
    var dieIndex by remember { mutableIntStateOf(player.unusedDice.indices.firstOrNull() ?: -1) }
    var amount by remember { mutableIntStateOf(1) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DowTokens.Parchment,
        title = { Text(strings.spendFood, color = DowTokens.Ink, fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.t("Spend food tokens to raise one unused die by 1 per token.", "واحد غذا خرج کنید تا یک تاس استفاده‌نشده به ازای هر واحد ۱ بالا برود."), color = DowTokens.Ink.copy(alpha = 0.7f), fontSize = 9.sp)
                Text("${strings.food}: ${strings.digit(state.colony.food)}", color = DowTokens.Moss, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    player.unusedDice.forEachIndexed { index, value ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(if (dieIndex == index) DowTokens.Hazard else DowTokens.ParchmentDark)
                                .clickable { dieIndex = index },
                            contentAlignment = Alignment.Center,
                        ) { Text(value.toString(), color = DowTokens.Ink, fontWeight = FontWeight.Black) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    (1..minOf(3, state.colony.food)).forEach { n ->
                        OutlinedButton(onClick = { amount = n }) {
                            Text("$n", color = DowTokens.Ink)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSpend(amount, dieIndex) },
                enabled = dieIndex >= 0 && state.colony.food >= amount,
                colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Moss),
            ) { Text(strings.confirm, fontSize = 10.sp) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel, color = DowTokens.Ink) } },
    )
}

@Composable
fun DowExitConfirmDialog(
    strings: DowStrings,
    isPassAndPlay: Boolean,
    onDismiss: () -> Unit,
    onExit: () -> Unit,
    onRestart: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DowTokens.Parchment,
        title = { Text(strings.t("Leave the colony?", "کلنی را ترک می‌کنید؟"), color = DowTokens.Ink, fontWeight = FontWeight.Black) },
        text = {
            Text(
                if (isPassAndPlay) strings.t("Your pass-and-play match will be saved.", "مسابقه نوبتی شما ذخیره می‌شود.")
                else strings.t("The match will continue without you.", "مسابقه بدون شما ادامه می‌یابد."),
                color = DowTokens.Ink.copy(alpha = 0.75f),
                fontSize = 10.sp,
            )
        },
        confirmButton = {
            Button(onClick = onExit, colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Oxblood)) {
                Text(strings.exit, fontSize = 10.sp)
            }
        },
        dismissButton = {
            Row {
                if (isPassAndPlay) TextButton(onClick = onRestart) { Text(strings.restart, color = DowTokens.Ink, fontSize = 9.sp) }
                TextButton(onClick = onDismiss) { Text(strings.cancel, color = DowTokens.Ink, fontSize = 9.sp) }
            }
        },
    )
}

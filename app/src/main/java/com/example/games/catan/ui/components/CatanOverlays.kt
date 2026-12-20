package com.example.games.catan.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.CatanPalette
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.GlowingBrassProgressBar
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.catan.engine.CatanEngine
import com.example.games.catan.model.CatanBuildingKind
import com.example.games.catan.model.CatanDevCardReveal
import com.example.games.catan.model.CatanDevCardType
import com.example.games.catan.model.CatanGameState
import com.example.games.catan.model.CatanPlayerState
import com.example.games.catan.model.CatanResource
import com.example.games.catan.ui.CatanStrings

private val CatanDialogScrim = CatanPalette.RailSurfaceDeep.copy(alpha = 0.74f)

/**
 * Vintage gilded parlor reveal dialog when drawing or playing a Development Card.
 * Rendered in GuildEdgeToEdgeDialog with 3D flip spring entrance and engraved Art Deco filigree.
 */
@Composable
fun CatanDevCardRevealDialog(
    reveal: CatanDevCardReveal,
    actorName: String,
    isPersian: Boolean,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    var revealed by remember(reveal.seq) { mutableStateOf(false) }
    LaunchedEffect(reveal.seq) { revealed = true }
    val scale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.80f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "dev_card_scale",
    )
    val rotY by animateFloatAsState(
        targetValue = if (revealed) 0f else 28f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow),
        label = "dev_card_flip",
    )

    val accent = when (reveal.cardType) {
        CatanDevCardType.KNIGHT -> CatanPalette.DevKnightAccent
        CatanDevCardType.VICTORY_POINT -> CatanPalette.DevVictoryAccent
        else -> CatanPalette.DevProgressAccent
    }
    val icon = when (reveal.cardType) {
        CatanDevCardType.KNIGHT -> Icons.Default.Shield
        CatanDevCardType.VICTORY_POINT -> Icons.Default.EmojiEvents
        CatanDevCardType.ROAD_BUILDING -> Icons.Default.Route
        else -> Icons.Default.AutoAwesome
    }

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        scrimColor = CatanDialogScrim,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CatanPalette.ParlorParchment,
            border = BorderStroke(2.5.dp, CatanPalette.CompassGold),
            shadowElevation = 20.dp,
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 372.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationY = rotY
                    cameraDistance = 12f * density
                }
                .testTag("catan_dev_card_reveal_dialog"),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Engraved inset filigree frame
                Canvas(modifier = Modifier.matchParentSize()) {
                    val pad = 7.dp.toPx()
                    drawRoundRect(
                        color = accent.copy(alpha = 0.25f),
                        topLeft = Offset(pad, pad),
                        size = Size(size.width - pad * 2f, size.height - pad * 2f),
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                }
                GildedCornerOrnamentCanvas(
                    color = accent.copy(alpha = 0.72f),
                    inset = 12.dp,
                    armLength = 14.dp,
                    modifier = Modifier.matchParentSize(),
                )

                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent,
                        border = BorderStroke(1.dp, CatanPalette.CompassGold),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = CatanPalette.ParlorParchment,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (reveal.isPurchase) {
                                    if (isPersian) "کارت پیشرفت جدید" else "DEVELOPMENT CARD DRAWN"
                                } else {
                                    if (isPersian) "کارت پیشرفت بازی شد" else "DEVELOPMENT CARD PLAYED"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = CatanPalette.ParlorParchment,
                            )
                        }
                    }

                    Text(
                        text = CatanStrings.devCardTitle(reveal.cardType, isPersian),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = CatanPalette.ParlorInk,
                        textAlign = TextAlign.Center,
                    )

                    BrassOrnamentDivider(color = accent.copy(alpha = 0.55f))

                    Text(
                        text = CatanStrings.devCardDesc(reveal.cardType, isPersian),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CatanPalette.ParlorInk.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center,
                    )

                    val sub = if (isPersian) reveal.subtitleFa else reveal.subtitleEn
                    if (sub.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = "$actorName · $sub",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = CatanPalette.ParlorInk,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.cardTap()
                            onDismiss()
                        },
                        accentStart = accent,
                        accentEnd = CatanPalette.ParlorInk,
                        bevelBottomColor = CatanPalette.RailSurfaceDeep,
                        cornerRadius = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catan_dev_reveal_continue_btn"),
                    ) {
                        Text(
                            text = CatanStrings.continueLabel(isPersian),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatanPalette.ParlorParchment,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dialog listing the player's Development Cards with Play buttons for eligible cards.
 */
@Composable
fun CatanDevCardsDialog(
    state: CatanGameState,
    player: CatanPlayerState,
    isPersian: Boolean,
    onPlayKnight: () -> Unit,
    onPlayRoadBuilding: () -> Unit,
    onOpenYearOfPlenty: () -> Unit,
    onOpenMonopoly: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val unplayed = player.devCards.filter { !it.played }
    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        scrimColor = CatanDialogScrim,
    ) {
        CatanGildedModalCard(
            title = CatanStrings.devCards(isPersian),
            onDismiss = onDismiss,
            maxWidth = 440.dp,
        ) {
            if (unplayed.isEmpty()) {
                Text(
                    text = if (isPersian) "کارت پیشرفتی در دست ندارید." else "No Development Cards in hand.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CatanPalette.WarmSubtext,
                )
            } else {
                CatanDevCardType.entries.forEach { type ->
                    val count = unplayed.count { it.type == type }
                    if (count > 0) {
                        val playable = CatanEngine.canPlayDevCardType(state, player.id, type)
                        val accent = when (type) {
                            CatanDevCardType.KNIGHT -> CatanPalette.DevKnightAccent
                            CatanDevCardType.VICTORY_POINT -> CatanPalette.DevVictoryAccent
                            else -> CatanPalette.DevProgressAccent
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CatanPalette.RailCardElevated,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.72f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${CatanStrings.devCardTitle(type, isPersian)} ×$count",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CatanPalette.WarmIvory,
                                    )
                                    Text(
                                        text = CatanStrings.devCardDesc(type, isPersian),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CatanPalette.WarmSubtext,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                if (type != CatanDevCardType.VICTORY_POINT) {
                                    BeveledLacquerCtaButton(
                                        onClick = {
                                            haptics.milestoneConfirm()
                                            when (type) {
                                                CatanDevCardType.KNIGHT -> onPlayKnight()
                                                CatanDevCardType.ROAD_BUILDING -> onPlayRoadBuilding()
                                                CatanDevCardType.YEAR_OF_PLENTY -> onOpenYearOfPlenty()
                                                CatanDevCardType.MONOPOLY -> onOpenMonopoly()
                                                CatanDevCardType.VICTORY_POINT -> Unit
                                            }
                                        },
                                        enabled = playable,
                                        shimmer = false,
                                        accentStart = accent,
                                        accentEnd = CatanPalette.RailSurfaceDeep,
                                        bevelBottomColor = CatanPalette.RailSurfaceDeep,
                                        cornerRadius = 10.dp,
                                        modifier = Modifier.testTag("catan_play_dev_${type.name.lowercase()}"),
                                    ) {
                                        Text(
                                            text = CatanStrings.playCard(isPersian),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = CatanPalette.WarmIvory,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Resource picker modal for Year of Plenty (2 resources) and Monopoly (1 resource).
 */
@Composable
fun CatanDevResourcePickerDialog(
    cardType: CatanDevCardType,
    isPersian: Boolean,
    onConfirmYearOfPlenty: (CatanResource, CatanResource) -> Unit,
    onConfirmMonopoly: (CatanResource) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    var firstRes by remember { mutableStateOf(CatanResource.ORE) }
    var secondRes by remember { mutableStateOf(CatanResource.GRAIN) }
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = CatanPalette.RailCardSurface,
        labelColor = CatanPalette.WarmSubtext,
        selectedContainerColor = CatanPalette.CompassGold.copy(alpha = 0.24f),
        selectedLabelColor = CatanPalette.CompassGold,
    )

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        scrimColor = CatanDialogScrim,
    ) {
        CatanGildedModalCard(
            title = CatanStrings.devCardTitle(cardType, isPersian),
            onDismiss = onDismiss,
            maxWidth = 440.dp,
        ) {
            Text(
                text = if (cardType == CatanDevCardType.YEAR_OF_PLENTY) {
                    if (isPersian) "دو منبع دلخواه از بانک انتخاب کنید:" else "Choose 2 resources from the bank:"
                } else {
                    if (isPersian) "یک منبع انتخاب کنید تا از همه رقبا بگیرید:" else "Choose 1 resource to claim from all rivals:"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = CatanPalette.WarmSubtext,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CatanResource.entries.forEach { res ->
                    FilterChip(
                        selected = firstRes == res,
                        onClick = {
                            haptics.cardTap()
                            firstRes = res
                        },
                        colors = chipColors,
                        label = {
                            Text(
                                "${catanResourceGlyph(res)} ${CatanStrings.resourceShort(res, isPersian)}",
                                fontSize = 11.sp,
                                maxLines = 1,
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    )
                }
            }
            if (cardType == CatanDevCardType.YEAR_OF_PLENTY) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    CatanResource.entries.forEach { res ->
                        FilterChip(
                            selected = secondRes == res,
                            onClick = {
                                haptics.cardTap()
                                secondRes = res
                            },
                            colors = chipColors,
                            label = {
                                Text(
                                    "${catanResourceGlyph(res)} ${CatanStrings.resourceShort(res, isPersian)}",
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        onDismiss()
                    },
                    border = BorderStroke(1.dp, CatanPalette.CompassGoldMuted),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(CatanStrings.cancel(isPersian), color = CatanPalette.WarmSubtext)
                }
                BeveledLacquerCtaButton(
                    onClick = {
                        haptics.milestoneConfirm()
                        if (cardType == CatanDevCardType.YEAR_OF_PLENTY) {
                            onConfirmYearOfPlenty(firstRes, secondRes)
                        } else {
                            onConfirmMonopoly(firstRes)
                        }
                    },
                    accentStart = CatanPalette.CompassGold,
                    accentEnd = CatanPalette.BrassFrameInner,
                    bevelBottomColor = CatanPalette.BrassFrameOuter,
                    cornerRadius = 12.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = CatanStrings.playCard(isPersian),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = CatanPalette.ParlorInk,
                    )
                }
            }
        }
    }
}

/**
 * Mandatory 7-roll discard modal when a player holds >7 cards.
 */
@Composable
fun CatanDiscardSevenDialog(
    player: CatanPlayerState,
    isPersian: Boolean,
    onConfirmDiscard: (Map<CatanResource, Int>) -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val required = CatanEngine.requiredDiscardCount(player)
    val selected = remember(player.id, player.totalResourceCount()) {
        mutableStateMapOf<CatanResource, Int>().apply {
            CatanResource.entries.forEach { put(it, 0) }
        }
    }
    val chosenTotal = selected.values.sum()

    GuildEdgeToEdgeDialog(
        onDismissRequest = {},
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        scrimColor = CatanDialogScrim,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CatanPalette.RailSurface,
            border = BorderStroke(2.dp, CatanPalette.DangerCrimson),
            shadowElevation = 18.dp,
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 400.dp)
                .testTag("catan_discard_seven_dialog"),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                GildedCornerOrnamentCanvas(
                    color = CatanPalette.DangerCrimson.copy(alpha = 0.55f),
                    inset = 9.dp,
                    armLength = 12.dp,
                    modifier = Modifier.matchParentSize(),
                )
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${CatanStrings.discardTitle(isPersian)} · ${player.name}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = CatanPalette.DangerCrimson,
                    )
                    Text(
                        text = if (isPersian) {
                            "دقیقاً $required کارت را برای واگذاری انتخاب کنید ($chosenTotal/$required)"
                        } else {
                            "Select exactly $required cards to discard ($chosenTotal/$required)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = CatanPalette.WarmSubtext,
                    )
                    GlowingBrassProgressBar(
                        progress = if (required > 0) chosenTotal.toFloat() / required else 1f,
                        height = 6.dp,
                        trackColor = CatanPalette.RailSurfaceDeep,
                        fillStart = CatanPalette.DangerCrimson,
                        fillEnd = CatanPalette.CompassGold,
                    )
                    CatanResource.entries.forEach { res ->
                        val have = player.resourceCount(res)
                        val cur = selected[res] ?: 0
                        if (have > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CatanPalette.RailCardElevated,
                                border = BorderStroke(1.dp, catanResourceColor(res).copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .background(catanResourceColor(res), CircleShape),
                                        ) {
                                            Text(text = catanResourceGlyph(res), fontSize = 12.sp)
                                        }
                                        Text(
                                            text = "${CatanStrings.resourceName(res, isPersian)} ($have)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = CatanPalette.WarmIvory,
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                if (cur > 0) {
                                                    haptics.sliderTick()
                                                    selected[res] = cur - 1
                                                }
                                            },
                                            enabled = cur > 0,
                                        ) {
                                            Icon(
                                                Icons.Default.Remove,
                                                contentDescription = if (isPersian) "کاهش" else "Less",
                                                tint = if (cur > 0) CatanPalette.WarmIvory else CatanPalette.WarmSubtext.copy(alpha = 0.3f),
                                            )
                                        }
                                        Text(
                                            text = cur.toString(),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = CatanPalette.CompassGold,
                                        )
                                        IconButton(
                                            onClick = {
                                                if (cur < have && chosenTotal < required) {
                                                    haptics.sliderTick()
                                                    selected[res] = cur + 1
                                                }
                                            },
                                            enabled = cur < have && chosenTotal < required,
                                        ) {
                                            Icon(
                                                Icons.Default.Add,
                                                contentDescription = if (isPersian) "افزایش" else "More",
                                                tint = if (cur < have && chosenTotal < required) CatanPalette.WarmIvory else CatanPalette.WarmSubtext.copy(alpha = 0.3f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.tradeRejected()
                            onConfirmDiscard(selected.filterValues { it > 0 })
                        },
                        enabled = chosenTotal == required,
                        shimmer = false,
                        accentStart = CatanPalette.DangerCrimson,
                        accentEnd = CatanPalette.DevKnightAccent,
                        bevelBottomColor = CatanPalette.RailSurfaceDeep,
                        cornerRadius = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catan_confirm_discard_btn"),
                    ) {
                        Text(
                            text = CatanStrings.confirmDiscard(isPersian),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatanPalette.WarmIvory,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dialog for picking which adjacent rival to steal 1 random card from after placing the Robber.
 */
@Composable
fun CatanStealVictimDialog(
    state: CatanGameState,
    victimIds: List<String>,
    isPersian: Boolean,
    onSelectVictim: (String) -> Unit,
) {
    val haptics = rememberBoardHaptics()
    GuildEdgeToEdgeDialog(
        onDismissRequest = {},
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        scrimColor = CatanDialogScrim,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CatanPalette.RailSurface,
            border = BorderStroke(2.dp, CatanPalette.CompassGold),
            shadowElevation = 18.dp,
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 360.dp)
                .testTag("catan_steal_victim_dialog"),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                GildedCornerOrnamentCanvas(
                    color = CatanPalette.CompassGold.copy(alpha = 0.55f),
                    inset = 9.dp,
                    armLength = 12.dp,
                    modifier = Modifier.matchParentSize(),
                )
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Gavel,
                            contentDescription = null,
                            tint = CatanPalette.CompassGold,
                        )
                        Text(
                            text = if (isPersian) "انتخاب هدف برای غارت" else "Choose Rival to Raid",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatanPalette.CompassGold,
                        )
                    }
                    victimIds.forEach { vid ->
                        val v = state.playerById(vid) ?: return@forEach
                        val ringColor = CatanPalette.playerPieceColor(v.colorIndex)
                        Surface(
                            onClick = {
                                haptics.milestoneConfirm()
                                onSelectVictim(vid)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = CatanPalette.RailCardElevated,
                            border = BorderStroke(1.2.dp, ringColor.copy(alpha = 0.85f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("catan_steal_victim_$vid"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PixelAvatarMedallion(
                                    avatarId = v.avatarId,
                                    ringColor = ringColor,
                                    size = 32.dp,
                                )
                                Text(
                                    text = "${v.name} (${v.totalResourceCount()} ${if (isPersian) "کارت" else "cards"})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CatanPalette.WarmIvory,
                                    fontWeight = FontWeight.Bold,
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
fun CatanBuildCostsDialog(
    isPersian: Boolean,
    onDismiss: () -> Unit,
) {
    val rows = listOf(
        Triple(CatanStrings.road(isPersian), if (isPersian) "🌲 ۱ چوب + 🧱 ۱ آجر" else "🌲 1 Lumber + 🧱 1 Brick", "0 VP"),
        Triple(CatanStrings.settlement(isPersian), if (isPersian) "🌲 ۱ چوب + 🧱 ۱ آجر + 🐑 ۱ پشم + 🌾 ۱ گندم" else "🌲 1 Lumber + 🧱 1 Brick + 🐑 1 Wool + 🌾 1 Grain", "1 VP"),
        Triple(CatanStrings.city(isPersian), if (isPersian) "🌾 ۲ گندم + ⛰ ۳ سنگ آهن" else "🌾 2 Grain + ⛰ 3 Ore", "2 VP"),
        Triple(CatanStrings.devCards(isPersian), if (isPersian) "🐑 ۱ پشم + 🌾 ۱ گندم + ⛰ ۱ سنگ آهن" else "🐑 1 Wool + 🌾 1 Grain + ⛰ 1 Ore", "? VP"),
    )
    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        scrimColor = CatanDialogScrim,
    ) {
        CatanGildedModalCard(
            title = CatanStrings.buildCosts(isPersian),
            onDismiss = onDismiss,
            maxWidth = 440.dp,
        ) {
            rows.forEachIndexed { idx, (item, cost, vp) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = CatanPalette.WarmIvory)
                        Text(cost, style = MaterialTheme.typography.bodySmall, color = CatanPalette.WarmSubtext)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CatanPalette.CompassGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CatanPalette.CompassGold.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = vp,
                            style = MaterialTheme.typography.labelLarge,
                            color = CatanPalette.CompassGold,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(color = CatanPalette.CompassGoldMuted.copy(alpha = 0.25f))
                }
            }
        }
    }
}

@Composable
fun CatanRulesDialog(
    isPersian: Boolean,
    onDismiss: () -> Unit,
) {
    val bullets = if (isPersian) {
        listOf(
            "۱. چیدمان ماری: هر بازیکن ۲ آبادی و ۲ جاده آغازین می‌گذارد. آبادی دوم منابع آغازین شش‌ضلعی‌های مجاور را می‌دهد.",
            "۲. برداشت منابع: هر نوبت ۲ تاس ریخته می‌شود. هر آبادی ۱ منبع و هر شهر ۲ منبع از شش‌ضلعی‌های هم‌شماره برداشت می‌کند.",
            "۳. قانون ۷ و راهزن: در عدد ۷ بازیکنان با بیش از ۷ کارت نیمی را می‌سوزانند، سپس راهزن جابه‌جا شده و از رقیب مجاور ۱ کارت می‌دزدد.",
            "۴. ساخت‌وساز مستقیم: با لمس نقاط و مسیرهای درخشان نقشه می‌توانید جاده، آبادی یا شهر بسازید (قانون فاصله ۲ یال برای آبادی‌ها).",
            "۵. بنادر و تجارت: با باز کردن کشوی معامله با رقبا مبادله کنید یا از نرخ‌های ۴:۱ بانک، ۳:۱ بندر عمومی و ۲:۱ بندر تخصصی بهره ببرید.",
            "۶. جوایز ویژه: طولانی‌ترین جاده (۵+ قطعه، ۲ امتیاز) و بزرگ‌ترین ارتش (۳+ شوالیه، ۲ امتیاز). اولین نفر که به امتیاز هدف برسد برنده است!",
        )
    } else {
        listOf(
            "1. Snake Setup: Each player places 2 starting Settlements & Roads. Your 2nd Settlement grants 1 starting resource per adjacent terrain hex.",
            "2. Harvest: Roll 2d6 each turn. Settlements harvest 1 resource and Cities harvest 2 from matching hexes not blocked by the Robber.",
            "3. Rolling 7 & Robber: Anyone holding >7 cards discards half (rounded down). Move the Robber to a new hex and steal 1 random card from an adjacent rival.",
            "4. Direct Tap-on-Board Build: Tap glowing corners or edges to build Roads, Settlements (2-edge distance rule), and Cities, or buy Development Cards.",
            "5. Player & Harbor Trade: Slide out the Trade Drawer to negotiate with rivals or exchange with the Bank (4:1), Generic Harbors (3:1), and Specialty Harbors (2:1).",
            "6. Special Awards & Victory: Longest Road (5+ segments, +2 VP) and Largest Army (3+ Knights, +2 VP). First player to reach the Target VP on their turn wins!",
        )
    }
    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        scrimColor = CatanDialogScrim,
    ) {
        CatanGildedModalCard(
            title = CatanStrings.rulesGuide(isPersian),
            onDismiss = onDismiss,
            maxWidth = 480.dp,
        ) {
            bullets.forEach { b ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CatanPalette.RailCardElevated,
                    border = BorderStroke(1.dp, CatanPalette.CompassGoldMuted.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = b,
                        style = MaterialTheme.typography.bodySmall,
                        color = CatanPalette.WarmIvory,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun CatanMatchLogDialog(
    state: CatanGameState,
    isPersian: Boolean,
    onDismiss: () -> Unit,
) {
    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        scrimColor = CatanDialogScrim,
    ) {
        CatanGildedModalCard(
            title = CatanStrings.matchLog(isPersian),
            onDismiss = onDismiss,
            maxWidth = 460.dp,
        ) {
            if (state.log.isEmpty()) {
                Text(
                    text = if (isPersian) "هنوز رویدادی ثبت نشده است." else "No ledger events recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CatanPalette.WarmSubtext,
                )
            } else {
                state.log.asReversed().forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CatanPalette.RailCardElevated,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "[T${entry.turn}] ${if (isPersian) entry.messageFa else entry.messageEn}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CatanPalette.WarmIvory,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-screen privacy handoff curtain for Pass-and-Play Catan turns so players
 * never glimpse another settler's secret resource hand or Development Cards.
 */
@Composable
fun CatanPassDeviceCurtain(
    nextPlayer: CatanPlayerState,
    isPersian: Boolean,
    onReady: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val ringColor = CatanPalette.playerPieceColor(nextPlayer.colorIndex)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(
                        CatanPalette.OceanMid,
                        CatanPalette.RailSurfaceDeep,
                    ),
                ),
            )
            .testTag("catan_handoff_curtain"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CatanPalette.RailSurface,
            border = BorderStroke(2.dp, CatanPalette.CompassGold),
            shadowElevation = 20.dp,
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 380.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                GildedCornerOrnamentCanvas(
                    color = CatanPalette.CompassGold.copy(alpha = 0.72f),
                    inset = 10.dp,
                    armLength = 14.dp,
                    modifier = Modifier.matchParentSize(),
                )
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PixelAvatarMedallion(
                        avatarId = nextPlayer.avatarId,
                        ringColor = ringColor,
                        size = 56.dp,
                        isActive = true,
                    )
                    Text(
                        text = if (isPersian) "دستگاه را به ${nextPlayer.name} بدهید" else "Pass Device to ${nextPlayer.name}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = CatanPalette.CompassGold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = if (isPersian) {
                            "کارت‌های منابع و پیشرفت شما تا زمان آمادگی پنهان می‌ماند."
                        } else {
                            "Your secret resource hand and Development Cards remain hidden until you continue."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = CatanPalette.WarmSubtext,
                        textAlign = TextAlign.Center,
                    )
                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.cardTap()
                            onReady()
                        },
                        accentStart = CatanPalette.CompassGold,
                        accentEnd = CatanPalette.BrassFrameInner,
                        bevelBottomColor = CatanPalette.BrassFrameOuter,
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catan_handoff_ready_btn"),
                    ) {
                        Text(
                            text = if (isPersian) "آماده‌ام · شروع نوبت" else "I'm Ready · Begin Turn",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatanPalette.ParlorInk,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CatanGildedModalCard(
    title: String,
    onDismiss: () -> Unit,
    maxWidth: androidx.compose.ui.unit.Dp,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val haptics = rememberBoardHaptics()
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = CatanPalette.RailSurface,
        border = BorderStroke(1.8.dp, CatanPalette.CompassGold.copy(alpha = 0.85f)),
        shadowElevation = 18.dp,
        modifier = Modifier
            .padding(16.dp)
            .widthIn(max = maxWidth)
            .fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            GildedCornerOrnamentCanvas(
                color = CatanPalette.CompassGold.copy(alpha = 0.45f),
                inset = 8.dp,
                armLength = 12.dp,
                modifier = Modifier.matchParentSize(),
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = CatanPalette.CompassGold,
                    )
                    val isRtlLocale = androidx.compose.ui.platform.LocalLayoutDirection.current ==
                        androidx.compose.ui.unit.LayoutDirection.Rtl
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onDismiss()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isRtlLocale) "بستن" else "Close",
                            tint = CatanPalette.WarmIvory,
                        )
                    }
                }
                BrassOrnamentDivider(color = CatanPalette.CompassGold.copy(alpha = 0.42f))
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = content,
                )
            }
        }
    }
}

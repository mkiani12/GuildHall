package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.profile.PixelAvatarImage
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowAbilityKind
import com.example.games.deadofwinter.model.DowCrossroadsDef
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowSecretObjectiveDef
import com.example.games.deadofwinter.model.DowSurvivorDef
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.model.DowSymbol
import com.example.games.deadofwinter.model.DowTriggerType
import com.example.games.deadofwinter.ui.DowMotion
import com.example.games.deadofwinter.ui.DowPaperStock
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.ui.DowType
import com.example.games.deadofwinter.ui.DowFlipCard
import com.example.games.deadofwinter.ui.dowLift
import com.example.games.deadofwinter.ui.dowReveal
import com.example.games.deadofwinter.ui.rememberDowMotion
import com.example.games.deadofwinter.viewmodel.DowUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * THE FROSTLINE LEDGER — card surfaces, trays and privacy curtains.
 *
 * Every surface in this file is a paper object, not a UI tile: a printed stock, a deck tab, a
 * handling mark, a contact shadow, a paper edge, and a physical way to reveal it. Rules copy is
 * never below 11sp. Numbers go through DowStrings.digit/number. No Material icons are placed on
 * cards, no platform serif is used, and every destructive action is a tear-off tab, not a stock
 * AlertDialog.
 */

// ===========================================================================
// The one card surface
// ===========================================================================

/**
 * The only card dialog surface. [scrollable] is an additive, defaulted parameter for callers that
 * host their own lazy body (hand fan, archive catalog); the published signature from the design
 * bible is unchanged.
 */
@Composable
fun DowCardDialog(
    title: String,
    subtitle: String? = null,
    stock: DowPaperStock = DowPaperStock.INDEX,
    onDismiss: (() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    scrollable: Boolean = true,
    strings: DowStrings? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val inheritedDirection = LocalLayoutDirection.current
    Dialog(
        onDismissRequest = { onDismiss?.invoke() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides when {
                strings == null -> inheritedDirection
                strings.isPersian -> LayoutDirection.Rtl
                else -> LayoutDirection.Ltr
            },
        ) {
            DowPaper(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth(0.96f)
                    .heightIn(max = 940.dp)
                    .fillMaxHeight(0.92f)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                stock = stock,
                elevation = 18.dp,
                handlingSeed = title.hashCode(),
            ) {
                Column(Modifier.fillMaxSize()) {
                    DowCardDialogHeader(title, subtitle, stock, onDismiss, strings)
                    if (scrollable) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            content()
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            content()
                        }
                    }
                    val footerContent = footer
                    if (footerContent != null) DowCardDialogFooter(footerContent)
                }
            }
        }
    }
}

@Composable
private fun DowCardDialogHeader(
    title: String,
    subtitle: String?,
    stock: DowPaperStock,
    onDismiss: (() -> Unit)?,
    strings: DowStrings?,
) {
    val accent = when (stock) {
        DowPaperStock.FORM -> DowTokens.Hazard
        DowPaperStock.MANILA -> DowTokens.Brass
        DowPaperStock.CARD_BACK -> DowTokens.Steel
        else -> DowTokens.Oxblood
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .background(DowTokens.Ink)
            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .width(6.dp)
                .height(38.dp)
                .background(accent, RoundedCornerShape(1.dp)),
        )
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = DowTokens.Bone,
                style = DowType.cardTitle(strings?.isPersian == true).copy(fontSize = 20.sp, lineHeight = 24.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    color = DowTokens.Parchment.copy(alpha = 0.72f),
                    style = DowType.bodySmall(strings?.isPersian == true).copy(fontSize = 11.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onDismiss != null) DowCloseTab(onDismiss, strings)
    }
}

@Composable
private fun DowCloseTab(onDismiss: () -> Unit, strings: DowStrings?) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .semantics {
                role = Role.Button
                contentDescription = strings?.close ?: "Close"
            }
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(DowTokens.Oxblood)
                .border(1.dp, DowTokens.Bone.copy(alpha = 0.32f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(15.dp)) {
                drawLine(DowTokens.Bone, Offset(0f, 0f), Offset(size.width, size.height), 1.8f, StrokeCap.Round)
                drawLine(DowTokens.Bone, Offset(size.width, 0f), Offset(0f, size.height), 1.8f, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun DowCardDialogFooter(footer: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(1.dp)) {
            drawLine(DowTokens.Ink.copy(alpha = 0.28f), Offset.Zero, Offset(size.width, 0f), 1f)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .background(DowTokens.Ink.copy(alpha = 0.05f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            footer()
        }
    }
}

// ===========================================================================
// Shared paper controls
// ===========================================================================

@Composable
private fun DowPaperAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    accent: Color = DowTokens.Oxblood,
    description: String? = null,
    leadingGlyph: DowGlyph? = null,
) {
    val persian = LocalLayoutDirection.current == LayoutDirection.Rtl
    val background = when {
        !enabled -> DowTokens.ParchmentDark.copy(alpha = 0.35f)
        primary -> accent
        else -> DowTokens.Bone
    }
    val foreground = when {
        !enabled -> DowTokens.Ink.copy(alpha = 0.42f)
        primary -> if (accent.luminance() > 0.18f) DowTokens.Ink else DowTokens.Bone
        else -> DowTokens.Ink
    }
    val shape = RoundedCornerShape(4.dp)
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(background)
            .border(1.dp, if (primary) accent else DowTokens.Ink.copy(alpha = 0.42f), shape)
            .then(if (enabled) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics {
                role = Role.Button
                if (description != null) contentDescription = description
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        if (leadingGlyph != null) {
            DowGlyphIcon(leadingGlyph, Modifier.size(15.dp), color = foreground)
        }
        Text(
            label,
            color = foreground,
            style = DowType.label(persian),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A stamped label. One high-contrast red mark per surface is the rule; callers choose the ink.
 */
@Composable
private fun DowStamp(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    rotation: Float = -2f,
    filled: Boolean = false,
    strings: DowStrings? = null,
) {
    val persian = strings?.isPersian == true
    val shape = RoundedCornerShape(2.dp)
    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = rotation }
            .then(if (filled) Modifier.background(color, shape) else Modifier)
            .border(1.2.dp, color, shape)
            .padding(horizontal = 5.dp, vertical = 2.dp),
    ) {
        Text(
            text.uppercase(),
            color = if (filled) {
                if (color.luminance() > 0.18f) DowTokens.Ink else DowTokens.Bone
            } else {
                color
            },
            style = DowType.stamp(persian).copy(
                fontSize = 9.sp,
                letterSpacing = if (persian) 0.sp else 1.1.sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
private fun DowRuleLine(modifier: Modifier = Modifier, alpha: Float = 0.28f) {
    Canvas(modifier.fillMaxWidth().height(1.dp)) {
        drawLine(DowTokens.Ink.copy(alpha = alpha), Offset.Zero, Offset(size.width, 0f), 1f)
    }
}

@Composable
private fun DowTearLine(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(9.dp)) {
        val y = size.height / 2f
        drawLine(
            DowTokens.Ink.copy(alpha = 0.45f),
            Offset(0f, y),
            Offset(size.width, y),
            1f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f),
        )
    }
}

@Composable
private fun DowLedgerRow(
    label: String,
    value: String,
    strings: DowStrings,
    accent: Color = DowTokens.Ink,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                modifier = Modifier.weight(1f),
            )
            Text(
                value,
                color = accent,
                style = DowType.instrument(strings.isPersian).copy(fontSize = 12.sp),
                maxLines = 1,
            )
        }
        Canvas(Modifier.fillMaxWidth().height(1.dp)) {
            drawLine(DowTokens.Ink.copy(alpha = 0.14f), Offset.Zero, Offset(size.width, 0f), 1f)
        }
    }
}

@Composable
private fun DowSectionHeader(text: String, strings: DowStrings, accent: Color = DowTokens.Oxblood) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.width(4.dp).height(14.dp).background(accent, RoundedCornerShape(1.dp)))
        Text(
            text.uppercase(),
            color = accent,
            style = DowType.stamp(strings.isPersian).copy(
                fontSize = 9.sp,
                letterSpacing = if (strings.isPersian) 0.sp else 1.2.sp,
            ),
        )
    }
}

// ===========================================================================
// Card backs
// ===========================================================================

private enum class DowBackKind { SUPPLY, CRISIS, CROSSROADS, SECRET }

/**
 * A physical card back: deck tab, municipal seal, procedural deck glyph, label and an optional
 * player-color edge tab and count stamp. Used by crisis trays, search stacks and hand-off cases.
 */
@Composable
private fun DowCardBack(
    kind: DowBackKind,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    playerColor: Color? = null,
    count: Int? = null,
    onClick: (() -> Unit)? = null,
) {
    val stock = if (kind == DowBackKind.SECRET) DowPaperStock.MANILA else DowPaperStock.CARD_BACK
    val glyph = when (kind) {
        DowBackKind.SUPPLY -> DowGlyph.TIN
        DowBackKind.CRISIS -> DowGlyph.RADIO_TOWER
        DowBackKind.CROSSROADS -> DowGlyph.CROSSROADS
        DowBackKind.SECRET -> DowGlyph.SEAL
    }
    val label = when (kind) {
        DowBackKind.SUPPLY -> strings.supply
        DowBackKind.CRISIS -> strings.crisis
        DowBackKind.CROSSROADS -> strings.crossroads
        DowBackKind.SECRET -> strings.secret
    }
    DowPaper(
        modifier = modifier.aspectRatio(if (kind == DowBackKind.SECRET) 7f / 5f else 5f / 7f),
        stock = stock,
        elevation = 5.dp,
        onClick = onClick,
        handlingSeed = kind.ordinal * 17 + (playerColor?.hashCode() ?: 0),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(DowTokens.Ink.copy(alpha = 0.06f), size = size)
            if (kind == DowBackKind.CRISIS) {
                var x = -h
                while (x < w + h) {
                    drawLine(
                        DowTokens.Hazard.copy(alpha = 0.55f),
                        Offset(x, h),
                        Offset(x + h, 0f),
                        h * 0.075f,
                    )
                    x += h * 0.24f
                }
                drawRect(DowTokens.Manila.copy(alpha = 0.78f), topLeft = Offset(w * 0.08f, h * 0.20f), size = Size(w * 0.84f, h * 0.56f))
                drawRect(DowTokens.Ink.copy(alpha = 0.35f), topLeft = Offset(w * 0.08f, h * 0.20f), size = Size(w * 0.84f, h * 0.56f), style = Stroke(1.2f))
            }
            drawCircle(
                DowTokens.Ink.copy(alpha = 0.10f),
                w * 0.34f,
                Offset(w * 0.50f, h * 0.42f),
                style = Stroke(1.2f),
            )
            drawCircle(
                DowTokens.Ink.copy(alpha = 0.10f),
                w * 0.29f,
                Offset(w * 0.50f, h * 0.42f),
                style = Stroke(0.7f),
            )
            if (playerColor != null) {
                drawRect(playerColor, topLeft = Offset.Zero, size = Size(w * 0.075f, h))
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            DowGlyphIcon(glyph, Modifier.size(34.dp), color = DowTokens.Ink.copy(alpha = 0.78f))
            Spacer(Modifier.height(8.dp))
            Text(
                label.uppercase(),
                color = DowTokens.Ink,
                style = DowType.stamp(strings.isPersian).copy(
                    fontSize = 9.sp,
                    letterSpacing = if (strings.isPersian) 0.sp else 1.3.sp,
                ),
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            Text(
                "DR-1954",
                color = DowTokens.InkMuted,
                style = DowType.micro(strings.isPersian).copy(fontSize = 8.sp),
                modifier = Modifier.padding(top = 3.dp),
            )
        }
        if (count != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .background(DowTokens.Ink, RoundedCornerShape(2.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            ) {
                Text(
                    strings.number(count),
                    color = DowTokens.Bone,
                    style = DowType.instrument(strings.isPersian).copy(fontSize = 12.sp),
                )
            }
        }
    }
}

// ===========================================================================
// Item helpers and detail
// ===========================================================================

private fun itemName(item: DowItemDef, strings: DowStrings): String =
    if (strings.isPersian) item.nameFa else item.name

private fun itemText(item: DowItemDef, strings: DowStrings): String =
    if (strings.isPersian) item.textFa.ifBlank { item.equipTextFa } else item.text.ifBlank { item.equipText }

private fun itemKindLabel(kind: DowItemKind, strings: DowStrings): String = when (kind) {
    DowItemKind.FOOD -> strings.food
    DowItemKind.FUEL -> strings.t("Fuel", "سوخت")
    DowItemKind.MEDICINE -> strings.t("Medicine", "دارو")
    DowItemKind.WEAPON -> strings.t("Weapon", "سلاح")
    DowItemKind.TOOL -> strings.t("Tool", "ابزار")
    DowItemKind.SURVIVOR -> strings.survivors
    DowItemKind.BULLET -> strings.t("Bullet", "گلوله")
    DowItemKind.EXPERIMENT -> strings.experiment
    DowItemKind.JUNK -> strings.t("Junk", "آشغال")
}

private fun symbolGlyphFor(symbol: DowSymbol): DowGlyph = when (symbol) {
    DowSymbol.FOOD -> DowGlyph.TIN
    DowSymbol.FUEL -> DowGlyph.JERRYCAN
    DowSymbol.MEDICINE -> DowGlyph.PILL
    DowSymbol.TOOL -> DowGlyph.WRENCH
    DowSymbol.WEAPON -> DowGlyph.RIFLE
    DowSymbol.SURVIVOR -> DowGlyph.BUST
    DowSymbol.BULLET -> DowGlyph.CARTRIDGE
    DowSymbol.JUNK -> DowGlyph.BUNDLE
}

private fun symbolLabelFor(symbol: DowSymbol, strings: DowStrings): String = when (symbol) {
    DowSymbol.FOOD -> strings.food
    DowSymbol.FUEL -> strings.t("Fuel", "سوخت")
    DowSymbol.MEDICINE -> strings.t("Medicine", "دارو")
    DowSymbol.TOOL -> strings.t("Tool", "ابزار")
    DowSymbol.WEAPON -> strings.t("Weapon", "سلاح")
    DowSymbol.SURVIVOR -> strings.survivors
    DowSymbol.BULLET -> strings.t("Bullet", "گلوله")
    DowSymbol.JUNK -> strings.t("Junk", "آشغال")
}

@Composable
private fun inventoryMark(selected: Boolean, strings: DowStrings, modifier: Modifier = Modifier) {
    if (selected) {
        DowStamp(
            strings.selected,
            DowTokens.Oxblood,
            modifier = modifier,
            rotation = -4f,
            filled = true,
            strings = strings,
        )
    }
}

@Composable
private fun DowItemFacts(item: DowItemDef, strings: DowStrings, drawLocation: String?) {
    DowSectionHeader(strings.t("Effect", "اثر"), strings)
    Text(
        itemText(item, strings).ifBlank { strings.noMechanicalEffect },
        color = DowTokens.Ink,
        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 12.sp, lineHeight = 17.sp),
    )
    if (item.symbols.isNotEmpty()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item.symbols.forEach { symbol ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DowGlyphIcon(symbolGlyphFor(symbol), Modifier.size(14.dp), color = DowTokens.Ink)
                    Spacer(Modifier.width(3.dp))
                    Text(
                        symbolLabelFor(symbol, strings),
                        color = DowTokens.InkMuted,
                        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                    )
                }
            }
        }
    }
    DowLedgerRow(
        strings.t("Kind", "نوع"),
        itemKindLabel(item.kind, strings),
        strings,
    )
    DowLedgerRow(
        strings.t("Use", "کاربرد"),
        if (item.equippable) strings.equippable else strings.discardToUse,
        strings,
    )
    if (drawLocation != null) {
        DowLedgerRow(
            strings.t("Draw from", "کشیدن از"),
            DowBoard.nameFor(drawLocation, strings.isPersian),
            strings,
        )
    }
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
    val drawLocation = remember(item, playerId) {
        if (item.playEffect == DowPlayEffect.DRAW_ITEM) {
            player.livingSurvivors().firstOrNull()?.locationId?.takeIf { it != DowBoard.COLONY_ID }
                ?: state.locations.keys.firstOrNull()
        } else {
            null
        }
    }
    val name = itemName(item, strings)
    DowCardDialog(
        title = name,
        subtitle = "${itemKindLabel(item.kind, strings)} · ${item.id.uppercase()}",
        stock = DowPaperStock.INDEX,
        onDismiss = onDismiss,
        strings = strings,
        footer = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DowPaperAction(
                    label = strings.cancel,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    accent = DowTokens.Steel,
                )
                DowPaperAction(
                    label = if (item.equippable) strings.t("Equip", "تجهیز") else strings.playItem,
                    onClick = { onConfirm(targetSurvivor, drawLocation) },
                    modifier = Modifier.weight(1.4f),
                    primary = true,
                    accent = DowTokens.Oxblood,
                )
            }
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val wide = maxWidth > 520.dp
            val faceWidth = if (wide) 200.dp else minOf(maxWidth * 0.64f, 220.dp)
            if (wide) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    DowItemFace(
                        item = item,
                        strings = strings,
                        modifier = Modifier.width(faceWidth),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DowItemFacts(item, strings, drawLocation)
                    }
                }
            } else {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        DowItemFace(
                            item = item,
                            strings = strings,
                            modifier = Modifier.width(faceWidth),
                        )
                    }
                    DowItemFacts(item, strings, drawLocation)
                }
            }
        }
        if (item.equippable) {
            DowRuleLine()
            DowSectionHeader(strings.t("Equip to", "تجهیز به"), strings)
            val living = player.livingSurvivors()
            if (living.isEmpty()) {
                Text(
                    strings.t("No living survivor can carry this.", "هیچ بازمانده زنده‌ای نمی‌تواند این را حمل کند."),
                    color = DowTokens.Oxblood,
                    style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                )
            }
            living.forEach { survivor ->
                val def = DowContent.survivorById(survivor.cardId)
                val selected = targetSurvivor == survivor.instanceId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (selected) DowTokens.Brass.copy(alpha = 0.18f) else Color.Transparent)
                        .border(
                            1.dp,
                            if (selected) DowTokens.Brass else DowTokens.Ink.copy(alpha = 0.16f),
                            RoundedCornerShape(4.dp),
                        )
                        .clickable { targetSurvivor = survivor.instanceId }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DowPortrait(
                        def?.id?.hashCode() ?: survivor.cardId.hashCode(),
                        Modifier.size(34.dp).clip(RoundedCornerShape(3.dp)),
                        playerColor = DowTokens.playerColor(player.colorIndex),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            def?.let { if (strings.isPersian) it.nameFa else it.name } ?: survivor.cardId,
                            color = DowTokens.Ink,
                            style = DowType.label(strings.isPersian).copy(fontSize = 12.sp),
                        )
                        Text(
                            "${strings.attackLine(def?.attack ?: 0)} · ${strings.searchLine(def?.search ?: 0)}",
                            color = DowTokens.InkMuted,
                            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                        )
                    }
                    if (selected) DowStamp(strings.selected, DowTokens.Oxblood, strings = strings)
                }
            }
        }
    }
}

@Composable
private fun DowHandOffDialog(
    player: DowPlayerState,
    from: DowSurvivorState,
    itemId: String,
    strings: DowStrings,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val item = DowContent.itemById(itemId)
    val fromDef = DowContent.survivorById(from.cardId)
    val targets = player.livingSurvivors().filter {
        it.instanceId != from.instanceId && it.locationId == from.locationId
    }
    DowCardDialog(
        title = strings.handOff,
        subtitle = "${item?.let { itemName(it, strings) } ?: itemId} · " +
            (fromDef?.let { if (strings.isPersian) it.nameFa else it.name } ?: from.cardId),
        stock = DowPaperStock.INDEX,
        onDismiss = onDismiss,
        strings = strings,
        footer = {
            DowPaperAction(
                label = strings.cancel,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(0.5f),
                accent = DowTokens.Steel,
            )
        },
    ) {
        Text(
            strings.t(
                "Hand the card to a survivor of yours in the same place. The card stays face-up on the table.",
                "کارت را به بازمانده‌ای از خودتان در همین مکان بدهید. کارت روی میز رو باقی می‌ماند.",
            ),
            color = DowTokens.InkMuted,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
        )
        if (targets.isEmpty()) {
            DowStamp(strings.t("No one in reach", "کسی در دسترس نیست"), DowTokens.Oxblood, strings = strings)
            Text(
                strings.t("No other survivor of yours shares this location.", "بازمانده دیگری از شما در این مکان نیست."),
                color = DowTokens.Oxblood,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
            )
        }
        targets.forEach { target ->
            val def = DowContent.survivorById(target.cardId)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(DowTokens.ParchmentDark.copy(alpha = 0.22f))
                    .border(1.dp, DowTokens.Ink.copy(alpha = 0.18f), RoundedCornerShape(4.dp))
                    .clickable { onPick(target.instanceId) }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DowPortrait(
                    def?.id?.hashCode() ?: target.cardId.hashCode(),
                    Modifier.size(34.dp).clip(RoundedCornerShape(3.dp)),
                    playerColor = DowTokens.playerColor(player.colorIndex),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        def?.let { if (strings.isPersian) it.nameFa else it.name } ?: target.cardId,
                        color = DowTokens.Ink,
                        style = DowType.label(strings.isPersian).copy(fontSize = 12.sp),
                    )
                    Text(
                        "${strings.attackLine(def?.attack ?: 0)} · ${strings.searchLine(def?.search ?: 0)}",
                        color = DowTokens.InkMuted,
                        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                    )
                }
                Text(
                    strings.t("Hand off", "تحویل"),
                    color = DowTokens.Oxblood,
                    style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
                )
            }
        }
    }
}

// ===========================================================================
// Survivor presentation
// ===========================================================================

@Composable
private fun DowSurvivorConditionTrack(
    survivor: DowSurvivorState,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    val total = survivor.wounds + survivor.frostbite + survivor.despair
    val limit = survivor.woundLimit.coerceAtLeast(1)
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(DowTokens.Ink.copy(alpha = 0.05f))
            .border(1.dp, DowTokens.Ink.copy(alpha = 0.20f), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                strings.t("Condition track", "مسیر وضعیت").uppercase(),
                color = DowTokens.Oxblood,
                style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
                modifier = Modifier.weight(1f),
            )
            Text(
                strings.pipsLine(total, limit),
                color = if (total >= limit - 1) DowTokens.Crimson else DowTokens.InkMuted,
                style = DowType.instrument(strings.isPersian).copy(fontSize = 11.sp),
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DowConditionCell(DowConditionKind.BLEED, survivor.wounds, strings.wounds, strings)
            DowConditionCell(DowConditionKind.FROSTBITE, survivor.frostbite, strings.frostbite, strings)
            DowConditionCell(DowConditionKind.DESPAIR, survivor.despair, strings.despair, strings)
        }
        if (total >= limit - 1 && !survivor.isDead) {
            Text(
                strings.t("One more mark kills.", "یک نشانه دیگر می‌کشد."),
                color = DowTokens.Crimson,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
            )
        }
        if (survivor.isDead) {
            DowStamp(strings.lost, DowTokens.Oxblood, rotation = -4f, filled = true, strings = strings)
        }
    }
}

@Composable
private fun DowConditionCell(
    kind: DowConditionKind,
    count: Int,
    label: String,
    strings: DowStrings,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        DowConditionToken(kind, count = count.coerceAtLeast(1), size = 18.dp, filled = count > 0)
        Text(
            label,
            color = if (count > 0) DowTokens.Ink else DowTokens.InkMuted,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
        )
        Text(
            strings.number(count),
            color = if (count > 0) DowTokens.Oxblood else DowTokens.InkMuted,
            style = DowType.instrument(strings.isPersian).copy(fontSize = 11.sp),
        )
    }
}

@Composable
private fun DowSurvivorDetailDialog(
    def: DowSurvivorDef,
    state: DowSurvivorState,
    player: DowPlayerState,
    strings: DowStrings,
    onDismiss: () -> Unit,
) {
    val playerColor = DowTokens.playerColor(player.colorIndex)
    val name = if (strings.isPersian) def.nameFa else def.name
    val role = if (strings.isPersian) def.roleFa else def.role
    val ability = if (strings.isPersian) def.abilityTextFa else def.abilityText
    val location = DowBoard.nameFor(state.locationId, strings.isPersian)
    DowCardDialog(
        title = name,
        subtitle = "$role · $location",
        stock = DowPaperStock.INDEX,
        onDismiss = onDismiss,
        strings = strings,
        footer = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    strings.t("${player.name}'s survivor", "بازمانده ${player.name}"),
                    color = DowTokens.InkMuted,
                    style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                    modifier = Modifier.weight(1f),
                )
                DowPaperAction(strings.close, onDismiss, accent = DowTokens.Steel)
            }
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cardWidth = minOf(maxWidth, 380.dp)
            DowSurvivorCardFace(
                def = def,
                state = state,
                playerColor = playerColor,
                strings = strings,
                modifier = Modifier.width(cardWidth),
            )
        }
        DowSurvivorConditionTrack(state, strings)
        DowRuleLine()
        DowSectionHeader(
            when {
                def.abilityKind == DowAbilityKind.FLAVOR -> strings.narrativeOnly
                def.passive -> strings.passive
                else -> strings.ability
            },
            strings,
        )
        Text(
            if (def.abilityKind == DowAbilityKind.FLAVOR) {
                (ability.ifBlank { strings.noMechanicalEffect }) + " · " + strings.noMechanicalEffect
            } else {
                ability.ifBlank { strings.noMechanicalEffect }
            },
            color = DowTokens.Ink,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 12.sp, lineHeight = 17.sp),
        )
        if (def.abilityCost > 0) {
            DowStamp(strings.costLine(def.abilityCost), DowTokens.Oxblood, strings = strings)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${strings.influence.uppercase()} ${strings.number(def.influence)}",
                color = DowTokens.Oxblood,
                style = DowType.instrument(strings.isPersian).copy(fontSize = 13.sp),
            )
            Text(
                strings.attackLine(def.attack),
                color = DowTokens.Ink,
                style = DowType.instrument(strings.isPersian).copy(fontSize = 12.sp),
            )
            Text(
                strings.searchLine(def.search),
                color = DowTokens.Ink,
                style = DowType.instrument(strings.isPersian).copy(fontSize = 12.sp),
            )
        }
        if (state.equippedItemIds.isNotEmpty()) {
            DowRuleLine()
            DowSectionHeader(strings.equipped, strings)
            state.equippedItemIds.forEach { itemId ->
                val item = DowContent.itemById(itemId) ?: return@forEach
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 40.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DowGlyphIcon(
                        dowItemKindGlyph(item.kind),
                        Modifier.size(15.dp),
                        color = dowItemKindColor(item.kind),
                    )
                    Text(
                        itemName(item, strings),
                        color = DowTokens.Ink,
                        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        item.id.uppercase(),
                        color = DowTokens.InkMuted,
                        style = DowType.micro(strings.isPersian).copy(fontSize = 8.sp),
                    )
                }
            }
        }
        Text(
            def.id.uppercase() + " · " + (if (strings.isPersian) def.set.labelFa else def.set.labelEn),
            color = DowTokens.InkMuted,
            style = DowType.micro(strings.isPersian).copy(fontSize = 8.sp),
        )
    }
}

// ===========================================================================
// Hand
// ===========================================================================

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
    var inspectedSurvivor by remember { mutableStateOf<DowSurvivorState?>(null) }
    var secretOpen by remember { mutableStateOf(false) }
    var secretSeen by remember { mutableStateOf(false) }
    val objective = DowContent.secretObjectiveById(
        if (player.isExiled) player.exileObjectiveId else player.secretObjectiveId,
    )
    val crisis = state.currentCrisis()
    val eligible = state.players.count { !it.isExiled && !it.isEliminated && !it.isLoneWolf }.coerceAtLeast(1)
    val handFooter: (@Composable () -> Unit)? = if (crisisMode) {
        {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DowPaperAction(
                    label = "${strings.addToCrisis} (${strings.number(selectedCards.size)})",
                    onClick = onAddToCrisis,
                    modifier = Modifier.weight(1.35f),
                    primary = true,
                    enabled = selectedCards.isNotEmpty(),
                    accent = DowTokens.Crimson,
                )
                DowPaperAction(
                    label = strings.cancel,
                    onClick = {
                        crisisMode = false
                        onClearSelection()
                    },
                    modifier = Modifier.weight(0.8f),
                    accent = DowTokens.Steel,
                )
                if (crisis != null) {
                    Text(
                        crisisPreviewLine(
                            selected = selectedCards.mapNotNull { DowContent.itemById(it) },
                            crisis = crisis,
                            need = eligible,
                            current = currentCrisisScore(state, crisis.preventSymbols),
                            strings = strings,
                        ),
                        color = DowTokens.InkMuted,
                        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    } else {
        null
    }

    DowCardDialog(
        title = strings.t("Hand & Equipment", "دست و تجهیزات"),
        subtitle = "${player.name} · ${strings.number(player.hand.size)} ${strings.items}",
        stock = DowPaperStock.INDEX,
        onDismiss = onDismiss,
        scrollable = false,
        strings = strings,
        footer = handFooter,
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 6.dp),
        ) {
            if (objective != null && !state.isCoop()) {
                item(key = "secret_objective") {
                    DowSecretEnvelopeCard(
                        playerName = player.name,
                        objective = objective,
                        seen = secretSeen,
                        strings = strings,
                        onOpen = { secretOpen = true },
                    )
                }
            }
            item(key = "crisis_mode") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (crisisMode) DowTokens.Crimson.copy(alpha = 0.12f) else DowTokens.Ink.copy(alpha = 0.04f),
                        )
                        .border(
                            1.dp,
                            if (crisisMode) DowTokens.Crimson.copy(alpha = 0.55f) else DowTokens.Ink.copy(alpha = 0.20f),
                            RoundedCornerShape(4.dp),
                        )
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DowPaperAction(
                        label = if (crisisMode) {
                            strings.t("CANCEL CRISIS", "لغو بحران")
                        } else {
                            strings.addToCrisis.uppercase()
                        },
                        onClick = {
                            crisisMode = !crisisMode
                            onClearSelection()
                        },
                        accent = if (crisisMode) DowTokens.Steel else DowTokens.Crimson,
                        leadingGlyph = DowGlyph.RADIO_TOWER,
                    )
                    Text(
                        if (crisisMode) {
                            strings.t(
                                "Tap cards to lay them face-down in the crisis tray. +1 for a matching symbol, −1 for anything else.",
                                "کارت‌ها را لمس کنید تا پنهانی در سینی بحران بگذارید. نماد هم‌خوان +۱ و هر چیز دیگر −۱.",
                            )
                        } else {
                            strings.t(
                                "Read a card, play it, or contribute it face-down this round.",
                                "کارت را بخوانید، بازی کنید یا این دور پنهانی کمک کنید.",
                            )
                        },
                        color = DowTokens.InkMuted,
                        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            val groups = player.hand
                .mapNotNull { id -> DowContent.itemById(id) }
                .groupBy { it.kind }
                .toList()
                .sortedBy { it.first.ordinal }
            if (groups.isEmpty()) {
                item(key = "empty_hand") {
                    EmptyHand(strings)
                }
            }
            groups.forEach { (kind, items) ->
                item(key = "group_${kind.name}") {
                    DowHandGroup(kind, items, selectedCards, crisisMode, strings) { itemId ->
                        if (crisisMode) onToggleCardSelection(itemId) else selectedItem = DowContent.itemById(itemId)
                    }
                }
            }
            val equippedSurvivors = player.survivors.filter { it.equippedItemIds.isNotEmpty() }
            if (equippedSurvivors.isNotEmpty()) {
                item(key = "equipped") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DowSectionHeader(strings.equipped, strings)
                        equippedSurvivors.forEach { survivor ->
                            val def = DowContent.survivorById(survivor.cardId)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (def != null) {
                                    DowSurvivorMini(
                                        def = def,
                                        state = survivor,
                                        playerColor = DowTokens.playerColor(player.colorIndex),
                                        strings = strings,
                                        modifier = Modifier.widthIn(min = 132.dp, max = 168.dp),
                                        onClick = { inspectedSurvivor = survivor },
                                    )
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    survivor.equippedItemIds.forEach { itemId ->
                                        val item = DowContent.itemById(itemId) ?: return@forEach
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 44.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(DowTokens.Bone.copy(alpha = 0.65f))
                                                .border(1.dp, DowTokens.Ink.copy(alpha = 0.18f), RoundedCornerShape(3.dp))
                                                .clickable { handOffItem = survivor to itemId }
                                                .padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            DowGlyphIcon(
                                                dowItemKindGlyph(item.kind),
                                                Modifier.size(14.dp),
                                                color = dowItemKindColor(item.kind),
                                            )
                                            Text(
                                                itemName(item, strings),
                                                color = DowTokens.Ink,
                                                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                strings.handOff,
                                                color = DowTokens.Oxblood,
                                                style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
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

    inspectedSurvivor?.let { survivor ->
        val def = DowContent.survivorById(survivor.cardId)
        if (def != null) {
            DowSurvivorDetailDialog(
                def = def,
                state = survivor,
                player = player,
                strings = strings,
                onDismiss = { inspectedSurvivor = null },
            )
        }
    }

    if (secretOpen && objective != null) {
        DowSecretObjectiveDialog(
            objective = objective,
            playerName = player.name,
            strings = strings,
            onDismiss = {
                secretSeen = true
                secretOpen = false
            },
        )
    }
}

@Composable
private fun EmptyHand(strings: DowStrings) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(DowTokens.Ink.copy(alpha = 0.04f))
            .border(1.dp, DowTokens.Ink.copy(alpha = 0.18f), RoundedCornerShape(4.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DowGlyphIcon(DowGlyph.BUNDLE, Modifier.size(30.dp), color = DowTokens.InkMuted)
        Text(
            strings.t("Your hands are empty.", "دست‌هایتان خالی است."),
            color = DowTokens.Ink,
            style = DowType.body(strings.isPersian),
        )
        Text(
            strings.t("Search a location to draw supplies.", "برای کشیدن تدارکات جایی را جست‌وجو کنید."),
            color = DowTokens.InkMuted,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
        )
    }
}

@Composable
private fun DowSecretEnvelopeCard(
    playerName: String,
    objective: DowSecretObjectiveDef,
    seen: Boolean,
    strings: DowStrings,
    onOpen: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxWithConstraints(Modifier.weight(1f)) {
            val width = minOf(maxWidth * 0.56f, 230.dp)
            Box(Modifier.width(width).aspectRatio(7f / 5f)) {
                DowEnvelope(
                    modifier = Modifier.fillMaxSize(),
                    playerName = playerName,
                    label = strings.personal,
                    personal = true,
                    opened = seen,
                    handlingSeed = playerName.hashCode(),
                    strings = strings,
                    onClick = onOpen,
                )
                if (seen) {
                    DowStamp(
                        strings.t("SEEN", "دیده‌شده"),
                        DowTokens.Brass,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                        rotation = 3f,
                        filled = true,
                        strings = strings,
                    )
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            DowSectionHeader(strings.secretObjective, strings)
            Text(
                if (seen) {
                    if (strings.isPersian) objective.titleFa else objective.titleEn
                } else {
                    strings.t("The seal is intact.", "مهر سالم است.")
                },
                color = DowTokens.Ink,
                style = DowType.objectName(strings.isPersian).copy(fontSize = 14.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (seen) {
                    if (strings.isPersian) objective.goal.descriptionFa else objective.goal.descriptionEn
                } else {
                    strings.t(
                        "Only you may break this seal. Tap the envelope.",
                        "فقط شما می‌توانید این مهر را بشکنید. پاکت را لمس کنید.",
                    )
                },
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            if (!seen) {
                Text(
                    strings.personal.uppercase(),
                    color = DowTokens.Oxblood,
                    style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
                )
            }
        }
    }
}

@Composable
private fun DowHandGroup(
    kind: DowItemKind,
    items: List<DowItemDef>,
    selectedIds: List<String>,
    crisisMode: Boolean,
    strings: DowStrings,
    onTap: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DowGlyphIcon(dowItemKindGlyph(kind), Modifier.size(14.dp), color = dowItemKindColor(kind))
            Text(
                itemKindLabel(kind, strings).uppercase(),
                color = DowTokens.Oxblood,
                style = DowType.stamp(strings.isPersian).copy(
                    fontSize = 9.sp,
                    letterSpacing = if (strings.isPersian) 0.sp else 1.1.sp,
                ),
            )
            Text(
                strings.number(items.size),
                color = DowTokens.InkMuted,
                style = DowType.instrument(strings.isPersian).copy(fontSize = 11.sp),
            )
            Spacer(Modifier.weight(1f))
            Box(Modifier.weight(1f).height(1.dp).background(DowTokens.Ink.copy(alpha = 0.18f)))
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cardWidth = minOf(maxWidth * 0.46f, 168.dp).coerceAtLeast(126.dp)
            val cardHeight = cardWidth * 7f / 5f
            val overlap = cardWidth * 0.44f
            val fanWidth = cardWidth + overlap * (items.size - 1).coerceAtLeast(0)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .height(cardHeight + 18.dp),
            ) {
                Box(Modifier.width(fanWidth.coerceAtLeast(cardWidth)).height(cardHeight + 18.dp)) {
                    items.forEachIndexed { index, item ->
                        val id = item.id
                        val selected = id in selectedIds
                        val center = (items.size - 1) / 2f
                        val angle = if (items.size <= 1) 0f else ((index - center) / center) * 5.5f
                        Box(
                            modifier = Modifier
                                .offset(x = overlap * index, y = if (selected) 0.dp else 4.dp)
                                .width(cardWidth)
                                .graphicsLayer { rotationZ = if (selected) 0f else angle }
                                .dowLift(selected),
                        ) {
                            DowItemFace(
                                item = item,
                                strings = strings,
                                modifier = Modifier.fillMaxWidth(),
                                selected = selected,
                                onClick = { onTap(id) },
                            )
                            if (selected) {
                                inventoryMark(
                                    selected = true,
                                    strings = strings,
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(7.dp),
                                )
                            }
                            if (crisisMode) {
                                Text(
                                    if (selected) strings.t("TO CRISIS", "به بحران") else strings.t("TAP TO ADD", "برای افزودن"),
                                    color = if (selected) DowTokens.Bone else DowTokens.Ink,
                                    style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 20.dp, end = 6.dp)
                                        .background(
                                            if (selected) DowTokens.Crimson else DowTokens.Bone.copy(alpha = 0.88f),
                                            RoundedCornerShape(2.dp),
                                        )
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ===========================================================================
// Crisis
// ===========================================================================

private fun itemMatchesCrisis(item: DowItemDef?, prevent: List<DowSymbol>): Boolean =
    item != null && item.symbols.any { it in prevent }

private fun currentCrisisScore(state: DowGameState, prevent: List<DowSymbol>): Int {
    var score = 0
    state.crisisContributions.forEach { contribution ->
        contribution.itemIds.forEach { id ->
            if (itemMatchesCrisis(DowContent.itemById(id), prevent)) score++ else score--
        }
    }
    return score
}

private fun crisisPreviewLine(
    selected: List<DowItemDef>,
    crisis: com.example.games.deadofwinter.model.DowCrisisDef,
    need: Int,
    current: Int,
    strings: DowStrings,
): String {
    val matching = selected.count { it.symbols.any { symbol -> symbol in crisis.preventSymbols } }
    val wrong = selected.size - matching
    val projected = current + matching - wrong
    val short = (need - projected).coerceAtLeast(0)
    return if (short == 0) {
        strings.t(
            "+${strings.number(matching)} / need ${strings.number(need)} · prevented",
            "+${strings.number(matching)} / نیاز ${strings.number(need)} · جلوگیری",
        )
    } else {
        strings.t(
            "+${strings.number(matching)} / need ${strings.number(need)} · short ${strings.number(short)} · " +
                "${strings.number(wrong)} wrong",
            "+${strings.number(matching)} / نیاز ${strings.number(need)} · ${strings.number(short)} کم · " +
                "${strings.number(wrong)} نادرست",
        )
    }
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
    val currentScore = currentCrisisScore(state, crisis.preventSymbols)
    val selectedItems = selected.mapNotNull { DowContent.itemById(it) }
    val matching = selectedItems.count { it.symbols.any { symbol -> symbol in crisis.preventSymbols } }
    val wrong = selectedItems.size - matching
    val projected = currentScore + matching - wrong
    val short = (eligible - projected).coerceAtLeast(0)
    val title = if (strings.isPersian) crisis.titleFa else crisis.titleEn

    DowCardDialog(
        title = title,
        subtitle = "${strings.crisis} · ${strings.ratio(projected, eligible)}",
        stock = DowPaperStock.FORM,
        onDismiss = onDismiss,
        scrollable = false,
        strings = strings,
        footer = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DowPaperAction(
                    label = "${strings.addToCrisis} (${strings.number(selected.size)})",
                    onClick = { onAddCards(selected.toList()) },
                    modifier = Modifier.weight(1.3f),
                    primary = true,
                    enabled = selected.isNotEmpty(),
                    accent = DowTokens.Crimson,
                )
                DowPaperAction(
                    label = strings.cancel,
                    onClick = { selected = emptySet() },
                    modifier = Modifier.weight(0.8f),
                    enabled = selected.isNotEmpty(),
                    accent = DowTokens.Steel,
                )
                Text(
                    crisisPreviewLine(selectedItems, crisis, eligible, currentScore, strings),
                    color = if (short == 0 && selected.isNotEmpty()) DowTokens.MossInk else DowTokens.InkMuted,
                    style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                    modifier = Modifier.weight(1.2f),
                )
            }
        },
    ) {
        BoxWithConstraints(Modifier.weight(1f)) {
            val boxWidth = maxWidth
            val boxHeight = maxHeight
            val wide = boxWidth >= 620.dp && boxHeight >= 360.dp
            if (wide) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    val cardWidth = minOf(boxWidth * 0.40f, (boxHeight - 8.dp) * 5f / 7f)
                    DowCrisisCardFace(
                        crisis = crisis,
                        score = projected,
                        needed = eligible,
                        strings = strings,
                        modifier = Modifier.width(cardWidth),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DowCrisisTrayContent(
                            state = state,
                            crisis = crisis,
                            player = player,
                            selected = selected,
                            strings = strings,
                            currentScore = currentScore,
                            projected = projected,
                            eligible = eligible,
                            short = short,
                            matching = matching,
                            wrong = wrong,
                            onToggle = { id ->
                                selected = if (id in selected) selected - id else selected + id
                            },
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val cardWidth = minOf(boxWidth * 0.70f, 280.dp)
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        DowCrisisCardFace(
                            crisis = crisis,
                            score = projected,
                            needed = eligible,
                            strings = strings,
                            modifier = Modifier.width(cardWidth),
                        )
                    }
                    DowCrisisTrayContent(
                        state = state,
                        crisis = crisis,
                        player = player,
                        selected = selected,
                        strings = strings,
                        currentScore = currentScore,
                        projected = projected,
                        eligible = eligible,
                        short = short,
                        matching = matching,
                        wrong = wrong,
                        onToggle = { id ->
                            selected = if (id in selected) selected - id else selected + id
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DowCrisisTrayContent(
    state: DowGameState,
    crisis: com.example.games.deadofwinter.model.DowCrisisDef,
    player: DowPlayerState?,
    selected: Set<String>,
    strings: DowStrings,
    currentScore: Int,
    projected: Int,
    eligible: Int,
    short: Int,
    matching: Int,
    wrong: Int,
    onToggle: (String) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                strings.t("THE COLONY NEEDS", "کلنی نیاز دارد"),
                color = DowTokens.Oxblood,
                style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
            )
            Text(
                strings.number(eligible),
                color = DowTokens.Ink,
                style = DowType.instrument(strings.isPersian).copy(fontSize = 26.sp),
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                strings.t("ON THE TABLE", "روی میز"),
                color = DowTokens.InkMuted,
                style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
            )
            Text(
                strings.number(projected),
                color = if (projected >= eligible) DowTokens.MossInk else DowTokens.Crimson,
                style = DowType.instrument(strings.isPersian).copy(fontSize = 20.sp),
            )
        }
        if (short == 0) {
            DowStamp(strings.t("PREVENTED", "جلوگیری"), DowTokens.MossInk, rotation = 2f, strings = strings)
        } else {
            DowStamp(
                "${strings.number(short)} ${strings.t("SHORT", "کم")}",
                DowTokens.Crimson,
                rotation = -2f,
                strings = strings,
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            strings.t("Prevent with", "جلوگیری با"),
            color = DowTokens.InkMuted,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
        )
        crisis.preventSymbols.groupingBy { it }.eachCount().forEach { (symbol, count) ->
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(DowTokens.Bone.copy(alpha = 0.65f))
                    .border(1.dp, DowTokens.Ink.copy(alpha = 0.22f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                DowGlyphIcon(symbolGlyphFor(symbol), Modifier.size(13.dp), color = DowTokens.Ink)
                Text(
                    "×${strings.number(count)}",
                    color = DowTokens.Ink,
                    style = DowType.instrument(strings.isPersian).copy(fontSize = 11.sp),
                )
            }
        }
    }
    DowTearLine()
    Text(
        strings.t("IF IT FAILS", "اگر شکست بخورد"),
        color = DowTokens.Crimson,
        style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
    )
    val consequences = crisisConsequences(crisis, strings)
    consequences.forEach { line ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(4.dp).background(DowTokens.Crimson, CircleShape))
            Text(
                line,
                color = DowTokens.Ink,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
            )
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(4.dp).background(DowTokens.MossInk, CircleShape))
        Text(
            "${strings.t("If prevented", "اگر جلوگیری شود")}: ${strings.moraleDelta(crisis.bonusMorale)}",
            color = DowTokens.MossInk,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
        )
    }
    DowRuleLine()
    DowSectionHeader(
        strings.t("FACE-DOWN ON THE TABLE", "پنهان روی میز"),
        strings,
    )
    if (state.crisisContributions.isEmpty()) {
        Text(
            strings.t("No cards face-down yet.", "هنوز کارتی پنهانی گذاشته نشده."),
            color = DowTokens.InkMuted,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
        )
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            state.crisisContributions.forEach { contribution ->
                val contributor = state.playerById(contribution.playerId)
                DowCardBack(
                    kind = DowBackKind.SUPPLY,
                    strings = strings,
                    modifier = Modifier.width(58.dp),
                    playerColor = contributor?.let { DowTokens.playerColor(it.colorIndex) },
                    count = contribution.itemIds.size,
                )
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "${strings.t("Contributed", "کمک‌شده")}: ${strings.number(currentScore)}",
            color = DowTokens.InkMuted,
            style = DowType.instrument(strings.isPersian).copy(fontSize = 11.sp),
        )
        if (matching > 0) {
            DowStamp("+${strings.number(matching)}", DowTokens.MossInk, rotation = 0f, strings = strings)
        }
        if (wrong > 0) {
            DowStamp("−${strings.number(wrong)}", DowTokens.Crimson, rotation = 0f, strings = strings)
        }
    }
    DowRuleLine()
    if (player != null && !player.isExiled) {
        DowSectionHeader(strings.t("Choose cards from your hand", "کارت‌هایی از دست خود انتخاب کنید"), strings)
        val hand = player.hand.mapNotNull { DowContent.itemById(it) }
        if (hand.isEmpty()) {
            Text(
                strings.t("Your hand is empty.", "دست‌هایتان خالی است."),
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
            )
        }
        hand.chunked(2).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { item ->
                    val isSelected = item.id in selected
                    val itemMatches = item.symbols.any { it in crisis.preventSymbols }
                    Box(Modifier.weight(1f)) {
                        DowItemFace(
                            item = item,
                            strings = strings,
                            modifier = Modifier.fillMaxWidth(),
                            selected = isSelected,
                            compact = true,
                            onClick = { onToggle(item.id) },
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .background(
                                    if (itemMatches) DowTokens.MossInk else DowTokens.Crimson,
                                    RoundedCornerShape(2.dp),
                                )
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        ) {
                            Text(
                                if (itemMatches) "+1" else "−1",
                                color = DowTokens.Bone,
                                style = DowType.instrument(strings.isPersian).copy(fontSize = 11.sp),
                            )
                        }
                        if (isSelected) {
                            inventoryMark(
                                selected = true,
                                strings = strings,
                                modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                            )
                        }
                    }
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    } else if (player != null) {
        Text(
            strings.t("Exiled players cannot contribute to the crisis.", "بازیکنان تبعیدی نمی‌توانند به بحران کمک کنند."),
            color = DowTokens.Oxblood,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
        )
    }
}

private fun crisisConsequences(
    crisis: com.example.games.deadofwinter.model.DowCrisisDef,
    strings: DowStrings,
): List<String> = buildList {
    if (crisis.failureMorale > 0) add(strings.moraleDelta(-crisis.failureMorale))
    if (crisis.failureZombiesColony > 0) {
        add("${strings.zombieDelta(crisis.failureZombiesColony)} ${strings.colony}")
    }
    if (crisis.failureZombiesLocations > 0) {
        add("${strings.zombieDelta(crisis.failureZombiesLocations)} ${strings.survivors}")
    }
    if (crisis.failureDespair > 0) add("${strings.despair} ${strings.signed(crisis.failureDespair)}")
    if (crisis.failureWaste > 0) add("${strings.waste} ${strings.signed(crisis.failureWaste)}")
    if (crisis.failureBandits > 0) add("${strings.bandit} ${strings.signed(crisis.failureBandits)}")
    if (isEmpty()) add(strings.t("No printed consequence.", "پیامد چاپ‌شده‌ای ندارد."))
}

// ===========================================================================
// Crossroads
// ===========================================================================

private fun crossroadsAccent(trigger: DowTriggerType): Color = when (trigger) {
    DowTriggerType.START_TURN -> DowTokens.Hazard
    DowTriggerType.MOVE -> DowTokens.Frost
    DowTriggerType.SEARCH -> DowTokens.Moss
    DowTriggerType.ATTACK -> DowTokens.Crimson
    DowTriggerType.BARRICADE -> DowTokens.Rust
    DowTriggerType.CLEAN_WASTE -> DowTokens.ParchmentDark
    DowTriggerType.PLAY_ITEM -> DowTokens.Brass
    DowTriggerType.CRISIS -> DowTokens.Oxblood
    DowTriggerType.COLONY_PHASE -> DowTokens.Steel
    DowTriggerType.ANY -> DowTokens.InkSoft
}

/**
 * The full crossroads reading surface. The scene is an original procedural civil-defense plate;
 * the choice tabs tear off at the perforation and are always 48dp.
 */
@Composable
fun DowCrossroadsDialog(
    card: DowCrossroadsDef,
    state: DowGameState,
    strings: DowStrings,
    playerId: String,
    onChoose: (Int) -> Unit,
) {
    val player = state.playerById(playerId)
    val accent = crossroadsAccent(card.triggerType)
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            DowPaper(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth(0.94f)
                    .fillMaxHeight(0.94f)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                stock = DowPaperStock.FORM,
                elevation = 22.dp,
                handlingSeed = card.id.hashCode(),
            ) {
                Column(Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.34f)
                            .background(DowTokens.Ink),
                    ) {
                        DowCrossroadsScene(
                            seed = card.id.hashCode(),
                            accent = accent,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, DowTokens.Ink.copy(alpha = 0.86f)),
                                        startY = 0f,
                                    ),
                                ),
                        )
                        Row(
                            Modifier.align(Alignment.TopStart).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                Modifier
                                    .background(accent, RoundedCornerShape(2.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    strings.crossroads.uppercase(),
                                    color = if (accent.luminance() > 0.18f) DowTokens.Ink else DowTokens.Bone,
                                    style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
                                )
                            }
                            Text(
                                player?.name ?: "",
                                color = DowTokens.Parchment.copy(alpha = 0.78f),
                                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                            )
                        }
                        Text(
                            if (strings.isPersian) card.titleFa else card.titleEn,
                            color = DowTokens.Bone,
                            style = DowType.cardTitle(strings.isPersian).copy(fontSize = 24.sp, lineHeight = 29.sp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.66f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.width(4.dp).height(16.dp).background(accent, RoundedCornerShape(1.dp)))
                            Text(
                                if (strings.isPersian) card.triggerFa else card.triggerEn,
                                color = DowTokens.Oxblood,
                                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
                                modifier = Modifier.weight(1f),
                            )
                            if (card.vote) DowStamp(strings.storyVote, DowTokens.InkSoft, rotation = 1f, strings = strings)
                            if (card.mature) DowStamp(strings.mature, DowTokens.Crimson, rotation = -2f, strings = strings)
                        }
                        DowRuleLine()
                        Text(
                            if (strings.isPersian) card.narrativeFa else card.narrativeEn,
                            color = DowTokens.Ink,
                            style = DowType.body(strings.isPersian).copy(fontSize = 12.sp, lineHeight = 19.sp),
                        )
                        DowTearLine()
                        card.options.forEachIndexed { index, option ->
                            val label = if (strings.isPersian) option.labelFa else option.labelEn
                            val result = if (strings.isPersian) option.resultFa else option.resultEn
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(DowTokens.Bone.copy(alpha = 0.70f))
                                    .border(
                                        1.dp,
                                        if (index == 0) DowTokens.Oxblood.copy(alpha = 0.55f) else DowTokens.Ink.copy(alpha = 0.35f),
                                        RoundedCornerShape(4.dp),
                                    )
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        if (strings.isPersian) "‹‹‹" else "›››",
                                        color = if (index == 0) DowTokens.Oxblood else DowTokens.InkSoft,
                                        style = DowType.instrument(strings.isPersian).copy(fontSize = 14.sp),
                                    )
                                    Text(
                                        label,
                                        color = DowTokens.Ink,
                                        style = DowType.objectName(strings.isPersian).copy(fontSize = 14.sp),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Text(
                                    result,
                                    color = DowTokens.InkMuted,
                                    style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
                                )
                                DowPaperAction(
                                    label = strings.choose,
                                    onClick = { onChoose(index) },
                                    modifier = Modifier.fillMaxWidth(),
                                    primary = index == 0,
                                    accent = if (index == 0) DowTokens.Oxblood else DowTokens.InkSoft,
                                    description = "$label — ${strings.choose}",
                                )
                            }
                        }
                        if (card.vote) {
                            Text(
                                strings.t(
                                    "The table usually votes; in this digital edition the active player chooses.",
                                    "معمولاً میز رأی می‌دهد؛ در این نسخه دیجیتال بازیکن فعال انتخاب می‌کند.",
                                ),
                                color = DowTokens.InkMuted,
                                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                            )
                        }
                        Text(
                            card.id.uppercase(),
                            color = DowTokens.InkMuted.copy(alpha = 0.7f),
                            style = DowType.micro(strings.isPersian).copy(fontSize = 8.sp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DowCrossroadsScene(seed: Int, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stableSeed = seed and 0x7FFFFFFF
        val drift = (stableSeed and 0xFF) / 255f
        drawRect(
            Brush.verticalGradient(
                listOf(DowTokens.ColonyPlate, DowTokens.Ink, DowTokens.TableEdge),
            ),
        )
        // Horizon and road.
        drawRect(DowTokens.Snow.copy(alpha = 0.16f), topLeft = Offset(0f, h * 0.62f), size = Size(w, h * 0.38f))
        val road = Path().apply {
            moveTo(w * 0.42f, h)
            lineTo(w * 0.50f + drift * w * 0.02f, h * 0.55f)
            lineTo(w * 0.56f, h)
            close()
        }
        drawPath(road, DowTokens.Ink.copy(alpha = 0.55f))
        // Row of buildings.
        repeat(5) { index ->
            val bw = w * (0.10f + (index % 3) * 0.025f)
            val bh = h * (0.18f + ((index * 7 + stableSeed) % 5) * 0.035f)
            val bx = w * (0.04f + index * 0.20f)
            val by = h * 0.62f - bh
            drawRect(DowTokens.InkSoft, topLeft = Offset(bx, by), size = Size(bw, bh))
            drawRect(DowTokens.Ink, topLeft = Offset(bx, by), size = Size(bw, bh), style = Stroke(1.2f))
            repeat(3) { window ->
                if ((index + window + stableSeed) % 3 != 0) {
                    drawRect(
                        DowTokens.Lamp.copy(alpha = 0.55f),
                        topLeft = Offset(bx + bw * (0.18f + window * 0.26f), by + bh * 0.30f),
                        size = Size(bw * 0.12f, bh * 0.16f),
                    )
                }
            }
        }
        // Signpost at the crossroads.
        val postX = w * 0.58f
        drawLine(DowTokens.Ink, Offset(postX, h * 0.40f), Offset(postX, h * 0.82f), 3f)
        val sign = Path().apply {
            moveTo(postX, h * 0.40f)
            lineTo(postX + w * 0.13f, h * 0.40f)
            lineTo(postX + w * 0.11f, h * 0.46f)
            lineTo(postX + w * 0.13f, h * 0.52f)
            lineTo(postX, h * 0.52f)
            close()
        }
        drawPath(sign, accent)
        drawPath(sign, DowTokens.Ink.copy(alpha = 0.65f), style = Stroke(1.2f))
        // Dead car and snow.
        drawOval(DowTokens.Ink.copy(alpha = 0.55f), topLeft = Offset(w * 0.14f, h * 0.78f), size = Size(w * 0.20f, h * 0.06f))
        drawRect(DowTokens.Rust, topLeft = Offset(w * 0.15f, h * 0.72f), size = Size(w * 0.18f, h * 0.07f))
        repeat(28) { index ->
            val x = ((index * 71 + stableSeed) % 257) / 257f * w
            val y = ((index * 43 + stableSeed / 3) % 113) / 113f * h
            drawCircle(DowTokens.Snow.copy(alpha = 0.25f), 1.2f + (index % 3), Offset(x, y))
        }
    }
}

// ===========================================================================
// Search
// ===========================================================================

@Composable
fun DowSearchDialog(
    uiState: DowUiState,
    strings: DowStrings,
    onKeep: (Int) -> Unit,
) {
    val pending = uiState.gameState?.pendingSearch ?: return
    if (pending.playerId != uiState.viewingPlayerId) return
    var focused by remember { mutableIntStateOf(-1) }
    var dealt by remember { mutableStateOf(false) }
    val motion = rememberDowMotion()
    LaunchedEffect(Unit) {
        if (motion.reduced) {
            dealt = true
        } else {
            kotlinx.coroutines.delay(90)
            dealt = true
        }
    }
    val location = DowBoard.nameFor(pending.locationId, strings.isPersian)
    val focusedItem = pending.drawnItemIds.getOrNull(focused)?.let { DowContent.itemById(it) }

    DowCardDialog(
        title = strings.t("Search result", "نتیجه جست‌وجو"),
        subtitle = "$location · ${strings.noise} ${strings.number(pending.noiseAdded)}",
        stock = DowPaperStock.INDEX,
        onDismiss = null,
        scrollable = false,
        strings = strings,
        footer = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DowPaperAction(
                    label = strings.keep,
                    onClick = { if (focused >= 0) onKeep(focused) },
                    modifier = Modifier.weight(1f),
                    primary = true,
                    enabled = focused >= 0,
                    accent = DowTokens.Oxblood,
                    leadingGlyph = DowGlyph.PINNED_SHEET,
                )
                Text(
                    if (focusedItem != null) {
                        itemName(focusedItem, strings)
                    } else {
                        strings.t("Tap a card to lift it from the drawer.", "برای برداشتن کارت از کشو آن را لمس کنید.")
                    },
                    color = DowTokens.InkMuted,
                    style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                    modifier = Modifier.weight(1f),
                )
            }
        },
    ) {
        BoxWithConstraints(Modifier.weight(1f)) {
            val boxWidth = maxWidth
            val boxHeight = maxHeight
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DowStamp(location, DowTokens.InkSoft, rotation = -1f, strings = strings)
                    DowNoiseSockets(pending.noiseAdded, strings)
                    Spacer(Modifier.weight(1f))
                    DowDeckStack(
                        count = pending.drawnItemIds.size,
                        strings = strings,
                        modifier = Modifier.width(56.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(DowTokens.Ink.copy(alpha = 0.88f))
                        .border(2.dp, DowTokens.Ink, RoundedCornerShape(4.dp)),
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(
                            Brush.verticalGradient(
                                listOf(DowTokens.Ink, DowTokens.TableEdge),
                            ),
                        )
                        // Drawer rails and a magnifier watermark.
                        drawLine(DowTokens.Parchment.copy(alpha = 0.10f), Offset(0f, size.height * 0.20f), Offset(size.width, size.height * 0.20f), 2f)
                        drawLine(DowTokens.Parchment.copy(alpha = 0.10f), Offset(0f, size.height * 0.88f), Offset(size.width, size.height * 0.88f), 2f)
                        drawCircle(
                            DowTokens.Parchment.copy(alpha = 0.08f),
                            size.minDimension * 0.20f,
                            Offset(size.width * 0.50f, size.height * 0.50f),
                            style = Stroke(size.minDimension * 0.04f),
                        )
                        drawLine(
                            DowTokens.Parchment.copy(alpha = 0.08f),
                            Offset(size.width * 0.62f, size.height * 0.62f),
                            Offset(size.width * 0.74f, size.height * 0.74f),
                            size.minDimension * 0.04f,
                            StrokeCap.Round,
                        )
                    }
                    val cardWidth = if (boxHeight < 380.dp) {
                        minOf(boxWidth * 0.42f, 132.dp)
                    } else {
                        minOf(boxWidth * 0.50f, 178.dp)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        pending.drawnItemIds.forEachIndexed { index, itemId ->
                            val item = DowContent.itemById(itemId) ?: return@forEachIndexed
                            val isFocused = focused == index
                            val angle = if (isFocused) 0f else (index - (pending.drawnItemIds.size - 1) / 2f) * 3.2f
                            Box(
                                modifier = Modifier
                                    .width(cardWidth)
                                    .height(cardWidth * 7f / 5f)
                                    .graphicsLayer {
                                        rotationZ = angle
                                        translationY = if (isFocused) -12f else 0f
                                        alpha = if (focused >= 0 && !isFocused) 0.34f else 1f
                                    }
                                    .clickable {
                                        if (isFocused) onKeep(index) else focused = index
                                    },
                            ) {
                                DowFlipCard(
                                    revealed = dealt,
                                    modifier = Modifier.fillMaxSize(),
                                    front = {
                                        DowCardBack(
                                            kind = DowBackKind.SUPPLY,
                                            strings = strings,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    },
                                    back = {
                                        DowItemFace(
                                            item = item,
                                            strings = strings,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    },
                                )
                                if (isFocused) {
                                    DowStamp(
                                        strings.keep,
                                        DowTokens.Oxblood,
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                                        rotation = -4f,
                                        filled = true,
                                        strings = strings,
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

@Composable
private fun DowNoiseSockets(count: Int, strings: DowStrings) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(3) { index ->
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (index < count) DowTokens.Frost.copy(alpha = 0.30f) else DowTokens.Ink.copy(alpha = 0.05f))
                    .border(1.dp, DowTokens.Ink.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                DowGlyphIcon(
                    DowGlyph.EAR,
                    Modifier.size(13.dp),
                    color = if (index < count) DowTokens.Ink else DowTokens.InkMuted.copy(alpha = 0.5f),
                )
            }
        }
        Text(
            "${strings.noise} ${strings.number(count)}",
            color = DowTokens.InkMuted,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
        )
    }
}

@Composable
private fun DowDeckStack(count: Int, strings: DowStrings, modifier: Modifier = Modifier) {
    Box(modifier.height(56.dp), contentAlignment = Alignment.Center) {
        repeat(3) { index ->
            Box(
                Modifier
                    .fillMaxWidth(0.86f)
                    .fillMaxHeight()
                    .offset(x = (index * 2).dp, y = (index * 2).dp)
                    .background(DowTokens.Manila, RoundedCornerShape(3.dp))
                    .border(1.dp, DowTokens.Ink.copy(alpha = 0.55f), RoundedCornerShape(3.dp)),
            )
        }
        Box(
            Modifier
                .fillMaxWidth(0.86f)
                .fillMaxHeight()
                .background(DowTokens.Ink, RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                strings.number(count),
                color = DowTokens.Bone,
                style = DowType.instrument(strings.isPersian).copy(fontSize = 14.sp),
            )
        }
    }
}

// ===========================================================================
// Exile ballot
// ===========================================================================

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
    val yes = pending.votes.values.count { it }
    val no = pending.votes.values.count { !it }
    DowCardDialog(
        title = strings.t("Vote to exile ${target.name}?", "رأی برای تبعید ${target.name}؟"),
        subtitle = "${strings.vote} · ${strings.number(pending.votes.size)}/${strings.number(pending.votes.size + pending.waitingFor.size)}",
        stock = DowPaperStock.FORM,
        onDismiss = null,
        strings = strings,
        footer = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DowPaperAction(
                    label = strings.t("KEEP THEM", "بماند"),
                    onClick = { onVote(false) },
                    modifier = Modifier.weight(1f),
                    accent = DowTokens.Steel,
                )
                DowPaperAction(
                    label = strings.t("EXILE", "تبعید"),
                    onClick = { onVote(true) },
                    modifier = Modifier.weight(1f),
                    primary = true,
                    accent = DowTokens.Oxblood,
                )
            }
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(48.dp).clip(CircleShape)) {
                PixelAvatarImage(target.avatarId, Modifier.size(48.dp).clip(CircleShape))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    target.name,
                    color = DowTokens.Ink,
                    style = DowType.objectName(strings.isPersian).copy(fontSize = 16.sp),
                )
                Text(
                    "${strings.number(target.livingSurvivors().size)} ${strings.survivors} · " +
                        "${strings.number(target.hand.size)} ${strings.items}",
                    color = DowTokens.InkMuted,
                    style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                )
            }
        }
        Text(
            strings.t(
                "A majority exiles ${target.name}. The first player breaks ties. Exiles lose their vote and crisis help.",
                "اکثریت ${target.name} را تبعید می‌کند. نفر اول تساوی را می‌شکند. تبعیدی حق رأی و کمک به بحران را از دست می‌دهد.",
            ),
            color = DowTokens.Ink,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
        )
        DowTearLine()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Text(
                    strings.t("YES", "بله"),
                    color = DowTokens.Oxblood,
                    style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
                )
                Text(
                    strings.number(yes),
                    color = DowTokens.Oxblood,
                    style = DowType.instrument(strings.isPersian).copy(fontSize = 24.sp),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    strings.t("NO", "خیر"),
                    color = DowTokens.MossInk,
                    style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
                )
                Text(
                    strings.number(no),
                    color = DowTokens.MossInk,
                    style = DowType.instrument(strings.isPersian).copy(fontSize = 24.sp),
                )
            }
        }
    }
}

// ===========================================================================
// Colony report ledger
// ===========================================================================

@Composable
fun DowColonyReportDialog(
    report: com.example.games.deadofwinter.model.DowColonyReport,
    strings: DowStrings,
    onDismiss: () -> Unit,
) {
    DowCardDialog(
        title = strings.colonyPhase,
        subtitle = strings.t("The night's ledger", "دفتر شب"),
        stock = DowPaperStock.FORM,
        onDismiss = onDismiss,
        strings = strings,
        footer = {
            DowPaperAction(
                label = strings.confirm,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(0.6f),
                primary = true,
                accent = DowTokens.InkSoft,
            )
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DowGlyphIcon(DowGlyph.BELL, Modifier.size(26.dp), color = DowTokens.Oxblood)
            Text(
                strings.t("The colony has counted its dead and its tins.", "کلنی مردگان و قوطی‌هایش را شمرده است."),
                color = DowTokens.Ink,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 12.sp, lineHeight = 17.sp),
                modifier = Modifier.weight(1f),
            )
        }
        DowLedgerRow(strings.food, "${strings.number(report.foodPaid)} ${strings.t("PAID", "پرداخت")}", strings)
        if (report.starved) {
            DowStamp(strings.starvation, DowTokens.Crimson, rotation = -3f, filled = true, strings = strings)
        }
        DowLedgerRow(
            strings.waste,
            "${strings.signed(-report.wasteMoraleLost)} ${strings.morale}",
            strings,
            accent = if (report.wasteMoraleLost > 0) DowTokens.Crimson else DowTokens.Ink,
        )
        DowLedgerRow(
            strings.crisis,
            "${strings.number(report.crisisPoints)} · " +
                if (report.crisisPrevented) strings.t("prevented", "جلوگیری شد") else strings.t("failed", "شکست خورد"),
            strings,
            accent = if (report.crisisPrevented) DowTokens.MossInk else DowTokens.Crimson,
        )
        DowLedgerRow(strings.zombies, strings.signed(report.zombiesAdded), strings, accent = DowTokens.Oxblood)
        DowLedgerRow(strings.survivors, strings.signed(-report.survivorsLost), strings, accent = if (report.survivorsLost > 0) DowTokens.Crimson else DowTokens.Ink)
        if (report.objectiveCompleted) {
            DowStamp(
                strings.t("OBJECTIVE COMPLETE", "هدف کامل شد"),
                DowTokens.MossInk,
                rotation = -2f,
                filled = true,
                strings = strings,
            )
        }
        DowRuleLine()
        Text(
            report.summary,
            color = DowTokens.InkMuted,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
        )
    }
}

// ===========================================================================
// Secret objective and privacy
// ===========================================================================

@Composable
private fun DowSecretObjectiveFace(
    objective: DowSecretObjectiveDef,
    playerName: String?,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    val title = if (strings.isPersian) objective.titleFa else objective.titleEn
    val narrative = if (strings.isPersian) objective.narrativeFa else objective.narrativeEn
    val goal = if (strings.isPersian) objective.goal.descriptionFa else objective.goal.descriptionEn
    DowCardFrame(
        modifier = modifier.aspectRatio(5f / 7f),
        stock = DowPaperStock.INDEX,
        handlingSeed = objective.id.hashCode(),
        tabColor = if (objective.isBetrayal) DowTokens.Oxblood else DowTokens.InkSoft,
        tabGlyph = DowGlyph.SEAL,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = 14.dp, top = 22.dp, end = 10.dp, bottom = 9.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    strings.secretObjective.uppercase(),
                    color = DowTokens.Oxblood,
                    style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
                )
                Spacer(Modifier.weight(1f))
                if (playerName != null) {
                    Text(
                        playerName,
                        color = DowTokens.InkMuted,
                        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                title,
                color = DowTokens.Ink,
                style = DowType.cardTitle(strings.isPersian).copy(fontSize = 21.sp, lineHeight = 26.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
            Box(Modifier.fillMaxWidth().height(2.dp).background(DowTokens.Oxblood.copy(alpha = 0.65f)).padding(top = 2.dp))
            Text(
                narrative,
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 5.dp),
            )
            Spacer(Modifier.weight(0.12f))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(3.dp))
                    .background(DowTokens.Ink.copy(alpha = 0.06f))
                    .border(1.dp, DowTokens.Ink.copy(alpha = 0.22f), RoundedCornerShape(3.dp))
                    .padding(7.dp),
            ) {
                Column {
                    Text(
                        strings.goal.uppercase(),
                        color = DowTokens.Oxblood,
                        style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
                    )
                    Text(
                        goal,
                        color = DowTokens.Ink,
                        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
                    )
                }
            }
            Spacer(Modifier.weight(0.12f))
            val conditions = buildList {
                if (objective.requiresMainObjective) {
                    add(strings.t("The main objective must also succeed.", "هدف اصلی هم باید کامل شود."))
                }
                objective.maxMorale?.let {
                    add(strings.t("Morale must be ${strings.number(it)} or less.", "روحیه باید ${strings.number(it)} یا کمتر باشد."))
                }
                if (objective.isBetrayal) add(strings.t("The colony must fail.", "کلنی باید شکست بخورد."))
                if (objective.exiled) add(strings.t("This is an exile objective.", "این یک هدف تبعیدی است."))
            }
            conditions.forEach { condition ->
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(4.dp).offset(y = 5.dp).background(DowTokens.Oxblood, CircleShape))
                    Text(
                        condition,
                        color = DowTokens.InkMuted,
                        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 15.sp),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    objective.id.uppercase() + " · " + (if (strings.isPersian) objective.set.labelFa else objective.set.labelEn),
                    color = DowTokens.InkMuted.copy(alpha = 0.7f),
                    style = DowType.micro(strings.isPersian).copy(fontSize = 8.sp),
                    modifier = Modifier.weight(1f),
                )
                if (objective.isBetrayal) {
                    DowStamp(strings.betrayer, DowTokens.Crimson, rotation = -4f, filled = true, strings = strings)
                }
            }
        }
    }
}

@Composable
private fun DowSecretObjectiveDialog(
    objective: DowSecretObjectiveDef,
    playerName: String,
    strings: DowStrings,
    onDismiss: () -> Unit,
) {
    val motion = rememberDowMotion()
    var stage by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        if (motion.reduced) {
            stage = 3
        } else {
            kotlinx.coroutines.delay(DowMotion.SealCrack.toLong())
            if (stage >= 3) return@LaunchedEffect
            stage = 1
            kotlinx.coroutines.delay(260)
            if (stage >= 3) return@LaunchedEffect
            stage = 2
            kotlinx.coroutines.delay(DowMotion.Draw.toLong())
            if (stage >= 3) return@LaunchedEffect
            stage = 3
        }
    }
    val reveal by animateFloatAsState(
        targetValue = if (stage >= 3) 1f else 0f,
        animationSpec = tween(if (motion.reduced) DowMotion.ReducedCrossfade else DowMotion.Draw, easing = DowMotion.EmphasizedDecelerate),
        label = "secretReveal",
    )
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            DowPaper(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(0.94f)
                    .heightIn(max = 900.dp)
                    .fillMaxHeight(0.92f)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                stock = DowPaperStock.MANILA,
                elevation = 20.dp,
                handlingSeed = objective.id.hashCode(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            strings.t("BREAK THE SEAL", "مهر را بشکنید"),
                            color = DowTokens.Oxblood,
                            style = DowType.stamp(strings.isPersian).copy(fontSize = 10.sp),
                            modifier = Modifier.weight(1f),
                        )
                        DowPaperAction(
                            label = if (stage >= 3) strings.close else strings.t("SKIP", "رد کردن"),
                            onClick = {
                                if (stage >= 3) onDismiss() else stage = 3
                            },
                            accent = DowTokens.Steel,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .aspectRatio(7f / 5f),
                    ) {
                        DowEnvelope(
                            modifier = Modifier.fillMaxSize(),
                            playerName = playerName,
                            label = strings.personal,
                            personal = true,
                            opened = stage >= 2,
                            handlingSeed = objective.id.hashCode(),
                            strings = strings,
                        )
                        if (stage == 1) {
                            Canvas(Modifier.fillMaxSize()) {
                                val y = size.height * 0.48f
                                val path = Path().apply {
                                    moveTo(size.width * 0.44f, y - 6f)
                                    lineTo(size.width * 0.47f, y + 2f)
                                    lineTo(size.width * 0.50f, y - 3f)
                                    lineTo(size.width * 0.53f, y + 4f)
                                    lineTo(size.width * 0.56f, y - 2f)
                                }
                                drawPath(path, DowTokens.Blood, style = Stroke(2.4f, cap = StrokeCap.Round))
                            }
                        }
                    }
                    if (stage < 3) {
                        Text(
                            strings.t("The wax is cracking…", "موم در حال ترک خوردن است…"),
                            color = DowTokens.InkMuted,
                            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                        )
                    }
                    if (stage >= 3) {
                        Box(
                            Modifier
                                .fillMaxWidth(0.84f)
                                .graphicsLayer {
                                    alpha = reveal
                                    translationY = (1f - reveal) * 40f
                                },
                        ) {
                            DowSecretObjectiveFace(
                                objective = objective,
                                playerName = playerName,
                                strings = strings,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        DowRuleLine()
                        DowSectionHeader(strings.goal, strings)
                        Text(
                            if (strings.isPersian) objective.goal.descriptionFa else objective.goal.descriptionEn,
                            color = DowTokens.Ink,
                            style = DowType.body(strings.isPersian).copy(fontSize = 12.sp, lineHeight = 18.sp),
                        )
                        val typedConditions = buildList {
                            if (objective.requiresMainObjective) {
                                add(strings.t("The main objective must also succeed.", "هدف اصلی هم باید کامل شود."))
                            }
                            objective.maxMorale?.let {
                                add(
                                    strings.t(
                                        "Morale must be ${strings.number(it)} or less.",
                                        "روحیه باید ${strings.number(it)} یا کمتر باشد.",
                                    ),
                                )
                            }
                            if (objective.isBetrayal) add(strings.t("The colony must fail.", "کلنی باید شکست بخورد."))
                            if (objective.exiled) add(strings.t("This is an exile objective.", "این یک هدف تبعیدی است."))
                        }
                        typedConditions.forEach { condition ->
                            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(4.dp).offset(y = 5.dp).background(DowTokens.Oxblood, CircleShape))
                                Text(
                                    condition,
                                    color = DowTokens.InkMuted,
                                    style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 15.sp),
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
fun DowPrivacyCurtain(
    playerName: String,
    strings: DowStrings,
    onReveal: () -> Unit,
    playerIndex: Int = 0,
    playerCount: Int = 0,
    round: Int = 0,
) {
    val motion = rememberDowMotion()
    var stage by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    LaunchedEffect(stage) {
        when (stage) {
            1 -> {
                kotlinx.coroutines.delay(if (motion.reduced) 60L else DowMotion.SealCrack.toLong())
                stage = 2
            }
            2 -> {
                kotlinx.coroutines.delay(if (motion.reduced) 40L else DowMotion.CurtainOpen.toLong())
                finished = true
            }
        }
    }
    LaunchedEffect(finished) {
        if (finished) onReveal()
    }
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(DowTokens.TableWood, DowTokens.Table, Color.Black),
                        ),
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                // Full-screen pointer barrier: the table consumes everything except the curtain's
                // own Reveal tab. Input is blocked until the owner breaks the seal.
                Box(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        },
                )
                Canvas(Modifier.fillMaxSize()) {
                    // Table grain and a cold vignette.
                    repeat(14) { index ->
                        drawLine(
                            DowTokens.TableWood.copy(alpha = 0.35f),
                            Offset(0f, size.height * index / 14f),
                            Offset(size.width, size.height * (index + 1) / 15f),
                            1.2f,
                        )
                    }
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                        ),
                        size.minDimension * 0.72f,
                        center,
                    )
                }
                val envelopeHeight = minOf(maxHeight * 0.30f, 220.dp)
                val envelopeWidth = minOf(envelopeHeight * 7f / 5f, maxWidth * 0.86f)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            strings.t("A SEALED ENVELOPE", "یک پاکت مُهرشده"),
                            color = DowTokens.Hazard,
                            style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
                        )
                        Box(
                            modifier = Modifier
                                .width(envelopeWidth)
                                .height(envelopeHeight),
                        ) {
                            DowEnvelope(
                                modifier = Modifier.fillMaxSize(),
                                playerName = playerName,
                                label = strings.personal,
                                personal = true,
                                opened = stage >= 2,
                                handlingSeed = playerName.hashCode(),
                                strings = strings,
                            )
                            if (stage == 1) {
                                Canvas(Modifier.fillMaxSize()) {
                                    val y = size.height * 0.48f
                                    val path = Path().apply {
                                        moveTo(size.width * 0.44f, y - 8f)
                                        lineTo(size.width * 0.47f, y + 3f)
                                        lineTo(size.width * 0.50f, y - 4f)
                                        lineTo(size.width * 0.53f, y + 5f)
                                        lineTo(size.width * 0.56f, y - 2f)
                                    }
                                    drawPath(path, DowTokens.Blood, style = Stroke(2.6f, cap = StrokeCap.Round))
                                }
                            }
                        }
                        Text(
                            playerName,
                            color = DowTokens.ParchmentLight,
                            style = DowType.display(strings.isPersian).copy(fontSize = 26.sp, lineHeight = 32.sp),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (playerCount > 0) {
                            Text(
                                strings.t(
                                    "Player ${strings.number(playerIndex)} of ${strings.number(playerCount)} · Round ${strings.number(round)}",
                                    "بازیکن ${strings.number(playerIndex)} از ${strings.number(playerCount)} · دور ${strings.number(round)}",
                                ),
                                color = DowTokens.Parchment.copy(alpha = 0.72f),
                                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                            )
                        }
                        Text(
                            strings.passDevice,
                            color = DowTokens.Parchment,
                            style = DowType.body(strings.isPersian).copy(fontSize = 13.sp),
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            strings.t("Only this player should look at the screen.", "فقط این بازیکن باید به صفحه نگاه کند."),
                            color = DowTokens.Parchment.copy(alpha = 0.62f),
                            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                            textAlign = TextAlign.Center,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        DowPaperAction(
                            label = strings.reveal,
                            onClick = {
                                if (stage == 0) {
                                    stage = 1
                                } else {
                                    stage = 2
                                    finished = true
                                }
                            },
                            modifier = Modifier
                                .widthIn(min = 220.dp, max = 360.dp)
                                .fillMaxWidth(0.74f),
                            primary = true,
                            accent = DowTokens.Oxblood,
                            description = strings.reveal,
                        )
                    }
                }
            }
        }
    }
}

// ===========================================================================
// Pickers and confirmations
// ===========================================================================

@Composable
fun DowLocationPickerDialog(
    state: DowGameState,
    strings: DowStrings,
    title: String,
    includeColony: Boolean = true,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val ids = (if (includeColony) listOf(DowBoard.COLONY_ID) else emptyList()) + state.locations.keys.toList()
    DowCardDialog(
        title = title,
        subtitle = strings.t("Choose a place with room for one more.", "جایی با جای خالی برای یک نفر انتخاب کنید."),
        stock = DowPaperStock.INDEX,
        onDismiss = onDismiss,
        scrollable = false,
        strings = strings,
        footer = {
            DowPaperAction(strings.cancel, onDismiss, modifier = Modifier.fillMaxWidth(0.5f), accent = DowTokens.Steel)
        },
    ) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(ids, key = { it }) { locationId ->
                val name = DowBoard.nameFor(locationId, strings.isPersian)
                val location = state.locations[locationId]
                val capacity = if (locationId == DowBoard.COLONY_ID) {
                    8
                } else {
                    DowBoard.locationById(locationId)?.survivorCapacity ?: 4
                }
                val occupied = state.occupiedSurvivorSpaces(locationId)
                val zombies = if (locationId == DowBoard.COLONY_ID) {
                    state.colony.entranceZombies.sum()
                } else {
                    (location?.zombies ?: 0) + (location?.specialZombies ?: 0)
                }
                val full = occupied >= capacity
                val index = DowBoard.allLocations.indexOfFirst { it.id == locationId }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (full) DowTokens.Oxblood.copy(alpha = 0.08f) else DowTokens.Bone.copy(alpha = 0.55f))
                        .border(1.dp, DowTokens.Ink.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
                        .clickable(enabled = !full) { onPick(locationId) }
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(DowTokens.Ink, RoundedCornerShape(3.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (index >= 0) strings.doorNumber(index + 1) else strings.t("C", "ک"),
                            color = DowTokens.Bone,
                            style = DowType.instrument(strings.isPersian).copy(fontSize = 13.sp),
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            name,
                            color = DowTokens.Ink,
                            style = DowType.objectName(strings.isPersian).copy(fontSize = 13.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${strings.ratio(occupied, capacity)} ${strings.survivors}",
                            color = if (full) DowTokens.Crimson else DowTokens.InkMuted,
                            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        DowGlyphIcon(DowGlyph.SHAMBLER, Modifier.size(14.dp), color = DowTokens.Oxblood)
                        Text(
                            strings.number(zombies),
                            color = DowTokens.Oxblood,
                            style = DowType.instrument(strings.isPersian).copy(fontSize = 12.sp),
                        )
                    }
                    if (full) {
                        DowStamp(strings.full, DowTokens.Crimson, rotation = -3f, strings = strings)
                    }
                }
            }
        }
    }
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
    val zombies = if (locationId == DowBoard.COLONY_ID) {
        state.colony.entranceZombies.sum()
    } else {
        (location?.zombies ?: 0) + (location?.specialZombies ?: 0)
    }
    val bandits = location?.bandits ?: 0
    val enemies = state.players
        .filter { it.id != player.id && !it.isEliminated }
        .flatMap { other -> other.livingSurvivors().filter { it.locationId == locationId }.map { other to it } }
    DowCardDialog(
        title = strings.attack,
        subtitle = DowBoard.nameFor(locationId, strings.isPersian),
        stock = DowPaperStock.FORM,
        onDismiss = onDismiss,
        strings = strings,
        footer = {
            DowPaperAction(strings.cancel, onDismiss, modifier = Modifier.fillMaxWidth(0.5f), accent = DowTokens.Steel)
        },
    ) {
        DowSectionHeader(strings.t("Targets here", "هدف‌های اینجا"), strings)
        if (zombies > 0) {
            DowPaperAction(
                label = "${strings.attack} ${strings.zombie} (${strings.number(zombies)})",
                onClick = onAttackZombie,
                modifier = Modifier.fillMaxWidth(),
                primary = true,
                accent = DowTokens.InkSoft,
                leadingGlyph = DowGlyph.SHAMBLER,
            )
        }
        if (bandits > 0) {
            DowPaperAction(
                label = "${strings.attack} ${strings.bandit} (${strings.number(bandits)})",
                onClick = onAttackBandit,
                modifier = Modifier.fillMaxWidth(),
                primary = true,
                accent = DowTokens.Rust,
                leadingGlyph = DowGlyph.RIFLE,
            )
        }
        if (enemies.isNotEmpty() && !state.isCoop()) {
            DowSectionHeader(strings.t("Enemy survivors", "بازمانده‌های دشمن"), strings)
            enemies.forEach { (other, target) ->
                val def = DowContent.survivorById(target.cardId)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(DowTokens.Bone.copy(alpha = 0.55f))
                        .border(1.dp, DowTokens.Ink.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
                        .clickable { onAttackSurvivor(other.id, target.instanceId) }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DowPortrait(
                        def?.id?.hashCode() ?: target.cardId.hashCode(),
                        Modifier.size(34.dp).clip(RoundedCornerShape(3.dp)),
                        playerColor = DowTokens.playerColor(other.colorIndex),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            def?.let { if (strings.isPersian) it.nameFa else it.name } ?: target.cardId,
                            color = DowTokens.Ink,
                            style = DowType.label(strings.isPersian).copy(fontSize = 12.sp),
                        )
                        Text(
                            other.name,
                            color = DowTokens.InkMuted,
                            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                        )
                    }
                    DowStamp(strings.attack, DowTokens.Crimson, rotation = 0f, strings = strings)
                }
            }
        }
        if (zombies == 0 && bandits == 0 && enemies.isEmpty()) {
            DowStamp(strings.t("NOTHING TO FIGHT", "چیزی برای جنگیدن نیست"), DowTokens.InkMuted, rotation = -2f, strings = strings)
            Text(
                strings.t("No targets here.", "هیچ هدفی اینجا نیست."),
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
            )
        }
    }
}

@Composable
fun DowVoteTargetPickerDialog(
    state: DowGameState,
    strings: DowStrings,
    localPlayerId: String,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val candidates = state.players.filter { it.id != localPlayerId && !it.isExiled && !it.isEliminated }
    DowCardDialog(
        title = strings.voteToExile,
        subtitle = strings.t("A majority sends them out into the cold.", "اکثریت آن‌ها را به سرما می‌فرستد."),
        stock = DowPaperStock.FORM,
        onDismiss = onDismiss,
        strings = strings,
        footer = {
            DowPaperAction(strings.cancel, onDismiss, modifier = Modifier.fillMaxWidth(0.5f), accent = DowTokens.Steel)
        },
    ) {
        if (candidates.isEmpty()) {
            Text(
                strings.t("No one can be exiled right now.", "در حال حاضر کسی را نمی‌توان تبعید کرد."),
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
            )
        }
        candidates.forEach { player ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(DowTokens.Bone.copy(alpha = 0.55f))
                    .border(1.dp, DowTokens.Ink.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
                    .clickable { onPick(player.id) }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.size(40.dp).clip(CircleShape)) {
                    PixelAvatarImage(player.avatarId, Modifier.size(40.dp).clip(CircleShape))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        player.name,
                        color = DowTokens.Ink,
                        style = DowType.objectName(strings.isPersian).copy(fontSize = 13.sp),
                    )
                    Text(
                        "${strings.number(player.livingSurvivors().size)} ${strings.survivors} · " +
                            "${strings.number(player.hand.size)} ${strings.items}",
                        color = DowTokens.InkMuted,
                        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                    )
                }
                DowStamp(strings.vote, DowTokens.Oxblood, rotation = -1f, strings = strings)
            }
        }
    }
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
    DowCardDialog(
        title = strings.spendFood,
        subtitle = "${strings.food}: ${strings.number(state.colony.food)}",
        stock = DowPaperStock.INDEX,
        onDismiss = onDismiss,
        strings = strings,
        footer = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DowPaperAction(strings.cancel, onDismiss, modifier = Modifier.weight(1f), accent = DowTokens.Steel)
                DowPaperAction(
                    label = strings.confirm,
                    onClick = { onSpend(amount, dieIndex) },
                    modifier = Modifier.weight(1.2f),
                    primary = true,
                    enabled = dieIndex >= 0 && state.colony.food >= amount,
                    accent = DowTokens.MossInk,
                )
            }
        },
    ) {
        Text(
            strings.t(
                "Spend food tokens to raise one unused die by 1 per token.",
                "واحد غذا خرج کنید تا یک تاس استفاده‌نشده به ازای هر واحد ۱ بالا برود.",
            ),
            color = DowTokens.InkMuted,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DowGlyphIcon(DowGlyph.TIN, Modifier.size(20.dp), color = DowTokens.MossInk)
            Text(
                strings.number(state.colony.food),
                color = DowTokens.Ink,
                style = DowType.instrument(strings.isPersian).copy(fontSize = 22.sp),
            )
            Text(
                strings.food,
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
            )
        }
        DowSectionHeader(strings.t("Choose a die", "یک تاس انتخاب کنید"), strings)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            player.unusedDice.forEachIndexed { index, value ->
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { dieIndex = index },
                    contentAlignment = Alignment.Center,
                ) {
                    DowDie(
                        value = value,
                        selected = dieIndex == index,
                        onClick = {},
                    )
                }
            }
            if (player.unusedDice.isEmpty()) {
                Text(
                    strings.t("No unused dice.", "تاس استفاده‌نشده‌ای نیست."),
                    color = DowTokens.Oxblood,
                    style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                )
            }
        }
        DowSectionHeader(strings.t("Spend", "خرج کردن"), strings)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..minOf(3, state.colony.food.coerceAtLeast(0))).forEach { n ->
                DowPaperAction(
                    label = strings.number(n),
                    onClick = { amount = n },
                    primary = amount == n,
                    accent = DowTokens.MossInk,
                )
            }
        }
    }
}

@Composable
fun DowExitConfirmDialog(
    strings: DowStrings,
    isPassAndPlay: Boolean,
    onDismiss: () -> Unit,
    onExit: () -> Unit,
    onRestart: () -> Unit,
) {
    var armed by remember { mutableStateOf(false) }
    DowCardDialog(
        title = strings.t("Leave the colony?", "کلنی را ترک می‌کنید؟"),
        subtitle = if (isPassAndPlay) {
            strings.t("The match is saved on this device.", "مسابقه روی این دستگاه ذخیره می‌شود.")
        } else {
            strings.t("The match will continue without you.", "مسابقه بدون شما ادامه می‌یابد.")
        },
        stock = DowPaperStock.FORM,
        onDismiss = onDismiss,
        strings = strings,
        footer = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DowPaperAction(strings.cancel, onDismiss, modifier = Modifier.weight(0.9f), accent = DowTokens.Steel)
                if (isPassAndPlay) {
                    DowPaperAction(
                        label = strings.restart,
                        onClick = onRestart,
                        modifier = Modifier.weight(1f),
                        accent = DowTokens.Rust,
                    )
                }
                DowPaperAction(
                    label = if (armed) strings.t("CONFIRM EXIT", "تأیید خروج") else strings.exit,
                    onClick = { if (armed) onExit() else armed = true },
                    modifier = Modifier.weight(1.2f),
                    primary = armed,
                    accent = DowTokens.Oxblood,
                )
            }
        },
    ) {
        Text(
            strings.t(
                "The lamp stays lit for as long as the colony lasts. Leaving the table ends your seat.",
                "چراغ تا زمانی که کلنی دوام بیاورد روشن می‌ماند. ترک میز، صندلی شما را پایان می‌دهد.",
            ),
            color = DowTokens.Ink,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 12.sp, lineHeight = 17.sp),
        )
        DowTearLine()
        Text(
            if (armed) {
                strings.t("The tear is already started. Tap once more to leave.", "پاره‌شدن آغاز شده. برای رفتن یک بار دیگر ضربه بزنید.")
            } else {
                strings.t("Tearing this sheet leaves the match.", "پاره کردن این برگ، مسابقه را ترک می‌کند.")
            },
            color = if (armed) DowTokens.Crimson else DowTokens.InkMuted,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
        )
    }
}

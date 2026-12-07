package com.example.games.shelem.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.i18n.LocalAppStrings
import com.example.core.profile.PixelAvatarMedallion
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemDeck
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.theme.ShelemCosmetics
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemTableTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ShelemCarpetBackdrop(
    theme: ShelemTableTheme,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    val palette = ShelemCosmetics.tablePalette(theme)
    Box(modifier.background(palette.backgroundTop)) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(palette.backgroundTop, palette.backgroundBottom),
                ),
            )
            drawCarpetBorder(palette)
            drawCarpetLattice(palette)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.42f)),
                    center = Offset(size.width / 2f, size.height * 0.45f),
                    radius = maxOf(size.width, size.height) * 0.66f,
                ),
            )
        }
        content()
    }
}

private fun DrawScope.drawCarpetBorder(palette: com.example.games.shelem.ui.theme.ShelemTablePalette) {
    val inset = 10.dp.toPx()
    val outer = 2.dp.toPx()
    drawRoundRect(
        color = palette.accent.copy(alpha = 0.35f),
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = CornerRadius(18.dp.toPx()),
        style = Stroke(outer),
    )
    drawRoundRect(
        color = palette.pattern.copy(alpha = 0.22f),
        topLeft = Offset(inset * 1.7f, inset * 1.7f),
        size = Size(size.width - inset * 3.4f, size.height - inset * 3.4f),
        cornerRadius = CornerRadius(14.dp.toPx()),
        style = Stroke(1.dp.toPx()),
    )
}

private fun DrawScope.drawCarpetLattice(palette: com.example.games.shelem.ui.theme.ShelemTablePalette) {
    val cell = 54.dp.toPx()
    var row = 0
    var y = -cell
    while (y < size.height + cell) {
        var x = if (row % 2 == 0) -cell else -cell / 2f
        while (x < size.width + cell) {
            val path = Path().apply {
                moveTo(x + cell / 2f, y)
                lineTo(x + cell * 0.72f, y + cell * 0.5f)
                lineTo(x + cell / 2f, y + cell)
                lineTo(x + cell * 0.28f, y + cell * 0.5f)
                close()
            }
            drawPath(path, palette.pattern.copy(alpha = 0.055f))
            drawPath(path, palette.pattern.copy(alpha = 0.12f), style = Stroke(0.7.dp.toPx()))
            drawCircle(
                color = palette.pattern.copy(alpha = 0.16f),
                radius = cell * 0.065f,
                center = Offset(x + cell / 2f, y + cell / 2f),
            )
            x += cell
        }
        y += cell * 0.82f
        row++
    }
    drawCentralMedallion(palette)
}

private fun DrawScope.drawCentralMedallion(palette: com.example.games.shelem.ui.theme.ShelemTablePalette) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = minOf(size.width, size.height) * 0.22f
    rotate(45f, pivot = center) {
        drawRoundRect(
            color = palette.pattern.copy(alpha = 0.06f),
            topLeft = center - Offset(radius * 0.8f, radius * 0.8f),
            size = Size(radius * 1.6f, radius * 1.6f),
            cornerRadius = CornerRadius(radius * 0.2f),
            style = Stroke(1.dp.toPx()),
        )
    }
    repeat(2) { ring ->
        drawCircle(
            color = palette.pattern.copy(alpha = 0.11f - ring * 0.04f),
            radius = radius * (1f - ring * 0.3f),
            center = center,
            style = Stroke(0.8.dp.toPx()),
        )
    }
    val star = Path()
    repeat(16) { index ->
        val angle = -PI / 2 + index * PI / 8
        val r = if (index % 2 == 0) radius * 0.75f else radius * 0.28f
        val point = Offset(
            center.x + cos(angle).toFloat() * r,
            center.y + sin(angle).toFloat() * r,
        )
        if (index == 0) star.moveTo(point.x, point.y) else star.lineTo(point.x, point.y)
    }
    star.close()
    drawPath(star, palette.pattern.copy(alpha = 0.05f))
    drawPath(star, palette.pattern.copy(alpha = 0.15f), style = Stroke(0.8.dp.toPx()))
}

@Composable
fun ShelemFeltTable(
    theme: ShelemTableTheme,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = ShelemCosmetics.tablePalette(theme)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(
                Brush.radialGradient(
                    listOf(palette.feltCenter, palette.feltEdge),
                ),
            )
            .border(2.dp, palette.accent.copy(alpha = 0.34f), RoundedCornerShape(percent = 50))
            .padding(18.dp),
    ) {
        content()
    }
}

@Composable
fun ShelemOpponentSeat(
    player: ShelemPlayer,
    strings: ShelemStringBundle,
    skin: ShelemDeckSkin,
    isCurrent: Boolean,
    isPartnerOfViewer: Boolean,
    isDeclarer: Boolean,
    isPartner: Boolean,
    bid: Int,
    hasPassed: Boolean,
    tricks: Int,
    capturedPoints: Int = player.capturedCardPoints,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val activeColor by animateColorAsState(
        targetValue = if (isCurrent) Color(0xFFFFD37A) else Color.Transparent,
        animationSpec = tween(260),
        label = "shelem-seat-glow",
    )
    val pulse = rememberInfiniteTransition(label = "shelem-seat-pulse").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(980),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shelem-seat-pulse-value",
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xCC14090D))
            .border(
                width = if (isCurrent) 1.4.dp else 0.8.dp,
                color = if (isCurrent) activeColor.copy(alpha = pulse.value) else Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(16.dp),
            )
            .padding(horizontal = 9.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PixelAvatarMedallion(
                avatarId = player.avatarId,
                ringColor = if (isDeclarer) Color(0xFFE4BD72) else Color.White.copy(alpha = 0.22f),
                size = if (compact) 28.dp else 34.dp,
                isActive = isCurrent,
                isBot = player.isBot,
            )
            Spacer(Modifier.width(6.dp))
            Column(Modifier.width(if (compact) 74.dp else 96.dp)) {
                Text(
                    text = player.name,
                    color = Color(0xFFFFF2D8),
                    fontSize = if (compact) 11.sp else 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isDeclarer) {
                        Text(
                            text = "♛",
                            color = Color(0xFFE4BD72),
                            fontSize = 10.sp,
                        )
                        Spacer(Modifier.width(2.dp))
                    }
                    Text(
                        text = when {
                            isPartner -> strings.partner
                            isDeclarer -> strings.declarer
                            isPartnerOfViewer -> strings.partner
                            else -> if (player.isBot) strings.bot else strings.human
                        },
                        color = if (isPartner || isDeclarer) Color(0xFFE4BD72) else Color.White.copy(alpha = 0.55f),
                        fontSize = 9.sp,
                        maxLines = 1,
                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShelemFaceDownStack(
                skin = skin,
                count = player.handSize,
                compact = true,
                modifier = Modifier
                    .width(36.dp)
                    .height(24.dp)
                    .alpha(if (player.handSize == 0) 0.25f else 1f),
            )
            Spacer(Modifier.width(7.dp))
            Column {
                Text(
                    text = strings.cards(player.handSize),
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 9.sp,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
                Text(
                    text = "${strings.points(capturedPoints)} · ${strings.tricks(tricks)}",
                    color = Color(0xFFE4BD72).copy(alpha = 0.9f),
                    fontSize = 9.sp,
                    maxLines = 1,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
            }
        }
        if (bid > 0 || hasPassed) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = when {
                    hasPassed -> strings.pass
                    bid > 0 -> strings.bidAction(bid)
                    else -> ""
                },
                color = if (hasPassed) Color.White.copy(alpha = 0.4f) else Color(0xFFE4BD72),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
        }
    }
}

@Composable
fun ShelemTableThemeSwatch(
    theme: ShelemTableTheme,
    strings: ShelemStringBundle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ShelemCosmetics.tablePalette(theme)
    Column(
        modifier = modifier
            .width(150.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
            .border(
                width = if (selected) 1.6.dp else 0.8.dp,
                color = if (selected) palette.accent else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .clip(RoundedCornerShape(11.dp)),
        ) {
            ShelemCarpetBackdrop(theme = theme, modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ShelemFeltTable(theme = theme, modifier = Modifier.fillMaxSize()) {}
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = strings.tableThemeName(theme),
            color = Color(0xFFFFF2D8),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
        )
        Text(
            text = strings.tableThemeBlurb(theme),
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 9.sp,
            lineHeight = 12.sp,
            maxLines = 2,
            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
        )
    }
}

@Composable
fun ShelemDeckSkinTile(
    skin: ShelemDeckSkin,
    strings: ShelemStringBundle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ShelemCosmetics.deckPalette(skin)
    val ace = remember(skin) { ShelemDeck.standardCards.first { it.id == "HA" } }
    val joker = ShelemCard.JOKER_RED
    Column(
        modifier = modifier
            .width(178.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) palette.gold.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
            .border(
                width = if (selected) 1.6.dp else 0.8.dp,
                color = if (selected) palette.gold else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(9.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            ShelemCardFace(
                card = ace,
                skin = skin,
                isPersian = strings.isPersian,
                modifier = Modifier.width(52.dp),
                showPointBadge = false,
            )
            ShelemCardBack(skin = skin, modifier = Modifier.width(46.dp))
            ShelemCardFace(
                card = joker,
                skin = skin,
                isPersian = strings.isPersian,
                modifier = Modifier.width(46.dp),
                showPointBadge = false,
            )
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = strings.deckSkinName(skin),
            color = Color(0xFFFFF2D8),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
        )
        Text(
            text = strings.deckSkinBlurb(skin),
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 9.sp,
            lineHeight = 12.sp,
            maxLines = 2,
            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
        )
    }
}

@Composable
fun ShelemDesignStudioDialog(
    strings: ShelemStringBundle,
    initialDeck: ShelemDeckSkin,
    initialTable: ShelemTableTheme,
    onDismiss: () -> Unit,
    onApply: (ShelemDeckSkin, ShelemTableTheme) -> Unit,
) {
    var deck by remember { mutableStateOf(initialDeck) }
    var table by remember { mutableStateOf(initialTable) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF1A0D12),
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Style,
                        contentDescription = null,
                        tint = Color(0xFFE4BD72),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = strings.designStudio,
                            color = Color(0xFFFFF3D8),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                        )
                        Text(
                            text = strings.designLiveHint,
                            color = Color.White.copy(alpha = 0.58f),
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = strings.close,
                            tint = Color.White.copy(alpha = 0.7f),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = strings.chooseDeck,
                    color = Color(0xFFE4BD72),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ShelemDeckSkin.entries.forEach { skin ->
                        ShelemDeckSkinTile(
                            skin = skin,
                            strings = strings,
                            selected = skin == deck,
                            onClick = { deck = skin },
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = strings.chooseTable,
                    color = Color(0xFFE4BD72),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ShelemTableTheme.entries.forEach { theme ->
                        ShelemTableThemeSwatch(
                            theme = theme,
                            strings = strings,
                            selected = theme == table,
                            onClick = { table = theme },
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.cancel,
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFC99A44))
                            .clickable {
                                onApply(deck, table)
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = strings.apply,
                            color = Color(0xFF201207),
                            fontWeight = FontWeight.Bold,
                            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ShelemErrorBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xF25A1018))
            .border(1.dp, Color(0xFFFF9C9C).copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = message,
            color = Color(0xFFFFE9E4),
            fontSize = 10.sp,
            lineHeight = 14.sp,
            modifier = Modifier.weight(1f),
            fontFamily = ShelemCosmetics.bodyFont(LocalAppStrings.current.isPersian),
        )
        IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
            Icon(
                Icons.Filled.Close,
                contentDescription = null,
                tint = Color(0xFFFFE9E4),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
fun ShelemTableHeaderChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = Color(0xFFE4BD72),
    onClick: (() -> Unit)? = null,
) {
    val isPersian = LocalAppStrings.current.isPersian
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .background(Color(0xB312070A))
            .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.48f),
            fontSize = 8.sp,
            maxLines = 1,
            fontFamily = ShelemCosmetics.bodyFont(isPersian),
        )
        Text(
            text = value,
            color = accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            fontFamily = ShelemCosmetics.bodyFont(isPersian),
        )
    }
}

@Composable
fun ShelemMiniScoreRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = Color(0xFFE4BD72),
) {
    val isPersian = LocalAppStrings.current.isPersian
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 10.sp,
            fontFamily = ShelemCosmetics.bodyFont(isPersian),
        )
        Text(
            text = value,
            color = accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = ShelemCosmetics.bodyFont(isPersian),
        )
    }
}

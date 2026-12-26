package com.example.games.wingspan.ui.components

import com.example.core.theme.WingspanArtPalette

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.ui.AsyncDrawableImage
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.wingspan.data.WingspanCatalog
import com.example.games.wingspan.engine.WingspanEngine
import com.example.games.wingspan.model.BirdCard
import com.example.games.wingspan.model.BonusCard
import com.example.games.wingspan.model.FoodType
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.PowerTrigger
import com.example.games.wingspan.model.WingspanMatchState
import com.example.games.wingspan.model.WingspanPlayer
import com.example.games.wingspan.model.WingspanRules
import com.example.games.wingspan.ui.WingspanBirdArt
import com.example.games.wingspan.ui.WingspanStrings
import com.example.games.wingspan.ui.theme.WingspanTokens

@DrawableRes
fun wingspanBirdArtRes(card: BirdCard): Int {
    val real = WingspanBirdArt.artFor(card.id)
    if (real != 0) return real
    return when (card.habitats.firstOrNull() ?: Habitat.FOREST) {
        Habitat.FOREST -> R.drawable.img_wingspan_habitat_forest
        Habitat.GRASSLAND -> R.drawable.img_wingspan_habitat_grassland
        Habitat.WETLAND -> R.drawable.img_wingspan_habitat_wetland
    }
}

/**
 * Birds on Wingspan cards: real species photography in an ornate parchment frame with
 * food cost, victory points, habitats, nest, egg limit, wingspan and power.
 */
@Composable
fun WingspanBirdCard(
    card: BirdCard,
    strings: WingspanStrings,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    showPower: Boolean = true,
) {
    val shape = RoundedCornerShape(13.dp)
    val accent = WingspanTokens.birdColor(card.color)
    val triggerColor = WingspanTokens.powerAccent(card.power.trigger)
    val art = wingspanBirdArtRes(card)
    val cardBg = WingspanTokens.cardBackground()
    Column(
        modifier = modifier
            .shadow(if (selected) 10.dp else 5.dp, shape)
            .clip(shape)
            .background(cardBg)
            .border(
                width = if (selected) 2.4.dp else 1.4.dp,
                brush = Brush.linearGradient(
                    listOf(
                        if (selected) WingspanTokens.GoldBright else WingspanTokens.GoldBright.copy(alpha = 0.85f),
                        WingspanTokens.Gold,
                        accent.copy(alpha = 0.9f),
                    )
                ),
                shape = shape,
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)),
        ) {
            AsyncDrawableImage(
                resId = art,
                contentDescription = card.nameEn,
                contentScale = ContentScale.Crop,
                placeholderColor = WingspanTokens.ForestDeep,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to WingspanArtPalette.C_33000000,
                            0.6f to Color.Transparent,
                            1.0f to WingspanArtPalette.C_CC0D1713,
                        )
                    )
            )
            // Food cost column (top-left)
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(WingspanArtPalette.C_B315211C)
                    .border(0.8.dp, WingspanTokens.GoldBright.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                    .padding(3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                card.foodCost.forEach { (type, qty) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WingspanFoodToken(type = type, size = 17.dp)
                        if (qty > 1) {
                            Text(
                                text = "×${strings.digits(qty)}",
                                color = WingspanTokens.GoldPale,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }
            // Victory points badge (top-right)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(WingspanArtPalette.C_FFFFF1C2, WingspanTokens.GoldBright, WingspanTokens.Gold)
                        )
                    )
                    .border(1.2.dp, WingspanArtPalette.C_FFFFF8E4, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = strings.digits(card.points),
                    color = WingspanArtPalette.C_FF3A2808,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                )
            }
            // Habitat medallions (bottom-left of artwork)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                card.habitats.forEach { habitat ->
                    WingspanHabitatBadge(habitat = habitat, size = 19.dp)
                }
            }
            // Color swatch + expansion marker (bottom-right)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (card.expansion != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(WingspanArtPalette.C_CC12201B)
                            .border(0.6.dp, WingspanTokens.GoldBright.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = card.expansion.name.take(2),
                            color = WingspanTokens.GoldBright,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .border(1.dp, Color.White.copy(alpha = 0.75f), CircleShape),
                )
            }
        }
        // Parchment info block
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(cardBg, cardBg.copy(alpha = 0.92f))
                    )
                )
                .padding(horizontal = 7.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = card.nameEn,
                color = WingspanTokens.cardInk(),
                fontFamily = WingspanTokens.bodyFont(),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 12.5.sp,
            )
            Text(
                text = card.scientificName,
                color = WingspanTokens.cardInkMuted(),
                fontSize = 8.sp,
                fontStyle = FontStyle.Italic,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 9.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                WingspanNestGlyph(nest = card.nest, modifier = Modifier.size(13.dp))
                Text(
                    text = strings.digits(card.eggLimit),
                    color = WingspanTokens.cardInk(),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                WingspanEggToken(size = 11.dp)
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${strings.digits(card.wingspanCm)} cm",
                    color = WingspanTokens.cardInkMuted(),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
            if (showPower) {
                val powerText = strings.powerLabel(card.power)
                if (powerText.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(5.dp))
                            .background(triggerColor.copy(alpha = 0.14f))
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = powerText,
                            color = triggerColor,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 9.5.sp,
                        )
                    }
                }
            }
        }
    }
}

/** Tiny card back used for decks and opponents' hidden hands. */
@Composable
fun WingspanCardBack(
    modifier: Modifier = Modifier,
    count: Int? = null,
    strings: WingspanStrings? = null,
) {
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .shadow(4.dp, shape)
            .clip(shape)
            .border(1.2.dp, WingspanTokens.Gold, shape),
        contentAlignment = Alignment.Center,
    ) {
        AsyncDrawableImage(
            resId = R.drawable.img_wingspan_card_back,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            placeholderColor = WingspanTokens.ForestDeep,
            modifier = Modifier.fillMaxSize(),
        )
        if (count != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(WingspanArtPalette.C_D9111E19)
                    .border(0.8.dp, WingspanTokens.GoldBright.copy(alpha = 0.8f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = strings?.digits(count) ?: count.toString(),
                    color = WingspanTokens.GoldPale,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

/** Full-screen detailed bird inspection & play dialog. */
@Composable
fun WingspanBirdDetailDialog(
    card: BirdCard,
    state: WingspanMatchState,
    player: WingspanPlayer,
    strings: WingspanStrings,
    onPlay: (Habitat) -> Unit,
    onDismiss: () -> Unit,
    allowPlay: Boolean = true,
) {
    val art = wingspanBirdArtRes(card)
    val shape = RoundedCornerShape(26.dp)
    val danger = WingspanTokens.dangerText()
    val positive = WingspanTokens.positiveText()
    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        scrimColor = WingspanTokens.uiScrim,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 480.dp)
                .heightIn(max = 760.dp),
            shape = shape,
            color = WingspanTokens.cardBackground(),
            border = BorderStroke(1.5.dp, WingspanTokens.uiGoldBorder),
            shadowElevation = 18.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp),
                ) {
                    AsyncDrawableImage(
                        resId = art,
                        contentDescription = card.nameEn,
                        contentScale = ContentScale.Crop,
                        placeholderColor = WingspanTokens.ForestDeep,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to WingspanArtPalette.C_66000000,
                                    0.55f to Color.Transparent,
                                    1.0f to WingspanArtPalette.C_CC101B17,
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(48.dp)
                            .testTag("wingspan_detail_close")
                            .clip(CircleShape)
                            .background(WingspanArtPalette.C_CC12201B)
                            .border(1.dp, WingspanTokens.GoldBright, CircleShape)
                            .clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.closeLabel,
                            tint = WingspanTokens.GoldPale,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            card.habitats.forEach { WingspanHabitatBadge(habitat = it, size = 24.dp) }
                            card.expansion?.let { exp ->
                                Text(
                                    text = strings.expansion(exp),
                                    color = WingspanTokens.GoldPale,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Text(
                            text = card.nameEn,
                            color = WingspanArtPalette.C_FFFFF8E8,
                            fontFamily = WingspanTokens.displayFont(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            lineHeight = 25.sp,
                        )
                        Text(
                            text = card.scientificName,
                            color = WingspanArtPalette.C_FFE6D9C0,
                            fontSize = 12.sp,
                            fontStyle = FontStyle.Italic,
                        )
                    }
                    // VP seal
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(WingspanArtPalette.C_FFFFF2C8, WingspanTokens.GoldBright, WingspanTokens.Gold)))
                            .border(1.6.dp, WingspanArtPalette.C_FFFFF8E4, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = strings.digits(card.points),
                                color = WingspanArtPalette.C_FF382708,
                                fontWeight = FontWeight.Black,
                                fontSize = 19.sp,
                                lineHeight = 19.sp,
                            )
                            Text(
                                text = "VP",
                                color = WingspanArtPalette.C_FF382708,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.sp,
                                lineHeight = 7.sp,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    // Stats row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatTile(
                            modifier = Modifier.weight(1f),
                            label = strings.t("Nest", "آشیانه"),
                            value = strings.nest(card.nest),
                            glyph = { WingspanNestGlyph(card.nest, Modifier.size(20.dp)) },
                        )
                        StatTile(
                            modifier = Modifier.weight(1f),
                            label = strings.eggsLabel,
                            value = strings.digits(card.eggLimit),
                            glyph = { WingspanEggToken(size = 18.dp) },
                        )
                        StatTile(
                            modifier = Modifier.weight(1f),
                            label = strings.t("Wingspan", "طول بال"),
                            value = "${strings.digits(card.wingspanCm)} cm",
                            glyph = {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(WingspanTokens.BlueEgg.copy(alpha = 0.6f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("↔", color = WingspanTokens.ForestDeep, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                }
                            },
                        )
                    }

                    // Cost + bonus match
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = strings.t("Food cost", "هزینه غذا"),
                            color = WingspanTokens.cardInkMuted(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        WingspanFoodCost(cost = card.foodCost, tokenSize = 23.dp)
                        Spacer(Modifier.weight(1f))
                        val bonus = player.bonusCard
                        if (bonus != null && WingspanEngine.bonusMatches(bonus, card)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(positive.copy(alpha = 0.14f))
                                    .border(1.dp, positive.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "+${strings.digits(bonus.pointsPerMatch)} ${strings.bonusName(bonus)}",
                                    color = positive,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }

                    // Power panel
                    val accent = WingspanTokens.powerAccent(card.power.trigger)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = 0.11f))
                            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) strings.powerTrigger(card.power.trigger) else strings.powerTrigger(card.power.trigger).uppercase(),
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = if (strings.isPersian) 0.sp else 1.sp,
                        )
                        Text(
                            text = if (strings.isPersian) {
                                strings.powerEffect(card.power) + "."
                            } else {
                                strings.powerEffect(card.power).replaceFirstChar { it.uppercase() } + "."
                            },
                            color = WingspanTokens.cardInk(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 18.sp,
                        )
                    }

                    if (allowPlay) {
                    // Play options
                    Text(
                        text = strings.chooseHabitat,
                        color = WingspanTokens.cardInk(),
                        fontFamily = WingspanTokens.displayFont(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                    )
                    card.habitats.forEach { habitat ->
                        val rowCount = player.rowCount(habitat)
                        val rowFull = rowCount >= WingspanRules.MAX_BIRDS_PER_HABITAT
                        val eggCost = WingspanRules.eggCostForSlot(rowCount)
                        val eggsOk = player.totalEggs() >= eggCost
                        val foodOk = WingspanEngine.canAffordFood(player, card.foodCost, state.nectarEnabled)
                        val enabled = !rowFull && eggsOk && foodOk
                        val reason = when {
                            rowFull -> strings.rowFull
                            !eggsOk -> "${strings.notEnoughEggs}: ${strings.eggCount(eggCost)}"
                            !foodOk -> strings.notEnoughFood
                            else -> null
                        }
                        val rowShape = RoundedCornerShape(14.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wingspan_play_${habitat.name.lowercase()}")
                                .clip(rowShape)
                                .background(
                                    if (enabled) WingspanTokens.habitatColor(habitat).copy(alpha = 0.12f)
                                    else WingspanArtPalette.C_14807A70
                                )
                                .border(
                                    1.2.dp,
                                    if (enabled) WingspanTokens.habitatColor(habitat).copy(alpha = 0.65f)
                                    else WingspanArtPalette.C_55807A70,
                                    rowShape,
                                )
                                .clickable(enabled = enabled) { onPlay(habitat) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            WingspanHabitatBadge(habitat = habitat, size = 32.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${strings.habitat(habitat)} · ${strings.t("slot", "جایگاه")} ${strings.digits(rowCount + 1)}/5",
                                    color = WingspanTokens.cardInk(),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = strings.t("Egg cost", "هزینه تخم"),
                                        color = WingspanTokens.cardInkMuted(),
                                        fontSize = 10.5.sp,
                                    )
                                    WingspanEggToken(size = 13.dp)
                                    Text(
                                        text = strings.digits(eggCost),
                                        color = WingspanTokens.cardInk(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (reason != null) {
                                        Text(
                                            text = "· $reason",
                                            color = danger,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            if (enabled) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(WingspanTokens.habitatColor(habitat)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    if (!foodOkGlobal(player, card, state)) {
                        Text(
                            text = "${strings.notEnoughFood} — ${strings.t("you need", "نیاز دارید به")} " +
                                card.foodCost.entries.joinToString(" + ") { "${strings.digits(it.value)} ${strings.food(it.key)}" },
                            color = danger,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(WingspanTokens.Forest.copy(alpha = 0.10f))
                                .border(1.dp, WingspanTokens.Forest.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .testTag("wingspan_tray_reference_note")
                                .padding(12.dp),
                        ) {
                            Text(
                                text = strings.t(
                                    "Bird tray reference — inspect this bird before you draw or play.",
                                    "مرجع سینی پرندگان — پیش از کشیدن یا بازی کردن این پرنده را ببینید.",
                                ),
                                color = WingspanTokens.cardInk(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun foodOkGlobal(player: WingspanPlayer, card: BirdCard, state: WingspanMatchState): Boolean =
    WingspanEngine.canAffordFood(player, card.foodCost, state.nectarEnabled)

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    glyph: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(WingspanTokens.uiSurfaceAlt.copy(alpha = 0.7f))
            .border(1.dp, WingspanTokens.uiBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        glyph()
        Text(
            text = value,
            color = WingspanTokens.cardInk(),
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
        Text(
            text = label,
            color = WingspanTokens.cardInkMuted(),
            fontSize = 9.sp,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/** Small bonus card tile for player mats & sheets. */
@Composable
fun WingspanBonusCardTile(
    bonus: BonusCard,
    strings: WingspanStrings,
    modifier: Modifier = Modifier,
    matched: Int? = null,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(listOf(WingspanArtPalette.C_FF233F37, WingspanArtPalette.C_FF172C26)))
            .border(1.dp, WingspanTokens.GoldBright.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(WingspanTokens.GoldBright),
            contentAlignment = Alignment.Center,
        ) {
            Text("★", color = WingspanArtPalette.C_FF2E220A, fontSize = 12.sp, fontWeight = FontWeight.Black)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = strings.bonusCardLabel,
                color = WingspanTokens.GoldBright.copy(alpha = 0.85f),
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
            )
            Text(
                text = strings.bonusName(bonus),
                color = WingspanArtPalette.C_FFF6EBD6,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (matched != null) {
            Text(
                text = "+${strings.digits(matched * bonus.pointsPerMatch)}",
                color = WingspanTokens.GoldBright,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}

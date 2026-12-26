package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.core.ui.guildNavBarSafePadding
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Read-only rival survivor dossier shown when any standee is tapped on the tabletop board.
 *
 * The sheet is intentionally passive: it never selects, moves, heals, or spends anything. It
 * only surfaces the printed card, the live [DowSurvivorState], the owner, and the current
 * location so players can read a rival's board state without leaving the board.
 */
@Composable
fun DowSurvivorDetailSheet(
    state: DowGameState,
    survivorId: String?,
    strings: DowStrings,
    onDismiss: () -> Unit,
) {
    if (survivorId == null) return
    val entry = state.allSurvivors().firstOrNull { it.second.instanceId == survivorId } ?: return
    val (owner, survivor) = entry
    val def = state.survivorCard(survivor.cardId)
    val haptics = rememberBoardHaptics()
    var expandedItemId by remember(survivorId) { mutableStateOf<String?>(null) }

    val name = def?.let { if (strings.isPersian) it.nameFa else it.name } ?: survivor.cardId
    val role = def?.let { if (strings.isPersian) it.roleFa else it.role } ?: ""
    val locationName = DowBoard.nameFor(survivor.locationId, strings.isPersian)
    val standeeColor = DeadOfWinterPalette.standeeColor(owner.colorIndex)
    val woundLimit = survivor.woundLimit.coerceAtLeast(def?.woundLimit ?: 1)
    val woundsAgainstLimit = strings.ratio(survivor.wounds, woundLimit).replace("/", " / ")
    val isHelpless = !survivor.isDead && survivor.totalWounds() >= woundLimit
    val abilityEn = def?.abilityText?.takeIf { it.isNotBlank() } ?: "No special ability printed."
    val abilityFa = def?.abilityTextFa?.takeIf { it.isNotBlank() } ?: "توانایی ویژه‌ای ثبت نشده است."

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        dismissOnBackPress = true,
        dismissOnClickOutside = true,
        applySafeDrawingPadding = false,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.62f))
                .clickable {
                    haptics.cardTap()
                    onDismiss()
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .clickable(enabled = false) {}
                    .testTag("dow_survivor_detail_sheet"),
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = DeadOfWinterPalette.SnowdriftPaper,
                border = BorderStroke(2.dp, BurnishedGold),
                shadowElevation = 18.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .guildNavBarSafePadding(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        DeadOfWinterPalette.SurvivorHeaderSlate,
                                        DeadOfWinterPalette.FrostTableNight,
                                    ),
                                ),
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .size(width = 44.dp, height = 4.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(BurnishedGoldBright.copy(alpha = 0.75f)),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                DowSurvivorPortraitMedallion(
                                    cardId = survivor.cardId,
                                    displayName = name,
                                    playerColorIndex = owner.colorIndex,
                                    size = 108.dp,
                                    selected = true,
                                    influence = survivor.influenceOrDefault(),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = if (survivor.isLeader) "★ $name" else name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = DeadOfWinterPalette.SnowdriftPaper,
                                    )
                                    if (role.isNotBlank()) {
                                        Text(
                                            text = role,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = DeadOfWinterPalette.GlacierIce,
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(standeeColor)
                                                .testTag("dow_survivor_detail_owner_color"),
                                        )
                                        Text(
                                            text = owner.name,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = BurnishedGoldBright,
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = locationName,
                                            tint = DeadOfWinterPalette.GlacierIce,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = locationName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeadOfWinterPalette.GlacierIce,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        haptics.cardTap()
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("dow_survivor_detail_close"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = strings.close,
                                        tint = DeadOfWinterPalette.SnowdriftPaper,
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 30.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DetailStatTile(
                                icon = Icons.Default.Favorite,
                                label = strings.influence,
                                value = strings.digit(survivor.influenceOrDefault()),
                                accent = BurnishedGold,
                                modifier = Modifier.weight(1f),
                            )
                            DetailStatTile(
                                icon = Icons.Default.Gavel,
                                label = strings.attackValue,
                                value = strings.digit(def?.attack ?: 0),
                                accent = DeadOfWinterPalette.SymbolWeapon,
                                modifier = Modifier.weight(1f),
                            )
                            DetailStatTile(
                                icon = Icons.Default.Search,
                                label = strings.searchValue,
                                value = strings.digit(def?.search ?: 0),
                                accent = DeadOfWinterPalette.SymbolTool,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        DowSurvivorStatusSection(
                            survivor = survivor,
                            woundsAgainstLimit = woundsAgainstLimit,
                            isHelpless = isHelpless,
                            strings = strings,
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dow_survivor_detail_ability"),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = strings.ability.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                                ),
                                color = DeadOfWinterPalette.WeatheredInkMuted,
                            )
                            AbilityTextBlock(
                                text = if (strings.isPersian) abilityFa else abilityEn,
                                isRtl = strings.isPersian,
                            )
                        }

                        DowSurvivorEquippedSection(
                            survivor = survivor,
                            expandedItemId = expandedItemId,
                            onToggleItem = { itemId ->
                                haptics.cardTap()
                                expandedItemId = if (expandedItemId == itemId) null else itemId
                            },
                            strings = strings,
                        )

                        Text(
                            text = strings.t(
                                "Read-only dossier · tap outside to close",
                                "پرونده فقط‌خواندنی · برای بستن بیرون را لمس کنید",
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                        )
                    }
                }
            }
        }
    }
}

package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.ui.AsyncDrawableImage
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowLocationDef
import com.example.games.deadofwinter.model.DowLocationState
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Ground-up Outer Location tabletop tile with illustrated site banner, animated zombie/barricade
 * gate sockets, acoustic noise radar, rustling deck stack, printed scarcity strip, contextual
 * travel/active-survivor indicators, bot action spotlight callout, and animated survivor standees.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowBoardLocationTile(
    def: DowLocationDef,
    locState: DowLocationState?,
    state: DowGameState,
    viewer: DowPlayerState?,
    selectedSurvivor: DowSurvivorState?,
    isMyTurn: Boolean,
    isFocused: Boolean,
    botActionLabel: String?,
    hasFuelCard: Boolean,
    animationsEnabled: Boolean,
    strings: DowStrings,
    onTapLocation: () -> Unit,
    onSelectSurvivor: (String) -> Unit,
    onQuickMoveHere: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val occupants = state.survivorsAt(def.id)
    val zombies = locState?.zombies ?: 0
    val barricades = locState?.barricades ?: 0
    val noise = locState?.noise ?: 0
    val deckCount = locState?.itemDeck?.size ?: 0
    val bandits = locState?.bandits ?: 0
    val specialZombies = locState?.specialZombies ?: 0
    val isOverrunRisk = zombies >= def.zombieCapacity && def.zombieCapacity > 0
    val hasSelectedSurvivorHere = selectedSurvivor != null && !selectedSurvivor.isDead &&
        selectedSurvivor.locationId == def.id
    val hasRoom = occupants.size < def.survivorCapacity
    val canTravelHere = isMyTurn && selectedSurvivor != null && !selectedSurvivor.isDead &&
        !hasSelectedSurvivorHere && !selectedSurvivor.movedThisTurn && hasRoom
    val spotlightAlpha = dowBoardSpotlightAlpha(isFocused, animationsEnabled)

    val title = if (strings.isPersian) def.nameFa else def.nameEn
    val subtitle = if (strings.isPersian) def.subtitleFa else def.subtitleEn

    Surface(
        modifier = modifier
            .shadow(if (isFocused || hasSelectedSurvivorHere) 9.dp else 4.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                haptics.cardTap()
                onTapLocation()
            }
            .testTag("dow_location_card_${def.id}"),
        shape = RoundedCornerShape(16.dp),
        color = DeadOfWinterPalette.FrostTableSlate,
        border = BorderStroke(
            width = when {
                isFocused -> 2.4.dp
                hasSelectedSurvivorHere -> 2.dp
                isOverrunRisk -> 1.6.dp
                canTravelHere -> 1.3.dp
                else -> 1.1.dp
            },
            color = when {
                isFocused -> BurnishedGoldBright.copy(alpha = spotlightAlpha.coerceAtLeast(0.75f))
                hasSelectedSurvivorHere -> BurnishedGold
                isOverrunRisk -> DeadOfWinterPalette.BiohazardCrimson
                canTravelHere -> DeadOfWinterPalette.GlacierIce.copy(alpha = 0.72f)
                else -> DeadOfWinterPalette.FrostTableBorder
            },
        ),
    ) {
        Column {
            // Illustrated Header Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp),
            ) {
                AsyncDrawableImage(
                    resId = dowLocationArtworkRes(def.id),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    placeholderColor = DeadOfWinterPalette.FrostTableNight,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.30f),
                                    DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.90f),
                                ),
                            ),
                        ),
                )

                // Top-left: Special threats (Bandits / Experiments) or Bot Action tag
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!botActionLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BurnishedGoldBright,
                        ) {
                            Text(
                                text = botActionLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                ),
                                color = DeadOfWinterPalette.WeatheredInk,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    } else if (hasSelectedSurvivorHere) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ImperialJade.copy(alpha = 0.92f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = IvoryCardSurface,
                                    modifier = Modifier.size(10.dp),
                                )
                                Text(
                                    text = strings.t("Active", "فعال"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                    ),
                                    color = IvoryCardSurface,
                                )
                            }
                        }
                    }
                    if (bandits > 0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = DeadOfWinterPalette.BetrayerCrimson,
                        ) {
                            Text(
                                text = "${strings.bandit} ${strings.digit(bandits)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = DeadOfWinterPalette.SnowdriftPaper,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (specialZombies > 0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = DeadOfWinterPalette.ExilePurple,
                        ) {
                            Text(
                                text = "${strings.special} ${strings.digit(specialZombies)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = DeadOfWinterPalette.SnowdriftPaper,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                // Top-right: Animated Item Deck Stack
                DowAnimatedDeckStack(
                    deckCount = deckCount,
                    strings = strings,
                    animationsEnabled = animationsEnabled,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                )

                // Bottom-left & Bottom-right: Site Name + Survivor Capacity Stamp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = DeadOfWinterPalette.SnowdriftPaper,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = DeadOfWinterPalette.GlacierIce.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.82f),
                        border = BorderStroke(
                            width = 0.8.dp,
                            color = if (hasRoom) DeadOfWinterPalette.FrostTableBorder else DeadOfWinterPalette.BiohazardCrimson,
                        ),
                    ) {
                        Text(
                            text = strings.ratio(occupants.size, def.survivorCapacity),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = if (hasRoom) DeadOfWinterPalette.GlacierIce else DeadOfWinterPalette.BiohazardCrimson,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            // Location Body: Gate Sockets + Noise Radar + Scarcity Strip + Travel Cue + Standees
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DowAnimatedGateSockets(
                        zombies = zombies,
                        barricades = barricades,
                        capacity = def.zombieCapacity,
                        animationsEnabled = animationsEnabled,
                        slotSize = 15.dp,
                    )
                    DowAnimatedNoiseRadar(
                        noise = noise,
                        strings = strings,
                        animationsEnabled = animationsEnabled,
                    )
                }

                // Fixed Printed Scarcity Order (preserves dow_scarcity_badge_* test contract)
                DowScarcityHintBadge(
                    locationId = def.id,
                    strings = strings,
                )

                // Direct 1-tap Move CTA when the selected survivor can travel here
                if (canTravelHere && onQuickMoveHere != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                haptics.cardTap()
                                onQuickMoveHere()
                            }
                            .testTag("dow_board_travel_${def.id}"),
                        shape = RoundedCornerShape(8.dp),
                        color = DeadOfWinterPalette.GlacierIceDeep.copy(alpha = 0.30f),
                        border = BorderStroke(1.dp, DeadOfWinterPalette.GlacierIce.copy(alpha = 0.72f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                                contentDescription = strings.travelHere,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = strings.travelHere,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = DeadOfWinterPalette.SnowdriftPaper,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (hasFuelCard) {
                                Icon(
                                    imageVector = Icons.Default.LocalGasStation,
                                    contentDescription = strings.t("Fuel available", "سوخت موجود است"),
                                    tint = DeadOfWinterPalette.SymbolFuel,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                    }
                }

                // Occupant Standees
                if (occupants.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        occupants.forEach { (owner, surv) ->
                            val card = state.survivorCard(surv.cardId)
                            val sName = card?.let { if (strings.isPersian) it.nameFa else it.name } ?: surv.cardId
                            DowAnimatedBoardStandee(
                                instanceId = surv.instanceId,
                                name = sName,
                                cardId = surv.cardId,
                                locationId = def.id,
                                playerColorIndex = owner.colorIndex,
                                wounds = surv.wounds,
                                frostbite = surv.frostbite,
                                isResting = surv.isResting,
                                selected = surv.instanceId == selectedSurvivor?.instanceId,
                                isLeader = surv.isLeader,
                                isMine = owner.id == viewer?.id,
                                animationsEnabled = animationsEnabled,
                                onClick = {
                                    haptics.cardTap()
                                    onSelectSurvivor(surv.instanceId)
                                },
                            )
                        }
                    }
                } else if (!canTravelHere) {
                    Text(
                        text = strings.t("Empty — tap to inspect", "خالی — لمس برای بررسی"),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = DeadOfWinterPalette.GlacierIce.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

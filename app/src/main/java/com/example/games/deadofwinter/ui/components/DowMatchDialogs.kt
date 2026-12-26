package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.GuildEdgeToEdgeDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.AsyncDrawableImage
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.BrassOrnamentDivider
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowBiteChoice
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowColonyReport
import com.example.games.deadofwinter.model.DowCrossroadsDef
import com.example.games.deadofwinter.model.DowDiceRoll
import com.example.games.deadofwinter.model.DowExposureFace
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowPendingBite
import com.example.games.deadofwinter.model.DowPendingExile
import com.example.games.deadofwinter.model.DowPendingSearch
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Location Inspector Sheet/Dialog: opens when tapping the Colony or any Outer Location card.
 * Displays the full painterly illustration, occupants, zombie/barricade sockets, noise tokens,
 * and 1-tap Move / Search (with Noise selector) / Attack / Barricade / Clean Waste / Attract actions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowLocationInspectorDialog(
    state: DowGameState,
    locationId: String,
    viewer: DowPlayerState?,
    selectedSurvivor: DowSurvivorState?,
    isMyTurn: Boolean,
    selectedDieValue: Int?,
    strings: DowStrings,
    onSelectSurvivor: (String) -> Unit,
    onMoveHere: (String, String?) -> Unit,
    onSearchHere: (Int) -> Unit,
    onAttackZombie: () -> Unit,
    onAttackBandit: () -> Unit,
    onAttackSurvivor: (String, String) -> Unit,
    onBarricadeHere: (Int) -> Unit,
    onCleanWaste: () -> Unit,
    onAttractFromColony: () -> Unit,
    onBuildImprovement: () -> Unit,
    onContainRaxxon: () -> Unit,
    onHandOff: (String, String, String) -> Unit,
    onRequestCard: (String) -> Unit,
    onDismiss: () -> Unit,
    onInspectSurvivor: (String) -> Unit = {},
) {
    val haptics = rememberBoardHaptics()
    val isColony = locationId == DowBoard.COLONY_ID
    val isRaxxon = locationId == DowBoard.RAXXON
    val locDef = remember(locationId) { DowBoard.locationById(locationId) }
    val locState = state.locations[locationId]
    val occupants = state.survivorsAt(locationId)
    var noiseBoost by remember(locationId) { mutableIntStateOf(0) }
    var targetDoorIndex by remember(locationId) { mutableIntStateOf(-1) }
    val fuelCardIds = remember(viewer?.hand) {
        viewer?.hand.orEmpty().filter { id ->
            DowContent.itemById(id)?.playEffect == DowPlayEffect.FUEL_MOVE
        }
    }
    val fuelCardId = fuelCardIds.firstOrNull()

    val title = if (isColony) {
        strings.colony
    } else {
        locDef?.let { if (strings.isPersian) it.nameFa else it.nameEn } ?: locationId
    }
    val subtitle = if (isColony) {
        strings.sixDoorsOneStove
    } else {
        locDef?.let { if (strings.isPersian) it.subtitleFa else it.subtitleEn } ?: ""
    }
    val description = if (isColony) {
        strings.t(
            "Defend all six entrances, clear waste, feed survivors, and contribute supplies to the active Crisis.",
            "از هر شش ورودی دفاع کنید، زباله‌ها را پاک کنید، به بازماندگان غذا بدهید و در بحران مشارکت کنید.",
        )
    } else {
        locDef?.let { if (strings.isPersian) it.descriptionFa else it.descriptionEn } ?: ""
    }

    val selectedSurvivorHere = selectedSurvivor != null && !selectedSurvivor.isDead && selectedSurvivor.locationId == locationId
    // When nothing is selected the inspector still offers travel: the first living survivor acts,
    // and the button subtitle names them so the player knows who would walk.
    val actingSurvivor = selectedSurvivor?.takeIf { !it.isDead } ?: viewer?.livingSurvivors()?.firstOrNull()
    val actingSurvivorHere = actingSurvivor != null && actingSurvivor.locationId == locationId
    val occupantsHere = state.occupiedSurvivorSpaces(locationId)
    val locationCapacity = DowEngine.survivorCapacityAt(locationId)
    val destinationFull = occupantsHere >= locationCapacity
    // The inspector must never hide the move action silently: when it cannot run, it says why.
    val canMoveHere = isMyTurn && actingSurvivor != null && !actingSurvivorHere
    val canMoveNow = canMoveHere && !destinationFull && !actingSurvivor.movedThisTurn
    val moveBlockedReason = when {
        !isMyTurn -> strings.t("Not your turn.", "نوبت شما نیست.")
        actingSurvivor == null -> strings.t(
            "No living survivor is available to travel.",
            "هیچ بازمانده زنده‌ای برای حرکت نیست.",
        )
        actingSurvivorHere -> strings.t("This survivor is already here.", "این بازمانده همین‌جاست.")
        destinationFull -> strings.t(
            "That location is full ($occupantsHere/$locationCapacity survivors).",
            "این مکان پر است ($occupantsHere/$locationCapacity بازمانده).",
        )
        actingSurvivor.movedThisTurn -> strings.t(
            "This survivor already moved this turn.",
            "این بازمانده در این نوبت حرکت کرده است.",
        )
        else -> null
    }
    val actingSurvivorName = actingSurvivor?.let { survivor ->
        state.survivorCard(survivor.cardId)?.let { if (strings.isPersian) it.nameFa else it.name } ?: survivor.cardId
    }.orEmpty()
    val selectedSurvivorDef = selectedSurvivor?.let { DowContent.survivorById(it.cardId) }
    val hasSelectedDie = selectedDieValue != null
    val zombiesHere = if (isColony) state.colony.entranceZombies.sum() else (locState?.zombies ?: 0)
    val barricadesHere = if (isColony) state.colony.entranceBarricades.sum() else (locState?.barricades ?: 0)
    val banditsHere = locState?.bandits ?: 0

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.92f)
                .testTag("dow_location_inspector_$locationId"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.6.dp, BurnishedGold.copy(alpha = 0.78f)),
            shadowElevation = 12.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                // Illustrated Header Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp),
                ) {
                    AsyncDrawableImage(
                        resId = dowLocationArtworkRes(locationId),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        targetWidthDp = 560.dp,
                        targetHeightDp = 160.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.25f),
                                        DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.9f),
                                    ),
                                ),
                            ),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(48.dp)
                            .testTag("dow_location_inspector_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.close,
                            tint = IvoryCardSurface,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = IvoryCardSurface,
                            )
                            DowScarcityBadge(
                                locationId = locationId,
                                strings = strings,
                                diameter = 18.dp,
                            )
                        }
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = DeadOfWinterPalette.SnowdriftPaper,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (description.isNotBlank()) {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Telemetry pills
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DowTokenPill(
                            icon = Icons.Default.Warning,
                            labelText = strings.zombies,
                            valueText = strings.digit(zombiesHere),
                            tint = if (zombiesHere > 0) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.WeatheredInkMuted,
                            contentDescription = strings.zombies,
                        )
                        DowTokenPill(
                            icon = Icons.Default.Shield,
                            labelText = strings.barricade,
                            valueText = strings.digit(barricadesHere),
                            tint = DeadOfWinterPalette.BarricadeTimber,
                            contentDescription = strings.barricade,
                        )
                        if (!isColony && locState != null) {
                            DowTokenPill(
                                icon = Icons.Default.Layers,
                                labelText = strings.itemDeck,
                                valueText = strings.digit(locState.itemDeck.size),
                                tint = DeadOfWinterPalette.GlacierIce,
                                contentDescription = strings.itemDeck,
                            )
                            if (locState.noise > 0) {
                                DowAnimatedNoiseBadge(noise = locState.noise, strings = strings)
                            }
                            if (locState.bandits > 0) {
                                DowTokenPill(
                                    icon = Icons.Default.Warning,
                                    labelText = strings.bandit,
                                    valueText = strings.digit(locState.bandits),
                                    tint = DeadOfWinterPalette.NoiseAmber,
                                    contentDescription = strings.bandit,
                                )
                            }
                        }
                    }

                    // Entrances breakdown (tappable door selector for Colony barricade)
                    if (isColony) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (rowStart in listOf(0, 3)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    for (idx in rowStart until rowStart + 3) {
                                        val z = state.colony.entranceZombies.getOrElse(idx) { 0 }
                                        val b = state.colony.entranceBarricades.getOrElse(idx) { 0 }
                                        val doorSelected = targetDoorIndex == idx
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    haptics.cardTap()
                                                    targetDoorIndex = if (targetDoorIndex == idx) -1 else idx
                                                },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (doorSelected) BurnishedGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(
                                                width = if (doorSelected) 1.6.dp else 1.dp,
                                                color = if (doorSelected) BurnishedGold else MaterialTheme.colorScheme.outlineVariant,
                                            ),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    text = strings.doorLabel(idx),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                DowEntranceSocketRow(zombies = z, barricades = b, capacity = 3)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (locState != null && locDef != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.entrance,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            DowEntranceSocketRow(
                                zombies = locState.zombies,
                                barricades = locState.barricades,
                                capacity = locDef.zombieCapacity,
                            )
                        }
                    }

                    // Occupants
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${strings.occupants} (${strings.digit(occupants.size)})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (occupants.isEmpty()) {
                            Text(
                                text = strings.t("No survivors stationed here.", "بازمانده‌ای در این مکان نیست."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                occupants.forEach { (owner, survivor) ->
                                    val def = state.survivorCard(survivor.cardId)
                                    val name = def?.let { if (strings.isPersian) it.nameFa else it.name } ?: survivor.cardId
                                    DowSurvivorStandeeChip(
                                        name = name,
                                        cardId = survivor.cardId,
                                        playerColorIndex = owner.colorIndex,
                                        wounds = survivor.wounds,
                                        frostbite = survivor.frostbite,
                                        selected = survivor.instanceId == selectedSurvivor?.instanceId,
                                        isLeader = survivor.isLeader,
                                        onClick = {
                                            if (owner.id == viewer?.id) {
                                                onSelectSurvivor(survivor.instanceId)
                                            }
                                            onInspectSurvivor(survivor.instanceId)
                                        },
                                        modifier = Modifier.testTag("dow_inspector_survivor_${survivor.instanceId}"),
                                    )
                                }
                            }
                        }
                    }

                    // Raxxon Lab Containment Panel inside Inspector
                    if (isRaxxon && state.raxxon != null) {
                        DowRaxxonContainmentCard(
                            raxxon = state.raxxon,
                            selectedSurvivor = selectedSurvivor,
                            isMyTurn = isMyTurn,
                            selectedDieValue = selectedDieValue,
                            strings = strings,
                            onContainRaxxon = {
                                onContainRaxxon()
                                onDismiss()
                            },
                        )
                    }

                    BrassOrnamentDivider()

                    // Contextual Tactical Actions
                    // Travel stays visible whenever the acting survivor is elsewhere, even with no
                    // explicit selection; a disabled CTA always carries the blocking reason below.
                    if (isMyTurn && !actingSurvivorHere) {
                        BeveledLacquerCtaButton(
                            onClick = {
                                haptics.milestoneConfirm()
                                onMoveHere(locationId, null)
                                onDismiss()
                            },
                            enabled = canMoveNow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("dow_inspector_move_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, tint = IvoryCardSurface, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = strings.travelHere,
                                    color = IvoryCardSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (actingSurvivorName.isNotBlank()) {
                                    Text(
                                        text = strings.t("Acting survivor: ", "بازمانده فعال: ") + actingSurvivorName,
                                        color = IvoryCardSurface.copy(alpha = 0.82f),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.testTag("dow_inspector_move_actor"),
                                    )
                                }
                            }
                        }
                        if (fuelCardId != null) {
                            Button(
                                onClick = {
                                    haptics.milestoneConfirm()
                                    onMoveHere(locationId, fuelCardId)
                                    onDismiss()
                                },
                                enabled = canMoveNow,
                                colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.SymbolFuel),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("dow_inspector_fuel_move_btn"),
                            ) {
                                Icon(Icons.Default.LocalGasStation, contentDescription = null, tint = IvoryCardSurface, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = strings.t(
                                        "Burn Fuel (${strings.digit(fuelCardIds.size)}) — Move Safely (No Exposure)",
                                        "مصرف سوخت (${strings.digit(fuelCardIds.size)}) — حرکت ایمن (بدون تاس خطرات)",
                                    ),
                                    color = IvoryCardSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Text(
                            text = moveBlockedReason ?: strings.t(
                                "Moving rolls the 12-sided Exposure Die unless protected by Fuel or an ability.",
                                "حرکت باعث پرتاب تاس ۱۲وجهی خطرات می‌شود مگر اینکه سوخت یا توانایی داشته باشید.",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (moveBlockedReason != null) {
                                DeadOfWinterPalette.BiohazardCrimson
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.testTag("dow_inspector_move_reason"),
                        )
                    } else if (isMyTurn && selectedSurvivor == null) {
                        Text(
                            text = strings.t(
                                "Select one of your survivors, then open a location to move there.",
                                "یکی از بازمانده‌های خود را انتخاب کنید، سپس مکانی را برای حرکت باز کنید.",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = DeadOfWinterPalette.BiohazardCrimson,
                            modifier = Modifier.testTag("dow_inspector_no_survivor_hint"),
                        )
                    } else if (isMyTurn && selectedSurvivorHere) {
                        // Search with Noise Boost selector (outer locations only)
                        if (!isColony && locState != null && locState.itemDeck.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = strings.t(
                                            "Search this location. After the first card is revealed, you choose whether to make noise to reveal more (max 3 noise at a location).",
                                            "این مکان را جست‌وجو کنید. پس از رو شدن کارت اول، خودتان انتخاب می‌کنید که برای دیدن کارت بیشتر سر و صدا ایجاد کنید (حداکثر ۳ سر و صدا در هر مکان).",
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Button(
                                        onClick = {
                                            haptics.milestoneConfirm()
                                            onSearchHere(0)
                                            onDismiss()
                                        },
                                        enabled = hasSelectedDie && selectedSurvivorDef != null &&
                                            selectedDieValue >= selectedSurvivorDef.search,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("dow_inspector_search_btn"),
                                        colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.GlacierIceDeep),
                                    ) {
                                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = strings.searchHere,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }

                        if (!hasSelectedDie) {
                            Text(
                                text = strings.t(
                                    "Pick an Action Die in the tray below first — each die-spending action asks which die to use.",
                                    "ابتدا یک تاس اقدام در سینی پایین انتخاب کنید — هر اقدام تاسی می‌پرسد کدام تاس خرج شود.",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = BurnishedGold,
                                modifier = Modifier.testTag("dow_inspector_die_prompt"),
                            )
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (zombiesHere > 0) {
                                Button(
                                    onClick = {
                                        haptics.milestoneConfirm()
                                        onAttackZombie()
                                        onDismiss()
                                    },
                                    enabled = hasSelectedDie && selectedSurvivorDef != null &&
                                        selectedDieValue >= selectedSurvivorDef.attack,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dow_inspector_attack_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.BiohazardCrimson),
                                ) {
                                    Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.attackHere, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (banditsHere > 0) {
                                Button(
                                    onClick = {
                                        haptics.milestoneConfirm()
                                        onAttackBandit()
                                        onDismiss()
                                    },
                                    enabled = hasSelectedDie && selectedDieValue >= 4,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dow_inspector_attack_bandit_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.NoiseAmber),
                                ) {
                                    Text(strings.attackBandit, fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.milestoneConfirm()
                                    onBarricadeHere(if (isColony) targetDoorIndex else -1)
                                    onDismiss()
                                },
                                enabled = hasSelectedDie,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dow_inspector_barricade_btn"),
                            ) {
                                Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (isColony && targetDoorIndex in 0..5) {
                                        strings.barricadeDoorLabel(targetDoorIndex)
                                    } else {
                                        strings.barricade
                                    },
                                )
                            }
                            if (isColony && state.colony.waste.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.milestoneConfirm()
                                        onCleanWaste()
                                        onDismiss()
                                    },
                                    enabled = hasSelectedDie,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dow_inspector_waste_btn"),
                                ) {
                                    Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.cleanWaste)
                                }
                            }
                            if (isColony && state.settings.hasModule(DowModule.IMPROVEMENTS) && state.colony.improvements.any { !it.completed }) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.milestoneConfirm()
                                        onBuildImprovement()
                                        onDismiss()
                                    },
                                    enabled = selectedDieValue != null && selectedDieValue >= 3,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dow_inspector_build_imp_btn"),
                                ) {
                                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.buildImprovement)
                                }
                            }
                            if (!isColony && state.colony.entranceZombies.sum() > 0) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.milestoneConfirm()
                                        onAttractFromColony()
                                        onDismiss()
                                    },
                                    enabled = hasSelectedDie,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.attract)
                                }
                            }
                        }

                        // Hand off equipped gear to ANY survivor at this location, including
                        // another player's survivor; the receiver still carries it equipped.
                        val teammatesHere = state.survivorsAt(locationId)
                            .filter { (_, mate) -> mate.instanceId != selectedSurvivor.instanceId }
                        if (selectedSurvivor.equippedItemIds.isNotEmpty() && teammatesHere.isNotEmpty()) {
                            BrassOrnamentDivider()
                            Text(
                                text = strings.t("HAND OFF EQUIPPED GEAR", "تحویل تجهیزات به بازمانده‌های این مکان"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                selectedSurvivor.equippedItemIds.forEach { eqId ->
                                    val eqName = DowContent.itemById(eqId)?.let { if (strings.isPersian) it.nameFa else it.name } ?: eqId
                                    teammatesHere.forEach { (owner, mate) ->
                                        val mateName = state.survivorCard(mate.cardId)?.let { if (strings.isPersian) it.nameFa else it.name } ?: mate.cardId
                                        val ownerSuffix = if (owner.id == viewer?.id) "" else " · ${owner.name}"
                                        OutlinedButton(
                                            onClick = {
                                                haptics.milestoneConfirm()
                                                onHandOff(selectedSurvivor.instanceId, mate.instanceId, eqId)
                                                onDismiss()
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .testTag("dow_handoff_${eqId}_${mate.instanceId}"),
                                        ) {
                                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("$eqName → ${mateName.substringBefore(" ")}$ownerSuffix", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        // Formal Request action: ask a player with a survivor here for one card.
                        val requestTargets = state.players.filter { player ->
                            player.id != viewer?.id &&
                                !player.isEliminated &&
                                player.livingSurvivors().any { it.locationId == locationId } &&
                                (
                                    player.hand.isNotEmpty() ||
                                        player.livingSurvivors().any { it.equippedItemIds.isNotEmpty() }
                                    )
                        }
                        val pendingRequest = state.pendingCardRequest
                        if (isMyTurn && viewer != null && !viewer.requestedThisTurn &&
                            pendingRequest == null && requestTargets.isNotEmpty()
                        ) {
                            BrassOrnamentDivider()
                            Text(
                                text = strings.t("REQUEST A CARD", "درخواست کارت"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                requestTargets.forEach { target ->
                                    OutlinedButton(
                                        onClick = {
                                            haptics.milestoneConfirm()
                                            onRequestCard(target.id)
                                            onDismiss()
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .testTag("dow_request_card_${target.id}"),
                                    ) {
                                        Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = strings.t("Ask ${target.name}", "درخواست از ${target.name}"),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        } else if (pendingRequest != null && pendingRequest.requesterId == viewer?.id) {
                            val targetName = state.playerById(pendingRequest.targetPlayerId)?.name.orEmpty()
                            Text(
                                text = strings.t(
                                    "Waiting for $targetName to answer your card request.",
                                    "در انتظار پاسخ $targetName به درخواست کارت شما.",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = DeadOfWinterPalette.WeatheredInkMuted,
                                modifier = Modifier.testTag("dow_request_pending_notice"),
                            )
                        }

                        // Betrayal / PvP Attack Rival Survivor sharing this location
                        val rivalOccupants = occupants.filter { (owner, surv) ->
                            owner.id != viewer?.id && !surv.isDead
                        }
                        if (rivalOccupants.isNotEmpty() && !state.isCoop() && !state.settings.isPrisonersDilemma()) {
                            BrassOrnamentDivider()
                            Text(
                                text = strings.t("RIVAL SURVIVORS HERE (PVP ATTACK)", "بازماندگان رقیب در اینجا (حمله)"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = DeadOfWinterPalette.BiohazardCrimson,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                rivalOccupants.forEach { (rivalOwner, rivalSurv) ->
                                    val rName = state.survivorCard(rivalSurv.cardId)?.let { if (strings.isPersian) it.nameFa else it.name } ?: rivalSurv.cardId
                                    OutlinedButton(
                                        onClick = {
                                            haptics.milestoneConfirm()
                                            onAttackSurvivor(rivalOwner.id, rivalSurv.instanceId)
                                            onDismiss()
                                        },
                                        border = BorderStroke(1.dp, DeadOfWinterPalette.BiohazardCrimson),
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .testTag("dow_attack_survivor_${rivalSurv.instanceId}"),
                                    ) {
                                        Icon(Icons.Default.Gavel, contentDescription = null, tint = DeadOfWinterPalette.BiohazardCrimson, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${strings.attack} ${rName.substringBefore(" ")}",
                                            color = DeadOfWinterPalette.BiohazardCrimson,
                                        )
                                    }
                                }
                            }
                        }
                    } else if (!isMyTurn) {
                        Text(
                            text = strings.t("Wait for your turn to take actions here.", "برای انجام اقدام اینجا منتظر نوبت خود بمانید."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Authentic distressed-parchment Crossroads Event Card dialog.
 */
@Composable
fun DowCrossroadsDialog(
    card: DowCrossroadsDef,
    strings: DowStrings,
    onChooseOption: (Int) -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val title = if (strings.isPersian) card.titleFa else card.titleEn
    val trigger = if (strings.isPersian) card.triggerFa else card.triggerEn
    val narrative = if (strings.isPersian) card.narrativeFa else card.narrativeEn

    GuildEdgeToEdgeDialog(
        onDismissRequest = {},
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 620.dp)
                .testTag("dow_crossroads_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = DeadOfWinterPalette.SnowdriftPaper,
            border = BorderStroke(2.2.dp, DeadOfWinterPalette.BiohazardCrimson),
            shadowElevation = 14.dp,
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DeadOfWinterPalette.BiohazardCrimson)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = strings.crossroads,
                        tint = BurnishedGold,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.crossroads.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = BurnishedGold,
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.SnowdriftPaper,
                        )
                    }
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DeadOfWinterPalette.SnowdriftPaperEdge,
                        border = BorderStroke(1.dp, DeadOfWinterPalette.SnowdriftPaperEdge),
                    ) {
                        Text(
                            text = trigger,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }

                    Text(
                        text = narrative,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DeadOfWinterPalette.WeatheredInk,
                    )

                    BrassOrnamentDivider()

                    card.options.forEachIndexed { index, option ->
                        val label = if (strings.isPersian) option.labelFa else option.labelEn
                        val result = if (strings.isPersian) option.resultFa else option.resultEn
                        Surface(
                            onClick = {
                                haptics.milestoneConfirm()
                                onChooseOption(index)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dow_crossroads_option_$index"),
                            shape = RoundedCornerShape(14.dp),
                            color = DeadOfWinterPalette.SnowdriftPaperEdge,
                            border = BorderStroke(1.5.dp, BurnishedGold),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${strings.digit(index + 1)}. $label",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = DeadOfWinterPalette.BiohazardCrimson,
                                )
                                Text(
                                    text = result,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DeadOfWinterPalette.WeatheredInk,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Search Card Selection Dialog: displays the physical Item Cards drawn from the location deck.
 */
@Composable
fun DowSearchDialog(
    pendingSearch: DowPendingSearch,
    state: DowGameState,
    strings: DowStrings,
    onKeepCard: (Int) -> Unit,
    onMakeNoise: () -> Unit = {},
) {
    val haptics = rememberBoardHaptics()
    val locDef = DowBoard.locationById(pendingSearch.locationId)
    val locName = locDef?.let { if (strings.isPersian) it.nameFa else it.nameEn } ?: pendingSearch.locationId
    val locationState = state.locations[pendingSearch.locationId]
    val emptyNoiseSpaces = ((3 - (locationState?.noise ?: 0)).coerceAtLeast(0))
    val canMakeNoise = emptyNoiseSpaces > 0 && (locationState?.itemDeck?.isNotEmpty() == true)
    val crisis = state.currentCrisis()
    val abilitySurvivor = pendingSearch.abilitySurvivorId?.let { id ->
        state.allSurvivors().firstOrNull { it.second.instanceId == id }?.second
    }
    val abilityDef = abilitySurvivor?.let { DowContent.survivorById(it.cardId) }
    val abilityName = abilityDef?.let { if (strings.isPersian) it.nameFa else it.name } ?: "Ability"

    GuildEdgeToEdgeDialog(
        onDismissRequest = {},
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth(0.94f)
                .testTag("dow_search_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.6.dp, BurnishedGold),
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(24.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$locName · ${strings.search}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.t(
                                "Keep 1 card, or make noise to reveal another. Remaining cards return to the bottom of the deck.",
                                "۱ کارت را نگه دارید یا با ایجاد سر و صدا کارت دیگری رو کنید. بقیه به پایین دسته بازمی‌گردند.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (pendingSearch.abilityExtraCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BurnishedGold.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, BurnishedGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dow_search_ability_extra"),
                    ) {
                        Text(
                            text = strings.t(
                                "$abilityName's ability revealed ${pendingSearch.abilityExtraCount} extra card${if (pendingSearch.abilityExtraCount > 1) "s" else ""}. All ${pendingSearch.drawnItemIds.size} cards are shown below — keep any one.",
                                "توانایی $abilityName تعداد ${strings.digit(pendingSearch.abilityExtraCount)} کارت اضافه را رو کرد. هر ${strings.digit(pendingSearch.drawnItemIds.size)} کارت زیر دیده می‌شوند — یکی را نگه دارید.",
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = BurnishedGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                }

                // Noise Die Risk Callout
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (pendingSearch.noiseAdded > 0) {
                        DeadOfWinterPalette.NoiseAmber.copy(alpha = 0.18f)
                    } else {
                        DeadOfWinterPalette.MoraleSafeJade.copy(alpha = 0.14f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (pendingSearch.noiseAdded > 0) DeadOfWinterPalette.NoiseAmber else DeadOfWinterPalette.MoraleSafeJade,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (pendingSearch.noiseAdded > 0) {
                            strings.t(
                                "Noise Die rolls on keep (+${pendingSearch.noiseAdded} Noise): 1–3 lures a zombie to $locName.",
                                "تاس سر و صدا هنگام انتخاب می‌چرخد (${strings.digit(pendingSearch.noiseAdded)}+ صدا): عدد ۱ تا ۳ یک زامبی به $locName جذب می‌کند.",
                            )
                        } else {
                            strings.t(
                                "Noise Die rolls on keep (Quiet Search): only a roll of 1 stirs a zombie at $locName.",
                                "تاس سر و صدا هنگام انتخاب می‌چرخد (جستجوی آرام): فقط عدد ۱ زامبی جذب می‌کند.",
                            )
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DeadOfWinterPalette.NoiseAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, DeadOfWinterPalette.NoiseAmber.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.t(
                                    "Noise at $locName: ${(locationState?.noise ?: 0)}/3",
                                    "سر و صدا در $locName: ${strings.digit(locationState?.noise ?: 0)}/۳",
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = DeadOfWinterPalette.WeatheredInk,
                            )
                            Text(
                                text = if (emptyNoiseSpaces > 0) {
                                    strings.t(
                                        "Make 1 noise to draw 1 more card. You may do this while empty noise spaces remain.",
                                        "۱ سر و صدا ایجاد کنید تا ۱ کارت دیگر بکشید. تا وقتی جای خالی سر و صدا هست می‌توانید ادامه دهید.",
                                    )
                                } else {
                                    strings.t(
                                        "No empty noise spaces remain at this location.",
                                        "جای خالی سر و صدا در این مکان باقی نمانده است.",
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = DeadOfWinterPalette.WeatheredInk,
                            )
                        }
                        Button(
                            onClick = {
                                haptics.cardTap()
                                onMakeNoise()
                            },
                            enabled = canMakeNoise,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeadOfWinterPalette.NoiseAmber,
                                contentColor = DeadOfWinterPalette.WeatheredInk,
                            ),
                            modifier = Modifier.testTag("dow_search_make_noise"),
                        ) {
                            Text(strings.t("Make Noise +1 Card", "سر و صدا و ۱ کارت"), maxLines = 1)
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(pendingSearch.drawnItemIds) { idx, itemId ->
                        val item = DowContent.itemById(itemId)
                        if (item != null) {
                            val matchesCrisis = crisis != null && item.symbols.any { it in crisis.preventSymbols }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                DowPhysicalItemCard(
                                    item = item,
                                    selected = false,
                                    matchesCrisis = matchesCrisis,
                                    strings = strings,
                                    onClick = {
                                        haptics.milestoneConfirm()
                                        onKeepCard(idx)
                                    },
                                )
                                Button(
                                    onClick = {
                                        haptics.milestoneConfirm()
                                        onKeepCard(idx)
                                    },
                                    modifier = Modifier
                                        .width(156.dp)
                                        .heightIn(min = 48.dp)
                                        .testTag("dow_search_keep_$idx"),
                                    colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                                ) {
                                    Text(strings.keep, fontWeight = FontWeight.Bold)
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
 * Colony Council Exile Vote Dialog.
 */
@Composable
fun DowExileVoteDialog(
    pendingExile: DowPendingExile,
    state: DowGameState,
    strings: DowStrings,
    onCastVote: (Boolean) -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val target = state.playerById(pendingExile.targetPlayerId)
    val initiator = state.playerById(pendingExile.initiatorId)
    val yesCount = pendingExile.votes.values.count { it }
    val noCount = pendingExile.votes.values.count { !it }

    GuildEdgeToEdgeDialog(
        onDismissRequest = {},
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("dow_exile_vote_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, DeadOfWinterPalette.BiohazardCrimson),
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Default.Gavel, contentDescription = null, tint = DeadOfWinterPalette.BiohazardCrimson, modifier = Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.voteToExile,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.t(
                                "${initiator?.name ?: "Colony"} accuses ${target?.name ?: "a player"} of betraying the Colony.",
                                "${initiator?.name ?: "کلنی"}، ${target?.name ?: "یک بازیکن"} را به خیانت متهم کرده است.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Text(
                    text = strings.t(
                        "Current tally: ${strings.digit(yesCount)} Exile · ${strings.digit(noCount)} Stay",
                        "آرا تاکنون: ${strings.digit(yesCount)} تبعید · ${strings.digit(noCount)} ماندن",
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = BurnishedGold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            haptics.milestoneConfirm()
                            onCastVote(false)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dow_exile_vote_no"),
                    ) {
                        Text(strings.t("Vote Stay", "رأی به ماندن"))
                    }
                    Button(
                        onClick = {
                            haptics.milestoneConfirm()
                            onCastVote(true)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dow_exile_vote_yes"),
                        colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.BiohazardCrimson),
                    ) {
                        Text(strings.t("Vote Exile", "رأی به تبعید"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Urgent Exposure Bite Spread choice dialog (Kill to stop the chain vs Roll Exposure).
 */
@Composable
fun DowBiteSpreadDialog(
    pendingBite: DowPendingBite,
    state: DowGameState,
    strings: DowStrings,
    onChoose: (DowBiteChoice) -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val targetPlayer = state.playerById(pendingBite.targetPlayerId)
    val targetSurvivor = targetPlayer?.survivorById(pendingBite.targetSurvivorId)
    val targetDef = targetSurvivor?.let { state.survivorCard(it.cardId) }
    val survivorName = targetDef?.let { if (strings.isPersian) it.nameFa else it.name } ?: strings.survivors
    val sourceSurvivor = state.allSurvivors().firstOrNull { it.second.instanceId == pendingBite.sourceSurvivorId }?.second
    val sourceDef = sourceSurvivor?.let { state.survivorCard(it.cardId) }
    val sourceName = sourceDef?.let { if (strings.isPersian) it.nameFa else it.name } ?: strings.survivors
    val locationName = DowBoard.nameFor(pendingBite.locationId, strings.isPersian)
    val otherSurvivorsAtLocation = state.survivorsAt(pendingBite.locationId)
        .filter { it.second.instanceId != pendingBite.targetSurvivorId }

    GuildEdgeToEdgeDialog(
        onDismissRequest = {},
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth(0.92f)
                .testTag("dow_bite_spread_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, DeadOfWinterPalette.BetrayerCrimson),
            shadowElevation = 14.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Default.LocalHospital, contentDescription = null, tint = DeadOfWinterPalette.BetrayerCrimson, modifier = Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.bittenTheyDontComeBack,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.BetrayerCrimson,
                        )
                        Text(
                            text = strings.t(
                                "Chain step ${strings.digit(pendingBite.depth)} · $locationName",
                                "مرحله زنجیره ${strings.digit(pendingBite.depth)} · $locationName",
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.GlacierIce,
                        )
                    }
                }

                Text(
                    text = strings.t(
                        "$sourceName died bitten at $locationName. Per the bite spread rule, the bite passes to $survivorName — the lowest-influence survivor still at that location.",
                        "$sourceName در $locationName بر اثر گازگرفتگی مرد. طبق قانون گسترش گازگرفتگی، نوبت به $survivorName می‌رسد — کم‌نفوذترین بازمانده باقی‌مانده در آن مکان.",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.65f)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = strings.t(
                                "Your choice as $survivorName's controller:",
                                "انتخاب شما به عنوان کنترل‌کننده $survivorName:",
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.t(
                                "• Kill $survivorName now — the bite chain stops immediately (no roll).\n• Roll the Exposure Die — a BLANK saves $survivorName and stops the chain; ANY other face kills $survivorName and the bite spreads to the next-lowest-influence survivor at $locationName.",
                                "• همین حالا $survivorName را بکشید — زنجیره بلافاصله متوقف می‌شود (بدون تاس).\n• تاس خطر بیندازید — نتیجه خالی $survivorName را نجات می‌دهد و زنجیره را متوقف می‌کند؛ هر نتیجه دیگر $survivorName را می‌کشد و گازگرفتگی به کم‌نفوذترین بازمانده بعدی در $locationName سرایت می‌کند.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                if (otherSurvivorsAtLocation.isNotEmpty()) {
                    val names = otherSurvivorsAtLocation.mapNotNull { (player, surv) ->
                        val def = state.survivorCard(surv.cardId)
                        def?.let {
                            val n = if (strings.isPersian) it.nameFa else it.name
                            "$n (${player.name})"
                        }
                    }.joinToString(" · ")
                    Text(
                        text = strings.t(
                            "Still at $locationName: $names",
                            "بازمانده‌های حاضر در $locationName: $names",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = DeadOfWinterPalette.GlacierIce,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            haptics.milestoneConfirm()
                            onChoose(DowBiteChoice.KILL)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dow_bite_kill_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.BiohazardCrimson),
                    ) {
                        Text(strings.t("Kill $survivorName (Stop)", "کشتن $survivorName (توقف)"), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            haptics.milestoneConfirm()
                            onChoose(DowBiteChoice.ROLL)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dow_bite_roll_btn"),
                    ) {
                        Text(strings.t("Roll Exposure Die", "پرتاب تاس خطر"))
                    }
                }
            }
        }
    }
}

/** Public status pill shown to every viewer while a bite chain is waiting on a controller. */
@Composable
fun DowBiteSpreadNotice(
    pendingBite: DowPendingBite,
    state: DowGameState,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    val targetSurvivor = state.playerById(pendingBite.targetPlayerId)?.survivorById(pendingBite.targetSurvivorId)
    val targetDef = targetSurvivor?.let { state.survivorCard(it.cardId) }
    val targetName = targetDef?.let { if (strings.isPersian) it.nameFa else it.name } ?: strings.survivors
    val controller = state.playerById(pendingBite.waitingForPlayerId ?: pendingBite.targetPlayerId)?.name ?: ""
    val locationName = DowBoard.nameFor(pendingBite.locationId, strings.isPersian)
    val sourceName = state.allSurvivors()
        .firstOrNull { it.second.instanceId == pendingBite.sourceSurvivorId }
        ?.second
        ?.let { state.survivorCard(it.cardId) }
        ?.let { if (strings.isPersian) it.nameFa else it.name }
    Surface(
        modifier = modifier
            .widthIn(max = 300.dp)
            .shadow(8.dp, RoundedCornerShape(13.dp))
            .testTag("dow_bite_spread_notice"),
        shape = RoundedCornerShape(13.dp),
        color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.96f),
        border = BorderStroke(1.4.dp, DeadOfWinterPalette.BiohazardCrimson),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = Icons.Default.LocalHospital,
                contentDescription = null,
                tint = DeadOfWinterPalette.BiohazardCrimson,
                modifier = Modifier.size(17.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.t(
                        "BITE SPREADING · $locationName",
                        "گسترش گازگرفتگی · $locationName",
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp),
                    color = DeadOfWinterPalette.BiohazardCrimson,
                    maxLines = 1,
                )
                Text(
                    text = strings.t(
                        "${sourceName ?: "A survivor"} died bitten. The bite passed to $targetName (lowest influence); $controller is choosing Kill or Roll Exposure.",
                        "${sourceName ?: "یک بازمانده"} بر اثر گازگرفتگی مرد. گازگرفتگی به $targetName (کم‌ترین نفوذ) منتقل شد؛ $controller در حال انتخاب کشتن یا پرتاب تاس است.",
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Step-by-step Colony Phase Ledger Report Dialog.
 */
@Composable
fun DowColonyPhaseReportDialog(
    report: DowColonyReport,
    strings: DowStrings,
    onDismiss: () -> Unit,
) {
    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("dow_colony_report_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.8.dp, BurnishedGold),
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = strings.colonyPhase,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )

                ColonyReportRow(
                    label = strings.t("1. Pay Food", "۱. پرداخت غذا"),
                    value = if (report.starved) {
                        val lost = report.starvationMoraleLost.coerceAtLeast(1)
                        strings.t(
                            "Starvation! (-${strings.digit(lost)} Morale)",
                            "گرسنگی! (${strings.digit(lost)}- روحیه)",
                        )
                    } else {
                        strings.t("Paid ${strings.digit(report.foodPaid)} Food", "${strings.digit(report.foodPaid)} غذا پرداخت شد")
                    },
                    alert = report.starved,
                )
                ColonyReportRow(
                    label = strings.t("2. Check Waste", "۲. بررسی زباله"),
                    value = if (report.wasteMoraleLost > 0) {
                        strings.t("-${strings.digit(report.wasteMoraleLost)} Morale", "${strings.digit(report.wasteMoraleLost)}- روحیه")
                    } else {
                        strings.t("Contained (${strings.digit(report.wasteCount)})", "مهار شده (${strings.digit(report.wasteCount)})")
                    },
                    alert = report.wasteMoraleLost > 0,
                )
                ColonyReportRow(
                    label = strings.t("3. Resolve Crisis", "۳. حل بحران"),
                    value = if (report.crisisPrevented) {
                        strings.t("Prevented (${strings.digit(report.crisisPoints)} pts)", "مهار شد (${strings.digit(report.crisisPoints)} امتیاز)")
                    } else {
                        strings.t("Failed (${strings.signed(report.crisisMoraleDelta)} Morale)", "شکست (${strings.signed(report.crisisMoraleDelta)} روحیه)")
                    },
                    alert = !report.crisisPrevented,
                )
                ColonyReportRow(
                    label = strings.t("4. Add Zombies", "۴. ورود زامبی‌ها"),
                    value = strings.t(
                        "+${strings.digit(report.zombiesAdded)} Zombies · ${strings.digit(report.survivorsLost)} Lost",
                        "+${strings.digit(report.zombiesAdded)} زامبی · ${strings.digit(report.survivorsLost)} تلفات",
                    ),
                    alert = report.survivorsLost > 0,
                )
                if (report.roundAdvanced) {
                    ColonyReportRow(
                        label = strings.t("5. Next Round", "۵. دور بعدی"),
                        value = strings.t(
                            "Round ${strings.digit(report.nextRound)}/${strings.digit(report.maxRounds)}" +
                                if (report.nextFirstPlayerName.isNotBlank()) " · ${report.nextFirstPlayerName}" else "",
                            "دور ${strings.digit(report.nextRound)}/${strings.digit(report.maxRounds)}" +
                                if (report.nextFirstPlayerName.isNotBlank()) " · ${report.nextFirstPlayerName}" else "",
                        ),
                        alert = false,
                    )
                }

                if (report.summary.isNotBlank()) {
                    Text(
                        text = report.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(4.dp))
                BeveledLacquerCtaButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dow_colony_report_continue"),
                ) {
                    Text(strings.confirm, color = IvoryCardSurface, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ColonyReportRow(
    label: String,
    value: String,
    alert: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(
            width = 1.dp,
            color = if (alert) DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (alert) DeadOfWinterPalette.BiohazardCrimson else ImperialJade,
            )
        }
    }
}

/**
 * GuildHall Pass-and-Play Privacy Handover Curtain hiding hands and secret objectives.
 */
@Composable
fun DowPrivacyCurtainDialog(
    player: DowPlayerState,
    strings: DowStrings,
    onReveal: () -> Unit,
) {
    GuildEdgeToEdgeDialog(
        onDismissRequest = {},
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(0.9f)
                .testTag("dow_privacy_curtain"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, BurnishedGold),
            shadowElevation = 14.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PixelAvatarMedallion(
                    avatarId = player.avatarId,
                    ringColor = DeadOfWinterPalette.standeeColor(player.colorIndex),
                    size = 68.dp,
                    isActive = true,
                    isBot = false,
                )
                Text(
                    text = strings.passDevice,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = BurnishedGold,
                )
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = strings.t(
                        "Secret objectives and item hands are hidden while passing the device.",
                        "اهداف پنهان و کارت‌های دست هنگام جابه‌جایی دستگاه مخفی هستند.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                BeveledLacquerCtaButton(
                    onClick = onReveal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("dow_privacy_reveal_btn"),
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, tint = IvoryCardSurface, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.reveal,
                        color = IvoryCardSurface,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/**
 * Compact floating Exposure d12 & Action Die roll feedback toast pill.
 */
@Composable
fun DowExposureRollStrip(
    rolls: List<DowDiceRoll>,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
) {
    if (rolls.isEmpty()) return
    val latest = rolls.last()
    val parsedFace = latest.face?.let { raw ->
        DowExposureFace.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
    val tint = parsedFace?.let(::dowExposureColor) ?: DeadOfWinterPalette.GlacierIce
    val labelText = parsedFace?.let { dowExposureLabel(it, strings) }
        ?: latest.values.joinToString(", ") { strings.digit(it) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .let { if (onDismiss != null) it.clickable(onClick = onDismiss) else it }
            .testTag("dow_exposure_roll_strip"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.3.dp, tint),
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(tint.copy(alpha = 0.14f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Default.Groups, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(
                text = "${latest.label}: $labelText",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onDismiss != null) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = strings.close,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

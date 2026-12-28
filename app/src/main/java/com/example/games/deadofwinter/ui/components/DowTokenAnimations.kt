package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.AsyncDrawableImage
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.isAbilitySpent
import com.example.games.deadofwinter.model.DowSurvivorDef
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class DowPhysicalTokenKind { FOOD, FUEL, NOISE }

/**
 * Physical board-game token tray for Food, Fuel, and Noise supplies.
 * Plays a crisp spring "clinking" drop-in + gentle tilt settle animation whenever tokens are added,
 * and a quick lift-and-shrink removal animation with a transient +/- delta stamp when counts change.
 */
@Composable
fun DowClinkingTokenTray(
    kind: DowPhysicalTokenKind,
    count: Int,
    title: String,
    subtitle: String,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    accentOverride: Color? = null,
    actionLabel: String? = null,
    actionEnabled: Boolean = false,
    actionTestTag: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val haptics = rememberBoardHaptics()
    val icon: ImageVector = when (kind) {
        DowPhysicalTokenKind.FOOD -> Icons.Default.Restaurant
        DowPhysicalTokenKind.FUEL -> Icons.Default.LocalGasStation
        DowPhysicalTokenKind.NOISE -> Icons.AutoMirrored.Filled.VolumeUp
    }
    val accent: Color = accentOverride ?: when (kind) {
        DowPhysicalTokenKind.FOOD -> DeadOfWinterPalette.SymbolFood
        DowPhysicalTokenKind.FUEL -> DeadOfWinterPalette.SymbolFuel
        DowPhysicalTokenKind.NOISE -> DeadOfWinterPalette.NoiseAmber
    }
    val tokenArtRes: Int = when (kind) {
        DowPhysicalTokenKind.FOOD -> R.drawable.img_dow_token_food
        DowPhysicalTokenKind.FUEL -> R.drawable.img_dow_token_fuel
        DowPhysicalTokenKind.NOISE -> R.drawable.img_dow_token_noise
    }

    var previousCount by remember { mutableIntStateOf(count) }
    var lastDelta by remember { mutableIntStateOf(0) }
    var showDeltaPill by remember { mutableStateOf(false) }

    val clinkScale = remember { Animatable(1f) }
    val clinkTilt = remember { Animatable(0f) }
    val clinkOffsetY = remember { Animatable(0f) }
    val clinkShimmer = remember { Animatable(0f) }

    LaunchedEffect(count) {
        val delta = count - previousCount
        if (delta != 0) {
            lastDelta = delta
            showDeltaPill = true
            previousCount = count
            haptics.cardTap()

            if (delta > 0) {
                // Physical piece dropping onto the board with a brisk wooden/cardboard clink
                clinkOffsetY.snapTo(-10f)
                clinkScale.snapTo(1.16f)
                clinkTilt.snapTo(if (count % 2 == 0) 5.5f else -5.5f)
                clinkShimmer.snapTo(1f)
                launch {
                    clinkOffsetY.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.42f, stiffness = 560f),
                    )
                }
                launch {
                    clinkScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.45f, stiffness = 520f),
                    )
                }
                launch {
                    clinkTilt.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.38f, stiffness = 460f),
                    )
                }
                launch {
                    clinkShimmer.animateTo(0f, animationSpec = tween(420, easing = FastOutSlowInEasing))
                }
            } else {
                // Piece lifted away from the pile
                clinkOffsetY.snapTo(4f)
                clinkScale.snapTo(0.88f)
                clinkTilt.snapTo(-3.5f)
                clinkShimmer.snapTo(0.65f)
                launch {
                    clinkOffsetY.animateTo(0f, animationSpec = spring(dampingRatio = 0.58f, stiffness = 480f))
                }
                launch {
                    clinkScale.animateTo(1f, animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f))
                }
                launch {
                    clinkTilt.animateTo(0f, animationSpec = spring(dampingRatio = 0.55f, stiffness = 440f))
                }
                launch {
                    clinkShimmer.animateTo(0f, animationSpec = tween(320, easing = FastOutSlowInEasing))
                }
            }
            delay(1300L)
            showDeltaPill = false
        }
    }

    val borderColor = if (clinkShimmer.value > 0.05f) {
        BurnishedGoldBright.copy(alpha = (0.55f + 0.45f * clinkShimmer.value).coerceIn(0f, 1f))
    } else {
        accent.copy(alpha = 0.58f)
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = clinkScale.value
                scaleY = clinkScale.value
                rotationZ = clinkTilt.value
                translationY = clinkOffsetY.value
            },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (clinkShimmer.value > 0.1f) 1.8.dp else 1.2.dp,
            color = borderColor,
        ),
        shadowElevation = if (clinkShimmer.value > 0.1f) 6.dp else 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AsyncDrawableImage(
                    resId = tokenArtRes,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    targetWidthDp = 34.dp,
                    targetHeightDp = 34.dp,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(1.2.dp, accent.copy(alpha = 0.7f), CircleShape),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.4.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        AnimatedVisibility(
                            visible = showDeltaPill && lastDelta != 0,
                            enter = fadeIn(tween(150)) + scaleIn(spring(dampingRatio = 0.5f, stiffness = 520f)),
                            exit = fadeOut(tween(240)) + scaleOut(tween(200)),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (lastDelta > 0) ImperialJade else DeadOfWinterPalette.BiohazardCrimson,
                            ) {
                                Text(
                                    text = strings.signed(lastDelta),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                    ),
                                    color = IvoryCardSurface,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = strings.digit(count),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Visual stack of individual physical cardboard tokens (up to 6 visible tokens + overflow)
            DowAnimatedTokenDiscRow(
                count = count,
                icon = icon,
                accent = accent,
                strings = strings,
                artRes = tokenArtRes,
            )

            if (actionLabel != null && onActionClick != null) {
                Button(
                    onClick = {
                        haptics.milestoneConfirm()
                        onActionClick()
                    },
                    enabled = actionEnabled,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 36.dp)
                        .let { m -> if (actionTestTag != null) m.testTag(actionTestTag) else m },
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Individual animated token discs that pop in with a staggered clink bounce and shrink away cleanly
 * when tokens are spent or cleared.
 */
@Composable
fun DowAnimatedTokenDiscRow(
    count: Int,
    icon: ImageVector,
    accent: Color,
    strings: DowStrings,
    maxVisible: Int = 6,
    modifier: Modifier = Modifier,
    artRes: Int? = null,
) {
    val visibleCount = count.coerceIn(0, maxVisible)
    val overflow = (count - maxVisible).coerceAtLeast(0)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (count <= 0) {
            Text(
                text = strings.t("Empty", "خالی"),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        } else {
            for (slot in 0 until maxVisible) {
                val present = slot < visibleCount
                AnimatedVisibility(
                    visible = present,
                    enter = scaleIn(
                        initialScale = 0.35f,
                        animationSpec = spring(
                            dampingRatio = 0.44f,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    ) + fadeIn(tween(150)),
                    exit = scaleOut(
                        targetScale = 0.25f,
                        animationSpec = tween(180),
                    ) + fadeOut(tween(160)),
                ) {
                    DowSinglePhysicalTokenDisc(
                        icon = icon,
                        accent = accent,
                        tiltDeg = if (slot % 2 == 0) -3f else 3f,
                        artRes = artRes,
                    )
                }
            }
            if (overflow > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.2f),
                    border = BorderStroke(0.8.dp, accent.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = "+${strings.digit(overflow)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DowSinglePhysicalTokenDisc(
    icon: ImageVector,
    accent: Color,
    tiltDeg: Float,
    artRes: Int? = null,
) {
    val entranceScale = remember { Animatable(0.55f) }
    val entranceDrop = remember { Animatable(-8f) }

    LaunchedEffect(Unit) {
        launch {
            entranceScale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 560f))
        }
        launch {
            entranceDrop.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 540f))
        }
    }

    Box(
        modifier = Modifier
            .size(20.dp)
            .graphicsLayer {
                scaleX = entranceScale.value
                scaleY = entranceScale.value
                translationY = entranceDrop.value
                rotationZ = tiltDeg
            }
            .shadow(2.dp, CircleShape)
            .clip(CircleShape)
            .background(accent)
            .border(1.2.dp, BurnishedGoldBright.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (artRes != null) {
            AsyncDrawableImage(
                resId = artRes,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                targetWidthDp = 20.dp,
                targetHeightDp = 20.dp,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = IvoryCardSurface,
                modifier = Modifier.size(11.dp),
            )
        }
    }
}

/**
 * Compact animated Noise token badge for Outer Locations & Inspector that clinks whenever
 * noise tokens are added or removed.
 */
@Composable
fun DowAnimatedNoiseBadge(
    noise: Int,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    var prev by remember { mutableIntStateOf(noise) }
    val pulse = remember { Animatable(1f) }
    val tilt = remember { Animatable(0f) }

    LaunchedEffect(noise) {
        if (noise != prev) {
            prev = noise
            pulse.snapTo(1.22f)
            tilt.snapTo(6f)
            launch { pulse.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 520f)) }
            launch { tilt.animateTo(0f, spring(dampingRatio = 0.40f, stiffness = 480f)) }
        }
    }

    AnimatedVisibility(
        visible = noise > 0,
        enter = scaleIn(spring(dampingRatio = 0.45f, stiffness = 520f)) + fadeIn(tween(150)),
        exit = scaleOut(tween(180)) + fadeOut(tween(150)),
        modifier = modifier,
    ) {
        DowTokenPill(
            icon = Icons.AutoMirrored.Filled.VolumeUp,
            valueText = strings.number(noise),
            tint = DeadOfWinterPalette.NoiseAmber,
            contentDescription = strings.noise,
            modifier = Modifier.graphicsLayer {
                scaleX = pulse.value
                scaleY = pulse.value
                rotationZ = tilt.value
            },
        )
    }
}

/**
 * Hoverable (for tablet/DeX pointer hover) AND tap-to-reveal survivor standee chip
 * for the Colony Hub. Tracks pointer hover state and exposes an explicit 48dp-friendly
 * ability info trigger so both touch and pointer users can inspect any survivor's unique
 * special ability effortlessly.
 */
@Composable
fun DowHoverableSurvivorChip(
    survivor: DowSurvivorState,
    def: DowSurvivorDef,
    playerColorIndex: Int,
    selected: Boolean,
    tooltipExpanded: Boolean,
    strings: DowStrings,
    onSelect: () -> Unit,
    onHoverChanged: (Boolean) -> Unit,
    onToggleTooltip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val name = if (strings.isPersian) def.nameFa else def.name
    val standeeColor = DeadOfWinterPalette.standeeColor(playerColorIndex)
    var isHovered by remember { mutableStateOf(false) }

    val borderColor = when {
        tooltipExpanded -> BurnishedGoldBright
        isHovered -> BurnishedGold
        selected -> BurnishedGold
        else -> standeeColor
    }
    val elevation by animateFloatAsState(
        targetValue = if (tooltipExpanded || isHovered || selected) 6f else 1.5f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "dow_survivor_chip_elev",
    )

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .pointerInput(survivor.instanceId) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> {
                                isHovered = true
                                onHoverChanged(true)
                            }
                            PointerEventType.Exit -> {
                                isHovered = false
                                onHoverChanged(false)
                            }
                            else -> Unit
                        }
                    }
                }
            }
            .shadow(elevation.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                haptics.cardTap()
                onSelect()
                onToggleTooltip()
            }
            .testTag("dow_colony_survivor_chip_${survivor.instanceId}"),
        shape = RoundedCornerShape(12.dp),
        color = if (selected || tooltipExpanded) BurnishedGoldBright.copy(alpha = 0.24f) else DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(
            width = if (tooltipExpanded || selected || isHovered) 2.dp else 1.4.dp,
            color = borderColor,
        ),
    ) {
        Box {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
            DowSurvivorPortraitDisc(
                cardId = def.id,
                displayName = name,
                playerColorIndex = playerColorIndex,
                size = 34.dp,
                selected = selected || tooltipExpanded,
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = if (survivor.isLeader) "★ ${name.substringBefore(" ")}" else name.substringBefore(" "),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (selected || tooltipExpanded) MaterialTheme.colorScheme.onSurface else DeadOfWinterPalette.WeatheredInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "${strings.digit(def.attack)}+/${strings.digit(def.search)}+",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = if (selected || tooltipExpanded) MaterialTheme.colorScheme.onSurfaceVariant else DeadOfWinterPalette.WeatheredInkMuted,
                    )
                    if (survivor.wounds > 0 || survivor.frostbite > 0 || survivor.despair > 0) {
                        DowStatusHint(
                            titleEn = "Survivor condition",
                            titleFa = "وضعیت بازمانده",
                            bodyEn = "Wounds and Frostbite both count toward the printed wound limit; Frostbite also spreads +1 Wound at the start of each turn. Despair counts toward the limit and is removed by specific effects. This survivor has ${survivor.wounds} wound(s), ${survivor.frostbite} frostbite, and ${survivor.despair} despair.",
                            bodyFa = "زخم و سرمازدگی هر دو جزو سقف زخم چاپ‌شده‌اند؛ سرمازدگی در آغاز هر نوبت +۱ زخم هم اضافه می‌کند. ناامیدی هم جزو سقف است و با اثرهای مشخص برداشته می‌شود. این بازمانده ${strings.digit(survivor.wounds)} زخم، ${strings.digit(survivor.frostbite)} سرمازدگی و ${strings.digit(survivor.despair)} ناامیدی دارد.",
                            strings = strings,
                            testTag = "dow_status_hint_survivor_conditions_${survivor.instanceId}",
                            popoverTestTag = "dow_status_hint_popover_survivor_conditions_${survivor.instanceId}",
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                if (survivor.wounds > 0) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = strings.wounds,
                                        tint = DeadOfWinterPalette.BiohazardCrimson,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                                if (survivor.frostbite > 0) {
                                    Icon(
                                        imageVector = Icons.Default.AcUnit,
                                        contentDescription = strings.frostbite,
                                        tint = DeadOfWinterPalette.FrostbiteCyan,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                                if (survivor.despair > 0) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = strings.despair,
                                        tint = DeadOfWinterPalette.DespairViolet,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = strings.ability,
                tint = if (tooltipExpanded) BurnishedGold else DeadOfWinterPalette.GlacierIceDeep,
                modifier = Modifier.size(16.dp),
            )
            }
            if (survivor.totalWounds() > 0 || survivor.isDead) {
                DowRedTintedParchmentOverlay(
                    wounds = survivor.wounds,
                    frostbite = survivor.frostbite,
                    despair = survivor.despair,
                    woundLimit = survivor.woundLimit,
                    isDead = survivor.isDead,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
    }
}

/**
 * Rich parchment-styled Survivor Ability Tooltip Card displayed in the Colony Hub
 * when hovering or tapping any survivor chip. Reveals Attack/Search/Influence stats,
 * Passive vs. Active (Die Cost & Once/Round) tag, equipped items, full bilingual ability text,
 * and a 1-tap "Use Ability" action when eligible.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowSurvivorAbilityTooltipCard(
    survivor: DowSurvivorState,
    def: DowSurvivorDef,
    ownerName: String,
    playerColorIndex: Int,
    canUseAbilityNow: Boolean,
    strings: DowStrings,
    onUseAbility: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val name = if (strings.isPersian) def.nameFa else def.name
    val role = if (strings.isPersian) def.roleFa else def.role
    val abilityTextEn = def.abilityText.ifBlank { "No special ability printed." }
    val abilityTextFa = def.abilityTextFa.ifBlank { "توانایی ویژه‌ای ثبت نشده است." }

    val modeLabel = when {
        !def.isManualAbility -> strings.passive
        def.id == "fernanda_suarez" -> "${strings.active} · ${strings.t("2 dice", "۲ تاس")}"
        def.abilityCost > 0 -> "${strings.active} · ${strings.t("Die", "تاس")} ${strings.digit(def.abilityCost)}+"
        else -> "${strings.active} · ${strings.t("Free", "رایگان")}"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(16.dp))
            .testTag("dow_survivor_ability_tooltip"),
        shape = RoundedCornerShape(16.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(
            width = 1.8.dp,
            color = if (survivor.isAtDeathThreshold()) DeadOfWinterPalette.BiohazardCrimson else BurnishedGold,
        ),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
            // Header row: Influence badge + Name/Role + Dismiss button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DowSurvivorPortraitMedallion(
                    cardId = def.id,
                    displayName = def.name,
                    playerColorIndex = playerColorIndex,
                    size = 46.dp,
                    influence = survivor.influence,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (survivor.isLeader) "★ $name" else name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = DeadOfWinterPalette.WeatheredInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$role · $ownerName",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeadOfWinterPalette.WeatheredInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (!def.isManualAbility) {
                        DeadOfWinterPalette.GlacierIceDeep.copy(alpha = 0.16f)
                    } else if (def.isAbilitySpent(survivor)) {
                        DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.16f)
                    } else {
                        BurnishedGold.copy(alpha = 0.22f)
                    },
                    border = BorderStroke(1.dp, if (!def.isManualAbility) DeadOfWinterPalette.GlacierIceDeep else BurnishedGold),
                ) {
                    Text(
                        text = if (def.isManualAbility && def.isAbilitySpent(survivor)) {
                            strings.t("Used", "مصرف‌شده")
                        } else {
                            modeLabel
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                        color = DeadOfWinterPalette.WeatheredInk,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dow_survivor_tooltip_close"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.close,
                        tint = DeadOfWinterPalette.WeatheredInk,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // Stat pills: Attack / Search / Influence / Wounds
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TooltipStatChip(
                    icon = Icons.Default.Gavel,
                    text = "${strings.attackStat} ${strings.digit(def.attack)}+",
                    tint = DeadOfWinterPalette.BiohazardCrimson,
                )
                TooltipStatChip(
                    icon = Icons.Default.Search,
                    text = "${strings.searchStat} ${strings.digit(def.search)}+",
                    tint = DeadOfWinterPalette.GlacierIceDeep,
                )
                TooltipStatChip(
                    icon = Icons.Default.Shield,
                    text = "${strings.influence} ${strings.digit(survivor.influence)}",
                    tint = BurnishedGold,
                )
                if (survivor.totalWounds() > 0) {
                    TooltipStatChip(
                        icon = Icons.Default.Favorite,
                        text = "${strings.wounds} ${strings.ratio(survivor.totalWounds(), survivor.woundLimit)}",
                        tint = DeadOfWinterPalette.BiohazardCrimson,
                    )
                }
            }

            // Wound & Frostbite Tracker inside Ability Tooltip
            DowWoundFrostbiteTracker(
                survivor = survivor,
                strings = strings,
                compact = false,
                modifier = Modifier.fillMaxWidth(),
            )

            // Special Ability Parchment Box
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = strings.ability,
                        tint = BurnishedGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        // One language at a time: the tooltip follows the app's UI language.
                        Text(
                            text = if (strings.isPersian) abilityTextFa else abilityTextEn,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium,
                                lineHeight = if (strings.isPersian) 19.sp else 18.sp,
                                textDirection = if (strings.isPersian) {
                                    androidx.compose.ui.text.style.TextDirection.Rtl
                                } else {
                                    androidx.compose.ui.text.style.TextDirection.Ltr
                                },
                            ),
                            color = DeadOfWinterPalette.WeatheredInk,
                        )
                    }
                }
            }

            if (survivor.equippedItemIds.isNotEmpty()) {
                // Gear leaves the hand when equipped, so the survivor card must still explain
                // each attached card's printed effect instead of only listing its name.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dow_tooltip_equipped_gear"),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = strings.equipped,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = DeadOfWinterPalette.WeatheredInkMuted,
                    )
                    survivor.equippedItemIds.forEach { itemId ->
                        val item = DowContent.itemById(itemId) ?: return@forEach
                        val itemName = if (strings.isPersian) item.nameFa else item.name
                        val effect = if (strings.isPersian) {
                            item.textFa.ifBlank { item.equipTextFa }
                        } else {
                            item.text.ifBlank { item.equipText }
                        }
                        Column(
                            modifier = Modifier.testTag("dow_tooltip_equipped_$itemId"),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = "· $itemName",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = DeadOfWinterPalette.SymbolTool,
                            )
                            if (effect.isNotBlank()) {
                                Text(
                                    text = effect,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = DeadOfWinterPalette.WeatheredInk,
                                )
                            }
                        }
                    }
                }
            }

            if (canUseAbilityNow) {
                Button(
                    onClick = {
                        haptics.milestoneConfirm()
                        onUseAbility()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 44.dp)
                        .testTag("dow_tooltip_use_ability_btn"),
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.useAbility,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
            }
            DowRedTintedParchmentOverlay(
                wounds = survivor.wounds,
                frostbite = survivor.frostbite,
                despair = survivor.despair,
                woundLimit = survivor.woundLimit,
                isDead = survivor.isDead,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun TooltipStatChip(
    icon: ImageVector,
    text: String,
    tint: Color,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(0.9.dp, tint.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = DeadOfWinterPalette.WeatheredInk,
            )
        }
    }
}

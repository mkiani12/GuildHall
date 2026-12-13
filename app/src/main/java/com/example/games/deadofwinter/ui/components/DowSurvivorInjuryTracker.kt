package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.model.DowSurvivorDef
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Injury severity tiers for Dead of Winter survivors based on total Wounds, Frostbite, and Despair
 * relative to their wound limit (typically 3 tokens = death).
 */
enum class DowInjurySeverity {
    HEALTHY,
    INJURED,
    CRITICAL,
    FALLEN,
}

/**
 * Pure visual telemetry for rendering red-tinted parchment injury overlays and Frostbite warnings.
 */
data class DowInjuryVisualProfile(
    val severity: DowInjurySeverity,
    val totalDamage: Int,
    val woundLimit: Int,
    val crimsonWashAlpha: Float,
    val edgeVignetteAlpha: Float,
    val frostbiteTintAlpha: Float,
    val frostbiteSpreadWarning: Boolean,
)

/**
 * Computes the escalating red-tinted parchment wash & vignette intensities as a survivor takes
 * Wounds, Frostbite, or Despair tokens.
 */
fun computeInjuryProfile(
    wounds: Int,
    frostbite: Int,
    despair: Int = 0,
    woundLimit: Int = 3,
    isDead: Boolean = false,
): DowInjuryVisualProfile {
    val safeLimit = woundLimit.coerceAtLeast(1)
    val safeWounds = wounds.coerceAtLeast(0)
    val safeFrostbite = frostbite.coerceAtLeast(0)
    val safeDespair = despair.coerceAtLeast(0)
    val total = safeWounds + safeFrostbite + safeDespair

    val severity = when {
        isDead || total >= safeLimit -> DowInjurySeverity.FALLEN
        total > 0 && total >= (safeLimit - 1) -> DowInjurySeverity.CRITICAL
        total > 0 -> DowInjurySeverity.INJURED
        else -> DowInjurySeverity.HEALTHY
    }

    val damageRatio = (total.toFloat() / safeLimit.toFloat()).coerceIn(0f, 1f)
    val crimsonWashAlpha = when (severity) {
        DowInjurySeverity.HEALTHY -> 0f
        DowInjurySeverity.INJURED -> 0.13f + (damageRatio * 0.06f)
        DowInjurySeverity.CRITICAL -> 0.26f + (damageRatio * 0.08f)
        DowInjurySeverity.FALLEN -> 0.44f
    }
    val edgeVignetteAlpha = when (severity) {
        DowInjurySeverity.HEALTHY -> 0f
        DowInjurySeverity.INJURED -> 0.24f + (damageRatio * 0.10f)
        DowInjurySeverity.CRITICAL -> 0.45f + (damageRatio * 0.12f)
        DowInjurySeverity.FALLEN -> 0.64f
    }
    val frostbiteTintAlpha = if (safeFrostbite > 0) {
        (0.22f + safeFrostbite * 0.10f).coerceAtMost(0.46f)
    } else {
        0f
    }

    return DowInjuryVisualProfile(
        severity = severity,
        totalDamage = total,
        woundLimit = safeLimit,
        crimsonWashAlpha = crimsonWashAlpha,
        edgeVignetteAlpha = edgeVignetteAlpha,
        frostbiteTintAlpha = frostbiteTintAlpha,
        frostbiteSpreadWarning = !isDead && safeFrostbite > 0 && severity != DowInjurySeverity.FALLEN,
    )
}

fun computeInjuryProfile(survivor: DowSurvivorState): DowInjuryVisualProfile =
    computeInjuryProfile(
        wounds = survivor.wounds,
        frostbite = survivor.frostbite,
        despair = survivor.despair,
        woundLimit = survivor.woundLimit,
        isDead = survivor.isDead,
    )

/**
 * Red-tinted parchment overlay drawn over Survivor cards to visually telegraph escalating injury
 * levels as Wounds and Frostbite accumulate. Includes corner crimson parchment blooms, weathered
 * edge tinting, subtle frostbite crystal corner accents, and a slow heartbeat pulse at Critical.
 */
@Composable
fun DowRedTintedParchmentOverlay(
    wounds: Int,
    frostbite: Int,
    despair: Int = 0,
    woundLimit: Int = 3,
    isDead: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val profile = computeInjuryProfile(
        wounds = wounds,
        frostbite = frostbite,
        despair = despair,
        woundLimit = woundLimit,
        isDead = isDead,
    )
    val animatedWash by animateFloatAsState(
        targetValue = profile.crimsonWashAlpha,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "dow_injury_wash",
    )
    val animatedVignette by animateFloatAsState(
        targetValue = profile.edgeVignetteAlpha,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "dow_injury_vignette",
    )
    val animatedFrost by animateFloatAsState(
        targetValue = profile.frostbiteTintAlpha,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "dow_frostbite_tint",
    )

    val pulseMultiplier = if (profile.severity == DowInjurySeverity.CRITICAL) {
        val infiniteTransition = rememberInfiniteTransition(label = "dow_critical_injury_pulse")
        val pulse by infiniteTransition.animateFloat(
            initialValue = 0.86f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dow_critical_pulse_val",
        )
        pulse
    } else {
        1f
    }

    val crimson = DeadOfWinterPalette.BiohazardCrimson
    val deepCrimson = DeadOfWinterPalette.BiohazardDark
    val frostCyan = DeadOfWinterPalette.FrostbiteCyan
    val frostDeep = DeadOfWinterPalette.FrostbiteDeep

    Canvas(modifier = modifier.fillMaxSize()) {
        val wash = (animatedWash * pulseMultiplier).coerceIn(0f, 0.56f)
        val vignette = (animatedVignette * pulseMultiplier).coerceIn(0f, 0.72f)
        if (wash <= 0.004f && vignette <= 0.004f && animatedFrost <= 0.004f) return@Canvas

        // 1. Base red-tinted parchment wash across the card stock
        if (wash > 0.004f) {
            drawRect(color = crimson.copy(alpha = wash * 0.62f))
        }

        // 2. Corner crimson parchment stains evoking worn, blood-spattered tabletop cards
        if (vignette > 0.004f) {
            val radius = size.maxDimension * 0.72f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        deepCrimson.copy(alpha = vignette * 0.58f),
                        crimson.copy(alpha = vignette * 0.24f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width, 0f),
                    radius = radius,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        crimson.copy(alpha = vignette * 0.50f),
                        deepCrimson.copy(alpha = vignette * 0.18f),
                        Color.Transparent,
                    ),
                    center = Offset(0f, size.height),
                    radius = radius * 0.9f,
                ),
            )

            // Inner distressed crimson parchment frame
            val strokePx = if (profile.severity == DowInjurySeverity.CRITICAL || profile.severity == DowInjurySeverity.FALLEN) {
                3.dp.toPx()
            } else {
                1.8.dp.toPx()
            }
            val inset = strokePx / 2f
            drawRoundRect(
                color = crimson.copy(alpha = vignette * 0.78f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - strokePx, size.height - strokePx),
                cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx()),
                style = Stroke(width = strokePx),
            )
        }

        // 3. Crystalline frostbite corner rim when Frostbite tokens are present
        if (animatedFrost > 0.004f) {
            val frostRadius = size.maxDimension * 0.52f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        frostCyan.copy(alpha = animatedFrost * 0.55f),
                        frostDeep.copy(alpha = animatedFrost * 0.18f),
                        Color.Transparent,
                    ),
                    center = Offset(0f, 0f),
                    radius = frostRadius,
                ),
            )
            val tick = 10.dp.toPx()
            val pad = 5.dp.toPx()
            drawLine(
                color = frostCyan.copy(alpha = animatedFrost * 0.9f),
                start = Offset(pad, pad + tick),
                end = Offset(pad + tick, pad),
                strokeWidth = 1.6.dp.toPx(),
            )
            drawLine(
                color = frostCyan.copy(alpha = animatedFrost * 0.7f),
                start = Offset(size.width - pad - tick, size.height - pad),
                end = Offset(size.width - pad, size.height - pad - tick),
                strokeWidth = 1.6.dp.toPx(),
            )
        }
    }
}

/**
 * Physical Dead of Winter Wound & Frostbite token socket tracker.
 * Displays each token socket (Wound heart, Frostbite snowflake, Despair warning, or empty healthy
 * slot), a clear injury status stamp, counts, and the Frostbite turn-spread alert.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowWoundFrostbiteTracker(
    survivor: DowSurvivorState,
    strings: DowStrings,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val profile = computeInjuryProfile(survivor)
    val limit = profile.woundLimit.coerceAtLeast(3)

    val statusLabel = when {
        profile.severity == DowInjurySeverity.FALLEN -> strings.t("FALLEN", "افتاده")
        profile.severity == DowInjurySeverity.CRITICAL && survivor.frostbite > 0 ->
            strings.t("CRITICAL · FROSTBITE", "بحرانی · سرمازدگی")
        profile.severity == DowInjurySeverity.CRITICAL -> strings.t("CRITICAL (1 LEFT)", "بحرانی (۱ باقی)")
        survivor.frostbite > 0 && survivor.wounds > 0 -> strings.t("WOUNDED & FROSTBITTEN", "زخمی و سرمازده")
        survivor.frostbite > 0 -> strings.t("FROSTBITTEN", "سرمازده")
        survivor.wounds > 0 -> strings.t("WOUNDED", "زخمی")
        survivor.despair > 0 -> strings.t("DESPAIR", "ناامید")
        else -> strings.t("HEALTHY", "سالم")
    }

    val statusColor = when (profile.severity) {
        DowInjurySeverity.FALLEN -> DeadOfWinterPalette.BiohazardDark
        DowInjurySeverity.CRITICAL -> DeadOfWinterPalette.BiohazardCrimson
        DowInjurySeverity.INJURED -> if (survivor.frostbite > 0 && survivor.wounds == 0) {
            DeadOfWinterPalette.FrostbiteDeep
        } else {
            DeadOfWinterPalette.StarvationRust
        }
        DowInjurySeverity.HEALTHY -> DeadOfWinterPalette.MoraleSafeJade
    }

    Column(
        modifier = modifier.testTag("dow_wound_frostbite_tracker_${survivor.instanceId}"),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
    ) {
        // Row 1: Physical wound/frostbite sockets + severity stamp
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (slot in 0 until limit) {
                    val isWound = slot < survivor.wounds
                    val isFrost = !isWound && slot < survivor.wounds + survivor.frostbite
                    val isDespair = !isWound && !isFrost && slot < survivor.totalWounds()

                    val socketSize = if (compact) 17.dp else 21.dp
                    val bgColor = when {
                        isWound -> DeadOfWinterPalette.BiohazardCrimson
                        isFrost -> DeadOfWinterPalette.FrostbiteCyan
                        isDespair -> DeadOfWinterPalette.DespairViolet
                        else -> DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.82f)
                    }
                    val ringColor = when {
                        isWound -> DeadOfWinterPalette.BiohazardDark
                        isFrost -> DeadOfWinterPalette.FrostbiteDeep
                        isDespair -> DeadOfWinterPalette.ExilePurple
                        else -> DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.45f)
                    }

                    Box(
                        modifier = Modifier
                            .size(socketSize)
                            .clip(CircleShape)
                            .background(bgColor)
                            .border(1.2.dp, ringColor, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            isWound -> Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = strings.wounds,
                                tint = DeadOfWinterPalette.SnowdriftPaper,
                                modifier = Modifier.size(if (compact) 10.dp else 12.dp),
                            )
                            isFrost -> Icon(
                                imageVector = Icons.Default.AcUnit,
                                contentDescription = strings.frostbite,
                                tint = DeadOfWinterPalette.SnowdriftPaper,
                                modifier = Modifier.size(if (compact) 10.dp else 12.dp),
                            )
                            isDespair -> Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = strings.despair,
                                tint = DeadOfWinterPalette.SnowdriftPaper,
                                modifier = Modifier.size(if (compact) 10.dp else 12.dp),
                            )
                            else -> Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.35f)),
                            )
                        }
                    }
                }
            }

            DowStatusHint(
                titleEn = "Injury severity",
                titleFa = "شدت آسیب",
                bodyEn = "This stamp summarizes total Wounds, Frostbite, and Despair against the printed wound limit. At the limit the survivor is FALLEN and cannot act. Current: $statusLabel.",
                bodyFa = "این نشان مجموع زخم، سرمازدگی و ناامیدی را نسبت به سقف زخم چاپ‌شده نشان می‌دهد. با رسیدن به سقف، بازمانده افتاده و نمی‌تواند عمل کند. وضعیت فعلی: $statusLabel.",
                strings = strings,
                testTag = "dow_status_hint_severity_${survivor.instanceId}",
                popoverTestTag = "dow_status_hint_popover_severity_${survivor.instanceId}",
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.3.sp,
                        ),
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
        }

        // Row 2: Explicit numeric breakdown for Wounds & Frostbite
        if (!compact) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                DowStatusHint(
                    titleEn = "Wounds",
                    titleFa = "زخم",
                    bodyEn = "Each Wound token counts toward the printed wound limit. When Wounds, Frostbite, and Despair together reach $limit, the survivor dies. This survivor has ${survivor.wounds} wound(s).",
                    bodyFa = "هر ژتون زخم علیه سقف زخم چاپ‌شده حساب می‌شود. وقتی زخم، سرمازدگی و ناامیدی با هم به ${strings.digit(limit)} برسند، بازمانده می‌میرد. این بازمانده ${strings.digit(survivor.wounds)} زخم دارد.",
                    strings = strings,
                    testTag = "dow_status_hint_wounds_${survivor.instanceId}",
                    popoverTestTag = "dow_status_hint_popover_wounds_${survivor.instanceId}",
                ) {
                    InjuryCountPill(
                        icon = Icons.Default.Favorite,
                        label = "${strings.wounds}: ${strings.digit(survivor.wounds)}",
                        accent = if (survivor.wounds > 0) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.WeatheredInkMuted,
                        highlighted = survivor.wounds > 0,
                    )
                }
                DowStatusHint(
                    titleEn = "Frostbite",
                    titleFa = "سرمازدگی",
                    bodyEn = "Frostbite counts toward the wound limit and spreads +1 Wound at the start of this survivor's turn until it is healed. This survivor has ${survivor.frostbite} frostbite token(s).",
                    bodyFa = "سرمازدگی جزو سقف زخم است و تا درمان نشود، آغاز هر نوبت این بازمانده +۱ زخم اضافه می‌کند. این بازمانده ${strings.digit(survivor.frostbite)} ژتون سرمازدگی دارد.",
                    strings = strings,
                    testTag = "dow_status_hint_frostbite_${survivor.instanceId}",
                    popoverTestTag = "dow_status_hint_popover_frostbite_${survivor.instanceId}",
                ) {
                    InjuryCountPill(
                        icon = Icons.Default.AcUnit,
                        label = "${strings.frostbite}: ${strings.digit(survivor.frostbite)}",
                        accent = if (survivor.frostbite > 0) DeadOfWinterPalette.FrostbiteDeep else DeadOfWinterPalette.WeatheredInkMuted,
                        highlighted = survivor.frostbite > 0,
                    )
                }
                if (survivor.despair > 0) {
                    DowStatusHint(
                        titleEn = "Despair",
                        titleFa = "ناامیدی",
                        bodyEn = "Despair counts toward the wound limit and is removed by specific abilities, items, and colony effects. This survivor has ${survivor.despair} despair token(s).",
                        bodyFa = "ناامیدی جزو سقف زخم است و با توانایی‌ها، کالاها و اثرهای مشخص کلنی برداشته می‌شود. این بازمانده ${strings.digit(survivor.despair)} ژتون ناامیدی دارد.",
                        strings = strings,
                        testTag = "dow_status_hint_despair_${survivor.instanceId}",
                        popoverTestTag = "dow_status_hint_popover_despair_${survivor.instanceId}",
                    ) {
                        InjuryCountPill(
                            icon = Icons.Default.Warning,
                            label = "${strings.despair}: ${strings.digit(survivor.despair)}",
                            accent = DeadOfWinterPalette.DespairViolet,
                            highlighted = true,
                        )
                    }
                }
            }
        }

        // Row 3: Frostbite spreading warning banner
        if (profile.frostbiteSpreadWarning && !compact) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = DeadOfWinterPalette.FrostbiteDeep.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, DeadOfWinterPalette.FrostbiteCyan.copy(alpha = 0.75f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.AcUnit,
                        contentDescription = strings.frostbite,
                        tint = DeadOfWinterPalette.FrostbiteDeep,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = strings.t(
                            "Frostbite spreads +1 Wound on your turn",
                            "سرمازدگی در نوبت شما +۱ زخم اضافه می‌کند",
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = DeadOfWinterPalette.FrostbiteDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Colony Hub Survivor Card with integrated Wound & Frostbite Tracker and live red-tinted parchment
 * injury overlay that intensifies as the survivor takes damage.
 */
@Composable
fun DowColonySurvivorInjuryCard(
    survivor: DowSurvivorState,
    def: DowSurvivorDef,
    ownerName: String,
    playerColorIndex: Int,
    selected: Boolean,
    strings: DowStrings,
    onSelect: () -> Unit,
    onInspectAbility: () -> Unit,
    canToggleRest: Boolean = false,
    onToggleRest: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val profile = computeInjuryProfile(survivor)
    val name = if (strings.isPersian) def.nameFa else def.name
    val role = if (strings.isPersian) def.roleFa else def.role
    val locationName = DowBoard.nameFor(survivor.locationId, strings.isPersian)

    val borderColor = when {
        selected -> BurnishedGoldBright
        profile.severity == DowInjurySeverity.CRITICAL || profile.severity == DowInjurySeverity.FALLEN ->
            DeadOfWinterPalette.BiohazardCrimson
        survivor.frostbite > 0 -> DeadOfWinterPalette.FrostbiteCyan
        profile.severity == DowInjurySeverity.INJURED -> DeadOfWinterPalette.StarvationRust
        else -> BurnishedGold.copy(alpha = 0.65f)
    }

    val headerBackground = when (profile.severity) {
        DowInjurySeverity.FALLEN -> DeadOfWinterPalette.BiohazardDark
        DowInjurySeverity.CRITICAL -> DeadOfWinterPalette.CrisisHeaderCrimson
        else -> DeadOfWinterPalette.SurvivorHeaderSlate
    }

    Surface(
        modifier = modifier
            .width(248.dp)
            .shadow(if (selected) 7.dp else 3.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                haptics.cardTap()
                onSelect()
                onInspectAbility()
            }
            .testTag("dow_colony_injury_card_${survivor.instanceId}"),
        shape = RoundedCornerShape(14.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(
            width = if (selected || profile.severity == DowInjurySeverity.CRITICAL) 2.2.dp else 1.3.dp,
            color = borderColor,
        ),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Dark slate / crimson header band
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerBackground)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DowSurvivorPortraitMedallion(
                        cardId = def.id,
                        displayName = def.name,
                        playerColorIndex = playerColorIndex,
                        size = 40.dp,
                        selected = selected,
                        influence = survivor.influence,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (survivor.isLeader) "★ $name" else name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = DeadOfWinterPalette.SnowdriftPaper,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "$role · $ownerName",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = DeadOfWinterPalette.GlacierIce,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.6f),
                        border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = strings.ratio(profile.totalDamage, profile.woundLimit),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                            ),
                            color = if (profile.totalDamage > 0) {
                                DeadOfWinterPalette.ExposureDieGold
                            } else {
                                DeadOfWinterPalette.SnowdriftPaper
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                // Parchment card body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    // Location & Attack/Search quick bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = DeadOfWinterPalette.WeatheredInkMuted,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = locationName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = DeadOfWinterPalette.WeatheredInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Gavel,
                                    contentDescription = strings.attackStat,
                                    tint = DeadOfWinterPalette.BiohazardCrimson,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "${strings.digit(def.attack)}+",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = DeadOfWinterPalette.WeatheredInk,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = strings.searchStat,
                                    tint = DeadOfWinterPalette.GlacierIceDeep,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "${strings.digit(def.search)}+",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = DeadOfWinterPalette.WeatheredInk,
                                )
                            }
                        }
                    }

                    // Wound & Frostbite physical token tracker
                    DowWoundFrostbiteTracker(
                        survivor = survivor,
                        strings = strings,
                        compact = false,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Colony Hub 'Rest' Action Toggle (Heal 1 Wound per turn inside The Colony)
                    if (survivor.locationId == DowBoard.COLONY_ID && !survivor.isDead && (onToggleRest != null || survivor.isResting)) {
                        val restActive = survivor.isResting
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (restActive) {
                                DeadOfWinterPalette.MoraleSafeJade.copy(alpha = 0.16f)
                            } else {
                                DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.65f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (restActive) {
                                    DeadOfWinterPalette.MoraleSafeJade
                                } else {
                                    DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.35f)
                                },
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Hotel,
                                        contentDescription = strings.t("Rest", "استراحت"),
                                        tint = if (restActive) DeadOfWinterPalette.MoraleSafeJade else DeadOfWinterPalette.WeatheredInkMuted,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Column {
                                        Text(
                                            text = if (restActive) {
                                                strings.t("Resting (Heal 1/turn)", "در حال استراحت (+۱ درمان)")
                                            } else {
                                                strings.t("Rest (+1 Heal/turn)", "استراحت (+۱ درمان/نوبت)")
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = if (restActive) {
                                                DeadOfWinterPalette.MoraleSafeJade
                                            } else {
                                                DeadOfWinterPalette.WeatheredInk
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (survivor.restedThisTurn) {
                                            Text(
                                                text = strings.t("Healed 1 wound this turn", "۱ زخم این نوبت درمان شد"),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = DeadOfWinterPalette.MoraleSafeJade,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (onToggleRest != null) {
                                    Switch(
                                        checked = restActive,
                                        onCheckedChange = {
                                            haptics.milestoneConfirm()
                                            onToggleRest()
                                        },
                                        enabled = canToggleRest,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = DeadOfWinterPalette.SnowdriftPaper,
                                            checkedTrackColor = ImperialJade,
                                            uncheckedThumbColor = DeadOfWinterPalette.WeatheredInkMuted,
                                            uncheckedTrackColor = DeadOfWinterPalette.SnowdriftPaper,
                                        ),
                                        modifier = Modifier.testTag("dow_survivor_rest_toggle_${survivor.instanceId}"),
                                    )
                                }
                            }
                        }
                    }

                    // Subtle tap-for-ability footer hint
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (def.abilityText.isNotBlank()) {
                                if (strings.isPersian) def.abilityTextFa else def.abilityText
                            } else {
                                strings.t("Steady hand in the cold", "استوار در سرمای زمستان")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = strings.ability,
                            tint = DeadOfWinterPalette.GlacierIceDeep,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            // Red-tinted parchment overlay spanning the full card to visually telegraph damage level
            DowRedTintedParchmentOverlay(
                wounds = survivor.wounds,
                frostbite = survivor.frostbite,
                despair = survivor.despair,
                woundLimit = survivor.woundLimit,
                isDead = survivor.isDead,
                modifier = Modifier
                    .matchParentSize()
                    .testTag("dow_injury_overlay_${survivor.instanceId}"),
            )
        }
    }
}

@Composable
private fun InjuryCountPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    highlighted: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = if (highlighted) accent.copy(alpha = 0.14f) else DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.5f),
        border = BorderStroke(
            width = 0.8.dp,
            color = if (highlighted) accent.copy(alpha = 0.6f) else DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.25f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(11.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (highlighted) FontWeight.ExtraBold else FontWeight.Medium,
                ),
                color = if (highlighted) accent else DeadOfWinterPalette.WeatheredInkMuted,
            )
        }
    }
}

package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.BrassOrnamentDivider
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowNoiseDieRoll
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Colony Hub Location Search & Noise Die Roll Console:
 * - Lets players search any outer location where they have a living survivor stationed, drawing cards
 *   from that location's location-specific [DowLocationState.itemDeck] with Quiet / +1 / +2 Noise options.
 * - Displays the live 6-sided physical **Noise Die Roll Outcome** directly inside the Colony Hub,
 *   showing the rolled pip face (`1..6`), scavenged item, location searched, and whether a zombie
 *   was lured to the location entrance.
 */
@Composable
fun DowColonyLocationSearchCard(
    state: DowGameState,
    viewer: DowPlayerState?,
    selectedSurvivor: DowSurvivorState?,
    isMyTurn: Boolean,
    selectedDieValue: Int?,
    strings: DowStrings,
    onSearchAtLocation: (survivorId: String, noise: Int) -> Unit,
    onInspectLocation: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    var noiseBoost by remember { mutableIntStateOf(0) }

    // Prefer selected survivor if stationed at a searchable outer location; otherwise first living outer survivor of viewer
    val outerSurvivors = remember(viewer?.survivors, state.locations) {
        viewer?.livingSurvivors().orEmpty().filter { surv ->
            surv.locationId != DowBoard.COLONY_ID &&
                (DowBoard.locationById(surv.locationId)?.searchable == true)
        }
    }
    val activeSearcher = remember(selectedSurvivor, outerSurvivors) {
        selectedSurvivor?.takeIf { sel -> outerSurvivors.any { it.instanceId == sel.instanceId } }
            ?: outerSurvivors.firstOrNull()
    }
    val activeLocationId = activeSearcher?.locationId
    val activeLocDef = activeLocationId?.let { DowBoard.locationById(it) }
    val activeLocState = activeLocationId?.let { state.locations[it] }
    val searchReq = remember(state, viewer, activeSearcher) {
        if (viewer != null && activeSearcher != null) {
            DowEngine.effectiveSearch(state, viewer, activeSearcher)
        } else {
            0
        }
    }
    val hasQualifyingDie = remember(viewer?.unusedDice, selectedDieValue, searchReq) {
        val dice = viewer?.unusedDice.orEmpty()
        if (selectedDieValue != null) selectedDieValue >= searchReq
        else dice.any { it >= searchReq }
    }
    val noiseCapacity = ((3 - (activeLocState?.noise ?: 0)).coerceAtLeast(0))
    val clampedNoise = noiseBoost.coerceIn(0, noiseCapacity)
    val canSearchNow = isMyTurn &&
        state.phaseEnum() == DowPhase.PLAYER_TURNS &&
        state.pendingSearch == null &&
        activeSearcher != null &&
        activeLocState != null &&
        activeLocState.itemDeck.isNotEmpty() &&
        hasQualifyingDie

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(18.dp))
            .testTag("dow_colony_hub_search_panel"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.3.dp, BurnishedGold.copy(alpha = 0.65f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(BurnishedGold.copy(alpha = 0.16f))
                        .border(1.dp, BurnishedGold, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = strings.search,
                        tint = BurnishedGold,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.t("LOCATION SEARCH & NOISE DIE", "جستجوی مکان و تاس سر و صدا"),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.4.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = strings.t(
                            "Draw from a location's item deck and roll the 6-sided Noise Die.",
                            "از دسته آیتم‌های هر مکان بکشید و تاس ۶ وجهی سر و صدا بیندازید.",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Active Outer Location Search Controls
            if (activeSearcher != null && activeLocDef != null && activeLocState != null) {
                val locName = if (strings.isPersian) activeLocDef.nameFa else activeLocDef.nameEn
                val survDef = state.survivorCard(activeSearcher.cardId)
                val survName = survDef?.let { if (strings.isPersian) it.nameFa else it.name } ?: activeSearcher.cardId

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.4f)),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        haptics.cardTap()
                                        onInspectLocation(activeLocDef.id)
                                    },
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = locName,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(16.dp),
                                )
                                Column {
                                    Text(
                                        text = "$survName · $locName",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = strings.t(
                                            "Deck: ${activeLocState.itemDeck.size} cards · Needs die $searchReq+ · Draws ${1 + clampedNoise}",
                                            "دسته: ${strings.digit(activeLocState.itemDeck.size)} کارت · نیاز به تاس ${strings.digit(searchReq)}+ · کشیدن ${strings.digit(1 + clampedNoise)}",
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            DowAnimatedNoiseBadge(noise = activeLocState.noise, strings = strings)
                        }

                        // Noise Boost Selector (Quiet 0 / +1 Noise / +2 Noise)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            for (n in 0..2) {
                                val enabled = n <= noiseCapacity
                                val selected = clampedNoise == n
                                FilterChip(
                                    selected = selected,
                                    enabled = enabled,
                                    onClick = {
                                        haptics.cardTap()
                                        noiseBoost = n
                                    },
                                    label = {
                                        Text(
                                            text = when (n) {
                                                0 -> strings.t("Quiet (1)", "آرام (۱)")
                                                1 -> strings.t("+1 Noise (2)", "۱+ صدا (۲)")
                                                else -> strings.t("+2 Noise (3)", "۲+ صدا (۳)")
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = if (n == 0) ImperialJade.copy(alpha = 0.22f) else DeadOfWinterPalette.NoiseAmber.copy(alpha = 0.25f),
                                        selectedLabelColor = if (n == 0) ImperialJade else DeadOfWinterPalette.WeatheredInk,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dow_hub_search_noise_$n"),
                                )
                            }
                        }

                        Button(
                            onClick = {
                                haptics.milestoneConfirm()
                                onSearchAtLocation(activeSearcher.instanceId, clampedNoise)
                            },
                            enabled = canSearchNow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("dow_hub_search_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ImperialJade,
                                contentColor = IvoryCardSurface,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.t(
                                    "Search $locName (${1 + clampedNoise} Card${if (clampedNoise > 0) "s" else ""}) & Roll Noise Die",
                                    "جستجو در $locName (${strings.digit(1 + clampedNoise)} کارت) و تاس صدا",
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = strings.t(
                            "Move a survivor to an outer location (Police Station, Grocery Store, School, Library, Hospital, or Gas Station) to search its item deck.",
                            "یک بازمانده را به یکی از مکان‌های بیرونی منتقل کنید تا دسته آیتم‌های آن مکان را جستجو کنید.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            BrassOrnamentDivider()

            // Tactile Noise Die Roll Outcome Display
            DowNoiseDieOutcomeBanner(
                roll = state.lastNoiseDieRoll,
                strings = strings,
                onInspectLocation = onInspectLocation,
            )
        }
    }
}

/**
 * Physical weathered-parchment Noise Die Roll Outcome panel displayed inside the Colony Hub.
 * Renders a 6-sided pip die Canvas (`1..6`), searched location, scavenged item, and Walker Lured vs. Quiet badge.
 */
@Composable
fun DowNoiseDieOutcomeBanner(
    roll: DowNoiseDieRoll?,
    strings: DowStrings,
    onInspectLocation: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dow_colony_noise_die_outcome"),
        shape = RoundedCornerShape(14.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(
            width = if (roll?.zombieLured == true) 1.6.dp else 1.dp,
            color = when {
                roll == null -> DeadOfWinterPalette.SnowdriftPaperEdge
                roll.zombieLured -> DeadOfWinterPalette.BiohazardCrimson
                else -> DeadOfWinterPalette.MoraleSafeJade
            },
        ),
    ) {
        AnimatedContent(
            targetState = roll,
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.94f)).togetherWith(fadeOut()) },
            label = "noise_die_outcome_anim",
        ) { current ->
            if (current == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Casino,
                        contentDescription = null,
                        tint = DeadOfWinterPalette.WeatheredInkMuted,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.t("NOISE DIE OUTCOME · AWAITING SEARCH", "نتیجه تاس سر و صدا · در انتظار جستجو"),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.4.sp,
                            ),
                            color = DeadOfWinterPalette.WeatheredInk,
                        )
                        Text(
                            text = strings.t(
                                "Quiet search lures a walker on 1; noisy search (+1/+2) lures a walker on 1–3.",
                                "جستجوی آرام روی ۱ زامبی جذب می‌کند؛ جستجوی پرسر و صدا روی ۱ تا ۳.",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                        )
                    }
                }
            } else {
                val locName = DowBoard.nameFor(current.locationId, strings.isPersian)
                val itemName = DowContent.itemById(current.keptItemId)?.let {
                    if (strings.isPersian) it.nameFa else it.name
                } ?: current.keptItemId
                val danger = current.zombieLured

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onInspectLocation(current.locationId) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Tactile 6-sided Noise Die Pip Visual
                    DowNoiseDieFaceCanvas(
                        value = current.dieValue,
                        zombieLured = danger,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dow_noise_die_pip_face"),
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = strings.t(
                                    "NOISE DIE ROLLED ${current.dieValue}",
                                    "عدد تاس سر و صدا: ${strings.digit(current.dieValue)}",
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.4.sp,
                                ),
                                color = DeadOfWinterPalette.WeatheredInk,
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (danger) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.MoraleSafeJade,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = if (danger) Icons.Default.Warning else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = IvoryCardSurface,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = if (danger) {
                                            strings.t("WALKER LURED +1", "جذب زامبی ۱+")
                                        } else {
                                            strings.t("QUIET", "بی‌صدا")
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                        ),
                                        color = IvoryCardSurface,
                                    )
                                }
                            }
                        }
                        Text(
                            text = strings.t(
                                "${current.playerName} scavenged $itemName at $locName",
                                "${current.playerName} آیتم $itemName را در $locName یافت",
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = DeadOfWinterPalette.WeatheredInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = if (current.noiseTokensUsed > 0) DeadOfWinterPalette.NoiseAmber else DeadOfWinterPalette.WeatheredInkMuted,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = strings.t(
                                    "Round ${current.round} · Noise tokens used: ${current.noiseTokensUsed}",
                                    "دور ${strings.digit(current.round)} · ژتون سر و صدا: ${strings.digit(current.noiseTokensUsed)}",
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
}

@Composable
private fun DowNoiseDieFaceCanvas(
    value: Int,
    zombieLured: Boolean,
    modifier: Modifier = Modifier,
) {
    val faceColor = if (zombieLured) DeadOfWinterPalette.CrisisHeaderCrimson else DeadOfWinterPalette.ActionDieIvory
    val borderColor = if (zombieLured) BurnishedGoldBright else DeadOfWinterPalette.ActionDieBorder
    val pipColor = if (zombieLured) IvoryCardSurface else DeadOfWinterPalette.ActionDiePip

    Surface(
        modifier = modifier.shadow(4.dp, RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        color = faceColor,
        border = BorderStroke(1.8.dp, borderColor),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val r = (minOf(w, h) * 0.095f)
            val c = Offset(w * 0.5f, h * 0.5f)
            val tl = Offset(w * 0.27f, h * 0.27f)
            val tr = Offset(w * 0.73f, h * 0.27f)
            val ml = Offset(w * 0.27f, h * 0.50f)
            val mr = Offset(w * 0.73f, h * 0.50f)
            val bl = Offset(w * 0.27f, h * 0.73f)
            val br = Offset(w * 0.73f, h * 0.73f)

            val pips = when (value.coerceIn(1, 6)) {
                1 -> listOf(c)
                2 -> listOf(tl, br)
                3 -> listOf(tl, c, br)
                4 -> listOf(tl, tr, bl, br)
                5 -> listOf(tl, tr, c, bl, br)
                else -> listOf(tl, tr, ml, mr, bl, br)
            }
            pips.forEach { pos ->
                drawCircle(color = pipColor, radius = r, center = pos)
            }
        }
    }
}

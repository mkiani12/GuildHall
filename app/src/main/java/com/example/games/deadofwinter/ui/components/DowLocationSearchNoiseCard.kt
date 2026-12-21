package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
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
import com.example.games.deadofwinter.model.DowSearchRequests
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Colony Hub Location Search & Noise Die Roll Console:
 * - Lets players search any outer location where they have a living survivor stationed, drawing cards
 *   from that location's location-specific [DowLocationState.itemDeck] with Quiet / +1 / +2 Noise options.
 * - Displays the live 6-sided physical **Noise Die Roll Outcome** directly inside the Colony Hub,
 *   showing the rolled pip face (`1..6`), scavenged item, location searched, and whether a zombie
 *   was lured to the location entrance.
 * - After a resolved search, offers free repeat draws at the same outskirt location (four draws
 *   total per turn, +1 noise per repeat) and a tappable parchment hint explaining noise tokens.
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
    /**
     * Free repeat draw after a resolved search. Defaults to routing through the legacy two-argument
     * callback with [DowSearchRequests.REPEAT_NOISE_SENTINEL], so existing call sites get the
     * repeat behaviour without changes; they can override it to call the view model directly.
     */
    onRepeatSearchAtLocation: (survivorId: String) -> Unit = { survivorId ->
        onSearchAtLocation(survivorId, DowSearchRequests.REPEAT_NOISE_SENTINEL)
    },
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    var noiseBoost by remember { mutableIntStateOf(0) }
    var noiseHintExpanded by remember { mutableStateOf(false) }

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
    // A status popover belongs to the location that was on screen when it opened.
    LaunchedEffect(activeLocationId) { noiseHintExpanded = false }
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
    // Total draws (first die-spending search + free repeats) already used at this player/location
    // this turn; null until the first search starts.
    val totalSearchDraws = if (viewer != null && activeLocationId != null) {
        DowEngine.searchDrawsUsedThisTurn(state, viewer.id, activeLocationId)
    } else {
        null
    }
    val atRepeatCap = (totalSearchDraws ?: 0) >= DowSearchRequests.MAX_DRAWS_PER_LOCATION
    val canRepeatNow = isMyTurn &&
        state.phaseEnum() == DowPhase.PLAYER_TURNS &&
        state.pendingSearch == null &&
        activeSearcher != null &&
        activeLocState != null &&
        activeLocState.itemDeck.isNotEmpty() &&
        totalSearchDraws != null &&
        !atRepeatCap
    val canSearchNow = totalSearchDraws == null &&
        isMyTurn &&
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

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                // Printed scarcity is part of the search decision here, so it sits
                                // beside the live noise badge instead of only in the atlas.
                                DowScarcityBadge(
                                    locationId = activeLocDef.id,
                                    strings = strings,
                                    diameter = 18.dp,
                                )
                                DowAnimatedNoiseBadge(noise = activeLocState.noise, strings = strings)
                            }
                        }

                        // Noise Boost Selector (Quiet 0 / +1 Noise / +2 Noise)
                        // Tapping the already-selected chip (or the ? affordance) opens the noise
                        // status popover without disturbing chip visuals or selection behaviour.
                        Box(modifier = Modifier.fillMaxWidth()) {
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
                                            if (selected || totalSearchDraws != null) {
                                                // After the first search the chips are status-only:
                                                // repeats always add exactly +1 noise.
                                                noiseHintExpanded = true
                                            } else {
                                                noiseBoost = n
                                            }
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
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .clip(CircleShape)
                                        .clickable(role = Role.Button) {
                                            haptics.cardTap()
                                            noiseHintExpanded = !noiseHintExpanded
                                        }
                                        .testTag("dow_status_hint_search_noise"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        modifier = Modifier.size(26.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.82f),
                                        border = BorderStroke(1.1.dp, BurnishedGold.copy(alpha = 0.75f)),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                                contentDescription = strings.t("Noise help", "راهنمای سر و صدا"),
                                                tint = BurnishedGold,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            if (noiseHintExpanded) {
                                DowNoiseStatusHintPopover(
                                    strings = strings,
                                    locationName = locName,
                                    locationNoise = activeLocState.noise,
                                    selectedNoise = clampedNoise,
                                    totalSearchDraws = totalSearchDraws,
                                    lastNoiseTokensUsed = state.lastNoiseDieRoll
                                        ?.takeIf { it.locationId == activeLocationId }
                                        ?.noiseTokensUsed,
                                    onDismiss = { noiseHintExpanded = false },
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

                        // Repeat draws are only offered after the pending keep/return search has
                        // resolved; the engine rejects a fifth draw at the same location.
                        if (totalSearchDraws != null && state.pendingSearch == null) {
                            val drawsUsed = totalSearchDraws
                            val nextDraw = (drawsUsed + 1).coerceAtMost(DowSearchRequests.MAX_DRAWS_PER_LOCATION)
                            val noiseAtCap = activeLocState.noise >= 3
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dow_hub_search_repeat_panel"),
                                shape = RoundedCornerShape(10.dp),
                                color = DeadOfWinterPalette.NoiseAmber.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, DeadOfWinterPalette.NoiseAmber.copy(alpha = 0.55f)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.GraphicEq,
                                            contentDescription = null,
                                            tint = DeadOfWinterPalette.NoiseAmber,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = strings.t(
                                                "Search under way here — $drawsUsed of ${DowSearchRequests.MAX_DRAWS_PER_LOCATION} draws used.",
                                                "جستجو در این مکان — ${strings.digit(drawsUsed)} از ${strings.digit(DowSearchRequests.MAX_DRAWS_PER_LOCATION)} کشیدن استفاده شد.",
                                            ),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = DeadOfWinterPalette.WeatheredInk,
                                        )
                                    }
                                    Text(
                                        text = if (noiseAtCap) {
                                            strings.t(
                                                "Noise is at 3/3 here; a repeat draw adds no new token.",
                                                "سر و صدا اینجا ۳ از ۳ است؛ کشیدن تکراری ژتون جدیدی اضافه نمی‌کند.",
                                            )
                                        } else {
                                            strings.t(
                                                "+1 Noise token at $locName (lures a zombie during the Colony Phase).",
                                                "۱+ ژتون سر و صدا در $locName (در فاز کلنی یک زامبی جذب می‌کند).",
                                            )
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeadOfWinterPalette.WeatheredInkMuted,
                                    )
                                    Button(
                                        onClick = {
                                            haptics.milestoneConfirm()
                                            onRepeatSearchAtLocation(activeSearcher.instanceId)
                                        },
                                        enabled = canRepeatNow && !atRepeatCap,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("dow_hub_search_repeat_btn"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = DeadOfWinterPalette.NoiseAmber,
                                            contentColor = DeadOfWinterPalette.WeatheredInk,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    ) {
                                        Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (atRepeatCap) {
                                                strings.t(
                                                    "Search cap reached (${DowSearchRequests.MAX_DRAWS_PER_LOCATION} of ${DowSearchRequests.MAX_DRAWS_PER_LOCATION})",
                                                    "سقف جستجو پر شد (${strings.digit(DowSearchRequests.MAX_DRAWS_PER_LOCATION)} از ${strings.digit(DowSearchRequests.MAX_DRAWS_PER_LOCATION)})",
                                                )
                                            } else {
                                                strings.t(
                                                    "Draw another (adds noise, $nextDraw of ${DowSearchRequests.MAX_DRAWS_PER_LOCATION})",
                                                    "یک کارت دیگر بکشید (سر و صدا، ${strings.digit(nextDraw)} از ${strings.digit(DowSearchRequests.MAX_DRAWS_PER_LOCATION)})",
                                                )
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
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
                onNoiseStatusHint = if (activeSearcher != null && activeLocState != null) {
                    { noiseHintExpanded = true }
                } else {
                    null
                },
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
    /** When non-null, the "noise tokens used" status line becomes the status-hint trigger. */
    onNoiseStatusHint: (() -> Unit)? = null,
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
                        val hintAction = onNoiseStatusHint
                        Row(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                                .then(
                                    if (hintAction != null) {
                                        Modifier
                                            .clickable { hintAction() }
                                            .testTag("dow_status_hint_search_noise_indicator")
                                    } else {
                                        Modifier
                                    },
                                ),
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

/**
 * Compact parchment popover for the noise status chips/indicator. Same interaction pattern as
 * [com.example.games.deadofwinter.ui.components.DowHelpTip]: a focusable [Popup] that dismisses on
 * outside tap, with a 160 ms fade + scale entrance and no layout shift.
 */
@Composable
private fun DowNoiseStatusHintPopover(
    strings: DowStrings,
    locationName: String,
    locationNoise: Int,
    selectedNoise: Int,
    totalSearchDraws: Int?,
    lastNoiseTokensUsed: Int?,
    onDismiss: () -> Unit,
) {
    val positionProvider = remember {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val x = anchorBounds.left
                    .coerceAtMost(windowSize.width - popupContentSize.width)
                    .coerceAtLeast(0)
                val below = anchorBounds.bottom + 8
                val y = if (below + popupContentSize.height <= windowSize.height) {
                    below
                } else {
                    (anchorBounds.top - popupContentSize.height - 8).coerceAtLeast(0)
                }
                return IntOffset(x, y)
            }
        }
    }
    val repeatInProgress = totalSearchDraws != null
    val nextNoiseAdd = when {
        repeatInProgress -> if (locationNoise >= 3) 0 else 1
        else -> selectedNoise
    }
    val nextNoiseTotal = (locationNoise + nextNoiseAdd).coerceAtMost(3)
    val repeatSuffixEn = totalSearchDraws?.let {
        " Repeat draws used here: $it of ${DowSearchRequests.MAX_DRAWS_PER_LOCATION}."
    }.orEmpty()
    val repeatSuffixFa = totalSearchDraws?.let {
        " کشیدن‌های تکراری اینجا: ${strings.digit(it)} از ${strings.digit(DowSearchRequests.MAX_DRAWS_PER_LOCATION)}."
    }.orEmpty()
    val lastRollSuffixEn = lastNoiseTokensUsed?.let {
        " The last resolved search here used $it noise token(s)."
    }.orEmpty()
    val lastRollSuffixFa = lastNoiseTokensUsed?.let {
        " آخرین جستجوی حل‌شده اینجا ${strings.digit(it)} ژتون سر و صدا مصرف کرد."
    }.orEmpty()

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        var appeared by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { appeared = true }
        AnimatedVisibility(
            visible = appeared,
            enter = fadeIn(tween(durationMillis = 160)) +
                scaleIn(initialScale = 0.96f, animationSpec = tween(durationMillis = 160)),
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(min = 230.dp, max = 310.dp)
                    .testTag("dow_status_hint_popover_search_noise"),
                shape = RoundedCornerShape(14.dp),
                color = DeadOfWinterPalette.SnowdriftPaper,
                border = BorderStroke(1.4.dp, BurnishedGold),
                shadowElevation = 10.dp,
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .background(DeadOfWinterPalette.CrossroadsHeaderAmber, CircleShape)
                                .border(1.dp, BurnishedGold, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = null,
                                tint = DeadOfWinterPalette.SnowdriftPaper,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                        Text(
                            text = strings.t("Noise tokens", "ژتون‌های سر و صدا"),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.4.sp,
                            ),
                            color = DeadOfWinterPalette.CrossroadsHeaderAmber,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { onDismiss() }
                                .testTag("dow_status_hint_popover_search_noise_close"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                modifier = Modifier.size(28.dp),
                                shape = CircleShape,
                                color = DeadOfWinterPalette.SnowdriftPaperEdge,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = strings.close,
                                        tint = DeadOfWinterPalette.WeatheredInkMuted,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = strings.t(
                            "Noise is a status effect: during the Colony Phase each noise token at a " +
                                "location lures one zombie there, then the tokens clear. Deeper searches " +
                                "add more — the next draw adds $nextNoiseAdd now, and every repeat " +
                                "draw adds +1. $locationName holds $locationNoise of 3; this search " +
                                "would leave $nextNoiseTotal of 3.$lastRollSuffixEn$repeatSuffixEn",
                            "سر و صدا یک اثر وضعیت است: در فاز کلنی هر ژتون سر و صدا یک زامبی به آن مکان " +
                                "می‌کشاند و سپس ژتون‌ها پاک می‌شوند. جستجوهای عمیق‌تر بیشتر اضافه می‌کنند — " +
                                "کشیدن بعدی اکنون ${strings.digit(nextNoiseAdd)} اضافه می‌کند و هر کشیدن " +
                                "تکراری ۱+ می‌آورد. $locationName اکنون ${strings.digit(locationNoise)} از " +
                                "${strings.digit(3)} سر و صدا دارد؛ این جستجو ${strings.digit(nextNoiseTotal)} " +
                                "از ${strings.digit(3)} باقی می‌گذارد.$lastRollSuffixFa$repeatSuffixFa",
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                        color = DeadOfWinterPalette.WeatheredInk,
                        textAlign = TextAlign.Start,
                    )
                    Text(
                        text = strings.t("Tap outside to close.", "برای بستن بیرون را لمس کنید."),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = DeadOfWinterPalette.WeatheredInkMuted,
                    )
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

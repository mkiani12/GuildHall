package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import com.example.core.profile.PixelAvatarImage
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowDiceSystem
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAbilityKind
import com.example.games.deadofwinter.model.DowDieInstance
import com.example.games.deadofwinter.engine.DowDieSymbol
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorDef
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.model.DowSymbol
import com.example.games.deadofwinter.ui.DowMotion
import com.example.games.deadofwinter.ui.DowPaperStock
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.ui.DowType
import com.example.games.deadofwinter.ui.dowLift
import com.example.games.deadofwinter.ui.dowPress
import com.example.games.deadofwinter.ui.dowReveal
import com.example.games.deadofwinter.ui.dowShake
import com.example.games.deadofwinter.ui.dowStagger
import com.example.games.deadofwinter.viewmodel.DowUiState
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

/*
 * THE FROSTLINE LEDGER — persistent match chrome.
 *
 * HUD: 48dp compact / 56dp expanded; community resources with one home for the morale rail (the
 * board), a round instrument, a pinned objective, one crisis badge, the player roster and one
 * overflow "field desk". No 5.4sp labels, no 30dp HUD buttons, no duplicate morale bar.
 *
 * Deck: 88dp compact (40dp survivor/dice band + 48dp action band), 72dp one-row on wide tablets,
 * and a taller portrait composition. All primary actions are visible; the dice tray is the only
 * horizontally scrollable object. Disabled actions stay legible and explain themselves on tap.
 *
 * Motion: 90ms press, a 380ms die tumble with diminishing bounces, a 240ms wound flash, and a 3s
 * ink stamp for disabled reasons. Reduced motion removes every transform and keeps the label.
 */

// ===========================================================================
// Public HUD
// ===========================================================================

@Composable
fun DowGameHud(
    uiState: DowUiState,
    strings: DowStrings,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenLog: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRoster: () -> Unit,
    onOpenCrisis: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = uiState.gameState ?: return
    val objective = state.mainObjective()
    val crisis = state.currentCrisis()
    val active = state.activePlayer()
    val crisisScore = DowEngine.crisisScore(state)
    val crisisNeeded = DowEngine.crisisNeeded(state)
    val isViewingTurn = active != null && !active.isBot && uiState.viewingPlayerId == active.id

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(DowTokens.TableWood, DowTokens.Table)))
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            ),
    ) {
        val availableWidth = maxWidth
        val expanded = availableWidth >= 900.dp
        // The HUD keeps only the turn/phase chip, round, crisis, roster and menu; morale, food,
        // waste, care and the objective have one home on the colony plan. This lets a phone keep
        // a single 48dp row and the board its height budget. Large text on a narrow screen still
        // gets a second row so no control is clipped.
        val largeText = LocalDensity.current.fontScale >= 1.75f
        val twoRow = largeText && availableWidth < 480.dp
        val hudHeight = if (expanded) 56.dp else 48.dp
        val side = when {
            availableWidth >= 1100.dp -> 24.dp
            expanded -> 12.dp
            else -> 8.dp
        }
        val gap = if (expanded) 6.dp else 4.dp

        ChromeTexture(edge = ChromeEdge.TOP, modifier = Modifier.matchParentSize())

        if (twoRow) {
            PortraitHudRows(
                state = state,
                strings = strings,
                objectiveTitle = if (strings.isPersian) objective.titleFa else objective.titleEn,
                crisis = crisis,
                crisisScore = crisisScore,
                crisisNeeded = crisisNeeded,
                hudHeight = hudHeight,
                soundEnabled = soundEnabled,
                onToggleSound = onToggleSound,
                onOpenStats = onOpenStats,
                onOpenLog = onOpenLog,
                onOpenRules = onOpenRules,
                onOpenArchive = onOpenArchive,
                onOpenSettings = onOpenSettings,
                onOpenRoster = onOpenRoster,
                onOpenCrisis = onOpenCrisis,
                onExit = onExit,
                side = side,
                gap = gap,
                activePlayerId = active?.id,
                isViewingTurn = isViewingTurn,
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = hudHeight)
                    .padding(horizontal = side),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                HudPlateButton(
                    description = strings.t("Leave", "خروج"),
                    testTag = "dow_hud_exit",
                    height = hudHeight,
                    draw = { drawCloseGlyph(DowTokens.Bone.copy(alpha = 0.82f)) },
                    onClick = onExit,
                )
                if (expanded) {
                    ColonySign(
                        title = strings.colony,
                        subtitle = if (strings.isPersian) objective.titleFa else objective.titleEn,
                        width = 150.dp,
                        height = hudHeight,
                        strings = strings,
                    )
                }
                TurnPhaseChip(
                    state = state,
                    strings = strings,
                    isViewingTurn = isViewingTurn,
                    height = hudHeight,
                    modifier = Modifier.weight(1f),
                )
                RoundInstrument(
                    strings = strings,
                    round = state.round,
                    maxRounds = state.maxRounds,
                    width = if (expanded) 52.dp else if (availableWidth >= 600.dp) 44.dp else 40.dp,
                    height = hudHeight,
                )
                if (crisis != null) {
                    CrisisBadge(
                        strings = strings,
                        title = if (strings.isPersian) crisis.titleFa else crisis.titleEn,
                        score = crisisScore,
                        needed = crisisNeeded,
                        width = if (expanded) 92.dp else if (largeText) 96.dp else if (availableWidth >= 600.dp) 76.dp else 68.dp,
                        height = hudHeight,
                        onClick = onOpenCrisis,
                    )
                }
                if (availableWidth >= 600.dp) {
                    RosterMini(
                        players = state.players,
                        activePlayerId = active?.id,
                        strings = strings,
                        maxAvatars = if (expanded) 5 else 4,
                        height = hudHeight,
                        onClick = onOpenRoster,
                    )
                }
                HudOverflowButton(
                    strings = strings,
                    height = hudHeight,
                    soundEnabled = soundEnabled,
                    round = state.round,
                    maxRounds = state.maxRounds,
                    onToggleSound = onToggleSound,
                    onOpenRoster = onOpenRoster,
                    onOpenStats = onOpenStats,
                    onOpenLog = onOpenLog,
                    onOpenRules = onOpenRules,
                    onOpenArchive = onOpenArchive,
                    onOpenSettings = onOpenSettings,
                )
            }
        }
    }
}

@Composable
private fun PortraitHudRows(
    state: DowGameState,
    strings: DowStrings,
    objectiveTitle: String,
    crisis: com.example.games.deadofwinter.model.DowCrisisDef?,
    crisisScore: Int,
    crisisNeeded: Int,
    hudHeight: Dp,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenLog: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRoster: () -> Unit,
    onOpenCrisis: () -> Unit,
    onExit: () -> Unit,
    side: Dp,
    gap: Dp,
    activePlayerId: String?,
    isViewingTurn: Boolean,
) {
    Column(Modifier.fillMaxWidth()) {
        val largeText = LocalDensity.current.fontScale >= 1.75f
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = hudHeight)
                .padding(horizontal = side),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            HudPlateButton(
                description = strings.t("Leave", "خروج"),
                testTag = "dow_hud_exit",
                height = hudHeight,
                draw = { drawCloseGlyph(DowTokens.Bone.copy(alpha = 0.82f)) },
                onClick = onExit,
            )
            ColonySign(
                title = strings.colony,
                subtitle = objectiveTitle,
                width = 0.dp,
                height = hudHeight,
                strings = strings,
                modifier = Modifier.weight(1f),
            )
            RoundInstrument(
                strings = strings,
                round = state.round,
                maxRounds = state.maxRounds,
                width = 44.dp,
                height = hudHeight,
            )
            if (crisis != null) {
                CrisisBadge(
                    strings = strings,
                    title = if (strings.isPersian) crisis.titleFa else crisis.titleEn,
                    score = crisisScore,
                    needed = crisisNeeded,
                    width = if (largeText) 92.dp else 76.dp,
                    height = hudHeight,
                    onClick = onOpenCrisis,
                )
            }
            HudOverflowButton(
                strings = strings,
                height = hudHeight,
                soundEnabled = soundEnabled,
                round = state.round,
                maxRounds = state.maxRounds,
                onToggleSound = onToggleSound,
                onOpenRoster = onOpenRoster,
                onOpenStats = onOpenStats,
                onOpenLog = onOpenLog,
                onOpenRules = onOpenRules,
                onOpenArchive = onOpenArchive,
                onOpenSettings = onOpenSettings,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = side, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            TurnPhaseChip(
                state = state,
                strings = strings,
                isViewingTurn = isViewingTurn,
                height = 44.dp,
                modifier = Modifier.weight(1f),
            )
            RosterMini(
                players = state.players,
                activePlayerId = activePlayerId,
                strings = strings,
                maxAvatars = 3,
                height = 44.dp,
                onClick = onOpenRoster,
            )
        }
    }
}

@Composable
private fun TurnPhaseChip(
    state: DowGameState,
    strings: DowStrings,
    isViewingTurn: Boolean,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val active = state.activePlayer()
    val phase = state.phaseEnum()
    val title = when {
        phase == DowPhase.GAME_OVER -> strings.gameOver
        phase == DowPhase.COLONY_PHASE -> strings.colonyPhase
        active == null -> strings.t("No active player", "بازیکن فعالی نیست")
        active.isBot -> strings.t("Bot turn", "نوبت ربات")
        else -> active.name
    }
    val status = when {
        phase == DowPhase.GAME_OVER -> strings.t("The story has ended", "داستان پایان یافته است")
        phase == DowPhase.COLONY_PHASE -> strings.t("Resolve the night", "شب را حل کنید")
        active?.isBot == true -> strings.t("Thinking", "در حال فکر")
        isViewingTurn -> strings.yourTurn
        else -> strings.t("Waiting", "در انتظار")
    }
    Column(
        modifier = modifier
            .heightIn(min = height)
            .padding(horizontal = 2.dp)
            .testTag("dow_hud_turn"),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            title,
            color = DowTokens.Bone,
            style = DowType.objectName(strings.isPersian),
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            status,
            color = if (isViewingTurn) DowTokens.Hazard else DowTokens.Parchment.copy(alpha = 0.68f),
            style = DowType.label(strings.isPersian),
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ===========================================================================
// Public deck
// ===========================================================================

@Composable
fun DowCommandDeck(
    state: DowGameState,
    strings: DowStrings,
    selectedSurvivorId: String?,
    selectedDieIndex: Int,
    isMyTurn: Boolean,
    canResolveColony: Boolean,
    onSelectSurvivor: (String) -> Unit,
    onSelectDie: (Int) -> Unit,
    onMove: () -> Unit,
    onSearch: () -> Unit,
    onAttack: () -> Unit,
    onBarricade: () -> Unit,
    onAbility: (String) -> Unit,
    onOpenHand: () -> Unit,
    onMore: () -> Unit,
    onEndTurn: () -> Unit,
    onResolveColony: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenRoster: (() -> Unit)? = null,
) {
    val active = state.activePlayer() ?: return
    val phase = state.phaseEnum()
    val survivor = active.survivorById(selectedSurvivorId)?.takeIf { !it.isDead }
        ?: active.livingSurvivors().firstOrNull()
    val survivorDef = survivor?.let { DowContent.survivorById(it.cardId) }
    val locationId = survivor?.locationId.orEmpty()
    val location = state.locations[locationId]
    val locationName = when {
        survivor == null -> strings.t("No survivor", "بدون بازمانده")
        locationId == DowBoard.COLONY_ID -> strings.colony
        locationId.isBlank() -> strings.t("On the road", "در راه")
        else -> DowBoard.nameFor(locationId, strings.isPersian)
    }
    val zombiesHere = if (locationId == DowBoard.COLONY_ID) {
        state.colony.entranceZombies.sum()
    } else {
        (location?.zombies ?: 0) + (location?.specialZombies ?: 0)
    }
    val enemiesHere = state.players.filter { it.id != active.id }.any { other ->
        other.livingSurvivors().any { it.locationId == locationId }
    }
    val banditsHere = location?.bandits ?: 0
    val attackReq = survivor?.let { DowEngine.effectiveAttack(state, active, it) } ?: 6
    val searchReq = survivor?.let { DowEngine.effectiveSearch(state, active, it) } ?: 6

    // Typed dice are the source of truth; legacy mirrors are only read through DowDiceSystem.
    val allDice = remember(active.id, active.dice, active.unusedDice, active.usedDice) {
        DowDiceSystem.legacyDice(active)
    }
    val unspentDice = allDice.filter { !it.spent }
    val spentDice = allDice.filter { it.spent }
    val selectedDie = unspentDice.getOrNull(selectedDieIndex)
        ?.takeIf { selectedDieIndex in unspentDice.indices }
    val bestRank = unspentDice.maxOfOrNull { it.rank } ?: 0
    val actionsAllowed = isMyTurn && phase == DowPhase.PLAYER_TURNS
    val turnLabel = when {
        phase == DowPhase.GAME_OVER -> strings.t("Story ends", "پایان داستان")
        phase == DowPhase.COLONY_PHASE -> strings.colonyPhase
        active.isBot -> strings.t("Bot", "ربات")
        isMyTurn -> strings.yourTurn
        else -> strings.t("Waiting", "در انتظار")
    }
    val phaseReason = when {
        phase == DowPhase.GAME_OVER -> strings.t("The story has ended.", "داستان پایان یافته است.")
        phase == DowPhase.COLONY_PHASE -> strings.t(
            "Resolve the colony phase first.",
            "ابتدا مرحله کلنی را حل کنید.",
        )
        active.isBot -> strings.t("The bot is acting.", "ربات در حال بازی است.")
        !isMyTurn -> strings.t("Not your turn.", "نوبت شما نیست.")
        else -> null
    }

    val moveAction = deckMoveAction(strings, actionsAllowed, phaseReason, survivor)
    val searchAction = deckSearchAction(
        strings = strings,
        allowed = actionsAllowed,
        phaseReason = phaseReason,
        survivor = survivor,
        locationId = locationId,
        location = location,
        searchReq = searchReq,
        selectedDie = selectedDie,
        bestRank = bestRank,
    )
    val attackAction = deckAttackAction(
        strings = strings,
        allowed = actionsAllowed,
        phaseReason = phaseReason,
        survivor = survivor,
        hasTarget = zombiesHere > 0 || banditsHere > 0 || enemiesHere,
        attackReq = attackReq,
        selectedDie = selectedDie,
        bestRank = bestRank,
    )
    val barricadeAction = deckBarricadeAction(
        strings = strings,
        allowed = actionsAllowed,
        phaseReason = phaseReason,
        survivor = survivor,
        locationId = locationId,
        location = location,
        autoColonyDoor = if (locationId == DowBoard.COLONY_ID) DowEngine.nextBarricadeDoor(state) else null,
        hasSpace = hasBarricadeSpace(state, locationId, location),
        hasDie = unspentDice.isNotEmpty(),
        selectedDie = selectedDie,
        bestRank = bestRank,
    )
    val abilityAction = deckAbilityAction(
        strings = strings,
        allowed = actionsAllowed,
        phaseReason = phaseReason,
        survivor = survivor,
        def = survivorDef,
        selectedDie = selectedDie,
        bestRank = bestRank,
    )
    val itemAction = deckItemAction(strings, actionsAllowed, phaseReason, active, survivor)
    val moreAction = DeckAction(
        key = "more",
        label = strings.t("More", "بیشتر"),
        description = strings.t("More actions", "کنش‌های بیشتر"),
        glyph = null,
        enabled = actionsAllowed,
        reason = phaseReason,
        requirement = null,
        requirementMet = null,
    )
    val allSpecs = listOf(
        moveAction,
        searchAction,
        attackAction,
        barricadeAction,
        abilityAction,
        itemAction,
        moreAction,
    )
    // At 1.5x and above the four most-used actions stay on the deck and the rest move into the
    // More sheet, which is a 48dp list. This keeps a usable board instead of a 250dp portrait deck.
    val largeText = LocalDensity.current.fontScale >= 1.5f
    val specs = if (largeText) {
        listOf(moveAction, searchAction, attackAction, moreAction)
    } else {
        allSpecs
    }

    val rollToken = remember(active.id, state.round, phase, allDice) {
        val ranks = allDice.joinToString(",") { "${it.kindId}:${it.rank}" }
        "${active.id}:${state.round}:${phase.name}:$ranks"
    }

    var disabledReason by remember { mutableStateOf<String?>(null) }
    var shakeTick by remember { mutableIntStateOf(0) }
    var confirmEndTurn by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(disabledReason) {
        val shown = disabledReason ?: return@LaunchedEffect
        delay(3000)
        if (disabledReason == shown) disabledReason = null
    }
    LaunchedEffect(confirmEndTurn) {
        if (confirmEndTurn) {
            delay(6000)
            confirmEndTurn = false
        }
    }
    LaunchedEffect(isMyTurn, phase, state.activePlayerIndex) {
        confirmEndTurn = false
    }

    fun report(action: DeckAction) {
        if (action.enabled) {
            when (action.key) {
                "move" -> onMove()
                "search" -> onSearch()
                "attack" -> onAttack()
                "barricade" -> onBarricade()
                "ability" -> survivor?.let { onAbility(it.instanceId) }
                "item" -> onOpenHand()
                "more" -> onMore()
            }
        } else {
            disabledReason = action.reason ?: strings.t("Not available.", "در دسترس نیست.")
            if (action.requirement != null) shakeTick++
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(DowTokens.TableWood, DowTokens.Table)))
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
            ),
    ) {
        val expanded = maxWidth >= 1100.dp
        val portrait = maxWidth < 600.dp && maxHeight > maxWidth
        val side = if (maxWidth >= 900.dp) 24.dp else 8.dp
        val gap = if (expanded) 8.dp else 4.dp
        val standeeSize = if (expanded) 48.dp else if (maxWidth >= 600.dp) 44.dp else 40.dp

        ChromeTexture(edge = ChromeEdge.BOTTOM, modifier = Modifier.matchParentSize())

        // Large text in landscape keeps the two-band compact deck: the portrait composition
        // would consume most of a 320dp-high screen and leave no board at all.
        if (portrait) {
            PortraitDeck(
                active = active,
                survivor = survivor,
                survivorDef = survivorDef,
                turnLabel = turnLabel,
                locationName = locationName,
                strings = strings,
                specs = specs,
                onReport = ::report,
                onSelectSurvivor = onSelectSurvivor,
                onSelectDie = onSelectDie,
                selectedDie = selectedDie,
                selectedDieIndex = selectedDieIndex,
                unspentDice = unspentDice,
                spentDice = spentDice,
                rollToken = rollToken,
                shakeTick = shakeTick,
                maxStandees = 4,
                onOpenRoster = onOpenRoster,
                phase = phase,
                isMyTurn = isMyTurn,
                canResolveColony = canResolveColony,
                confirmEndTurn = confirmEndTurn,
                unspentCount = unspentDice.size,
                onEndTurn = {
                    if (unspentDice.isNotEmpty()) confirmEndTurn = true else onEndTurn()
                },
                onConfirmEndTurn = {
                    confirmEndTurn = false
                    onEndTurn()
                },
                onCancelEndTurn = { confirmEndTurn = false },
                onResolveColony = onResolveColony,
                side = side,
                gap = gap,
            )
        } else if (expanded) {
            ExpandedDeckRow(
                active = active,
                survivor = survivor,
                survivorDef = survivorDef,
                turnLabel = turnLabel,
                locationName = locationName,
                strings = strings,
                specs = specs,
                onReport = ::report,
                onSelectSurvivor = onSelectSurvivor,
                onSelectDie = onSelectDie,
                selectedDieIndex = selectedDieIndex,
                selectedDie = selectedDie,
                unspentDice = unspentDice,
                spentDice = spentDice,
                rollToken = rollToken,
                shakeTick = shakeTick,
                standeeSize = standeeSize,
                maxStandees = if (maxWidth >= 1200.dp) 4 else 3,
                onOpenRoster = onOpenRoster,
                phase = phase,
                isMyTurn = isMyTurn,
                canResolveColony = canResolveColony,
                confirmEndTurn = confirmEndTurn,
                unspentCount = unspentDice.size,
                onEndTurn = {
                    if (unspentDice.isNotEmpty()) confirmEndTurn = true else onEndTurn()
                },
                onConfirmEndTurn = {
                    confirmEndTurn = false
                    onEndTurn()
                },
                onCancelEndTurn = { confirmEndTurn = false },
                onResolveColony = onResolveColony,
                side = side,
                gap = gap,
            )
        } else {
            CompactDeck(
                active = active,
                survivor = survivor,
                survivorDef = survivorDef,
                turnLabel = turnLabel,
                locationName = locationName,
                strings = strings,
                specs = specs,
                onReport = ::report,
                onSelectSurvivor = onSelectSurvivor,
                onSelectDie = onSelectDie,
                selectedDieIndex = selectedDieIndex,
                selectedDie = selectedDie,
                unspentDice = unspentDice,
                spentDice = spentDice,
                rollToken = rollToken,
                shakeTick = shakeTick,
                standeeSize = standeeSize,
                maxStandees = if (maxWidth >= 600.dp) 4 else 3,
                onOpenRoster = onOpenRoster,
                phase = phase,
                isMyTurn = isMyTurn,
                canResolveColony = canResolveColony,
                confirmEndTurn = confirmEndTurn,
                unspentCount = unspentDice.size,
                onEndTurn = {
                    if (unspentDice.isNotEmpty()) confirmEndTurn = true else onEndTurn()
                },
                onConfirmEndTurn = {
                    confirmEndTurn = false
                    onEndTurn()
                },
                onCancelEndTurn = { confirmEndTurn = false },
                onResolveColony = onResolveColony,
                side = side,
                gap = gap,
            )
        }

        disabledReason?.let { reason ->
            DisabledReasonStamp(
                text = reason,
                strings = strings,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-38).dp)
                    .zIndex(5f),
                onDismiss = { disabledReason = null },
            )
        }
    }
}

// ===========================================================================
// HUD parts
// ===========================================================================

private enum class ChromeEdge { TOP, BOTTOM }

@Composable
private fun ChromeTexture(edge: ChromeEdge, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        // Dark oak grain: a few deterministic long fibres, never per-frame noise.
        repeat(13) { index ->
            val y = h * ((index * 37 + 11) % 100) / 100f
            val x0 = w * ((index * 53 + 7) % 100) / 100f
            val x1 = (x0 + w * (0.18f + (index % 4) * 0.07f)).coerceAtMost(w)
            drawLine(
                DowTokens.TableEdge.copy(alpha = 0.16f),
                Offset(x0, y),
                Offset(x1, y),
                1f,
            )
        }
        // Snow at the join with the board.
        repeat(7) { index ->
            val x = w * ((index * 67 + 19) % 100) / 100f
            val y = if (edge == ChromeEdge.TOP) h - 2f else 2f
            drawCircle(DowTokens.Ice.copy(alpha = 0.12f), 1.1f + (index % 2), Offset(x, y))
        }
        if (edge == ChromeEdge.TOP) {
            drawRect(
                Brush.verticalGradient(
                    listOf(Color.Transparent, DowTokens.TableEdge.copy(alpha = 0.55f)),
                    startY = h * 0.62f,
                    endY = h,
                ),
            )
            drawLine(
                DowTokens.Brass.copy(alpha = 0.34f),
                Offset(0f, h - 0.5f),
                Offset(w, h - 0.5f),
                1f,
            )
        } else {
            drawLine(
                DowTokens.Brass.copy(alpha = 0.34f),
                Offset(0f, 0.5f),
                Offset(w, 0.5f),
                1f,
            )
            drawRect(
                Brush.verticalGradient(
                    listOf(DowTokens.TableEdge.copy(alpha = 0.55f), Color.Transparent),
                    startY = 0f,
                    endY = h * 0.30f,
                ),
            )
        }
    }
}

@Composable
private fun ColonySign(
    title: String,
    subtitle: String,
    width: Dp,
    height: Dp,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .then(if (width > 0.dp) Modifier.width(width) else Modifier)
            .heightIn(min = height)
            .padding(horizontal = 2.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            title.uppercase(),
            color = DowTokens.Bone,
            style = titleStyle(strings),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            subtitle.uppercase(),
            color = DowTokens.Parchment.copy(alpha = 0.68f),
            style = labelStyle(strings, size = 11.sp, lineHeight = 14.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ResourceRail(
    strings: DowStrings,
    morale: Int,
    food: Int,
    requiredFood: Int,
    waste: Int,
    inCare: Int,
    cellWidth: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .heightIn(min = height)
            .clip(RoundedCornerShape(4.dp))
            .background(DowTokens.Parchment.copy(alpha = 0.035f))
            .border(1.dp, DowTokens.Brass.copy(alpha = 0.18f), RoundedCornerShape(4.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ResourceCell(
            glyph = DowGlyph.BELL,
            label = strings.morale,
            value = morale,
            accent = DowTokens.Brass,
            warning = morale <= 2,
            width = cellWidth,
            strings = strings,
            modifier = if (cellWidth > 0.dp) Modifier.width(cellWidth) else Modifier.weight(1f),
            semantics = "${strings.morale} ${strings.number(morale)}" +
                if (morale <= 2) ", ${strings.t("danger", "خطر")}" else "",
            testTag = "dow_hud_morale",
        )
        ResourceDivider()
        ResourceCell(
            glyph = DowGlyph.TIN,
            label = strings.food,
            value = food,
            accent = DowTokens.Moss,
            warning = food < requiredFood,
            width = cellWidth,
            strings = strings,
            modifier = if (cellWidth > 0.dp) Modifier.width(cellWidth) else Modifier.weight(1f),
            semantics = "${strings.food} ${strings.number(food)}, ${strings.needsFood(requiredFood)}",
            testTag = "dow_hud_food",
        )
        ResourceDivider()
        ResourceCell(
            glyph = DowGlyph.BUNDLE,
            label = strings.waste,
            value = waste,
            accent = DowTokens.Rust,
            warning = waste >= 10,
            width = cellWidth,
            strings = strings,
            modifier = if (cellWidth > 0.dp) Modifier.width(cellWidth) else Modifier.weight(1f),
            semantics = "${strings.waste} ${strings.number(waste)}" +
                if (waste >= 10) ", ${strings.moraleDelta(-waste / 10)}" else "",
            testTag = "dow_hud_waste",
        )
        ResourceDivider()
        ResourceCell(
            glyph = DowGlyph.BUST,
            label = strings.t("Care", "مراقبت"),
            value = inCare,
            accent = DowTokens.Frost,
            warning = false,
            width = cellWidth,
            strings = strings,
            modifier = if (cellWidth > 0.dp) Modifier.width(cellWidth) else Modifier.weight(1f),
            semantics = strings.inOurCareCount(inCare),
            testTag = "dow_hud_helpless",
        )
    }
}

@Composable
private fun ResourceDivider() {
    Box(
        Modifier
            .width(1.dp)
            .height(22.dp)
            .background(DowTokens.Parchment.copy(alpha = 0.10f)),
    )
}

@Composable
private fun ResourceCell(
    glyph: DowGlyph,
    label: String,
    value: Int,
    accent: Color,
    warning: Boolean,
    width: Dp,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    semantics: String,
    testTag: String,
) {
    Column(
        modifier = modifier
            .then(if (width > 0.dp) Modifier.width(width) else Modifier)
            .heightIn(min = 40.dp)
            .padding(horizontal = 3.dp, vertical = 2.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = semantics
            }
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label.uppercase(),
                color = DowTokens.Parchment.copy(alpha = 0.66f),
                style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            DowGlyphIcon(
                glyph = glyph,
                modifier = Modifier.size(13.dp),
                color = if (warning) DowTokens.Hazard else accent,
            )
            Spacer(Modifier.width(3.dp))
            TickingValue(
                valueKey = value,
                text = strings.number(value),
                style = valueStyle(strings, size = 15.sp, lineHeight = 17.sp),
                color = DowTokens.Bone,
            )
        }
        if (warning) {
            Box(
                Modifier
                    .width(14.dp)
                    .height(2.dp)
                    .background(DowTokens.Hazard, RoundedCornerShape(1.dp)),
            )
        }
    }
}

@Composable
private fun RoundInstrument(
    strings: DowStrings,
    round: Int,
    maxRounds: Int,
    width: Dp,
    height: Dp,
) {
    Column(
        modifier = Modifier
            .width(width)
            .heightIn(min = height)
            .semantics(mergeDescendants = true) {
                contentDescription = strings.roundsLeft(round, maxRounds)
            }
            .testTag("dow_hud_round"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            strings.round.uppercase(),
            color = DowTokens.Parchment.copy(alpha = 0.64f),
            style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
            maxLines = 1,
            softWrap = false,
        )
        TickingValue(
            valueKey = round,
            text = strings.ratio(round, maxRounds),
            style = valueStyle(strings, size = 13.sp, lineHeight = 15.sp),
            color = DowTokens.Bone,
        )
        if (maxRounds in 1..10) {
            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                repeat(maxRounds) { index ->
                    Box(
                        Modifier
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(
                                if (index < round) DowTokens.Brass else DowTokens.Parchment.copy(alpha = 0.18f),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ObjectiveInstrument(
    strings: DowStrings,
    progress: Int,
    target: Int,
    complete: Boolean,
    width: Dp,
    height: Dp,
    showLabel: Boolean,
) {
    Column(
        modifier = Modifier
            .width(width)
            .heightIn(min = height)
            .semantics(mergeDescendants = true) {
                contentDescription = "${strings.objective} ${strings.number(progress)} ${strings.t("of", "از")} ${strings.number(target)}"
                stateDescription = if (complete) strings.t("Met", "محقق شد") else strings.t("In progress", "در جریان")
            }
            .testTag("dow_hud_objective"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DowGlyphIcon(
                glyph = DowGlyph.PINNED_SHEET,
                modifier = Modifier.size(11.dp),
                color = if (complete) DowTokens.Moss else DowTokens.Parchment.copy(alpha = 0.62f),
            )
            Spacer(Modifier.width(2.dp))
            Text(
                if (showLabel) strings.objective.uppercase() else strings.goal.uppercase(),
                color = DowTokens.Parchment.copy(alpha = 0.66f),
                style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
        }
        TickingValue(
            valueKey = progress,
            text = strings.ratio(progress, target),
            style = valueStyle(strings, size = 13.sp, lineHeight = 15.sp),
            color = if (complete) DowTokens.Bone else DowTokens.ParchmentLight,
        )
        Box(
            Modifier
                .fillMaxWidth(0.86f)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(DowTokens.Parchment.copy(alpha = 0.14f)),
        ) {
            val fraction = if (target <= 0) 0f else (progress.toFloat() / target).coerceIn(0f, 1f)
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(if (complete) DowTokens.Moss else DowTokens.Hazard),
            )
        }
    }
}

@Composable
private fun CrisisBadge(
    strings: DowStrings,
    title: String,
    score: Int,
    needed: Int,
    width: Dp,
    height: Dp,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .width(width)
            .heightIn(min = height)
            .dowPress(source)
            .clip(RoundedCornerShape(3.dp))
            .background(DowTokens.Oxblood)
            .border(1.dp, DowTokens.Brass.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 5.dp, vertical = 3.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "${strings.crisis}: $title, ${strings.ratio(score, needed)}"
                role = Role.Button
            }
            .testTag("dow_hud_crisis"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        DowGlyphIcon(
            glyph = DowGlyph.RADIO_TOWER,
            modifier = Modifier.size(14.dp),
            color = DowTokens.Bone.copy(alpha = 0.9f),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                strings.crisis.uppercase(),
                color = DowTokens.Bone.copy(alpha = 0.82f),
                style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
            Text(
                strings.ratio(score, needed),
                color = if (score >= needed) DowTokens.Bone else DowTokens.Hazard,
                style = valueStyle(strings, size = 14.sp, lineHeight = 16.sp),
                fontWeight = stampWeight(strings),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun RosterMini(
    players: List<DowPlayerState>,
    activePlayerId: String?,
    strings: DowStrings,
    maxAvatars: Int,
    height: Dp,
    onClick: () -> Unit,
) {
    if (players.isEmpty()) return
    val shown = players.take(maxAvatars.coerceAtLeast(1))
    val overflow = (players.size - shown.size).coerceAtLeast(0)
    val avatar = 24.dp
    val step = 18.dp
    val countWidth = if (overflow > 0) 16.dp else 0.dp
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .width(avatar + step * (shown.size - 1).coerceAtLeast(0) + countWidth + 4.dp)
            .widthIn(min = 48.dp)
            .heightIn(min = height)
            .dowPress(source)
            .clip(RoundedCornerShape(4.dp))
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                val activeName = players.firstOrNull { it.id == activePlayerId }?.name
                contentDescription = buildString {
                    append(strings.survivors)
                    append(": ")
                    append(players.joinToString { it.name })
                    if (activeName != null) {
                        append(", ")
                        append(strings.t("$activeName active", "$activeName فعال"))
                    }
                }
                role = Role.Button
            }
            .testTag("dow_hud_roster"),
        contentAlignment = Alignment.CenterStart,
    ) {
        shown.forEachIndexed { index, player ->
            val active = player.id == activePlayerId
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = step * index)
                    .zIndex(if (active) 3f else 1f + index * 0.1f)
                    .size(if (active) 28.dp else avatar)
                    .clip(CircleShape)
                    .background(DowTokens.Table)
                    .border(
                        if (active) 2.dp else 1.dp,
                        if (active) DowTokens.Hazard else DowTokens.playerColor(player.colorIndex).copy(alpha = 0.85f),
                        CircleShape,
                    ),
            ) {
                PixelAvatarImage(
                    player.avatarId,
                    Modifier
                        .fillMaxSize()
                        .padding(2.dp)
                        .clip(CircleShape),
                )
            }
            if (active) {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = step * index + 2.dp, y = (-1).dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(DowTokens.Hazard),
                )
            }
        }
        if (overflow > 0) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(DowTokens.PaperIndex)
                    .border(1.dp, DowTokens.Ink.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    strings.number(overflow),
                    color = DowTokens.Ink,
                    style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
                    fontWeight = stampWeight(strings),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun HudOverflowButton(
    strings: DowStrings,
    height: Dp,
    soundEnabled: Boolean,
    round: Int,
    maxRounds: Int,
    onToggleSound: () -> Unit,
    onOpenRoster: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenLog: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val source = remember { MutableInteractionSource() }

    Box(contentAlignment = Alignment.Center) {
        HudPlateButton(
            description = strings.t("Menu", "منو"),
            testTag = "dow_hud_menu",
            height = height,
            active = open,
            draw = { drawMenuGlyph(DowTokens.Bone.copy(alpha = 0.82f)) },
            onClick = { open = !open },
        )
        if (open) {
            val yOffset = with(LocalDensity.current) { (height + 4.dp).roundToPx() }
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, yOffset),
                onDismissRequest = { open = false },
                properties = PopupProperties(focusable = true),
            ) {
                FieldDeskMenu(
                    strings = strings,
                    soundEnabled = soundEnabled,
                    round = round,
                    maxRounds = maxRounds,
                    onDismiss = { open = false },
                    onToggleSound = {
                        onToggleSound()
                        open = false
                    },
                    onOpenRoster = {
                        onOpenRoster()
                        open = false
                    },
                    onOpenStats = {
                        onOpenStats()
                        open = false
                    },
                    onOpenLog = {
                        onOpenLog()
                        open = false
                    },
                    onOpenRules = {
                        onOpenRules()
                        open = false
                    },
                    onOpenArchive = {
                        onOpenArchive()
                        open = false
                    },
                    onOpenSettings = {
                        onOpenSettings()
                        open = false
                    },
                )
            }
        }
    }
}

@Composable
private fun FieldDeskMenu(
    strings: DowStrings,
    soundEnabled: Boolean,
    round: Int,
    maxRounds: Int,
    onDismiss: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenRoster: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenLog: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    DowPaper(
        modifier = Modifier
            .width(288.dp)
            .dowReveal(visible = true),
        stock = DowPaperStock.INDEX,
        elevation = 12.dp,
        handlingSeed = round * 31 + 7,
        onClick = onDismiss,
    ) {
        Column(
            Modifier
                .heightIn(max = 240.dp)
                .verticalScroll(rememberScrollState())
                .padding(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(3.dp, 16.dp)
                        .background(DowTokens.Oxblood, RoundedCornerShape(1.dp)),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    strings.t("Field desk", "میز میدانی").uppercase(),
                    color = DowTokens.Ink,
                    style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
                    fontWeight = stampWeight(strings),
                    maxLines = 1,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "${strings.round.uppercase()} ${strings.ratio(round, maxRounds)}",
                    color = DowTokens.InkMuted,
                    style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(6.dp))
            MenuGridRow(
                left = MenuEntry(strings.survivors, DowGlyph.BUST, onOpenRoster),
                right = MenuEntry(strings.stats, DowGlyph.BELL, onOpenStats),
                strings = strings,
            )
            MenuGridRow(
                left = MenuEntry(strings.fieldRecord, DowGlyph.PINNED_SHEET, onOpenLog),
                right = MenuEntry(strings.rules, DowGlyph.SEAL, onOpenRules),
                strings = strings,
            )
            MenuGridRow(
                left = MenuEntry(strings.stories, DowGlyph.CROSSROADS, onOpenArchive),
                right = MenuEntry(strings.settings, DowGlyph.WRENCH, onOpenSettings),
                strings = strings,
            )
            SoundMenuRow(
                strings = strings,
                soundEnabled = soundEnabled,
                onToggleSound = onToggleSound,
            )
        }
    }
}

private data class MenuEntry(
    val label: String,
    val glyph: DowGlyph,
    val onClick: () -> Unit,
)

@Composable
private fun MenuGridRow(
    left: MenuEntry,
    right: MenuEntry,
    strings: DowStrings,
) {
    Row(Modifier.fillMaxWidth()) {
        MenuCell(left, strings, Modifier.weight(1f))
        Box(
            Modifier
                .width(1.dp)
                .height(40.dp)
                .background(DowTokens.Ink.copy(alpha = 0.10f)),
        )
        MenuCell(right, strings, Modifier.weight(1f))
    }
}

@Composable
private fun MenuCell(
    entry: MenuEntry,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .dowPress(source)
            .clip(RoundedCornerShape(3.dp))
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = entry.onClick,
            )
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .semantics { role = Role.Button },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DowGlyphIcon(
            glyph = entry.glyph,
            modifier = Modifier.size(15.dp),
            color = DowTokens.InkMuted,
        )
        Text(
            entry.label,
            color = DowTokens.Ink,
            style = labelStyle(strings, size = 11.sp, lineHeight = 14.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SoundMenuRow(
    strings: DowStrings,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .dowPress(source)
            .clip(RoundedCornerShape(3.dp))
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onToggleSound,
            )
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "${strings.t("Sound", "صدا")}: " +
                    if (soundEnabled) strings.t("on", "روشن") else strings.t("off", "خاموش")
                role = Role.Button
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            strings.t("Sound", "صدا"),
            color = DowTokens.Ink,
            style = labelStyle(strings, size = 11.sp, lineHeight = 14.sp),
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .clip(RoundedCornerShape(2.dp))
                .background(if (soundEnabled) DowTokens.Moss else DowTokens.Steel)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            Text(
                if (soundEnabled) strings.t("ON", "روشن") else strings.t("OFF", "خاموش"),
                color = DowTokens.Bone,
                style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
                fontWeight = stampWeight(strings),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HudPlateButton(
    description: String,
    testTag: String,
    height: Dp,
    draw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit,
    onClick: () -> Unit,
    active: Boolean = false,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .width(48.dp)
            .heightIn(min = height)
            .dowPress(source)
            .clip(RoundedCornerShape(4.dp))
            .background(
                when {
                    active -> DowTokens.Brass.copy(alpha = 0.26f)
                    pressed -> DowTokens.Parchment.copy(alpha = 0.14f)
                    else -> DowTokens.Parchment.copy(alpha = 0.05f)
                },
            )
            .border(
                1.dp,
                if (active) DowTokens.Brass.copy(alpha = 0.7f) else DowTokens.Brass.copy(alpha = 0.18f),
                RoundedCornerShape(4.dp),
            )
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(16.dp)) { draw() }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCloseGlyph(color: Color) {
    val w = size.width
    val h = size.height
    drawLine(color, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.78f), 2f, StrokeCap.Round)
    drawLine(color, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.22f, h * 0.78f), 2f, StrokeCap.Round)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMenuGlyph(color: Color) {
    val w = size.width
    val h = size.height
    repeat(3) { index ->
        drawCircle(color, w * 0.085f, Offset(w * 0.5f, h * (0.24f + index * 0.26f)))
    }
}

// ===========================================================================
// Deck compositions
// ===========================================================================

@Composable
private fun CompactDeck(
    active: DowPlayerState,
    survivor: DowSurvivorState?,
    survivorDef: DowSurvivorDef?,
    turnLabel: String,
    locationName: String,
    strings: DowStrings,
    specs: List<DeckAction>,
    onReport: (DeckAction) -> Unit,
    onSelectSurvivor: (String) -> Unit,
    onSelectDie: (Int) -> Unit,
    selectedDieIndex: Int,
    selectedDie: DowDieInstance?,
    unspentDice: List<DowDieInstance>,
    spentDice: List<DowDieInstance>,
    rollToken: String,
    shakeTick: Int,
    standeeSize: Dp,
    maxStandees: Int,
    onOpenRoster: (() -> Unit)?,
    phase: DowPhase,
    isMyTurn: Boolean,
    canResolveColony: Boolean,
    confirmEndTurn: Boolean,
    unspentCount: Int,
    onEndTurn: () -> Unit,
    onConfirmEndTurn: () -> Unit,
    onCancelEndTurn: () -> Unit,
    onResolveColony: () -> Unit,
    side: Dp,
    gap: Dp,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 88.dp)
            .padding(horizontal = side),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            PlayerToken(active = active, isMyTurn = isMyTurn, strings = strings, size = 24.dp)
            ActiveSurvivorBlock(
                survivor = survivor,
                def = survivorDef,
                playerColor = DowTokens.playerColor(active.colorIndex),
                turnLabel = turnLabel,
                locationName = locationName,
                strings = strings,
                standeeSize = standeeSize,
                textWidth = 72.dp,
                compact = true,
                onSelect = onSelectSurvivor,
            )
            SurvivorRail(
                survivors = active.survivors,
                selectedId = survivor?.instanceId,
                playerColor = DowTokens.playerColor(active.colorIndex),
                strings = strings,
                maxStandees = maxStandees,
                standeeSize = standeeSize,
                onSelect = onSelectSurvivor,
                onOverflow = onOpenRoster,
            )
            DiceTray(
                strings = strings,
                unspent = unspentDice,
                spent = spentDice,
                selectedIndex = selectedDieIndex,
                selectedDie = selectedDie,
                onSelectDie = onSelectDie,
                rollToken = rollToken,
                shakeTick = shakeTick,
                slotSize = 40.dp,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .drawBehind {
                    drawLine(
                        DowTokens.Brass.copy(alpha = 0.14f),
                        Offset(0f, 0f),
                        Offset(size.width, 0f),
                        1f,
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            if (confirmEndTurn) {
                EndTurnConfirmBar(
                    strings = strings,
                    unspentCount = unspentCount,
                    onConfirm = onConfirmEndTurn,
                    onCancel = onCancelEndTurn,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    specs.forEach { action ->
                        DeckActionButton(
                            action = action,
                            strings = strings,
                            modifier = Modifier.weight(1f),
                            onClick = { onReport(action) },
                        )
                    }
                }
                TurnButton(
                    strings = strings,
                    phase = phase,
                    isMyTurn = isMyTurn,
                    canResolveColony = canResolveColony,
                    unspentCount = unspentCount,
                    width = 76.dp,
                    onEndTurn = onEndTurn,
                    onResolveColony = onResolveColony,
                )
            }
        }
    }
}

@Composable
private fun ExpandedDeckRow(
    active: DowPlayerState,
    survivor: DowSurvivorState?,
    survivorDef: DowSurvivorDef?,
    turnLabel: String,
    locationName: String,
    strings: DowStrings,
    specs: List<DeckAction>,
    onReport: (DeckAction) -> Unit,
    onSelectSurvivor: (String) -> Unit,
    onSelectDie: (Int) -> Unit,
    selectedDieIndex: Int,
    selectedDie: DowDieInstance?,
    unspentDice: List<DowDieInstance>,
    spentDice: List<DowDieInstance>,
    rollToken: String,
    shakeTick: Int,
    standeeSize: Dp,
    maxStandees: Int,
    onOpenRoster: (() -> Unit)?,
    phase: DowPhase,
    isMyTurn: Boolean,
    canResolveColony: Boolean,
    confirmEndTurn: Boolean,
    unspentCount: Int,
    onEndTurn: () -> Unit,
    onConfirmEndTurn: () -> Unit,
    onCancelEndTurn: () -> Unit,
    onResolveColony: () -> Unit,
    side: Dp,
    gap: Dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .padding(horizontal = side, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        if (confirmEndTurn) {
            EndTurnConfirmBar(
                strings = strings,
                unspentCount = unspentCount,
                onConfirm = onConfirmEndTurn,
                onCancel = onCancelEndTurn,
                modifier = Modifier.weight(1f),
            )
            return@Row
        }
        PlayerToken(active = active, isMyTurn = isMyTurn, strings = strings, size = 32.dp)
        ActiveSurvivorBlock(
            survivor = survivor,
            def = survivorDef,
            playerColor = DowTokens.playerColor(active.colorIndex),
            turnLabel = turnLabel,
            locationName = locationName,
            strings = strings,
            standeeSize = standeeSize,
            textWidth = 92.dp,
            compact = false,
            onSelect = onSelectSurvivor,
        )
        SurvivorRail(
            survivors = active.survivors,
            selectedId = survivor?.instanceId,
            playerColor = DowTokens.playerColor(active.colorIndex),
            strings = strings,
            maxStandees = maxStandees,
            standeeSize = standeeSize,
            onSelect = onSelectSurvivor,
            onOverflow = onOpenRoster,
        )
        DiceTray(
            strings = strings,
            unspent = unspentDice,
            spent = spentDice,
            selectedIndex = selectedDieIndex,
            selectedDie = selectedDie,
            onSelectDie = onSelectDie,
            rollToken = rollToken,
            shakeTick = shakeTick,
            slotSize = 48.dp,
            modifier = Modifier.weight(1f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
            specs.forEach { action ->
                DeckActionButton(
                    action = action,
                    strings = strings,
                    modifier = Modifier.width(56.dp),
                    onClick = { onReport(action) },
                )
            }
        }
        TurnButton(
            strings = strings,
            phase = phase,
            isMyTurn = isMyTurn,
            canResolveColony = canResolveColony,
            unspentCount = unspentCount,
            width = 88.dp,
            onEndTurn = onEndTurn,
            onResolveColony = onResolveColony,
        )
    }
}

@Composable
private fun PortraitDeck(
    active: DowPlayerState,
    survivor: DowSurvivorState?,
    survivorDef: DowSurvivorDef?,
    turnLabel: String,
    locationName: String,
    strings: DowStrings,
    specs: List<DeckAction>,
    onReport: (DeckAction) -> Unit,
    onSelectSurvivor: (String) -> Unit,
    onSelectDie: (Int) -> Unit,
    selectedDieIndex: Int,
    selectedDie: DowDieInstance?,
    unspentDice: List<DowDieInstance>,
    spentDice: List<DowDieInstance>,
    rollToken: String,
    shakeTick: Int,
    maxStandees: Int,
    onOpenRoster: (() -> Unit)?,
    phase: DowPhase,
    isMyTurn: Boolean,
    canResolveColony: Boolean,
    confirmEndTurn: Boolean,
    unspentCount: Int,
    onEndTurn: () -> Unit,
    onConfirmEndTurn: () -> Unit,
    onCancelEndTurn: () -> Unit,
    onResolveColony: () -> Unit,
    side: Dp,
    gap: Dp,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 128.dp)
            .padding(horizontal = side, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Band 1: identity, selected survivor, the survivor rail and the dice tray.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            PlayerToken(active = active, isMyTurn = isMyTurn, strings = strings, size = 24.dp)
            ActiveSurvivorBlock(
                survivor = survivor,
                def = survivorDef,
                playerColor = DowTokens.playerColor(active.colorIndex),
                turnLabel = turnLabel,
                locationName = locationName,
                strings = strings,
                standeeSize = 40.dp,
                textWidth = 84.dp,
                compact = true,
                onSelect = onSelectSurvivor,
            )
            SurvivorRail(
                survivors = active.survivors,
                selectedId = survivor?.instanceId,
                playerColor = DowTokens.playerColor(active.colorIndex),
                strings = strings,
                maxStandees = maxStandees,
                standeeSize = 40.dp,
                onSelect = onSelectSurvivor,
                onOverflow = onOpenRoster,
            )
            DiceTray(
                strings = strings,
                unspent = unspentDice,
                spent = spentDice,
                selectedIndex = selectedDieIndex,
                selectedDie = selectedDie,
                onSelectDie = onSelectDie,
                rollToken = rollToken,
                shakeTick = shakeTick,
                slotSize = 40.dp,
                modifier = Modifier.weight(1f),
            )
        }
        if (confirmEndTurn) {
            EndTurnConfirmBar(
                strings = strings,
                unspentCount = unspentCount,
                onConfirm = onConfirmEndTurn,
                onCancel = onCancelEndTurn,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            // Band 2: the first four actions.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                specs.take(4).forEach { action ->
                    DeckActionButton(
                        action = action,
                        strings = strings,
                        modifier = Modifier.weight(1f),
                        onClick = { onReport(action) },
                    )
                }
            }
            // Band 3: the remaining actions and End Turn share the last 48dp row.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val remaining = specs.drop(4)
                remaining.forEach { action ->
                    DeckActionButton(
                        action = action,
                        strings = strings,
                        modifier = Modifier.weight(1f),
                        onClick = { onReport(action) },
                    )
                }
                repeat(3 - remaining.size) {
                    Spacer(Modifier.weight(1f))
                }
                TurnButton(
                    strings = strings,
                    phase = phase,
                    isMyTurn = isMyTurn,
                    canResolveColony = canResolveColony,
                    unspentCount = unspentCount,
                    width = 0.dp,
                    onEndTurn = onEndTurn,
                    onResolveColony = onResolveColony,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                )
            }
        }
    }
}

// ===========================================================================
// Deck parts
// ===========================================================================

private data class DeckAction(
    val key: String,
    val label: String,
    val glyph: DowGlyph?,
    val enabled: Boolean,
    val reason: String?,
    val requirement: Int?,
    val requirementMet: Boolean?,
    /** Full accessibility label when the visible tab uses a short word. */
    val description: String = label,
)

private fun deckMoveAction(
    strings: DowStrings,
    allowed: Boolean,
    phaseReason: String?,
    survivor: DowSurvivorState?,
): DeckAction {
    val (enabled, reason) = when {
        !allowed -> false to phaseReason
        survivor == null -> false to strings.t("No living survivor.", "بازمانده زنده‌ای نیست.")
        survivor.movedThisTurn -> false to strings.t(
            "This survivor has already moved this turn.",
            "این بازمانده در این نوبت حرکت کرده است.",
        )
        else -> true to null
    }
    return DeckAction("move", strings.move, DowGlyph.DOOR, enabled, reason, null, null)
}

private fun deckSearchAction(
    strings: DowStrings,
    allowed: Boolean,
    phaseReason: String?,
    survivor: DowSurvivorState?,
    locationId: String,
    location: com.example.games.deadofwinter.model.DowLocationState?,
    searchReq: Int,
    selectedDie: DowDieInstance?,
    bestRank: Int,
): DeckAction {
    val dieCheck = checkDie(strings, searchReq, selectedDie, bestRank, unspent = bestRank > 0)
    val danicaBlocked = survivor?.cardId == "danica_walker" && (location?.zombies ?: 0) > 0
    val (enabled, reason) = when {
        !allowed -> false to phaseReason
        survivor == null -> false to strings.t("No living survivor.", "بازمانده زنده‌ای نیست.")
        locationId == DowBoard.COLONY_ID -> false to strings.t(
            "The colony has no search deck.",
            "کلنی دسته جست‌وجو ندارد.",
        )
        location == null -> false to strings.t("This place cannot be searched.", "اینجا را نمی‌توان جست‌وجو کرد.")
        DowBoard.locationById(locationId)?.searchable == false -> false to strings.t(
            "This place cannot be searched.",
            "اینجا را نمی‌توان جست‌وجو کرد.",
        )
        location.itemDeck.isEmpty() -> false to strings.t(
            "The search deck here is empty.",
            "دسته جست‌وجوی اینجا خالی است.",
        )
        danicaBlocked -> false to strings.t(
            "Danica cannot search with zombies here.",
            "دانیکا با زامبی اینجا نمی‌تواند جست‌وجو کند.",
        )
        !dieCheck.meets -> false to dieCheck.reason
        else -> true to null
    }
    return DeckAction(
        key = "search",
        label = strings.search,
        glyph = DowGlyph.BUNDLE,
        enabled = enabled,
        reason = reason,
        requirement = searchReq,
        requirementMet = dieCheck.meets,
    )
}

private fun deckAttackAction(
    strings: DowStrings,
    allowed: Boolean,
    phaseReason: String?,
    survivor: DowSurvivorState?,
    hasTarget: Boolean,
    attackReq: Int,
    selectedDie: DowDieInstance?,
    bestRank: Int,
): DeckAction {
    val dieCheck = checkDie(strings, attackReq, selectedDie, bestRank, unspent = bestRank > 0)
    val (enabled, reason) = when {
        !allowed -> false to phaseReason
        survivor == null -> false to strings.t("No living survivor.", "بازمانده زنده‌ای نیست.")
        !hasTarget -> false to strings.t("Nothing to attack here.", "اینجا چیزی برای حمله نیست.")
        !dieCheck.meets -> false to dieCheck.reason
        else -> true to null
    }
    return DeckAction(
        key = "attack",
        label = strings.attack,
        glyph = DowGlyph.RIFLE,
        enabled = enabled,
        reason = reason,
        requirement = attackReq,
        requirementMet = dieCheck.meets,
    )
}

private fun deckBarricadeAction(
    strings: DowStrings,
    allowed: Boolean,
    phaseReason: String?,
    survivor: DowSurvivorState?,
    locationId: String,
    location: com.example.games.deadofwinter.model.DowLocationState?,
    autoColonyDoor: Int?,
    hasSpace: Boolean,
    hasDie: Boolean,
    selectedDie: DowDieInstance?,
    bestRank: Int,
): DeckAction {
    val dieCheck = checkDie(strings, 1, selectedDie, bestRank, unspent = hasDie)
    val (enabled, reason) = when {
        !allowed -> false to phaseReason
        survivor == null -> false to strings.t("No living survivor.", "بازمانده زنده‌ای نیست.")
        !hasSpace -> false to strings.t(
            "This entrance is full.",
            "این ورودی پر است.",
        )
        !hasDie -> false to strings.t("No action die left.", "تاس اقدام باقی نمانده است.")
        selectedDie != null && selectedDie.rank < 1 -> false to dieCheck.reason
        else -> true to null
    }
    return DeckAction(
        key = "barricade",
        label = if (autoColonyDoor != null) {
            strings.barricadeDoorLabel(autoColonyDoor)
        } else {
            strings.t("Block", "سنگر")
        },
        description = if (autoColonyDoor != null) {
            strings.barricadeDoorLabel(autoColonyDoor)
        } else {
            strings.barricade
        },
        glyph = DowGlyph.PLANKS,
        enabled = enabled,
        reason = reason,
        requirement = 1,
        requirementMet = dieCheck.meets,
    )
}

private fun deckAbilityAction(
    strings: DowStrings,
    allowed: Boolean,
    phaseReason: String?,
    survivor: DowSurvivorState?,
    def: DowSurvivorDef?,
    selectedDie: DowDieInstance?,
    bestRank: Int,
): DeckAction {
    val noActiveAbility = def == null ||
        def.passive ||
        def.abilityKind == DowAbilityKind.NONE ||
        def.abilityKind == DowAbilityKind.FLAVOR
    val used = survivor != null && def != null && def.abilityOncePerRound && survivor.abilityUsedThisRound
    val cost = def?.abilityCost ?: 0
    val dieCheck = if (cost > 0) checkDie(strings, cost, selectedDie, bestRank, unspent = bestRank > 0)
    else DieCheck(meets = true, reason = null)
    val (enabled, reason) = when {
        !allowed -> false to phaseReason
        survivor == null -> false to strings.t("No living survivor.", "بازمانده زنده‌ای نیست.")
        noActiveAbility -> false to strings.t("No active ability.", "توانایی فعالی ندارد.")
        used -> false to strings.t(
            "Ability already used this round.",
            "توانایی در این دور استفاده شده است.",
        )
        !dieCheck.meets -> false to dieCheck.reason
        else -> true to null
    }
    return DeckAction(
        key = "ability",
        label = strings.ability,
        glyph = DowGlyph.BUST,
        enabled = enabled,
        reason = reason,
        requirement = if (cost > 0) cost else null,
        requirementMet = if (cost > 0) dieCheck.meets else null,
    )
}

private fun deckItemAction(
    strings: DowStrings,
    allowed: Boolean,
    phaseReason: String?,
    active: DowPlayerState,
    survivor: DowSurvivorState?,
): DeckAction {
    val (enabled, reason) = when {
        !allowed -> false to phaseReason
        survivor == null -> false to strings.t("No living survivor.", "بازمانده زنده‌ای نیست.")
        active.hand.isEmpty() -> false to strings.t("Your hand is empty.", "دست شما خالی است.")
        else -> true to null
    }
    return DeckAction("item", strings.t("Item", "کالا"), DowGlyph.SEAL, enabled, reason, null, null, description = strings.playItem)
}

private data class DieCheck(val meets: Boolean, val reason: String?)

private fun checkDie(
    strings: DowStrings,
    required: Int,
    selectedDie: DowDieInstance?,
    bestRank: Int,
    unspent: Boolean,
): DieCheck {
    if (!unspent || bestRank <= 0) {
        return DieCheck(false, strings.t("No action die left.", "تاس اقدام باقی نمانده است."))
    }
    if (selectedDie != null) {
        if (selectedDie.rank >= required) return DieCheck(true, null)
        val suffix = if (bestRank >= required) {
            strings.t(
                "Pick a die of ${strings.number(required)}+.",
                "یک تاس ${strings.number(required)}+ انتخاب کنید.",
            )
        } else {
            strings.t(
                "The best die is ${strings.number(bestRank)}.",
                "بهترین تاس ${strings.number(bestRank)} است.",
            )
        }
        return DieCheck(
            false,
            strings.t(
                "Selected die is ${strings.number(selectedDie.rank)}; needs ${strings.number(required)}+. $suffix",
                "تاس انتخابی ${strings.number(selectedDie.rank)} است؛ ${strings.number(required)}+ لازم است. $suffix",
            ),
        )
    }
    if (bestRank < required) {
        return DieCheck(
            false,
            strings.t(
                "Needs ${strings.number(required)}+; the best die is ${strings.number(bestRank)}.",
                "${strings.number(required)}+ لازم است؛ بهترین تاس ${strings.number(bestRank)} است.",
            ),
        )
    }
    return DieCheck(true, null)
}

private fun hasBarricadeSpace(
    state: DowGameState,
    locationId: String,
    location: com.example.games.deadofwinter.model.DowLocationState?,
): Boolean {
    return if (locationId == DowBoard.COLONY_ID) {
        state.colony.entranceZombies.indices.any { index ->
            state.colony.entranceZombies[index] + state.colony.entranceBarricades[index] < 3
        }
    } else {
        location != null && location.zombies + location.specialZombies + location.barricades < 3
    }
}

@Composable
private fun PlayerToken(
    active: DowPlayerState,
    isMyTurn: Boolean,
    strings: DowStrings,
    size: Dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(DowTokens.Table)
            .border(
                if (isMyTurn) 2.dp else 1.dp,
                if (isMyTurn) DowTokens.Hazard else DowTokens.playerColor(active.colorIndex),
                CircleShape,
            )
            .semantics {
                contentDescription = active.name + ", " +
                    if (isMyTurn) strings.yourTurn else strings.t("active player", "بازیکن فعال")
            },
        contentAlignment = Alignment.Center,
    ) {
        PixelAvatarImage(
            active.avatarId,
            Modifier
                .fillMaxSize()
                .padding(2.dp)
                .clip(CircleShape),
        )
        if (isMyTurn) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(DowTokens.Hazard),
            )
        }
    }
}

@Composable
private fun ActiveSurvivorBlock(
    survivor: DowSurvivorState?,
    def: DowSurvivorDef?,
    playerColor: Color,
    turnLabel: String,
    locationName: String,
    strings: DowStrings,
    standeeSize: Dp,
    textWidth: Dp,
    compact: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (survivor != null) {
            DowStandee(
                portraitSeed = def?.portraitSeed ?: survivor.cardId.hashCode(),
                name = def?.let { if (strings.isPersian) it.nameFa else it.name } ?: survivor.cardId,
                playerColor = playerColor,
                wounds = survivor.wounds,
                frostbite = survivor.frostbite,
                despair = survivor.despair,
                dead = survivor.isDead,
                // The deck already prints the name; the selected standee lifts instead of
                // growing a second paper name tag over the action row.
                selected = false,
                onClick = { onSelect(survivor.instanceId) },
                modifier = Modifier
                    .size(standeeSize)
                    .dowLift(lifted = !survivor.isDead)
                    .dowPress()
                    .semantics {
                        stateDescription = strings.selected
                    },
            )
        } else {
            Box(
                modifier = Modifier
                    .size(standeeSize)
                    .border(1.dp, DowTokens.Parchment.copy(alpha = 0.25f), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) {
                DowGlyphIcon(
                    glyph = DowGlyph.BUST,
                    modifier = Modifier.size(standeeSize * 0.5f),
                    color = DowTokens.Parchment.copy(alpha = 0.25f),
                )
            }
        }
        Column(
            modifier = Modifier.width(textWidth),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                if (survivor == null) {
                    strings.t("No survivors", "بدون بازمانده")
                } else {
                    def?.let { if (strings.isPersian) it.nameFa else it.name } ?: survivor.cardId
                },
                color = DowTokens.Bone,
                style = titleStyle(strings),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val danger = survivor != null && survivor.isAtDeathThreshold() && !survivor.isDead
            Text(
                if (danger) {
                    "$turnLabel · ${strings.t("DANGER", "خطر")}"
                } else {
                    "$turnLabel · $locationName"
                },
                color = when {
                    danger -> DowTokens.Hazard
                    turnLabel == strings.yourTurn -> DowTokens.Hazard
                    else -> DowTokens.Parchment.copy(alpha = 0.70f)
                },
                style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (survivor != null) {
                ConditionTrack(survivor = survivor, strings = strings, compact = compact)
            } else {
                Text(
                    strings.t("End the turn or open the roster.", "نوبت را تمام کنید یا فهرست را باز کنید."),
                    color = DowTokens.Parchment.copy(alpha = 0.5f),
                    style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ConditionTrack(
    survivor: DowSurvivorState,
    strings: DowStrings,
    compact: Boolean,
) {
    val total = survivor.totalWounds()
    val limit = survivor.woundLimit.coerceIn(1, 5)
    var lastId by remember { mutableStateOf<String?>(null) }
    var previousTotal by remember { mutableStateOf(total) }
    var flash by remember { mutableStateOf(false) }
    LaunchedEffect(survivor.instanceId, total) {
        if (lastId == survivor.instanceId && total > previousTotal) {
            flash = true
            delay(DowMotion.Damage.toLong())
            flash = false
        }
        lastId = survivor.instanceId
        previousTotal = total
    }
    val reduced = DowMotion.LocalReducedMotion.current
    val flashAlpha by animateFloatAsState(
        targetValue = if (flash) 1f else 0f,
        animationSpec = tween(
            if (reduced) DowMotion.ReducedCrossfade else DowMotion.Damage,
            easing = DowMotion.FastOut,
        ),
        label = "woundFlash",
    )
    val danger = survivor.isAtDeathThreshold() && !survivor.isDead
    var dangerPulse by remember { mutableStateOf(false) }
    LaunchedEffect(danger) {
        if (danger) {
            dangerPulse = true
            delay(DowMotion.Damage.toLong())
            dangerPulse = false
        }
    }
    val dangerScale by animateFloatAsState(
        targetValue = if (dangerPulse && !reduced) 1.06f else 1f,
        animationSpec = tween(DowMotion.Damage, easing = DowMotion.FastOut),
        label = "dangerPulse",
    )
    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = dangerScale
                scaleY = dangerScale
            }
            .clip(RoundedCornerShape(3.dp))
            .background(DowTokens.Crimson.copy(alpha = flashAlpha * 0.30f))
            .border(
                1.dp,
                when {
                    flashAlpha > 0.02f -> DowTokens.Crimson.copy(alpha = flashAlpha)
                    danger -> DowTokens.Crimson.copy(alpha = 0.88f)
                    else -> Color.Transparent
                },
                RoundedCornerShape(3.dp),
            )
            .padding(horizontal = 1.dp, vertical = 1.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = buildString {
                    append(strings.wounds)
                    append(" ")
                    append(strings.number(survivor.wounds))
                    append(", ")
                    append(strings.frostbite)
                    append(" ")
                    append(strings.number(survivor.frostbite))
                    append(", ")
                    append(strings.despair)
                    append(" ")
                    append(strings.number(survivor.despair))
                    if (danger) {
                        append(", ")
                        append(strings.t("one more wound kills", "یک زخم دیگر می‌کشد"))
                    }
                }
            }
            .testTag("dow_condition_track"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val filled = buildList {
            repeat(survivor.wounds) { add(DowConditionKind.BLEED) }
            repeat(survivor.frostbite) { add(DowConditionKind.FROSTBITE) }
            repeat(survivor.despair) { add(DowConditionKind.DESPAIR) }
        }
        filled.take(limit).forEachIndexed { index, kind ->
            DowConditionToken(
                kind = kind,
                size = if (compact) 11.dp else 12.dp,
                modifier = Modifier.dowStagger(index, stepMs = 18),
            )
        }
        repeat((limit - filled.size).coerceAtLeast(0)) {
            Box(
                Modifier
                    .size(if (compact) 11.dp else 12.dp)
                    .border(1.dp, DowTokens.Parchment.copy(alpha = 0.22f), CircleShape),
            )
        }
        if (filled.size > limit) {
            Box(
                Modifier
                    .size(if (compact) 11.dp else 12.dp)
                    .clip(CircleShape)
                    .background(DowTokens.Crimson),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    strings.number(filled.size - limit),
                    color = DowTokens.Bone,
                    style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
                    fontWeight = stampWeight(strings),
                )
            }
        }
    }
}

@Composable
private fun SurvivorRail(
    survivors: List<DowSurvivorState>,
    selectedId: String?,
    playerColor: Color,
    strings: DowStrings,
    maxStandees: Int,
    standeeSize: Dp,
    onSelect: (String) -> Unit,
    onOverflow: (() -> Unit)?,
) {
    val others = survivors
        .filter { it.instanceId != selectedId }
        .sortedWith(compareBy({ it.isDead }, { it.instanceId }))
    val room = maxStandees.coerceAtLeast(0)
    val shown = others.take(room)
    val overflow = others.size - shown.size
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        shown.forEachIndexed { index, state ->
            key(state.instanceId) {
                val def = DowContent.survivorById(state.cardId)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    DowStandee(
                        portraitSeed = def?.portraitSeed ?: state.cardId.hashCode(),
                        name = def?.let { if (strings.isPersian) it.nameFa else it.name } ?: state.cardId,
                        playerColor = playerColor,
                        wounds = state.wounds,
                        frostbite = state.frostbite,
                        despair = state.despair,
                        dead = state.isDead,
                        selected = false,
                        onClick = if (state.isDead) null else ({ onSelect(state.instanceId) }),
                        modifier = Modifier
                            .size(standeeSize)
                            .dowStagger(index, stepMs = 24)
                            .dowPress(enabled = !state.isDead),
                    )
                }
            }
        }
        if (overflow > 0) {
            val source = remember { MutableInteractionSource() }
            val nextHidden = others.drop(room).firstOrNull { !it.isDead }
            val overflowAction: (() -> Unit)? = onOverflow
                ?: nextHidden?.let { hidden -> { onSelect(hidden.instanceId) } }
            Box(
                modifier = Modifier
                    .size(standeeSize * 0.72f)
                    .dowPress(source, enabled = overflowAction != null)
                    .clip(RoundedCornerShape(3.dp))
                    .background(DowTokens.Parchment.copy(alpha = 0.08f))
                    .border(1.dp, DowTokens.Parchment.copy(alpha = 0.18f), RoundedCornerShape(3.dp))
                    .then(
                        if (overflowAction != null) {
                            Modifier.clickable(
                                interactionSource = source,
                                indication = null,
                                role = Role.Button,
                                onClick = overflowAction,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .semantics(mergeDescendants = true) {
                        contentDescription = when {
                            onOverflow != null -> strings.t(
                                "${strings.number(overflow)} more survivors; open the roster",
                                "${strings.number(overflow)} بازمانده دیگر؛ فهرست را باز کنید",
                            )
                            overflowAction != null -> strings.t(
                                "${strings.number(overflow)} more survivors; select the next",
                                "${strings.number(overflow)} بازمانده دیگر؛ بعدی را انتخاب کنید",
                            )
                            else -> strings.t(
                                "${strings.number(overflow)} more survivors",
                                "${strings.number(overflow)} بازمانده دیگر",
                            )
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    strings.number("+$overflow"),
                    color = DowTokens.Parchment,
                    style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
                    fontWeight = stampWeight(strings),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DiceTray(
    strings: DowStrings,
    unspent: List<DowDieInstance>,
    spent: List<DowDieInstance>,
    selectedIndex: Int,
    selectedDie: DowDieInstance?,
    onSelectDie: (Int) -> Unit,
    rollToken: String,
    shakeTick: Int,
    slotSize: Dp,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    Row(
        modifier = modifier
            .heightIn(min = slotSize)
            .dowShake(trigger = shakeTick, enabled = shakeTick > 0),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 30.dp)
                .semantics { contentDescription = strings.t("Dice tray", "سینی تاس") },
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                "${strings.t("DICE", "تاس")} ${strings.number(unspent.size)}",
                color = DowTokens.Parchment.copy(alpha = 0.64f),
                style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
                maxLines = 1,
                softWrap = false,
            )
            Text(
                if (selectedDie == null) {
                    strings.t("AUTO", "خودکار")
                } else {
                    "${strings.t("DIE", "تاس")} ${strings.number(selectedDie.rank)}"
                },
                color = if (selectedDie == null) DowTokens.Parchment.copy(alpha = 0.58f) else DowTokens.Hazard,
                style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
                fontWeight = stampWeight(strings),
                maxLines = 1,
                softWrap = false,
            )
        }
        Row(
            modifier = Modifier
                .horizontalScroll(scroll)
                .testTag("dow_dice_tray"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            unspent.forEachIndexed { index, die ->
                val kind = DowDiceSystem.kind(die.kindId)
                TrayDie(
                    die = die,
                    sides = kind.sides,
                    glyph = dieFaceGlyph(die),
                    rimColor = dieRimColor(kind.id),
                    selected = index == selectedIndex,
                    spent = false,
                    enabled = true,
                    rollToken = rollToken,
                    staggerIndex = index,
                    slotSize = slotSize,
                    onClick = {
                        if (index == selectedIndex) onSelectDie(-1) else onSelectDie(index)
                    },
                    strings = strings,
                )
            }
            if (spent.isNotEmpty() && unspent.isNotEmpty()) {
                Box(
                    Modifier
                        .width(1.dp)
                        .height(slotSize * 0.5f)
                        .background(DowTokens.Parchment.copy(alpha = 0.16f)),
                )
            }
            spent.take(5).forEach { die ->
                val kind = DowDiceSystem.kind(die.kindId)
                TrayDie(
                    die = die,
                    sides = kind.sides,
                    glyph = dieFaceGlyph(die),
                    rimColor = dieRimColor(kind.id),
                    selected = false,
                    spent = true,
                    enabled = false,
                    rollToken = rollToken,
                    staggerIndex = 0,
                    slotSize = (slotSize * 0.7f).coerceAtLeast(26.dp),
                    onClick = {},
                    strings = strings,
                )
            }
            if (unspent.isEmpty() && spent.isEmpty()) {
                Text(
                    strings.t("No action dice", "تاس اقدامی نیست"),
                    color = DowTokens.Parchment.copy(alpha = 0.55f),
                    style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TrayDie(
    die: DowDieInstance,
    sides: Int,
    glyph: DowDieFaceGlyph,
    rimColor: Color,
    selected: Boolean,
    spent: Boolean,
    enabled: Boolean,
    rollToken: String,
    staggerIndex: Int,
    slotSize: Dp,
    onClick: () -> Unit,
    strings: DowStrings,
) {
    val source = remember { MutableInteractionSource() }
    val reduced = DowMotion.LocalReducedMotion.current
    var lastToken by remember { mutableStateOf(rollToken) }
    val tumble = remember { Animatable(1f) }
    LaunchedEffect(rollToken) {
        if (rollToken != lastToken) {
            lastToken = rollToken
            if (!reduced) {
                tumble.snapTo(0f)
                tumble.animateTo(1f, tween(DowMotion.DiceTumble, easing = DowMotion.Emphasized))
            } else {
                tumble.snapTo(1f)
            }
        }
    }
    val progress = tumble.value
    val rotation = if (progress >= 1f) 0f else (1f - progress) * 540f
    val visual = when {
        spent -> 24.dp
        slotSize >= 46.dp -> 40.dp
        slotSize >= 42.dp -> 36.dp
        else -> 34.dp
    }
    val label = "${strings.t("Die", "تاس")} ${strings.number(die.rank)}" +
        if (sides > 0) ", ${strings.t("d", "د")}${strings.number(sides)}" else ""
    Box(
        modifier = Modifier
            .size(slotSize)
            .dowPress(source, enabled = enabled)
            .clip(RoundedCornerShape(5.dp))
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = when {
                    spent -> strings.t("Spent", "خرج‌شده")
                    selected -> strings.t("Selected", "انتخاب‌شده")
                    else -> strings.t("Ready", "آماده")
                }
                role = Role.Button
            }
            .testTag("dow_die_${die.id}"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(visual)
                .graphicsLayer {
                    rotationZ = if (reduced) 0f else rotation
                    rotationX = if (reduced) 0f else rotation * 0.55f
                    cameraDistance = 12f * density
                    val settle = if (reduced) 1f else diceSettleScale(progress)
                    scaleX = settle
                    scaleY = settle
                }
                .dowStagger(staggerIndex, stepMs = 26),
        ) {
            DowPolyhedralDie(
                rank = die.rank,
                sides = sides.coerceAtLeast(4),
                glyph = glyph,
                rimColor = rimColor,
                selected = selected,
                spent = spent,
                enabled = false,
                onClick = {},
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (selected) {
            Box(
                Modifier
                    .fillMaxSize()
                    .border(2.dp, DowTokens.Hazard, RoundedCornerShape(5.dp)),
            )
        }
    }
}

private fun diceSettleScale(progress: Float): Float {
    if (progress >= 1f) return 1f
    val remain = 1f - progress
    val bounce = sin(progress * PI.toFloat() * 3f) * 0.08f * remain
    return 1f + 0.12f * remain * remain + bounce
}

private fun dieFaceGlyph(die: DowDieInstance): DowDieFaceGlyph {
    val face = DowDiceSystem.kind(die.kindId).face(die.faceId)
    return when (face?.symbol) {
        DowDieSymbol.BLANK -> DowDieFaceGlyph.BLANK
        DowDieSymbol.WOUND -> DowDieFaceGlyph.WOUND
        DowDieSymbol.FROSTBITE -> DowDieFaceGlyph.FROSTBITE
        DowDieSymbol.BITTEN -> DowDieFaceGlyph.BITTEN
        DowDieSymbol.STAR -> DowDieFaceGlyph.STAR
        else -> DowDieFaceGlyph.PIP
    }
}

private fun dieRimColor(kindId: String): Color = when (kindId) {
    DowDiceSystem.ACTION_REINFORCED -> DowTokens.Brass
    DowDiceSystem.ACTION_BLESSED -> DowTokens.Frost
    DowDiceSystem.ACTION_CURSED -> DowTokens.Oxblood
    else -> DowTokens.Brass
}

@Composable
private fun DeckActionButton(
    action: DeckAction,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val enabled = action.enabled
    val accent = actionAccent(action.key)
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .dowPress(source, enabled = true)
            .clip(RoundedCornerShape(4.dp))
            .background(
                when {
                    !enabled -> DowTokens.Parchment.copy(alpha = 0.065f)
                    pressed -> DowTokens.Parchment
                    else -> DowTokens.ParchmentLight
                },
            )
            .border(
                1.dp,
                if (enabled) DowTokens.Ink.copy(alpha = 0.42f) else DowTokens.Parchment.copy(alpha = 0.10f),
                RoundedCornerShape(4.dp),
            )
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 2.dp, vertical = 3.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = action.description
                stateDescription = if (enabled) {
                    strings.t("Available", "در دسترس")
                } else {
                    action.reason ?: strings.t("Unavailable", "در دسترس نیست")
                }
                role = Role.Button
            }
            .testTag("dow_action_${action.key}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(1.dp))
            if (action.glyph != null) {
                DowGlyphIcon(
                    glyph = action.glyph,
                    modifier = Modifier.size(15.dp),
                    color = if (enabled) DowTokens.Ink else DowTokens.Parchment.copy(alpha = 0.40f),
                )
            } else {
                Canvas(Modifier.size(15.dp)) {
                    drawMenuGlyph(if (enabled) DowTokens.Ink else DowTokens.Parchment.copy(alpha = 0.40f))
                }
            }
            Spacer(Modifier.weight(1f))
            val requirement = action.requirement
            if (requirement != null) {
                Text(
                    strings.number("${requirement}+"),
                    color = when {
                        !enabled -> DowTokens.Parchment.copy(alpha = 0.40f)
                        action.requirementMet == true -> DowTokens.MossInk
                        action.requirementMet == false -> DowTokens.Crimson
                        else -> DowTokens.InkMuted
                    },
                    style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
                    fontWeight = stampWeight(strings),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Spacer(Modifier.width(1.dp))
        }
        Text(
            action.label,
            color = if (enabled) DowTokens.Ink else DowTokens.Parchment.copy(alpha = 0.44f),
            style = labelStyle(strings, size = 11.sp, lineHeight = 13.sp),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            Modifier
                .fillMaxWidth(0.7f)
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(if (enabled) accent else DowTokens.Parchment.copy(alpha = 0.08f)),
        )
    }
}

private fun actionAccent(key: String): Color = when (key) {
    "move" -> DowTokens.Brass
    "search" -> DowTokens.Hazard
    "attack" -> DowTokens.Rust
    "barricade" -> DowTokens.Steel
    "ability" -> DowTokens.Moss
    "item" -> DowTokens.Brass
    else -> DowTokens.Steel
}

@Composable
private fun TurnButton(
    strings: DowStrings,
    phase: DowPhase,
    isMyTurn: Boolean,
    canResolveColony: Boolean,
    unspentCount: Int,
    width: Dp,
    onEndTurn: () -> Unit,
    onResolveColony: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = remember { MutableInteractionSource() }
    val isColony = phase == DowPhase.COLONY_PHASE
    val enabled = when {
        phase == DowPhase.GAME_OVER -> false
        isColony -> canResolveColony
        else -> isMyTurn
    }
    val label = if (isColony) strings.t("Resolve", "حل مرحله") else strings.endTurn
    val secondary = when {
        phase == DowPhase.GAME_OVER -> strings.t("Story ended", "داستان تمام شد")
        isColony -> if (canResolveColony) strings.colonyPhase
        else strings.t("Waiting for host", "در انتظار میزبان")
        !isMyTurn -> strings.t("Not your turn", "نوبت شما نیست")
        unspentCount > 0 -> strings.t(
            "${strings.number(unspentCount)} unspent",
            "${strings.number(unspentCount)} استفاده‌نشده",
        )
        else -> strings.t("Ends your turn", "نوبت شما را تمام می‌کند")
    }
    val field = when {
        !enabled -> DowTokens.Ink.copy(alpha = 0.55f)
        isColony -> DowTokens.Moss
        else -> DowTokens.InkSoft
    }
    Column(
        modifier = modifier
            .then(if (width > 0.dp) Modifier.width(width) else Modifier)
            .heightIn(min = 48.dp)
            .dowPress(source, enabled = true)
            .clip(RoundedCornerShape(4.dp))
            .background(field)
            .border(
                1.dp,
                if (enabled) DowTokens.Brass.copy(alpha = 0.65f) else DowTokens.Parchment.copy(alpha = 0.10f),
                RoundedCornerShape(4.dp),
            )
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = {
                    when {
                        !enabled -> Unit
                        isColony -> onResolveColony()
                        else -> onEndTurn()
                    }
                },
            )
            .padding(horizontal = 4.dp, vertical = 3.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = if (enabled) {
                    secondary
                } else if (phase == DowPhase.GAME_OVER) {
                    strings.t("The story has ended.", "داستان پایان یافته است.")
                } else {
                    strings.t("Waiting for the host.", "در انتظار میزبان.")
                }
                role = Role.Button
            }
            .testTag(if (isColony) "dow_resolve_colony" else "dow_end_turn"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            label,
            color = if (enabled) DowTokens.Bone else DowTokens.Bone.copy(alpha = 0.44f),
            style = labelStyle(strings, size = 11.sp, lineHeight = 13.sp),
            fontWeight = stampWeight(strings),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            secondary,
            color = when {
                !enabled -> DowTokens.Bone.copy(alpha = 0.32f)
                unspentCount > 0 && !isColony && phase != DowPhase.GAME_OVER -> DowTokens.Hazard
                else -> DowTokens.Bone.copy(alpha = 0.72f)
            },
            style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EndTurnConfirmBar(
    strings: DowStrings,
    unspentCount: Int,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Assertive
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .width(3.dp)
                .height(30.dp)
                .background(DowTokens.Crimson, RoundedCornerShape(1.dp)),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                strings.t("End the turn?", "پایان نوبت؟"),
                color = DowTokens.Bone,
                style = labelStyle(strings, size = 11.sp, lineHeight = 14.sp),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                strings.t(
                    "${strings.number(unspentCount)} unspent dice will be lost.",
                    "${strings.number(unspentCount)} تاس استفاده‌نشده از دست می‌رود.",
                ),
                color = DowTokens.Hazard,
                style = labelStyle(strings, size = 9.sp, lineHeight = 11.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        SmallPaperButton(
            label = strings.keep,
            strings = strings,
            strong = false,
            onClick = onCancel,
            width = 70.dp,
        )
        SmallPaperButton(
            label = strings.endTurn,
            strings = strings,
            strong = true,
            onClick = onConfirm,
            width = 88.dp,
        )
    }
}

@Composable
private fun SmallPaperButton(
    label: String,
    strings: DowStrings,
    strong: Boolean,
    onClick: () -> Unit,
    width: Dp,
) {
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .width(width)
            .heightIn(min = 48.dp)
            .dowPress(source)
            .clip(RoundedCornerShape(4.dp))
            .background(if (strong) DowTokens.Oxblood else DowTokens.ParchmentLight)
            .border(
                1.dp,
                if (strong) DowTokens.Brass.copy(alpha = 0.6f) else DowTokens.Ink.copy(alpha = 0.42f),
                RoundedCornerShape(4.dp),
            )
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = label
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (strong) DowTokens.Bone else DowTokens.Ink,
            style = labelStyle(strings, size = 11.sp, lineHeight = 13.sp),
            fontWeight = stampWeight(strings),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun DisabledReasonStamp(
    text: String,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit,
) {
    DowPaper(
        modifier = modifier
            .widthIn(max = 420.dp)
            .dowReveal(visible = true)
            .graphicsLayer { rotationZ = -1.2f },
        stock = DowPaperStock.INDEX,
        elevation = 10.dp,
        handlingSeed = text.hashCode(),
        onClick = onDismiss,
    ) {
        Row(
            modifier = Modifier
                .semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Assertive
                    contentDescription = text
                }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                Modifier
                    .width(3.dp)
                    .height(22.dp)
                    .background(DowTokens.Crimson, RoundedCornerShape(1.dp)),
            )
            Text(
                text,
                color = DowTokens.Ink,
                style = labelStyle(strings, size = 11.sp, lineHeight = 14.sp),
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ===========================================================================
// Typography helpers
// ===========================================================================

private fun labelStyle(strings: DowStrings, size: androidx.compose.ui.unit.TextUnit, lineHeight: androidx.compose.ui.unit.TextUnit): TextStyle =
    DowType.label(strings.isPersian).copy(fontSize = size, lineHeight = lineHeight)

/** Baloo has no 900 weight; use the bundled extra-bold in Persian instead of synthesizing. */
private fun stampWeight(strings: DowStrings): FontWeight =
    if (strings.isPersian) FontWeight.ExtraBold else FontWeight.Black

private fun titleStyle(strings: DowStrings): TextStyle =
    DowType.objectName(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 14.sp)

private fun valueStyle(strings: DowStrings, size: androidx.compose.ui.unit.TextUnit, lineHeight: androidx.compose.ui.unit.TextUnit): TextStyle =
    DowType.instrument(strings.isPersian).copy(fontSize = size, lineHeight = lineHeight)

@Composable
private fun TickingValue(
    valueKey: Int,
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val reduced = DowMotion.LocalReducedMotion.current
    var last by remember { mutableStateOf(valueKey) }
    var pulse by remember { mutableStateOf(false) }
    LaunchedEffect(valueKey) {
        if (last != valueKey && !reduced) {
            pulse = true
            delay(180)
            pulse = false
        }
        last = valueKey
    }
    val scale by animateFloatAsState(
        targetValue = if (pulse) 1.12f else 1f,
        animationSpec = tween(180, easing = DowMotion.EmphasizedDecelerate),
        label = "hudTick",
    )
    Text(
        text,
        color = color,
        style = style,
        maxLines = 1,
        softWrap = false,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
    )
}

// ===========================================================================
// Item card compatibility bridge
// ===========================================================================

/**
 * Foundation now owns the single item face implementation ([DowItemFace]). The HUD keeps this
 * one-line delegate because [com.example.games.deadofwinter.ui.components.DowDialogs] still calls
 * the historical name during the parallel build.
 */
@Composable
fun DowItemCardFace(
    item: DowItemDef,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    DowItemFace(
        item = item,
        strings = strings,
        modifier = modifier,
        selected = selected,
        compact = compact,
        onClick = onClick,
    )
}

/** Legacy Material bridge for board module chips; new HUD surfaces use [dowItemKindGlyph]. */
fun kindIcon(kind: DowItemKind): ImageVector = when (kind) {
    DowItemKind.FOOD -> Icons.Outlined.Restaurant
    DowItemKind.FUEL -> Icons.Outlined.LocalGasStation
    DowItemKind.MEDICINE -> Icons.Outlined.HealthAndSafety
    DowItemKind.WEAPON -> Icons.Outlined.Warning
    DowItemKind.TOOL -> Icons.Outlined.Build
    DowItemKind.SURVIVOR -> Icons.Outlined.Person
    DowItemKind.BULLET -> Icons.Outlined.Shield
    DowItemKind.EXPERIMENT -> Icons.Outlined.Science
    DowItemKind.JUNK -> Icons.Outlined.Delete
}

fun symbolLabel(symbol: DowSymbol, strings: DowStrings): String = when (symbol) {
    DowSymbol.FOOD -> strings.t("Food", "غذا")
    DowSymbol.FUEL -> strings.t("Fuel", "سوخت")
    DowSymbol.MEDICINE -> strings.t("Medicine", "دارو")
    DowSymbol.TOOL -> strings.t("Tool", "ابزار")
    DowSymbol.WEAPON -> strings.t("Weapon", "سلاح")
    DowSymbol.SURVIVOR -> strings.t("Survivor", "بازمانده")
    DowSymbol.BULLET -> strings.t("Bullet", "گلوله")
    DowSymbol.JUNK -> strings.t("Junk", "آشغال")
}

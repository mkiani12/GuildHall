package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.GuildTopHudMenuButton
import com.example.core.ui.guildNavBarSafePadding
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowDiceSystem
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.ui.DowStrings

enum class DowDeckTab { SURVIVORS, HAND, OBJECTIVES, TABLE }

/**
 * Unified GuildHall Light/Dark top HUD bar displaying Colony telemetry, live Colony Morale Meter
 * (with survivor health status and active crisis resolution delta), active turn badge,
 * optional Online Room Chat button, and standardized [GuildTopHudMenuButton].
 */
@Composable
fun DowTopTelemetryHud(
    state: DowGameState,
    strings: DowStrings,
    soundEnabled: Boolean,
    showChatButton: Boolean,
    unreadChatCount: Int,
    onBackPressed: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenMatchMenu: () -> Unit = onOpenArchive,
    onTapCrisis: () -> Unit = {},
    onOpenCrisisLog: () -> Unit = {},
) {
    val ledgerCount = state.crisisHistory.size + state.moraleHistory.size
    val activePlayer = state.activePlayer()
    val foodNeeded = DowEngine.requiredFood(state)
    val phaseLabel = when (state.phaseEnum()) {
        DowPhase.PLAYER_TURNS -> activePlayer?.name ?: strings.turn
        DowPhase.COLONY_PHASE -> strings.colonyPhase
        DowPhase.GAME_OVER -> strings.gameOver
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = onBackPressed,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dow_hud_back_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${strings.roundsLeft(state.round, state.maxRounds)} · $phaseLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Compact Food & Waste Pills right on the header row for zero vertical bloat.
                // Both are tappable status chips with a parchment explanation popover.
                DowTrayStatusHint(
                    titleEn = "Colony food",
                    titleFa = "غذای کلنی",
                    bodyEn = "During the colony phase the colony eats 1 food for every 2 survivors at the colony (rounded up). You have ${strings.digit(state.colony.food)} food and need ${strings.digit(foodNeeded)} this round. Shortfalls add a starvation token and cost morale.",
                    bodyFa = "در مرحله کلنی، کلنی برای هر ۲ بازمانده حاضر ۱ غذا می‌خورد (گرد شده به بالا). اکنون ${strings.digit(state.colony.food)} غذا دارید و این دور ${strings.digit(foodNeeded)} غذا لازم است. کمبود، نشانه گرسنگی می‌سازد و روحیه را پایین می‌آورد.",
                    strings = strings,
                    testTag = "dow_status_hint_food",
                ) {
                    DowTokenPill(
                        icon = Icons.Default.Restaurant,
                        labelText = strings.food,
                        valueText = strings.digit(state.colony.food),
                        tint = DeadOfWinterPalette.SymbolFood,
                        contentDescription = strings.food,
                    )
                }
                DowTrayStatusHint(
                    titleEn = "Waste pile",
                    titleFa = "توده زباله",
                    bodyEn = "Every full 10 waste cards cost 1 morale when the colony phase resolves. You have ${strings.digit(state.colony.waste.size)} of 10; 8 or more is the danger zone.",
                    bodyFa = "هر ۱۰ کارت زباله هنگام مرحله کلنی ۱ روحیه کم می‌کند. اکنون ${strings.digit(state.colony.waste.size)} از ۱۰ کارت دارید؛ ۸ کارت یا بیشتر منطقه خطر است.",
                    strings = strings,
                    testTag = "dow_status_hint_waste",
                ) {
                    DowTokenPill(
                        icon = Icons.Default.DeleteOutline,
                        labelText = strings.waste,
                        valueText = "${strings.digit(state.colony.waste.size)}/10",
                        tint = if (state.colony.waste.size >= 8) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.WasteMoss,
                        contentDescription = strings.waste,
                    )
                }

                if (showChatButton) {
                    IconButton(
                        onClick = onOpenChat,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dow_hud_chat_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = "Chat",
                            tint = if (unreadChatCount > 0) BurnishedGold else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                // Dedicated Crisis & Morale Resolution Log button
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                    modifier = Modifier.size(48.dp),
                ) {
                    IconButton(
                        onClick = onOpenCrisisLog,
                        modifier = Modifier.testTag("dow_hud_crisis_log_btn"),
                    ) {
                        BadgedBox(
                            badge = {
                                if (ledgerCount > 0) {
                                    Badge(
                                        containerColor = DeadOfWinterPalette.CrisisHeaderCrimson,
                                        contentColor = IvoryCardSurface,
                                    ) {
                                        Text(strings.digit(ledgerCount.coerceAtMost(99)))
                                    }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = strings.t("Crisis Resolution Log", "دفترچه بحران و روحیه"),
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }

                GuildTopHudMenuButton(
                    onClick = onOpenMatchMenu,
                    badgeCount = if (showChatButton) unreadChatCount else 0,
                    testTag = "guild_match_menu_btn",
                )
            }

            // Visual Live Colony Morale Meter (Animated Fill + Pulse Glow + Floating Delta + Log Tap)
            DowTopMoraleMeter(
                state = state,
                strings = strings,
                onTapCrisis = onTapCrisis,
                onTapMoraleLog = onOpenCrisisLog,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
    }
}

/** Three resting heights for the command deck: a thin bar, half page, full page. */
enum class DowTrayMode { COLLAPSED, HALF, FULL }

/**
 * Tactile Survivor, Action Dice, Hand & Objectives Command Deck.
 * Renders cleanly at the bottom on Compact phones or as a side panel on Medium/Expanded tablets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowCommandDeckPanel(
    state: DowGameState,
    viewer: DowPlayerState?,
    isMyTurn: Boolean,
    selectedSurvivorId: String?,
    selectedDieIndex: Int,
    selectedCardIds: List<String>,
    canHostKick: Boolean,
    strings: DowStrings,
    onSelectDie: (Int) -> Unit,
    onSelectSurvivor: (String) -> Unit,
    onToggleCard: (String) -> Unit,
    onAttackZombie: () -> Unit,
    onSearch: (Int) -> Unit,
    onBarricade: () -> Unit,
    onCleanWaste: () -> Unit,
    onUseAbility: (String) -> Unit,
    onPlayItem: (String, String?) -> Unit,
    onAddSelectedToCrisis: () -> Unit,
    onSpendFood: (Int, Int) -> Unit,
    onBuildImprovement: () -> Unit,
    onContainRaxxon: () -> Unit,
    onVoteToExile: (String) -> Unit,
    onKickPlayer: (String) -> Unit,
    onEndTurn: () -> Unit,
    onResolveColonyPhase: () -> Unit,
    modifier: Modifier = Modifier,
    externalTab: DowDeckTab? = null,
    onTabSelected: ((DowDeckTab) -> Unit)? = null,
    externalTrayExpanded: Boolean? = null,
    onTrayExpandedChange: ((Boolean) -> Unit)? = null,
    onTrayModeChange: ((DowTrayMode) -> Unit)? = null,
    onOpenCrisisOverlay: () -> Unit = {},
    onOpenBetrayerPanel: () -> Unit = {},
) {
    val haptics = rememberBoardHaptics()
    var internalTab by remember { mutableStateOf(DowDeckTab.SURVIVORS) }
    var internalTrayMode by remember { mutableStateOf(DowTrayMode.HALF) }
    var itemActionSheetId by remember { mutableStateOf<String?>(null) }
    // External callers still speak in expand/collapse; a FULL internal mode wins over `true`.
    val trayMode = when (externalTrayExpanded) {
        false -> DowTrayMode.COLLAPSED
        true -> if (internalTrayMode == DowTrayMode.FULL) DowTrayMode.FULL else DowTrayMode.HALF
        null -> internalTrayMode
    }
    val trayExpanded = trayMode != DowTrayMode.COLLAPSED
    val setTrayMode: (DowTrayMode) -> Unit = { next ->
        internalTrayMode = next
        onTrayModeChange?.invoke(next)
        onTrayExpandedChange?.invoke(next != DowTrayMode.COLLAPSED)
    }
    val setTrayExpanded: (Boolean) -> Unit = { expanded ->
        setTrayMode(if (expanded) DowTrayMode.HALF else DowTrayMode.COLLAPSED)
    }
    var trayDragTotal by remember { mutableStateOf(0f) }
    val activeTab = externalTab ?: internalTab
    val setActiveTab: (DowDeckTab) -> Unit = { next ->
        internalTab = next
        setTrayExpanded(true)
        onTabSelected?.invoke(next)
    }
    val selectedDieVal = viewer?.unusedDice?.getOrNull(selectedDieIndex)
    val selectedSurvivor = viewer?.survivorById(selectedSurvivorId) ?: viewer?.livingSurvivors()?.firstOrNull()
    val selectedDef = selectedSurvivor?.let { state.survivorCard(it.cardId) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (trayMode == DowTrayMode.FULL) Modifier.fillMaxHeight() else Modifier),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.5f)),
        shadowElevation = 10.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (trayMode == DowTrayMode.FULL) Modifier.fillMaxHeight() else Modifier)
                .guildNavBarSafePadding()
                .padding(horizontal = 10.dp, vertical = if (trayExpanded) 7.dp else 3.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            // 1. ACTION DICE TRAY + END TURN / COLONY PHASE CTA
            // Swipe up on the tray header to grow (half -> full), swipe down to shrink
            // (full -> half -> collapsed). Taps on the controls still register normally.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(trayMode) {
                        detectVerticalDragGestures(
                            onDragStart = { trayDragTotal = 0f },
                            onDragEnd = {
                                if (trayDragTotal <= -48f) {
                                    setTrayMode(
                                        when (trayMode) {
                                            DowTrayMode.COLLAPSED -> DowTrayMode.HALF
                                            DowTrayMode.HALF -> DowTrayMode.FULL
                                            DowTrayMode.FULL -> DowTrayMode.FULL
                                        },
                                    )
                                } else if (trayDragTotal >= 48f) {
                                    setTrayMode(
                                        when (trayMode) {
                                            DowTrayMode.FULL -> DowTrayMode.HALF
                                            DowTrayMode.HALF -> DowTrayMode.COLLAPSED
                                            DowTrayMode.COLLAPSED -> DowTrayMode.COLLAPSED
                                        },
                                    )
                                }
                                trayDragTotal = 0f
                            },
                        ) { _, amount -> trayDragTotal += amount }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!trayExpanded) {
                    Text(
                        text = strings.t(
                            "Command deck · ${viewer?.unusedDice?.size ?: 0} dice · ${viewer?.hand?.size ?: 0} cards",
                            "پنل دستور · ${strings.digit(viewer?.unusedDice?.size ?: 0)} تاس · ${strings.digit(viewer?.hand?.size ?: 0)} کارت",
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else if (state.phaseEnum() == DowPhase.COLONY_PHASE) {
                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.milestoneConfirm()
                            onResolveColonyPhase()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dow_resolve_colony_phase_btn"),
                    ) {
                        Text(
                            text = strings.resolveColonyPhase,
                            color = IvoryCardSurface,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                    ) {
                        // Full action-die set, unspent first: the selectable indices stay aligned
                        // with viewer.unusedDice, while spent dice trail the row dimmed so a
                        // consumed die never simply vanishes from the tray.
                        val allDice = viewer?.let { DowDiceSystem.legacyDice(it) }.orEmpty()
                        val unspentDice = allDice.filter { !it.spent }
                        val spentDice = allDice.filter { it.spent }
                        if (unspentDice.isEmpty()) {
                            item(key = "dow_dice_status") {
                                Text(
                                    text = if (isMyTurn) strings.t("All Action Dice spent", "همه تاس‌های اقدام مصرف شدند")
                                    else strings.t("Waiting for ${state.activePlayer()?.name ?: "turn"}...", "منتظر نوبت ${state.activePlayer()?.name ?: ""}..."),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                            }
                        }
                        itemsIndexed(unspentDice, key = { _, die -> die.id }) { idx, die ->
                            DowPhysicalActionDie(
                                value = die.rank,
                                selected = idx == selectedDieIndex,
                                enabled = isMyTurn,
                                testTagName = "dow_action_die_$idx",
                                onClick = {
                                    haptics.diceRoll()
                                    onSelectDie(if (selectedDieIndex == idx) -1 else idx)
                                },
                            )
                        }
                        itemsIndexed(spentDice, key = { _, die -> "spent_${die.id}" }) { idx, die ->
                            DowSpentActionDie(
                                rank = die.rank,
                                strings = strings,
                                modifier = Modifier.testTag("dow_action_die_spent_$idx"),
                            )
                        }
                    }

                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.cardTap()
                            onEndTurn()
                        },
                        enabled = isMyTurn,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dow_end_turn_btn"),
                        contentPaddingHorizontal = 12.dp,
                    ) {
                        Icon(Icons.Default.SkipNext, contentDescription = null, tint = IvoryCardSurface, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = strings.endTurn,
                            color = IvoryCardSurface,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                    }

                    if (trayExpanded) {
                        // One tap flips between half page and full page, so the mode is
                        // reachable without hunting for the chevron.
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                setTrayMode(
                                    if (trayMode == DowTrayMode.FULL) DowTrayMode.HALF else DowTrayMode.FULL,
                                )
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = DeadOfWinterPalette.FrostTableSlate,
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("dow_tray_fullscreen_btn"),
                        ) {
                            Text(
                                text = if (trayMode == DowTrayMode.FULL) {
                                    strings.t("Half", "نیمه")
                                } else {
                                    strings.t("Full", "تمام")
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = BurnishedGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            setTrayMode(
                                when (trayMode) {
                                    DowTrayMode.COLLAPSED -> DowTrayMode.HALF
                                    DowTrayMode.HALF -> DowTrayMode.COLLAPSED
                                    DowTrayMode.FULL -> DowTrayMode.COLLAPSED
                                },
                            )
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dow_command_deck_toggle_btn"),
                    ) {
                        Icon(
                            imageVector = if (trayExpanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                            contentDescription = if (trayExpanded) {
                                strings.t("Collapse command tray", "بستن پنل دستور")
                            } else {
                                strings.t("Expand command tray", "باز کردن پنل دستور")
                            },
                            tint = BurnishedGold,
                        )
                    }
                }

                // The manual tip lives in the header row, not the chip row, so the four tab
                // labels get the full width they need to render without truncation.
                DowHelpTip(
                    textEn = "Survivors shows your living roster and die actions; Hand holds item cards; Crisis opens the current crisis; Log is the shared table chronicle.",
                    textFa = "بازمانده‌ها فهرست زنده و اقدام‌های تاس را نشان می‌دهد؛ دست کارت‌های کالا را دارد؛ بحران بحران فعلی را باز می‌کند؛ گزارش تاریخچه مشترک میز است.",
                    strings = strings,
                    compact = true,
                    testTag = "dow_footer_help_tip",
                )
            }

            // A banked free move (from a fuel card) must be visible, otherwise the card
            // simply disappears from hand with no explanation.
            if ((viewer?.freeMoves ?: 0) > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = DeadOfWinterPalette.FrostTableSlate,
                    border = BorderStroke(1.dp, DeadOfWinterPalette.SymbolFuel),
                    modifier = Modifier.testTag("dow_free_move_chip"),
                ) {
                    Text(
                        text = strings.t(
                            "Free quiet move ready — pick a location",
                            "یک حرکت بی‌صدای آماده دارید — یک مکان انتخاب کنید",
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.SymbolFuel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // 2. TAB SWITCHER — four equal chips with no help tip sharing the row, so each chip
            // gets ~93dp on a 412dp screen (~77dp after the chip's 8dp side padding).
            val deckChipLabelStyle = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = trayExpanded && activeTab == DowDeckTab.SURVIVORS,
                    onClick = { setActiveTab(DowDeckTab.SURVIVORS) },
                    label = { Text(strings.survivors, style = deckChipLabelStyle, maxLines = 1) },
                    modifier = Modifier.weight(1f).testTag("dow_tab_survivors"),
                )
                FilterChip(
                    selected = trayExpanded && activeTab == DowDeckTab.HAND,
                    onClick = { setActiveTab(DowDeckTab.HAND) },
                    label = {
                        Text(
                            "${strings.hand} (${strings.digit(viewer?.hand?.size ?: 0)})",
                            style = deckChipLabelStyle,
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("dow_tab_hand"),
                )
                FilterChip(
                    selected = trayExpanded && activeTab == DowDeckTab.OBJECTIVES,
                    onClick = { setActiveTab(DowDeckTab.OBJECTIVES) },
                    label = { Text(strings.crisis, style = deckChipLabelStyle, maxLines = 1) },
                    modifier = Modifier.weight(1f).testTag("dow_tab_objectives"),
                )
                FilterChip(
                    selected = trayExpanded && activeTab == DowDeckTab.TABLE,
                    onClick = { setActiveTab(DowDeckTab.TABLE) },
                    label = { Text(strings.log, style = deckChipLabelStyle, maxLines = 1) },
                    modifier = Modifier.weight(1f).testTag("dow_tab_table"),
                )
            }

            // 3. COLLAPSIBLE TAB CONTENT
            AnimatedVisibility(
                visible = trayExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
                modifier = if (trayMode == DowTrayMode.FULL) Modifier.weight(1f) else Modifier,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        // The Survivors roster is taller than the phone tray viewport: let the
                        // whole tab scroll so the printed ability (now pinned first) and the die
                        // action row stay reachable instead of being silently clipped.
                        .then(if (trayMode == DowTrayMode.FULL) Modifier.fillMaxHeight() else Modifier)
                        .then(
                            if (activeTab == DowDeckTab.SURVIVORS || trayMode == DowTrayMode.FULL) {
                                Modifier.verticalScroll(rememberScrollState())
                            } else {
                                Modifier
                            },
                        ),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
            when (activeTab) {
                DowDeckTab.SURVIVORS -> {
                    val living = viewer?.livingSurvivors().orEmpty()
                    if (living.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp),
                        ) {
                            items(living, key = { it.instanceId }) { surv ->
                                val def = state.survivorCard(surv.cardId) ?: return@items
                                DowPhysicalSurvivorCard(
                                    survivor = surv,
                                    def = def,
                                    playerColorIndex = viewer?.colorIndex ?: 0,
                                    selected = surv.instanceId == selectedSurvivor?.instanceId,
                                    selectedDieValue = selectedDieVal,
                                    strings = strings,
                                    onClick = {
                                        haptics.cardTap()
                                        onSelectSurvivor(surv.instanceId)
                                    },
                                )
                            }
                        }

                        // Direct Die-Driven Action Bar for the Selected Survivor
                        if (selectedSurvivor != null && selectedDef != null && isMyTurn) {
                            val hasDie = selectedDieVal != null
                            val canAttack = hasDie && selectedDieVal >= selectedDef.attack
                            val canSearch = hasDie && selectedDieVal >= selectedDef.search && selectedSurvivor.locationId != DowBoard.COLONY_ID
                            val atColony = selectedSurvivor.locationId == DowBoard.COLONY_ID
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Button(
                                    onClick = onAttackZombie,
                                    enabled = canAttack,
                                    colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.BiohazardCrimson),
                                    modifier = Modifier.heightIn(min = 42.dp).testTag("dow_action_attack_btn"),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Default.Gavel, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${strings.attack} (${strings.digit(selectedDef.attack)}+)", maxLines = 1)
                                }
                                Button(
                                    onClick = { onSearch(0) },
                                    enabled = canSearch,
                                    colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.GlacierIceDeep),
                                    modifier = Modifier.heightIn(min = 42.dp).testTag("dow_action_search_btn"),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Default.Search, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${strings.search} (${strings.digit(selectedDef.search)}+)", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onBarricade,
                                    enabled = hasDie,
                                    modifier = Modifier.heightIn(min = 42.dp).testTag("dow_action_barricade_btn"),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Default.Build, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.barricade, maxLines = 1)
                                }
                                if (atColony && state.colony.waste.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = onCleanWaste,
                                        enabled = hasDie,
                                        modifier = Modifier.heightIn(min = 42.dp).testTag("dow_action_clean_waste_btn"),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Default.CleaningServices, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.cleanWaste, maxLines = 1)
                                    }
                                }
                                if (!selectedDef.passive && !selectedSurvivor.abilityUsedThisRound && selectedDef.abilityText.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { onUseAbility(selectedSurvivor.instanceId) },
                                        enabled = selectedDef.abilityCost == 0 || hasDie,
                                        modifier = Modifier.heightIn(min = 42.dp).testTag("dow_action_ability_btn"),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Default.Star, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.ability, maxLines = 1)
                                    }
                                }
                                if (state.colony.food > 0 && selectedDieVal != null && selectedDieVal < 6) {
                                    OutlinedButton(
                                        onClick = { onSpendFood(1, selectedDieIndex) },
                                        modifier = Modifier.heightIn(min = 42.dp).testTag("dow_action_spend_food_btn"),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Default.Restaurant, null, tint = DeadOfWinterPalette.SymbolFood, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${strings.spendFood} (+1)", maxLines = 1)
                                    }
                                }
                                if (atColony && state.settings.hasModule(DowModule.IMPROVEMENTS) && state.colony.improvements.any { !it.completed }) {
                                    OutlinedButton(
                                        onClick = onBuildImprovement,
                                        enabled = selectedDieVal != null && selectedDieVal >= 3,
                                        modifier = Modifier.heightIn(min = 42.dp).testTag("dow_action_build_imp_btn"),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Default.Build, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.buildImprovement, maxLines = 1)
                                    }
                                }
                                val raxxon = state.raxxon
                                if (raxxon != null && selectedSurvivor.locationId == DowBoard.RAXXON && raxxon.placedDice.size < 2) {
                                    OutlinedButton(
                                        onClick = onContainRaxxon,
                                        enabled = selectedDieVal != null && selectedDieVal in raxxon.containmentCode,
                                        modifier = Modifier.heightIn(min = 42.dp).testTag("dow_action_contain_raxxon_btn"),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Default.Lock, null, tint = DeadOfWinterPalette.DespairViolet, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.containRaxxon, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                DowDeckTab.HAND -> {
                    val hand = viewer?.hand.orEmpty()
                    val crisisSymbols = state.currentCrisis()?.preventSymbols.orEmpty()
                    if (hand.isEmpty()) {
                        Text(
                            text = strings.t("Your hand is empty — search outer locations to find supplies.", "دست شما خالی است — مکان‌های بیرونی را جست‌وجو کنید."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp),
                        ) {
                            itemsIndexed(hand) { idx, itemId ->
                                val item = DowContent.itemById(itemId) ?: return@itemsIndexed
                                val matches = item.symbols.any { it in crisisSymbols }
                                DowPhysicalItemCard(
                                    item = item,
                                    selected = itemId in selectedCardIds,
                                    matchesCrisis = matches,
                                    strings = strings,
                                    onClick = {
                                        haptics.cardTap()
                                        // Tap opens the per-card action sheet; multi-select stays
                                        // reachable through the sheet's own selection row.
                                        itemActionSheetId = itemId
                                    },
                                )
                            }
                        }
                        if (isMyTurn && selectedCardIds.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { onPlayItem(selectedCardIds.first(), selectedSurvivor?.instanceId) },
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("dow_play_item_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                                ) {
                                    Text(strings.playItem, maxLines = 1)
                                }
                                Button(
                                    onClick = onAddSelectedToCrisis,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("dow_add_crisis_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.CrisisHeaderCrimson),
                                ) {
                                    Text("${strings.addToCrisis} (${strings.digit(selectedCardIds.size)})", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                DowDeckTab.OBJECTIVES -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val mainEval = DowEngine.evaluateMainObjective(state)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${strings.objective}: ${if (strings.isPersian) mainEval.objective.titleFa else mainEval.objective.titleEn} (${strings.ratio(mainEval.progress, mainEval.target)})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (strings.isPersian) mainEval.objective.goal.descriptionFa else mainEval.objective.goal.descriptionEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        state.currentCrisis()?.let { crisis ->
                            DowPhysicalCrisisCard(
                                crisis = crisis,
                                contributedCount = state.crisisContributions.sumOf { it.itemIds.size },
                                requiredCount = DowEngine.crisisNeeded(state),
                                strings = strings,
                            )
                            OutlinedButton(
                                onClick = onOpenCrisisOverlay,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .testTag("dow_open_crisis_board_btn"),
                                border = BorderStroke(1.2.dp, DeadOfWinterPalette.CrisisHeaderCrimson),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = DeadOfWinterPalette.CrisisHeaderCrimson,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.t("Open Parchment Crisis Board", "گشودن تابلو بحران"),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        viewer?.let { p ->
                            DowHiddenObjectiveFlipCard(
                                state = state,
                                viewer = p,
                                strings = strings,
                                onOpenBetrayerPanel = onOpenBetrayerPanel,
                            )
                        }
                    }
                }

                DowDeckTab.TABLE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 210.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.players.forEach { player ->
                            val isActive = state.activePlayer()?.id == player.id
                            val canExile = isMyTurn && viewer != null && player.id != viewer.id &&
                                !player.isExiled && !player.isEliminated && !viewer.votedThisTurn && state.isBetrayalEnabled()
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    width = if (isActive) 1.5.dp else 1.dp,
                                    color = if (isActive) BurnishedGold else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    PixelAvatarMedallion(
                                        avatarId = player.avatarId,
                                        ringColor = DeadOfWinterPalette.standeeColor(player.colorIndex),
                                        size = 34.dp,
                                        isActive = isActive,
                                        isBot = player.isBot,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = player.name + if (player.isExiled) " (${strings.exile})" else "",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${strings.survivors}: ${strings.digit(player.livingSurvivors().size)} · ${strings.hand}: ${strings.digit(player.hand.size)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (canExile) {
                                        OutlinedButton(
                                            onClick = { onVoteToExile(player.id) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.testTag("dow_exile_btn_${player.id}"),
                                        ) {
                                            Text(strings.exile, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    if (canHostKick && !player.isBot && player.disconnectedAtEpochMs != null) {
                                        OutlinedButton(
                                            onClick = { onKickPlayer(player.id) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        ) {
                                            Text(strings.t("Bot", "ربات"), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }

                        // Recent Field Log Entries
                        state.log.takeLast(5).reversed().forEach { entry ->
                            if (entry.privateToPlayerId == null || entry.privateToPlayerId == viewer?.id) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Default.Warning, null, tint = BurnishedGold, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "R${strings.digit(entry.round)} · ${entry.summary}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
                }
            }
        }
    }

    // Per-card Hand action sheet: every supported action with a plain-language explanation.
    val sheetItem = itemActionSheetId?.let { DowContent.itemById(it) }
    if (sheetItem != null && viewer != null) {
        DowItemActionSheet(
            item = sheetItem,
            viewer = viewer,
            crisis = state.currentCrisis(),
            isMyTurn = isMyTurn,
            selectedForCrisis = sheetItem.id in selectedCardIds,
            strings = strings,
            onDismiss = { itemActionSheetId = null },
            onPlay = { targetSurvivorId ->
                itemActionSheetId = null
                onPlayItem(sheetItem.id, targetSurvivorId)
            },
            onEquip = { targetSurvivorId ->
                itemActionSheetId = null
                onPlayItem(sheetItem.id, targetSurvivorId)
            },
            onContributeToCrisis = {
                itemActionSheetId = null
                // Include this card in the selection, then reuse the existing multi-contribute
                // action so the old addCardsToCrisis path stays the single source of truth.
                if (sheetItem.id !in selectedCardIds) onToggleCard(sheetItem.id)
                onAddSelectedToCrisis()
            },
            onToggleSelection = {
                itemActionSheetId = null
                onToggleCard(sheetItem.id)
            },
        )
    }
}

/**
 * Spent action die: the same physical face, dimmed to ~35% with a crimson X badge, so the tray
 * keeps the whole roll visible instead of dropping consumed dice. It is never clickable; the
 * selectable indices only ever address the unspent prefix of [DowDiceSystem.legacyDice].
 */
@Composable
private fun DowSpentActionDie(
    rank: Int,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.alpha(0.35f)) {
            DowPhysicalActionDie(
                value = rank,
                selected = false,
                spent = true,
                enabled = false,
            )
        }
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(16.dp),
            shape = CircleShape,
            color = DeadOfWinterPalette.BiohazardCrimson,
            border = BorderStroke(1.dp, DeadOfWinterPalette.SnowdriftPaper),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = strings.t("Spent die", "تاس مصرف‌شده"),
                    tint = DeadOfWinterPalette.SnowdriftPaper,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}

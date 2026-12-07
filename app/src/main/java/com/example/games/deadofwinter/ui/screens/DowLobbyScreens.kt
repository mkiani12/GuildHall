@file:OptIn(ExperimentalLayoutApi::class)

package com.example.games.deadofwinter.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.multiplayer.nearby.NearbyRadioHelper
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.preparation.GamePreparationOverlay
import com.example.core.profile.PixelAvatarImage
import com.example.core.profile.SeatAvatarPickerDialog
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowBotDifficulty
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowObjectiveDef
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.ui.DowMotion
import com.example.games.deadofwinter.ui.DowMotionProvider
import com.example.games.deadofwinter.ui.DowPaperStock
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.ui.DowType
import com.example.games.deadofwinter.ui.components.DowArchiveDialog
import com.example.games.deadofwinter.ui.components.DowArchiveTab
import com.example.games.deadofwinter.ui.components.DowGlyph
import com.example.games.deadofwinter.ui.components.DowGlyphIcon
import com.example.games.deadofwinter.ui.components.DowPaper
import com.example.games.deadofwinter.ui.components.DowWaxSeal
import com.example.games.deadofwinter.ui.components.drawDowGlyph
import com.example.games.deadofwinter.ui.dowPress
import com.example.games.deadofwinter.ui.dowReveal
import com.example.games.deadofwinter.ui.rememberDowMotion
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import kotlinx.coroutines.delay

/*
 * THE FROSTLINE LEDGER — lobby.
 *
 * The lobby is a story-led landing on the dark table: a printed hero, a mode ticket, the selected
 * story as a case dossier, a deck of original typographic story posters, the seats, and a collapsed
 * rules file. The Start tray is always on the table and always explains why it cannot be pressed.
 *
 * Only this file and DowTutorialScreen.kt are owned here. Foundation primitives (DowPaper, glyphs,
 * motion) are called, never redefined.
 */

// ---------------------------------------------------------------------------
// Public screens
// ---------------------------------------------------------------------------

@Composable
fun DowPassAndPlayLobbyScreen(
    uiState: DowUiState,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    onBack: () -> Unit,
    onStartMatch: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenTutorial: (() -> Unit)? = null,
    onOpenNearby: (() -> Unit)? = null,
) {
    var avatarPickerSeatId by remember { mutableStateOf<String?>(null) }
    var showResumeDialog by remember { mutableStateOf(false) }
    var reducedOverride by rememberSaveable { mutableStateOf(false) }

    val systemMotion = rememberDowMotion()
    val effectiveReduced = reducedOverride || systemMotion.reduced
    val flash = remember { LobbyFlashState() }
    val scenarios = remember(uiState.settings) { DowContent.scenariosFor(uiState.settings) }
    val selectedScenario = uiState.settings.scenarioId?.let { id ->
        scenarios.firstOrNull { it.id == id } ?: DowContent.mainObjectiveById(id)
    }
    val validation = passAndPlayValidation(uiState.passAndPlaySeats, strings)

    LaunchedEffect(uiState.bannerMessage) {
        uiState.bannerMessage?.let {
            flash.show(it)
            viewModel.dismissBanner()
        }
    }

    val startOrResume: () -> Unit = {
        if (uiState.savedLocalMatch != null) {
            showResumeDialog = true
        } else {
            viewModel.startPassAndPlayMatch()
            if (viewModel.uiState.value.gameState != null) onStartMatch()
        }
    }

    DowLobbyShell(
        strings = strings,
        reducedMotion = effectiveReduced,
        flash = flash,
        hero = DowHeroSpec(
            modeStamp = strings.passAndPlay,
            kicker = strings.t("A CROSSROADS GAME", "بازی چهارراه‌ها"),
            title = strings.title,
            tagline = strings.sixDoorsOneStove,
            storyStamp = selectedScenario?.let { storyCaseLine(it, scenarios, strings) }
                ?: strings.t("CASE 00 · THE DECK CHOOSES", "پرونده ۰۰ · دسته انتخاب می‌کند"),
        ),
        onBack = onBack,
        onOpenTutorial = onOpenTutorial,
        sticky = { layout ->
            PassAndPlayStartTray(
                strings = strings,
                layout = layout,
                seats = uiState.passAndPlaySeats,
                scenario = selectedScenario,
                validation = validation,
                hasSavedMatch = uiState.savedLocalMatch != null,
                onStart = startOrResume,
                flash = flash,
            )
        },
    ) { layout ->
        PassAndPlayBody(
            layout = layout,
            strings = strings,
            uiState = uiState,
            viewModel = viewModel,
            scenarios = scenarios,
            selectedScenario = selectedScenario,
            flash = flash,
            reducedMotion = effectiveReduced,
            systemReduced = systemMotion.reduced,
            onReducedMotionChange = { reducedOverride = it },
            onOpenTutorial = onOpenTutorial,
            onOpenNearby = onOpenNearby,
            onPickAvatar = { avatarPickerSeatId = it },
            onResumeSaved = { showResumeDialog = true },
        )
    }

    avatarPickerSeatId?.let { seatId ->
        uiState.passAndPlaySeats.firstOrNull { it.id == seatId }?.let { seat ->
            SeatAvatarPickerDialog(
                seatName = seat.name,
                currentAvatarId = seat.avatarId,
                onSelect = {
                    viewModel.updatePassAndPlaySeatAvatar(seatId, it)
                    avatarPickerSeatId = null
                },
                onDismiss = { avatarPickerSeatId = null },
            )
        }
    }
    val savedMatch = uiState.savedLocalMatch
    if (showResumeDialog && savedMatch != null) {
        ResumeOrRestartDialog(
            strings = strings,
            summaryText = if (strings.isPersian) {
                savedMatch.progressFa
            } else {
                savedMatch.progressEn
            },
            onResume = {
                showResumeDialog = false
                if (viewModel.resumeSavedLocalMatch()) onStartMatch()
            },
            onRestart = {
                showResumeDialog = false
                viewModel.restartLocalMatch()
                if (viewModel.uiState.value.gameState != null) onStartMatch()
            },
            onDismiss = { showResumeDialog = false },
        )
    }
    uiState.activePreparation?.let { prep ->
        GamePreparationOverlay(
            state = prep,
            localSeatId = null,
            isPassAndPlay = true,
            isHostOrLocal = true,
            isPersian = strings.isPersian,
            onRollDie = viewModel::rollPreparationDie,
            onRollAllRemaining = viewModel::rollAllPendingPreparationDice,
            onPickColor = viewModel::pickPreparationColor,
            onLaunchMatch = {
                viewModel.launchPreparedMatch()
                if (viewModel.uiState.value.gameState != null) onStartMatch()
            },
            onCancel = viewModel::cancelPreparation,
        )
    }
}

@Composable
fun DowNearbyLobbyScreen(
    uiState: DowUiState,
    nearbyState: com.example.core.multiplayer.nearby.NearbyConnectionUiState,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    onBack: () -> Unit,
    onStartMatch: () -> Unit,
    onOpenPassAndPlay: (() -> Unit)? = null,
    onOpenTutorial: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var pendingNearbyAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var reducedOverride by rememberSaveable { mutableStateOf(false) }
    val permissionsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants.values.all { it }) pendingNearbyAction?.invoke()
        pendingNearbyAction = null
    }
    val requestPermissions: (() -> Unit) -> Unit = { action ->
        val required = NearbyRadioHelper.requiredPermissionsForSdk(Build.VERSION.SDK_INT)
        val missing = required.filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isEmpty()) {
            action()
        } else {
            pendingNearbyAction = action
            permissionsLauncher.launch(missing.toTypedArray())
        }
    }

    val systemMotion = rememberDowMotion()
    val effectiveReduced = reducedOverride || systemMotion.reduced
    val flash = remember { LobbyFlashState() }
    val isHost = nearbyState.role == NearbyRole.HOST
    val isGuest = nearbyState.role == NearbyRole.GUEST
    val scenarios = remember(uiState.settings) { DowContent.scenariosFor(uiState.settings) }
    val selectedScenario = uiState.settings.scenarioId?.let { id ->
        scenarios.firstOrNull { it.id == id } ?: DowContent.mainObjectiveById(id)
    }
    val roster = uiState.nearbyRoster
    val nearbyReason = when {
        !isHost -> null
        roster.size < 2 -> strings.t("Invite one more survivor or add a bot", "یک بازمانده دیگر دعوت کن یا ربات اضافه کن")
        else -> null
    }

    LaunchedEffect(uiState.bannerMessage) {
        uiState.bannerMessage?.let {
            flash.show(it)
            viewModel.dismissBanner()
        }
    }

    DowLobbyShell(
        strings = strings,
        reducedMotion = effectiveReduced,
        flash = flash,
        hero = DowHeroSpec(
            modeStamp = strings.nearby,
            kicker = strings.t("LOCAL TABLE · NO INTERNET", "میز محلی · بدون اینترنت"),
            title = strings.title,
            tagline = strings.t(
                "Phones around the table. The host keeps the story.",
                "گوشی‌ها دور میز. داستان پیش میزبان می‌ماند.",
            ),
            storyStamp = selectedScenario?.let { storyCaseLine(it, scenarios, strings) }
                ?: strings.t("CASE 00 · THE DECK CHOOSES", "پرونده ۰۰ · دسته انتخاب می‌کند"),
        ),
        onBack = {
            viewModel.stopNearbySession()
            onBack()
        },
        onOpenTutorial = onOpenTutorial,
        sticky = { layout ->
            NearbyStartTray(
                strings = strings,
                layout = layout,
                nearbyState = nearbyState,
                roster = roster,
                selectedScenario = selectedScenario,
                reason = nearbyReason,
                flash = flash,
                onHost = { requestPermissions { viewModel.startNearbyHost() } },
                onFind = { requestPermissions { viewModel.startNearbyScan() } },
                onReconnect = viewModel::reconnectToNearbyMatch,
                onStart = {
                    viewModel.startNearbyMatchAsHost()
                    if (viewModel.uiState.value.gameState != null) onStartMatch()
                },
            )
        },
    ) { layout ->
        NearbyLobbyBody(
            layout = layout,
            strings = strings,
            uiState = uiState,
            nearbyState = nearbyState,
            scenarios = scenarios,
            selectedScenario = selectedScenario,
            isHost = isHost,
            isGuest = isGuest,
            flash = flash,
            reducedMotion = effectiveReduced,
            systemReduced = systemMotion.reduced,
            onReducedMotionChange = { reducedOverride = it },
            onOpenPassAndPlay = onOpenPassAndPlay,
            onOpenTutorial = onOpenTutorial,
            onHost = { requestPermissions { viewModel.startNearbyHost() } },
            onFind = { requestPermissions { viewModel.startNearbyScan() } },
            onConnect = { endpoint, name -> viewModel.connectToNearbyTable(endpoint, name) },
            onStop = viewModel::stopNearbySession,
            onAddBot = viewModel::addNearbyBot,
            onRemoveBot = viewModel::removeNearbyBot,
            onSetScenario = viewModel::setScenario,
            onToggleSet = viewModel::toggleSet,
            onToggleModule = viewModel::toggleModule,
            onToggleVariant = viewModel::toggleVariant,
            onBotDifficulty = viewModel::setBotDifficulty,
            onCrossroads = viewModel::setCrossroadsEnabled,
            onMature = viewModel::setMatureContentEnabled,
            onBetrayal = viewModel::setBetrayalGuaranteed,
            selectedSet = uiState.settings.scenarioId,
        )
    }
}

// ---------------------------------------------------------------------------
// Shell, layout, table, hero
// ---------------------------------------------------------------------------

private class LobbyFlashState {
    var message by mutableStateOf<String?>(null)
        private set

    fun show(text: String) {
        message = text
    }

    fun clear() {
        message = null
    }
}

private data class DowLobbyLayout(
    val wide: Boolean,
    val short: Boolean,
    val twoPane: Boolean,
    val heroHeight: Dp,
    val pad: Dp,
    val paneGap: Dp,
)

private data class DowHeroSpec(
    val modeStamp: String,
    val kicker: String,
    val title: String,
    val tagline: String,
    val storyStamp: String,
)

private fun lobbyLayout(width: Dp, height: Dp): DowLobbyLayout {
    val wide = width >= 900.dp
    val short = height < 400.dp
    return DowLobbyLayout(
        wide = wide,
        short = short,
        twoPane = wide || width > height || width >= 600.dp,
        heroHeight = when {
            short -> 104.dp
            wide -> 128.dp
            height < 600.dp -> 128.dp
            else -> 158.dp
        },
        pad = when {
            wide -> 24.dp
            width >= 600.dp -> 16.dp
            else -> 12.dp
        },
        paneGap = if (wide) 20.dp else 12.dp,
    )
}

@Composable
private fun DowLobbyShell(
    strings: DowStrings,
    reducedMotion: Boolean,
    flash: LobbyFlashState,
    hero: DowHeroSpec,
    onBack: () -> Unit,
    onOpenTutorial: (() -> Unit)?,
    sticky: @Composable (DowLobbyLayout) -> Unit,
    body: @Composable (DowLobbyLayout) -> Unit,
) {
    var archiveTab by remember { mutableStateOf<DowArchiveTab?>(null) }
    LaunchedEffect(flash.message) {
        val shown = flash.message ?: return@LaunchedEffect
        delay(LobbyToastMs.toLong())
        if (flash.message == shown) flash.clear()
    }

    DowMotionProvider(reducedMotion) {
        CompositionLocalProvider(LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            val motion = rememberDowMotion()
            Box(Modifier.fillMaxSize()) {
                TableBackdrop()
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val layout = lobbyLayout(maxWidth, maxHeight)
                    Column(Modifier.fillMaxSize()) {
                        LobbyHero(
                            spec = hero,
                            strings = strings,
                            layout = layout,
                            onBack = onBack,
                            onOpenRules = { archiveTab = DowArchiveTab.RULES },
                            onOpenArchive = { archiveTab = DowArchiveTab.STORIES },
                            onOpenTutorial = onOpenTutorial,
                        )
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            body(layout)
                        }
                        sticky(layout)
                    }
                    AnimatedVisibility(
                        visible = flash.message != null,
                        enter = fadeIn(tween(motion.duration(DowMotion.ToastIn), easing = DowMotion.EmphasizedDecelerate)) +
                            slideInVertically(tween(motion.duration(DowMotion.ToastIn))) { it / 3 },
                        exit = fadeOut(tween(motion.duration(DowMotion.ToastOut))),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = if (layout.short) 76.dp else 84.dp, start = 16.dp, end = 16.dp),
                    ) {
                        InkStamp(message = flash.message.orEmpty(), strings = strings)
                    }
                }
            }
            archiveTab?.let { tab ->
                DowArchiveDialog(
                    strings = strings,
                    initialTab = tab,
                    onDismiss = { archiveTab = null },
                )
            }
        }
    }
}

@Composable
private fun TableBackdrop() {
    val specks = remember {
        val random = java.util.Random(1954L)
        List(26) {
            Offset(random.nextFloat(), random.nextFloat() * 0.42f) to (1.2f + random.nextFloat() * 1.8f)
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(
            Brush.verticalGradient(
                listOf(DowTokens.TableEdge, DowTokens.TableWood, DowTokens.Table),
            ),
        )
        drawCircle(
            DowTokens.Lamp.copy(alpha = 0.055f),
            radius = size.width * 0.62f,
            center = Offset(size.width * 0.32f, -size.height * 0.04f),
        )
        drawCircle(
            DowTokens.Frost.copy(alpha = 0.035f),
            radius = size.width * 0.5f,
            center = Offset(size.width * 0.9f, size.height * 0.9f),
        )
        specks.forEach { (fraction, radius) ->
            drawCircle(
                DowTokens.Snow.copy(alpha = 0.05f + radius * 0.012f),
                radius,
                Offset(fraction.x * size.width, fraction.y * size.height),
            )
        }
        // One cup ring, bottom-trailing: the table is used, not a settings wallpaper.
        drawCircle(
            DowTokens.Rust.copy(alpha = 0.07f),
            size.minDimension * 0.11f,
            Offset(size.width * 0.88f, size.height * 0.96f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(size.minDimension * 0.008f),
        )
    }
}

@Composable
private fun LobbyHero(
    spec: DowHeroSpec,
    strings: DowStrings,
    layout: DowLobbyLayout,
    onBack: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenTutorial: (() -> Unit)?,
) {
    val fontScale = LocalDensity.current.fontScale
    val tightType = fontScale >= 1.3f
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val heroHeight = layout.heroHeight * fontScale.coerceIn(1f, 1.7f) + statusTop
    val titleStyle = DowType.display(strings.isPersian).copy(
        fontSize = when {
            layout.short -> if (strings.isPersian) 24.sp else 25.sp
            layout.wide -> 34.sp
            else -> if (strings.isPersian) 27.sp else 30.sp
        },
        lineHeight = when {
            layout.short -> 32.sp
            layout.wide -> 42.sp
            else -> if (strings.isPersian) 38.sp else 36.sp
        },
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(heroHeight)
            .background(DowTokens.Table),
    ) {
        Image(
            painter = painterResource(R.drawable.img_dead_of_winter_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            DowTokens.Table.copy(alpha = 0.34f),
                            DowTokens.Table.copy(alpha = 0.62f),
                            DowTokens.Table,
                        ),
                    ),
                ),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        if (strings.isPersian) {
                            listOf(Color.Transparent, DowTokens.Table.copy(alpha = 0.86f))
                        } else {
                            listOf(DowTokens.Table.copy(alpha = 0.86f), Color.Transparent)
                        },
                    ),
                ),
        )
        // A printed snow edge: the photo is a plate on the table.
        Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(10.dp)) {
            drawRect(DowTokens.Table)
            drawLine(DowTokens.Brass.copy(alpha = 0.45f), Offset(0f, 0f), Offset(size.width, 0f), 1f)
            drawLine(DowTokens.Snow.copy(alpha = 0.10f), Offset(0f, 2f), Offset(size.width, 2f), 1f)
        }

        if (layout.short) {
            Row(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    Modifier
                        .weight(1f)
                        .align(Alignment.Bottom),
                ) {
                    HeroTextBlock(spec, strings, titleStyle, showTagline = false, showKicker = true)
                }
                Column(Modifier.padding(top = 2.dp), horizontalAlignment = Alignment.End) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        ChromeIconButton(
                            description = strings.back,
                            onClick = onBack,
                        ) { BackArrow(strings.isPersian, DowTokens.Bone) }
                        ChromeTextChip(
                            glyph = DowGlyph.SEAL,
                            label = strings.rules,
                            onClick = onOpenRules,
                            labelVisible = !tightType,
                        )
                        ChromeTextChip(
                            glyph = DowGlyph.PINNED_SHEET,
                            label = strings.storyArchive,
                            onClick = onOpenArchive,
                            labelVisible = !tightType,
                        )
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxSize()) {
                Row(
                    Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 14.dp, end = 14.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChromeIconButton(description = strings.back, onClick = onBack) {
                        BackArrow(strings.isPersian, DowTokens.Bone)
                    }
                    Spacer(Modifier.weight(1f))
                    if (onOpenTutorial != null) {
                        ChromeTextChip(
                            glyph = DowGlyph.CROSSROADS,
                            label = strings.tutorial,
                            onClick = onOpenTutorial,
                            labelVisible = !tightType,
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    ChromeTextChip(
                        glyph = DowGlyph.SEAL,
                        label = strings.rules,
                        onClick = onOpenRules,
                        labelVisible = !tightType,
                    )
                    Spacer(Modifier.width(6.dp))
                    ChromeTextChip(
                        glyph = DowGlyph.PINNED_SHEET,
                        label = strings.storyArchive,
                        onClick = onOpenArchive,
                        labelVisible = !tightType,
                    )
                }
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                ) {
                    HeroTextBlock(
                        spec = spec,
                        strings = strings,
                        titleStyle = titleStyle,
                        showTagline = !layout.wide && layout.heroHeight >= 150.dp,
                        showKicker = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroTextBlock(
    spec: DowHeroSpec,
    strings: DowStrings,
    titleStyle: androidx.compose.ui.text.TextStyle,
    showTagline: Boolean,
    showKicker: Boolean,
) {
    Column(
        Modifier.dowReveal(visible = true),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (showKicker) {
            Text(
                spec.kicker,
                color = DowTokens.Brass,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = if (strings.isPersian) 0.sp else 1.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            spec.title,
            color = DowTokens.Bone,
            style = titleStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (showTagline) {
            Text(
                spec.tagline,
                color = DowTokens.Parchment.copy(alpha = 0.82f),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.width(3.dp).height(20.dp).background(DowTokens.Crimson))
            Text(
                spec.storyStamp,
                color = DowTokens.ParchmentLight,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (strings.isPersian) 0.sp else 0.7.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(8.dp))
            ModeStamp(spec.modeStamp, strings)
        }
    }
}

@Composable
private fun ModeStamp(label: String, strings: DowStrings) {
    Box(
        Modifier
            .border(1.dp, DowTokens.Brass.copy(alpha = 0.7f), RoundedCornerShape(2.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
    ) {
        Text(
            label.uppercase(),
            color = DowTokens.Hazard,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = if (strings.isPersian) 0.sp else 1.0.sp,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------
// Pass & play body
// ---------------------------------------------------------------------------

@Composable
private fun PassAndPlayBody(
    layout: DowLobbyLayout,
    strings: DowStrings,
    uiState: DowUiState,
    viewModel: DowSessionViewModel,
    scenarios: List<DowObjectiveDef>,
    selectedScenario: DowObjectiveDef?,
    flash: LobbyFlashState,
    reducedMotion: Boolean,
    systemReduced: Boolean,
    onReducedMotionChange: (Boolean) -> Unit,
    onOpenTutorial: (() -> Unit)?,
    onOpenNearby: (() -> Unit)?,
    onPickAvatar: (String) -> Unit,
    onResumeSaved: () -> Unit,
) {
    val selectedId = uiState.settings.scenarioId
    val onSelect: (String?) -> Unit = { id -> viewModel.setScenario(id) }

    if (layout.twoPane) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = layout.pad, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(layout.paneGap),
        ) {
            Column(
                Modifier
                    .weight(if (layout.wide) 1.5f else 1.35f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StoryDossier(
                    strings = strings,
                    scenarios = scenarios,
                    selectedScenario = selectedScenario,
                    selectedId = selectedId,
                    reducedMotion = reducedMotion,
                    onOpenTutorial = onOpenTutorial,
                )
                StoryDeck(
                    strings = strings,
                    scenarios = scenarios,
                    selectedId = selectedId,
                    shortScreen = layout.short,
                    wide = layout.wide,
                    horizontalPad = 0.dp,
                    readOnly = false,
                    onSelect = onSelect,
                )
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(DowTokens.Parchment.copy(alpha = 0.07f)))
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PassSeatsSection(
                    strings = strings,
                    uiState = uiState,
                    viewModel = viewModel,
                    flash = flash,
                    onPickAvatar = onPickAvatar,
                    bars = true,
                )
                ModeTickets(
                    strings = strings,
                    currentIsNearby = false,
                    onOpenTutorial = onOpenTutorial,
                    onOpenOtherMode = onOpenNearby,
                    otherModeLabel = strings.nearby,
                    otherModeBody = strings.t(
                        "Phones around the table, no internet.",
                        "گوشی‌ها دور میز، بدون اینترنت.",
                    ),
                )
                uiState.savedLocalMatch?.let { saved ->
                    SavedStoryTicket(
                        strings = strings,
                        progress = if (strings.isPersian) saved.progressFa else saved.progressEn,
                        onOpen = onResumeSaved,
                    )
                }
                RulesFile(
                    strings = strings,
                    settings = uiState.settings,
                    scenario = selectedScenario,
                    selectedBotDifficulty = uiState.selectedBotDifficulty,
                    preparationEnabled = uiState.preparationStageEnabled,
                    reducedMotion = reducedMotion,
                    systemReduced = systemReduced,
                    onToggleSet = viewModel::toggleSet,
                    onToggleModule = viewModel::toggleModule,
                    onToggleVariant = viewModel::toggleVariant,
                    onBotDifficulty = viewModel::setBotDifficulty,
                    onCrossroads = viewModel::setCrossroadsEnabled,
                    onMature = viewModel::setMatureContentEnabled,
                    onBetrayal = viewModel::setBetrayalGuaranteed,
                    onPreparation = viewModel::setPreparationStageEnabled,
                    onReducedMotionChange = onReducedMotionChange,
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = layout.pad, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "dossier") {
                StoryDossier(
                    strings = strings,
                    scenarios = scenarios,
                    selectedScenario = selectedScenario,
                    selectedId = selectedId,
                    reducedMotion = reducedMotion,
                    onOpenTutorial = onOpenTutorial,
                )
            }
            item(key = "seats") {
                PassSeatsSection(
                    strings = strings,
                    uiState = uiState,
                    viewModel = viewModel,
                    flash = flash,
                    onPickAvatar = onPickAvatar,
                    bars = false,
                )
            }
            item(key = "mode") {
                ModeTickets(
                    strings = strings,
                    currentIsNearby = false,
                    onOpenTutorial = onOpenTutorial,
                    onOpenOtherMode = onOpenNearby,
                    otherModeLabel = strings.nearby,
                    otherModeBody = strings.t(
                        "Phones around the table, no internet.",
                        "گوشی‌ها دور میز، بدون اینترنت.",
                    ),
                )
            }
            item(key = "deck") {
                StoryDeck(
                    strings = strings,
                    scenarios = scenarios,
                    selectedId = selectedId,
                    shortScreen = layout.short,
                    wide = layout.wide,
                    horizontalPad = 0.dp,
                    readOnly = false,
                    onSelect = onSelect,
                )
            }
            uiState.savedLocalMatch?.let { saved ->
                item(key = "saved") {
                    SavedStoryTicket(
                        strings = strings,
                        progress = if (strings.isPersian) saved.progressFa else saved.progressEn,
                        onOpen = onResumeSaved,
                    )
                }
            }
            item(key = "rules") {
                RulesFile(
                    strings = strings,
                    settings = uiState.settings,
                    scenario = selectedScenario,
                    selectedBotDifficulty = uiState.selectedBotDifficulty,
                    preparationEnabled = uiState.preparationStageEnabled,
                    reducedMotion = reducedMotion,
                    systemReduced = systemReduced,
                    onToggleSet = viewModel::toggleSet,
                    onToggleModule = viewModel::toggleModule,
                    onToggleVariant = viewModel::toggleVariant,
                    onBotDifficulty = viewModel::setBotDifficulty,
                    onCrossroads = viewModel::setCrossroadsEnabled,
                    onMature = viewModel::setMatureContentEnabled,
                    onBetrayal = viewModel::setBetrayalGuaranteed,
                    onPreparation = viewModel::setPreparationStageEnabled,
                    onReducedMotionChange = onReducedMotionChange,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Mode tickets
// ---------------------------------------------------------------------------

@Composable
private fun PassSeatsSection(
    strings: DowStrings,
    uiState: DowUiState,
    viewModel: DowSessionViewModel,
    flash: LobbyFlashState,
    onPickAvatar: (String) -> Unit,
    bars: Boolean,
) {
    SeatsPanel(
        strings = strings,
        seats = uiState.passAndPlaySeats,
        bars = bars,
        onAdd = {
            if (uiState.passAndPlaySeats.size >= 5) {
                flash.show(strings.t("Five survivors is the whole table", "پنج بازمانده کل میز است"))
            } else {
                viewModel.addPassAndPlaySeat()
            }
        },
        onRemove = { seat ->
            if (uiState.passAndPlaySeats.size <= 2) {
                flash.show(strings.t("At least two survivors must sit down", "حداقل دو بازمانده باید بنشینند"))
            } else {
                viewModel.removePassAndPlaySeat(seat.id)
            }
        },
        onName = { seat, name -> viewModel.updatePassAndPlaySeatName(seat.id, name) },
        onToggleBot = { seat -> viewModel.togglePassAndPlaySeatBot(seat.id) },
        onCycleDifficulty = { seat -> viewModel.cyclePassAndPlaySeatBotDifficulty(seat.id) },
        onCycleColor = { seat -> viewModel.cyclePassAndPlaySeatColor(seat.id) },
        onPickAvatar = onPickAvatar,
    )
}

@Composable
private fun ModeTickets(
    strings: DowStrings,
    currentIsNearby: Boolean,
    onOpenTutorial: (() -> Unit)?,
    onOpenOtherMode: (() -> Unit)?,
    otherModeLabel: String,
    otherModeBody: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DowPaper(
            modifier = Modifier.fillMaxWidth(),
            stock = DowPaperStock.MANILA,
            elevation = 7.dp,
            handlingSeed = 11,
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(DowTokens.Ink),
                        contentAlignment = Alignment.Center,
                    ) {
                        DowGlyphIcon(
                            if (currentIsNearby) DowGlyph.RADIO_TOWER else DowGlyph.HOUSE,
                            Modifier.size(26.dp),
                            color = if (currentIsNearby) DowTokens.Frost else DowTokens.Lamp,
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            strings.t("MODE", "حالت").uppercase(),
                            color = DowTokens.Oxblood,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = if (strings.isPersian) 0.sp else 1.4.sp,
                        )
                        Text(
                            if (currentIsNearby) strings.t("Local table", "میز محلی") else strings.passAndPlay,
                            color = DowTokens.Ink,
                            style = DowType.objectName(strings.isPersian).copy(fontSize = 15.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    DowWaxSeal(
                        if (currentIsNearby) "◎" else "★",
                        Modifier.size(30.dp),
                        color = if (currentIsNearby) DowTokens.Steel else DowTokens.Oxblood,
                        seed = if (currentIsNearby) 3 else 7,
                    )
                }
                Text(
                    if (currentIsNearby) {
                        strings.t(
                            "One host keeps the story. Everyone else joins the table; secrets still travel by hand.",
                            "یک میزبان داستان را نگه می‌دارد. بقیه به میز می‌پیوندند؛ رازها هنوز دست‌به‌دست می‌شوند.",
                        )
                    } else {
                        strings.t(
                            "One device, everyone in the room. The board passes hand to hand and the secrets keep their cover.",
                            "یک دستگاه، همه در یک اتاق. صفحه دست‌به‌دست می‌گردد و رازها پوشیده می‌مانند.",
                        )
                    },
                    color = DowTokens.InkMuted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onOpenTutorial != null) {
                        PaperAction(
                            label = strings.tutorial,
                            glyph = DowGlyph.CROSSROADS,
                            onClick = onOpenTutorial,
                            field = DowTokens.Moss,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        strings.t("Seats are set below", "صندلی‌ها پایین‌تر چیده می‌شوند"),
                        color = DowTokens.InkMuted,
                        fontSize = 11.sp,
                    )
                }
            }
        }
        ModeSwitchTicket(
            strings = strings,
            label = otherModeLabel,
            body = otherModeBody,
            onClick = onOpenOtherMode,
        )
    }
}

@Composable
private fun ModeSwitchTicket(
    strings: DowStrings,
    label: String,
    body: String,
    onClick: (() -> Unit)?,
) {
    val source = remember { MutableInteractionSource() }
    val clickableModifier = if (onClick != null) {
        Modifier
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .dowPress(source)
    } else {
        Modifier
    }
    Row(
        clickableModifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DowTokens.CardRadius))
            .background(DowTokens.Parchment.copy(alpha = 0.05f))
            .border(1.dp, DowTokens.Parchment.copy(alpha = 0.16f), RoundedCornerShape(DowTokens.CardRadius))
            .heightIn(min = 60.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) {
                if (onClick == null) stateDescription = strings.t("Opened from Guild Hall", "از تالار صنف باز می‌شود")
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DowGlyphIcon(
            DowGlyph.RADIO_TOWER,
            Modifier.size(20.dp),
            color = DowTokens.Parchment.copy(alpha = if (onClick != null) 0.9f else 0.4f),
        )
        Column(Modifier.weight(1f)) {
            Text(
                label,
                color = DowTokens.ParchmentLight.copy(alpha = if (onClick != null) 1f else 0.55f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (onClick != null) body else strings.t("Open it from Guild Hall", "از تالار صنف باز کنید"),
                color = DowTokens.Parchment.copy(alpha = 0.7f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onClick != null) {
            ChevronIcon(DowTokens.Brass, size = 16.dp, up = false, rtl = strings.isPersian)
        } else {
            Text(
                strings.t("GUILD HALL", "تالار صنف"),
                color = DowTokens.Brass.copy(alpha = 0.55f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = if (strings.isPersian) 0.sp else 1.0.sp,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Story dossier and deck
// ---------------------------------------------------------------------------

private fun storyCaseLine(
    scenario: DowObjectiveDef,
    scenarios: List<DowObjectiveDef>,
    strings: DowStrings,
): String {
    val index = scenarios.indexOfFirst { it.id == scenario.id }
    val number = if (index >= 0) index + 1 else 1
    val case = strings.t("CASE", "پرونده") + " " + strings.number(number.toString().padStart(2, '0'))
    val title = if (strings.isPersian) scenario.titleFa else scenario.titleEn
    return "$case · ${title.uppercase()}"
}

private fun storyGoalText(scenario: DowObjectiveDef, strings: DowStrings): String =
    if (strings.isPersian) scenario.goal.descriptionFa else scenario.goal.descriptionEn

private fun storySetLabel(set: DowSet, strings: DowStrings): String =
    if (strings.isPersian) set.labelFa else set.labelEn

private fun storyAccent(entry: StoryEntry): Color = when {
    entry.scenario == null -> DowTokens.Brass
    entry.scenario.set == DowSet.LONG_NIGHT -> DowTokens.Frost
    entry.scenario.set == DowSet.WARRING_COLONIES -> DowTokens.Rust
    entry.scenario.set == DowSet.PROMO -> DowTokens.Brass
    else -> DowTokens.Oxblood
}

private fun storyGlyph(entry: StoryEntry): DowGlyph = when {
    entry.scenario == null -> DowGlyph.SEAL
    entry.scenario.module == DowModule.RAXXON -> DowGlyph.FLASK
    entry.index % 3 == 0 -> DowGlyph.HOUSE
    entry.index % 3 == 1 -> DowGlyph.RADIO_TOWER
    else -> DowGlyph.CROSSROADS
}

private data class StoryEntry(
    val index: Int,
    val scenario: DowObjectiveDef?,
) {
    val key: String get() = scenario?.id ?: "random"
}

private fun storyEntries(scenarios: List<DowObjectiveDef>): List<StoryEntry> =
    listOf(StoryEntry(0, null)) + scenarios.mapIndexed { offset, scenario -> StoryEntry(offset + 1, scenario) }

@Composable
private fun StoryDossier(
    strings: DowStrings,
    scenarios: List<DowObjectiveDef>,
    selectedScenario: DowObjectiveDef?,
    selectedId: String?,
    reducedMotion: Boolean,
    onOpenTutorial: (() -> Unit)?,
) {
    val motion = rememberDowMotion()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LobbySectionLabel(strings.scenario, strings, color = DowTokens.ParchmentLight)
        DowPaper(
            modifier = Modifier.fillMaxWidth(),
            stock = DowPaperStock.FORM,
            elevation = 8.dp,
            handlingSeed = selectedId?.hashCode() ?: 1954,
        ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CaseStamp(
                    strings = strings,
                    text = if (selectedScenario == null) {
                        strings.t("CASE 00 · RANDOM DRAW", "پرونده ۰۰ · قرعه‌کشی")
                    } else {
                        val index = scenarios.indexOfFirst { it.id == selectedScenario.id }
                        strings.t("CASE", "پرونده") + " " +
                            strings.number(((index + 1).coerceAtLeast(1)).toString().padStart(2, '0'))
                    },
                )
                Spacer(Modifier.weight(1f))
                if (selectedScenario != null) {
                    Text(
                        storySetLabel(selectedScenario.set, strings).uppercase(),
                        color = DowTokens.InkMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (strings.isPersian) 0.sp else 0.9.sp,
                    )
                }
            }

            AnimatedContent(
                targetState = selectedId,
                transitionSpec = {
                    if (motion.reduced) {
                        fadeIn(tween(motion.duration(DowMotion.Draw), easing = DowMotion.EmphasizedDecelerate)) togetherWith
                            fadeOut(tween(motion.duration(DowMotion.Tap)))
                    } else {
                        (fadeIn(tween(motion.duration(DowMotion.Draw), easing = DowMotion.EmphasizedDecelerate)) +
                            slideInVertically(tween(motion.duration(DowMotion.Draw), easing = DowMotion.EmphasizedDecelerate)) { it / 28 }) togetherWith
                            fadeOut(tween(motion.duration(DowMotion.Tap), easing = DowMotion.Accelerate))
                    }
                },
                label = "storyReveal",
                modifier = Modifier.fillMaxWidth(),
            ) { id ->
                val scenario = id?.let { key -> scenarios.firstOrNull { it.id == key } ?: DowContent.mainObjectiveById(key) }
                if (scenario == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            strings.t("The deck chooses.", "دسته انتخاب می‌کند."),
                            color = DowTokens.Ink,
                            style = DowType.cardTitle(strings.isPersian).copy(
                                fontSize = if (strings.isPersian) 22.sp else 23.sp,
                            ),
                        )
                        Text(
                            strings.t(
                                "One of ${strings.number(scenarios.size)} stories is dealt at the table. Every story in the deck is a different winter.",
                                "یکی از ${strings.number(scenarios.size)} داستان روی میز پخش می‌شود. هر داستان در دسته یک زمستان دیگر است.",
                            ),
                            color = DowTokens.InkMuted,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StoryStamp(strings, strings.number(scenarios.size), strings.stories, DowTokens.Brass)
                            StoryStamp(strings, "∞", strings.round, DowTokens.Steel)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            if (strings.isPersian) scenario.titleFa else scenario.titleEn,
                            color = DowTokens.Ink,
                            style = DowType.cardTitle(strings.isPersian).copy(
                                fontSize = if (strings.isPersian) 23.sp else 25.sp,
                            ),
                        )
                        Text(
                            if (strings.isPersian) scenario.narrativeFa else scenario.narrativeEn,
                            color = DowTokens.InkMuted,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            StoryStamp(strings, strings.number(scenario.startingMorale), strings.morale, DowTokens.MossInk)
                            StoryStamp(strings, strings.number(scenario.rounds), strings.round, DowTokens.Brass)
                            StoryStamp(
                                strings,
                                "${strings.number(scenario.startZombiesColony)}+${strings.number(scenario.startZombiesLocations)}",
                                strings.zombies,
                                DowTokens.Oxblood,
                            )
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(DowTokens.Ink.copy(alpha = 0.18f)))
                        Text(
                            "${strings.goal}: ${storyGoalText(scenario, strings)}",
                            color = DowTokens.Ink,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        if (scenario.hardcoreGoal != scenario.goal) {
                            Text(
                                "${strings.challenge}: " +
                                    if (strings.isPersian) scenario.hardcoreGoal.descriptionFa else scenario.hardcoreGoal.descriptionEn,
                                color = DowTokens.Oxblood,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                            )
                        }
                    }
                }
            }

            if (onOpenTutorial != null) {
                PaperAction(
                    label = strings.tutorial,
                    glyph = DowGlyph.CROSSROADS,
                    onClick = onOpenTutorial,
                    field = DowTokens.Moss,
                )
            }
        }
        }
    }
}

@Composable
private fun StoryDeck(
    strings: DowStrings,
    scenarios: List<DowObjectiveDef>,
    selectedId: String?,
    shortScreen: Boolean,
    wide: Boolean,
    horizontalPad: Dp,
    readOnly: Boolean,
    onSelect: (String?) -> Unit,
) {
    val entries = remember(scenarios) { storyEntries(scenarios) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LobbySectionLabel(strings.stories, strings, color = DowTokens.ParchmentLight)
            Spacer(Modifier.weight(1f))
            DeckStack(count = entries.size, strings = strings)
        }
        Text(
            if (readOnly) {
                strings.t("The host chooses the story for the table.", "میزبان داستان میز را انتخاب می‌کند.")
            } else {
                strings.t("Tap a case to put it on the table.", "برای گذاشتن روی میز، یک پرونده را بزنید.")
            },
            color = DowTokens.Parchment.copy(alpha = 0.72f),
            fontSize = 11.sp,
        )
        if (wide) {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = horizontalPad)) {
                val gap = 8.dp
                val columns = if (maxWidth >= 520.dp) 3 else 2
                val maxCardWidth = 168.dp
                val cardWidth = ((maxWidth - gap * (columns - 1)) / columns).coerceAtMost(maxCardWidth)
                val cardHeight = 196.dp
                Column(verticalArrangement = Arrangement.spacedBy(gap), modifier = Modifier.fillMaxWidth()) {
                    entries.chunked(columns).forEach { rowEntries ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                        ) {
                            rowEntries.forEach { entry ->
                                StoryCard(
                                    entry = entry,
                                    strings = strings,
                                    selected = if (entry.scenario == null) selectedId == null else selectedId == entry.scenario.id,
                                    width = cardWidth,
                                    height = cardHeight,
                                    readOnly = readOnly,
                                    onSelect = { onSelect(entry.scenario?.id) },
                                )
                            }
                        }
                    }
                }
            }
        } else {
            StoryDeckRow(
                entries = entries,
                strings = strings,
                selectedId = selectedId,
                cardWidth = if (shortScreen) 136.dp else 148.dp,
                cardHeight = if (shortScreen) 164.dp else 176.dp,
                readOnly = readOnly,
                onSelect = onSelect,
            )
        }
    }
}

@Composable
private fun DeckStack(count: Int, strings: DowStrings) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.size(26.dp, 20.dp)) {
            repeat(3) { index ->
                drawRoundRect(
                    DowTokens.Parchment.copy(alpha = 0.45f + index * 0.14f),
                    topLeft = Offset(index * 3f, index * 2f),
                    size = Size(size.width - 8f, size.height - 6f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f),
                )
                drawRoundRect(
                    DowTokens.Ink.copy(alpha = 0.55f),
                    topLeft = Offset(index * 3f, index * 2f),
                    size = Size(size.width - 8f, size.height - 6f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(1f),
                )
            }
        }
        Text(
            strings.number(count),
            color = DowTokens.Brass,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            fontFamily = DowType.Instrument.fontFamily,
        )
        Text(
            strings.t("CASES", "پرونده"),
            color = DowTokens.Parchment.copy(alpha = 0.6f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
        )
    }
}

@Composable
private fun StoryDeckRow(
    entries: List<StoryEntry>,
    strings: DowStrings,
    selectedId: String?,
    cardWidth: Dp,
    cardHeight: Dp,
    readOnly: Boolean,
    onSelect: (String?) -> Unit,
) {
    val listState = rememberLazyListState()
    val motion = rememberDowMotion()
    val selectedIndex = remember(entries, selectedId) {
        entries.indexOfFirst { entry ->
            if (entry.scenario == null) selectedId == null else selectedId == entry.scenario.id
        }.coerceAtLeast(0)
    }
    LaunchedEffect(selectedId, entries.size) {
        if (entries.isNotEmpty()) {
            val info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == selectedIndex }
            val fullyVisible = info != null &&
                info.offset >= listState.layoutInfo.viewportStartOffset &&
                info.offset + info.size <= listState.layoutInfo.viewportEndOffset
            if (!fullyVisible) {
                if (motion.reduced) {
                    listState.scrollToItem(selectedIndex)
                } else {
                    listState.animateScrollToItem(selectedIndex)
                }
            }
        }
    }
    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        itemsIndexed(entries, key = { _, entry -> entry.key }) { _, entry ->
            StoryCard(
                entry = entry,
                strings = strings,
                selected = if (entry.scenario == null) selectedId == null else selectedId == entry.scenario.id,
                width = cardWidth,
                height = cardHeight,
                readOnly = readOnly,
                onSelect = { onSelect(entry.scenario?.id) },
            )
        }
    }
}

@Composable
private fun StoryCard(
    entry: StoryEntry,
    strings: DowStrings,
    selected: Boolean,
    width: Dp,
    height: Dp,
    readOnly: Boolean,
    onSelect: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val motion = rememberDowMotion()
    val density = LocalDensity.current
    val lift by animateDpAsState(
        targetValue = when {
            selected -> 4.dp
            hovered && !motion.reduced -> 2.dp
            else -> 0.dp
        },
        animationSpec = tween(motion.duration(DowMotion.Lift), easing = DowMotion.EmphasizedDecelerate),
        label = "storyCardLift",
    )
    val scale by animateFloatAsState(
        targetValue = if (selected && !motion.reduced) 1.02f else 1f,
        animationSpec = tween(motion.duration(DowMotion.Lift), easing = DowMotion.EmphasizedDecelerate),
        label = "storyCardScale",
    )
    val accent = storyAccent(entry)
    val title = entry.scenario?.let { if (strings.isPersian) it.titleFa else it.titleEn }
        ?: strings.t("Random", "تصادفی")
    val goal = entry.scenario?.let { storyGoalText(it, strings) }
        ?: strings.t("A new story each game", "هر بازی یک داستان تازه")
    val caseLabel = strings.t("CASE", "پرونده") + " " + strings.number(entry.index.toString().padStart(2, '0'))
    val semanticsText = buildString {
        append(caseLabel)
        append(". ")
        append(title)
        append(". ")
        append(goal)
        entry.scenario?.let {
            append(". ")
            append(strings.number(it.startingMorale))
            append(" ")
            append(strings.morale)
            append(", ")
            append(strings.number(it.rounds))
            append(" ")
            append(strings.round)
        }
    }
    val tapModifier = if (readOnly) {
        Modifier
    } else {
        Modifier
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onSelect)
            .hoverable(source, enabled = !motion.reduced)
            .dowPress(source)
    }
    Box(
        modifier = Modifier
            .width(width)
            .heightIn(min = height)
            .graphicsLayer {
                translationY = -with(density) { lift.toPx() }
                scaleX = scale
                scaleY = scale
            }
            .then(tapModifier)
            .semantics(mergeDescendants = true) {
                contentDescription = semanticsText
                this.selected = selected
                if (!readOnly) role = Role.Button
                if (readOnly) stateDescription = strings.t("Chosen by the host", "انتخاب میزبان")
            },
    ) {
        DowPaper(
            modifier = Modifier.fillMaxWidth(),
            stock = DowPaperStock.INDEX,
            selected = selected,
            elevation = if (selected) 10.dp else 6.dp,
            handlingSeed = entry.key.hashCode(),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(if (height >= 190.dp) 104.dp else if (height <= 168.dp) 74.dp else 86.dp),
                ) {
                    StoryPoster(
                        entry = entry,
                        accent = accent,
                        glyph = storyGlyph(entry),
                        modifier = Modifier.fillMaxSize(),
                    )
                    Text(
                        caseLabel,
                        color = DowTokens.Bone.copy(alpha = 0.20f),
                        fontSize = if (height >= 190.dp) 34.sp else 30.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = DowType.display(strings.isPersian).fontFamily,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 0.dp),
                    )
                    Text(
                        entry.scenario?.let { storySetLabel(it.set, strings) }
                            ?: strings.t("WHOLE DECK", "کل دسته"),
                        color = accent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (strings.isPersian) 0.sp else 1.0.sp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 4.dp, end = 5.dp)
                            .background(DowTokens.Ink.copy(alpha = 0.55f), RoundedCornerShape(2.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp).background(accent))
                }
                Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Text(
                        title,
                        color = DowTokens.Ink,
                        style = DowType.cardTitle(strings.isPersian).copy(
                            fontSize = if (strings.isPersian) 13.5.sp else 13.sp,
                            lineHeight = if (strings.isPersian) 19.sp else 16.sp,
                        ),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        goal,
                        color = DowTokens.InkMuted,
                        fontSize = 11.sp,
                        lineHeight = 13.5.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (entry.scenario != null) {
                            Text(
                                strings.number(entry.scenario.startingMorale),
                                color = DowTokens.Oxblood,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = DowType.Instrument.fontFamily,
                            )
                            Text(
                                " " + strings.morale,
                                color = DowTokens.InkMuted,
                                fontSize = 9.sp,
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                strings.number(entry.scenario.rounds),
                                color = DowTokens.Ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = DowType.Instrument.fontFamily,
                            )
                            Text(
                                " " + strings.round,
                                color = DowTokens.InkMuted,
                                fontSize = 9.sp,
                                maxLines = 1,
                            )
                        } else {
                            Text(
                                strings.t("DRAW", "قرعه"),
                                color = DowTokens.Brass,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = if (strings.isPersian) 0.sp else 1.0.sp,
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        if (selected) {
                            DowWaxSeal("✓", Modifier.size(24.dp), color = DowTokens.Oxblood, seed = entry.index + 3)
                        }
                    }
                }
            }
        }
        if (selected) {
            Box(
                Modifier
                    .fillMaxSize()
                    .border(1.5.dp, DowTokens.Brass, RoundedCornerShape(DowTokens.CardRadius)),
            )
        }
    }
}

@Composable
private fun StoryPoster(
    entry: StoryEntry,
    accent: Color,
    glyph: DowGlyph,
    modifier: Modifier = Modifier,
) {
    val specks = remember(entry.key) {
        val random = java.util.Random(entry.key.hashCode().toLong() * 31 + 1954L)
        List(14) {
            Offset(random.nextFloat(), random.nextFloat()) to (0.8f + random.nextFloat() * 1.4f)
        }
    }
    val streets = remember(entry.key) {
        val random = java.util.Random(entry.key.hashCode().toLong() + 77L)
        List(5) {
            Triple(
                0.12f + random.nextFloat() * 0.76f,
                0.18f + random.nextFloat() * 0.64f,
                0.1f + random.nextFloat() * 0.3f,
            )
        }
    }
    Canvas(modifier) {
        drawRect(Brush.linearGradient(listOf(DowTokens.Ink, DowTokens.TableWood)))
        // Faded district lots and a street line.
        streets.forEach { (x, y, len) ->
            drawLine(
                DowTokens.Parchment.copy(alpha = 0.13f),
                Offset(size.width * x, size.height * y),
                Offset(size.width * (x + len).coerceAtMost(0.95f), size.height * y),
                1f,
            )
            drawRect(
                DowTokens.Parchment.copy(alpha = 0.07f),
                topLeft = Offset(size.width * x, size.height * (y + 0.08f)),
                size = Size(size.width * len * 0.55f, size.height * 0.12f),
            )
        }
        drawLine(
            DowTokens.Parchment.copy(alpha = 0.25f),
            Offset(0f, size.height * 0.74f),
            Offset(size.width, size.height * 0.66f),
            1.2f,
        )
        // The landmark silhouette.
        withTransform({
            translate(left = size.width * 0.24f, top = size.height * 0.18f)
            scale(scaleX = 0.52f, scaleY = 0.52f, pivot = Offset.Zero)
        }) {
            drawDowGlyph(glyph, DowTokens.Bone.copy(alpha = 0.66f))
        }
        // Accent instrument rule.
        drawRect(
            accent.copy(alpha = 0.9f),
            topLeft = Offset(0f, size.height * 0.10f),
            size = Size(3.dp.toPx(), size.height * 0.58f),
        )
        specks.forEach { (fraction, radius) ->
            drawCircle(
                DowTokens.Snow.copy(alpha = 0.22f),
                radius,
                Offset(fraction.x * size.width, fraction.y * size.height),
            )
        }
        drawRect(
            Brush.verticalGradient(
                listOf(Color.Transparent, DowTokens.Ink.copy(alpha = 0.92f)),
                startY = size.height * 0.45f,
                endY = size.height,
            ),
        )
    }
}

@Composable
private fun CaseStamp(strings: DowStrings, text: String) {
    Box(
        Modifier
            .border(1.dp, DowTokens.Oxblood.copy(alpha = 0.7f), RoundedCornerShape(2.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
    ) {
        Text(
            text,
            color = DowTokens.Oxblood,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = if (strings.isPersian) 0.sp else 1.0.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun StoryStamp(strings: DowStrings, value: String, label: String, ink: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(ink.copy(alpha = 0.08f))
            .border(1.dp, ink.copy(alpha = 0.28f), RoundedCornerShape(3.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            value,
            color = ink,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            fontFamily = DowType.Instrument.fontFamily,
        )
        Text(
            label,
            color = DowTokens.InkMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------
// Seats
// ---------------------------------------------------------------------------

@Composable
private fun SeatsPanel(
    strings: DowStrings,
    seats: List<LobbySeat>,
    bars: Boolean,
    onAdd: () -> Unit,
    onRemove: (LobbySeat) -> Unit,
    onName: (LobbySeat, String) -> Unit,
    onToggleBot: (LobbySeat) -> Unit,
    onCycleDifficulty: (LobbySeat) -> Unit,
    onCycleColor: (LobbySeat) -> Unit,
    onPickAvatar: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LobbySectionLabel(strings.survivors, strings, color = DowTokens.ParchmentLight)
            Spacer(Modifier.weight(1f))
            Text(
                strings.ratio(seats.size, 5),
                color = DowTokens.Parchment.copy(alpha = 0.66f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = DowType.Instrument.fontFamily,
            )
        }
        seats.forEach { seat ->
            SeatRow(
                seat = seat,
                strings = strings,
                onRemove = { onRemove(seat) },
                onName = { name -> onName(seat, name) },
                onToggleBot = { onToggleBot(seat) },
                onCycleDifficulty = { onCycleDifficulty(seat) },
                onCycleColor = { onCycleColor(seat) },
                onPickAvatar = { onPickAvatar(seat.id) },
                showRemove = seats.size > 2,
            )
        }
        AddSeatRow(strings = strings, enabled = seats.size < 5, onClick = onAdd)
        if (!bars) {
            Text(
                strings.t(
                    "A survivor who leaves the table is simply not dealt in.",
                    "بازمانده‌ای که میز را ترک کند، کارت نمی‌گیرد.",
                ),
                color = DowTokens.Parchment.copy(alpha = 0.6f),
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        }
    }
}

@Composable
private fun SeatRow(
    seat: LobbySeat,
    strings: DowStrings,
    onRemove: () -> Unit,
    onName: (String) -> Unit,
    onToggleBot: () -> Unit,
    onCycleDifficulty: () -> Unit,
    onCycleColor: () -> Unit,
    onPickAvatar: () -> Unit,
    showRemove: Boolean,
) {
    val playerColor = DowTokens.playerColor(seat.colorIndex)
    DowPaper(
        modifier = Modifier.fillMaxWidth(),
        stock = DowPaperStock.INDEX,
        elevation = 4.dp,
        handlingSeed = seat.id.hashCode(),
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SeatAvatar(seat = seat, playerColor = playerColor, strings = strings, onClick = onPickAvatar)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    SeatNameField(
                        strings = strings,
                        value = seat.name,
                        enabled = !seat.isBot,
                        onValueChange = onName,
                    )
                    Text(
                        if (seat.isBot) {
                            strings.t("BOT · takes its turn on this device", "ربات · نوبت را روی همین دستگاه بازی می‌کند")
                        } else {
                            strings.t("HUMAN · holds the device on their turn", "انسانی · در نوبتش دستگاه را می‌گیرد")
                        },
                        color = DowTokens.InkMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ColorSwatch(
                    playerColor = playerColor,
                    strings = strings,
                    onClick = onCycleColor,
                )
                if (showRemove) {
                    ChromeIconButton(
                        description = strings.t("Remove survivor", "حذف بازمانده"),
                        onClick = onRemove,
                        size = 48.dp,
                        onPaper = true,
                    ) {
                        CrossIcon(DowTokens.Oxblood, 12.dp)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SeatRoleToggle(
                    strings = strings,
                    isBot = seat.isBot,
                    onToggle = onToggleBot,
                )
                if (seat.isBot) {
                    DifficultyChip(
                        strings = strings,
                        difficulty = DowBotDifficulty.fromNameSafe(seat.botDifficulty),
                        onClick = onCycleDifficulty,
                    )
                }
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SeatAvatar(seat: LobbySeat, playerColor: Color, strings: DowStrings, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .dowPress(source)
            .semantics {
                contentDescription = strings.t("Change portrait for ${seat.name}", "تغییر چهره ${seat.name}")
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(DowTokens.ParchmentLight)
                .border(2.dp, playerColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            PixelAvatarImage(seat.avatarId, Modifier.fillMaxSize().clip(CircleShape))
        }
        if (seat.host) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(DowTokens.Brass)
                    .border(1.dp, DowTokens.Ink, CircleShape),
            )
        }
    }
}

@Composable
private fun SeatNameField(
    strings: DowStrings,
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        textStyle = DowType.objectName(strings.isPersian).copy(
            fontSize = 15.sp,
            color = if (enabled) DowTokens.Ink else DowTokens.InkMuted,
        ),
        cursorBrush = SolidColor(DowTokens.Oxblood),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 34.dp)
            .drawBehind {
                drawLine(
                    DowTokens.Ink.copy(alpha = if (enabled) 0.30f else 0.12f),
                    Offset(0f, size.height - 1f),
                    Offset(size.width, size.height - 1f),
                    1f,
                )
            },
        decorationBox = { innerTextField ->
            Box(Modifier.fillMaxWidth().padding(bottom = 3.dp)) {
                if (value.isBlank()) {
                    Text(
                        strings.t("Name", "نام"),
                        color = DowTokens.InkMuted.copy(alpha = 0.5f),
                        fontSize = 14.sp,
                    )
                }
                innerTextField()
            }
        },
    )
}

@Composable
private fun SeatRoleToggle(strings: DowStrings, isBot: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, DowTokens.Ink.copy(alpha = 0.32f), RoundedCornerShape(4.dp)),
    ) {
        RoleSegment(
            label = strings.t("HUMAN", "انسانی"),
            selected = !isBot,
            field = DowTokens.MossInk,
            onClick = { if (isBot) onToggle() },
        )
        Box(Modifier.width(1.dp).height(48.dp).background(DowTokens.Ink.copy(alpha = 0.22f)))
        RoleSegment(
            label = strings.t("BOT", "ربات"),
            selected = isBot,
            field = DowTokens.Steel,
            onClick = { if (!isBot) onToggle() },
        )
    }
}

@Composable
private fun RoleSegment(label: String, selected: Boolean, field: Color, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier
            .heightIn(min = 48.dp)
            .background(if (selected) field.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(interactionSource = source, indication = null, role = Role.RadioButton, onClick = onClick)
            .dowPress(source)
            .padding(horizontal = 10.dp)
            .semantics {
                this.selected = selected
                role = Role.RadioButton
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) DowTokens.Ink else DowTokens.InkMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun DifficultyChip(strings: DowStrings, difficulty: DowBotDifficulty, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, DowTokens.Ink.copy(alpha = 0.28f), RoundedCornerShape(4.dp))
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .dowPress(source)
            .padding(horizontal = 10.dp)
            .semantics {
                contentDescription = strings.t("Bot difficulty", "سختی ربات")
                role = Role.Button
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            if (strings.isPersian) difficulty.labelFa else difficulty.labelEn,
            color = DowTokens.Ink,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        ChevronIcon(DowTokens.InkMuted, size = 12.dp, up = false)
    }
}

@Composable
private fun ColorSwatch(playerColor: Color, strings: DowStrings, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .dowPress(source)
            .semantics {
                contentDescription = strings.t("Seat colour", "رنگ صندلی")
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(playerColor)
                .border(1.5.dp, DowTokens.Ink.copy(alpha = 0.55f), CircleShape),
        )
    }
}

@Composable
private fun AddSeatRow(strings: DowStrings, enabled: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val border = if (enabled) DowTokens.Parchment.copy(alpha = 0.32f) else DowTokens.Parchment.copy(alpha = 0.12f)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(DowTokens.CardRadius))
            .border(1.dp, border, RoundedCornerShape(DowTokens.CardRadius))
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .dowPress(source)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Canvas(Modifier.size(16.dp)) {
            val color = if (enabled) DowTokens.Parchment else DowTokens.Parchment.copy(alpha = 0.3f)
            drawLine(color, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 1.8f, StrokeCap.Round)
            drawLine(color, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1.8f, StrokeCap.Round)
        }
        Text(
            strings.t("Add survivor", "افزودن بازمانده"),
            color = if (enabled) DowTokens.ParchmentLight else DowTokens.Parchment.copy(alpha = 0.4f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.weight(1f))
        Text(
            strings.t("MAX ${strings.number(5)}", "حداکثر ${strings.number(5)}"),
            color = DowTokens.Parchment.copy(alpha = 0.5f),
            fontSize = 10.sp,
            fontFamily = DowType.Instrument.fontFamily,
        )
    }
}

// ---------------------------------------------------------------------------
// Rules file
// ---------------------------------------------------------------------------

@Composable
private fun RulesFile(
    strings: DowStrings,
    settings: com.example.games.deadofwinter.model.DowGameSettings,
    scenario: DowObjectiveDef?,
    selectedBotDifficulty: DowBotDifficulty,
    preparationEnabled: Boolean,
    showPreparation: Boolean = true,
    reducedMotion: Boolean,
    systemReduced: Boolean,
    onToggleSet: (DowSet) -> Unit,
    onToggleModule: (DowModule) -> Unit,
    onToggleVariant: (DowVariant) -> Unit,
    onBotDifficulty: (DowBotDifficulty) -> Unit,
    onCrossroads: (Boolean) -> Unit,
    onMature: (Boolean) -> Unit,
    onBetrayal: (Boolean) -> Unit,
    onPreparation: (Boolean) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
) {
    var openKey by rememberSaveable { mutableStateOf<String?>(null) }
    val setSummary = settings.includedSets.mapNotNull { raw ->
        DowSet.entries.firstOrNull { it.name == raw }?.let { if (strings.isPersian) it.labelFa else it.labelEn }
    }.joinToString(" · ")
    val moduleSummary = if (settings.modules.isEmpty()) {
        strings.t("Core only", "فقط پایه")
    } else {
        settings.modules.mapNotNull { raw ->
            DowModule.entries.firstOrNull { it.name == raw }?.let { if (strings.isPersian) it.labelFa else it.labelEn }
        }.joinToString(" · ")
    }
    val variantSummary = settings.variants.mapNotNull { raw ->
        DowVariant.entries.firstOrNull { it.name == raw }?.let { if (strings.isPersian) it.labelFa else it.labelEn }
    }.joinToString(" · ").ifBlank { strings.t("Standard table", "میز استاندارد") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LobbySectionLabel(strings.rules, strings, color = DowTokens.ParchmentLight)
        DowPaper(
            modifier = Modifier.fillMaxWidth(),
            stock = DowPaperStock.MANILA,
            elevation = 6.dp,
            handlingSeed = 3,
        ) {
            Column(Modifier.padding(vertical = 4.dp)) {
                RuleAccordionRow(
                    strings = strings,
                    title = strings.t("World & expansions", "جهان و الحاقی‌ها"),
                    summary = setSummary,
                    open = openKey == "sets",
                    onToggle = { openKey = if (openKey == "sets") null else "sets" },
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DowSet.entries.forEach { set ->
                            RuleChip(
                                label = if (strings.isPersian) set.labelFa else set.labelEn,
                                selected = settings.hasSet(set),
                                field = DowTokens.MossInk,
                                onClick = { onToggleSet(set) },
                            )
                        }
                    }
                }
                RuleDivider()
                RuleAccordionRow(
                    strings = strings,
                    title = strings.modules,
                    summary = moduleSummary,
                    open = openKey == "modules",
                    onToggle = { openKey = if (openKey == "modules") null else "modules" },
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DowModule.entries.forEach { module ->
                            RuleChip(
                                label = if (strings.isPersian) module.labelFa else module.labelEn,
                                selected = settings.hasModule(module),
                                field = DowTokens.Brass,
                                onClick = { onToggleModule(module) },
                            )
                        }
                    }
                }
                RuleDivider()
                RuleAccordionRow(
                    strings = strings,
                    title = strings.variants,
                    summary = variantSummary,
                    open = openKey == "variants",
                    onToggle = { openKey = if (openKey == "variants") null else "variants" },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            DowVariant.entries.filter { it != DowVariant.FIRST_PLAYER_VOTE }.forEach { variant ->
                                RuleChip(
                                    label = if (strings.isPersian) variant.labelFa else variant.labelEn,
                                    selected = settings.hasVariant(variant),
                                    field = DowTokens.Crimson,
                                    onClick = { onToggleVariant(variant) },
                                )
                            }
                        }
                        Text(
                            strings.difficulty,
                            color = DowTokens.InkMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            DowBotDifficulty.entries.forEach { difficulty ->
                                RuleChip(
                                    label = if (strings.isPersian) difficulty.labelFa else difficulty.labelEn,
                                    selected = selectedBotDifficulty == difficulty,
                                    field = DowTokens.Steel,
                                    onClick = { onBotDifficulty(difficulty) },
                                )
                            }
                        }
                    }
                }
                RuleDivider()
                RuleAccordionRow(
                    strings = strings,
                    title = strings.t("Story briefing", "شرح داستان"),
                    summary = scenario?.let { if (strings.isPersian) it.titleFa else it.titleEn }
                        ?: strings.t("The deck chooses", "دسته انتخاب می‌کند"),
                    open = openKey == "briefing",
                    onToggle = { openKey = if (openKey == "briefing") null else "briefing" },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        scenario?.let { s ->
                            Text(
                                "${strings.setup}: " +
                                    if (strings.isPersian) s.setupFa else s.setupEn,
                                color = DowTokens.InkMuted,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                            )
                            Text(
                                "${strings.goal}: " + storyGoalText(s, strings),
                                color = DowTokens.Ink,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            if (s.hardcoreGoal != s.goal) {
                                Text(
                                    "${strings.challenge}: " +
                                        if (strings.isPersian) s.hardcoreGoal.descriptionFa else s.hardcoreGoal.descriptionEn,
                                    color = DowTokens.Oxblood,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                )
                            }
                            Text(
                                strings.t(
                                    "Hardcore starts at ${strings.number(s.hardcoreMorale)} morale.",
                                    "سخت‌گیرانه با ${strings.number(s.hardcoreMorale)} روحیه آغاز می‌شود.",
                                ),
                                color = DowTokens.InkMuted,
                                fontSize = 11.sp,
                            )
                        } ?: Text(
                            strings.t(
                                "Every story in the deck is a different winter. The table deals one at the start.",
                                "هر داستان در دسته یک زمستان دیگر است. میز یکی را در شروع پخش می‌کند.",
                            ),
                            color = DowTokens.InkMuted,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                        )
                    }
                }
                RuleDivider()
                RuleAccordionRow(
                    strings = strings,
                    title = strings.t("Table options", "گزینه‌های میز"),
                    summary = strings.t("Crossroads, tone, first player", "چهارراه‌ها، فضای بازی، نفر اول"),
                    open = openKey == "table",
                    onToggle = { openKey = if (openKey == "table") null else "table" },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SwitchLine(
                            label = strings.t("Crossroads stories", "داستان‌های چهارراه"),
                            checked = settings.crossroadsEnabled,
                            enabled = true,
                            onCheckedChange = onCrossroads,
                        )
                        SwitchLine(
                            label = strings.t("Mature crossroads", "چهارراه‌های بزرگسال"),
                            checked = settings.matureContentEnabled,
                            enabled = settings.crossroadsEnabled,
                            onCheckedChange = onMature,
                        )
                        SwitchLine(
                            label = strings.t("Guaranteed betrayer", "خیانتکار تضمین‌شده"),
                            checked = settings.betrayalGuaranteed,
                            enabled = !settings.isCoop(),
                            onCheckedChange = onBetrayal,
                        )
                        if (showPreparation) {
                            SwitchLine(
                                label = strings.t("Dice roll for first player", "تاس برای نفر اول"),
                                checked = preparationEnabled,
                                enabled = true,
                                onCheckedChange = onPreparation,
                            )
                        }
                        if (systemReduced) {
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    strings.reduceMotion,
                                    color = DowTokens.InkMuted,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    strings.t("SYSTEM REDUCED", "کاهش سیستمی"),
                                    color = DowTokens.Oxblood,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                                )
                            }
                        } else {
                            SwitchLine(
                                label = strings.reduceMotion,
                                checked = reducedMotion,
                                enabled = true,
                                onCheckedChange = onReducedMotionChange,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(DowTokens.Ink.copy(alpha = 0.14f)),
    )
}

@Composable
private fun RuleAccordionRow(
    strings: DowStrings,
    title: String,
    summary: String,
    open: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = rememberDowMotion()
    val rotation by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = tween(motion.duration(180), easing = DowMotion.EmphasizedDecelerate),
        label = "ruleChevron",
    )
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .semantics {
                    stateDescription = if (open) {
                        strings.t("Open", "باز")
                    } else {
                        strings.t("Closed", "بسته")
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    color = DowTokens.Ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!open) {
                    Text(
                        summary,
                        color = DowTokens.InkMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                Modifier.graphicsLayer {
                    rotationZ = if (motion.reduced) {
                        if (open) 180f else 0f
                    } else {
                        rotation
                    }
                },
            ) {
                ChevronIcon(DowTokens.InkMuted, size = 16.dp, up = false)
            }
        }
        AnimatedVisibility(
            visible = open,
            enter = fadeIn(tween(motion.duration(DowMotion.Settle))) +
                if (motion.reduced) {
                    androidx.compose.animation.EnterTransition.None
                } else {
                    expandVertically(tween(motion.duration(DowMotion.Settle)), expandFrom = Alignment.Top)
                },
            exit = fadeOut(tween(motion.duration(DowMotion.StampOut))) +
                if (motion.reduced) {
                    androidx.compose.animation.ExitTransition.None
                } else {
                    shrinkVertically(tween(motion.duration(DowMotion.StampOut)), shrinkTowards = Alignment.Top)
                },
        ) {
            Box(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
            }
        }
    }
}

@Composable
private fun RuleChip(label: String, selected: Boolean, field: Color, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) field.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                if (selected) 1.5.dp else 1.dp,
                if (selected) field else DowTokens.Ink.copy(alpha = 0.24f),
                RoundedCornerShape(4.dp),
            )
            .clickable(interactionSource = source, indication = null, role = Role.Checkbox, onClick = onClick)
            .dowPress(source)
            .padding(horizontal = 10.dp)
            .semantics {
                this.selected = selected
                role = Role.Checkbox
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (selected) {
            CheckIcon(field, 13.dp)
        }
        Text(
            label,
            color = DowTokens.Ink,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 2,
            modifier = Modifier.widthIn(max = 220.dp),
        )
    }
}

@Composable
private fun SwitchLine(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val motion = rememberDowMotion()
    val density = LocalDensity.current
    val offset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(motion.duration(DowMotion.Tap), easing = DowMotion.EmphasizedDecelerate),
        label = "switchKnob",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = if (enabled) DowTokens.Ink else DowTokens.InkMuted.copy(alpha = 0.5f),
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .width(44.dp)
                .height(26.dp)
                .clip(CircleShape)
                .background(
                    if (checked) DowTokens.Moss.copy(alpha = 0.72f) else DowTokens.Ink.copy(alpha = 0.18f),
                )
                .border(
                    1.dp,
                    if (checked) DowTokens.MossInk else DowTokens.Ink.copy(alpha = 0.26f),
                    CircleShape,
                )
                .padding(3.dp),
        ) {
            Box(
                Modifier
                    .size(18.dp)
                    .graphicsLayer { translationX = with(density) { offset.toPx() } }
                    .clip(CircleShape)
                    .background(if (checked) DowTokens.Bone else DowTokens.ParchmentLight)
                    .border(1.dp, DowTokens.Ink.copy(alpha = 0.35f), CircleShape),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Nearby body
// ---------------------------------------------------------------------------

@Composable
private fun NearbyLobbyBody(
    layout: DowLobbyLayout,
    strings: DowStrings,
    uiState: DowUiState,
    nearbyState: com.example.core.multiplayer.nearby.NearbyConnectionUiState,
    scenarios: List<DowObjectiveDef>,
    selectedScenario: DowObjectiveDef?,
    isHost: Boolean,
    isGuest: Boolean,
    flash: LobbyFlashState,
    reducedMotion: Boolean,
    systemReduced: Boolean,
    onReducedMotionChange: (Boolean) -> Unit,
    onOpenPassAndPlay: (() -> Unit)?,
    onOpenTutorial: (() -> Unit)?,
    onHost: () -> Unit,
    onFind: () -> Unit,
    onConnect: (String, String) -> Unit,
    onStop: () -> Unit,
    onAddBot: () -> Unit,
    onRemoveBot: (String) -> Unit,
    onSetScenario: (String?) -> Unit,
    onToggleSet: (DowSet) -> Unit,
    onToggleModule: (DowModule) -> Unit,
    onToggleVariant: (DowVariant) -> Unit,
    onBotDifficulty: (DowBotDifficulty) -> Unit,
    onCrossroads: (Boolean) -> Unit,
    onMature: (Boolean) -> Unit,
    onBetrayal: (Boolean) -> Unit,
    selectedSet: String?,
) {
    val storyPane: @Composable (Modifier) -> Unit = { modifier ->
        Column(
            modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StoryDossier(
                strings = strings,
                scenarios = scenarios,
                selectedScenario = selectedScenario,
                selectedId = selectedSet,
                reducedMotion = reducedMotion,
                onOpenTutorial = onOpenTutorial,
            )
            StoryDeck(
                strings = strings,
                scenarios = scenarios,
                selectedId = selectedSet,
                shortScreen = layout.short,
                wide = layout.wide,
                horizontalPad = 0.dp,
                readOnly = !isHost,
                onSelect = { id -> if (isHost) onSetScenario(id) },
            )
        }
    }
    val tablePane: @Composable (Modifier) -> Unit = { modifier ->
        Column(
            modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ModeTickets(
                strings = strings,
                currentIsNearby = true,
                onOpenTutorial = onOpenTutorial,
                onOpenOtherMode = onOpenPassAndPlay,
                otherModeLabel = strings.passAndPlay,
                otherModeBody = strings.t(
                    "One shared device, everyone in the room.",
                    "یک دستگاه مشترک، همه در یک اتاق.",
                ),
            )
            NearbyConnectionPanel(
                strings = strings,
                nearbyState = nearbyState,
                isHost = isHost,
                isGuest = isGuest,
                onHost = onHost,
                onFind = onFind,
                onConnect = onConnect,
                onStop = onStop,
            )
            NearbyRosterPanel(
                strings = strings,
                roster = uiState.nearbyRoster,
                isHost = isHost,
                onAddBot = {
                    if (uiState.nearbyRoster.size >= 5) {
                        flash.show(strings.t("Five survivors is the whole table", "پنج بازمانده کل میز است"))
                    } else {
                        onAddBot()
                    }
                },
                onRemoveBot = onRemoveBot,
            )
            if (isHost) {
                RulesFile(
                    strings = strings,
                    settings = uiState.settings,
                    scenario = selectedScenario,
                    selectedBotDifficulty = uiState.selectedBotDifficulty,
                    preparationEnabled = uiState.preparationStageEnabled,
                    showPreparation = false,
                    reducedMotion = reducedMotion,
                    systemReduced = systemReduced,
                    onToggleSet = onToggleSet,
                    onToggleModule = onToggleModule,
                    onToggleVariant = onToggleVariant,
                    onBotDifficulty = onBotDifficulty,
                    onCrossroads = onCrossroads,
                    onMature = onMature,
                    onBetrayal = onBetrayal,
                    onPreparation = { },
                    onReducedMotionChange = onReducedMotionChange,
                )
            }
        }
    }

    if (layout.twoPane) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = layout.pad, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(layout.paneGap),
        ) {
            Box(Modifier.weight(if (layout.wide) 1.5f else 1.3f).fillMaxHeight()) { storyPane(Modifier.fillMaxSize()) }
            Box(Modifier.width(1.dp).fillMaxHeight().background(DowTokens.Parchment.copy(alpha = 0.07f)))
            Box(Modifier.weight(1f).fillMaxHeight()) { tablePane(Modifier.fillMaxSize()) }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = layout.pad, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "mode") {
                ModeTickets(
                    strings = strings,
                    currentIsNearby = true,
                    onOpenTutorial = onOpenTutorial,
                    onOpenOtherMode = onOpenPassAndPlay,
                    otherModeLabel = strings.passAndPlay,
                    otherModeBody = strings.t(
                        "One shared device, everyone in the room.",
                        "یک دستگاه مشترک، همه در یک اتاق.",
                    ),
                )
            }
            item(key = "connection") {
                NearbyConnectionPanel(
                    strings = strings,
                    nearbyState = nearbyState,
                    isHost = isHost,
                    isGuest = isGuest,
                    onHost = onHost,
                    onFind = onFind,
                    onConnect = onConnect,
                    onStop = onStop,
                )
            }
            item(key = "roster") {
                NearbyRosterPanel(
                    strings = strings,
                    roster = uiState.nearbyRoster,
                    isHost = isHost,
                    onAddBot = {
                        if (uiState.nearbyRoster.size >= 5) {
                            flash.show(strings.t("Five survivors is the whole table", "پنج بازمانده کل میز است"))
                        } else {
                            onAddBot()
                        }
                    },
                    onRemoveBot = onRemoveBot,
                )
            }
            item(key = "dossier") {
                StoryDossier(
                    strings = strings,
                    scenarios = scenarios,
                    selectedScenario = selectedScenario,
                    selectedId = selectedSet,
                    reducedMotion = reducedMotion,
                    onOpenTutorial = onOpenTutorial,
                )
            }
            item(key = "deck") {
                StoryDeck(
                    strings = strings,
                    scenarios = scenarios,
                    selectedId = selectedSet,
                    shortScreen = layout.short,
                    wide = layout.wide,
                    horizontalPad = 0.dp,
                    readOnly = !isHost,
                    onSelect = { id -> if (isHost) onSetScenario(id) },
                )
            }
            if (isHost) {
                item(key = "rules") {
                    RulesFile(
                        strings = strings,
                        settings = uiState.settings,
                        scenario = selectedScenario,
                        selectedBotDifficulty = uiState.selectedBotDifficulty,
                        preparationEnabled = uiState.preparationStageEnabled,
                        reducedMotion = reducedMotion,
                        systemReduced = systemReduced,
                        onToggleSet = { },
                        onToggleModule = { },
                        onToggleVariant = { },
                        onBotDifficulty = { },
                        onCrossroads = { },
                        onMature = { },
                        onBetrayal = { },
                        onPreparation = { },
                        onReducedMotionChange = onReducedMotionChange,
                    )
                }
            }
        }
    }
}

@Composable
private fun NearbyConnectionPanel(
    strings: DowStrings,
    nearbyState: com.example.core.multiplayer.nearby.NearbyConnectionUiState,
    isHost: Boolean,
    isGuest: Boolean,
    onHost: () -> Unit,
    onFind: () -> Unit,
    onConnect: (String, String) -> Unit,
    onStop: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LobbySectionLabel(strings.nearby, strings, color = DowTokens.ParchmentLight)
        DowPaper(
            modifier = Modifier.fillMaxWidth(),
            stock = DowPaperStock.MANILA,
            elevation = 7.dp,
            handlingSeed = 5,
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(DowTokens.Ink),
                        contentAlignment = Alignment.Center,
                    ) {
                        DowGlyphIcon(
                            DowGlyph.RADIO_TOWER,
                            Modifier.size(26.dp),
                            color = when {
                                isHost -> DowTokens.Lamp
                                isGuest -> DowTokens.Frost
                                else -> DowTokens.Parchment
                            },
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            when {
                                isHost -> strings.t("HOSTING A TABLE", "میزبان میز")
                                isGuest -> strings.t("AT A TABLE", "کنار میز")
                                else -> strings.t("NO TABLE YET", "هنوز میزی نیست")
                            },
                            color = DowTokens.Oxblood,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = if (strings.isPersian) 0.sp else 1.2.sp,
                        )
                        Text(
                            nearbyState.statusMessage,
                            color = DowTokens.InkMuted,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                        )
                    }
                }
                nearbyState.errorMessage?.let { error ->
                    Text(
                        error,
                        color = DowTokens.Crimson,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaperAction(
                        label = strings.t("Host", "میزبان"),
                        glyph = DowGlyph.HOUSE,
                        onClick = onHost,
                        field = DowTokens.Moss,
                        enabled = nearbyState.role == NearbyRole.IDLE,
                        modifier = Modifier.weight(1f),
                    )
                    PaperAction(
                        label = strings.t("Find table", "یافتن میز"),
                        glyph = DowGlyph.RADIO_TOWER,
                        onClick = onFind,
                        field = DowTokens.InkSoft,
                        enabled = nearbyState.role == NearbyRole.IDLE,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (nearbyState.role != NearbyRole.IDLE) {
                    Text(
                        strings.t("Stop the table", "پایان میز"),
                        color = DowTokens.Oxblood,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button, onClick = onStop)
                            .padding(vertical = 14.dp),
                    )
                }
            }
        }
        if (nearbyState.discoveredTables.isNotEmpty() && nearbyState.role == NearbyRole.IDLE) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                nearbyState.discoveredTables.forEach { table ->
                    DowPaper(
                        modifier = Modifier.fillMaxWidth(),
                        stock = DowPaperStock.INDEX,
                        elevation = 4.dp,
                        handlingSeed = table.endpointId.hashCode(),
                        onClick = { onConnect(table.endpointId, table.tableName) },
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DowGlyphIcon(DowGlyph.RADIO_TOWER, Modifier.size(18.dp), color = DowTokens.MossInk)
                            Text(
                                table.tableName,
                                color = DowTokens.Ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                strings.t("JOIN", "ورود"),
                                color = DowTokens.MossInk,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NearbyRosterPanel(
    strings: DowStrings,
    roster: List<LobbySeat>,
    isHost: Boolean,
    onAddBot: () -> Unit,
    onRemoveBot: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LobbySectionLabel(strings.survivors, strings, color = DowTokens.ParchmentLight)
            Spacer(Modifier.weight(1f))
            Text(
                strings.ratio(roster.size, 5),
                color = DowTokens.Parchment.copy(alpha = 0.66f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = DowType.Instrument.fontFamily,
            )
        }
        if (roster.isEmpty()) {
            DowPaper(
                modifier = Modifier.fillMaxWidth(),
                stock = DowPaperStock.FORM,
                elevation = 4.dp,
                handlingSeed = 6,
            ) {
                Text(
                    strings.t(
                        "No one has sat down yet. Host a table, or join one nearby.",
                        "هنوز کسی ننشسته. میزی بساز یا به میز نزدیک بپیوند.",
                    ),
                    color = DowTokens.InkMuted,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
        roster.forEach { seat ->
            DowPaper(
                modifier = Modifier.fillMaxWidth(),
                stock = DowPaperStock.INDEX,
                elevation = 3.dp,
                handlingSeed = seat.id.hashCode(),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(DowTokens.ParchmentLight)
                                .border(2.dp, DowTokens.playerColor(seat.colorIndex), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            PixelAvatarImage(seat.avatarId, Modifier.fillMaxSize().clip(CircleShape))
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            seat.name,
                            color = DowTokens.Ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (seat.host) {
                                Text(
                                    strings.t("HOST", "میزبان"),
                                    color = DowTokens.Oxblood,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                                )
                            }
                            if (seat.isBot) {
                                Text(
                                    strings.t("BOT", "ربات"),
                                    color = DowTokens.Steel,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                                )
                            }
                            if (!seat.host && !seat.isBot) {
                                Text(
                                    strings.t("GUEST", "مهمان"),
                                    color = DowTokens.MossInk,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                                )
                            }
                        }
                    }
                    if (seat.isBot && isHost) {
                        ChromeIconButton(
                            description = strings.t("Remove bot", "حذف ربات"),
                            onClick = { onRemoveBot(seat.id) },
                            size = 48.dp,
                            onPaper = true,
                        ) {
                            CrossIcon(DowTokens.Oxblood, 12.dp)
                        }
                    }
                }
            }
        }
        if (isHost && roster.size < 5) {
            AddSeatRow(strings = strings, enabled = true, onClick = onAddBot)
        }
    }
}

// ---------------------------------------------------------------------------
// Start trays
// ---------------------------------------------------------------------------

private data class StartValidation(val ready: Boolean, val reason: String?)

private fun passAndPlayValidation(seats: List<LobbySeat>, strings: DowStrings): StartValidation {
    val reason = when {
        seats.size < 2 -> strings.t(
            "Need ${strings.number(2)} survivors",
            "${strings.number(2)} بازمانده لازم است",
        )
        seats.none { !it.isBot } -> strings.t("Need one human", "یک بازیکن انسانی لازم است")
        seats.size > 5 -> strings.t(
            "${strings.number(5)} seats at most",
            "حداکثر ${strings.number(5)} صندلی",
        )
        else -> null
    }
    return StartValidation(reason == null, reason)
}

@Composable
private fun PassAndPlayStartTray(
    strings: DowStrings,
    layout: DowLobbyLayout,
    seats: List<LobbySeat>,
    scenario: DowObjectiveDef?,
    validation: StartValidation,
    hasSavedMatch: Boolean,
    onStart: () -> Unit,
    flash: LobbyFlashState,
) {
    val storyTitle = scenario?.let { if (strings.isPersian) it.titleFa else it.titleEn }
        ?: strings.t("Random story", "داستان تصادفی")
    StartTray(
        layout = layout,
        primaryLabel = strings.start,
        primaryEnabled = validation.ready,
        onPrimary = {
            if (validation.ready) onStart() else validation.reason?.let(flash::show)
        },
        summary = {
            Text(
                "${strings.number(seats.size)} ${strings.survivors} · $storyTitle",
                color = DowTokens.Ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                when {
                    validation.reason != null -> validation.reason
                    hasSavedMatch -> strings.t("Saved story ready to resume", "داستان ذخیره‌شده آماده ادامه")
                    else -> strings.t("Ready to deal", "آماده پخش")
                },
                color = if (validation.reason != null) DowTokens.Oxblood else DowTokens.MossInk,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        stateText = validation.reason,
    )
}

@Composable
private fun NearbyStartTray(
    strings: DowStrings,
    layout: DowLobbyLayout,
    nearbyState: com.example.core.multiplayer.nearby.NearbyConnectionUiState,
    roster: List<LobbySeat>,
    selectedScenario: DowObjectiveDef?,
    reason: String?,
    flash: LobbyFlashState,
    onHost: () -> Unit,
    onFind: () -> Unit,
    onReconnect: () -> Unit,
    onStart: () -> Unit,
) {
    val isHost = nearbyState.role == NearbyRole.HOST
    val isGuest = nearbyState.role == NearbyRole.GUEST
    val storyTitle = selectedScenario?.let { if (strings.isPersian) it.titleFa else it.titleEn }
        ?: strings.t("Random story", "داستان تصادفی")
    val label = when {
        isHost -> strings.start
        isGuest -> strings.t("Reconnect", "اتصال دوباره")
        else -> strings.t("Find a table", "یافتن میز")
    }
    val enabled = when {
        isHost -> reason == null
        isGuest -> true
        else -> true
    }
    StartTray(
        layout = layout,
        primaryLabel = label,
        primaryEnabled = enabled,
        onPrimary = {
            when {
                isHost && enabled -> onStart()
                isHost -> reason?.let(flash::show)
                isGuest -> onReconnect()
                else -> onFind()
            }
        },
        summary = {
            Text(
                when {
                    isHost -> "${strings.number(roster.size)} ${strings.survivors} · $storyTitle"
                    isGuest -> strings.t("Seated at a local table", "نشسته کنار یک میز محلی")
                    else -> nearbyState.statusMessage
                },
                color = DowTokens.Ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                when {
                    isHost && reason != null -> reason
                    isHost -> strings.t("The host starts the story", "میزبان داستان را شروع می‌کند")
                    isGuest -> strings.t("Waiting for the host", "در انتظار میزبان")
                    else -> strings.t("Host or join a table above", "بالاتر میزی بساز یا بپیوند")
                },
                color = if (isHost && reason != null) DowTokens.Oxblood else DowTokens.InkMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        stateText = if (isHost) reason else null,
    )
}

@Composable
private fun StartTray(
    layout: DowLobbyLayout,
    primaryLabel: String,
    primaryEnabled: Boolean,
    onPrimary: () -> Unit,
    summary: @Composable ColumnScope.() -> Unit,
    stateText: String?,
) {
    val fontScale = LocalDensity.current.fontScale
    val summaryHeight = 56.dp + 48.dp * (fontScale.coerceIn(1f, 2f) - 1f)
    Box(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(DowTokens.TableWood, DowTokens.TableEdge),
                ),
            )
            .drawBehind {
                drawLine(DowTokens.Brass.copy(alpha = 0.35f), Offset(0f, 0f), Offset(size.width, 0f), 1f)
            }
            .navigationBarsPadding()
            .padding(horizontal = if (layout.pad > 12.dp) layout.pad else 12.dp, vertical = 8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DowPaper(
                modifier = Modifier.weight(1f).height(summaryHeight),
                stock = DowPaperStock.FORM,
                elevation = 4.dp,
                handlingSeed = 9,
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    summary()
                }
            }
            PrimaryButton(
                label = primaryLabel,
                enabled = primaryEnabled,
                onClick = onPrimary,
                stateText = stateText,
            )
        }
    }
}

@Composable
private fun PrimaryButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    stateText: String?,
) {
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier
            .heightIn(min = 56.dp)
            .widthIn(min = 172.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(
                if (enabled) {
                    Brush.verticalGradient(listOf(DowTokens.Oxblood, DowTokens.Blood))
                } else {
                    Brush.verticalGradient(listOf(DowTokens.InkSoft.copy(alpha = 0.6f), DowTokens.Ink.copy(alpha = 0.8f)))
                },
            )
            .border(
                1.dp,
                if (enabled) DowTokens.Brass.copy(alpha = 0.8f) else DowTokens.Parchment.copy(alpha = 0.2f),
                RoundedCornerShape(4.dp),
            )
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .dowPress(source)
            .padding(horizontal = 16.dp)
            .semantics {
                this.stateDescription = stateText ?: label
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Canvas(Modifier.size(14.dp)) {
                val path = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, size.height / 2f)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(
                    path,
                    if (enabled) DowTokens.Bone else DowTokens.Parchment.copy(alpha = 0.5f),
                )
            }
            Text(
                label,
                color = if (enabled) DowTokens.Bone else DowTokens.Parchment.copy(alpha = 0.6f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = if (label.any { it in '\u0600'..'\u06FF' }) 0.sp else 0.6.sp,
                maxLines = 2,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Saved story
// ---------------------------------------------------------------------------

@Composable
private fun SavedStoryTicket(strings: DowStrings, progress: String, onOpen: () -> Unit) {
    DowPaper(
        modifier = Modifier.fillMaxWidth(),
        stock = DowPaperStock.INDEX,
        elevation = 5.dp,
        handlingSeed = 12,
        onClick = onOpen,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DowGlyphIcon(DowGlyph.PINNED_SHEET, Modifier.size(22.dp), color = DowTokens.Oxblood)
            Column(Modifier.weight(1f)) {
                Text(
                    strings.t("Saved story", "داستان ذخیره‌شده"),
                    color = DowTokens.Oxblood,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (strings.isPersian) 0.sp else 1.0.sp,
                )
                Text(
                    progress,
                    color = DowTokens.InkMuted,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                strings.resume,
                color = DowTokens.MossInk,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Resume dialog (paper, not a stock AlertDialog)
// ---------------------------------------------------------------------------

@Composable
private fun ResumeOrRestartDialog(
    strings: DowStrings,
    summaryText: String,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        DowPaper(
            modifier = Modifier.fillMaxWidth(0.92f).heightIn(max = 520.dp),
            stock = DowPaperStock.FORM,
            elevation = 14.dp,
            handlingSeed = 21,
        ) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    strings.t("RESUME THE STORY?", "داستان ادامه یابد؟").uppercase(),
                    color = DowTokens.Oxblood,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (strings.isPersian) 0.sp else 1.2.sp,
                )
                Text(
                    strings.t("The table remembers this winter.", "میز این زمستان را به یاد دارد."),
                    color = DowTokens.Ink,
                    style = DowType.cardTitle(strings.isPersian).copy(
                        fontSize = if (strings.isPersian) 21.sp else 22.sp,
                    ),
                )
                Text(
                    summaryText,
                    color = DowTokens.InkMuted,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaperAction(
                        label = strings.resume,
                        glyph = DowGlyph.SEAL,
                        onClick = onResume,
                        field = DowTokens.Moss,
                        modifier = Modifier.weight(1f),
                    )
                    PaperAction(
                        label = strings.restart,
                        glyph = DowGlyph.CROSSROADS,
                        onClick = onRestart,
                        field = DowTokens.Oxblood,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    strings.cancel,
                    color = DowTokens.InkMuted,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .padding(vertical = 14.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Chrome, glyphs, small parts
// ---------------------------------------------------------------------------

@Composable
private fun LobbySectionLabel(text: String, strings: DowStrings, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(4.dp, 14.dp).background(color, RoundedCornerShape(1.dp)))
        Spacer(Modifier.width(6.dp))
        Text(
            if (strings.isPersian) text else text.uppercase(),
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = if (strings.isPersian) 0.sp else 1.4.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun ChromeIconButton(
    description: String,
    onClick: () -> Unit,
    size: Dp = 48.dp,
    onPaper: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (onPaper) DowTokens.Ink.copy(alpha = 0.05f) else DowTokens.Table.copy(alpha = 0.48f))
            .border(
                1.dp,
                if (onPaper) DowTokens.Ink.copy(alpha = 0.2f) else DowTokens.Parchment.copy(alpha = 0.28f),
                CircleShape,
            )
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .dowPress(source)
            .semantics {
                contentDescription = description
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
private fun ChromeTextChip(
    glyph: DowGlyph,
    label: String,
    onClick: () -> Unit,
    labelVisible: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(DowTokens.Table.copy(alpha = 0.48f))
            .border(1.dp, DowTokens.Parchment.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .dowPress(source)
            .padding(horizontal = 10.dp)
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        DowGlyphIcon(glyph, Modifier.size(15.dp), color = DowTokens.ParchmentLight)
        if (labelVisible) {
            Text(
                label,
                color = DowTokens.ParchmentLight,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun PaperAction(
    label: String,
    glyph: DowGlyph,
    onClick: () -> Unit,
    field: Color,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(field.copy(alpha = if (enabled) 0.92f else 0.28f))
            .border(
                1.dp,
                if (enabled) field else DowTokens.Ink.copy(alpha = 0.2f),
                RoundedCornerShape(4.dp),
            )
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .dowPress(source, enabled = enabled)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        DowGlyphIcon(
            glyph,
            Modifier.size(15.dp),
            color = if (enabled) DowTokens.Bone else DowTokens.Ink.copy(alpha = 0.4f),
        )
        Text(
            label,
            color = if (enabled) DowTokens.Bone else DowTokens.Ink.copy(alpha = 0.45f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BackArrow(rtl: Boolean, color: Color) {
    Canvas(Modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val tipX = if (rtl) w * 0.82f else w * 0.18f
        val tailX = if (rtl) w * 0.18f else w * 0.82f
        drawLine(color, Offset(tailX, h * 0.5f), Offset(tipX, h * 0.5f), 2.2f, StrokeCap.Round)
        val dir = if (rtl) -1f else 1f
        drawLine(color, Offset(tipX, h * 0.5f), Offset(tipX + dir * w * 0.26f, h * 0.5f - h * 0.26f), 2.2f, StrokeCap.Round)
        drawLine(color, Offset(tipX, h * 0.5f), Offset(tipX + dir * w * 0.26f, h * 0.5f + h * 0.26f), 2.2f, StrokeCap.Round)
    }
}

@Composable
private fun ChevronIcon(color: Color, size: Dp, up: Boolean, rtl: Boolean = false) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val topY = if (up) h * 0.62f else h * 0.38f
        val bottomY = if (up) h * 0.38f else h * 0.62f
        val startX = if (rtl) w * 0.76f else w * 0.24f
        val tipX = if (rtl) w * 0.5f else w * 0.5f
        val endX = if (rtl) w * 0.24f else w * 0.76f
        drawLine(color, Offset(startX, topY), Offset(tipX, bottomY), 1.8f, StrokeCap.Round)
        drawLine(color, Offset(tipX, bottomY), Offset(endX, topY), 1.8f, StrokeCap.Round)
    }
}

@Composable
private fun CrossIcon(color: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        drawLine(color, Offset(0f, 0f), Offset(this.size.width, this.size.height), 1.9f, StrokeCap.Round)
        drawLine(color, Offset(this.size.width, 0f), Offset(0f, this.size.height), 1.9f, StrokeCap.Round)
    }
}

@Composable
private fun CheckIcon(color: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawLine(color, Offset(w * 0.12f, h * 0.55f), Offset(w * 0.42f, h * 0.84f), 1.9f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.42f, h * 0.84f), Offset(w * 0.9f, h * 0.18f), 1.9f, StrokeCap.Round)
    }
}

@Composable
private fun InkStamp(message: String, strings: DowStrings) {
    Row(
        Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(DowTokens.Ink.copy(alpha = 0.94f))
            .border(1.dp, DowTokens.Hazard.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DowGlyphIcon(DowGlyph.SEAL, Modifier.size(15.dp), color = DowTokens.Hazard)
        Text(
            message,
            color = DowTokens.Bone,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            lineHeight = 15.sp,
        )
    }
}

private val LobbyToastMs = DowMotion.ToastIn + DowMotion.ToastHold + DowMotion.ToastOut

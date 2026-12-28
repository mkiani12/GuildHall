package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.GuildEdgeToEdgeDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.BrassOrnamentDivider
import com.example.games.deadofwinter.engine.DowBetrayalEngine
import com.example.games.deadofwinter.engine.DowCoverThreatLevel
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * 3D-flippable Hidden Objective Card for Dead of Winter.
 *
 * Keeps the player's hidden role and personal goal concealed behind the waxed Dead of Winter
 * card back until tapped, then flips smoothly onto aged parchment with live progress tracking,
 * dual victory criteria, and (exclusively for the Betrayer) an entry button into the Secret
 * Betrayer Sabotage Panel.
 */
@Composable
fun DowHiddenObjectiveFlipCard(
    state: DowGameState,
    viewer: DowPlayerState,
    strings: DowStrings,
    onOpenBetrayerPanel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val density = LocalDensity.current.density
    val evaluation = remember(state, viewer.id) { DowEngine.evaluateSecretObjective(state, viewer.id) }
    val deckSummary = remember(state) { DowBetrayalEngine.deckSummary(state) }
    val canAccessBetrayer = remember(state, viewer.id) {
        DowBetrayalEngine.canAccessBetrayerPanel(state, viewer.id)
    }

    var revealed by rememberSaveable(viewer.id, viewer.secretObjectiveId, viewer.exileObjectiveId) {
        mutableStateOf(false)
    }
    val flipRotation by animateFloatAsState(
        targetValue = if (revealed) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "dow_secret_obj_flip",
    )

    val objective = evaluation?.objective
    val headerBg = when {
        viewer.isExiled -> DeadOfWinterPalette.ExilePurple
        viewer.isBetrayer -> DeadOfWinterPalette.BetrayerCrimson
        else -> DeadOfWinterPalette.SurvivorHeaderSlate
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationY = flipRotation
                cameraDistance = 14f * density
            }
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                haptics.cardTap()
                revealed = !revealed
            }
            .testTag("dow_secret_objective_toggle"),
        shape = RoundedCornerShape(14.dp),
        color = if (flipRotation <= 90f) DeadOfWinterPalette.SecretHeaderObsidian else DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(
            width = 1.8.dp,
            color = when {
                flipRotation <= 90f -> BurnishedGold
                viewer.isBetrayer -> DeadOfWinterPalette.BetrayerCrimson
                viewer.isExiled -> DeadOfWinterPalette.ExilePurple
                else -> BurnishedGold
            },
        ),
        shadowElevation = 5.dp,
    ) {
        if (flipRotation <= 90f) {
            // Concealed Wax-Sealed Back
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 48.dp, height = 66.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.4.dp, BurnishedGoldBright, RoundedCornerShape(8.dp)),
                ) {
                    com.example.core.ui.AsyncDrawableImage(
                        resId = R.drawable.img_dow_cardback,
                        contentDescription = strings.secretObjective,
                        contentScale = ContentScale.Crop,
                        placeholderColor = DeadOfWinterPalette.FrostTableNight,
                        targetWidthDp = 48.dp,
                        targetHeightDp = 66.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = strings.secretObjective.uppercase(),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp,
                            ),
                            color = DeadOfWinterPalette.SnowdriftPaper,
                        )
                    }
                    Text(
                        text = strings.t(
                            "Tap to flip secretly · Keep hidden from other players",
                            "برای چرخاندن محرمانه لمس کنید · از دیگران پنهان نگه دارید",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = DeadOfWinterPalette.GlacierIce,
                    )
                    Text(
                        text = if (deckSummary.isCoop) {
                            strings.t("Full Co-op Mode · Shared Colony Victory", "حالت همکاری کامل · پیروزی مشترک کلنی")
                        } else {
                            strings.t(
                                "${strings.digit(deckSummary.secretCardsInPlay)} hidden objectives dealt · ${strings.digit(deckSummary.exiledDeckRemaining)} exile cards left",
                                "${strings.digit(deckSummary.secretCardsInPlay)} هدف پنهان توزیع شده · ${strings.digit(deckSummary.exiledDeckRemaining)} کارت تبعید باقی مانده",
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = BurnishedGoldBright.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = strings.reveal,
                    tint = BurnishedGoldBright,
                    modifier = Modifier.size(22.dp),
                )
            }
        } else {
            // Revealed Aged-Parchment Hidden Objective Face (mirrored back upright)
            val roleLabel = when {
                viewer.isExiled -> strings.t("EXILED SURVIVOR", "بازمانده تبعیدی")
                viewer.isBetrayer -> strings.t("SECRET BETRAYER", "خیانتکار پنهان")
                else -> strings.t("LOYAL SURVIVOR", "بازمانده وفادار")
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { rotationY = 180f },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerBg)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (viewer.isBetrayer) Icons.Default.Dangerous else Icons.Default.Shield,
                        contentDescription = roleLabel,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = roleLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = if (strings.isPersian) 0.sp else 0.7.sp,
                        ),
                        color = BurnishedGoldBright,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = strings.t("Tap to hide", "لمس برای پنهان"),
                        style = MaterialTheme.typography.labelSmall,
                        color = DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.85f),
                    )
                    Icon(
                        imageVector = Icons.Default.VisibilityOff,
                        contentDescription = strings.hidden,
                        tint = DeadOfWinterPalette.SnowdriftPaper,
                        modifier = Modifier.size(16.dp),
                    )
                }

                DowFramedCardArtBanner(
                    artRes = DowCardArtCatalog.objectiveArtworkRes(
                        isBetrayer = viewer.isBetrayer,
                        isExiled = viewer.isExiled,
                    ),
                    contentDescription = roleLabel,
                    height = 82.dp,
                    cornerRadius = 0.dp,
                    borderColor = headerBg.copy(alpha = 0.5f),
                    tintGlaze = headerBg,
                    scrimAlpha = 0.62f,
                    testTag = "dow_hidden_objective_art",
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = objective?.let { if (strings.isPersian) it.titleFa else it.titleEn }
                            ?: strings.t("Co-op Mission — Complete the Main Objective", "مأموریت همکاری — تکمیل هدف اصلی"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = DeadOfWinterPalette.WeatheredInk,
                    )

                    if (objective != null) {
                        val narrative = if (strings.isPersian) objective.narrativeFa else objective.narrativeEn
                        val goalDesc = if (strings.isPersian) objective.goal.descriptionFa else objective.goal.descriptionEn
                        if (narrative.isNotBlank()) {
                            Text(
                                text = "“$narrative”",
                                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                color = DeadOfWinterPalette.WeatheredInkMuted,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, headerBg.copy(alpha = 0.45f)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = goalDesc.ifBlank { narrative },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = DeadOfWinterPalette.WeatheredInk,
                                )

                                val ratio = if (evaluation.target > 0) {
                                    (evaluation.progress.toFloat() / evaluation.target.toFloat()).coerceIn(0f, 1f)
                                } else 0f
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = if (evaluation.complete) ImperialJade else headerBg,
                                    trackColor = DeadOfWinterPalette.SnowdriftPaper,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${strings.progress}: ${strings.ratio(evaluation.progress, evaluation.target)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = headerBg,
                                    )
                                    Text(
                                        text = if (evaluation.complete) {
                                            strings.t("CONDITION MET", "شرط محقق شد")
                                        } else {
                                            strings.t("IN PROGRESS", "در جریان")
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (evaluation.complete) ImperialJade else DeadOfWinterPalette.WeatheredInkMuted,
                                    )
                                }

                                // Dual-condition checklist matching physical board game rules
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (objective.isBetrayal) {
                                        ObjectiveCheckBadge(
                                            label = strings.t("Morale = 0", "روحیه = ۰"),
                                            met = state.colony.morale <= 0,
                                            accent = DeadOfWinterPalette.BetrayerCrimson,
                                            modifier = Modifier.weight(1f),
                                        )
                                        ObjectiveCheckBadge(
                                            label = strings.t("Sabotage Goal", "هدف خرابکاری"),
                                            met = evaluation.progress >= evaluation.target &&
                                                (objective.id != "betray_colony_fails" || viewer.livingSurvivors().size >= 2),
                                            accent = DeadOfWinterPalette.BetrayerCrimson,
                                            modifier = Modifier.weight(1f),
                                        )
                                    } else if (objective.requiresMainObjective) {
                                        ObjectiveCheckBadge(
                                            label = strings.t("Main Objective", "هدف اصلی"),
                                            met = evaluation.mainObjectiveComplete,
                                            accent = ImperialJade,
                                            modifier = Modifier.weight(1f),
                                        )
                                        ObjectiveCheckBadge(
                                            label = strings.t("Personal Goal", "هدف شخصی"),
                                            met = evaluation.complete || (evaluation.progress >= evaluation.target),
                                            accent = DeadOfWinterPalette.SurvivorHeaderSlate,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // EXCLUSIVE TO BETRAYER: Direct entry into Secret Sabotage Panel
                    if (canAccessBetrayer) {
                        Button(
                            onClick = {
                                haptics.milestoneConfirm()
                                onOpenBetrayerPanel()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeadOfWinterPalette.BetrayerCrimson,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("dow_open_betrayer_panel_from_card"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Dangerous,
                                contentDescription = null,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.t("Open Secret Sabotage Dossier", "گشودن پرونده محرمانه خرابکاری"),
                                color = DeadOfWinterPalette.SnowdriftPaper,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Discreet crimson-sealed button visible ONLY to the active Betrayer so they can open their
 * Secret Sabotage Panel at any time without exposing anything to loyal survivors.
 */
@Composable
fun DowBetrayerDockChip(
    state: DowGameState,
    viewerId: String?,
    strings: DowStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dossier = remember(state, viewerId) { DowBetrayalEngine.buildDossier(state, viewerId) } ?: return
    val haptics = rememberBoardHaptics()
    val poisonReadyCount = dossier.sabotageHandCards.count { it.isCrisisSabotage }

    val pulse = rememberInfiniteTransition(label = "dow_betrayer_chip_pulse")
    val borderAlpha by pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dow_betrayer_border_alpha",
    )

    // A compact 40dp visual icon centered inside a 48dp minimum interactive touch container:
    // shares the mode switcher row cleanly without borrowing board width while meeting M3 a11y.
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                haptics.cardTap()
                onClick()
            }
            .testTag("dow_betrayer_secret_panel_btn"),
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = Modifier.size(40.dp)) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(10.dp),
                color = DeadOfWinterPalette.BetrayerCrimson,
                border = BorderStroke(1.5.dp, BurnishedGoldBright.copy(alpha = borderAlpha)),
                shadowElevation = 4.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Dangerous,
                        contentDescription = strings.t("Secret sabotage dossier", "پرونده محرمانه خرابکاری"),
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            if (poisonReadyCount > 0) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp),
                    shape = CircleShape,
                    color = BurnishedGoldBright,
                    border = BorderStroke(1.dp, DeadOfWinterPalette.WeatheredInk),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = strings.digit(poisonReadyCount.coerceAtMost(9)),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                lineHeight = 9.sp,
                                fontWeight = FontWeight.Black,
                            ),
                            color = DeadOfWinterPalette.WeatheredInk,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Classified Secret UI Panel accessible ONLY to the Betrayer.
 *
 * Tracks sabotage progress toward collapsing the Colony & fulfilling the Betrayer's hidden
 * objective, monitors colony suspicion / cover integrity, lets the Betrayer secretly slip
 * non-matching poison cards into the active Crisis pile during their turn, and shows their
 * private sabotage log.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowBetrayerSecretPanel(
    state: DowGameState,
    viewerId: String?,
    isMyTurn: Boolean,
    strings: DowStrings,
    onSabotageCrisis: (List<String>) -> Unit,
    onOpenCrisisOverlay: () -> Unit,
    onOpenExileTab: () -> Unit,
    onDismiss: () -> Unit,
) {
    // Hard access guard: non-betrayers or Co-op viewers can NEVER render this panel.
    val dossier = remember(state, viewerId) { DowBetrayalEngine.buildDossier(state, viewerId) } ?: return
    val haptics = rememberBoardHaptics()
    var selectedSabotageIds by remember(state.revision, viewerId) { mutableStateOf<List<String>>(emptyList()) }

    val evaluation = dossier.evaluation
    val objective = evaluation?.objective
    val crisis = state.currentCrisis()
    val canContributeToCrisis = isMyTurn && !dossier.player.isExiled && crisis != null

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        dismissOnBackPress = true,
        dismissOnClickOutside = true,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 680.dp)
                .testTag("dow_betrayer_secret_panel"),
            shape = RoundedCornerShape(22.dp),
            color = DeadOfWinterPalette.SnowdriftPaper,
            border = BorderStroke(2.2.dp, DeadOfWinterPalette.BetrayerCrimson),
            shadowElevation = 22.dp,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                BetrayerParchmentFrame(modifier = Modifier.matchParentSize())

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                ) {
                        // Crimson Wax-Sealed Classified Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            DeadOfWinterPalette.SecretHeaderObsidian,
                                            DeadOfWinterPalette.BetrayerCrimson,
                                            DeadOfWinterPalette.SecretHeaderObsidian,
                                        ),
                                    ),
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(DeadOfWinterPalette.BiohazardDark)
                                    .border(1.6.dp, BurnishedGoldBright, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Dangerous,
                                    contentDescription = strings.betrayer,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.t("CLASSIFIED · BETRAYER DOSSIER", "محرمانه · پرونده خیانتکار"),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = if (strings.isPersian) 0.sp else 0.7.sp,
                                    ),
                                    color = DeadOfWinterPalette.SnowdriftPaper,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = strings.t(
                                        "Eyes only for ${dossier.player.name} · Keep concealed",
                                        "فقط برای ${dossier.player.name} · پنهان نگه دارید",
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BurnishedGoldBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("dow_betrayer_panel_close"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VisibilityOff,
                                    contentDescription = strings.hidden,
                                    tint = DeadOfWinterPalette.SnowdriftPaper,
                                )
                            }
                        }

                        // Scrollable Dossier Content
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // 1. HIDDEN BETRAYAL OBJECTIVE & SABOTAGE PROGRESS BAR
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.85f),
                                border = BorderStroke(1.4.dp, DeadOfWinterPalette.BetrayerCrimson),
                                modifier = Modifier.testTag("dow_betrayer_objective_box"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = objective?.let { if (strings.isPersian) it.titleFa else it.titleEn }
                                                ?: strings.t("Secret Betrayal", "خیانت پنهان"),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = DeadOfWinterPalette.BetrayerCrimson,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = DeadOfWinterPalette.BetrayerCrimson,
                                        ) {
                                            Text(
                                                text = strings.percent(dossier.overallSabotageFraction().toDouble()),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                                color = BurnishedGoldBright,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }

                                    if (objective != null) {
                                        Text(
                                            text = "“${if (strings.isPersian) objective.narrativeFa else objective.narrativeEn}”",
                                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                            color = DeadOfWinterPalette.WeatheredInkMuted,
                                        )
                                        Text(
                                            text = if (strings.isPersian) objective.goal.descriptionFa else objective.goal.descriptionEn,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = DeadOfWinterPalette.WeatheredInk,
                                        )
                                    }

                                    // Dual-requirement checklist
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        ObjectiveCheckBadge(
                                            label = strings.t(
                                                "Collapse Morale (${strings.digit(dossier.colonyMorale)}→0)",
                                                "سقوط روحیه (${strings.digit(dossier.colonyMorale)}→۰)",
                                            ),
                                            met = dossier.colonyCollapsed,
                                            accent = DeadOfWinterPalette.BetrayerCrimson,
                                            modifier = Modifier.weight(1f),
                                        )
                                        ObjectiveCheckBadge(
                                            label = if (evaluation != null) {
                                                "${strings.t("Sabotage", "خرابکاری")} (${strings.ratio(evaluation.progress, evaluation.target)})"
                                            } else {
                                                strings.t("Sabotage Goal", "هدف خرابکاری")
                                            },
                                            met = evaluation != null && evaluation.progress >= evaluation.target &&
                                                (objective?.id != "betray_colony_fails" || dossier.livingSurvivorsCount >= 2),
                                            accent = DeadOfWinterPalette.BetrayerCrimson,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }

                                    LinearProgressIndicator(
                                        progress = { dossier.overallSabotageFraction() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(9.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = DeadOfWinterPalette.BetrayerCrimson,
                                        trackColor = DeadOfWinterPalette.SnowdriftPaper,
                                    )
                                }
                            }

                            // 2. SABOTAGE TELEMETRY LEDGER + COVER INTEGRITY METER
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = strings.t("SABOTAGE PROGRESS LEDGER", "دفترچه پیشرفت خرابکاری"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = if (strings.isPersian) 0.sp else 0.7.sp,
                                    ),
                                    color = DeadOfWinterPalette.BetrayerCrimson,
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SabotageMetricTile(
                                        label = strings.t("Poison Cards", "کارت سمی"),
                                        value = strings.digit(dossier.sabotageCardsSlipped),
                                        accent = DeadOfWinterPalette.BetrayerCrimson,
                                        modifier = Modifier.weight(1f),
                                    )
                                    SabotageMetricTile(
                                        label = strings.t("Crises Failed", "بحران شکست"),
                                        value = strings.digit(dossier.crisisFailures),
                                        accent = DeadOfWinterPalette.CrisisHeaderCrimson,
                                        modifier = Modifier.weight(1f),
                                    )
                                    SabotageMetricTile(
                                        label = strings.t("Morale Left", "روحیه باقی"),
                                        value = strings.ratio(dossier.colonyMorale, 10),
                                        accent = DeadOfWinterPalette.MoraleHeart,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SabotageMetricTile(
                                        label = strings.waste,
                                        value = strings.ratio(dossier.wasteHeapSize, 10),
                                        accent = DeadOfWinterPalette.WasteMoss,
                                        modifier = Modifier.weight(1f),
                                    )
                                    SabotageMetricTile(
                                        label = strings.t("Gate Dead", "زامبی دروازه"),
                                        value = strings.digit(dossier.colonyEntranceZombies),
                                        accent = DeadOfWinterPalette.BiohazardCrimson,
                                        modifier = Modifier.weight(1f),
                                    )
                                    SabotageMetricTile(
                                        label = strings.t("Casualties", "تلفات"),
                                        value = strings.digit(dossier.survivorCasualties),
                                        accent = DeadOfWinterPalette.SecretHeaderObsidian,
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                // Cover Integrity & Suspicion Heat Bar
                                val (coverColor, coverTitle, coverDetail) = when (dossier.coverThreatLevel) {
                                    DowCoverThreatLevel.UNDETECTED -> Triple(
                                        ImperialJade,
                                        strings.t("COVER INTACT — UNDETECTED", "پوشش سالم — بدون شک"),
                                        strings.t("No rival suspects you yet. Blend in or strike silently.", "هنوز کسی به شما شک نکرده است. عادی رفتار کنید یا بی‌صدا ضربه بزنید."),
                                    )
                                    DowCoverThreatLevel.WHISPERED -> Triple(
                                        DeadOfWinterPalette.NoiseAmber,
                                        strings.t("WHISPERS IN THE COLONY", "زمزمه‌هایی در کلنی"),
                                        strings.t("Suspicion rising (heat ${strings.digit(dossier.maxColonySuspicion)}). Consider a cover card or framing a rival.", "ظن بالا رفته (سطح ${strings.digit(dossier.maxColonySuspicion)}). کارت پوششی بدهید یا رقیبی را متهم کنید."),
                                    )
                                    DowCoverThreatLevel.EXPOSED -> Triple(
                                        DeadOfWinterPalette.BiohazardCrimson,
                                        strings.t("EXILE RISK — COVER BLOWN!", "خطر تبعید — پوشش لو رفت!"),
                                        strings.t("Rivals suspect sabotage (heat ${strings.digit(dossier.maxColonySuspicion)}). Trigger collapse quickly!", "رقبا به خرابکاری شک دارند (سطح ${strings.digit(dossier.maxColonySuspicion)}). سقوط را تسریع کنید!"),
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = coverColor.copy(alpha = 0.14f),
                                    border = BorderStroke(1.2.dp, coverColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dow_betrayer_cover_meter"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Security,
                                            contentDescription = null,
                                            tint = coverColor,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = coverTitle,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = DeadOfWinterPalette.WeatheredInk,
                                            )
                                            Text(
                                                text = coverDetail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = DeadOfWinterPalette.WeatheredInkMuted,
                                            )
                                        }
                                    }
                                }
                            }

                            BrassOrnamentDivider()

                            // 3. COVERT CRISIS POISONING STATION
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = strings.t("COVERT CRISIS SABOTAGE", "خرابکاری مخفیانه در بحران"),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = if (strings.isPersian) 0.sp else 0.7.sp,
                                        ),
                                        color = DeadOfWinterPalette.CrisisHeaderCrimson,
                                    )
                                    if (crisis != null) {
                                        Text(
                                            text = if (strings.isPersian) crisis.titleFa else crisis.titleEn,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = DeadOfWinterPalette.WeatheredInkMuted,
                                        )
                                    }
                                }

                                if (dossier.player.isExiled) {
                                    Text(
                                        text = strings.t(
                                            "You have been exiled and can no longer slip cards into the Colony Crisis pile.",
                                            "شما تبعید شده‌اید و دیگر نمی‌توانید کارت به دسته بحران کلنی اضافه کنید.",
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DeadOfWinterPalette.ExilePurple,
                                    )
                                } else if (dossier.sabotageHandCards.isEmpty()) {
                                    Text(
                                        text = strings.t(
                                            "Your hand is empty — scavenge outer locations to collect non-matching cards for sabotage.",
                                            "دست شما خالی است — برای یافتن کارت‌های نامنطبق جهت خرابکاری، مکان‌های بیرونی را بگردید.",
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DeadOfWinterPalette.WeatheredInkMuted,
                                    )
                                } else {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        contentPadding = PaddingValues(vertical = 2.dp),
                                    ) {
                                        items(dossier.sabotageHandCards, key = { it.itemId }) { card ->
                                            val isSelected = card.itemId in selectedSabotageIds
                                            val badgeColor = if (card.isCrisisSabotage) {
                                                DeadOfWinterPalette.BetrayerCrimson
                                            } else {
                                                ImperialJade
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .width(134.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable(enabled = canContributeToCrisis) {
                                                        haptics.cardTap()
                                                        selectedSabotageIds = if (isSelected) {
                                                            selectedSabotageIds - card.itemId
                                                        } else {
                                                            selectedSabotageIds + card.itemId
                                                        }
                                                    }
                                                    .testTag("dow_betrayer_hand_card_${card.itemId}"),
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) BurnishedGoldBright.copy(alpha = 0.25f) else DeadOfWinterPalette.SnowdriftPaperEdge,
                                                border = BorderStroke(
                                                    width = if (isSelected) 2.2.dp else 1.2.dp,
                                                    color = if (isSelected) BurnishedGold else badgeColor,
                                                ),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = badgeColor,
                                                    ) {
                                                        Text(
                                                            text = if (card.isCrisisSabotage) {
                                                                strings.t("POISON (-1)", "سمی (-۱)")
                                                            } else {
                                                                strings.t("COVER (+1)", "پوشش (+۱)")
                                                            },
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Black,
                                                            ),
                                                            color = DeadOfWinterPalette.SnowdriftPaper,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                    Text(
                                                        text = if (strings.isPersian) card.def.nameFa else card.def.name,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = DeadOfWinterPalette.WeatheredInk,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    val primarySym = card.def.symbols.firstOrNull()
                                                    Text(
                                                        text = primarySym?.let { dowSymbolLabel(it, strings) } ?: strings.noSymbol,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = DeadOfWinterPalette.WeatheredInkMuted,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            haptics.milestoneConfirm()
                                            val toSubmit = selectedSabotageIds
                                            selectedSabotageIds = emptyList()
                                            onSabotageCrisis(toSubmit)
                                        },
                                        enabled = canContributeToCrisis && selectedSabotageIds.isNotEmpty(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = DeadOfWinterPalette.BetrayerCrimson,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("dow_betrayer_sabotage_crisis_btn"),
                                    ) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (!isMyTurn) {
                                                strings.t("Wait for Your Turn to Slip Cards", "برای انداختن کارت منتظر نوبت خود بمانید")
                                            } else if (selectedSabotageIds.isEmpty()) {
                                                strings.t("Select Poison or Cover Cards Above", "کارت‌های سمی یا پوششی را انتخاب کنید")
                                            } else {
                                                strings.t(
                                                    "Slip ${strings.digit(selectedSabotageIds.size)} Card(s) Face-Down Into Crisis",
                                                    "انداختن مخفیانه ${strings.digit(selectedSabotageIds.size)} کارت در بحران",
                                                )
                                            },
                                            color = DeadOfWinterPalette.SnowdriftPaper,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                }
                            }

                            // 4. TACTICAL SHORTCUTS (FRAME RIVAL / OPEN CRISIS BOARD)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onOpenExileTab()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("dow_betrayer_frame_rival_btn"),
                                    border = BorderStroke(1.2.dp, DeadOfWinterPalette.ExilePurple),
                                ) {
                                    Icon(Icons.Default.Gavel, contentDescription = null, tint = DeadOfWinterPalette.ExilePurple, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = strings.t("Frame Rival", "متهم‌سازی"),
                                        color = DeadOfWinterPalette.WeatheredInk,
                                        maxLines = 1,
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onOpenCrisisOverlay()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("dow_betrayer_open_crisis_btn"),
                                    border = BorderStroke(1.2.dp, DeadOfWinterPalette.CrisisHeaderCrimson),
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = DeadOfWinterPalette.CrisisHeaderCrimson, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = strings.t("Crisis Board", "تابلو بحران"),
                                        color = DeadOfWinterPalette.WeatheredInk,
                                        maxLines = 1,
                                    )
                                }
                            }

                            // 5. PRIVATE SABOTAGE CHRONICLE
                            if (dossier.privateSabotageLog.isNotEmpty()) {
                                BrassOrnamentDivider()
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = strings.t("PRIVATE SABOTAGE LOG", "گزارش محرمانه خرابکاری"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = DeadOfWinterPalette.BetrayerCrimson,
                                    )
                                    dossier.privateSabotageLog.forEach { entry ->
                                        Text(
                                            text = "• R${strings.digit(entry.round)} — ${entry.summary}",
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
    }

@Composable
private fun ObjectiveCheckBadge(
    label: String,
    met: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val activeColor = if (met) ImperialJade else accent
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = activeColor.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, activeColor.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (met) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = activeColor,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = DeadOfWinterPalette.WeatheredInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SabotageMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = accent,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = DeadOfWinterPalette.WeatheredInkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BetrayerParchmentFrame(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    DeadOfWinterPalette.SnowdriftPaper,
                    DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.52f),
                    DeadOfWinterPalette.SnowdriftPaper,
                ),
            ),
        )
        drawRoundRect(
            color = DeadOfWinterPalette.BetrayerCrimson.copy(alpha = 0.25f),
            topLeft = Offset(9.dp.toPx(), 9.dp.toPx()),
            size = Size(size.width - 18.dp.toPx(), size.height - 18.dp.toPx()),
            cornerRadius = CornerRadius(15.dp.toPx(), 15.dp.toPx()),
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

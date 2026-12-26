package com.example.games.catan.ui.components

import com.example.core.ui.localizedLetterSpacing
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.CatanPalette
import com.example.games.catan.model.CatanBuildingKind
import com.example.games.catan.model.CatanDevCardType
import com.example.games.catan.model.CatanGameState
import com.example.games.catan.model.CatanPhase
import com.example.games.catan.model.CatanResource
import com.example.games.catan.ui.CatanStrings
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

data class CatanFloatingResourcePopup(
    val id: Long,
    val playerName: String,
    val colorIndex: Int,
    val resource: CatanResource,
    val delta: Int,
)

data class CatanBotBanterEvent(
    val id: Long,
    val speakerName: String,
    val personaTitle: String,
    val colorIndex: Int,
    val quote: String,
)

enum class CatanDramaticBannerKind {
    ROBBER_RAID,
    KNIGHT_CHARGE,
}

data class CatanDramaticBannerEvent(
    val id: Long,
    val kind: CatanDramaticBannerKind,
    val title: String,
    val subtitle: String,
    val accentColorIndex: Int = 0,
)

object CatanTableEffectsDetector {
    private val personasEn = listOf(
        "Captain Rook",
        "Magistrate Vale",
        "Guildmaster Dorin",
        "Navigator Mira",
    )
    private val personasFa = listOf(
        "کاپیتان روک",
        "قاضی ویل",
        "استاد دورین",
        "ناوبر میرا",
    )

    fun personaTitle(colorIndex: Int, isPersian: Boolean): String {
        val list = if (isPersian) personasFa else personasEn
        return list[colorIndex.mod(list.size)]
    }

    fun detectResourcePopups(
        prev: CatanGameState,
        next: CatanGameState,
        seqBase: Long,
    ): List<CatanFloatingResourcePopup> {
        val popups = mutableListOf<CatanFloatingResourcePopup>()
        var counter = 0
        next.players.forEach { p ->
            val before = prev.playerById(p.id) ?: return@forEach
            CatanResource.entries.forEach { res ->
                val diff = p.resourceCount(res) - before.resourceCount(res)
                if (diff != 0 && popups.size < 4) {
                    popups.add(
                        CatanFloatingResourcePopup(
                            id = seqBase * 20L + counter++,
                            playerName = p.name,
                            colorIndex = p.colorIndex,
                            resource = res,
                            delta = diff,
                        ),
                    )
                }
            }
        }
        return popups
    }

    fun detectDramaticBanner(
        prev: CatanGameState,
        next: CatanGameState,
        isPersian: Boolean,
        seqBase: Long,
    ): CatanDramaticBannerEvent? {
        // 1. Knight Charge when a Knight card is played (not purchased)
        val reveal = next.lastDevCardReveal
        if (reveal != null && reveal.seq != prev.lastDevCardReveal?.seq &&
            reveal.cardType == CatanDevCardType.KNIGHT && !reveal.isPurchase
        ) {
            val actor = next.playerById(reveal.playerId)
            val actorName = actor?.name ?: ""
            val knights = actor?.knightsPlayed ?: 1
            return CatanDramaticBannerEvent(
                id = seqBase,
                kind = CatanDramaticBannerKind.KNIGHT_CHARGE,
                title = CatanStrings.knightChargeBannerTitle(isPersian),
                subtitle = CatanStrings.knightChargeSub(isPersian, actorName, knights),
                accentColorIndex = actor?.colorIndex ?: 0,
            )
        }

        // 2. Robber Raid when a 7 is rolled or Robber swoops onto a new hex
        val rolledSeven = next.lastHarvest != null &&
            next.lastHarvest.seq != prev.lastHarvest?.seq &&
            next.lastHarvest.diceTotal == 7
        val robberMoved = next.robberHexId != prev.robberHexId
        if (rolledSeven) {
            return CatanDramaticBannerEvent(
                id = seqBase,
                kind = CatanDramaticBannerKind.ROBBER_RAID,
                title = CatanStrings.robberRaidBannerTitle(isPersian),
                subtitle = CatanStrings.robberRaidSevenSub(isPersian),
            )
        }
        if (robberMoved) {
            val hex = next.hexes.firstOrNull { it.hexId == next.robberHexId }
            val terrain = hex?.let { CatanStrings.terrainName(it.terrain, isPersian) }
                ?: if (isPersian) "جزیره" else "the island"
            return CatanDramaticBannerEvent(
                id = seqBase,
                kind = CatanDramaticBannerKind.ROBBER_RAID,
                title = CatanStrings.robberRaidBannerTitle(isPersian),
                subtitle = CatanStrings.robberRaidMovedSub(isPersian, terrain),
            )
        }
        return null
    }

    fun detectBotBanter(
        prev: CatanGameState,
        next: CatanGameState,
        isPersian: Boolean,
        seqBase: Long,
    ): CatanBotBanterEvent? {
        val actor = if (next.activePlayer.effectiveBot()) {
            next.activePlayer
        } else if (prev.activePlayer.effectiveBot()) {
            next.playerById(prev.activePlayer.id)
        } else {
            null
        } ?: return null

        val prevActor = prev.playerById(actor.id) ?: return null
        val newCities = next.buildings.values.count { it.ownerId == actor.id && it.kind == CatanBuildingKind.CITY }
        val oldCities = prev.buildings.values.count { it.ownerId == actor.id && it.kind == CatanBuildingKind.CITY }
        val newSettlements = next.buildings.values.count { it.ownerId == actor.id && it.kind == CatanBuildingKind.SETTLEMENT }
        val oldSettlements = prev.buildings.values.count { it.ownerId == actor.id && it.kind == CatanBuildingKind.SETTLEMENT }

        val quote = when {
            actor.knightsPlayed > prevActor.knightsPlayed -> if (isPersian) {
                "شوالیه‌ها پیشروی کنید! راهزن دیگر اینجا جایی ندارد."
            } else {
                "Knights forward! Clear the road for our caravans."
            }
            newCities > oldCities -> if (isPersian) {
                "برج‌های این کلان‌شهر از دورترین بندرها هم دیده می‌شود!"
            } else {
                "Behold our gleaming citadel—double harvest awaits!"
            }
            next.robberHexId != prev.robberHexId -> if (isPersian) {
                "متأسفم همسایه، اما این معدن زیادی پررونق شده بود!"
            } else {
                "Nothing personal, neighbor—that hex was far too prosperous."
            }
            actor.tradesCompleted > prevActor.tradesCompleted -> if (isPersian) {
                "بادبان‌ها برافراشته! تجارت دریایی کلید پیروزی است."
            } else {
                "Fair winds and fair trade—the harbors reward the shrewd."
            }
            newSettlements > oldSettlements && next.phase == CatanPhase.MAIN_TURN -> if (isPersian) {
                "یک آبادی تازه بر کرانه جزیره بنا شد!"
            } else {
                "A fresh outpost claims the coast for our charter!"
            }
            next.longestRoadHolderId == actor.id && prev.longestRoadHolderId != actor.id -> if (isPersian) {
                "طولانی‌ترین جاده جزیره از آن ماست!"
            } else {
                "The Longest Road banner flies over our highways!"
            }
            else -> null
        } ?: return null

        return CatanBotBanterEvent(
            id = seqBase,
            speakerName = actor.name,
            personaTitle = personaTitle(actor.colorIndex, isPersian),
            colorIndex = actor.colorIndex,
            quote = quote,
        )
    }
}

/**
 * Non-blocking Catan Island overlay displaying:
 * - Animated Floating Resource Popups (+2 Lumber / +1 Ore / -1 Stolen)
 * - Dramatic Robber Raid & Knight Charge crest banners
 * - Contextual Maritime Bot Parlor Banter bubbles
 */
@Composable
fun CatanTableEffectsOverlay(
    state: CatanGameState,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
    previewPopups: List<CatanFloatingResourcePopup> = emptyList(),
    previewBanner: CatanDramaticBannerEvent? = null,
    previewBanter: CatanBotBanterEvent? = null,
) {
    val haptics = rememberBoardHaptics()
    var previousState by remember { mutableStateOf<CatanGameState?>(null) }
    val activePopups = remember { mutableStateListOf<CatanFloatingResourcePopup>() }
    var activeBanner by remember { mutableStateOf(previewBanner) }
    var activeBanter by remember { mutableStateOf(previewBanter) }
    var seqCounter by remember { mutableStateOf(1L) }

    LaunchedEffect(previewPopups) {
        if (previewPopups.isNotEmpty()) {
            activePopups.clear()
            activePopups.addAll(previewPopups)
        }
    }
    LaunchedEffect(previewBanner) {
        if (previewBanner != null) activeBanner = previewBanner
    }
    LaunchedEffect(previewBanter) {
        if (previewBanter != null) activeBanter = previewBanter
    }

    LaunchedEffect(state.revision) {
        val prev = previousState
        previousState = state
        if (prev == null || prev.matchId != state.matchId) return@LaunchedEffect

        val nextSeq = seqCounter++
        val popups = CatanTableEffectsDetector.detectResourcePopups(prev, state, nextSeq)
        if (popups.isNotEmpty()) {
            activePopups.addAll(popups)
            while (activePopups.size > 4) activePopups.removeAt(0)
        }

        val banner = CatanTableEffectsDetector.detectDramaticBanner(prev, state, isPersian, nextSeq)
        if (banner != null) {
            activeBanner = banner
            haptics.tilePlace()
        }

        val banter = CatanTableEffectsDetector.detectBotBanter(prev, state, isPersian, nextSeq)
        if (banter != null) {
            activeBanter = banter
        }
    }

    LaunchedEffect(activeBanner?.id) {
        val current = activeBanner ?: return@LaunchedEffect
        if (previewBanner != null && current.id == previewBanner.id) return@LaunchedEffect
        delay(2900L)
        if (activeBanner?.id == current.id) activeBanner = null
    }

    LaunchedEffect(activeBanter?.id) {
        val current = activeBanter ?: return@LaunchedEffect
        if (previewBanter != null && current.id == previewBanter.id) return@LaunchedEffect
        delay(3400L)
        if (activeBanter?.id == current.id) activeBanter = null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        // 1. Rising Floating Resource Popups (Top-Center below HUD)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .testTag("catan_resource_popup_layer"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            activePopups.forEach { popup ->
                FloatingResourcePill(
                    popup = popup,
                    isPersian = isPersian,
                    autoDismiss = previewPopups.isEmpty(),
                    onFinished = { activePopups.removeAll { it.id == popup.id } },
                )
            }
        }

        // 2. Dramatic Robber Raid / Knight Charge Banner (Center-Top)
        AnimatedVisibility(
            visible = activeBanner != null,
            enter = fadeIn(tween(220)) + scaleIn(tween(260), initialScale = 0.86f),
            exit = fadeOut(tween(260)) + scaleOut(tween(220), targetScale = 0.92f),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 52.dp),
        ) {
            activeBanner?.let { banner ->
                CatanDramaticEventBannerCard(banner = banner)
            }
        }

        // 3. Maritime Bot Parlor Banter Speech Card (Bottom-Start above hand strip)
        AnimatedVisibility(
            visible = activeBanter != null,
            enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 2 },
            exit = fadeOut(tween(260)) + slideOutVertically(tween(220)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 54.dp),
        ) {
            activeBanter?.let { banter ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CatanPalette.BanterCardBg.copy(alpha = 0.94f),
                    border = BorderStroke(1.2.dp, CatanPalette.CompassGold.copy(alpha = 0.78f)),
                    shadowElevation = 7.dp,
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .testTag("catan_bot_banter_bubble"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(CatanPalette.playerPieceColor(banter.colorIndex)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = null,
                                tint = CatanPalette.ParlorInk,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = banter.speakerName,
                                    color = CatanPalette.WarmIvory,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "· ${banter.personaTitle}",
                                    color = CatanPalette.CompassGold,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "“${banter.quote}”",
                                color = CatanPalette.WarmSubtext,
                                fontSize = 10.5.sp,
                                fontStyle = FontStyle.Italic,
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

@Composable
private fun CatanDramaticEventBannerCard(banner: CatanDramaticBannerEvent) {
    val isKnight = banner.kind == CatanDramaticBannerKind.KNIGHT_CHARGE
    val bgBrush = if (isKnight) {
        Brush.horizontalGradient(
            listOf(
                CatanPalette.KnightBannerDeep.copy(alpha = 0.96f),
                CatanPalette.KnightCrestRoyal.copy(alpha = 0.96f),
                CatanPalette.KnightBannerDeep.copy(alpha = 0.96f),
            ),
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                CatanPalette.RaidShadowWash.copy(alpha = 0.96f),
                CatanPalette.WaxSealCrimson.copy(alpha = 0.94f),
                CatanPalette.RaidShadowWash.copy(alpha = 0.96f),
            ),
        )
    }
    val borderCol = if (isKnight) CatanPalette.KnightLanceGold else CatanPalette.RaidShockwaveCrimson
    val tag = if (isKnight) "catan_knight_charge_banner" else "catan_robber_raid_banner"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CatanPalette.RailSurfaceDeep,
        border = BorderStroke(1.8.dp, borderCol),
        shadowElevation = 12.dp,
        modifier = Modifier
            .widthIn(max = 360.dp)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier
                .background(bgBrush)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Custom Vector Emblem (Gilded Lance & Shield for Knight, Obsidian Hood & Shock Ring for Robber)
            Canvas(modifier = Modifier.size(34.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                if (isKnight) {
                    // Heraldic Shield
                    val shield = Path().apply {
                        moveTo(cx, cy - size.height * 0.42f)
                        lineTo(cx + size.width * 0.34f, cy - size.height * 0.24f)
                        lineTo(cx + size.width * 0.28f, cy + size.height * 0.16f)
                        lineTo(cx, cy + size.height * 0.42f)
                        lineTo(cx - size.width * 0.28f, cy + size.height * 0.16f)
                        lineTo(cx - size.width * 0.34f, cy - size.height * 0.24f)
                        close()
                    }
                    drawPath(shield, color = CatanPalette.KnightLanceGold.copy(alpha = 0.26f))
                    drawPath(shield, color = CatanPalette.KnightLanceGold, style = Stroke(width = 2.4f))
                    // Diagonal gleaming lance
                    drawLine(
                        color = CatanPalette.WarmIvory,
                        start = Offset(size.width * 0.14f, size.height * 0.84f),
                        end = Offset(size.width * 0.86f, size.height * 0.14f),
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round,
                    )
                } else {
                    // Expanding crimson shock rings + dark robber silhouette
                    drawCircle(
                        color = CatanPalette.RaidShockwaveCrimson.copy(alpha = 0.40f),
                        radius = size.minDimension * 0.46f,
                        style = Stroke(width = 2.4f),
                    )
                    drawCircle(
                        color = CatanPalette.RobberBody,
                        radius = size.minDimension * 0.28f,
                        center = Offset(cx, cy + size.height * 0.08f),
                    )
                    drawCircle(
                        color = CatanPalette.RobberRim,
                        radius = size.minDimension * 0.14f,
                        center = Offset(cx, cy - size.height * 0.20f),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = banner.title,
                    color = if (isKnight) CatanPalette.KnightLanceGold else CatanPalette.WarmIvory,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = localizedLetterSpacing(0.8.sp),
                )
                Text(
                    text = banner.subtitle,
                    color = CatanPalette.WarmIvory.copy(alpha = 0.90f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FloatingResourcePill(
    popup: CatanFloatingResourcePopup,
    isPersian: Boolean,
    autoDismiss: Boolean,
    onFinished: () -> Unit,
) {
    val progress = remember(popup.id) { Animatable(0f) }

    LaunchedEffect(popup.id, autoDismiss) {
        if (!autoDismiss) {
            progress.snapTo(0.25f)
            return@LaunchedEffect
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1850, easing = FastOutSlowInEasing),
        )
        onFinished()
    }

    val isGain = popup.delta > 0
    val resColor = when (popup.resource) {
        CatanResource.LUMBER -> CatanPalette.ResLumber
        CatanResource.BRICK -> CatanPalette.ResBrick
        CatanResource.WOOL -> CatanPalette.ResWool
        CatanResource.GRAIN -> CatanPalette.ResGrain
        CatanResource.ORE -> CatanPalette.ResOre
    }
    val borderCol = if (isGain) CatanPalette.CompassGold else CatanPalette.PopupRaidCrimson
    val yOffsetPx = -(progress.value * 40f).roundToInt()
    val alpha = when {
        !autoDismiss -> 1f
        progress.value < 0.15f -> progress.value / 0.15f
        progress.value > 0.72f -> ((1f - progress.value) / 0.28f).coerceIn(0f, 1f)
        else -> 1f
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = resColor.copy(alpha = 0.94f),
        border = BorderStroke(1.1.dp, borderCol),
        shadowElevation = 5.dp,
        modifier = Modifier
            .offset { IntOffset(0, yOffsetPx) }
            .alpha(alpha)
            .testTag("catan_resource_popup_${popup.id}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(CatanPalette.playerPieceColor(popup.colorIndex)),
            )
            Text(
                text = popup.playerName.take(8),
                color = CatanPalette.WarmIvory.copy(alpha = 0.9f),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            val sign = if (isGain) "+" else "-"
            Text(
                text = "$sign${abs(popup.delta)} ${CatanStrings.resourceShort(popup.resource, isPersian)}",
                color = CatanPalette.WarmIvory,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
            )
        }
    }
}

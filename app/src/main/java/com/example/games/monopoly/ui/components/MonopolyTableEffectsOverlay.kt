package com.example.games.monopoly.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.EspressoText
import com.example.core.theme.MonopolyPalette
import com.example.core.theme.WarmIvoryText
import com.example.games.monopoly.model.MonopolyGameState
import com.example.games.monopoly.model.MonopolyPhase
import com.example.games.monopoly.model.MonopolyTransactionKind
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

data class MonopolyFloatingCashPopup(
    val id: Long,
    val playerName: String,
    val seatIndex: Int,
    val delta: Int,
)

data class MonopolyBotBanterEvent(
    val id: Long,
    val speakerName: String,
    val personaTitle: String,
    val seatIndex: Int,
    val quote: String,
)

object MonopolyTableEffectsDetector {
    private val personaTitlesEn = listOf(
        "The Velvet Broker",
        "Baroness of Broadwalk",
        "Commodore Sterling",
        "Lady Saffron",
        "Countess Mercer",
        "Tycoon Alistair",
    )

    private val personaTitlesFa = listOf(
        "کارگزار مخملی",
        "بارونس برادواک",
        "دریادار استرلینگ",
        "بانو زعفران",
        "کنتس مرسر",
        "سرمایه‌دار آلیستر",
    )

    fun personaTitle(seatIndex: Int, isPersian: Boolean): String {
        val list = if (isPersian) personaTitlesFa else personaTitlesEn
        return list[seatIndex.mod(list.size)]
    }

    fun detectCashDeltas(
        prev: MonopolyGameState,
        next: MonopolyGameState,
        seqBase: Long,
    ): List<MonopolyFloatingCashPopup> {
        val out = mutableListOf<MonopolyFloatingCashPopup>()
        next.players.forEachIndexed { idx, p ->
            val before = prev.playerById(p.id) ?: return@forEachIndexed
            val delta = p.cash - before.cash
            if (delta != 0) {
                out.add(
                    MonopolyFloatingCashPopup(
                        id = seqBase * 10L + idx,
                        playerName = p.name,
                        seatIndex = p.seatIndex,
                        delta = delta,
                    ),
                )
            }
        }
        return out
    }

    fun detectBotBanter(
        prev: MonopolyGameState,
        next: MonopolyGameState,
        isPersian: Boolean,
        seqBase: Long,
    ): MonopolyBotBanterEvent? {
        val active = next.activePlayer ?: return null
        val prevActive = prev.activePlayer

        // Check for a newly recorded bot transaction (auction win, trade, mortgage)
        val newestTx = next.transactions.lastOrNull()
        val prevTxSeq = prev.transactions.lastOrNull()?.seq ?: 0
        if (newestTx != null && newestTx.seq > prevTxSeq) {
            val actor = next.playerById(newestTx.actorId)
            if (actor != null && (actor.isBot || actor.disconnectedBotTakeover)) {
                val quote = when (newestTx.kindEnum()) {
                    MonopolyTransactionKind.AUCTION_WIN -> if (isPersian) {
                        "چکش خورد! این سند ارزشش خیلی بیشتر از $${newestTx.amount} است."
                    } else {
                        "Going once, sold! A steal at $${newestTx.amount}."
                    }
                    MonopolyTransactionKind.TRADE -> if (isPersian) {
                        "یک معامله هوشمندانه در سالن طلایی. دست بدهیم!"
                    } else {
                        "A gentleman's bargain. Pleasure doing business!"
                    }
                    MonopolyTransactionKind.MORTGAGE -> if (isPersian) {
                        "نقدینگی موقت برای حرکت بعدی… برمی‌گردم!"
                    } else {
                        "Temporary liquidity for my next maneuver… watch closely."
                    }
                    MonopolyTransactionKind.UNMORTGAGE -> if (isPersian) {
                        "سند دوباره آزاد شد و آماده دریافت اجاره است!"
                    } else {
                        "Back in business—collect rent with interest!"
                    }
                    else -> null
                }
                if (quote != null) {
                    return MonopolyBotBanterEvent(
                        id = seqBase,
                        speakerName = actor.name,
                        personaTitle = personaTitle(actor.seatIndex, isPersian),
                        seatIndex = actor.seatIndex,
                        quote = quote,
                    )
                }
            }
        }

        // Check if active bot just gained/lost significant cash or rolled doubles
        val bot = if (active.isBot || active.disconnectedBotTakeover) {
            active
        } else if (prevActive != null && (prevActive.isBot || prevActive.disconnectedBotTakeover)) {
            next.playerById(prevActive.id)
        } else {
            null
        } ?: return null

        val prevBot = prev.playerById(bot.id) ?: return null
        val cashDelta = bot.cash - prevBot.cash
        val ownedBefore = prev.properties.values.count { it.ownerId == bot.id }
        val ownedAfter = next.properties.values.count { it.ownerId == bot.id }

        val quote = when {
            ownedAfter > ownedBefore -> if (isPersian) {
                "یک خیابان دیگر به امپراتوری من اضافه شد!"
            } else {
                "Another fine avenue for my Atlantic City portfolio."
            }
            cashDelta <= -150 -> if (isPersian) {
                "عجب اجاره سنگینی! نوبت انتقام هم می‌رسد."
            } else {
                "Steep rent! Mark my words, I shall remember this."
            }
            cashDelta >= 200 && next.movementSeq > prev.movementSeq -> if (isPersian) {
                "عبور از شروع و ۲۰۰ دلار تازه در صندوق!"
            } else {
                "Fresh capital from GO—the parlor favors boldness."
            }
            !prevBot.inJail && bot.inJail -> if (isPersian) {
                "فقط یک سوءتفاهم اداری در دادگاه است!"
            } else {
                "A minor clerical misunderstanding—I'll be out shortly."
            }
            next.lastRollSeq > prev.lastRollSeq && next.lastDie1 == next.lastDie2 -> if (isPersian) {
                "تاس جفت! شانس امشب با من یار است."
            } else {
                "Doubles! Fortune smiles upon the parlor tonight."
            }
            next.phaseEnum() == MonopolyPhase.AUCTION && prev.phaseEnum() != MonopolyPhase.AUCTION -> if (isPersian) {
                "مزایده شروع شد! ببینیم چه کسی جیب پرپولی دارد."
            } else {
                "An auction! Let us see who truly commands capital."
            }
            else -> null
        } ?: return null

        return MonopolyBotBanterEvent(
            id = seqBase,
            speakerName = bot.name,
            personaTitle = personaTitle(bot.seatIndex, isPersian),
            seatIndex = bot.seatIndex,
            quote = quote,
        )
    }
}

/**
 * Non-blocking tabletop overlay rendering rising Floating Cash Popups (+$200 / -$350)
 * and Vintage Parlor Bot Banter speech bubbles directly over the Monopoly board.
 */
@Composable
fun MonopolyTableEffectsOverlay(
    state: MonopolyGameState,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
    previewBanter: MonopolyBotBanterEvent? = null,
    previewPopups: List<MonopolyFloatingCashPopup> = emptyList(),
) {
    var previousState by remember { mutableStateOf<MonopolyGameState?>(null) }
    val activePopups = remember { mutableStateListOf<MonopolyFloatingCashPopup>() }
    var activeBanter by remember { mutableStateOf(previewBanter) }
    var seqCounter by remember { mutableStateOf(1L) }

    LaunchedEffect(previewPopups) {
        if (previewPopups.isNotEmpty()) {
            activePopups.clear()
            activePopups.addAll(previewPopups)
        }
    }

    LaunchedEffect(previewBanter) {
        if (previewBanter != null) activeBanter = previewBanter
    }

    LaunchedEffect(state.revision) {
        val prev = previousState
        previousState = state
        if (prev == null || prev.matchId != state.matchId) return@LaunchedEffect

        val nextSeq = seqCounter++
        val deltas = MonopolyTableEffectsDetector.detectCashDeltas(prev, state, nextSeq)
        if (deltas.isNotEmpty()) {
            activePopups.addAll(deltas.take(3))
            while (activePopups.size > 4) {
                activePopups.removeAt(0)
            }
        }

        val banter = MonopolyTableEffectsDetector.detectBotBanter(prev, state, isPersian, nextSeq)
        if (banter != null) {
            activeBanter = banter
        }
    }

    LaunchedEffect(activeBanter?.id) {
        val current = activeBanter ?: return@LaunchedEffect
        if (previewBanter != null && current.id == previewBanter.id) return@LaunchedEffect
        delay(3400L)
        if (activeBanter?.id == current.id) {
            activeBanter = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        // Floating Cash Delta Pills (Top-Center rising stack)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
                .testTag("monopoly_cash_popup_layer"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            activePopups.forEach { popup ->
                FloatingCashPill(
                    popup = popup,
                    autoDismiss = previewPopups.isEmpty(),
                    onFinished = { activePopups.removeAll { it.id == popup.id } },
                )
            }
        }

        // Vintage Parlor Bot Banter Speech Ribbon (Bottom-Center above ticker)
        AnimatedVisibility(
            visible = activeBanter != null,
            enter = fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 2 },
            exit = fadeOut(tween(280)) + slideOutVertically(tween(240)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
        ) {
            activeBanter?.let { banter ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MonopolyPalette.BanterParchment.copy(alpha = 0.96f),
                    border = BorderStroke(1.3.dp, MonopolyPalette.BanterBorderBrass),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .widthIn(max = 310.dp)
                        .testTag("monopoly_bot_banter_bubble"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(MonopolyPalette.seatColor(banter.seatIndex)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = null,
                                tint = WarmIvoryText,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = banter.speakerName,
                                    color = EspressoText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "· ${banter.personaTitle}",
                                    color = MonopolyPalette.BrassDark,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "“${banter.quote}”",
                                color = EspressoText,
                                fontSize = 11.sp,
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Medium,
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
private fun FloatingCashPill(
    popup: MonopolyFloatingCashPopup,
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
            animationSpec = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
        )
        onFinished()
    }

    val isGain = popup.delta > 0
    val bgColor = if (isGain) MonopolyPalette.PopupGainGreen else MonopolyPalette.PopupLossCrimson
    val sign = if (isGain) "+" else "-"
    val yOffsetPx = -(progress.value * 44f).roundToInt()
    val alpha = when {
        !autoDismiss -> 1f
        progress.value < 0.15f -> progress.value / 0.15f
        progress.value > 0.72f -> ((1f - progress.value) / 0.28f).coerceIn(0f, 1f)
        else -> 1f
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MonopolyPalette.BrassHighlight.copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .offset { IntOffset(0, yOffsetPx) }
            .alpha(alpha)
            .testTag("monopoly_cash_popup_${popup.id}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MonopolyPalette.seatColor(popup.seatIndex)),
            )
            Text(
                text = popup.playerName.take(10),
                color = WarmIvoryText.copy(alpha = 0.90f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Text(
                text = "$sign$${abs(popup.delta)}",
                color = WarmIvoryText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
            )
        }
    }
}

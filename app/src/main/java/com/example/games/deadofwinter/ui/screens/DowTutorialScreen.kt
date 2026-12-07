@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.games.deadofwinter.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.games.deadofwinter.ui.DowMotion
import com.example.games.deadofwinter.ui.DowMotionProvider
import com.example.games.deadofwinter.ui.DowPaperStock
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.ui.DowType
import com.example.games.deadofwinter.ui.components.DowArchiveDialog
import com.example.games.deadofwinter.ui.components.DowArchiveTab
import com.example.games.deadofwinter.ui.components.DowChip
import com.example.games.deadofwinter.ui.components.DowDieFaceGlyph
import com.example.games.deadofwinter.ui.components.DowGlyph
import com.example.games.deadofwinter.ui.components.DowGlyphIcon
import com.example.games.deadofwinter.ui.components.DowPaper
import com.example.games.deadofwinter.ui.components.DowPolyhedralDie
import com.example.games.deadofwinter.ui.components.DowTrack
import com.example.games.deadofwinter.ui.dowPress
import com.example.games.deadofwinter.ui.dowReveal
import com.example.games.deadofwinter.ui.dowShake
import com.example.games.deadofwinter.ui.rememberDowMotion
import kotlinx.coroutines.delay

/*
 * THE FROSTLINE LEDGER — tutorial.
 *
 * Six chapters read as a field manual left open on the dark table. Each chapter has a lesson sheet,
 * a physical instrument, and one field decision written on a form slip. The exposure die is a real
 * d12 demo with the exact odds from the redesign bible; the colony phase can be stepped beat by beat.
 *
 * Only this file and DowLobbyScreens.kt are owned here. Foundation primitives are called, never
 * redefined.
 */

// ---------------------------------------------------------------------------
// Chapter content
// ---------------------------------------------------------------------------

private val TutorialToastMs = DowMotion.ToastIn + DowMotion.ToastHold + DowMotion.ToastOut

private data class TutorialChoice(
    val en: String,
    val fa: String,
    val correct: Boolean,
    val feedbackEn: String,
    val feedbackFa: String,
)

private enum class TutorialInstrument { COLONY, DICE, EXPOSURE, NOISE, CRISIS, PHASE }

private data class TutorialChapter(
    val titleEn: String,
    val titleFa: String,
    val ledeEn: String,
    val ledeFa: String,
    val bodyEn: String,
    val bodyFa: String,
    val noteEn: String,
    val noteFa: String,
    val choices: List<TutorialChoice>,
    val instrument: TutorialInstrument,
    val stampEn: String,
    val stampFa: String,
)

private fun tutorialChapters(): List<TutorialChapter> = listOf(
    TutorialChapter(
        titleEn = "The Colony",
        titleFa = "کلنی",
        ledeEn = "You are not one hero. You are the people keeping a frozen colony alive.",
        ledeFa = "شما یک قهرمان نیستید. شما مردمی هستید که یک کلنی یخ‌زده را زنده نگه می‌دارید.",
        bodyEn = "Morale is the colony's heartbeat. Food, waste, zombies and failed crises drain it. " +
            "At zero the story ends immediately: no final round, no comeback.",
        bodyFa = "روحیه ضربان کلنی است. غذا، زباله، زامبی‌ها و بحران‌های شکست‌خورده آن را تخلیه می‌کنند. " +
            "در صفر داستان فوراً تمام می‌شود: بدون دور آخر و بدون بازگشت.",
        noteEn = "A survivor's death, a lost crisis, waste and starvation all cost morale. Protect the rail first.",
        noteFa = "مرگ بازمانده، بحران شکست‌خورده، زباله و گرسنگی همه روحیه می‌گیرند. اول از ریل محافظت کن.",
        choices = listOf(
            TutorialChoice(
                "Protect morale above all.",
                "پیش از هر چیز از روحیه محافظت کن.",
                true,
                "Correct. Food and waste can be recovered; a zero morale track cannot.",
                "درست است. غذا و زباله قابل جبران‌اند؛ روحیه صفر قابل بازگشت نیست.",
            ),
            TutorialChoice(
                "Ignore morale and hoard weapons.",
                "روحیه را نادیده بگیر و سلاح جمع کن.",
                false,
                "Weapons help, but morale is the actual life total of the colony.",
                "سلاح کمک می‌کند، اما روحیه جان واقعی کلنی است.",
            ),
            TutorialChoice(
                "Never build barricades.",
                "هرگز سنگر نساز.",
                false,
                "Barricades prevent overruns, which kill survivors and cost morale.",
                "سنگرها از هجوم جلوگیری می‌کنند که بازمانده می‌کشد و روحیه هزینه دارد.",
            ),
        ),
        instrument = TutorialInstrument.COLONY,
        stampEn = "SURVIVAL LESSON",
        stampFa = "درس بقا",
    ),
    TutorialChapter(
        titleEn = "Action Dice",
        titleFa = "تاس‌های عمل",
        ledeEn = "Three dice are a plan. Four are a gamble.",
        ledeFa = "سه تاس یک نقشه است. چهار تاس یک قمار.",
        bodyEn = "At the start of each round you roll one die, plus one for every living survivor. " +
            "Movement and playing cards are free; attack, search, barricade, clean waste and abilities spend a die. " +
            "Attack and search values are thresholds, not bonuses.",
        bodyFa = "در شروع هر دور یک تاس می‌ریزید، به‌علاوه یک تاس برای هر بازمانده زنده. " +
            "حرکت و بازی کارت آزاد است؛ حمله، جست‌وجو، سنگر، پاک‌سازی زباله و توانایی‌ها یک تاس خرج می‌کنند. " +
            "مقدار حمله و جست‌وجو آستانه است، نه پاداش.",
        noteEn = "Unused dice are discarded at the end of your turn. A die saved is a die wasted.",
        noteFa = "تاس‌های استفاده‌نشده در پایان نوبت دور ریخته می‌شوند. تاس ذخیره‌شده، تاس هدررفته است.",
        choices = listOf(
            TutorialChoice(
                "3 dice.",
                "۳ تاس.",
                true,
                "Correct: 1 base + 2 survivors = 3 dice.",
                "درست: ۱ پایه + ۲ بازمانده = ۳ تاس.",
            ),
            TutorialChoice(
                "2 dice.",
                "۲ تاس.",
                false,
                "You get one die even before counting survivors.",
                "حتی پیش از شمردن بازمانده‌ها یک تاس می‌گیرید.",
            ),
            TutorialChoice(
                "1 die.",
                "۱ تاس.",
                false,
                "Each living survivor adds another die.",
                "هر بازمانده زنده یک تاس اضافه می‌کند.",
            ),
        ),
        instrument = TutorialInstrument.DICE,
        stampEn = "ACTION ECONOMY",
        stampFa = "اقتصاد عمل",
    ),
    TutorialChapter(
        titleEn = "Move & Exposure",
        titleFa = "حرکت و مواجهه",
        ledeEn = "The street is free to cross. It is not free to survive.",
        ledeFa = "گذر از خیابان آزاد است. زنده ماندن در آن آزاد نیست.",
        bodyEn = "Moving is free once per survivor per turn, but the snow bites. Every move rolls the " +
            "exposure die: blank, wound, frostbite, or a bite that spreads to the lowest-influence survivor " +
            "at the destination.",
        bodyFa = "حرکت برای هر بازمانده در هر دور یک بار آزاد است، اما برف گاز می‌گیرد. هر حرکت تاس مواجهه " +
            "می‌ریزد: خالی، زخم، سرمازدگی، یا گازی که به کم‌نفوذترین بازمانده مقصد سرایت می‌کند.",
        noteEn = "A fuel card played during the move skips the exposure roll entirely. Two wounds on one survivor is a death.",
        noteFa = "کارت سوختی که هنگام حرکت بازی شود، تاس مواجهه را کاملاً حذف می‌کند. دو زخم روی یک بازمانده یعنی مرگ.",
        choices = listOf(
            TutorialChoice(
                "Play a fuel card and move safely.",
                "کارت سوخت بازی کن و امن حرکت کن.",
                true,
                "Correct. Fuel is the safest way through a dangerous street.",
                "درست است. سوخت امن‌ترین راه عبور از خیابان خطرناک است.",
            ),
            TutorialChoice(
                "Move and hope for a blank.",
                "حرکت کن و امیدوار باش خالی بیاید.",
                false,
                "Sometimes necessary, but a bite can kill a survivor and spread.",
                "گاهی لازم است، اما گاز گرفتن می‌تواند بازمانده را بکشد و سرایت کند.",
            ),
            TutorialChoice(
                "Never move again.",
                "دیگر هرگز حرکت نکن.",
                false,
                "The colony cannot win if nobody searches or fights.",
                "اگر هیچ‌کس جست‌وجو یا مبارزه نکند، کلنی نمی‌تواند ببرد.",
            ),
        ),
        instrument = TutorialInstrument.EXPOSURE,
        stampEn = "EXPOSURE DIE · d12",
        stampFa = "تاس مواجهه · دوازده‌وجهی",
    ),
    TutorialChapter(
        titleEn = "Search & Noise",
        titleFa = "جست‌وجو و سر و صدا",
        ledeEn = "Every extra card is borrowed from the colony's quiet.",
        ledeFa = "هر کارت اضافه از آرامش کلنی قرض گرفته می‌شود.",
        bodyEn = "Search with a die equal to or above the survivor's search value. You draw the top card; " +
            "you may make noise to draw more and keep the best. Noise is capped at three per location, " +
            "and every noise becomes a zombie when the colony phase arrives.",
        bodyFa = "با تاسی برابر یا بالاتر از مقدار جست‌وجوی بازمانده جست‌وجو کنید. کارت رویی را می‌کشید؛ " +
            "می‌توانید سر و صدا کنید تا کارت بیشتری بکشید و بهترین را نگه دارید. سر و صدا در هر مکان حداکثر سه است " +
            "و هر سر و صدا در مرحله کلنی زامبی می‌شود.",
        noteEn = "Grocery decks find food, the hospital finds medicine, the police station finds weapons. Match the deck to the crisis.",
        noteFa = "دسته فروشگاه غذا می‌دهد، بیمارستان دارو، کلانتری سلاح. دسته را با بحران هماهنگ کن.",
        choices = listOf(
            TutorialChoice(
                "Search the hospital for medicine.",
                "بیمارستان را برای دارو بگرد.",
                true,
                "Correct. Match the search location to the crisis and objective.",
                "درست است. مکان جست‌وجو را با بحران و هدف هماهنگ کن.",
            ),
            TutorialChoice(
                "Search the library for food.",
                "کتابخانه را برای غذا بگرد.",
                false,
                "Libraries hold tools and knowledge, not canned goods.",
                "کتابخانه ابزار و دانش دارد، نه کنسرو.",
            ),
            TutorialChoice(
                "Search the colony.",
                "کلنی را بگرد.",
                false,
                "The colony has no search deck.",
                "کلنی دسته جست‌وجو ندارد.",
            ),
        ),
        instrument = TutorialInstrument.NOISE,
        stampEn = "SEARCH WELL",
        stampFa = "چاه جست‌وجو",
    ),
    TutorialChapter(
        titleEn = "Crisis & Crossroads",
        titleFa = "بحران و چهارراه",
        ledeEn = "A crisis is a bill the whole table has to pay.",
        ledeFa = "بحران صورتی است که کل میز باید بپردازد.",
        bodyEn = "Each round reveals a crisis with a symbol. Matching cards add +1; wrong cards subtract 1. " +
            "The colony needs one point per non-exiled player. Two points over the target grants morale. " +
            "In betrayal games, one player wants this to fail.",
        bodyFa = "هر دور بحرانی با یک نماد رو می‌شود. کارت‌های هم‌نماد +۱ می‌دهند؛ کارت‌های نادرست ۱ کم می‌کنند. " +
            "کلنی برای هر بازیکن غیرتبعیدی یک امتیاز لازم دارد. دو امتیاز بیشتر از هدف روحیه می‌دهد. " +
            "در بازی خیانت، یک بازیکن می‌خواهد این بحران شکست بخورد.",
        noteEn = "Do not dump your only medicine into a food crisis just to look helpful.",
        noteFa = "تنها داروی خود را فقط برای کمک‌نشان‌دادن به بحران غذا نریز.",
        choices = listOf(
            TutorialChoice(
                "Contribute a food card to a food crisis.",
                "به بحران غذا یک کارت غذا کمک کن.",
                true,
                "Correct. Matching symbols are the most efficient contribution.",
                "درست است. نمادهای هم‌خوان کارآمدترین کمک‌اند.",
            ),
            TutorialChoice(
                "Contribute a junk card to a food crisis.",
                "به بحران غذا یک کارت آشغال کمک کن.",
                false,
                "Wrong symbols subtract from the crisis score.",
                "نمادهای نادرست از امتیاز بحران کم می‌کنند.",
            ),
            TutorialChoice(
                "Contribute nothing and play a card to waste.",
                "چیزی کمک نکن و کارت را به زباله بینداز.",
                false,
                "Waste and crisis failures both drain morale.",
                "زباله و شکست بحران هر دو روحیه را تخلیه می‌کنند.",
            ),
        ),
        instrument = TutorialInstrument.CRISIS,
        stampEn = "COLLECTIVE BURDEN",
        stampFa = "بار جمعی",
    ),
    TutorialChapter(
        titleEn = "The Colony Phase",
        titleFa = "مرحله کلنی",
        ledeEn = "Every turn ends with the colony asking for its due.",
        ledeFa = "هر نوبت با طلب کلنی تمام می‌شود.",
        bodyEn = "After every player has acted, the colony phase resolves in order: pay food, check waste, " +
            "resolve the crisis, add zombies, check the main objective, advance the round. Six beats, always the same order.",
        bodyFa = "بعد از نوبت همه بازیکنان، مرحله کلنی به ترتیب حل می‌شود: پرداخت غذا، بررسی زباله، " +
            "حل بحران، افزودن زامبی، بررسی هدف اصلی، جلو بردن دور. شش ضرب، همیشه همین ترتیب.",
        noteEn = "The game ends when morale reaches zero, the round track runs out, or the main objective is stamped complete.",
        noteFa = "بازی وقتی تمام می‌شود که روحیه صفر شود، شمارش دور تمام شود یا هدف اصلی مهر کامل بخورد.",
        choices = listOf(
            TutorialChoice(
                "Pay food, resolve the crisis, add zombies, check the objective.",
                "غذا بده، بحران را حل کن، زامبی اضافه کن، هدف را بررسی کن.",
                true,
                "Correct. This is the exact colony phase order.",
                "درست است. این ترتیب دقیق مرحله کلنی است.",
            ),
            TutorialChoice(
                "Check the objective first, then pay food.",
                "اول هدف را بررسی کن، بعد غذا بده.",
                false,
                "The objective is checked after food, waste, crisis and zombies.",
                "هدف بعد از غذا، زباله، بحران و زامبی بررسی می‌شود.",
            ),
            TutorialChoice(
                "Skip the crisis if morale is high.",
                "اگر روحیه بالاست بحران را رد کن.",
                false,
                "Crises always resolve; high morale is not an excuse.",
                "بحران‌ها همیشه حل می‌شوند؛ روحیه بالا بهانه نیست.",
            ),
        ),
        instrument = TutorialInstrument.PHASE,
        stampEn = "THE SIX BEATS",
        stampFa = "شش ضرب",
    ),
)

// ---------------------------------------------------------------------------
// Public screen
// ---------------------------------------------------------------------------

@Composable
fun DowTutorialScreen(
    strings: DowStrings,
    onFinishTutorial: () -> Unit,
    onBack: () -> Unit,
) {
    val chapters = remember { tutorialChapters() }
    var chapterIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedChoice by rememberSaveable { mutableIntStateOf(-1) }
    var showArchive by remember { mutableStateOf(false) }
    var reducedOverride by rememberSaveable { mutableStateOf(false) }
    var flash by remember { mutableStateOf<String?>(null) }

    val systemMotion = rememberDowMotion()
    val reduced = reducedOverride || systemMotion.reduced
    val answered = selectedChoice >= 0
    val lastChapter = chapterIndex >= chapters.lastIndex

    LaunchedEffect(flash) {
        if (flash != null) {
            delay(TutorialToastMs.toLong())
            flash = null
        }
    }

    fun goTo(index: Int) {
        chapterIndex = index.coerceIn(0, chapters.lastIndex)
        selectedChoice = -1
    }

    LaunchedEffect(chapters.size) {
        if (chapterIndex > chapters.lastIndex) {
            chapterIndex = 0
            selectedChoice = -1
        }
    }

    DowMotionProvider(reduced) {
        CompositionLocalProvider(LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            Box(Modifier.fillMaxSize()) {
                TutorialBackdrop()
                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                    TutorialHeader(
                        strings = strings,
                        chapterCount = chapters.size,
                        showMotionToggle = !systemMotion.reduced,
                        reducedMotion = reduced,
                        onToggleMotion = { reducedOverride = it },
                        onBack = onBack,
                        onOpenArchive = { showArchive = true },
                    )
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                        val widePanes = maxWidth >= 760.dp || maxWidth > maxHeight
                        if (widePanes) {
                            TutorialWide(
                                strings = strings,
                                chapters = chapters,
                                chapterIndex = chapterIndex,
                                selectedChoice = selectedChoice,
                                showLedger = maxWidth >= 760.dp && maxHeight >= 500.dp,
                                onSelect = { selectedChoice = it },
                                onChapter = ::goTo,
                            )
                        } else {
                            TutorialCompact(
                                strings = strings,
                                chapters = chapters,
                                chapterIndex = chapterIndex,
                                selectedChoice = selectedChoice,
                                onSelect = { selectedChoice = it },
                                onChapter = ::goTo,
                            )
                        }
                    }
                    TutorialFooter(
                        strings = strings,
                        chapterIndex = chapterIndex,
                        chapterCount = chapters.size,
                        lastChapter = lastChapter,
                        answered = answered,
                        onPrevious = if (chapterIndex > 0) ({ goTo(chapterIndex - 1) }) else null,
                        onNext = {
                            if (!answered) {
                                flash = strings.t("Choose a slip first.", "اول یک برگه انتخاب کن.")
                            } else if (lastChapter) {
                                onFinishTutorial()
                            } else {
                                goTo(chapterIndex + 1)
                            }
                        },
                    )
                }
                AnimatedVisibility(
                    visible = flash != null,
                    enter = fadeIn(tween(DowMotion.ToastIn)) + slideInVertically(tween(DowMotion.ToastIn)) { it / 3 },
                    exit = fadeOut(tween(DowMotion.ToastOut)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 84.dp, start = 16.dp, end = 16.dp),
                ) {
                    TutorialInkStamp(message = flash.orEmpty())
                }
            }
            if (showArchive) {
                DowArchiveDialog(
                    strings = strings,
                    initialTab = DowArchiveTab.STORIES,
                    onDismiss = { showArchive = false },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Backdrop and header
// ---------------------------------------------------------------------------

@Composable
private fun TutorialBackdrop() {
    val specks = remember {
        val random = java.util.Random(1955L)
        List(24) { Offset(random.nextFloat(), random.nextFloat() * 0.5f) to (1.1f + random.nextFloat() * 1.6f) }
    }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(
            Brush.verticalGradient(
                listOf(DowTokens.TableEdge, DowTokens.TableWood, DowTokens.Table),
            ),
        )
        drawCircle(
            DowTokens.Lamp.copy(alpha = 0.05f),
            radius = size.width * 0.7f,
            center = Offset(size.width * 0.5f, -size.height * 0.08f),
        )
        specks.forEach { (fraction, radius) ->
            drawCircle(
                DowTokens.Snow.copy(alpha = 0.05f),
                radius,
                Offset(fraction.x * size.width, fraction.y * size.height),
            )
        }
    }
}

@Composable
private fun TutorialHeader(
    strings: DowStrings,
    chapterCount: Int,
    showMotionToggle: Boolean,
    reducedMotion: Boolean,
    onToggleMotion: (Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenArchive: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .dowReveal(visible = true)
            .background(DowTokens.Table.copy(alpha = 0.72f))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TutorialChromeButton(description = strings.back, onClick = onBack) {
            TutorialBackArrow(strings.isPersian, DowTokens.Bone)
        }
        Column(Modifier.weight(1f)) {
            Text(
                strings.t("FIELD MANUAL", "دفترچه میدانی"),
                color = DowTokens.Brass,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = if (strings.isPersian) 0.sp else 1.4.sp,
                maxLines = 1,
            )
            Text(
                strings.tutorial,
                color = DowTokens.Bone,
                style = DowType.cardTitle(strings.isPersian).copy(
                    fontSize = if (strings.isPersian) 18.sp else 19.sp,
                    lineHeight = if (strings.isPersian) 26.sp else 23.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                strings.t(
                    "${strings.number(chapterCount)} chapters · about four minutes",
                    "${strings.number(chapterCount)} فصل · حدود چهار دقیقه",
                ),
                color = DowTokens.Parchment.copy(alpha = 0.7f),
                fontSize = 11.sp,
                maxLines = 2,
            )
        }
        if (showMotionToggle) {
            TutorialChromeButton(
                description = if (reducedMotion) {
                    strings.t("Enable motion", "فعال‌کردن حرکت")
                } else {
                    strings.reduceMotion
                },
                onClick = { onToggleMotion(!reducedMotion) },
            ) {
                TutorialMotionGlyph(reducedMotion, if (reducedMotion) DowTokens.Hazard else DowTokens.ParchmentLight)
            }
        }
        TutorialChromeButton(
            description = strings.storyArchive,
            onClick = onOpenArchive,
        ) {
            DowGlyphIcon(DowGlyph.PINNED_SHEET, Modifier.size(18.dp), color = DowTokens.ParchmentLight)
        }
    }
}

@Composable
private fun TutorialChapterTitle(chapter: TutorialChapter, strings: DowStrings) {
    Text(
        if (strings.isPersian) chapter.titleFa else chapter.titleEn,
        color = DowTokens.Ink,
        style = DowType.display(strings.isPersian).copy(
            fontSize = if (strings.isPersian) 27.sp else 28.sp,
            lineHeight = if (strings.isPersian) 38.sp else 34.sp,
        ),
    )
}

// ---------------------------------------------------------------------------
// Wide and compact chapter layouts
// ---------------------------------------------------------------------------

@Composable
private fun TutorialWide(
    strings: DowStrings,
    chapters: List<TutorialChapter>,
    chapterIndex: Int,
    selectedChoice: Int,
    showLedger: Boolean,
    onSelect: (Int) -> Unit,
    onChapter: (Int) -> Unit,
) {
    val motion = rememberDowMotion()
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        if (!showLedger) {
            TutorialChapterTabs(
                strings = strings,
                chapters = chapters,
                chapterIndex = chapterIndex,
                onChapter = onChapter,
            )
        }
        Row(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (showLedger) {
                TutorialLedger(
                    strings = strings,
                    chapters = chapters,
                    chapterIndex = chapterIndex,
                    onChapter = onChapter,
                )
                Box(Modifier.width(1.dp).fillMaxHeight().background(DowTokens.Parchment.copy(alpha = 0.08f)))
            }
            AnimatedContent(
                targetState = chapterIndex,
                transitionSpec = { chapterTransition(motion.reduced) },
                label = "chapterWide",
                modifier = Modifier.weight(1.15f).fillMaxHeight(),
            ) { index ->
                val chapter = chapters[index.coerceIn(0, chapters.lastIndex)]
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TutorialLessonSheet(strings = strings, chapter = chapter, chapterIndex = index)
                    TutorialInstrumentPanel(strings = strings, chapter = chapter)
                }
            }
            AnimatedContent(
                targetState = chapterIndex,
                transitionSpec = { chapterTransition(motion.reduced) },
                label = "decisionWide",
                modifier = Modifier.weight(0.9f).fillMaxHeight(),
            ) { index ->
                val chapter = chapters[index.coerceIn(0, chapters.lastIndex)]
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TutorialDecisionForm(
                        strings = strings,
                        chapter = chapter,
                        selectedChoice = selectedChoice,
                        onSelect = onSelect,
                    )
                }
            }
        }
    }
}

@Composable
private fun TutorialCompact(
    strings: DowStrings,
    chapters: List<TutorialChapter>,
    chapterIndex: Int,
    selectedChoice: Int,
    onSelect: (Int) -> Unit,
    onChapter: (Int) -> Unit,
) {
    val motion = rememberDowMotion()
    Column(Modifier.fillMaxSize()) {
        TutorialChapterTabs(
            strings = strings,
            chapters = chapters,
            chapterIndex = chapterIndex,
            onChapter = onChapter,
        )
        AnimatedContent(
            targetState = chapterIndex,
            transitionSpec = { chapterTransition(motion.reduced) },
            label = "chapterCompact",
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { index ->
            val current = chapters[index.coerceIn(0, chapters.lastIndex)]
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TutorialLessonSheet(strings = strings, chapter = current, chapterIndex = index)
                TutorialDecisionForm(
                    strings = strings,
                    chapter = current,
                    selectedChoice = selectedChoice,
                    onSelect = onSelect,
                )
                TutorialInstrumentPanel(strings = strings, chapter = current)
            }
        }
    }
}

private fun AnimatedContentTransitionScope<Int>.chapterTransition(reduced: Boolean): ContentTransform {
    return if (reduced) {
        fadeIn(tween(DowMotion.ReducedCrossfade)) togetherWith
            fadeOut(tween(DowMotion.ReducedCrossfade))
    } else {
        (fadeIn(tween(DowMotion.Draw, easing = DowMotion.EmphasizedDecelerate)) +
            slideInVertically(tween(DowMotion.Draw, easing = DowMotion.EmphasizedDecelerate)) { it / 24 }) togetherWith
            fadeOut(tween(DowMotion.Tap, easing = DowMotion.Accelerate))
    }
}

// ---------------------------------------------------------------------------
// Ledger and tabs
// ---------------------------------------------------------------------------

@Composable
private fun TutorialLedger(
    strings: DowStrings,
    chapters: List<TutorialChapter>,
    chapterIndex: Int,
    onChapter: (Int) -> Unit,
) {
    Column(
        Modifier
            .width(174.dp)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(4.dp, 14.dp).background(DowTokens.Brass, RoundedCornerShape(1.dp)))
            Spacer(Modifier.width(6.dp))
            Text(
                strings.t("CONTENTS", "فهرست"),
                color = DowTokens.ParchmentLight,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = if (strings.isPersian) 0.sp else 1.3.sp,
            )
        }
        Text(
            strings.t("Six chapters. One winter.", "شش فصل. یک زمستان."),
            color = DowTokens.Parchment.copy(alpha = 0.7f),
            fontSize = 11.sp,
            modifier = Modifier.padding(bottom = 2.dp),
        )
        chapters.forEachIndexed { index, chapter ->
            val current = index == chapterIndex
            val done = index < chapterIndex
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(DowTokens.CardRadius))
                    .background(
                        if (current) DowTokens.Parchment.copy(alpha = 0.10f) else Color.Transparent,
                    )
                    .border(
                        1.dp,
                        if (current) DowTokens.Brass.copy(alpha = 0.6f) else Color.Transparent,
                        RoundedCornerShape(DowTokens.CardRadius),
                    )
                    .clickable(role = Role.Tab, onClick = { onChapter(index) })
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .semantics {
                        selected = current
                        role = Role.Tab
                        stateDescription = when {
                            current -> strings.t("Current chapter", "فصل جاری")
                            done -> strings.t("Read", "خوانده‌شده")
                            else -> strings.t("Not read yet", "خوانده‌نشده")
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                current -> DowTokens.Crimson
                                done -> DowTokens.Moss
                                else -> DowTokens.Parchment.copy(alpha = 0.12f)
                            },
                        )
                        .border(1.dp, DowTokens.Ink.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (done && !current) {
                        TutorialCheckIcon(DowTokens.Bone, 12.dp)
                    } else {
                        Text(
                            strings.number(index + 1),
                            color = if (current) DowTokens.Bone else DowTokens.Parchment.copy(alpha = 0.7f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = DowType.Instrument.fontFamily,
                        )
                    }
                }
                Text(
                    if (strings.isPersian) chapter.titleFa else chapter.titleEn,
                    color = if (current) DowTokens.Bone else DowTokens.Parchment.copy(alpha = if (done) 0.7f else 0.5f),
                    fontSize = 11.5.sp,
                    fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        TutorialChapterRail(strings = strings, chapterIndex = chapterIndex, chapterCount = chapters.size)
    }
}

@Composable
private fun TutorialChapterTabs(
    strings: DowStrings,
    chapters: List<TutorialChapter>,
    chapterIndex: Int,
    onChapter: (Int) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        chapters.forEachIndexed { index, chapter ->
            val current = index == chapterIndex
            Row(
                Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (current) DowTokens.Parchment.copy(alpha = 0.12f) else Color.Transparent)
                    .border(
                        1.dp,
                        if (current) DowTokens.Brass.copy(alpha = 0.7f) else DowTokens.Parchment.copy(alpha = 0.14f),
                        RoundedCornerShape(4.dp),
                    )
                    .clickable(role = Role.Tab, onClick = { onChapter(index) })
                    .padding(horizontal = 10.dp)
                    .semantics {
                        selected = current
                        role = Role.Tab
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    strings.number(index + 1),
                    color = if (current) DowTokens.Hazard else DowTokens.Parchment.copy(alpha = 0.5f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = DowType.Instrument.fontFamily,
                )
                Text(
                    if (strings.isPersian) chapter.titleFa else chapter.titleEn,
                    color = if (current) DowTokens.Bone else DowTokens.Parchment.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Lesson and instrument
// ---------------------------------------------------------------------------

@Composable
private fun TutorialLessonSheet(
    strings: DowStrings,
    chapter: TutorialChapter,
    chapterIndex: Int,
) {
    DowPaper(
        modifier = Modifier.fillMaxWidth(),
        stock = DowPaperStock.INDEX,
        elevation = 8.dp,
        handlingSeed = chapter.titleEn.hashCode(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TutorialStamp(
                    strings = strings,
                    text = strings.t("CHAPTER", "فصل") + " " +
                        strings.number((chapterIndex + 1).toString().padStart(2, '0')),
                    ink = DowTokens.Oxblood,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (strings.isPersian) chapter.stampFa else chapter.stampEn,
                    color = DowTokens.InkMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (strings.isPersian) 0.sp else 0.9.sp,
                    maxLines = 1,
                )
            }
            TutorialChapterTitle(chapter, strings)
            Text(
                if (strings.isPersian) chapter.ledeFa else chapter.ledeEn,
                color = DowTokens.Ink,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                if (strings.isPersian) chapter.bodyFa else chapter.bodyEn,
                color = DowTokens.InkMuted,
                fontSize = 12.sp,
                lineHeight = 19.sp,
            )
            TutorialFieldNote(strings = strings, chapter = chapter)
        }
    }
}

@Composable
private fun TutorialFieldNote(strings: DowStrings, chapter: TutorialChapter) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(DowTokens.Manila.copy(alpha = 0.42f))
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.width(3.dp).heightIn(min = 34.dp).background(DowTokens.Oxblood))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                strings.t("FIELD NOTE", "یادداشت میدانی"),
                color = DowTokens.Oxblood,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = if (strings.isPersian) 0.sp else 1.0.sp,
            )
            Text(
                if (strings.isPersian) chapter.noteFa else chapter.noteEn,
                color = DowTokens.Ink,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
        }
    }
}

@Composable
private fun TutorialInstrumentPanel(strings: DowStrings, chapter: TutorialChapter) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DowTokens.CardRadius))
            .background(
                Brush.verticalGradient(
                    listOf(DowTokens.ColonyPlate, DowTokens.Ink),
                ),
            )
            .border(1.dp, DowTokens.Brass.copy(alpha = 0.35f), RoundedCornerShape(DowTokens.CardRadius)),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DowGlyphIcon(
                    when (chapter.instrument) {
                        TutorialInstrument.COLONY -> DowGlyph.HOUSE
                        TutorialInstrument.DICE -> DowGlyph.SEAL
                        TutorialInstrument.EXPOSURE -> DowGlyph.SNOWFLAKE
                        TutorialInstrument.NOISE -> DowGlyph.EAR
                        TutorialInstrument.CRISIS -> DowGlyph.RADIO_TOWER
                        TutorialInstrument.PHASE -> DowGlyph.PINNED_SHEET
                    },
                    Modifier.size(16.dp),
                    color = DowTokens.Hazard,
                )
                Text(
                    strings.t("INSTRUMENT", "ابزار"),
                    color = DowTokens.Brass,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (strings.isPersian) 0.sp else 1.3.sp,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (strings.isPersian) chapter.stampFa else chapter.stampEn,
                    color = DowTokens.Parchment.copy(alpha = 0.65f),
                    fontSize = 9.sp,
                    maxLines = 1,
                )
            }
            when (chapter.instrument) {
                TutorialInstrument.COLONY -> ColonyInstrument(strings)
                TutorialInstrument.DICE -> DiceInstrument(strings)
                TutorialInstrument.EXPOSURE -> ExposureInstrument(strings)
                TutorialInstrument.NOISE -> NoiseInstrument(strings)
                TutorialInstrument.CRISIS -> CrisisInstrument(strings)
                TutorialInstrument.PHASE -> PhaseInstrument(strings)
            }
        }
    }
}

@Composable
private fun ColonyInstrument(strings: DowStrings) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DowTrack(
            value = 6,
            max = 10,
            label = strings.morale,
            pegColor = DowTokens.Crimson,
            valueText = strings.number(6),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            DowChip(DowGlyph.TIN, 3, contentDescription = strings.food)
            DowChip(DowGlyph.BUNDLE, 4, contentDescription = strings.waste)
            DowChip(DowGlyph.BUST, 2, contentDescription = strings.helpless)
        }
        Text(
            strings.t(
                "The rail runs 0–10. Zero ends the story; ten is not immortality.",
                "ریل از ۰ تا ۱۰ است. صفر داستان را تمام می‌کند؛ ده جاودانگی نیست.",
            ),
            color = DowTokens.Parchment.copy(alpha = 0.72f),
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun DiceInstrument(strings: DowStrings) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            DowPolyhedralDie(rank = 4, sides = 6, enabled = false)
            DowPolyhedralDie(rank = 2, sides = 6, enabled = false)
            DowPolyhedralDie(rank = 6, sides = 6, enabled = false)
            Spacer(Modifier.weight(1f))
            Text(
                strings.t("1 base + 2 survivors = 3 dice", "۱ پایه + ۲ بازمانده = ۳ تاس"),
                color = DowTokens.ParchmentLight,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                lineHeight = 15.sp,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            InstrumentStamp(strings.attackLine(2), DowTokens.Frost)
            InstrumentStamp(strings.searchLine(3), DowTokens.Moss)
        }
        Text(
            strings.t(
                "A 2+ survivor needs a 2 or higher. Ranks above six are automatic successes with special dice.",
                "بازمانده ۲+ به تاس ۲ یا بالاتر نیاز دارد. نتیجه بالاتر از شش با تاس‌های ویژه موفقیت خودکار است.",
            ),
            color = DowTokens.Parchment.copy(alpha = 0.72f),
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun NoiseInstrument(strings: DowStrings) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(3) { index ->
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (index < 2) DowTokens.Hazard.copy(alpha = 0.16f) else Color.Transparent,
                        )
                        .border(
                            1.2.dp,
                            if (index < 2) DowTokens.Hazard else DowTokens.Parchment.copy(alpha = 0.3f),
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    DowGlyphIcon(
                        DowGlyph.EAR,
                        Modifier.size(20.dp),
                        color = if (index < 2) DowTokens.Hazard else DowTokens.Parchment.copy(alpha = 0.35f),
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Text(
                strings.ratio(2, 3),
                color = DowTokens.Hazard,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                fontFamily = DowType.Instrument.fontFamily,
            )
            Text(
                strings.noise.uppercase(),
                color = DowTokens.Parchment.copy(alpha = 0.6f),
                fontSize = 9.sp,
                letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(34.dp, 26.dp)) {
                repeat(3) { index ->
                    drawRoundRect(
                        DowTokens.Parchment.copy(alpha = 0.30f + index * 0.16f),
                        topLeft = Offset(index * 3.5f, index * 2.5f),
                        size = Size(size.width - 10f, size.height - 7f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f),
                    )
                    drawRoundRect(
                        DowTokens.Ink.copy(alpha = 0.7f),
                        topLeft = Offset(index * 3.5f, index * 2.5f),
                        size = Size(size.width - 10f, size.height - 7f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f),
                        style = Stroke(1f),
                    )
                }
            }
            Text(
                strings.t(
                    "Noise 2 becomes 2 zombies at the colony in the colony phase.",
                    "سر و صدای ۲ در مرحله کلنی به ۲ زامبی در کلنی تبدیل می‌شود.",
                ),
                color = DowTokens.Parchment.copy(alpha = 0.72f),
                fontSize = 10.5.sp,
                lineHeight = 15.sp,
            )
        }
    }
}

@Composable
private fun CrisisInstrument(strings: DowStrings) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        DowPaper(
            modifier = Modifier.weight(1.4f).heightIn(min = 188.dp),
            stock = DowPaperStock.FORM,
            elevation = 5.dp,
            handlingSeed = 404,
        ) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    strings.crisis.uppercase(),
                    color = DowTokens.Oxblood,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (strings.isPersian) 0.sp else 1.2.sp,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DowGlyphIcon(DowGlyph.TIN, Modifier.size(28.dp), color = DowTokens.MossInk)
                    Text(
                        strings.food,
                        color = DowTokens.Ink,
                        style = DowType.objectName(strings.isPersian).copy(fontSize = 14.sp),
                    )
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(DowTokens.Ink.copy(alpha = 0.2f)))
                Text(
                    strings.ratio(3, 4),
                    color = DowTokens.Ink,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = DowType.Instrument.fontFamily,
                )
                Text(
                    strings.t("score / needed", "امتیاز / لازم"),
                    color = DowTokens.InkMuted,
                    fontSize = 9.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    strings.t("+1 matching", "+${strings.number(1)} هم‌نماد"),
                    color = DowTokens.MossInk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    strings.t("−1 wrong", "−${strings.number(1)} نادرست"),
                    color = DowTokens.Oxblood,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                strings.t(
                    "One point per non-exiled player. Two over the target is morale.",
                    "برای هر بازیکن غیرتبعیدی یک امتیاز. دو امتیاز بیشتر از هدف روحیه است.",
                ),
                color = DowTokens.ParchmentLight,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
            Text(
                strings.t(
                    "A crossroads card is a moral trap, not a rules exception. Choose the person, then live with the colony.",
                    "کارت چهارراه یک تله اخلاقی است، نه استثنای قانونی. آدم را انتخاب کن، بعد با کلنی زندگی کن.",
                ),
                color = DowTokens.Parchment.copy(alpha = 0.72f),
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
        }
    }
}

@Composable
private fun PhaseInstrument(strings: DowStrings) {
    var beat by rememberSaveable { mutableIntStateOf(0) }
    val beats = listOf(
        strings.t("Pay food", "پرداخت غذا"),
        strings.t("Check waste", "بررسی زباله"),
        strings.t("Resolve crisis", "حل بحران"),
        strings.t("Add zombies", "افزودن زامبی"),
        strings.t("Check objective", "بررسی هدف"),
        strings.t("Advance round", "جلو بردن دور"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        beats.forEachIndexed { index, label ->
            val active = index == beat
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 30.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (active) DowTokens.Parchment.copy(alpha = 0.10f) else Color.Transparent)
                    .padding(horizontal = 4.dp)
                    .semantics {
                        selected = active
                        stateDescription = if (active) {
                            strings.t("Current beat", "ضرب جاری")
                        } else {
                            strings.t("Later", "بعدتر")
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (active) DowTokens.Crimson else DowTokens.Brass.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        strings.number(index + 1),
                        color = DowTokens.Bone,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = DowType.Instrument.fontFamily,
                    )
                }
                Text(
                    label,
                    color = if (active) DowTokens.Bone else DowTokens.Parchment.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1f),
                )
                if (active) {
                    Text(
                        strings.t("NOW", "اکنون"),
                        color = DowTokens.Hazard,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                    )
                }
            }
        }
        InstrumentButton(
            label = strings.t("Next beat", "ضرب بعدی"),
            onClick = { beat = (beat + 1) % beats.size },
        ) {
            TutorialChevron(DowTokens.Bone, 12.dp, rtl = strings.isPersian)
        }
    }
}

// ---------------------------------------------------------------------------
// Exposure demo: exact d12 odds
// ---------------------------------------------------------------------------

private data class ExposureFace(
    val glyph: DowDieFaceGlyph,
    val labelEn: String,
    val labelFa: String,
    val outcomeEn: String,
    val outcomeFa: String,
    val bitten: Boolean = false,
)

private val ExposureSequence = listOf(
    ExposureFace(
        DowDieFaceGlyph.BLANK,
        "Blank",
        "خالی",
        "The street lets you pass. Nothing is added to the colony.",
        "خیابان اجازه عبور می‌دهد. چیزی به کلنی اضافه نمی‌شود.",
    ),
    ExposureFace(
        DowDieFaceGlyph.WOUND,
        "Wound",
        "زخم",
        "A wet line across the wrist. Keep the wound token.",
        "خطی خیس روی مچ. نشانه زخم را نگه دار.",
    ),
    ExposureFace(
        DowDieFaceGlyph.FROSTBITE,
        "Frostbite",
        "سرمازدگی",
        "The fingers go white. Frostbite is paid at upkeep.",
        "انگشتان سفید می‌شوند. سرمازدگی در نگهداری پرداخت می‌شود.",
    ),
    ExposureFace(
        DowDieFaceGlyph.BLANK,
        "Blank",
        "خالی",
        "The street lets you pass. Nothing is added to the colony.",
        "خیابان اجازه عبور می‌دهد. چیزی به کلنی اضافه نمی‌شود.",
    ),
    ExposureFace(
        DowDieFaceGlyph.WOUND,
        "Wound",
        "زخم",
        "Another wound. Two wounds on one survivor is a death.",
        "یک زخم دیگر. دو زخم روی یک بازمانده یعنی مرگ.",
    ),
    ExposureFace(
        DowDieFaceGlyph.BLANK,
        "Blank",
        "خالی",
        "The street lets you pass. Nothing is added to the colony.",
        "خیابان اجازه عبور می‌دهد. چیزی به کلنی اضافه نمی‌شود.",
    ),
    ExposureFace(
        DowDieFaceGlyph.BITTEN,
        "Bitten",
        "گاز گرفته",
        "Bitten. The chain passes to the lowest-influence survivor at the destination. A blank on the next roll stops it.",
        "گاز گرفته شد. زنجیره به کم‌نفوذترین بازمانده مقصد می‌رسد. خالی آمدن تاس بعدی آن را متوقف می‌کند.",
        bitten = true,
    ),
    ExposureFace(
        DowDieFaceGlyph.BLANK,
        "Blank",
        "خالی",
        "The street lets you pass. Nothing is added to the colony.",
        "خیابان اجازه عبور می‌دهد. چیزی به کلنی اضافه نمی‌شود.",
    ),
    ExposureFace(
        DowDieFaceGlyph.FROSTBITE,
        "Frostbite",
        "سرمازدگی",
        "The fingers go white. Frostbite is paid at upkeep.",
        "انگشتان سفید می‌شوند. سرمازدگی در نگهداری پرداخت می‌شود.",
    ),
    ExposureFace(
        DowDieFaceGlyph.BLANK,
        "Blank",
        "خالی",
        "The street lets you pass. Nothing is added to the colony.",
        "خیابان اجازه عبور می‌دهد. چیزی به کلنی اضافه نمی‌شود.",
    ),
    ExposureFace(
        DowDieFaceGlyph.WOUND,
        "Wound",
        "زخم",
        "A wet line across the wrist. Keep the wound token.",
        "خطی خیس روی مچ. نشانه زخم را نگه دار.",
    ),
    ExposureFace(
        DowDieFaceGlyph.BLANK,
        "Blank",
        "خالی",
        "The street lets you pass. Nothing is added to the colony.",
        "خیابان اجازه عبور می‌دهد. چیزی به کلنی اضافه نمی‌شود.",
    ),
)

@Composable
private fun ExposureInstrument(strings: DowStrings) {
    var rollSeq by rememberSaveable { mutableIntStateOf(-1) }
    val face = if (rollSeq >= 0) ExposureSequence[rollSeq % ExposureSequence.size] else null
    val source = remember { MutableInteractionSource() }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(70.dp)
                    .clip(CircleShape)
                    .clickable(interactionSource = source, indication = null, role = Role.Button) { rollSeq++ }
                    .dowPress(source)
                    .dowShake(if (rollSeq >= 0) rollSeq else null)
                    .semantics {
                        contentDescription = strings.t("Roll the exposure die", "تاس مواجهه را بریز")
                        role = Role.Button
                    },
                contentAlignment = Alignment.Center,
            ) {
                DowPolyhedralDie(
                    rank = 1,
                    sides = 12,
                    glyph = face?.glyph ?: DowDieFaceGlyph.BLANK,
                    enabled = false,
                    onClick = {},
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    face?.let { if (strings.isPersian) it.labelFa else it.labelEn }
                        ?: strings.t("The exposure die", "تاس مواجهه"),
                    color = if (face?.bitten == true) DowTokens.Hazard else DowTokens.Bone,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                Text(
                    face?.let { if (strings.isPersian) it.outcomeFa else it.outcomeEn }
                        ?: strings.t(
                            "Tap the die. Every move rolls it; fuel skips the roll.",
                            "تاس را بزن. هر حرکت آن را می‌ریزد؛ سوخت تاس را حذف می‌کند.",
                        ),
                    color = DowTokens.Parchment.copy(alpha = 0.72f),
                    fontSize = 10.5.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ExposureOddsCell(strings, DowGlyph.TIN, 6, 0.5, DowTokens.ParchmentLight, Modifier.weight(1f)) {
                DowGlyphIcon(DowGlyph.EAR, Modifier.size(14.dp), color = DowTokens.Parchment.copy(alpha = 0.5f))
            }
            ExposureOddsCell(strings, DowGlyph.DROP, 3, 0.25, DowTokens.Crimson, Modifier.weight(1f)) {
                DowGlyphIcon(DowGlyph.DROP, Modifier.size(14.dp), color = DowTokens.Crimson)
            }
            ExposureOddsCell(strings, DowGlyph.SNOWFLAKE, 2, 1.0 / 6.0, DowTokens.Frost, Modifier.weight(1f)) {
                DowGlyphIcon(DowGlyph.SNOWFLAKE, Modifier.size(14.dp), color = DowTokens.Frost)
            }
            ExposureOddsCell(strings, DowGlyph.TEETH, 1, 1.0 / 12.0, DowTokens.Hazard, Modifier.weight(1f)) {
                DowGlyphIcon(DowGlyph.TEETH, Modifier.size(14.dp), color = DowTokens.Hazard)
            }
        }
        Text(
            strings.t(
                "Standard d12: ${strings.number(6)} blank · ${strings.number(3)} wound · " +
                    "${strings.number(2)} frostbite · ${strings.number(1)} bitten. A blank on a spread roll stops the chain.",
                "تاس استاندارد دوازده‌وجهی: ${strings.number(6)} خالی · ${strings.number(3)} زخم · " +
                    "${strings.number(2)} سرمازدگی · ${strings.number(1)} گاز. خالی آمدن در تاس سرایت زنجیره را متوقف می‌کند.",
            ),
            color = DowTokens.Parchment.copy(alpha = 0.7f),
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
        if (face?.bitten == true) {
            Text(
                strings.chainStops,
                color = DowTokens.Hazard,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun ExposureOddsCell(
    strings: DowStrings,
    glyph: DowGlyph,
    count: Int,
    fraction: Double,
    ink: Color,
    modifier: Modifier = Modifier,
    icon: @Composable BoxScope.() -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(3.dp))
            .background(DowTokens.Ink.copy(alpha = 0.35f))
            .border(1.dp, ink.copy(alpha = 0.35f), RoundedCornerShape(3.dp))
            .padding(horizontal = 5.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Box(Modifier.size(14.dp), contentAlignment = Alignment.Center, content = icon)
        Text(
            strings.percent(fraction, 1),
            color = ink,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            fontFamily = DowType.Instrument.fontFamily,
            maxLines = 1,
        )
        Text(
            strings.ratio(count, 12),
            color = DowTokens.Parchment.copy(alpha = 0.7f),
            fontSize = 10.sp,
            fontFamily = DowType.Instrument.fontFamily,
            maxLines = 1,
        )
        Text(
            when (glyph) {
                DowGlyph.TIN -> strings.t("BLANK", "خالی")
                DowGlyph.DROP -> strings.t("WOUND", "زخم")
                DowGlyph.SNOWFLAKE -> strings.t("FROST", "سرما")
                else -> strings.t("BITE", "گاز")
            },
            color = DowTokens.Parchment.copy(alpha = 0.72f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------
// Decision form
// ---------------------------------------------------------------------------

@Composable
private fun TutorialDecisionForm(
    strings: DowStrings,
    chapter: TutorialChapter,
    selectedChoice: Int,
    onSelect: (Int) -> Unit,
) {
    val answered = selectedChoice >= 0
    val correct = answered && chapter.choices[selectedChoice].correct
    DowPaper(
        modifier = Modifier.fillMaxWidth(),
        stock = DowPaperStock.FORM,
        elevation = 7.dp,
        handlingSeed = chapter.titleEn.hashCode() + 7,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TutorialStamp(
                    strings = strings,
                    text = strings.t("FIELD DECISION", "تصمیم میدانی"),
                    ink = DowTokens.Oxblood,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    strings.t("${strings.number(1)} SLIP", "${strings.number(1)} برگه"),
                    color = DowTokens.InkMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                )
            }
            Text(
                strings.t(
                    "Choose the line you would act on.",
                    "خطی را انتخاب کن که بر اساسش عمل می‌کنی.",
                ),
                color = DowTokens.Ink,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Bold,
            )
            chapter.choices.forEachIndexed { index, choice ->
                val chosen = selectedChoice == index
                val stateField = when {
                    !chosen -> null
                    choice.correct -> DowTokens.MossInk
                    else -> DowTokens.Oxblood
                }
                TutorialDecisionSlip(
                    strings = strings,
                    index = index,
                    text = if (strings.isPersian) choice.fa else choice.en,
                    chosen = chosen,
                    stateField = stateField,
                    revealedCorrect = answered,
                    isCorrect = choice.correct,
                    onClick = { onSelect(index) },
                )
            }
            if (answered) {
                TutorialFeedback(
                    strings = strings,
                    correct = correct,
                    text = if (strings.isPersian) {
                        chapter.choices[selectedChoice].feedbackFa
                    } else {
                        chapter.choices[selectedChoice].feedbackEn
                    },
                )
            }
        }
    }
}

@Composable
private fun TutorialDecisionSlip(
    strings: DowStrings,
    index: Int,
    text: String,
    chosen: Boolean,
    stateField: Color?,
    revealedCorrect: Boolean,
    isCorrect: Boolean,
    onClick: () -> Unit,
) {
    val field = stateField
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxWidth()
            .clickable(interactionSource = source, indication = null, role = Role.RadioButton, onClick = onClick)
            .dowPress(source)
            .semantics(mergeDescendants = true) {
                selected = chosen
                role = Role.RadioButton
                if (chosen) {
                    stateDescription = if (isCorrect) {
                        strings.t("Correct", "درست")
                    } else {
                        strings.t("Not quite", "نه دقیقاً")
                    }
                }
            },
    ) {
        DowPaper(
            modifier = Modifier.fillMaxWidth(),
            stock = DowPaperStock.INDEX,
            selected = chosen,
            elevation = if (chosen) 7.dp else 3.dp,
            handlingSeed = text.hashCode(),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                chosen && isCorrect -> DowTokens.Moss
                                chosen -> DowTokens.Oxblood
                                else -> DowTokens.Ink.copy(alpha = 0.12f)
                            },
                        )
                        .border(1.dp, DowTokens.Ink.copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (chosen) {
                        if (isCorrect) {
                            TutorialCheckIcon(DowTokens.Bone, 14.dp)
                        } else {
                            TutorialCrossIcon(DowTokens.Bone, 12.dp)
                        }
                    } else {
                        Text(
                            strings.number(index + 1),
                            color = DowTokens.InkMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = DowType.Instrument.fontFamily,
                        )
                    }
                }
                Text(
                    text,
                    color = DowTokens.Ink,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1f),
                )
                if (revealedCorrect && !chosen && isCorrect) {
                    Text(
                        strings.t("THIS ONE", "همین"),
                        color = DowTokens.MossInk,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                    )
                }
            }
        }
        if (field != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .border(1.5.dp, field, RoundedCornerShape(DowTokens.CardRadius)),
            )
        }
    }
}

@Composable
private fun TutorialFeedback(strings: DowStrings, correct: Boolean, text: String) {
    val field = if (correct) DowTokens.MossInk else DowTokens.Oxblood
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(field.copy(alpha = 0.08f))
            .border(1.dp, field.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
            .padding(10.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (correct) {
            TutorialCheckIcon(field, 15.dp)
        } else {
            TutorialCrossIcon(field, 13.dp)
        }
        Text(
            text,
            color = field,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

// ---------------------------------------------------------------------------
// Footer
// ---------------------------------------------------------------------------

@Composable
private fun TutorialFooter(
    strings: DowStrings,
    chapterIndex: Int,
    chapterCount: Int,
    lastChapter: Boolean,
    answered: Boolean,
    onPrevious: (() -> Unit)?,
    onNext: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(DowTokens.TableWood, DowTokens.TableEdge)))
            .border(1.dp, DowTokens.Brass.copy(alpha = 0.25f)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    strings.t(
                        "CHAPTER ${strings.number(chapterIndex + 1)} / ${strings.number(chapterCount)}",
                        "فصل ${strings.number(chapterIndex + 1)} / ${strings.number(chapterCount)}",
                    ),
                    color = DowTokens.ParchmentLight,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = DowType.Instrument.fontFamily,
                    maxLines = 2,
                )
                TutorialChapterRail(
                    strings = strings,
                    chapterIndex = chapterIndex,
                    chapterCount = chapterCount,
                )
                if (!answered) {
                    Text(
                        strings.t("Choose a slip to continue", "برای ادامه یک برگه انتخاب کن"),
                        color = DowTokens.Hazard,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (onPrevious != null) {
                TutorialSecondaryButton(
                    label = strings.t("Previous", "قبلی"),
                    onClick = onPrevious,
                )
            }
            TutorialPrimaryButton(
                label = if (lastChapter) strings.finish else strings.next,
                enabled = answered,
                onClick = onNext,
                finish = lastChapter,
                disabledReason = strings.t("Choose a slip first.", "اول یک برگه انتخاب کن."),
                isRtl = strings.isPersian,
            )
        }
    }
}

@Composable
private fun TutorialChapterRail(strings: DowStrings, chapterIndex: Int, chapterCount: Int) {
    Row(
        Modifier.padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(chapterCount) { index ->
            Box(
                Modifier
                    .width(18.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        when {
                            index < chapterIndex -> DowTokens.Moss
                            index == chapterIndex -> DowTokens.Crimson
                            else -> DowTokens.Parchment.copy(alpha = 0.18f)
                        },
                    ),
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            strings.number(chapterIndex + 1),
            color = DowTokens.Brass,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            fontFamily = DowType.Instrument.fontFamily,
        )
    }
}

// ---------------------------------------------------------------------------
// Buttons, stamps, glyphs
// ---------------------------------------------------------------------------

@Composable
private fun TutorialPrimaryButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    finish: Boolean,
    disabledReason: String?,
    isRtl: Boolean,
) {
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier
            .heightIn(min = 56.dp)
            .widthIn(min = 128.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(
                if (enabled) {
                    Brush.verticalGradient(listOf(DowTokens.Oxblood, DowTokens.Blood))
                } else {
                    Brush.verticalGradient(
                        listOf(DowTokens.InkSoft.copy(alpha = 0.55f), DowTokens.Ink.copy(alpha = 0.8f)),
                    )
                },
            )
            .border(
                1.dp,
                if (enabled) DowTokens.Brass.copy(alpha = 0.8f) else DowTokens.Parchment.copy(alpha = 0.2f),
                RoundedCornerShape(4.dp),
            )
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .dowPress(source)
            .padding(horizontal = 14.dp)
            .semantics {
                role = Role.Button
                stateDescription = if (enabled) label else (disabledReason ?: label)
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            if (finish) {
                TutorialCheckIcon(if (enabled) DowTokens.Bone else DowTokens.Parchment.copy(alpha = 0.5f), 14.dp)
            } else {
                TutorialChevron(
                    if (enabled) DowTokens.Bone else DowTokens.Parchment.copy(alpha = 0.5f),
                    12.dp,
                    rtl = isRtl,
                )
            }
            Text(
                label,
                color = if (enabled) DowTokens.Bone else DowTokens.Parchment.copy(alpha = 0.6f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun TutorialSecondaryButton(label: String, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 72.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(DowTokens.Ink.copy(alpha = 0.45f))
            .border(1.dp, DowTokens.Parchment.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .dowPress(source)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = DowTokens.ParchmentLight,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun InstrumentButton(
    label: String,
    onClick: () -> Unit,
    trailing: @Composable BoxScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(DowTokens.Parchment.copy(alpha = 0.10f))
            .border(1.dp, DowTokens.Brass.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .dowPress(source)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Text(
            label,
            color = DowTokens.ParchmentLight,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
        Box(Modifier.size(14.dp), contentAlignment = Alignment.Center, content = trailing)
    }
}

@Composable
private fun InstrumentStamp(text: String, ink: Color) {
    Text(
        text,
        color = ink,
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
        modifier = Modifier
            .border(1.dp, ink.copy(alpha = 0.45f), RoundedCornerShape(2.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        maxLines = 1,
    )
}

@Composable
private fun TutorialStamp(strings: DowStrings, text: String, ink: Color) {
    Box(
        Modifier
            .border(1.dp, ink.copy(alpha = 0.65f), RoundedCornerShape(2.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
    ) {
        Text(
            text,
            color = ink,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = if (strings.isPersian) 0.sp else 1.0.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun TutorialInkStamp(message: String) {
    Row(
        Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(DowTokens.Ink.copy(alpha = 0.95f))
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

@Composable
private fun TutorialChromeButton(
    description: String,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(DowTokens.Table.copy(alpha = 0.5f))
            .border(1.dp, DowTokens.Parchment.copy(alpha = 0.24f), CircleShape)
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
private fun TutorialBackArrow(rtl: Boolean, color: Color) {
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
private fun TutorialChevron(color: Color, size: androidx.compose.ui.unit.Dp, rtl: Boolean = false) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val startX = if (rtl) w * 0.66f else w * 0.34f
        val tipX = if (rtl) w * 0.32f else w * 0.68f
        drawLine(color, Offset(startX, h * 0.26f), Offset(tipX, h * 0.5f), 1.8f, StrokeCap.Round)
        drawLine(color, Offset(tipX, h * 0.5f), Offset(startX, h * 0.74f), 1.8f, StrokeCap.Round)
    }
}

@Composable
private fun TutorialCheckIcon(color: Color, size: androidx.compose.ui.unit.Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawLine(color, Offset(w * 0.12f, h * 0.55f), Offset(w * 0.42f, h * 0.84f), 1.9f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.42f, h * 0.84f), Offset(w * 0.9f, h * 0.18f), 1.9f, StrokeCap.Round)
    }
}

@Composable
private fun TutorialCrossIcon(color: Color, size: androidx.compose.ui.unit.Dp) {
    Canvas(Modifier.size(size)) {
        drawLine(color, Offset(0f, 0f), Offset(this.size.width, this.size.height), 1.9f, StrokeCap.Round)
        drawLine(color, Offset(this.size.width, 0f), Offset(0f, this.size.height), 1.9f, StrokeCap.Round)
    }
}

@Composable
private fun TutorialMotionGlyph(reduced: Boolean, color: Color) {
    Canvas(Modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        repeat(3) { index ->
            val inset = w * (0.16f + index * 0.14f)
            drawArc(
                color,
                startAngle = 300f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(inset, h * 0.28f + index * h * 0.06f),
                size = Size(w * 0.34f, h * 0.22f),
                style = Stroke(1.6f, cap = StrokeCap.Round),
            )
        }
        if (reduced) {
            drawLine(color, Offset(w * 0.18f, h * 0.2f), Offset(w * 0.82f, h * 0.8f), 1.8f, StrokeCap.Round)
            drawLine(color, Offset(w * 0.82f, h * 0.2f), Offset(w * 0.18f, h * 0.8f), 1.8f, StrokeCap.Round)
        }
    }
}

// The footer's disabled state is explained by the ink stamp on tap and repeated in the button's
// state description, so no helper string is needed here.

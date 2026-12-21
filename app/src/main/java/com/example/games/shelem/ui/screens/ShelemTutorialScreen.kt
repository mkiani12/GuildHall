package com.example.games.shelem.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.ShelemPalette
import com.example.core.ui.GuildLobbyScaffold
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemCardKind
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.core.cards.ShelemPlayingCard
import com.example.games.shelem.ui.theme.ShelemCosmetics

private data class ShelemTutorialChapter(
    val titleEn: String,
    val titleFa: String,
    val summaryEn: String,
    val summaryFa: String,
    val bulletsEn: List<String>,
    val bulletsFa: List<String>,
    val icon: ImageVector,
    val showcaseCards: List<ShelemCard>,
)

/**
 * Interactive 5-chapter bilingual Shelem tutorial covering 3P/4P/5P deck rules,
 * bidding auction, widow burial & 5P partner calls, Jokers & Barcode hierarchy,
 * and trick scoring + Shelem / Super Shelem + Double-Negative strategy.
 */
@Composable
fun ShelemTutorialScreen(
    onBack: () -> Unit,
    onStartPracticeMatch: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { ShelemStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    var stepIndex by remember { mutableIntStateOf(0) }

    val chapters = remember {
        listOf(
            ShelemTutorialChapter(
                titleEn = "1. The Table & Point Cards (3–5P)",
                titleFa = "۱. میز بازی و کارت‌های امتیازی (۳ تا ۵ نفر)",
                summaryEn = "Shelem adapts seamlessly to 3, 4, or 5 seats with exact Iranian parlor math.",
                summaryFa = "شلم به‌طور دقیق با قوانین اصیل برای ۳، ۴ یا ۵ بازیکن تنظیم می‌شود.",
                bulletsEn = listOf(
                    "4 Players (2v2): Classic 52-card deck (12 each + 4-card widow) = 165 pts, or +2 Jokers = 200 pts.",
                    "3 Players (1v2): with Jokers, 16 cards each + a 6-card widow = 220 pts; classic deals 15 + 7 = 180 pts. Declarer plays solo vs 2 defenders with individual scores.",
                    "5 Players (2v3 or 1v4): 10 cards each + 5-card widow with Black Joker, Red Joker & Barcode (25 pts) = 215 pts.",
                    "Card Points: Ace = 10, Ten = 10, Five = 5, plus +5 bonus for every trick won.",
                ),
                bulletsFa = listOf(
                    "۴ نفره (۲ به ۲): دسته ۵۲ کارتی (۱۲ کارت + ۴ کارت زمین) = ۱۶۵ امتیاز یا با جوکر = ۲۰۰ امتیاز.",
                    "۳ نفره (۱ به ۲): با جوکر ۱۶ کارت به هر نفر + ۶ کارت زمین = ۲۲۰ امتیاز؛ کلاسیک ۱۵ + ۷ = ۱۸۰ امتیاز. حاکم مقابل ۲ مدافع با امتیاز فردی.",
                    "۵ نفره (۲ به ۳ یا تکی): ۱۰ کارت + ۵ کارت زمین با دو جوکر و بارکد (۲۵ امتیاز) = ۲۱۵ امتیاز.",
                    "امتیاز کارت‌ها: آس ۱۰، ده ۱۰، پنج ۵ و هر دست برده شده ۵ امتیاز اضافه دارد.",
                ),
                icon = Icons.Default.Groups,
                showcaseCards = listOf(
                    ShelemCard(id = "tut_as", kind = ShelemCardKind.STANDARD, suit = ShelemSuit.SPADES, rank = ShelemRank.ACE),
                    ShelemCard(id = "tut_10h", kind = ShelemCardKind.STANDARD, suit = ShelemSuit.HEARTS, rank = ShelemRank.TEN),
                    ShelemCard(id = "tut_5d", kind = ShelemCardKind.STANDARD, suit = ShelemSuit.DIAMONDS, rank = ShelemRank.FIVE),
                ),
            ),
            ShelemTutorialChapter(
                titleEn = "2. The Bidding Auction & Super Shelem",
                titleFa = "۲. حراج خواندن و سوپر شلم",
                summaryEn = "Bid in steps of 5 from 100 up to the full table total to become Declarer (Hakem).",
                summaryFa = "از ۱۰۰ با گام‌های ۵تایی پیشنهاد دهید تا حاکم دست شوید و زمین را بردارید.",
                bulletsEn = listOf(
                    "Use -5 and +5 in the floating dock to dial your exact bid, then confirm.",
                    "Passing locks you out for the rest of the hand's auction.",
                    "Winning every trick on a normal bid is a Shelem: you score 2× your bid (e.g. 120 → 240).",
                    "The Super Shelem button bids the full table total (165 / 180 / 200 / 215 / 220, by table): all tricks pays 3× the max score, losing even one trick loses the max score, and falling below half (3P < 110, 4P < 100, 5P < 110) doubles that loss.",
                ),
                bulletsFa = listOf(
                    "با دکمه‌های -۵ و +۵ در پنل شناور مبلغ تعهد را تنظیم و تأیید کنید.",
                    "با پاس دادن تا پایان این حراج از رقابت خارج می‌شوید.",
                    "بردن همه دست‌ها با تعهد عادی «شلم» است: ۲ برابر تعهد امتیاز می‌گیرید (مثلاً ۱۲۰ → ۲۴۰).",
                    "دکمه سوپر شلم کل امتیاز میز را تعهد می‌دهد (۱۶۵ / ۱۸۰ / ۲۰۰ / ۲۱۵ / ۲۲۰ بسته به میز): بردن همه دست‌ها ۳× بیشترین امتیاز، از دست دادن حتی یک دست منفی بیشترین امتیاز، و رسیدن نکردن به نصف امتیاز (۳نفره کمتر از ۱۱۰، ۴نفره کمتر از ۱۰۰، ۵نفره کمتر از ۱۱۰) این جریمه را دو برابر می‌کند.",
                ),
                icon = Icons.Default.Gavel,
                showcaseCards = listOf(
                    ShelemCard(id = "tut_kh", kind = ShelemCardKind.STANDARD, suit = ShelemSuit.HEARTS, rank = ShelemRank.KING),
                    ShelemCard(id = "tut_qh", kind = ShelemCardKind.STANDARD, suit = ShelemSuit.HEARTS, rank = ShelemRank.QUEEN),
                    ShelemCard(id = "tut_jh", kind = ShelemCardKind.STANDARD, suit = ShelemSuit.HEARTS, rank = ShelemRank.JACK),
                ),
            ),
            ShelemTutorialChapter(
                titleEn = "3. Widow Burial & 5-Player Partner Call",
                titleFa = "۳. زمین (دفن کارت) و انتخاب شریک ۵نفره",
                summaryEn = "The Declarer absorbs the center widow and buries unwanted cards face-down.",
                summaryFa = "حاکم کارت‌های وسط را برمی‌دارد و به همان تعداد کارت را به صورت مخفی دفن می‌کند.",
                bulletsEn = listOf(
                    "In 5-Player mode, first invite any opponent to be your Partner (2v3) — they can Accept or Decline — or tap Go Solo (1v4).",
                    "Next, tap cards in your fanned hand to bury them face-down into the widow (their points still count for your side).",
                    "Your first led suit card becomes Hokm automatically. Only the 5-Player Solo table announces Hokm upfront.",
                ),
                bulletsFa = listOf(
                    "در ۵نفره ابتدا یک بازیکن را به شراکت دعوت کنید (۲ به ۳) یا گزینه «تکی» (۱ به ۴) را بزنید.",
                    "سپس روی کارت‌های دست خود بزنید تا آن‌ها را در زمین دفن کنید (امتیاز کارت‌های زمین برای حاکم ثبت می‌شود).",
                    "اولین کارت خال شما به‌طور خودکار حکم می‌شود. فقط میز تک‌نفره ۵نفره حکم را از پیش اعلام می‌کند.",
                ),
                icon = Icons.Default.Style,
                showcaseCards = listOf(
                    ShelemCard(id = "tut_ac", kind = ShelemCardKind.STANDARD, suit = ShelemSuit.CLUBS, rank = ShelemRank.ACE),
                    ShelemCard(id = "tut_ad", kind = ShelemCardKind.STANDARD, suit = ShelemSuit.DIAMONDS, rank = ShelemRank.ACE),
                ),
            ),
            ShelemTutorialChapter(
                titleEn = "4. Jokers & The 5-Player Barcode",
                titleFa = "۴. جوکرها و کارت بارکد (۵نفره)",
                summaryEn = "Special high-trump cards tower over every suit and carry massive points.",
                summaryFa = "کارت‌های ویژه حکمِ مطلق هستند و بالاتر از آس حکم قرار می‌گیرند.",
                bulletsEn = listOf(
                    "Black Joker (15 pts): Beats Ace of Trumps.",
                    "Red Joker (20 pts): Beats the Black Joker.",
                    "Barcode (25 pts, 5-Player): The supreme card on the table — beats even the Red Joker!",
                    "Jokers and Barcode have no suit: they never count as following the led suit. Play them only when you are void (or on a special-led trick).",
                ),
                bulletsFa = listOf(
                    "جوکر سیاه (۱۵ امتیاز): آس حکم را می‌زند.",
                    "جوکر قرمز (۲۰ امتیاز): جوکر سیاه را می‌زند.",
                    "بارکد (۲۵ امتیاز در ۵نفره): قدرتمندترین کارت میز — حتی جوکر قرمز را می‌زند!",
                    "جوکر و بارکد خال ندارند و هرگز دنبال کردن خال حساب نمی‌شوند. آن‌ها را فقط وقتی خالی هستید (یا دست با کارت ویژه شروع شده) بازی کنید.",
                ),
                icon = Icons.Default.Star,
                showcaseCards = listOf(
                    ShelemCard(id = "tut_jb", kind = ShelemCardKind.JOKER_BLACK),
                    ShelemCard(id = "tut_jr", kind = ShelemCardKind.JOKER_RED),
                    ShelemCard(id = "tut_bc", kind = ShelemCardKind.BARCODE),
                ),
            ),
            ShelemTutorialChapter(
                titleEn = "5. Trick Play, Controls & Double-Negative",
                titleFa = "۵. بازی کارت، کنترل‌ها و منفی دوبرابر",
                summaryEn = "Tap once to raise a card, then tap again or swipe upward onto the velvet felt.",
                summaryFa = "یک بار روی کارت بزنید تا بالا بیاید، سپس دوباره بزنید یا به بالا بکشید تا بازی شود.",
                bulletsEn = listOf(
                    "You must follow the led suit if you hold it; Jokers and Barcode do not count. If void, ruff with Trump, play a special, or slough.",
                    "Make your bid to keep every point you captured; win every trick for a Shelem (2× bid); fail and lose your bid amount.",
                    "Double-Negative Danger: If Defenders capture over half the table points, the Declaring side suffers -2x their bid! (Normal contracts: 3P applies at bids 110+; 5P Solo is exempt. Super Shelem doubles on every table, including 5P Solo.)",
                ),
                bulletsFa = listOf(
                    "در صورت داشتن خال زمینه باید همان خال را بازی کنید؛ جوکر و بارکد دنبال کردن خال حساب نمی‌شوند. اگر خالی هستید می‌توانید برش بزنید، کارت ویژه بازی کنید یا رد کنید.",
                    "اگر به تعهد خود برسید تمام امتیازات گرفته‌شده ثبت می‌شود؛ بردن همه دست‌ها شلم (۲× تعهد) است؛ در غیر این صورت منفی تعهد می‌خورید.",
                    "هشدار منفی دوبرابر: اگر مدافعان بیش از نصف امتیاز میز را بگیرند، حاکم منفی دوبرابر تعهد می‌خورد! (در تعهد عادی: سه‌نفره از تعهد ۱۱۰ به بالا، تکی ۵نفره معاف. سوپر شلم در همه میزها از جمله تکی ۵نفره دوبرابر می‌شود.)",
                ),
                icon = Icons.Default.EmojiEvents,
                showcaseCards = listOf(
                    ShelemCard(id = "tut_as2", kind = ShelemCardKind.STANDARD, suit = ShelemSuit.SPADES, rank = ShelemRank.ACE),
                    ShelemCard(id = "tut_10s", kind = ShelemCardKind.STANDARD, suit = ShelemSuit.SPADES, rank = ShelemRank.TEN),
                    ShelemCard(id = "tut_5s", kind = ShelemCardKind.STANDARD, suit = ShelemSuit.SPADES, rank = ShelemRank.FIVE),
                ),
            ),
        )
    }

    val chapter = chapters[stepIndex]
    val isLast = stepIndex == chapters.lastIndex

    BackHandler {
        if (stepIndex > 0) {
            stepIndex -= 1
        } else {
            onBack()
        }
    }

    GuildLobbyScaffold(
        title = if (strings.isPersian) "آموزش تعاملی شلم" else "Interactive Shelem Guide",
        subtitle = if (strings.isPersian) {
            "بخش ${strings.digits(stepIndex + 1)} از ${strings.digits(chapters.size)}"
        } else {
            "Chapter ${stepIndex + 1} of ${chapters.size}"
        },
        leadingIcon = Icons.Default.Style,
        onBack = onBack,
        backTestTag = "shelem_tutorial_back_btn",
        rootTestTag = "shelem_tutorial_screen",
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            haptics.cardTap()
                            if (stepIndex > 0) stepIndex -= 1 else onBack()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("shelem_tutorial_prev_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (stepIndex == 0) {
                                if (strings.isPersian) "بازگشت" else "Back"
                            } else {
                                if (strings.isPersian) "قبلی" else "Previous"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Button(
                        onClick = {
                            haptics.cardTap()
                            if (isLast) onStartPracticeMatch() else stepIndex += 1
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLast) ImperialJade else BurnishedGold,
                            contentColor = if (isLast) IvoryCardSurface else ShelemPalette.EmeraldFeltShadow,
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("shelem_tutorial_next_btn"),
                    ) {
                        Text(
                            text = if (isLast) {
                                if (strings.isPersian) "شروع میز تمرینی" else "Play First Hand"
                            } else {
                                if (strings.isPersian) "بعدی" else "Next"
                            },
                            fontWeight = FontWeight.Black,
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = if (isLast) Icons.Default.PlayArrow else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
        // Progress dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            chapters.indices.forEach { idx ->
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (idx == stepIndex) 28.dp else 10.dp)
                        .clip(CircleShape)
                        .background(
                            if (idx <= stepIndex) BurnishedGoldBright else MaterialTheme.colorScheme.outlineVariant,
                        ),
                )
            }
        }

        // Visual Persian Felt Card Showcase Banner
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ShelemPalette.EmeraldFeltDeep,
            border = BorderStroke(1.4.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("shelem_tutorial_showcase"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    chapter.showcaseCards.forEach { card ->
                        ShelemPlayingCard(
                            card = card,
                            deckSkin = ShelemCosmetics.defaultDeckSkin,
                            isPersian = strings.isPersian,
                            width = 72.dp,
                            height = 104.dp,
                            isTrump = card.suit == ShelemSuit.SPADES,
                        )
                    }
                }
                Text(
                    text = if (strings.isPersian) chapter.summaryFa else chapter.summaryEn,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = IvoryCardSurface.copy(alpha = 0.92f),
                )
            }
        }

        // Chapter Title + Key Rules Breakdown
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(BurnishedGold.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = chapter.icon,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = if (strings.isPersian) chapter.titleFa else chapter.titleEn,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                val bullets = if (strings.isPersian) chapter.bulletsFa else chapter.bulletsEn
                bullets.forEach { bullet ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(BurnishedGold),
                        )
                        Text(
                            text = bullet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        }
    }
}

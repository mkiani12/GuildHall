package com.example.games.deadofwinter.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.AsyncDrawableImage
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.PressableTabletopCard
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowEntranceSocketRow
import com.example.games.deadofwinter.ui.components.DowPhysicalActionDie

private data class DowLessonStep(
    val titleEn: String,
    val titleFa: String,
    val bodyEn: String,
    val bodyFa: String,
    val tipEn: String,
    val tipFa: String,
    val artRes: Int,
)

/**
 * Interactive 5-Step Survival Academy inside GuildHall's unified Light/Dark theme.
 */
@Composable
fun DowTutorialScreen(
    strings: DowStrings,
    onFinishTutorial: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val haptics = rememberBoardHaptics()
    var stepIndex by remember { mutableIntStateOf(0) }
    var practicedDie by remember { mutableStateOf(false) }

    val lessons = remember {
        listOf(
            DowLessonStep(
                titleEn = "1. The Colony & 6 Outer Locations",
                titleFa = "۱. کلنی و ۶ مکان بیرونی",
                bodyEn = "Survivors shelter inside the fortified Colony with 6 numbered entrances, Food Supply, Waste Pile, and Morale Track (10 → 0). Travel out to the Police Station, Grocery Store, Hospital, School, Library, and Gas Station to scavenge life-saving supplies.",
                bodyFa = "بازمانده‌ها در کلنی مستحکم با ۶ ورودی شماره‌دار، انبار غذا، توده زباله و ریل روحیه (۱۰ تا ۰) پناه می‌گیرند. برای یافتن تدارکات حیاتی به کلانتری، فروشگاه، بیمارستان، مدرسه، کتابخانه و پمپ بنزین سفر کنید.",
                tipEn = "If Morale ever hits 0, the Colony collapses and only a Betrayer can win.",
                tipFa = "اگر روحیه به صفر برسد، کلنی فرو می‌پاشد و تنها خیانتکار ممکن است پیروز شود.",
                artRes = R.drawable.img_dow_colony_board,
            ),
            DowLessonStep(
                titleEn = "2. Action Dice & Survivor Thresholds",
                titleFa = "۲. تاس‌های اقدام و آستانه‌های بازمانده",
                bodyEn = "At the start of each round, roll 1 Action Die plus 1 per survivor you control. To Attack or Search, select a die whose number meets or beats your survivor's printed Attack (X+) or Search (Y+) rating. Any die can Barricade, Clean Waste, or Attract zombies.",
                bodyFa = "در آغاز هر دور، ۱ تاس اقدام به‌اضافه ۱ تاس به ازای هر بازمانده بیندازید. برای حمله یا جست‌وجو، تاسی هم‌ارز یا بزرگ‌تر از عدد حمله یا جست‌وجوی بازمانده انتخاب کنید. با هر تاسی می‌توانید سنگر بسازید یا زباله پاک کنید.",
                tipEn = "Tap the ivory Action Die below to practice selecting a die before spending it.",
                tipFa = "برای تمرین، روی تاس اقدام عاجی زیر ضربه بزنید تا انتخاب شود.",
                artRes = R.drawable.img_dow_loc_police,
            ),
            DowLessonStep(
                titleEn = "3. The 12-Sided Exposure Die & Noise",
                titleFa = "۳. تاس مواجهه ۱۲وجهی و سر و صدا",
                bodyEn = "Moving without Fuel or attacking zombies forces a 12-sided Exposure Die roll: 6 Blank (Safe), 3 Wound, 2 Frostbite (adds a wound every turn), and 1 Deadly Bite (instant death and bite-spread threat!). Searching deeper adds Noise tokens that lure zombies during the Colony Phase.",
                bodyFa = "حرکت بدون سوخت یا حمله به زامبی، تاس مواجهه ۱۲وجهی را فعال می‌کند: ۶ خالی (سالم)، ۳ زخم، ۲ سرمازدگی و ۱ گازگرفتگی مرگبار! جست‌وجوی بیشتر نشانه سر و صدا می‌افزاید که در مرحله کلنی زامبی‌ها را جذب می‌کند.",
                tipEn = "Equip weapons and burn Fuel cards before risky moves to skip the Exposure Die.",
                tipFa = "قبل از حرکت‌های پرخطر، کارت سوخت مصرف کنید تا از تاس مواجهه در امان بمانید.",
                artRes = R.drawable.img_dow_loc_hospital,
            ),
            DowLessonStep(
                titleEn = "4. Anonymous Crises & The 7-Step Colony Phase",
                titleFa = "۴. بحران‌های ناشناس و مرحله ۷گامی کلنی",
                bodyEn = "Every round reveals a Crisis needing specific Item symbols (Food, Fuel, Medicine, Tools). Players add cards face-down so no one knows who helped—or who sabotaged! In the Colony Phase, feed survivors, check Waste (10+ costs Morale), shuffle & reveal the Crisis, add zombies, check the Main Objective, and advance the Round.",
                bodyFa = "در هر دور یک بحران با نمادهای موردنیاز آشکار می‌شود. بازیکنان کارت‌ها را به‌صورت روبه‌پایین و ناشناس می‌گذارند. در مرحله کلنی غذا پرداخت می‌شود، زباله و بحران بررسی شده، زامبی‌ها اضافه می‌شوند و دور پیش می‌رود.",
                tipEn = "Matching Crisis cards score +1; wrong symbols subtract -1—a Betrayer's favorite weapon!",
                tipFa = "کارت‌های منطبق با بحران ۱+ و کارت‌های نامنطبق ۱- امتیاز دارند—سلاح محبوب خیانتکار!",
                artRes = R.drawable.img_dow_loc_grocery,
            ),
            DowLessonStep(
                titleEn = "5. Crossroads, Secret Objectives & Exile",
                titleFa = "۵. چهارراه‌ها، اهداف پنهان و رأی تبعید",
                bodyEn = "Every player holds a Secret Objective—and one player may secretly be a Betrayer! Watch for narrative Crossroads cards triggered by your actions. If you suspect sabotage, call a Vote to Exile—exiled players leave the Colony and draw a new Exiled Objective.",
                bodyFa = "هر بازیکن یک هدف پنهان دارد و ممکن است یکی از آن‌ها خیانتکار باشد! مراقب کارت‌های داستانی چهارراه باشید. اگر به خرابکاری مشکوک شدید، رأی تبعید برگزار کنید.",
                tipEn = "Keep your Secret Objective shielded when passing the device in Pass-and-Play.",
                tipFa = "در حالت نوبتی، پیش از تحویل دستگاه هدف پنهان خود را مخفی نگه دارید.",
                artRes = R.drawable.img_dow_cardback,
            ),
        )
    }

    val lesson = lessons[stepIndex]

    TabletopAtmosphereBackground(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            DowGuildLobbyHeader(
                title = strings.tutorial,
                subtitle = strings.t(
                    "Step ${stepIndex + 1} of ${lessons.size}",
                    "گام ${strings.digit(stepIndex + 1)} از ${strings.digit(lessons.size)}",
                ),
                leadingIcon = Icons.Default.School,
                backTestTag = "dow_tutorial_back_btn",
                onBack = onBack,
            )

            LinearProgressIndicator(
                progress = { (stepIndex + 1f) / lessons.size.toFloat() },
                modifier = Modifier.fillMaxWidth(),
                color = BurnishedGold,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AsyncDrawableImage(
                    resId = lesson.artRes,
                    contentDescription = if (strings.isPersian) lesson.titleFa else lesson.titleEn,
                    contentScale = ContentScale.Crop,
                    targetHeightDp = 200.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(18.dp)),
                )

                PressableTabletopCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) lesson.titleFa else lesson.titleEn,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (strings.isPersian) lesson.bodyFa else lesson.bodyEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        // Interactive tabletop widget inside step 2 & step 1
                        if (stepIndex == 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = strings.t("Entrance 01 Preview:", "پیش‌نمایش ورودی ۰۱:"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                DowEntranceSocketRow(zombies = 2, barricades = 1, capacity = 3)
                            }
                        } else if (stepIndex == 1) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                DowPhysicalActionDie(
                                    value = 5,
                                    selected = practicedDie,
                                    testTagName = "dow_tutorial_practice_die",
                                    onClick = {
                                        haptics.diceRoll()
                                        practicedDie = !practicedDie
                                    },
                                )
                                Text(
                                    text = if (practicedDie) {
                                        strings.t("Die 5 selected — beats Attack 3+ & Search 4+!", "تاس ۵ انتخاب شد — برای حمله ۳+ و جست‌وجوی ۴+ کافی است!")
                                    } else {
                                        strings.t("Tap die to arm it", "برای آماده‌سازی تاس را لمس کنید")
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (practicedDie) ImperialJade else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = DeadOfWinterPalette.MoraleSafeJade)
                                Text(
                                    text = if (strings.isPersian) lesson.tipFa else lesson.tipEn,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.4f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (stepIndex > 0) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                stepIndex -= 1
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("dow_tutorial_prev_btn"),
                        ) {
                            Text(strings.back)
                        }
                    }
                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.cardTap()
                            if (stepIndex < lessons.lastIndex) {
                                stepIndex += 1
                            } else {
                                onFinishTutorial()
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .testTag("dow_tutorial_next_btn"),
                    ) {
                        Text(
                            text = if (stepIndex < lessons.lastIndex) strings.next else strings.finish,
                            color = IvoryCardSurface,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

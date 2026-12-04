package com.example.games.risk.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.games.risk.ui.RiskStringBundle

private data class RiskAcademyStageMeta(
    val shortTitleEn: String,
    val shortTitleFa: String,
    val headingEn: String,
    val headingFa: String,
    val objectiveEn: String,
    val objectiveFa: String,
    val wisdomTitleEn: String,
    val wisdomTitleFa: String,
    val wisdomBodyEn: String,
    val wisdomBodyFa: String,
    val masteredNoteEn: String,
    val masteredNoteFa: String,
)

private val RISK_ACADEMY_STAGES = listOf(
    RiskAcademyStageMeta(
        shortTitleEn = "1. Chokepoints",
        shortTitleFa = "۱. گلوگاه‌ها",
        headingEn = "Hold Continents by Their Borders",
        headingFa = "تسخیر قاره‌ها از طریق گلوگاه‌های مرزی",
        objectiveEn = "Tap the 2 external border territories of South America to lock down its +2 army bonus.",
        objectiveFa = "روی ۲ سرزمین مرزی آمریکای جنوبی بزنید تا پاداش +۲ نیرو در هر نوبت را قفل کنید.",
        wisdomTitleEn = "Commander's Wisdom — Border-to-Bonus Ratio",
        wisdomTitleFa = "حکمت فرمانده — نسبت مرز به پاداش",
        wisdomBodyEn = "Interior territories cannot be attacked from outside. South America (2 borders → +2) and Australia (1 border → +2) are far easier to defend than sprawling Asia (5 borders → +7).",
        wisdomBodyFa = "سرزمین‌های داخلی از بیرون قابل حمله نیستند. آمریکای جنوبی (۲ مرز ← +۲) و استرالیا (۱ مرز ← +۲) بسیار آسان‌تر از آسیا (۵ مرز ← +۷) قابل دفاع هستند.",
        masteredNoteEn = "Drill Mastered: Always stack defenses on gateways, never waste troops on safe interior tiles.",
        masteredNoteFa = "تمرین تکمیل شد: همیشه نیروها را روی گلوگاه‌ها متمرکز کنید، نه سرزمین‌های امن داخلی.",
    ),
    RiskAcademyStageMeta(
        shortTitleEn = "2. Reinforce",
        shortTitleFa = "۲. تقویت نیرو",
        headingEn = "Concentrate Your Spearhead",
        headingFa = "تمرکز نیرو در نوک پیکان حمله",
        objectiveEn = "Deploy your +5 reinforcements so the Assault Spearhead holds at least 5 armies to punch through.",
        objectiveFa = "۵ نیروی تقویتی را طوری مستقر کنید که خط مقدم حمله حداقل ۵ نیرو برای شکستن دفاع دشمن داشته باشد.",
        wisdomTitleEn = "Commander's Wisdom — Concentration of Force",
        wisdomTitleFa = "حکمت فرمانده — اصل تمرکز قوا",
        wisdomBodyEn = "Each turn you gain max(3, territories ÷ 3) + continent bonuses. Spreading reinforcements thin across 3 tiles lets enemies counterattack; concentrating into one spearhead preserves 3-die attack odds.",
        wisdomBodyFa = "در هر نوبت حداقل ۳ نیرو (یا یک‌سوم سرزمین‌ها) به‌علاوه پاداش قاره‌ها می‌گیرید. پخش کردن نیروها حمله را متوقف می‌کند؛ تمرکز نیرو برتری ۳ تاس را حفظ می‌کند.",
        masteredNoteEn = "Drill Mastered: Build one decisive hammer rather than three weak garrisons.",
        masteredNoteFa = "تمرین تکمیل شد: یک ضربه قاطع بسازید به‌جای سه پادگان ضعیف.",
    ),
    RiskAcademyStageMeta(
        shortTitleEn = "3. Dice Combat",
        shortTitleFa = "۳. نبرد تاس",
        headingEn = "3v2 Dice Math & Auto-Blitz",
        headingFa = "ریاضی نبرد ۳ در برابر ۲ و حمله سریع",
        objectiveEn = "Select attack dice and roll (or tap Auto-Blitz) until you capture the enemy outpost.",
        objectiveFa = "تعداد تاس حمله را انتخاب کنید و تاس بریزید (یا Auto-Blitz بزنید) تا پایگاه دشمن را فتح کنید.",
        wisdomTitleEn = "Commander's Wisdom — Respect the Tie Rule",
        wisdomTitleFa = "حکمت فرمانده — احترام به قانون تساوی",
        wisdomBodyEn = "Highest dice pair off and ties ALWAYS go to the Defender. Rolling 3 dice vs 2 gives the attacker ~54% odds per pair, whereas 1 die vs 2 drops to ~25% — halt attacks before dipping under 4 armies.",
        wisdomBodyFa = "بالاترین تاس‌ها مقایسه می‌شوند و در تساوی همیشه مدافع برنده است. ۳ تاس در برابر ۲ حدود ۵۴٪ شانس برد دارد اما ۱ تاس در برابر ۲ فقط ۲۵٪ — پیش از کاهش نیرو زیر ۴، حمله را متوقف کنید.",
        masteredNoteEn = "Drill Mastered: Always attack with 3 dice while you can, and never chase low-odds 1-die rolls.",
        masteredNoteFa = "تمرین تکمیل شد: تا زمانی که ممکن است با ۳ تاس حمله کنید و از ریسک تک‌تاس پرهیز کنید.",
    ),
    RiskAcademyStageMeta(
        shortTitleEn = "4. War Cards",
        shortTitleFa = "۴. کارت‌های جنگی",
        headingEn = "Escalating Sets & +2 Territory Match",
        headingFa = "ست‌های افزایشی و پاداش +۲ سرزمین خودی",
        objectiveEn = "Select 3 matching or all-different cards (Wild matches any) and tap Trade Set.",
        objectiveFa = "۳ کارت هم‌شکل یا سه نوع مختلف (جوکر با همه جور است) انتخاب کنید و دکمه مبادله را بزنید.",
        wisdomTitleEn = "Commander's Wisdom — Card Tempo & 5-Card Cap",
        wisdomTitleFa = "حکمت فرمانده — زمان‌بندی کارت و سقف ۵ کارت",
        wisdomBodyEn = "Conquering even 1 easy territory each turn earns 1 War Card. Sets escalate 4 → 6 → 8 → 10 → 12 → 15 (+5), and matching a territory you own drops +2 extra armies right onto it. Reaching 5 cards forces an immediate trade!",
        wisdomBodyFa = "فتح حتی ۱ سرزمین آسان در هر نوبت ۱ کارت جنگی می‌دهد. پاداش ست‌ها ۴ ← ۶ ← ۸ ← ۱۰ ← ۱۲ ← ۱۵ (+۵) افزایش می‌یابد و تطابق با سرزمین خودی +۲ نیروی اضافی می‌دهد. با ۵ کارت، مبادله اجباری است!",
        masteredNoteEn = "Drill Mastered: Secure 1 conquest per turn for steady cards, and trade on a swing turn — not because the 5-card limit forced you.",
        masteredNoteFa = "تمرین تکمیل شد: هر نوبت حداقل ۱ فتح مطمئن برای کارت انجام دهید و در لحظه سرنوشت‌ساز مبادله کنید.",
    ),
    RiskAcademyStageMeta(
        shortTitleEn = "5. Fortify",
        shortTitleFa = "۵. تجدید آرایش",
        headingEn = "Contiguous Fortify & Victory Doctrine",
        headingFa = "تجدید آرایش پیوسته و دکترین پیروزی",
        objectiveEn = "Redeploy troops from Rear Base straight through your connected empire to the Threatened Frontline.",
        objectiveFa = "نیروها را از پایگاه عقب در طول زنجیره متصل سرزمین‌های خودی به خط مقدم تهدیدشده منتقل کنید.",
        wisdomTitleEn = "Commander's Wisdom — Zero Wasted Rear Guards",
        wisdomTitleFa = "حکمت فرمانده — هیچ نیروی بی‌استفاده‌ای در عقب نگذارید",
        wisdomBodyEn = "Every territory must keep at least 1 garrison army, but you get 1 free Fortify move across ANY connected chain of friendly tiles at turn end. Pull idle rear troops forward to seal borders before passing the turn.",
        wisdomBodyFa = "هر سرزمین باید حداقل ۱ نیروی نگهبان داشته باشد، اما پایان نوبت ۱ انتقال آزاد در طول هر زنجیره متصل خودی دارید. نیروهای بیکار عقب را پیش از پایان نوبت به مرز بیاورید.",
        masteredNoteEn = "Academy Graduated: You are ready to command the globe in World Domination, Secret Missions, or Revised Command Room!",
        masteredNoteFa = "فارغ‌التحصیل آکادمی: آماده فرماندهی در سلطه جهانی، مأموریت‌های مخفی یا اتاق فرمان هستید!",
    ),
)

/**
 * 5-Stage Playable Risk Tactical Field Academy.
 * Interactive hands-on drills covering Chokepoints, Spearhead Reinforcements,
 * 3v2 Dice Combat & Auto-Blitz, Escalating War Cards, and Contiguous Fortify + Victory Modes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiskInteractiveTutorialScreen(
    onFinishTutorial: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { RiskStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    val isPersian = strings.isPersian

    var currentStage by remember { mutableIntStateOf(0) }
    var completedStages by remember { mutableStateOf(emptySet<Int>()) }
    var drillResetNonce by remember { mutableIntStateOf(0) }

    BackHandler(onBack = onBack)

    val stageMeta = RISK_ACADEMY_STAGES[currentStage]
    val isStageMastered = currentStage in completedStages
    val onMarkStageMastered: () -> Unit = {
        if (currentStage !in completedStages) {
            completedStages = completedStages + currentStage
            haptics.milestoneConfirm()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isPersian) "آکادمی تاکتیکی ریسک" else "Risk Tactical Academy",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (isPersian) {
                                "${strings.digits(completedStages.size)} از ${strings.digits(RISK_ACADEMY_STAGES.size)} تمرین تکمیل شده"
                            } else {
                                "${completedStages.size} of ${RISK_ACADEMY_STAGES.size} drills mastered"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("risk_tutorial_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = appStrings.backLabel)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            drillResetNonce++
                        },
                        modifier = Modifier.testTag("risk_tutorial_reset_drill_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = if (isPersian) "بازنشانی تمرین" else "Reset Drill",
                            tint = BurnishedGold,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { padding ->
        TabletopAtmosphereBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Stage Selector Chip Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RISK_ACADEMY_STAGES.forEachIndexed { index, meta ->
                            val selected = index == currentStage
                            val mastered = index in completedStages
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = when {
                                    selected -> LacquerRed
                                    mastered -> ImperialJade.copy(alpha = 0.16f)
                                    else -> MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = when {
                                        selected -> BurnishedGoldBright
                                        mastered -> ImperialJade.copy(alpha = 0.65f)
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    },
                                ),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        haptics.cardTap()
                                        currentStage = index
                                    }
                                    .testTag("risk_tutorial_stage_chip_$index"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (mastered) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = if (selected) BurnishedGoldBright else ImperialJade,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                    Text(
                                        text = if (isPersian) meta.shortTitleFa else meta.shortTitleEn,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        ),
                                        color = when {
                                            selected -> IvoryCardSurface
                                            mastered -> ImperialJade
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }

                    // Active Drill Mission Card
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = 1.5.dp,
                            color = if (isStageMastered) ImperialJade.copy(alpha = 0.75f) else BurnishedGold.copy(alpha = 0.7f),
                        ),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isStageMastered) ImperialJade.copy(alpha = 0.16f) else LacquerRed.copy(alpha = 0.12f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isStageMastered) ImperialJade.copy(alpha = 0.55f) else LacquerRed.copy(alpha = 0.35f),
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isStageMastered) Icons.Filled.Check else Icons.Filled.Shield,
                                            contentDescription = null,
                                            tint = if (isStageMastered) ImperialJade else LacquerRed,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = if (isStageMastered) {
                                                if (isPersian) "تمرین تکمیل شد" else "DRILL MASTERED"
                                            } else {
                                                if (isPersian) {
                                                    "تمرین عملی ${strings.digits(currentStage + 1)} از ${strings.digits(RISK_ACADEMY_STAGES.size)}"
                                                } else {
                                                    "FIELD DRILL ${currentStage + 1} OF ${RISK_ACADEMY_STAGES.size}"
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (isStageMastered) ImperialJade else LacquerRed,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }

                            Text(
                                text = if (isPersian) stageMeta.headingFa else stageMeta.headingEn,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (isPersian) stageMeta.objectiveFa else stageMeta.objectiveEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            // Interactive Drill Sandbox
                            when (currentStage) {
                                0 -> ChokepointMapDrill(
                                    isPersian = isPersian,
                                    strings = strings,
                                    resetNonce = drillResetNonce,
                                    onMastered = onMarkStageMastered,
                                )
                                1 -> SpearheadReinforceDrill(
                                    isPersian = isPersian,
                                    strings = strings,
                                    resetNonce = drillResetNonce,
                                    onMastered = onMarkStageMastered,
                                )
                                2 -> DiceCombatLabDrill(
                                    isPersian = isPersian,
                                    strings = strings,
                                    resetNonce = drillResetNonce,
                                    onMastered = onMarkStageMastered,
                                )
                                3 -> WarCardsEscalationDrill(
                                    isPersian = isPersian,
                                    strings = strings,
                                    resetNonce = drillResetNonce,
                                    onMastered = onMarkStageMastered,
                                )
                                else -> ContiguousFortifyAndVictoryDrill(
                                    isPersian = isPersian,
                                    strings = strings,
                                    resetNonce = drillResetNonce,
                                    onMastered = onMarkStageMastered,
                                )
                            }
                        }
                    }

                    // Commander's Wisdom Coaching Card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isStageMastered) {
                            ImperialJade.copy(alpha = 0.10f)
                        } else {
                            BurnishedGold.copy(alpha = 0.10f)
                        },
                        border = BorderStroke(
                            1.2.dp,
                            if (isStageMastered) ImperialJade.copy(alpha = 0.50f) else BurnishedGold.copy(alpha = 0.55f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isStageMastered) ImperialJade.copy(alpha = 0.2f) else BurnishedGold.copy(alpha = 0.22f),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isStageMastered) Icons.Filled.AutoAwesome else Icons.Filled.Lightbulb,
                                        contentDescription = null,
                                        tint = if (isStageMastered) ImperialJade else BurnishedGold,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                                Text(
                                    text = if (isPersian) stageMeta.wisdomTitleFa else stageMeta.wisdomTitleEn,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Text(
                                text = if (isPersian) stageMeta.wisdomBodyFa else stageMeta.wisdomBodyEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (isStageMastered) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ImperialJade.copy(alpha = 0.14f),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents,
                                            contentDescription = null,
                                            tint = ImperialJade,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (isPersian) stageMeta.masteredNoteFa else stageMeta.masteredNoteEn,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = ImperialJade,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Navigation Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (currentStage > 0) {
                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    currentStage--
                                },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("risk_tutorial_prev_btn"),
                            ) {
                                Text(
                                    text = strings.tutorialPrev,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        val isLast = currentStage == RISK_ACADEMY_STAGES.lastIndex
                        Button(
                            onClick = {
                                haptics.cardTap()
                                if (!isLast) currentStage++ else onFinishTutorial()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLast || isStageMastered) ImperialJade else LacquerRed,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1.45f)
                                .heightIn(min = 50.dp)
                                .testTag("risk_tutorial_next_btn"),
                        ) {
                            Text(
                                text = when {
                                    isLast -> strings.tutorialFinish
                                    isStageMastered -> if (isPersian) "تمرین بعدی" else "Next Drill"
                                    else -> strings.tutorialNext
                                },
                                fontWeight = FontWeight.ExtraBold,
                                color = IvoryCardSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!isLast) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = IvoryCardSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

package com.example.games.catan.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.CatanPalette
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.GuildLobbyBottomBar
import com.example.core.ui.GuildLobbyScaffold
import com.example.games.catan.ui.CatanStrings

private data class CatanTutorialStep(
    val emblem: String,
    val titleEn: String,
    val titleFa: String,
    val bodyEn: String,
    val bodyFa: String,
    val tipEn: String,
    val tipFa: String,
)

@Composable
fun CatanTutorialScreen(
    onBack: () -> Unit,
    onCompleted: () -> Unit,
) {
    val isPersian = LocalAppStrings.current.isPersian
    val haptics = rememberBoardHaptics()
    BackHandler(onBack = onBack)

    val steps = remember {
        listOf(
            CatanTutorialStep(
                emblem = "🏕️",
                titleEn = "1. Charting Your Starting Outposts",
                titleFa = "۱. بنا کردن دو آبادی آغازین",
                bodyEn = "Catan begins with a snake draft: every settler places 2 Settlements and 2 Roads. Look for corners touching high-probability red numbers (6 & 8) and diverse terrains.",
                bodyFa = "بازی با چیدمان ماری آغاز می‌شود: هر بازیکن ۲ آبادی و ۲ جاده می‌گذارد. به دنبال گوشه‌هایی با اعداد قرمز پرتکرار (۶ و ۸) و تنوع منابع باشید.",
                tipEn = "Your 2nd Settlement immediately grants 1 starting resource from each adjacent terrain hex!",
                tipFa = "آبادی دوم شما بلافاصله ۱ منبع آغازین از هر شش‌ضلعی مجاور هدیه می‌دهد!",
            ),
            CatanTutorialStep(
                emblem = "🎲",
                titleEn = "2. Rolling Dice & Harvesting the Island",
                titleFa = "۲. تاس انداختن و برداشت منابع",
                bodyEn = "On your turn, roll 2d6. Every glowing hex matching the dice total yields 1 resource per adjacent Settlement and 2 per City for all players around it.",
                bodyFa = "در ابتدای نوبت ۲ تاس بیندازید. تمام شش‌ضلعی‌های هم‌شماره برای آبادی‌های مجاور ۱ منبع و برای شهرها ۲ منبع تولید می‌کنند.",
                tipEn = "Pinch to zoom and double-tap the island anytime to inspect probability pips and coastal ports.",
                tipFa = "برای بررسی نقطه‌های شانس و بنادر می‌توانید نقشه را زوم کنید یا با دو بار لمس به مرکز برگردانید.",
            ),
            CatanTutorialStep(
                emblem = "🏰",
                titleEn = "3. Direct Tap-on-Board Construction",
                titleFa = "۳. ساخت‌وساز مستقیم روی نقشه",
                bodyEn = "During your main phase, affordable spots glow in antique gold directly on the island. Tap any glowing edge to build a Road or glowing corner to found a Settlement or upgrade a City.",
                bodyFa = "در فاز اصلی، مکان‌های قابل ساخت به رنگ طلایی روی جزیره می‌درخشند. با لمس مستقیم یال یا گوشه درخشان، جاده، آبادی یا شهر بسازید.",
                tipEn = "Remember the Distance Rule: Settlements must always sit at least 2 road edges apart.",
                tipFa = "قانون فاصله را به یاد داشته باشید: آبادی‌ها باید حداقل ۲ یال از هم فاصله داشته باشند.",
            ),
            CatanTutorialStep(
                emblem = "⚓",
                titleEn = "4. Player Trades & Coastal Harbors",
                titleFa = "۴. تجارت با رقبا و بنادر ساحلی",
                bodyEn = "Slide out the Trade Drawer to negotiate deals with rivals or swap with the Bank (4:1). Building on coastal harbor piers permanently unlocks 3:1 generic or 2:1 specialty port rates!",
                bodyFa = "کشوی معامله را باز کنید تا با رقبا مبادله کنید یا با بانک (۴:۱) معاوضه نمایید. ساخت آبادی کنار اسکله‌های ساحلی نرخ ۳:۱ یا ۲:۱ را فعال می‌کند!",
                tipEn = "Smart Bots evaluate your offers based on what they need for their next build.",
                tipFa = "ربات‌های هوشمند پیشنهادهای شما را بر اساس نیاز ساخت بعدی خود می‌سنجند.",
            ),
            CatanTutorialStep(
                emblem = "🏆",
                titleEn = "5. The Robber, Knights & Victory Points",
                titleFa = "۵. راهزن، کارت‌های پیشرفت و پیروزی",
                bodyEn = "Rolling a 7 forces anyone holding >7 cards to discard half, then moves the Robber to block a hex and steal a card. Claim Longest Road (+2 VP) and Largest Army (+2 VP) to reach the target Victory Points first!",
                bodyFa = "عدد ۷ باعث می‌شود بازیکنان با بیش از ۷ کارت نیمی را بسوزانند و راهزن جابه‌جا شود. با تصاحب طولانی‌ترین جاده (+۲) و بزرگ‌ترین ارتش (+۲) زودتر به امتیاز هدف برسید!",
                tipEn = "You can enable Friendly Robber and customize Target VP (8–14) inside Match Settings.",
                tipFa = "در تنظیمات مسابقه می‌توانید قانون راهزن مهربان و امتیاز هدف (۸ تا ۱۴) را سفارشی کنید.",
            ),
        )
    }

    var index by rememberSaveable { mutableIntStateOf(0) }
    val step = steps[index.coerceIn(0, steps.lastIndex)]
    val isLast = index >= steps.lastIndex

    GuildLobbyScaffold(
        title = CatanStrings.title(isPersian),
        subtitle = if (isPersian) "آموزش تعاملی جزیره · گام ${index + 1} از ${steps.size}" else "Interactive Island Guide · Step ${index + 1} of ${steps.size}",
        leadingIcon = Icons.Default.Explore,
        backTestTag = "catan_tutorial_back_btn",
        onBack = onBack,
        badgeText = "${index + 1}/${steps.size}",
        rootTestTag = "catan_tutorial_screen",
        bottomBar = {
            GuildLobbyBottomBar(
                leftSummary = CatanStrings.subtitle(isPersian),
                rightSummary = "${index + 1}/${steps.size}",
                ctaLabel = if (isLast) {
                    if (isPersian) "پایان آموزش" else "Finish Guide"
                } else {
                    if (isPersian) "مرحله بعد" else "Next Step"
                },
                ctaIcon = if (isLast) Icons.Default.CheckCircle else Icons.Default.PlayArrow,
                ctaTestTag = "catan_tutorial_next_btn",
                onCtaClick = {
                    if (isLast) {
                        haptics.milestoneConfirm()
                        onCompleted()
                    } else {
                        haptics.cardTap()
                        index++
                    }
                },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Step progress dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                steps.indices.forEach { dotIdx ->
                    val active = dotIdx == index
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(if (active) 26.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) CatanPalette.CompassGold
                                else if (dotIdx < index) CatanPalette.PositiveEmerald
                                else CatanPalette.CompassGoldMuted.copy(alpha = 0.35f),
                            ),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.6.dp, CatanPalette.CompassGold.copy(alpha = 0.78f)),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    GildedCornerOrnamentCanvas(
                        color = CatanPalette.CompassGold.copy(alpha = 0.50f),
                        inset = 9.dp,
                        armLength = 12.dp,
                        modifier = Modifier.matchParentSize(),
                    )
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(text = step.emblem, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = if (isPersian) step.titleFa else step.titleEn,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = CatanPalette.CompassGold,
                            )
                        }
                        BrassOrnamentDivider(color = CatanPalette.CompassGold.copy(alpha = 0.45f))
                        Text(
                            text = if (isPersian) step.bodyFa else step.bodyEn,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CatanPalette.RailCardElevated,
                            border = BorderStroke(1.dp, CatanPalette.PositiveEmerald.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (isPersian) step.tipFa else step.tipEn,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = CatanPalette.ParlorParchment,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }

            if (index > 0) {
                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        index--
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Text(if (isPersian) "مرحله قبل" else "Previous Step", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

package com.example.core.missions

import com.example.core.theme.HubPalette
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import kotlinx.coroutines.delay

/**
 * Server-verified 7-Day Escalating UTC Daily Free Coin Vault Card.
 * Reward ladder: Day 1 (25) -> Day 2 (40) -> Day 3 (55) -> Day 4 (75) -> Day 5 (100) -> Day 6 (125) -> Day 7 (150).
 * Strictly gated behind Google Sign-In so unauthenticated users cannot claim or mint coins locally.
 */
@Composable
fun DailyFreeCoinCard(
    status: DailyCoinStreakStatus,
    isSignedIn: Boolean,
    isClaiming: Boolean,
    errorMessage: String?,
    onClaimClick: () -> Unit,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    var utcCountdown by remember { mutableStateOf(DailyCoinSchedule.formatCountdownToNextUtcDay()) }

    LaunchedEffect(Unit) {
        while (true) {
            utcCountdown = DailyCoinSchedule.formatCountdownToNextUtcDay()
            delay(1_000L)
        }
    }

    val cardBrush = Brush.verticalGradient(
        colors = listOf(
            HubPalette.Mahogany_FF281915,
            HubPalette.Mahogany_FF3A1C16,
        )
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(
            width = if (isSignedIn && status.canClaimToday) 1.8.dp else 1.2.dp,
            color = if (isSignedIn && status.canClaimToday) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.65f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_free_coin_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header row: Vault emblem, title, UTC server reset countdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = LacquerRed,
                    border = BorderStroke(1.3.dp, BurnishedGoldBright),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isSignedIn) Icons.Default.CardGiftcard else Icons.Default.Lock,
                            contentDescription = if (strings.isPersian) "سکه رایگان روزانه" else "Daily Free Coins",
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = if (strings.isPersian) "خزانه سکه رایگان روزانه" else "Daily Free Coin Vault",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (strings.isPersian) {
                                "بازنشانی UTC تا ${strings.digits(utcCountdown)}"
                            } else {
                                "UTC Reset in $utcCountdown"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = BurnishedGoldBright,
                        )
                    }
                }

                // Server-verified UTC pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = strings.utcBadgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = IvoryCardSurface,
                        )
                    }
                }
            }

            // 7-Day Escalating Reward Ladder Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                DailyCoinSchedule.REWARDS.forEachIndexed { idx, reward ->
                    val dayNum = idx + 1
                    val isClaimedStep = isSignedIn && (
                        if (status.claimedToday) {
                            dayNum <= status.currentStreakDay
                        } else {
                            dayNum < status.nextClaimStreakDay
                        }
                    )
                    val isTodayStep = isSignedIn && !status.claimedToday && dayNum == status.nextClaimStreakDay
                    val stepBg = when {
                        isClaimedStep -> ImperialJade.copy(alpha = 0.85f)
                        isTodayStep -> BurnishedGoldBright
                        else -> Color.White.copy(alpha = 0.08f)
                    }
                    val stepBorder = when {
                        isTodayStep -> IvoryCardSurface
                        isClaimedStep -> HubPalette.Emerald_FF7AF0C5
                        else -> BurnishedGold.copy(alpha = 0.35f)
                    }
                    val textColor = when {
                        isTodayStep -> MahoganyInk
                        isClaimedStep -> IvoryCardSurface
                        else -> IvoryCardSurface.copy(alpha = 0.85f)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(stepBg)
                            .border(
                                width = if (isTodayStep) 1.5.dp else 1.dp,
                                color = stepBorder,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .padding(vertical = 6.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) "ر${strings.digits(dayNum)}" else "D$dayNum",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = textColor.copy(alpha = 0.85f),
                            maxLines = 1,
                        )
                        if (isClaimedStep) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = IvoryCardSurface,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        } else {
                            Text(
                                text = strings.digits(reward),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = textColor,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = HubPalette.Crimson_FFFFB4AB,
                )
            }

            // Primary CTA: Sign In (guest) | Claim Today's Coins | Claimed Today
            when {
                !isSignedIn -> {
                    Button(
                        onClick = {
                            haptics.cardTap()
                            onSignInClick()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGoldBright),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("daily_free_coin_signin_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MahoganyInk,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (strings.isPersian) {
                                "ورود با گوگل برای دریافت سکه‌های روزانه"
                            } else {
                                "Sign in with Google to Claim Daily Coins"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MahoganyInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                status.canClaimToday -> {
                    Button(
                        onClick = {
                            haptics.milestoneConfirm()
                            onClaimClick()
                        },
                        enabled = !isClaiming,
                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGoldBright),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("claim_daily_free_coin_btn"),
                    ) {
                        if (isClaiming) {
                            CircularProgressIndicator(
                                color = MahoganyInk,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            GuildCoinGlyph(size = 18.dp)
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = if (strings.isPersian) {
                                    "دریافت +${strings.digits(status.nextClaimReward)} سکه (روز ${strings.digits(status.nextClaimStreakDay)})"
                                } else {
                                    "Claim +${status.nextClaimReward} Guild Coins (Day ${status.nextClaimStreakDay})"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MahoganyInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                else -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ImperialJade.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, HubPalette.Teal_FF4CD6A8),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("daily_free_coin_claimed_badge"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = HubPalette.Emerald_FF7AF0C5,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (strings.isPersian) {
                                    "امروز دریافت شد · فردا +${strings.digits(status.nextClaimReward)} سکه تا ${strings.digits(utcCountdown)}"
                                } else {
                                    "Claimed Today · Next +${status.nextClaimReward} in $utcCountdown UTC"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = HubPalette.Emerald_FFBFFAE4,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

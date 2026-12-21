package com.example.core.voice

import com.example.core.theme.HubPalette
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HeadsetOff
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk

@ImmutableStrings
internal data class WalkieStrings(val isPersian: Boolean) {
    val radioTitle: String get() = if (isPersian) "واکی‌تاکی شبکه محلی" else "Local Walkie-Talkie"
    val allChannelBadge: String get() = if (isPersian) "کانال همگانی" else "ALL CHANNEL"
    val privateChannelBadge: String get() = if (isPersian) "کانال خصوصی ۱ به ۱" else "PRIVATE 1-TO-1"
    val callingLabel: String get() = if (isPersian) "در حال زنگ زدن به" else "Calling"
    val incomingCallTitle: String get() = if (isPersian) "تماس خصوصی ۱ به ۱" else "1-to-1 Voice Call"
    val answerLabel: String get() = if (isPersian) "پاسخ" else "Answer"
    val declineLabel: String get() = if (isPersian) "رد" else "Decline"
    val cancelLabel: String get() = if (isPersian) "لغو" else "Cancel"
    val hangUpToAll: String get() = if (isPersian) "قطع تماس و بازگشت به کانال همگانی" else "Hang Up & Return to All Channel"
    val hangUpShort: String get() = if (isPersian) "قطع" else "End"
    val deafenOn: String get() = if (isPersian) "بی‌صدا (همه)" else "Muted All"
    val deafenOff: String get() = if (isPersian) "شنیدن همه" else "Mute All"
    val radioBeepsOn: String get() = if (isPersian) "صدای رادیو روشن" else "Radio Beeps On"
    val radioBeepsOff: String get() = if (isPersian) "صدای رادیو خاموش" else "Radio Beeps Off"
    val connectedPlayersHeader: String get() = if (isPersian) "بازیکنان متصل روی شبکه" else "Connected Table Players"
    val hostTag: String get() = if (isPersian) "میزبان" else "Host"
    val speakingTag: String get() = if (isPersian) "در حال صحبت" else "Speaking"
    val inPrivateTag: String get() = if (isPersian) "در تماس ۱ به ۱" else "In 1-to-1"
    val callOneToOne: String get() = if (isPersian) "تماس ۱ به ۱" else "Talk 1-to-1"
    val mutePeerDesc: String get() = if (isPersian) "بی‌صدا کردن بازیکن" else "Mute player"
    val unmutePeerDesc: String get() = if (isPersian) "فعال کردن صدای بازیکن" else "Unmute player"
    val enableMicTitle: String get() = if (isPersian) "فعال‌سازی میکروفون برای صحبت" else "Enable Microphone to Talk"
    val enableMicButton: String get() = if (isPersian) "اجازه میکروفون" else "Grant Mic"
    val micBlockedTitle: String get() = if (isPersian) {
        "دسترسی میکروفون مسدود است — از تنظیمات برنامه فعال کنید"
    } else {
        "Microphone blocked — enable it in App Settings"
    }
    val openSettingsButton: String get() = if (isPersian) "تنظیمات" else "Settings"
    val gestureHint: String get() = if (isPersian) {
        "نگه دارید برای صحبت · دو ضربه برای تنظیمات · بکشید برای چسباندن به لبه"
    } else {
        "Hold to talk · Double-tap for options · Drag to snap edge"
    }
    val allMicroTag: String get() = if (isPersian) "همه" else "ALL"
    val onAirTag: String get() = if (isPersian) "پخش" else "LIVE"
    val privateMicroTag: String get() = "1:1"
    val pttContentDesc: String get() = if (isPersian) "دکمه فشار برای صحبت واکی‌تاکی" else "Walkie-Talkie Push-to-Talk Button"
    val localLinkTitle: String get() = if (isPersian) "اتصال مستقیم محلی (بدون سرور)" else "Local Nearby P2P (Direct)"
    val onlineLinkTitle: String get() = if (isPersian) "صدای سرور آنلاین" else "Online Server Voice"
    val signalContentDesc: String get() = if (isPersian) "وضعیت سیگنال و تاخیر صدای محلی" else "Voice signal strength and latency"
    val staleLinkLabel: String get() = if (isPersian) "تاخیر بالا / ناپایدار" else "High jitter / stale"
    val audioControlsHeader: String get() = if (isPersian) "صدا و میکروفون" else "Audio & Microphone"
    val speakerAutoRouteHint: String get() = if (isPersian) {
        "پخش پیش‌فرض از بلندگو · تغییر خودکار به هدفون"
    } else {
        "Loudspeaker by default · auto-switches to headphones"
    }
    val voiceVolumeLabel: String get() = if (isPersian) "بلندی صدای دوستان" else "Voice Volume"
    val micBoostLabel: String get() = if (isPersian) "تقویت میکروفون" else "Mic Boost"
    val noiseCancelTitle: String get() = if (isPersian) "حذف نویز محیط" else "Noise Canceling"
    val noiseCancelSubtitle: String get() = if (isPersian) {
        "نویز پس‌زمینه را کم می‌کند؛ اگر صدای آرام قطع می‌شود خاموش کنید"
    } else {
        "Filters background rumble; turn off if quiet speech clips"
    }
    val handsFreeOnLabel: String get() = if (isPersian) "میکروفون آزاد: روشن" else "Hands-Free ON"
    val handsFreeOffLabel: String get() = if (isPersian) "میکروفون آزاد (هندزفری)" else "Hands-Free Mic"
    val directCallTitle: String get() = if (isPersian) "تماس صوتی آنلاین دوست" else "Direct Friend Voice Call"
    val endDirectCallLabel: String get() = if (isPersian) "قطع تماس صوتی" else "End Voice Call"
    val callPrivacyTitle: String get() = if (isPersian) "حریم خصوصی تماس‌ها" else "Call Privacy Settings"
    val callPrivacySubtitle: String get() = if (isPersian) {
        "تنظیم چه کسانی تماس بگیرند، مسدود کردن تماس و مزاحم نشوید"
    } else {
        "Manage who can ring you, call-ban list, and In-Match DND"
    }
    fun formatLatency(ms: Int?): String = when {
        ms == null -> if (isPersian) "..." else "..."
        isPersian -> "${toPersianDigits(ms)}ms"
        else -> "${ms}ms"
    }
    fun formatPercent(pct: Int): String = if (isPersian) "${toPersianDigits(pct)}٪" else "$pct%"
    fun peersOnlineSummary(count: Int): String = if (isPersian) {
        "${toPersianDigits(count)} نفر متصل"
    } else {
        if (count == 1) "1 peer connected" else "$count peers connected"
    }

    private fun toPersianDigits(value: Int): String {
        val fa = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        return value.toString().map { ch ->
            if (ch in '0'..'9') fa[ch - '0'] else ch
        }.joinToString("")
    }
}

internal fun signalQualityColor(quality: WalkieSignalQuality): Color = when (quality) {
    WalkieSignalQuality.EXCELLENT -> HubPalette.Emerald_FF34D399 // Crisp Emerald
    WalkieSignalQuality.GOOD -> HubPalette.Emerald_FF84CC16 // Vibrant Lime-Jade
    WalkieSignalQuality.FAIR -> BurnishedGoldBright
    WalkieSignalQuality.POOR -> LacquerRed
    WalkieSignalQuality.CONNECTING -> BurnishedGold
}

/**
 * Custom 4-bar rising signal strength meter rendered cleanly on Compose Canvas.
 */
@Composable
internal fun WalkieSignalBars(
    quality: WalkieSignalQuality,
    pulseAlpha: Float = 1f,
    modifier: Modifier = Modifier.size(width = 18.dp, height = 13.dp),
) {
    val activeColor = signalQualityColor(quality)
    val inactiveColor = IvoryCardSurface.copy(alpha = 0.24f)

    Canvas(modifier = modifier) {
        val barCount = 4
        val gap = size.width * 0.11f
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        val radius = CornerRadius(barWidth * 0.45f, barWidth * 0.45f)

        for (i in 0 until barCount) {
            val heightFrac = 0.30f + i * 0.233f // 30%, 53%, 77%, 100%
            val barHeight = size.height * heightFrac
            val x = i * (barWidth + gap)
            val y = size.height - barHeight
            val isLit = i < quality.activeBars
            val color = when {
                quality == WalkieSignalQuality.CONNECTING -> activeColor.copy(alpha = (0.28f + pulseAlpha * 0.45f).coerceIn(0.2f, 0.85f))
                isLit -> activeColor
                else -> inactiveColor
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = radius,
            )
        }
    }
}

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
private annotation class ImmutableStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WalkieTalkieCommandSheet(
    uiState: WalkieUiState,
    hasMicPermission: Boolean,
    strings: WalkieStrings,
    onDismiss: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onCallPeer: (String) -> Unit,
    onCancelOutgoingCall: () -> Unit,
    onHangUpPrivateCall: () -> Unit,
    onToggleMutePeer: (String) -> Unit,
    onToggleDeafen: () -> Unit,
    onToggleRadioSfx: () -> Unit,
    onChangeVoiceVolume: (Float) -> Unit,
    onChangeMicBoost: (Float) -> Unit,
    onToggleNoiseCancel: (Boolean) -> Unit,
    onToggleHandsFreeMic: () -> Unit = {},
    onOpenCallPrivacy: (() -> Unit)? = null,
    isMicPermanentlyDenied: Boolean = false,
    isMicDeniedBefore: Boolean = false,
    onOpenAppSettings: () -> Unit = {},
) {
    val haptics = rememberBoardHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .background(BurnishedGold.copy(alpha = 0.6f), RoundedCornerShape(999.dp)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header with Channel Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MahoganyInk,
                        border = BorderStroke(1.5.dp, BurnishedGold),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Radio,
                                contentDescription = null,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (uiState.isDirectFriendCall) strings.directCallTitle else strings.radioTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val modeSubtitle = when (val mode = uiState.channelMode) {
                            WalkieChannelMode.All -> strings.allChannelBadge
                            is WalkieChannelMode.PrivateCall -> "${strings.privateChannelBadge} · ${mode.partnerName}"
                            is WalkieChannelMode.OutgoingRing -> "${strings.callingLabel} ${mode.targetName}..."
                            is WalkieChannelMode.IncomingRing -> "${strings.incomingCallTitle} · ${mode.callerName}"
                        }
                        Text(
                            text = modeSubtitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = when (uiState.channelMode) {
                                is WalkieChannelMode.PrivateCall -> ImperialJade
                                is WalkieChannelMode.OutgoingRing, is WalkieChannelMode.IncomingRing -> BurnishedGold
                                WalkieChannelMode.All -> MaterialTheme.colorScheme.primary
                            },
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = when (uiState.channelMode) {
                        is WalkieChannelMode.PrivateCall -> ImperialJade.copy(alpha = 0.16f)
                        WalkieChannelMode.All -> BurnishedGold.copy(alpha = 0.18f)
                        else -> LacquerRed.copy(alpha = 0.14f)
                    },
                    border = BorderStroke(
                        1.dp,
                        when (uiState.channelMode) {
                            is WalkieChannelMode.PrivateCall -> ImperialJade
                            else -> BurnishedGold
                        },
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (uiState.channelMode is WalkieChannelMode.PrivateCall) {
                                Icons.Default.Call
                            } else {
                                Icons.Default.Groups
                            },
                            contentDescription = null,
                            tint = if (uiState.channelMode is WalkieChannelMode.PrivateCall) ImperialJade else BurnishedGold,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (uiState.channelMode is WalkieChannelMode.PrivateCall) "1:1" else strings.allMicroTag,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Local Wi-Fi Voice Link Health, Latency & Adaptive Bitrate Strip
            val health = uiState.connectionHealth
            val adaptive = uiState.adaptiveBitrate
            val sigColor = signalQualityColor(health.quality)
            val bitrateAccent = when (adaptive.profile) {
                WalkieBitrateProfile.HIGH -> HubPalette.Emerald_FF34D399
                WalkieBitrateProfile.MEDIUM -> BurnishedGoldBright
                WalkieBitrateProfile.LOW_POWER -> HubPalette.Amber_FFF59E0B
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MahoganyInk.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, sigColor.copy(alpha = 0.72f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("walkie_sheet_signal_status"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            WalkieSignalBars(
                                quality = health.quality,
                                modifier = Modifier.size(width = 22.dp, height = 16.dp),
                            )
                            Column {
                                Text(
                                    text = if (uiState.transportMode == WalkieTransportMode.LOCAL_NEARBY) {
                                        strings.localLinkTitle
                                    } else {
                                        strings.onlineLinkTitle
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryCardSurface,
                                )
                                Text(
                                    text = if (health.isStale) {
                                        "${strings.staleLinkLabel} · ${strings.peersOnlineSummary(uiState.peers.size)}"
                                    } else {
                                        "${health.quality.label(strings.isPersian)} · ${strings.peersOnlineSummary(uiState.peers.size)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = sigColor,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = sigColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, sigColor.copy(alpha = 0.75f)),
                        ) {
                            Text(
                                text = strings.formatLatency(health.latencyMs),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = IvoryCardSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    HorizontalDivider(color = IvoryCardSurface.copy(alpha = 0.12f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("walkie_adaptive_bitrate_badge"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = bitrateAccent.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, bitrateAccent.copy(alpha = 0.7f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = bitrateAccent,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = adaptive.profile.badge(strings.isPersian),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        ),
                                        color = IvoryCardSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Text(
                                text = adaptive.reason(strings.isPersian),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = IvoryCardSurface.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = if (adaptive.isCharging) {
                                    Icons.Default.BatteryChargingFull
                                } else {
                                    Icons.Default.BatteryStd
                                },
                                contentDescription = null,
                                tint = if (!adaptive.isCharging && adaptive.batteryPercent <= 20) {
                                    LacquerRed
                                } else {
                                    bitrateAccent
                                },
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = strings.formatPercent(adaptive.batteryPercent),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = IvoryCardSurface.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            // Active Private Call or Outgoing Ring Action Banner
            when (val mode = uiState.channelMode) {
                is WalkieChannelMode.PrivateCall -> {
                    if (uiState.isDirectFriendCall) {
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                onToggleHandsFreeMic()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (uiState.isHandsFreeMicOn) ImperialJade else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = 1.5.dp,
                                color = if (uiState.isHandsFreeMicOn) BurnishedGoldBright else BurnishedGold,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("walkie_sheet_hands_free_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = if (uiState.isHandsFreeMicOn) Icons.Default.Mic else Icons.Default.MicOff,
                                    contentDescription = null,
                                    tint = if (uiState.isHandsFreeMicOn) IvoryCardSurface else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (uiState.isHandsFreeMicOn) strings.handsFreeOnLabel else strings.handsFreeOffLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (uiState.isHandsFreeMicOn) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            haptics.cardTap()
                            onHangUpPrivateCall()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("walkie_sheet_hangup_button"),
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (uiState.isDirectFriendCall) strings.endDirectCallLabel else strings.hangUpToAll,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
                is WalkieChannelMode.OutgoingRing -> {
                    Button(
                        onClick = {
                            haptics.cardTap()
                            onCancelOutgoingCall()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("walkie_sheet_cancel_ring_button"),
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${strings.cancelLabel} (${mode.targetName})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
                else -> Unit
            }

            // Mic Permission Banner if not yet granted
            if (!hasMicPermission) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LacquerRed.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, LacquerRed.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("walkie_mic_permission_banner"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Default.MicOff, contentDescription = null, tint = LacquerRed, modifier = Modifier.size(20.dp))
                                Text(
                                    text = if (isMicPermanentlyDenied) strings.micBlockedTitle else strings.enableMicTitle,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    if (isMicPermanentlyDenied) {
                                        onOpenAppSettings()
                                    } else {
                                        onRequestMicPermission()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag(
                                        if (isMicPermanentlyDenied) {
                                            "walkie_open_mic_settings_button"
                                        } else {
                                            "walkie_grant_mic_button"
                                        },
                                    ),
                            ) {
                                Icon(
                                    imageVector = if (isMicPermanentlyDenied) Icons.Default.Settings else Icons.Default.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isMicPermanentlyDenied) strings.openSettingsButton else strings.enableMicButton,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }

                        if (!isMicPermanentlyDenied && isMicDeniedBefore) {
                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    onOpenAppSettings()
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("walkie_open_mic_settings_button"),
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.openSettingsButton, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Quick Master Controls: Mute All (Deafen) & Radio Beeps
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = {
                        haptics.cardTap()
                        onToggleDeafen()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (uiState.isDeafened) LacquerRed else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        width = if (uiState.isDeafened) 1.5.dp else 1.dp,
                        color = if (uiState.isDeafened) BurnishedGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("walkie_toggle_deafen"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (uiState.isDeafened) Icons.Default.HeadsetOff else Icons.Default.Hearing,
                            contentDescription = null,
                            tint = if (uiState.isDeafened) IvoryCardSurface else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (uiState.isDeafened) strings.deafenOn else strings.deafenOff,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (uiState.isDeafened) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    onClick = {
                        haptics.cardTap()
                        onToggleRadioSfx()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (uiState.radioSfxEnabled) ImperialJade.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        width = if (uiState.radioSfxEnabled) 1.5.dp else 1.dp,
                        color = if (uiState.radioSfxEnabled) ImperialJade else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("walkie_toggle_radio_sfx"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (uiState.radioSfxEnabled) {
                                Icons.Default.NotificationsActive
                            } else {
                                Icons.Default.NotificationsOff
                            },
                            contentDescription = null,
                            tint = if (uiState.radioSfxEnabled) ImperialJade else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (uiState.radioSfxEnabled) strings.radioBeepsOn else strings.radioBeepsOff,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Audio & Microphone Controls Card (Voice Volume, Mic Boost, Per-User Noise Canceling)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("walkie_audio_controls_card"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.audioControlsHeader,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.speakerAutoRouteHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // 1. Voice Volume Slider (0%..200%)
                    val volPct = (uiState.voiceVolume * 100f).roundToInt()
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = ImperialJade,
                                    modifier = Modifier.size(17.dp),
                                )
                                Text(
                                    text = strings.voiceVolumeLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = strings.formatPercent(volPct),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ImperialJade,
                            )
                        }
                        Slider(
                            value = uiState.voiceVolume,
                            onValueChange = onChangeVoiceVolume,
                            valueRange = WalkieUiState.MIN_VOICE_VOLUME..WalkieUiState.MAX_VOICE_VOLUME,
                            colors = SliderDefaults.colors(
                                thumbColor = ImperialJade,
                                activeTrackColor = ImperialJade,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("walkie_voice_volume_slider"),
                        )
                    }

                    // 2. Mic Boost Slider (50%..300%)
                    val boostPct = (uiState.micBoost * 100f).roundToInt()
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(17.dp),
                                )
                                Text(
                                    text = strings.micBoostLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = strings.formatPercent(boostPct),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = uiState.micBoost,
                            onValueChange = onChangeMicBoost,
                            valueRange = WalkieUiState.MIN_MIC_BOOST..WalkieUiState.MAX_MIC_BOOST,
                            colors = SliderDefaults.colors(
                                thumbColor = BurnishedGold,
                                activeTrackColor = BurnishedGold,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("walkie_mic_boost_slider"),
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    // 3. Per-User Noise Canceling Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = if (uiState.noiseCancelEnabled) ImperialJade else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.noiseCancelTitle,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.noiseCancelSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = uiState.noiseCancelEnabled,
                            onCheckedChange = { enabled ->
                                haptics.cardTap()
                                onToggleNoiseCancel(enabled)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = IvoryCardSurface,
                                checkedTrackColor = ImperialJade,
                            ),
                            modifier = Modifier.testTag("walkie_noise_cancel_switch"),
                        )
                    }
                }
            }

            HorizontalDivider(color = BurnishedGold.copy(alpha = 0.30f))

            Text(
                text = strings.connectedPlayersHeader,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = if (strings.isPersian) 0.sp else 0.7.sp,
                ),
                color = MaterialTheme.colorScheme.primary,
            )

            // Connected Peers List (1-to-1 Call + Individual Mute)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                uiState.peers.forEach { peer ->
                    val isMuted = peer.playerId in uiState.mutedPeerIds
                    val isSpeaking = uiState.activeSpeakers.any { it.playerId == peer.playerId }
                    val isPrivatePartner = (uiState.channelMode as? WalkieChannelMode.PrivateCall)?.partnerPeerId == peer.playerId
                    val isCallingThisPeer = (uiState.channelMode as? WalkieChannelMode.OutgoingRing)?.targetPeerId == peer.playerId

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isPrivatePartner -> ImperialJade.copy(alpha = 0.14f)
                            isSpeaking -> BurnishedGold.copy(alpha = 0.14f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                        },
                        border = BorderStroke(
                            width = if (isPrivatePartner || isSpeaking) 1.5.dp else 1.dp,
                            color = when {
                                isPrivatePartner -> ImperialJade
                                isSpeaking -> BurnishedGoldBright
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            },
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PixelAvatarMedallion(
                                avatarId = peer.avatarId,
                                ringColor = when {
                                    isPrivatePartner -> ImperialJade
                                    isSpeaking -> BurnishedGoldBright
                                    isMuted -> MaterialTheme.colorScheme.outline
                                    else -> BurnishedGold
                                },
                                size = 38.dp,
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = peer.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (peer.isHost) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = BurnishedGold.copy(alpha = 0.22f),
                                        ) {
                                            Text(
                                                text = strings.hostTag,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                }
                                if (isSpeaking || isPrivatePartner || isCallingThisPeer) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        if (isSpeaking) {
                                            Icon(
                                                imageVector = Icons.Default.GraphicEq,
                                                contentDescription = null,
                                                tint = BurnishedGold,
                                                modifier = Modifier.size(13.dp),
                                            )
                                        }
                                        Text(
                                            text = when {
                                                isPrivatePartner -> strings.inPrivateTag
                                                isCallingThisPeer -> "${strings.callingLabel}..."
                                                else -> strings.speakingTag
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isPrivatePartner) ImperialJade else BurnishedGold,
                                        )
                                    }
                                }
                            }

                            // 1-to-1 Call / Active Button (48dp height)
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    if (isPrivatePartner) onHangUpPrivateCall() else onCallPeer(peer.playerId)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isPrivatePartner) LacquerRed else ImperialJade,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("walkie_call_peer_${peer.playerId}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isPrivatePartner) Icons.Default.CallEnd else Icons.Default.Call,
                                        contentDescription = null,
                                        tint = IvoryCardSurface,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = if (isPrivatePartner) strings.hangUpShort else strings.callOneToOne,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = IvoryCardSurface,
                                    )
                                }
                            }

                            // Individual Mute / Unmute IconButton (48dp touch target)
                            IconButton(
                                onClick = {
                                    haptics.cardTap()
                                    onToggleMutePeer(peer.playerId)
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("walkie_mute_peer_${peer.playerId}"),
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = if (isMuted) strings.unmutePeerDesc else strings.mutePeerDesc,
                                    tint = if (isMuted) LacquerRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            if (onOpenCallPrivacy != null) {
                Surface(
                    onClick = {
                        haptics.cardTap()
                        onOpenCallPrivacy()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("walkie_sheet_call_privacy_button"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.callPrivacyTitle,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.callPrivacySubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Helpful Gesture Footer
            Text(
                text = strings.gestureHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
}

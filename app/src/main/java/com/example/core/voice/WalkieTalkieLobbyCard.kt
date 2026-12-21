package com.example.core.voice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.VoiceOverOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.ui.rememberMicrophonePermissionGate

/**
 * Nearby-lobby-only Host Voice Chat Policy Card shared across Chinatown & Risk local lobbies.
 *
 * - **Host**: Interactive Switch to enable or disable local Walkie-Talkie voice chat for the entire
 *   room before starting the game.
 * - **Guest**: Read-only status banner showing the Host's active voice chat policy.
 */
@Composable
fun NearbyHostVoicePolicyCard(
    isHost: Boolean,
    isConnectedToHost: Boolean,
    voiceChatEnabled: Boolean,
    isPersian: Boolean,
    onToggleVoiceChat: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!isHost && !isConnectedToHost) return

    val haptics = rememberBoardHaptics()
    val micPermissionGate = rememberMicrophonePermissionGate()
    val accent = if (voiceChatEnabled) ImperialJade else LacquerRed

    val title = if (isPersian) "گفت‌وگوی صوتی محلی (واکی‌تاکی)" else "Local Voice Chat (Walkie-Talkie)"
    val hostSubtitle = when {
        voiceChatEnabled && isPersian -> "برای همه بازیکنان میز فعال است (پیش از شروع بازی قابل تغییر)"
        voiceChatEnabled -> "Enabled for everyone at the table (set before starting)"
        isPersian -> "برای این میز غیرفعال است — دکمه میکروفون پنهان می‌شود"
        else -> "Disabled for this table — floating mic hidden for all players"
    }
    val guestSubtitle = when {
        voiceChatEnabled && isPersian -> "توسط میزبان فعال شده است"
        voiceChatEnabled -> "Enabled by Host for this match"
        isPersian -> "توسط میزبان غیرفعال شده است"
        else -> "Disabled by Host for this match"
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (voiceChatEnabled) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
        },
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag(if (isHost) "nearby_host_voice_policy_card" else "nearby_guest_voice_policy_badge"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (voiceChatEnabled) Icons.Default.RecordVoiceOver else Icons.Default.VoiceOverOff,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (isHost) hostSubtitle else guestSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (voiceChatEnabled) MaterialTheme.colorScheme.onSurfaceVariant else accent,
                )
            }
            if (isHost) {
                Switch(
                    checked = voiceChatEnabled,
                    onCheckedChange = { enabled ->
                        haptics.cardTap()
                        onToggleVoiceChat(enabled)
                        if (enabled && !micPermissionGate.hasPermission) {
                            micPermissionGate.requestAutoIfNeeded()
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = IvoryCardSurface,
                        checkedTrackColor = ImperialJade,
                    ),
                    modifier = Modifier.testTag("nearby_host_voice_chat_switch"),
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = if (voiceChatEnabled) {
                            if (isPersian) "روشن" else "ON"
                        } else {
                            if (isPersian) "خاموش" else "OFF"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

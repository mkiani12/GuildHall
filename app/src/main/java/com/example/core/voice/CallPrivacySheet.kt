package com.example.core.voice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.PhoneDisabled
import androidx.compose.material.icons.filled.PhoneEnabled
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.multiplayer.firebase.CallExceptionRecord
import com.example.core.multiplayer.firebase.CallExceptionRule
import com.example.core.multiplayer.firebase.CallPrivacyWhoCanCall
import com.example.core.multiplayer.firebase.FriendshipRecord
import com.example.core.multiplayer.firebase.PlayerProfileRecord
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.games.chinatown.viewmodel.CallPrivacyUiSnapshot

data class CallPrivacyFriendOption(
    val uid: String,
    val displayName: String,
    val avatarId: Int,
)

/**
 * Computes a concise one-line bilingual summary of the player's current Telegram-style Call Privacy
 * configuration for Settings cards and header pills.
 */
fun formatCallPrivacySummary(
    state: CallPrivacyUiSnapshot,
    isPersian: Boolean,
): String {
    val tier = state.settings.tier()
    val tierLabel = when (tier) {
        CallPrivacyWhoCanCall.FRIENDS -> if (isPersian) "دوستان من" else "My Friends"
        CallPrivacyWhoCanCall.NOBODY -> if (isPersian) "هیچ‌کس" else "Nobody"
    }
    val parts = mutableListOf(tierLabel)
    val allowCount = state.alwaysAllowList.size
    val banCount = state.neverAllowList.size
    if (allowCount > 0) {
        parts += if (isPersian) "+$allowCount مجاز" else "+$allowCount allowed"
    }
    if (banCount > 0) {
        parts += if (isPersian) "$banCount مسدود تماس" else "$banCount call-banned"
    }
    if (state.settings.inMatchDnd) {
        parts += if (isPersian) "مزاحم نشوید در بازی" else "In-Match DND"
    }
    return parts.joinToString(" · ")
}

/**
 * Telegram-inspired Call Privacy modal bottom sheet allowing players to manage:
 * - Who can call them (`My Friends` vs `Nobody`)
 * - Mutually exclusive `Always Allow` and `Never Allow (Call-Ban without blocking)` exception lists
 * - `In-Match Do Not Disturb` toggle for active Chinatown & Risk games
 * - Clear explanation of how blocking overrides all call permissions in both directions
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallPrivacySettingsSheet(
    myUid: String,
    callPrivacyState: CallPrivacyUiSnapshot,
    acceptedFriendships: List<FriendshipRecord>,
    friendProfiles: Map<String, PlayerProfileRecord>,
    blockedCount: Int,
    isPersian: Boolean,
    onDismiss: () -> Unit,
    onUpdatePrivacy: (CallPrivacyWhoCanCall, Boolean) -> Unit,
    onSetException: (uid: String, name: String, avatarId: Int, rule: CallExceptionRule) -> Unit,
    onRemoveException: (uid: String) -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activePickerRule by remember { mutableStateOf<CallExceptionRule?>(null) }

    val settings = callPrivacyState.settings
    val currentTier = settings.tier()
    val friendOptions = remember(acceptedFriendships, friendProfiles, myUid) {
        acceptedFriendships.map { record ->
            val otherUid = record.otherUid(myUid)
            val profile = friendProfiles[otherUid]
            CallPrivacyFriendOption(
                uid = otherUid,
                displayName = profile?.displayName?.ifBlank { record.otherName(myUid) }
                    ?: record.otherName(myUid),
                avatarId = profile?.avatarId ?: record.otherAvatarId(myUid),
            )
        }.sortedBy { it.displayName.lowercase() }
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MahoganyInk,
                        border = BorderStroke(1.5.dp, BurnishedGold),
                        modifier = Modifier.size(42.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (isPersian) "حریم خصوصی تماس‌ها" else "Call Privacy",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (isPersian) 0.sp else 0.2.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isPersian) {
                                "مدیریت تماس‌های صوتی آنلاین دوستان"
                            } else {
                                "Control who can ring you via voice chat"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        haptics.cardTap()
                        onDismiss()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("call_privacy_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (isPersian) "بستن" else "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Section 1: Who Can Call Me (Telegram-style Radio Tier)
            SectionHeaderLabel(
                text = if (isPersian) "چه کسانی می‌توانند با من تماس بگیرند؟" else "WHO CAN CALL ME",
                isPersian = isPersian,
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PrivacyTierRow(
                        title = if (isPersian) "دوستان من" else "My Friends",
                        subtitle = if (isPersian) {
                            "همه دوستان آنلاین (به‌جز لیست مسدود تماس) می‌توانند تماس بگیرند"
                        } else {
                            "Online friends can ring you unless added to Never Allow"
                        },
                        icon = Icons.Default.Groups,
                        selected = currentTier == CallPrivacyWhoCanCall.FRIENDS,
                        accent = ImperialJade,
                        testTag = "call_privacy_tier_friends",
                        onClick = {
                            haptics.cardTap()
                            if (currentTier != CallPrivacyWhoCanCall.FRIENDS) {
                                onUpdatePrivacy(CallPrivacyWhoCanCall.FRIENDS, settings.inMatchDnd)
                            }
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.24f))
                    PrivacyTierRow(
                        title = if (isPersian) "هیچ‌کس" else "Nobody",
                        subtitle = if (isPersian) {
                            "تماس همه بسته است، مگر دوستانی که در لیست «همیشه مجاز» باشند"
                        } else {
                            "No one can ring you unless added to Always Allow"
                        },
                        icon = Icons.Default.PersonOff,
                        selected = currentTier == CallPrivacyWhoCanCall.NOBODY,
                        accent = LacquerRed,
                        testTag = "call_privacy_tier_nobody",
                        onClick = {
                            haptics.cardTap()
                            if (currentTier != CallPrivacyWhoCanCall.NOBODY) {
                                onUpdatePrivacy(CallPrivacyWhoCanCall.NOBODY, settings.inMatchDnd)
                            }
                        },
                    )
                }
            }

            // Section 2: Exceptions (Always Allow & Never Allow / Call-Ban)
            SectionHeaderLabel(
                text = if (isPersian) "استثناها" else "EXCEPTIONS",
                isPersian = isPersian,
            )

            // Always Allow Card
            ExceptionListCard(
                title = if (isPersian) "همیشه مجاز به تماس" else "Always Allow",
                subtitle = if (isPersian) {
                    "حتی در حالت «هیچ‌کس» می‌توانند با شما تماس بگیرند"
                } else {
                    "Can call you even when Who Can Call Me is set to Nobody"
                },
                addLabel = if (isPersian) "افزودن دوست" else "Add Friend",
                emptyLabel = if (isPersian) "هنوز استثنایی اضافه نشده" else "No friends added yet",
                icon = Icons.Default.PhoneEnabled,
                accent = ImperialJade,
                records = callPrivacyState.alwaysAllowList,
                isPickerOpen = activePickerRule == CallExceptionRule.ALWAYS_ALLOW,
                availableFriends = friendOptions.filterNot { it.uid in callPrivacyState.alwaysAllowUids },
                isPersian = isPersian,
                addButtonTag = "call_privacy_add_always_allow",
                onTogglePicker = {
                    haptics.cardTap()
                    activePickerRule = if (activePickerRule == CallExceptionRule.ALWAYS_ALLOW) null else CallExceptionRule.ALWAYS_ALLOW
                },
                onPickFriend = { friend ->
                    haptics.cardTap()
                    onSetException(friend.uid, friend.displayName, friend.avatarId, CallExceptionRule.ALWAYS_ALLOW)
                    activePickerRule = null
                },
                onRemoveRecord = { uid ->
                    haptics.cardTap()
                    onRemoveException(uid)
                },
            )

            // Never Allow (Call-Ban Without Blocking) Card
            ExceptionListCard(
                title = if (isPersian) "مسدود از تماس (بدون بلاک)" else "Never Allow (Call-Banned)",
                subtitle = if (isPersian) {
                    "این دوستان نمی‌توانند با شما تماس بگیرند ولی همچنان دوست باقی می‌مانند"
                } else {
                    "Banned from calling you without blocking or unfriending them"
                },
                addLabel = if (isPersian) "مسدود کردن تماس دوست" else "Ban Friend from Calls",
                emptyLabel = if (isPersian) "هیچ دوستی از تماس مسدود نیست" else "No call-banned friends",
                icon = Icons.Default.PhoneDisabled,
                accent = LacquerRed,
                records = callPrivacyState.neverAllowList,
                isPickerOpen = activePickerRule == CallExceptionRule.NEVER_ALLOW,
                availableFriends = friendOptions.filterNot { it.uid in callPrivacyState.callBannedUids },
                isPersian = isPersian,
                addButtonTag = "call_privacy_add_never_allow",
                onTogglePicker = {
                    haptics.cardTap()
                    activePickerRule = if (activePickerRule == CallExceptionRule.NEVER_ALLOW) null else CallExceptionRule.NEVER_ALLOW
                },
                onPickFriend = { friend ->
                    haptics.cardTap()
                    onSetException(friend.uid, friend.displayName, friend.avatarId, CallExceptionRule.NEVER_ALLOW)
                    activePickerRule = null
                },
                onRemoveRecord = { uid ->
                    haptics.cardTap()
                    onRemoveException(uid)
                },
            )

            // Section 3: In-Match Do Not Disturb
            SectionHeaderLabel(
                text = if (isPersian) "حالت بازی" else "GAMEPLAY FOCUS",
                isPersian = isPersian,
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(
                    width = if (settings.inMatchDnd) 1.5.dp else 1.dp,
                    color = if (settings.inMatchDnd) BurnishedGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.DoNotDisturbOn,
                        contentDescription = null,
                        tint = if (settings.inMatchDnd) BurnishedGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPersian) "مزاحم نشوید هنگام بازی" else "In-Match Do Not Disturb",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isPersian) {
                                "هنگام حضور در هر مسابقه فعال، تماس‌های ورودی دوستان به‌طور خودکار بی‌صدا می‌شوند"
                            } else {
                                "Automatically silence incoming friend calls while you are in an active match"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.inMatchDnd,
                        onCheckedChange = { enabled ->
                            haptics.cardTap()
                            onUpdatePrivacy(currentTier, enabled)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = IvoryCardSurface,
                            checkedTrackColor = ImperialJade,
                        ),
                        modifier = Modifier.testTag("call_privacy_in_match_dnd_switch"),
                    )
                }
            }

            // Section 4: Blocked Players Override Info Banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = LacquerRed.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, LacquerRed.copy(alpha = 0.38f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = null,
                        tint = LacquerRed,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPersian) {
                                "کاربران بلاک‌شده ($blockedCount)"
                            } else {
                                "Blocked Players ($blockedCount)"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isPersian) {
                                "بلاک کردن همیشه همه تنظیمات تماس (حتی «همیشه مجاز») را از هر دو طرف لغو می‌کند. تماس‌گیرنده مسدودشده پیام خنثی می‌بیند."
                            } else {
                                "Blocking always overrides every call setting (including Always Allow) in both directions. Restricted callers only see that calls are unavailable."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun SectionHeaderLabel(text: String, isPersian: Boolean) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = if (isPersian) 0.sp else 0.8.sp,
        ),
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun PrivacyTierRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) accent else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun ExceptionListCard(
    title: String,
    subtitle: String,
    addLabel: String,
    emptyLabel: String,
    icon: ImageVector,
    accent: Color,
    records: List<CallExceptionRecord>,
    isPickerOpen: Boolean,
    availableFriends: List<CallPrivacyFriendOption>,
    isPersian: Boolean,
    addButtonTag: String,
    onTogglePicker: () -> Unit,
    onPickFriend: (CallPrivacyFriendOption) -> Unit,
    onRemoveRecord: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, accent.copy(alpha = if (records.isNotEmpty()) 0.55f else 0.30f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accent.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = records.size.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = accent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (records.isEmpty()) {
                Text(
                    text = emptyLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    records.forEach { rec ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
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
                                    avatarId = rec.targetAvatarId,
                                    ringColor = accent,
                                    size = 34.dp,
                                )
                                Text(
                                    text = rec.targetName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onRemoveRecord(rec.targetUid) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("call_privacy_remove_${rec.targetUid}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = if (isPersian) "حذف" else "Remove",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            TextButton(
                onClick = onTogglePicker,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(addButtonTag),
            ) {
                Icon(
                    imageVector = if (isPickerOpen) Icons.Default.Close else Icons.Default.Add,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isPickerOpen) {
                        if (isPersian) "بستن لیست دوستان" else "Hide Friend Picker"
                    } else {
                        addLabel
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                )
            }

            AnimatedVisibility(visible = isPickerOpen) {
                if (availableFriends.isEmpty()) {
                    Text(
                        text = if (isPersian) {
                            "دوست دیگری برای افزودن در لیست نیست."
                        } else {
                            "No additional friends available to add."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        availableFriends.forEach { friend ->
                            Surface(
                                onClick = { onPickFriend(friend) },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("call_privacy_pick_${friend.uid}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    PixelAvatarMedallion(
                                        avatarId = friend.avatarId,
                                        ringColor = BurnishedGold,
                                        size = 32.dp,
                                    )
                                    Text(
                                        text = friend.displayName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

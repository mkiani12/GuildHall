package com.example.hub

import com.example.core.theme.HubPalette
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.GuildMusicTrack
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.AppThemeMode
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.ui.rememberMicrophonePermissionGate
import com.example.core.ui.rememberNearbyPermissionGate
import com.example.core.update.GitHubReleaseInfo
import com.example.core.update.GitHubUpdateManager
import com.example.core.update.UpdateCheckState
import kotlin.math.roundToInt

/**
 * Centralized GuildHall [SettingsScreen] consolidating:
 * - Audio Manager for Background Music Track selection & volume + Sound Effects (SFX) switch
 * - Haptics toggle switch
 * - Theme toggle switch (Dark / Light mode) + System Default preset
 * - Locale Selection Dropdown (System / English / Persian)
 * - GitHub Release Updates (mkiani12/GuildHall) with 'Check for Updates' button
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    appLanguage: AppLanguage,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    musicTrack: GuildMusicTrack,
    musicVolume: Float,
    currentVersion: String,
    updateCheckState: UpdateCheckState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetHapticsEnabled: (Boolean) -> Unit,
    onSelectMusicTrack: (GuildMusicTrack) -> Unit,
    onChangeMusicVolume: (Float) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateDownload: (GitHubReleaseInfo) -> Unit,
    isSignedIn: Boolean = false,
    callPrivacySummary: String = "",
    onOpenCallPrivacy: () -> Unit = {},
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val fa = strings.isPersian
    val systemIsDark = isSystemInDarkTheme()
    val isDarkActive = themeMode.isDark(systemIsDark)
    var localeDropdownExpanded by remember { mutableStateOf(false) }
    val micPermissionGate = rememberMicrophonePermissionGate()
    val nearbyPermissionGate = rememberNearbyPermissionGate(autoPromptOnEnter = false)

    val localeDisplayName = when (appLanguage) {
        AppLanguage.SYSTEM -> if (fa) "زبان سیستم (خودکار)" else "System Default"
        AppLanguage.ENGLISH -> "English"
        AppLanguage.PERSIAN -> "فارسی (Persian)"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = if (fa) "تنظیمات گیلدهال" else "GuildHall Settings",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onBack()
                        },
                        modifier = Modifier.testTag("settings_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (fa) "بازگشت" else "Back",
                            tint = IvoryCardSurface,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = HubPalette.Mahogany_FF281614,
                    titleContentColor = IvoryCardSurface,
                ),
            )
        },
        modifier = Modifier.testTag("guildhall_settings_screen"),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1. AUDIO MANAGER & HAPTICS SECTION
                SettingsSectionCard(
                    title = if (fa) "مدیریت صدا و موسیقی" else "Audio Manager & Haptics",
                    subtitle = if (fa) "انتخاب موسیقی پس‌زمینه، جلوه‌های صوتی و لرزش لمسی" else "Background music track selector, tabletop SFX, and haptics",
                    icon = Icons.Default.MusicNote,
                ) {
                    Text(
                        text = if (fa) "آهنگ پس‌زمینه" else "Background Music Track",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GuildMusicTrack.entries.forEach { track ->
                            val selected = track == musicTrack
                            val trackTitle = if (fa) track.titleFa else track.titleEn
                            val trackSub = if (fa) track.subtitleFa else track.subtitleEn
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    onSelectMusicTrack(track)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.6.dp else 1.dp,
                                    color = if (selected) BurnishedGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .testTag("settings_music_track_${track.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) BurnishedGold.copy(alpha = 0.24f)
                                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                track == GuildMusicTrack.OFF -> Icons.Default.MusicOff
                                                selected -> Icons.Default.GraphicEq
                                                else -> Icons.Default.MusicNote
                                            },
                                            contentDescription = trackTitle,
                                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = trackTitle,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = trackSub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = ImperialJade,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (musicTrack != GuildMusicTrack.OFF) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (fa) "بلندی موسیقی" else "Music Volume",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${strings.digits((musicVolume * 100f).roundToInt())}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = musicVolume,
                            onValueChange = onChangeMusicVolume,
                            valueRange = 0.05f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = BurnishedGold,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_music_volume_slider"),
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Spacer(Modifier.height(10.dp))

                    SettingsToggleRow(
                        icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        title = if (fa) "جلوه‌های صوتی بازی" else "Sound Effects (SFX)",
                        subtitle = if (fa) "صدای تاس، چیدن مهره، سکه و معامله" else "Dice rolls, tile clacks, coins & battle cues",
                        checked = soundEnabled,
                        onCheckedChange = { enabled ->
                            onSetSoundEnabled(enabled)
                            haptics.cardTap()
                        },
                        switchTestTag = "settings_sfx_switch",
                    )

                    Spacer(Modifier.height(8.dp))

                    SettingsToggleRow(
                        icon = Icons.Default.Vibration,
                        title = if (fa) "بازخورد لمسی (لرزش)" else "Haptic Feedback",
                        subtitle = if (fa) "لرزش ملایم هنگام لمس مهره‌ها و پرتاب تاس" else "Tactile vibration for dice, taps & placement",
                        checked = hapticsEnabled,
                        onCheckedChange = { enabled ->
                            onSetHapticsEnabled(enabled)
                        },
                        switchTestTag = "settings_haptics_switch",
                    )
                }

                // 1b. VOICE & CALL PRIVACY SECTION
                SettingsSectionCard(
                    title = if (fa) "تماس صوتی و حریم خصوصی" else "Voice & Call Privacy",
                    subtitle = if (fa) {
                        "مدیریت چه کسانی می‌توانند تماس بگیرند، لیست استثناها و مزاحم نشوید در بازی"
                    } else {
                        "Telegram-style call permissions, call-ban list without blocking, and In-Match DND"
                    },
                    icon = Icons.Default.Security,
                ) {
                    if (isSignedIn) {
                        if (callPrivacySummary.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ImperialJade.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, ImperialJade.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = callPrivacySummary,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                        Button(
                            onClick = {
                                haptics.cardTap()
                                onOpenCallPrivacy()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_open_call_privacy_btn"),
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (fa) "مدیریت حریم خصوصی تماس‌ها" else "Manage Call Privacy",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = IvoryCardSurface,
                            )
                        }
                    } else {
                        Text(
                            text = if (fa) {
                                "برای مدیریت تماس‌های صوتی آنلاین دوستان، از بخش دوستان با حساب گوگل وارد شوید."
                            } else {
                                "Sign in with Google in Friends Hub to manage direct online friend call privacy."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // 2. THEME & LOCALE SECTION
                SettingsSectionCard(
                    title = if (fa) "ظاهر و زبان" else "Appearance & Locale",
                    subtitle = if (fa) "حالت تاریک/روشن و زبان برنامه را مدیریت کنید" else "Switch Dark/Light mode and select interface locale",
                    icon = Icons.Default.Palette,
                ) {
                    // Direct Dark/Light Mode Switch
                    SettingsToggleRow(
                        icon = if (isDarkActive) Icons.Default.DarkMode else Icons.Default.LightMode,
                        title = if (fa) "حالت تاریک (Dark Mode)" else "Dark Mode",
                        subtitle = when (themeMode) {
                            AppThemeMode.SYSTEM -> if (fa) "هماهنگ با سیستم" else "Following system appearance"
                            AppThemeMode.DARK -> if (fa) "پوسته شبانه چوب و طلا فعال است" else "Obsidian & brass dark theme active"
                            AppThemeMode.LIGHT -> if (fa) "پوسته روشن کاغذی فعال است" else "Warm parchment light theme active"
                        },
                        checked = isDarkActive,
                        onCheckedChange = { wantDark ->
                            haptics.cardTap()
                            onSelectThemeMode(if (wantDark) AppThemeMode.DARK else AppThemeMode.LIGHT)
                        },
                        switchTestTag = "settings_dark_mode_switch",
                    )

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SettingsChoiceChip(
                            label = if (fa) "خودکار" else "System",
                            icon = Icons.Default.BrightnessAuto,
                            selected = themeMode == AppThemeMode.SYSTEM,
                            onClick = {
                                haptics.cardTap()
                                onSelectThemeMode(AppThemeMode.SYSTEM)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_theme_system"),
                        )
                        SettingsChoiceChip(
                            label = if (fa) "روشن" else "Light",
                            icon = Icons.Default.LightMode,
                            selected = themeMode == AppThemeMode.LIGHT,
                            onClick = {
                                haptics.cardTap()
                                onSelectThemeMode(AppThemeMode.LIGHT)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_theme_light"),
                        )
                        SettingsChoiceChip(
                            label = if (fa) "تاریک" else "Dark",
                            icon = Icons.Default.DarkMode,
                            selected = themeMode == AppThemeMode.DARK,
                            onClick = {
                                haptics.cardTap()
                                onSelectThemeMode(AppThemeMode.DARK)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_theme_dark"),
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Spacer(Modifier.height(12.dp))

                    // Locale Selection Dropdown
                    Text(
                        text = if (fa) "زبان برنامه (Locale)" else "Language / Locale",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))

                    ExposedDropdownMenuBox(
                        expanded = localeDropdownExpanded,
                        onExpandedChange = { localeDropdownExpanded = !localeDropdownExpanded },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = localeDisplayName,
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = localeDropdownExpanded)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("settings_locale_dropdown"),
                        )
                        ExposedDropdownMenu(
                            expanded = localeDropdownExpanded,
                            onDismissRequest = { localeDropdownExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (fa) "زبان سیستم (خودکار)" else "System Default") },
                                onClick = {
                                    haptics.cardTap()
                                    onSelectLanguage(AppLanguage.SYSTEM)
                                    localeDropdownExpanded = false
                                },
                                modifier = Modifier.testTag("settings_locale_option_system"),
                            )
                            DropdownMenuItem(
                                text = { Text("English") },
                                onClick = {
                                    haptics.cardTap()
                                    onSelectLanguage(AppLanguage.ENGLISH)
                                    localeDropdownExpanded = false
                                },
                                modifier = Modifier.testTag("settings_locale_option_english"),
                            )
                            DropdownMenuItem(
                                text = { Text("فارسی (Persian)") },
                                onClick = {
                                    haptics.cardTap()
                                    onSelectLanguage(AppLanguage.PERSIAN)
                                    localeDropdownExpanded = false
                                },
                                modifier = Modifier.testTag("settings_locale_option_persian"),
                            )
                        }
                    }
                }

                // 2.5 APP PERMISSIONS SECTION (MICROPHONE & NEARBY DEVICES)
                SettingsSectionCard(
                    title = if (fa) "دسترسی‌های برنامه" else "App Permissions",
                    subtitle = if (fa) "مدیریت مجوز میکروفون و دستگاه‌های نزدیک برای بازی و چت محلی" else "Grant Microphone and Nearby Devices access for voice chat and offline P2P tables",
                    icon = Icons.Default.Security,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsPermissionRow(
                            icon = Icons.Default.Mic,
                            title = if (fa) "میکروفون (چت صوتی و تماس)" else "Microphone (Voice Chat & Calls)",
                            subtitle = when {
                                micPermissionGate.hasPermission && fa -> "فعال — آماده گفت‌وگوی صوتی"
                                micPermissionGate.hasPermission -> "Granted — ready for Walkie-Talkie & calls"
                                micPermissionGate.isPermanentlyDenied && fa -> "مسدود در تنظیمات اندروید"
                                micPermissionGate.isPermanentlyDenied -> "Blocked in Android Settings"
                                fa -> "غیرفعال — برای صحبت نیاز به مجوز است"
                                else -> "Not granted — needed to talk in matches & calls"
                            },
                            granted = micPermissionGate.hasPermission,
                            actionLabel = when {
                                micPermissionGate.isPermanentlyDenied && fa -> "تنظیمات"
                                micPermissionGate.isPermanentlyDenied -> "Settings"
                                fa -> "اجازه"
                                else -> "Grant"
                            },
                            isPersian = fa,
                            actionTestTag = "settings_grant_mic_permission_btn",
                            onAction = {
                                haptics.cardTap()
                                micPermissionGate.requestPermission()
                            },
                        )

                        SettingsPermissionRow(
                            icon = Icons.Default.BluetoothConnected,
                            title = if (fa) "دستگاه‌های نزدیک و بلوتوث" else "Nearby Devices & Bluetooth",
                            subtitle = when {
                                nearbyPermissionGate.hasPermissions && fa -> "فعال — آماده میزبانی و جستجوی میز محلی"
                                nearbyPermissionGate.hasPermissions -> "Granted — ready to host or join local tables"
                                nearbyPermissionGate.isPermanentlyDenied && fa -> "مسدود در تنظیمات اندروید"
                                nearbyPermissionGate.isPermanentlyDenied -> "Blocked in Android Settings"
                                fa -> "غیرفعال — برای بازی محلی بدون اینترنت لازم است"
                                else -> "Not granted — required for offline Nearby tables"
                            },
                            granted = nearbyPermissionGate.hasPermissions,
                            actionLabel = when {
                                nearbyPermissionGate.isPermanentlyDenied && fa -> "تنظیمات"
                                nearbyPermissionGate.isPermanentlyDenied -> "Settings"
                                fa -> "اجازه"
                                else -> "Grant"
                            },
                            isPersian = fa,
                            actionTestTag = "settings_grant_nearby_permission_btn",
                            onAction = {
                                haptics.cardTap()
                                nearbyPermissionGate.requestOrOpenSettings()
                            },
                        )
                    }
                }

                // 3. GITHUB RELEASE UPDATES SECTION
                SettingsSectionCard(
                    title = if (fa) "به‌روزرسانی برنامه" else "App Updates",
                    subtitle = if (fa) "بررسی آخرین نسخه از مخزن گیت‌هاب mkiani12/GuildHall" else "Checks latest GitHub API v3 releases from mkiani12/GuildHall",
                    icon = Icons.Default.SystemUpdate,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (fa) "نسخه فعلی" else "Installed Version",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "v$currentVersion",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("settings_current_version"),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = "${GitHubUpdateManager.REPO_OWNER}/${GitHubUpdateManager.REPO_NAME}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    UpdateStatusCard(
                        state = updateCheckState,
                        isPersian = fa,
                        onOpenUpdateDownload = onOpenUpdateDownload,
                    )

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            haptics.cardTap()
                            onCheckForUpdates()
                        },
                        enabled = updateCheckState !is UpdateCheckState.Checking,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = IvoryCardSurface,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("settings_check_updates_btn"),
                    ) {
                        if (updateCheckState is UpdateCheckState.Checking) {
                            CircularProgressIndicator(
                                color = IvoryCardSurface,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (fa) "در حال بررسی گیت‌هاب..." else "Checking GitHub Releases...",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (fa) "بررسی برای نسخه جدید" else "Check for Updates",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/** Alias preserving compatibility with existing navigation call sites. */
@Composable
fun GuildHallSettingsScreen(
    appLanguage: AppLanguage,
    themeMode: AppThemeMode,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    musicTrack: GuildMusicTrack,
    musicVolume: Float,
    currentVersion: String,
    updateCheckState: UpdateCheckState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetHapticsEnabled: (Boolean) -> Unit,
    onSelectMusicTrack: (GuildMusicTrack) -> Unit,
    onChangeMusicVolume: (Float) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateDownload: (GitHubReleaseInfo) -> Unit,
    onBack: () -> Unit,
) = SettingsScreen(
    appLanguage = appLanguage,
    themeMode = themeMode,
    soundEnabled = soundEnabled,
    hapticsEnabled = hapticsEnabled,
    musicTrack = musicTrack,
    musicVolume = musicVolume,
    currentVersion = currentVersion,
    updateCheckState = updateCheckState,
    onSelectLanguage = onSelectLanguage,
    onSelectThemeMode = onSelectThemeMode,
    onSetSoundEnabled = onSetSoundEnabled,
    onSetHapticsEnabled = onSetHapticsEnabled,
    onSelectMusicTrack = onSelectMusicTrack,
    onChangeMusicVolume = onChangeMusicVolume,
    onCheckForUpdates = onCheckForUpdates,
    onOpenUpdateDownload = onOpenUpdateDownload,
    onBack = onBack,
)

@Composable
private fun SettingsPermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    isPersian: Boolean,
    actionTestTag: String,
    onAction: () -> Unit,
) {
    val accent = if (granted) ImperialJade else LacquerRed
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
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
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (granted) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ImperialJade.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ImperialJade.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = if (isPersian) "فعال" else "Allowed",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ImperialJade,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            } else {
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LacquerRed,
                        contentColor = IvoryCardSurface,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(actionTestTag),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateStatusCard(
    state: UpdateCheckState,
    isPersian: Boolean,
    onOpenUpdateDownload: (GitHubReleaseInfo) -> Unit,
) {
    when (state) {
        UpdateCheckState.Idle -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (isPersian) {
                        "برنامه هنگام اجرا به‌صورت خودکار آخرین نسخه گیت‌هاب را بررسی می‌کند."
                    } else {
                        "GuildHall checks for new GitHub releases automatically on launch."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        UpdateCheckState.Checking -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (isPersian) "در حال اتصال به GitHub..." else "Contacting GitHub Releases API...",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }

        is UpdateCheckState.UpToDate -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ImperialJade.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ImperialJade.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_update_status_uptodate"),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = ImperialJade,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (isPersian) {
                            "شما آخرین نسخه (${state.latestTag}) را نصب دارید."
                        } else {
                            "You are up to date (${state.latestTag})."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        is UpdateCheckState.NoReleasesYet -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_update_status_none"),
            ) {
                Text(
                    text = if (isPersian) {
                        "هنوز نسخه منتشرشده عمومی در مخزن mkiani12/GuildHall یافت نشد. به‌محض انتشار، اینجا نمایش داده می‌شود."
                    } else {
                        "No public GitHub releases are published on mkiani12/GuildHall yet. New tags will appear here automatically."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        is UpdateCheckState.UpdateAvailable -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = LacquerRed.copy(alpha = 0.12f),
                border = BorderStroke(1.4.dp, LacquerRed.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_update_status_available"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.NewReleases,
                            contentDescription = null,
                            tint = LacquerRed,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = if (isPersian) {
                                "نسخه جدید موجود است: ${state.release.tagName}"
                            } else {
                                "New Release Available: ${state.release.tagName}"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (state.release.releaseNotes.isNotBlank()) {
                        Text(
                            text = state.release.releaseNotes.take(220),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = { onOpenUpdateDownload(state.release) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ImperialJade,
                            contentColor = IvoryCardSurface,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_open_update_dialog_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isPersian) "به‌روزرسانی به ${state.release.tagName}" else "Update to ${state.release.tagName}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }

        is UpdateCheckState.Error -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_update_status_error"),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }
    }
}

/**
 * Play-safe user-decision [UpdateAvailableDialog] shown automatically on startup when a newer
 * GitHub release is detected (unless skipped) or when opened from Settings.
 */
@Composable
fun UpdateAvailableDialog(
    currentVersion: String,
    release: GitHubReleaseInfo,
    onConfirmUpdate: (GitHubReleaseInfo) -> Unit,
    onLater: () -> Unit,
    onSkipVersion: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val fa = strings.isPersian
    val haptics = rememberBoardHaptics()

    AlertDialog(
        onDismissRequest = onLater,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(BurnishedGoldBright.copy(alpha = 0.35f), LacquerRed.copy(alpha = 0.18f))
                        )
                    )
                    .border(1.5.dp, BurnishedGold, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (fa) "نسخه جدید گیلدهال آماده است!" else "New GuildHall Update Ready!",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "v$currentVersion  →  ${release.tagName}",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = ImperialJade,
                    ),
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (release.releaseName.isNotBlank() && release.releaseName != release.tagName) {
                    Text(
                        text = release.releaseName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = release.releaseNotes.ifBlank {
                        if (fa) {
                            "بهبودهای عملکرد، طراحی و امکانات جدید در این نسخه گیت‌هاب منتشر شده است."
                        } else {
                            "Performance, tabletop UX polish, and new features are available in this GitHub release."
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!release.apkAssetName.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = release.apkAssetName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Text(
                    text = if (fa) {
                        "با زدن دکمه «به‌روزرسانی»، صفحه رسمی دانلود گیت‌هاب در مرورگر شما باز می‌شود."
                    } else {
                        "Tapping Update Now opens the official GitHub release download in your browser."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    haptics.milestoneConfirm()
                    onConfirmUpdate(release)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ImperialJade,
                    contentColor = IvoryCardSurface,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("github_update_confirm_btn"),
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (fa) "به‌روزرسانی" else "Update Now",
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        haptics.cardTap()
                        onSkipVersion(release.tagName)
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("github_update_skip_btn"),
                ) {
                    Text(
                        text = if (fa) "نادیده بگیر" else "Skip",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        onLater()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("github_update_later_btn"),
                ) {
                    Text(text = if (fa) "بعداً" else "Later")
                }
            }
        },
        modifier = Modifier.testTag("github_update_dialog"),
    )
}

/** Alias preserving compatibility with existing call sites. */
@Composable
fun GitHubUpdateAvailableDialog(
    currentVersion: String,
    release: GitHubReleaseInfo,
    onConfirmUpdate: (GitHubReleaseInfo) -> Unit,
    onLater: () -> Unit,
    onSkipVersion: (String) -> Unit,
) = UpdateAvailableDialog(
    currentVersion = currentVersion,
    release = release,
    onConfirmUpdate = onConfirmUpdate,
    onLater = onLater,
    onSkipVersion = onSkipVersion,
)

@Composable
private fun SettingsSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = IvoryCardSurface,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.testTag(switchTestTag),
        )
    }
}

@Composable
private fun SettingsChoiceChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) BurnishedGoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        ),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) IvoryCardSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                ),
                color = if (selected) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

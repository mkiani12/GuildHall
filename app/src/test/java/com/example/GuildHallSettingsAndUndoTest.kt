package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.core.audio.GuildMusicTrack
import com.example.core.i18n.AppLanguage
import com.example.core.theme.AppThemeMode
import com.example.core.theme.GuildHallTheme
import com.example.core.update.GitHubReleaseInfo
import com.example.core.update.UpdateCheckState
import com.example.hub.SettingsScreen
import com.example.hub.UpdateAvailableDialog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GuildHallSettingsAndUndoTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `SettingsScreen renders and toggles haptics, dark mode, locale dropdown, music track, and update check`() {
        var language by mutableStateOf(AppLanguage.ENGLISH)
        var themeMode by mutableStateOf(AppThemeMode.LIGHT)
        var soundEnabled by mutableStateOf(true)
        var hapticsEnabled by mutableStateOf(true)
        var musicTrack by mutableStateOf(GuildMusicTrack.OFF)
        var musicVolume by mutableFloatStateOf(0.55f)
        var checkUpdatesClicks = 0

        composeRule.setContent {
            GuildHallTheme(isPersian = language == AppLanguage.PERSIAN, darkTheme = themeMode == AppThemeMode.DARK) {
                SettingsScreen(
                    appLanguage = language,
                    themeMode = themeMode,
                    soundEnabled = soundEnabled,
                    hapticsEnabled = hapticsEnabled,
                    musicTrack = musicTrack,
                    musicVolume = musicVolume,
                    currentVersion = "1.0.0",
                    updateCheckState = UpdateCheckState.Idle,
                    onSelectLanguage = { language = it },
                    onSelectThemeMode = { themeMode = it },
                    onSetSoundEnabled = { soundEnabled = it },
                    onSetHapticsEnabled = { hapticsEnabled = it },
                    onSelectMusicTrack = { musicTrack = it },
                    onChangeMusicVolume = { musicVolume = it },
                    onCheckForUpdates = { checkUpdatesClicks++ },
                    onOpenUpdateDownload = {},
                    onBack = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_music_track_tavern_lute").performScrollTo().performClick()
        assertEquals(GuildMusicTrack.TAVERN_LUTE, musicTrack)
        composeRule.onNodeWithTag("settings_music_volume_slider").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("settings_haptics_switch").performScrollTo().performClick()
        assertFalse(hapticsEnabled)

        composeRule.onNodeWithTag("settings_dark_mode_switch").performScrollTo().performClick()
        assertEquals(AppThemeMode.DARK, themeMode)

        composeRule.onNodeWithTag("settings_locale_dropdown").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_locale_option_persian").performClick()
        assertEquals(AppLanguage.PERSIAN, language)

        composeRule.onNodeWithTag("settings_check_updates_btn").performScrollTo().performClick()
        assertEquals(1, checkUpdatesClicks)
    }

    @Test
    fun `UpdateAvailableDialog displays release metadata and triggers user decision callbacks`() {
        var confirmedTag: String? = null
        var skippedTag: String? = null
        var laterClicked = false
        val release = GitHubReleaseInfo(
            tagName = "v1.5.0",
            releaseName = "GuildHall v1.5.0",
            releaseNotes = "Major tabletop update!",
            htmlUrl = "https://github.com/mkiani12/GuildHall/releases/tag/v1.5.0",
            apkDownloadUrl = "https://github.com/mkiani12/GuildHall/releases/download/v1.5.0/GuildHall.apk",
            apkAssetName = "GuildHall.apk",
            publishedAt = "2026-11-30T12:00:00Z",
        )

        composeRule.setContent {
            GuildHallTheme {
                UpdateAvailableDialog(
                    currentVersion = "1.0.0",
                    release = release,
                    onConfirmUpdate = { confirmedTag = it.tagName },
                    onLater = { laterClicked = true },
                    onSkipVersion = { skippedTag = it },
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("github_update_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("github_update_confirm_btn").performClick()
        assertEquals("v1.5.0", confirmedTag)

        composeRule.onNodeWithTag("github_update_later_btn").performClick()
        assertTrue(laterClicked)

        composeRule.onNodeWithTag("github_update_skip_btn").performClick()
        assertEquals("v1.5.0", skippedTag)
    }
}

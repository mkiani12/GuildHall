package com.example.core.ui

import android.Manifest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.core.theme.GuildHallTheme
import com.example.core.voice.WalkieTalkieCommandSheet
import com.example.core.voice.WalkieUiState
import com.example.core.voice.WalkieStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GuildPermissionHelpersTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `isPermissionSetPermanentlyDenied distinguishes fresh install, first denial, and permanent denial`() {
        val perms = listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.NEARBY_WIFI_DEVICES)

        // Fresh install: shouldShowRationale is false, but never denied previously -> NOT permanently denied
        assertFalse(
            isPermissionSetPermanentlyDenied(
                ungrantedPermissions = perms,
                wasDeniedPreviously = false,
                shouldShowRationale = { false },
            ),
        )

        // First denial: user can still be prompted again because rationale is true
        assertFalse(
            isPermissionSetPermanentlyDenied(
                ungrantedPermissions = perms,
                wasDeniedPreviously = true,
                shouldShowRationale = { true },
            ),
        )

        // Second denial / Don't ask again on at least one ungranted permission -> permanently denied
        assertTrue(
            isPermissionSetPermanentlyDenied(
                ungrantedPermissions = perms,
                wasDeniedPreviously = true,
                shouldShowRationale = { perm -> perm != Manifest.permission.NEARBY_WIFI_DEVICES },
            ),
        )

        // All granted (empty ungranted list) -> never permanently denied
        assertFalse(
            isPermissionSetPermanentlyDenied(
                ungrantedPermissions = emptyList(),
                wasDeniedPreviously = true,
                shouldShowRationale = { false },
            ),
        )
    }

    @Test
    fun `NearbyPermissionStatusBanner shows Grant button when askable and Open Settings when permanently denied`() {
        var grantClicks = 0
        val askableGate = NearbyPermissionGateState(
            hasPermissions = false,
            deniedNotice = false,
            isPermanentlyDenied = false,
            onRunWithPermissions = {},
            onRequestOrOpenSettings = { grantClicks++ },
            onOpenSettings = {},
        )

        composeRule.setContent {
            GuildHallTheme {
                NearbyPermissionStatusBanner(
                    gate = askableGate,
                    isPersian = false,
                    testTagPrefix = "test_nearby",
                )
            }
        }

        composeRule.onNodeWithTag("test_nearby_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("test_nearby_grant_btn").assertIsDisplayed().performClick()
        assertEquals(1, grantClicks)
    }

    @Test
    fun `NearbyPermissionStatusBanner switches to Open App Settings CTA when permanently denied`() {
        var settingsClicks = 0
        val blockedGate = NearbyPermissionGateState(
            hasPermissions = false,
            deniedNotice = true,
            isPermanentlyDenied = true,
            onRunWithPermissions = {},
            onRequestOrOpenSettings = { settingsClicks++ },
            onOpenSettings = { settingsClicks++ },
        )

        composeRule.setContent {
            GuildHallTheme {
                NearbyPermissionStatusBanner(
                    gate = blockedGate,
                    isPersian = true,
                    testTagPrefix = "test_blocked_nearby",
                )
            }
        }

        composeRule.onNodeWithTag("test_blocked_nearby_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("test_blocked_nearby_open_settings_btn").assertIsDisplayed().performClick()
        assertEquals(1, settingsClicks)
    }

    @Test
    fun `WalkieTalkieCommandSheet exposes Open Settings CTA when microphone is permanently denied`() {
        var openedSettings = 0
        var requestedMic = 0

        composeRule.setContent {
            GuildHallTheme {
                WalkieTalkieCommandSheet(
                    uiState = WalkieUiState(isSessionActive = true, isMenuOpen = true),
                    hasMicPermission = false,
                    strings = WalkieStrings(isPersian = false),
                    onDismiss = {},
                    onRequestMicPermission = { requestedMic++ },
                    onCallPeer = {},
                    onCancelOutgoingCall = {},
                    onHangUpPrivateCall = {},
                    onToggleMutePeer = {},
                    onToggleDeafen = {},
                    onToggleRadioSfx = {},
                    onChangeVoiceVolume = {},
                    onChangeMicBoost = {},
                    onToggleNoiseCancel = {},
                    isMicPermanentlyDenied = true,
                    isMicDeniedBefore = true,
                    onOpenAppSettings = { openedSettings++ },
                )
            }
        }

        composeRule.onNodeWithTag("walkie_mic_permission_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("walkie_open_mic_settings_button").assertIsDisplayed().performClick()
        assertEquals(1, openedSettings)
        assertEquals(0, requestedMic)
    }

    @Test
    fun `All 12 games Nearby lobbies wire shared rememberNearbyPermissionGate and NearbyPermissionStatusBanner`() {
        val repoRoot = generateSequence(File(System.getProperty("user.dir") ?: ".")) { it.parentFile }
            .firstOrNull { File(it, "settings.gradle.kts").exists() }
            ?: File(".")

        val nearbyLobbyFiles = listOf(
            "app/src/main/java/com/example/games/chinatown/ui/screens/ChinatownLobbyScreens.kt",
            "app/src/main/java/com/example/games/risk/ui/screens/RiskLobbiesAndTutorialScreens.kt",
            "app/src/main/java/com/example/games/mars/ui/screens/MarsLobbiesAndTutorialScreens.kt",
            "app/src/main/java/com/example/games/deadofwinter/ui/screens/DowLobbyScreens.kt",
            "app/src/main/java/com/example/games/shelem/ui/screens/ShelemLobbyScreens.kt",
            "app/src/main/java/com/example/games/hokm/ui/screens/HokmLobbyScreens.kt",
            "app/src/main/java/com/example/games/hearts/ui/screens/HeartsLobbyScreens.kt",
            "app/src/main/java/com/example/games/haftkhabis/ui/screens/HaftKhabisLobbyScreens.kt",
            "app/src/main/java/com/example/games/monopoly/ui/screens/MonopolyLobbyScreens.kt",
            "app/src/main/java/com/example/games/catan/ui/screens/CatanLobbyScreens.kt",
            "app/src/main/java/com/example/games/wingspan/ui/screens/WingspanNearbyLobbyScreen.kt",
            "app/src/main/java/com/example/games/powergrid/ui/screens/PowerGridLobbyScreens.kt",
        )

        nearbyLobbyFiles.forEach { relPath ->
            val src = File(repoRoot, relPath).readText()
            assertTrue("$relPath must use rememberNearbyPermissionGate()", src.contains("rememberNearbyPermissionGate("))
            assertTrue("$relPath must render NearbyPermissionStatusBanner", src.contains("NearbyPermissionStatusBanner("))
            assertTrue("$relPath must gate Nearby actions via runWithPermissions", src.contains(".runWithPermissions"))
        }
    }
}

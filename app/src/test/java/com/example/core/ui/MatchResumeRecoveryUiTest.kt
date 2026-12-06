package com.example.core.ui

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.achievements.LocalAchievementState
import com.example.core.registry.GameCatalog
import com.example.core.storage.SavedLocalMatchSummary
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.ui.screens.MatchWorkspaceScreen
import com.example.games.chinatown.viewmodel.RoomChatUiState
import com.example.games.chinatown.viewmodel.SessionUiState
import com.example.games.mars.ui.screens.MarsMatchWorkspaceScreen
import com.example.games.mars.viewmodel.MarsSessionViewModel
import com.example.games.mars.viewmodel.MarsUiState
import com.example.games.risk.ui.screens.RiskMatchWorkspaceScreen
import com.example.games.risk.viewmodel.RiskUiState
import com.example.hub.GameLauncherScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class MatchResumeRecoveryUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleSummary(gameId: String, progressEn: String, progressFa: String) = SavedLocalMatchSummary(
        gameId = gameId,
        sessionId = "saved_$gameId",
        playMode = "PASS_AND_PLAY",
        viewingPlayerId = "p1",
        playerNames = listOf("Aria", "Kian"),
        playerCount = 2,
        progressEn = progressEn,
        progressFa = progressFa,
        savedAtEpochMs = 1_700_000_000_000L,
    )

    @Test
    fun marsNullStateShowsRecoveryOverlayInsteadOfStuckTelemetryLoading() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val marsVm = MarsSessionViewModel(app)
        var resumed = 0
        var restarted = 0
        var exited = 0

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                MarsMatchWorkspaceScreen(
                    uiState = MarsUiState(matchState = null),
                    viewModel = marsVm,
                    savedLocalMatch = sampleSummary(GameCatalog.MARS_ID, "Gen 4 · Actions", "نسل ۴ · اقدامات"),
                    onResumeSavedMatch = { resumed++ },
                    onRestartLocalMatch = { restarted++ },
                    onExitToHub = { exited++ },
                )
            }
        }

        composeTestRule.onNodeWithTag("match_recovery_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithText("Initializing Tharsis Telemetry...", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("recovery_resume_btn").performClick()
        composeTestRule.onNodeWithTag("recovery_restart_btn").performClick()
        composeTestRule.onNodeWithTag("recovery_hub_btn").performClick()

        assertEquals(1, resumed)
        assertEquals(1, restarted)
        assertEquals(1, exited)
    }

    @Test
    fun riskNullStateShowsRecoveryOverlayWithWorkingButtons() {
        var resumed = 0
        var restarted = 0
        var exited = 0

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                RiskMatchWorkspaceScreen(
                    uiState = RiskUiState(gameState = null),
                    soundEnabled = true,
                    roomChatState = RoomChatUiState(),
                    onToggleSound = {},
                    onTerritoryTapped = {},
                    onSetDeployBatch = {},
                    onUndoLastReinforce = {},
                    onUndoAllReinforce = {},
                    onConfirmReinforce = {},
                    onDismissBattleAnimation = {},
                    onSelectAttackDice = {},
                    onRollAttack = {},
                    onAutoBlitz = {},
                    onConfirmOccupy = {},
                    onEndAttack = {},
                    onConfirmFortify = {},
                    onSkipFortify = {},
                    onToggleCardSelection = {},
                    onAutoPickCardSet = {},
                    onConfirmTradeCards = {},
                    onSetCardsSheetOpen = {},
                    onSetMissionDialogOpen = {},
                    onSetRulesDialogOpen = {},
                    onToggleBattleLog = {},
                    onRevealPrivacyCurtain = {},
                    onClearSelection = {},
                    onSendRoomChat = {},
                    onSetRoomChatOpen = {},
                    onClearRoomChatError = {},
                    onRematchPassAndPlay = {},
                    savedLocalMatch = sampleSummary(GameCatalog.RISK_ID, "Turn 6 · Attack", "نوبت ۶ · حمله"),
                    onResumeSavedMatch = { resumed++ },
                    onRestartLocalMatch = { restarted++ },
                    onExitToHub = { exited++ },
                )
            }
        }

        composeTestRule.onNodeWithTag("match_recovery_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("recovery_resume_btn").performClick()
        composeTestRule.onNodeWithTag("recovery_restart_btn").performClick()
        composeTestRule.onNodeWithTag("recovery_hub_btn").performClick()

        assertEquals(1, resumed)
        assertEquals(1, restarted)
        assertEquals(1, exited)
    }

    @Test
    fun chinatownNullStateShowsRecoveryOverlayInsteadOfBlankScreen() {
        var resumed = 0
        var restarted = 0
        var exited = 0

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                MatchWorkspaceScreen(
                    uiState = SessionUiState(gameState = null),
                    soundEnabled = true,
                    canReplaceWithBot = true,
                    onToggleSound = {},
                    onFocusBlock = {},
                    onLotTapped = {},
                    onToggleKeepLot = {},
                    onConfirmKeepLots = {},
                    onDrawShops = {},
                    onSelectShopToBuild = {},
                    onUpdateTradeDraft = {},
                    onSendTradeOffer = {},
                    onRespondTradeOffer = { _, _ -> },
                    onCounterTradeOffer = {},
                    onToggleDoneTrading = {},
                    onToggleDoneBuilding = {},
                    onAdvanceIncome = {},
                    onRevealPrivacyCurtain = {},
                    onSwitchPassAndPlayPlayer = {},
                    onReplacePlayerWithBot = {},
                    onDismissEndGameAwards = {},
                    onReplayEndGameAwards = {},
                    onClearBanner = {},
                    onRematchPassAndPlay = {},
                    savedLocalMatch = sampleSummary(GameCatalog.CHINATOWN_ID, "Year 4/6 · Trade Desk", "سال ۴ از ۶ · میز مذاکره"),
                    onResumeSavedMatch = { resumed++ },
                    onRestartLocalMatch = { restarted++ },
                    onExitToHub = { exited++ },
                )
            }
        }

        composeTestRule.onNodeWithTag("match_recovery_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("recovery_resume_btn").performClick()
        composeTestRule.onNodeWithTag("recovery_restart_btn").performClick()
        composeTestRule.onNodeWithTag("recovery_hub_btn").performClick()

        assertEquals(1, resumed)
        assertEquals(1, restarted)
        assertEquals(1, exited)
    }

    @Test
    fun gameLauncherShowsSavedBannerAndOpensResumeOrRestartDialogOnPassAndPlay() {
        val marsGame = GameCatalog.gameById(GameCatalog.MARS_ID)!!
        val savedMars = sampleSummary(GameCatalog.MARS_ID, "Gen 8 · Actions", "نسل ۸ · اقدامات")
        var resumeCalls = 0
        var restartCalls = 0

        composeTestRule.setContent {
            GuildHallTheme(isPersian = false, darkTheme = true) {
                GameLauncherScreen(
                    game = marsGame,
                    displayName = "Aria",
                    avatarId = 1,
                    achievementState = LocalAchievementState(),
                    onSaveProfile = { _, _ -> },
                    onSelectPlayMode = {},
                    onOpenTutorial = {},
                    onBack = {},
                    savedLocalMatch = savedMars,
                    onResumeSavedMatch = { resumeCalls++ },
                    onRestartSavedMatch = { restartCalls++ },
                )
            }
        }

        composeTestRule.onNodeWithTag("saved_local_match_banner_${GameCatalog.MARS_ID}").assertIsDisplayed()

        // Tapping Pass & Play opens Resume or Restart dialog
        composeTestRule.onNodeWithTag("mode_pass_and_play_card").performClick()
        composeTestRule.onNodeWithTag("resume_or_restart_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Resume Match").performClick()
        assertEquals(1, resumeCalls)

        // Open dialog again and tap Restart
        composeTestRule.onNodeWithTag("mode_pass_and_play_card").performClick()
        composeTestRule.onNodeWithTag("restart_new_match_btn").performClick()
        assertEquals(1, restartCalls)
    }

    @Test
    fun resumeOrRestartDialogRendersPersianCopy() {
        val savedRisk = sampleSummary(GameCatalog.RISK_ID, "Turn 3 · Reinforce", "نوبت ۳ · اعزام نیرو")

        composeTestRule.setContent {
            GuildHallTheme(isPersian = true, darkTheme = false) {
                ResumeOrRestartMatchDialog(
                    gameTitle = "ریسک: فتح جهان",
                    summary = savedRisk,
                    isPersian = true,
                    onResume = {},
                    onRestart = {},
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithText("ادامه بازی قبلی").assertIsDisplayed()
        composeTestRule.onNodeWithText("شروع بازی جدید").assertIsDisplayed()
    }

    @Test
    fun recoveryOverlayReconnectingAndExpiredStatesProvideHubAndRestartActions() {
        var exited = 0

        composeTestRule.setContent {
            GuildHallTheme(isPersian = false, darkTheme = true) {
                MatchRecoveryOverlay(
                    gameId = GameCatalog.MARS_ID,
                    gameTitle = "Terraforming Mars",
                    savedLocalMatch = null,
                    isReconnectingOnline = true,
                    isPersian = false,
                    onResumeSavedMatch = {},
                    onRestartNewMatch = {},
                    onExitToHub = { exited++ },
                )
            }
        }

        composeTestRule.onNodeWithText("Reconnecting to online match...").assertIsDisplayed()
        composeTestRule.onNodeWithTag("recovery_hub_btn").performClick()
        assertEquals(1, exited)
    }

    @Test
    fun recoveryOverlayExpiredSessionShowsStartNewMatchAndHubButtons() {
        var restarted = 0
        var exited = 0

        composeTestRule.setContent {
            GuildHallTheme(isPersian = false, darkTheme = true) {
                MatchRecoveryOverlay(
                    gameId = GameCatalog.MARS_ID,
                    gameTitle = "Terraforming Mars",
                    savedLocalMatch = null,
                    isReconnectingOnline = false,
                    isPersian = false,
                    onResumeSavedMatch = {},
                    onRestartNewMatch = { restarted++ },
                    onExitToHub = { exited++ },
                )
            }
        }

        composeTestRule.onNodeWithText("Match session is no longer active").assertIsDisplayed()
        composeTestRule.onNodeWithTag("recovery_restart_btn").performClick()
        composeTestRule.onNodeWithTag("recovery_hub_btn").performClick()
        assertEquals(1, restarted)
        assertEquals(1, exited)
    }
}

package com.example.games.risk

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import com.example.core.theme.GuildHallTheme
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskMatchOptions
import com.example.games.risk.model.RiskTroopLimitMode
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.components.RiskMatchOptionsPanel
import com.example.games.risk.ui.components.RiskOptionsTagMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RiskMatchOptionsPanelUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun hostCanSwitchRevisedStaticSetupTroopLimitAndPreparationStage() {
        var options by mutableStateOf(RiskMatchOptions())
        var playerCount by mutableStateOf(4)

        composeRule.setContent {
            GuildHallTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    RiskMatchOptionsPanel(
                        options = options,
                        playerCount = playerCount,
                        strings = RiskStringBundle(isPersian = false),
                        isHostEditable = true,
                        onOptionsChanged = { options = it },
                    )
                }
            }
        }

        // Classic mode shows Auto/Manual setup tiles
        composeRule.onNodeWithTag("risk_options_summary_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("risk_setup_style_0").performScrollTo().assertIsDisplayed()

        // Switching to Revised 2008 reveals Balanced Random vs Static 2008 Setup
        composeRule.onNodeWithTag("risk_victory_mode_2").performScrollTo().performClick()
        assertEquals(RiskVictoryMode.REVISED_COMMAND_ROOM, options.victoryMode)
        composeRule.onNodeWithTag("risk_revised_setup_random").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("risk_revised_setup_static").performScrollTo().performClick()
        assertTrue(options.revisedStaticSetup)

        // 4 players -> count notice hidden; 2 or 6 players -> count notice shown
        composeRule.onNodeWithTag("risk_static_setup_count_note").assertDoesNotExist()
        playerCount = 2
        composeRule.onNodeWithTag("risk_static_setup_count_note").performScrollTo().assertIsDisplayed()
        playerCount = 4
        composeRule.onNodeWithTag("risk_static_setup_count_note").assertDoesNotExist()

        // Troop supply limit & prep toggle
        composeRule.onNodeWithTag("risk_troop_limit_${RiskTroopLimitMode.OFFICIAL_REVISED_80.name}")
            .performScrollTo()
            .performClick()
        assertEquals(RiskTroopLimitMode.OFFICIAL_REVISED_80, options.troopLimitMode)

        composeRule.onNodeWithTag("risk_troop_limit_${RiskTroopLimitMode.OFFICIAL_CLASSIC_180.name}")
            .performScrollTo()
            .performClick()
        assertEquals(RiskTroopLimitMode.OFFICIAL_CLASSIC_180, options.troopLimitMode)

        composeRule.onNodeWithTag("risk_prep_toggle_switch").performScrollTo().performClick()
        assertTrue(options.preparationStageEnabled)
    }

    @Test
    fun guestReadOnlyDisablesControlsAndDialogTagsPreserveLegacySelectors() {
        var latestOptions = RiskMatchOptions(
            victoryMode = RiskVictoryMode.REVISED_COMMAND_ROOM,
            revisedStaticSetup = true,
            troopLimitMode = RiskTroopLimitMode.OFFICIAL_REVISED_80,
            botDifficulty = RiskBotDifficulty.HARD,
            preparationStageEnabled = true,
        )

        composeRule.setContent {
            GuildHallTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    RiskMatchOptionsPanel(
                        options = latestOptions,
                        playerCount = 4,
                        strings = RiskStringBundle(isPersian = false),
                        isHostEditable = false,
                        onOptionsChanged = { latestOptions = it },
                        tagMode = RiskOptionsTagMode.ONLINE_LOUNGE,
                        prepSwitchTestTag = "online_prep_toggle_switch",
                    )
                }
            }
        }

        composeRule.onNodeWithTag("risk_online_victory_mode_${RiskVictoryMode.WORLD_DOMINATION.name}")
            .performScrollTo()
            .assertIsNotEnabled()
        composeRule.onNodeWithTag("risk_revised_setup_static").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("risk_troop_limit_${RiskTroopLimitMode.OFFICIAL_REVISED_80.name}")
            .performScrollTo()
            .assertIsNotEnabled()
        composeRule.onNodeWithTag("risk_online_bot_difficulty_${RiskBotDifficulty.HARD.name}")
            .performScrollTo()
            .assertIsNotEnabled()
        composeRule.onNodeWithTag("online_prep_toggle_switch").performScrollTo().assertIsNotEnabled()
    }
}

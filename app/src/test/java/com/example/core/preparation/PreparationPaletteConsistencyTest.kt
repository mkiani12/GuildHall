package com.example.core.preparation

import androidx.compose.ui.graphics.Color
import com.example.core.registry.GameCatalog
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.clanColor
import com.example.games.mars.viewmodel.MarsSessionViewModel
import com.example.games.risk.ui.RiskFactionColors
import com.example.games.risk.ui.RiskFactionNamesEn
import com.example.games.risk.ui.riskFactionColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

/**
 * The shared color draft swatches must be the exact colors each game paints for the same
 * `colorIndex` after the draft completes. Otherwise a commander picks a color and their in-game
 * pieces silently turn into a different color.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PreparationPaletteConsistencyTest {

    private fun assertColorEquals(expected: Color, actual: Color, label: String) {
        assertTrue("$label red mismatch", abs(expected.red - actual.red) < 0.002f)
        assertTrue("$label green mismatch", abs(expected.green - actual.green) < 0.002f)
        assertTrue("$label blue mismatch", abs(expected.blue - actual.blue) < 0.002f)
        assertTrue("$label alpha mismatch", abs(expected.alpha - actual.alpha) < 0.002f)
    }

    @Test
    fun riskDraftPaletteMatchesFactionColorsAndNames() {
        val palette = GamePreparationEngine.colorPaletteForGame(GameCatalog.RISK_ID)
        assertEquals(RiskFactionColors.size, palette.size)
        palette.forEachIndexed { idx, option ->
            assertEquals(idx, option.colorIndex)
            assertColorEquals(riskFactionColor(option.colorIndex), Color(option.colorHex), "Risk #$idx")
            assertEquals(RiskFactionNamesEn[option.colorIndex], option.nameEn)
        }
    }

    @Test
    fun marsDraftPaletteMatchesMarsSeatColors() {
        val palette = GamePreparationEngine.colorPaletteForGame(GameCatalog.MARS_ID)
        assertEquals(MarsSessionViewModel.SEAT_COLORS.size, palette.size)
        palette.forEachIndexed { idx, option ->
            assertEquals(idx, option.colorIndex)
            assertColorEquals(
                Color(MarsSessionViewModel.SEAT_COLORS[option.colorIndex]),
                Color(option.colorHex),
                "Mars #$idx",
            )
        }
    }

    @Test
    fun chinatownDraftPaletteMatchesClanColors() {
        val palette = GamePreparationEngine.colorPaletteForGame(GameCatalog.CHINATOWN_ID)
        assertEquals(5, palette.size)
        palette.forEachIndexed { idx, option ->
            assertEquals(idx, option.colorIndex)
            assertColorEquals(clanColor(option.colorIndex), Color(option.colorHex), "Chinatown #$idx")
        }
    }

    @Test
    fun deadOfWinterDraftPaletteMatchesStandeeColors() {
        val palette = GamePreparationEngine.colorPaletteForGame(GameCatalog.DEAD_OF_WINTER_ID)
        assertEquals(5, palette.size)
        palette.forEachIndexed { idx, option ->
            assertEquals(idx, option.colorIndex)
            assertColorEquals(
                DeadOfWinterPalette.standeeColor(option.colorIndex),
                Color(option.colorHex),
                "Dead of Winter #$idx",
            )
        }
    }
}

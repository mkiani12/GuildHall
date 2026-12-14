package com.example.games.deadofwinter

import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowColonyPhaseSequence
import com.example.games.deadofwinter.engine.DowColonyPhaseStep
import com.example.games.deadofwinter.model.DowColonyReport
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowColonyPhaseDriver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DowColonyPhaseDriverTest {

    private val en = DowStrings(isPersian = false)
    private val fa = DowStrings(isPersian = true)

    private fun report(): DowColonyReport = DowColonyReport(
        foodPaid = 2,
        foodRequired = 5,
        foodAvailableBefore = 2,
        mouthsToFeed = 9,
        starved = true,
        starvationTokensAfter = 2,
        starvationMoraleLost = 2,
        wasteCount = 10,
        wasteMoraleLost = 1,
        crisisTitleEn = "The Long Dark",
        crisisTitleFa = "تاریکی طولانی",
        crisisPoints = 4,
        crisisNeeded = 5,
        crisisPrevented = true,
        crisisBonus = false,
        crisisMoraleDelta = 0,
        zombiesAdded = 4,
        colonyZombiesAdded = 2,
        locationZombiesAdded = mapOf(DowBoard.SCHOOL to 1, DowBoard.GROCERY to 1),
        survivorsLost = 1,
        completedRound = 2,
        nextRound = 3,
        maxRounds = 6,
        nextFirstPlayerName = "Mara",
        moraleAfter = 5,
    )

    private fun sequence(step: DowColonyPhaseStep): DowColonyPhaseSequence =
        DowColonyPhaseSequence(id = 7L, report = report(), step = step)

    private fun cue(step: DowColonyPhaseStep, animationsEnabled: Boolean = true) =
        DowColonyPhaseDriver.cueFor(sequence(step), animationsEnabled)

    @Test
    fun zoneKeysMapEveryStepToItsBoardInstrument() {
        assertEquals("pantry", DowColonyPhaseDriver.zoneKeyFor(DowColonyPhaseStep.FOOD))
        assertEquals("waste", DowColonyPhaseDriver.zoneKeyFor(DowColonyPhaseStep.WASTE))
        assertEquals("crisis", DowColonyPhaseDriver.zoneKeyFor(DowColonyPhaseStep.CRISIS))
        assertEquals("doors", DowColonyPhaseDriver.zoneKeyFor(DowColonyPhaseStep.ZOMBIES))
        assertEquals("round", DowColonyPhaseDriver.zoneKeyFor(DowColonyPhaseStep.ROUND_ADVANCE))
    }

    @Test
    fun stepDurationsStayInsideTheirBands() {
        val animated = DowColonyPhaseDriver.stepDurationMs(animationsEnabled = true)
        val fast = DowColonyPhaseDriver.stepDurationMs(animationsEnabled = false)
        assertTrue("animated hold was $animated", animated in 1_400L..1_700L)
        assertTrue("fast hold was $fast", fast in 600L..900L)
        assertTrue(animated > fast)
    }

    @Test
    fun everyStepBuildsBilingualCopyAndCueMetadata() {
        for (step in DowColonyPhaseStep.entries) {
            val active = cue(step)
            assertEquals(step, active.step)
            assertEquals(step.index + 1, active.stepNumber)
            assertEquals(DowColonyPhaseDriver.zoneKeyFor(step), active.zoneKey)
            for (copy in listOf(active.titleEn, active.titleFa, active.detailEn, active.detailFa)) {
                assertTrue("blank cue copy for $step", copy.isNotBlank())
            }
            assertTrue("hold out of band for $step", active.holdMs in 1_400L..1_700L)
            assertEquals(DowColonyPhaseDriver.stepDurationMs(true), active.holdMs)
        }
        val fastCue = cue(DowColonyPhaseStep.WASTE, animationsEnabled = false)
        assertTrue("fast hold was ${fastCue.holdMs}", fastCue.holdMs in 600L..900L)
        assertEquals(DowColonyPhaseDriver.stepDurationMs(false), fastCue.holdMs)
    }

    @Test
    fun foodCueCarriesStarvationAndPaymentNumbers() {
        val active = cue(DowColonyPhaseStep.FOOD)
        assertTrue(active.titleEn.contains("Starvation 2"))
        assertTrue(active.titleEn.contains("−2 morale"))
        assertTrue(active.titleFa.contains(fa.digit(2)))
        assertTrue(active.detailEn.contains(en.ratio(2, 5)))
        assertTrue(active.detailEn.contains("9 mouths"))
        assertTrue(active.detailEn.contains("hunger bites"))
        assertTrue(active.detailFa.contains(fa.ratio(2, 5)))
        assertTrue(active.detailFa.contains(fa.digit(9)))
    }

    @Test
    fun fedCueReportsTinsIntoThePotAndLeftovers() {
        val fed = report().copy(
            starved = false,
            starvationTokensAfter = 0,
            starvationMoraleLost = 0,
            foodPaid = 3,
            foodRequired = 3,
            foodAvailableBefore = 5,
        )
        val active = DowColonyPhaseDriver.cueFor(
            DowColonyPhaseSequence(id = 8L, report = fed, step = DowColonyPhaseStep.FOOD),
            animationsEnabled = true,
        )
        assertEquals("3 tins into the pot. 2 left.", active.titleEn)
        assertTrue(active.titleFa.contains(fa.digit(2)))
        assertEquals("Everyone eats.", active.detailEn)
        assertEquals("همه غذا می‌خورند.", active.detailFa)
    }

    @Test
    fun wasteCueReportsHeapSizeAndMoraleLoss() {
        val active = cue(DowColonyPhaseStep.WASTE)
        assertTrue(active.titleEn.contains("The heap is swept"))
        assertTrue(active.titleEn.contains("10 cards"))
        assertTrue(active.titleEn.contains("−1 morale"))
        assertTrue(active.titleFa.contains(fa.digit(10)))
        assertTrue(active.detailEn.contains("10 cards"))
        assertTrue(active.detailEn.contains("1 morale lost"))
        assertTrue(active.detailFa.contains(fa.digit(1)))
    }

    @Test
    fun crisisCueUsesCrisisTitleAndPreventedScore() {
        val active = cue(DowColonyPhaseStep.CRISIS)
        assertEquals("The Long Dark", active.titleEn)
        assertEquals("تاریکی طولانی", active.titleFa)
        assertTrue(active.detailEn.contains("Prevented"))
        assertTrue(active.detailEn.contains(en.ratio(4, 5)))
        assertTrue(active.detailFa.contains(fa.ratio(4, 5)))
    }

    @Test
    fun failedCrisisCueShowsShortfallAndMoraleDelta() {
        val failed = report().copy(crisisPrevented = false, crisisBonus = false, crisisMoraleDelta = -1)
        val active = DowColonyPhaseDriver.cueFor(
            DowColonyPhaseSequence(id = 9L, report = failed, step = DowColonyPhaseStep.CRISIS),
            animationsEnabled = true,
        )
        assertTrue(active.detailEn.contains("Shortfall"))
        assertTrue(active.detailEn.contains(en.signed(-1)))
        assertTrue(active.detailFa.contains(fa.signed(-1)))
    }

    @Test
    fun zombiesCueNamesEveryDoorAndLosses() {
        val active = cue(DowColonyPhaseStep.ZOMBIES)
        assertTrue(active.titleEn.contains("Zombies at the doors: 4"))
        assertTrue(active.titleFa.contains(fa.digit(4)))
        assertTrue(active.detailEn.contains(DowBoard.nameFor(DowBoard.COLONY_ID, false)))
        assertTrue(active.detailEn.contains(DowBoard.nameFor(DowBoard.SCHOOL, false)))
        assertTrue(active.detailEn.contains(DowBoard.nameFor(DowBoard.GROCERY, false)))
        assertTrue(active.detailEn.contains("+1"))
        assertTrue(active.detailEn.contains("1 lost"))
        assertTrue(active.detailFa.contains(DowBoard.nameFor(DowBoard.SCHOOL, true)))
    }

    @Test
    fun roundCueReportsBothRoundsAndNextFirstPlayer() {
        val active = cue(DowColonyPhaseStep.ROUND_ADVANCE)
        assertTrue(active.titleEn.contains("Round 2 ends"))
        assertTrue(active.titleEn.contains("Round 3 begins"))
        assertTrue(active.titleFa.contains(fa.digit(2)))
        assertTrue(active.titleFa.contains(fa.digit(3)))
        assertTrue(active.detailEn.contains("Mara"))
        assertTrue(active.detailEn.contains(en.number(5) + " morale"))
        assertTrue(active.detailFa.contains(fa.number(5)))
    }
}

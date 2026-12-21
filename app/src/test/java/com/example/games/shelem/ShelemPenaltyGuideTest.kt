package com.example.games.shelem

import com.example.games.shelem.model.ShelemBiddingState
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPenaltyArmedRule
import com.example.games.shelem.model.ShelemPenaltyGuide
import com.example.games.shelem.model.ShelemPenaltyZoneKind
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSideRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelemPenaltyGuideTest {

    private val fourClassic = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.CLASSIC)
    private val fourJokers = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.JOKERS)
    private val threeJokers = ShelemRules(ShelemPlayerCount.THREE, ShelemDeckVariant.JOKERS)
    private val fiveJokers = ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS)

    private fun match(
        rules: ShelemRules,
        teamIds: List<Int>,
        declarerSeat: Int? = null,
        partnerSeat: Int? = null,
        solo: Boolean = false,
        teamScores: List<Int> = listOf(0, 0),
        seatScores: List<Int> = emptyList(),
        bidding: ShelemBiddingState? = null,
    ): ShelemMatchState {
        val players = teamIds.mapIndexed { seat, teamId ->
            ShelemPlayer(
                seat = seat,
                id = "p$seat",
                name = "P$seat",
                teamId = teamId,
            )
        }
        return ShelemMatchState(
            sessionId = "test-session",
            rules = rules,
            mode = ShelemPlayMode.PASS_AND_PLAY,
            players = players,
            bidding = bidding,
            declarerSeat = declarerSeat,
            partnerSeat = partnerSeat,
            solo = solo,
            teamScores = teamScores,
            seatScores = seatScores,
        )
    }

    // ------------------------------------------------------------------
    // Penalty ladder
    // ------------------------------------------------------------------

    @Test
    fun fourPlayerClassicLadderUsesDefendersAboveHalfThreshold() {
        val guide = ShelemPenaltyGuide.derive(fourClassic, 120)
        assertEquals(ShelemPlayerCount.FOUR, guide.playerCount)
        assertEquals(165, guide.tableTotal)
        assertEquals(120, guide.simplePenalty)
        assertEquals(240, guide.doublePenalty)
        assertEquals(240, guide.scaleMax)
        assertEquals(85, guide.threshold)
        assertEquals(ShelemSideRole.DEFENDING, guide.thresholdSide)
        assertEquals(ShelemPenaltyArmedRule.DEFENDERS_AT_OR_ABOVE, guide.armedRule)
        assertEquals(2, guide.zones.size)
        assertFalse(guide.slam)
        assertTrue(guide.hasPenalty)
    }

    @Test
    fun fourPlayerJokersSlamUsesTableTotalPenaltyAndDoublesWhenOverHalf() {
        val guide = ShelemPenaltyGuide.derive(fourJokers, 200)
        assertEquals(200, guide.tableTotal)
        assertTrue(guide.slam)
        assertEquals(200, guide.simplePenalty)
        assertEquals(400, guide.doublePenalty)
        assertEquals(400, guide.scaleMax)
        assertEquals(105, guide.threshold)
        assertEquals(200, guide.penaltyMagnitude(doubleNegative = false))
        assertEquals(400, guide.penaltyMagnitude(doubleNegative = true))
    }

    @Test
    fun threePlayerDoublesOnlyFromBid110() {
        val lowBid = ShelemPenaltyGuide.derive(threeJokers, 105)
        assertEquals(220, lowBid.tableTotal)
        assertFalse(lowBid.doubleEnabled)
        assertEquals(105, lowBid.simplePenalty)
        assertEquals(105, lowBid.doublePenalty)
        assertEquals(105, lowBid.scaleMax)
        assertEquals(ShelemPenaltyArmedRule.NONE, lowBid.armedRule)
        assertNull(lowBid.threshold)
        assertNull(lowBid.thresholdSide)
        assertEquals(1, lowBid.zones.size)
        assertEquals(105, lowBid.penaltyMagnitude(doubleNegative = true))
        assertFalse(lowBid.armsDouble(declaringCardPoints = 0, defendingCardPoints = 115))

        val guide = ShelemPenaltyGuide.derive(threeJokers, 110)
        assertEquals(220, guide.tableTotal)
        assertTrue(guide.doubleEnabled)
        assertEquals(110, guide.simplePenalty)
        assertEquals(220, guide.doublePenalty)
        assertEquals(220, guide.scaleMax)
        assertEquals(115, guide.threshold)
        assertEquals(ShelemSideRole.DEFENDING, guide.thresholdSide)
        assertEquals(ShelemPenaltyArmedRule.DEFENDERS_AT_OR_ABOVE, guide.armedRule)
        assertEquals(2, guide.zones.size)
        assertEquals(220, guide.penaltyMagnitude(doubleNegative = true))
        assertTrue(guide.armsDouble(declaringCardPoints = 0, defendingCardPoints = 115))
        assertFalse(guide.armsDouble(declaringCardPoints = 0, defendingCardPoints = 110))
        assertTrue(
            guide.isDoubleNegative(
                contractMade = false,
                declaringCardPoints = 0,
                defendingCardPoints = 115,
            ),
        )
        assertFalse(
            guide.isDoubleNegative(
                contractMade = true,
                declaringCardPoints = 110,
                defendingCardPoints = 115,
            ),
        )
    }

    @Test
    fun fivePlayerSoloNeverDoubles() {
        val guide = ShelemPenaltyGuide.derive(fiveJokers, 130, solo = true)
        assertEquals(215, guide.tableTotal)
        assertFalse(guide.doubleEnabled)
        assertEquals(130, guide.scaleMax)
        assertEquals(130, guide.doublePenalty)
        assertEquals(ShelemPenaltyArmedRule.NONE, guide.armedRule)
        assertNull(guide.threshold)
        assertNull(guide.thresholdSide)
        assertEquals(1, guide.zones.size)
        assertEquals(ShelemPenaltyZoneKind.SIMPLE, guide.zones.single().kind)
        assertEquals(130, guide.penaltyMagnitude(doubleNegative = true))
        assertFalse(guide.armsDouble(declaringCardPoints = 0, defendingCardPoints = 999))
        assertFalse(
            guide.isDoubleNegative(
                contractMade = false,
                declaringCardPoints = 0,
                defendingCardPoints = 999,
            ),
        )
    }

    @Test
    fun fivePlayerPartneredHandKeepsTheDouble() {
        val guide = ShelemPenaltyGuide.derive(fiveJokers, 130, solo = false)
        assertTrue(guide.doubleEnabled)
        assertEquals(260, guide.doublePenalty)
        assertEquals(110, guide.threshold)
        assertEquals(ShelemSideRole.DEFENDING, guide.thresholdSide)
        assertEquals(ShelemPenaltyArmedRule.DEFENDERS_AT_OR_ABOVE, guide.armedRule)
    }

    @Test
    fun fivePlayerSoloSuperShelemDoublesBelowHalf() {
        val guide = ShelemPenaltyGuide.derive(fiveJokers, 215, solo = true)
        assertTrue(guide.slam)
        assertTrue(guide.doubleEnabled)
        assertEquals(215, guide.simplePenalty)
        assertEquals(430, guide.doublePenalty)
        assertEquals(430, guide.scaleMax)
        assertEquals(110, guide.threshold)
        assertEquals(ShelemSideRole.DEFENDING, guide.thresholdSide)
        assertEquals(ShelemPenaltyArmedRule.DEFENDERS_AT_OR_ABOVE, guide.armedRule)
        assertEquals(215, guide.penaltyMagnitude(doubleNegative = false))
        assertEquals(430, guide.penaltyMagnitude(doubleNegative = true))
    }

    @Test
    fun noBidMeansNoPenaltyZone() {
        val guide = ShelemPenaltyGuide.derive(fourClassic, 0)
        assertFalse(guide.hasPenalty)
        assertTrue(guide.zones.isEmpty())
        assertEquals(0, guide.scaleMax)
        assertEquals(0, guide.simplePenalty)
        assertEquals(0, guide.doublePenalty)
        assertNull(guide.zoneFor(doubleNegative = true))
        assertEquals(0, guide.penaltyMagnitude(doubleNegative = true))
        assertFalse(guide.armsDouble(declaringCardPoints = 0, defendingCardPoints = 999))
    }

    @Test
    fun disabledDoubleNegativeLeavesASingleZone() {
        val rules = ShelemRules(
            playerCount = ShelemPlayerCount.FOUR,
            deckVariant = ShelemDeckVariant.CLASSIC,
            doubleNegativeEnabled = false,
        )
        val guide = ShelemPenaltyGuide.derive(rules, 120)
        assertFalse(guide.doubleEnabled)
        assertEquals(120, guide.scaleMax)
        assertEquals(120, guide.doublePenalty)
        assertEquals(ShelemPenaltyArmedRule.NONE, guide.armedRule)
        assertNull(guide.threshold)
        assertEquals(1, guide.zones.size)
        assertEquals(ShelemPenaltyZoneKind.SIMPLE, guide.zoneFor(doubleNegative = true)?.kind)
    }

    @Test
    fun fourPlayerThresholdArmingRequiresDefendersAtOrAboveHalfPlusFive() {
        val guide = ShelemPenaltyGuide.derive(fourClassic, 120)
        assertTrue(guide.armsDouble(declaringCardPoints = 0, defendingCardPoints = 85))
        assertFalse(guide.armsDouble(declaringCardPoints = 0, defendingCardPoints = 80))
        assertTrue(guide.zonesAt(doubleNegative = true).single { it.kind == ShelemPenaltyZoneKind.DOUBLE }.applied)
        assertFalse(guide.zonesAt(doubleNegative = true).single { it.kind == ShelemPenaltyZoneKind.SIMPLE }.applied)
    }

    @Test
    fun disabledDoubleMarksTheOnlyZoneApplied() {
        val rules = ShelemRules(
            playerCount = ShelemPlayerCount.FOUR,
            deckVariant = ShelemDeckVariant.CLASSIC,
            doubleNegativeEnabled = false,
        )
        val zones = ShelemPenaltyGuide.derive(rules, 120).zonesAt(doubleNegative = true)
        assertEquals(1, zones.size)
        assertTrue(zones.single().applied)
    }

    @Test
    fun zoneAndRuleLabelsAreBilingual() {
        assertEquals("Simple", ShelemPenaltyZoneKind.SIMPLE.labelEn)
        assertEquals("ساده", ShelemPenaltyZoneKind.SIMPLE.labelFa)
        assertEquals("Double", ShelemPenaltyZoneKind.DOUBLE.labelEn)
        assertEquals("دوبرابر", ShelemPenaltyZoneKind.DOUBLE.labelFa)
        assertEquals("No double", ShelemPenaltyArmedRule.NONE.labelEn)
        assertEquals("بدون دوبرابر", ShelemPenaltyArmedRule.NONE.labelFa)
        assertEquals("Defending", ShelemSideRole.DEFENDING.labelEn)
        assertEquals("مدافع", ShelemSideRole.DEFENDING.labelFa)
    }

    // ------------------------------------------------------------------
    // Cumulative sides
    // ------------------------------------------------------------------

    @Test
    fun fourPlayerSidesAreFixedTeamsAndUseTeamScores() {
        val state = match(
            rules = fourClassic,
            teamIds = listOf(0, 1, 0, 1),
            declarerSeat = 0,
            teamScores = listOf(120, 90),
            seatScores = listOf(999, 999, 999, 999),
        )
        val ledger = ShelemPenaltyGuide.sides(state)
        assertEquals(listOf(0, 2), ledger.left.seats)
        assertEquals(listOf(1, 3), ledger.right.seats)
        assertEquals(120, ledger.left.headline)
        assertEquals(90, ledger.right.headline)
        assertEquals(ShelemSideRole.DECLARING, ledger.left.role)
        assertEquals(ShelemSideRole.DEFENDING, ledger.right.role)
        assertTrue(ledger.left.memberScores.isEmpty())
        assertEquals(listOf(0, 2), ledger.declaringSeats)
    }

    @Test
    fun fourPlayerSidesHaveNoBadgeBeforeADeclarerExists() {
        val state = match(
            rules = fourClassic,
            teamIds = listOf(0, 1, 0, 1),
            teamScores = listOf(10, 20),
        )
        val ledger = ShelemPenaltyGuide.sides(state)
        assertTrue(ledger.left.isNeutral)
        assertTrue(ledger.right.isNeutral)
        assertNull(ledger.left.role)
        assertNull(ledger.right.role)
        assertEquals(10, ledger.left.headline)
        assertEquals(20, ledger.right.headline)
    }

    @Test
    fun threePlayerSidesUseSeatScoresNotTeamScores() {
        val state = match(
            rules = threeJokers,
            teamIds = listOf(1, 0, 1),
            declarerSeat = 1,
            solo = true,
            teamScores = listOf(999, -999),
            seatScores = listOf(10, 300, 20),
        )
        val ledger = ShelemPenaltyGuide.sides(state)
        assertEquals(listOf(1), ledger.left.seats)
        assertEquals(300, ledger.left.headline)
        assertEquals(listOf(300), ledger.left.memberScores)
        assertEquals(ShelemSideRole.DECLARING, ledger.left.role)

        assertEquals(listOf(0, 2), ledger.right.seats)
        assertEquals(20, ledger.right.headline)
        assertEquals(listOf(10, 20), ledger.right.memberScores)
        assertEquals(ShelemSideRole.DEFENDING, ledger.right.role)
    }

    @Test
    fun fivePlayerSoloLeftSideHasOneSeatAndPartnerHasTwo() {
        val solo = match(
            rules = fiveJokers,
            teamIds = listOf(1, 1, 0, 1, 1),
            declarerSeat = 2,
            solo = true,
            seatScores = listOf(50, 60, 220, 70, 80),
        )
        val soloLedger = ShelemPenaltyGuide.sides(solo)
        assertEquals(1, soloLedger.left.seats.size)
        assertEquals(listOf(2), soloLedger.left.seats)
        assertEquals(220, soloLedger.left.headline)
        assertEquals(listOf(0, 1, 3, 4), soloLedger.right.seats)

        val partnered = match(
            rules = fiveJokers,
            teamIds = listOf(1, 1, 0, 1, 0),
            declarerSeat = 2,
            partnerSeat = 4,
            seatScores = listOf(100, 110, 220, 120, 210),
        )
        val partneredLedger = ShelemPenaltyGuide.sides(partnered)
        assertEquals(2, partneredLedger.left.seats.size)
        assertEquals(listOf(2, 4), partneredLedger.left.seats)
        assertEquals(220, partneredLedger.left.headline)
        assertEquals(listOf(0, 1, 3), partneredLedger.right.seats)
        assertEquals(120, partneredLedger.right.headline)
    }

    @Test
    fun fivePlayerPartnerSelectionSidesIgnoreTheUnteamedSeatIds() {
        // The engine leaves every seat on teamId 0 until the partner accepts
        // (assignPartnership), while declaringTeam is already the declarer's
        // team. The old teamId filter moved all five seats to the left half.
        val state = match(
            rules = fiveJokers,
            teamIds = listOf(0, 0, 0, 0, 0),
            declarerSeat = 1,
            partnerSeat = null,
            seatScores = listOf(10, 220, 30, 40, 50),
        )
        val ledger = ShelemPenaltyGuide.sides(state)
        assertEquals(listOf(1), ledger.left.seats)
        assertEquals(ShelemSideRole.DECLARING, ledger.left.role)
        assertEquals(220, ledger.left.headline)
        assertEquals(listOf(0, 2, 3, 4), ledger.right.seats)
        assertEquals(ShelemSideRole.DEFENDING, ledger.right.role)
        assertEquals(50, ledger.right.headline)
        assertEquals(listOf(10, 30, 40, 50), ledger.right.memberScores)
    }

    @Test
    fun threePlayerSidesBeforeADeclarerShowLeadingBidAndField() {
        val bidding = ShelemBiddingState(
            currentSeat = 0,
            highestBid = 130,
            highestBidderSeat = 2,
        )
        val state = match(
            rules = threeJokers,
            teamIds = listOf(0, 0, 0),
            bidding = bidding,
            seatScores = listOf(5, 6, 7),
        )
        val ledger = ShelemPenaltyGuide.sides(state)
        assertEquals(listOf(2), ledger.left.seats)
        assertEquals(ShelemSideRole.LEADING_BID, ledger.left.role)
        assertEquals(7, ledger.left.headline)
        assertEquals(listOf(0, 1), ledger.right.seats)
        assertEquals(ShelemSideRole.FIELD, ledger.right.role)
        assertEquals(6, ledger.right.headline)
        assertTrue(ledger.declaringSeats.isEmpty())
    }

    @Test
    fun deriveFromStateUsesHighestBidAndSoloFlag() {
        val bidding = ShelemBiddingState(
            currentSeat = 3,
            highestBid = 215,
            highestBidderSeat = 2,
        )
        val state = match(
            rules = fiveJokers,
            teamIds = listOf(1, 1, 0, 1, 1),
            declarerSeat = 2,
            solo = true,
            bidding = bidding,
        )
        val guide = ShelemPenaltyGuide.derive(state)
        assertEquals(215, guide.bid)
        assertTrue(guide.slam)
        assertTrue(guide.doubleEnabled)
        assertEquals(215, guide.simplePenalty)
        assertEquals(430, guide.doublePenalty)
        assertEquals(110, guide.threshold)
        assertEquals(ShelemPenaltyArmedRule.DEFENDERS_AT_OR_ABOVE, guide.armedRule)
    }
}

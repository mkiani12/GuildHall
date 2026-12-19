package com.example.games.shelem.ui.components

import androidx.compose.ui.unit.dp
import com.example.core.cards.*
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemCardKind
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemSuit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardThrowMotionEngineTest {

    private val sampleCard = ShelemCard(
        id = "S_A",
        kind = ShelemCardKind.STANDARD,
        suit = ShelemSuit.SPADES,
        rank = ShelemRank.ACE,
    )

    @Test
    fun evaluateCardSwipeRelease_isDensityIndependentForCommitAndRaiseThresholds() {
        // 1x density: 44dp = 44px commit, 14dp = 14px raise
        assertEquals(
            CardSwipeReleaseAction.THROW,
            evaluateCardSwipeRelease(dragYPx = -45f, velocityYPxPerSec = 0f, density = 1f),
        )
        assertEquals(
            CardSwipeReleaseAction.RAISE,
            evaluateCardSwipeRelease(dragYPx = -20f, velocityYPxPerSec = 0f, density = 1f),
        )
        assertEquals(
            CardSwipeReleaseAction.NONE,
            evaluateCardSwipeRelease(dragYPx = -8f, velocityYPxPerSec = 0f, density = 1f),
        )

        // 3x density (xxhdpi/xxxhdpi phone): 45px is only 15dp -> RAISE, not THROW!
        assertEquals(
            CardSwipeReleaseAction.RAISE,
            evaluateCardSwipeRelease(dragYPx = -45f, velocityYPxPerSec = 0f, density = 3f),
        )
        // 135px at 3x density is 45dp -> THROW!
        assertEquals(
            CardSwipeReleaseAction.THROW,
            evaluateCardSwipeRelease(dragYPx = -135f, velocityYPxPerSec = 0f, density = 3f),
        )
    }

    @Test
    fun evaluateCardSwipeRelease_commitsBriskUpwardFlingAfterShortTravel() {
        val density = 3f
        // Only 20dp upward travel (60px at 3x), well below 44dp distance threshold,
        // but upward fling speed is -900 dp/s (-2700 px/s) -> must commit THROW!
        assertEquals(
            CardSwipeReleaseAction.THROW,
            evaluateCardSwipeRelease(dragYPx = -60f, velocityYPxPerSec = -2700f, density = density),
        )
        // Too little travel (<16dp = 48px) even with fast velocity -> prevents accidental jitter throws
        assertEquals(
            CardSwipeReleaseAction.NONE,
            evaluateCardSwipeRelease(dragYPx = -24f, velocityYPxPerSec = -3000f, density = density),
        )
    }

    @Test
    fun evaluatePhysicalCardThrowPose_preservesEndpointsZeroBlinkAndSmoothScale() {
        val pose = MutableCardFlightPose()

        // Frame 0 of a local hand launch: exact start coordinates, exact start scale/angle, 100% opaque (no blink!)
        evaluatePhysicalCardThrowPose(
            startX = 240f,
            startY = 820f,
            landX = 360f,
            landY = 410f,
            progress = 0f,
            finalAngleDeg = -6f,
            spinSign = 1f,
            isWinnerHighlight = false,
            startScale = 1.18f,
            startAngleDeg = 9f,
            velocityXPxPerSec = 180f,
            velocityYPxPerSec = -1600f,
            durationSec = 0.21f,
            hasLaunchVelocity = true,
            out = pose,
        )
        assertEquals(240f, pose.x, 0.01f)
        assertEquals(820f, pose.y, 0.01f)
        assertEquals(1.18f, pose.scale, 0.01f)
        assertEquals(9f, pose.rotationDeg, 0.01f)
        assertEquals(1f, pose.alpha, 0.001f)

        // Mid-flight loft: smoothly traveling upward with gentle mid-air scale loft
        evaluatePhysicalCardThrowPose(
            startX = 240f,
            startY = 820f,
            landX = 360f,
            landY = 410f,
            progress = 0.5f,
            finalAngleDeg = -6f,
            spinSign = 1f,
            isWinnerHighlight = false,
            startScale = 1.18f,
            startAngleDeg = 9f,
            velocityXPxPerSec = 180f,
            velocityYPxPerSec = -1600f,
            durationSec = 0.21f,
            hasLaunchVelocity = true,
            out = pose,
        )
        assertTrue(pose.y < 820f && pose.y > 350f)
        assertEquals(1f, pose.alpha, 0.001f)

        // Final settled frame: exact landing point, exact resting angle, flat 0 pitch, settled scale 1.0
        evaluatePhysicalCardThrowPose(
            startX = 240f,
            startY = 820f,
            landX = 360f,
            landY = 410f,
            progress = 1f,
            finalAngleDeg = -6f,
            spinSign = 1f,
            isWinnerHighlight = false,
            startScale = 1.18f,
            startAngleDeg = 9f,
            velocityXPxPerSec = 180f,
            velocityYPxPerSec = -1600f,
            durationSec = 0.21f,
            hasLaunchVelocity = true,
            out = pose,
        )
        assertEquals(360f, pose.x, 0.01f)
        assertEquals(410f, pose.y, 0.01f)
        assertEquals(1.0f, pose.scale, 0.001f)
        assertEquals(-6f, pose.rotationDeg, 0.01f)
        assertEquals(0f, pose.rotationXDeg, 0.01f)
        assertEquals(1f, pose.alpha, 0.001f)
    }

    @Test
    fun computeDynamicThrowDurationMs_scalesWithDistanceAndFlingSpeed() {
        val slowShort = computeDynamicThrowDurationMs(distancePx = 240f, velocityYPxPerSec = 0f, density = 2f)
        val slowLong = computeDynamicThrowDurationMs(distancePx = 800f, velocityYPxPerSec = 0f, density = 2f)
        val fastLong = computeDynamicThrowDurationMs(distancePx = 800f, velocityYPxPerSec = -5000f, density = 2f)

        assertTrue("Longer throw should take at least as long as shorter throw", slowLong >= slowShort)
        assertTrue("Brisk fling should finish faster than zero-velocity throw", fastLong < slowLong)
        assertTrue("Duration stays within crisp 170..260ms envelope", fastLong in 170..260 && slowLong in 170..260)
    }

    @Test
    fun flightCoordinator_bridgesHandLaunchToTableBindAndFinishCleanly() {
        val coordinator = CardThrowFlightCoordinator()
        coordinator.updateHandAnchor(
            cardId = sampleCard.id,
            card = sampleCard,
            rootCenterX = 300f,
            rootCenterY = 1600f,
            rotationDeg = 4.5f,
            scale = 1.05f,
            widthPx = 180f,
            heightPx = 260f,
            isTrump = true,
            showPointValues = true,
        )

        val launched = coordinator.launchCardFromHand(
            cardId = sampleCard.id,
            extraOffsetXPx = 12f,
            extraOffsetYPx = -90f,
            velocityXPxPerSec = 80f,
            velocityYPxPerSec = -1800f,
        )
        assertNotNull(launched)
        assertEquals(312f, launched!!.startRootX, 0.01f)
        assertEquals(1510f, launched.startRootY, 0.01f)
        assertEquals(1, coordinator.activeFlights.size)
        assertFalse(launched.targetBound)
        assertTrue(launched.isOverlayActive)

        val bound = coordinator.bindTableTarget(
            cardId = sampleCard.id,
            landRootX = 540f,
            landRootY = 720f,
            finalAngleDeg = -3f,
            cardW = 60.dp,
            cardH = 86.dp,
            cardWPx = 150f,
            compact = false,
            isWinner = false,
        )
        assertNotNull(bound)
        assertTrue(bound === launched)
        assertTrue(bound!!.targetBound)
        assertEquals(540f, bound.landRootX, 0.01f)
        assertEquals(720f, bound.landRootY, 0.01f)

        coordinator.finishFlight(bound)
        assertFalse(bound.isOverlayActive)
        assertTrue(coordinator.activeFlights.isEmpty())
        assertNull(
            coordinator.bindTableTarget(
                cardId = sampleCard.id,
                landRootX = 540f,
                landRootY = 720f,
                finalAngleDeg = 0f,
                cardW = 60.dp,
                cardH = 86.dp,
                cardWPx = 150f,
                compact = false,
            ),
        )
    }
}

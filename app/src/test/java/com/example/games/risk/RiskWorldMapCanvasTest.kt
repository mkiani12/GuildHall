package com.example.games.risk

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.components.RiskMapBadgeLayout
import com.example.games.risk.ui.components.RiskMapViewportMath
import com.example.games.risk.ui.components.RiskWorldMapCanvas
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.hypot
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RiskWorldMapCanvasTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createSampleState() = RiskEngine.createNewMatch(
        seats = listOf(
            LobbySeat(id = "p1", name = "Commander A", colorIndex = 0, ready = true, host = true, avatarId = 0, isBot = false),
            LobbySeat(id = "p2", name = "Commander B", colorIndex = 1, ready = true, host = false, avatarId = 1, isBot = true),
            LobbySeat(id = "p3", name = "Commander C", colorIndex = 2, ready = true, host = false, avatarId = 2, isBot = true),
        ),
        mode = GameMode.PASS_AND_PLAY,
        victoryMode = RiskVictoryMode.WORLD_DOMINATION,
        setupStyle = RiskSetupStyle.AUTO_DEAL,
        random = Random(77),
    )

    private fun createAttackPhaseState(originId: String, enemyNeighborId: String) =
        createSampleState().let { base ->
            val updated = base.territories.toMutableMap()
            updated[originId] = updated[originId]!!.copy(ownerId = "p1", armies = 6)
            updated[enemyNeighborId] = updated[enemyNeighborId]!!.copy(ownerId = "p2", armies = 2)
            base.copy(
                phase = RiskPhase.ATTACK.name,
                activePlayerIndex = 0,
                territories = updated,
            )
        }

    @Test
    fun worldMapRendersControlsZoomsInRevealsMiniMapAndResetsCleanly() {
        val state = createSampleState()
        val strings = RiskStringBundle(isPersian = false)

        composeTestRule.setContent {
            GuildHallTheme {
                Box(modifier = Modifier.size(width = 400.dp, height = 320.dp)) {
                    RiskWorldMapCanvas(
                        state = state,
                        strings = strings,
                        selectedOriginId = "alaska",
                        selectedTargetId = null,
                        lastConqueredTerritoryId = null,
                        onTerritoryTapped = {},
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        // Canvas, continent ribbon, visual data layer toggle, faction legend, and zoom controls render cleanly
        composeTestRule.onNodeWithTag("risk_world_map_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_continent_jump_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_data_layer_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_faction_legend").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_zoom_in").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_zoom_out").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_jump_${RiskContinent.NORTH_AMERICA.id}").assertIsDisplayed()

        // Toggle visual data layer between Flags and Clean modes without crashing
        composeTestRule.onNodeWithTag("risk_map_data_layer_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_map_data_layer_toggle").performClick()
        composeTestRule.waitForIdle()

        // Zooming in reveals the interactive mini-map radar and reset button
        composeTestRule.onNodeWithTag("risk_map_zoom_in").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_minimap_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_zoom_reset").assertIsDisplayed()

        // Resetting zoom returns cleanly to full globe view and restores the faction legend
        composeTestRule.onNodeWithTag("risk_map_zoom_reset").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_world_map_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_faction_legend").assertIsDisplayed()

        // Quick Continent Jump focuses Europe and brings up the mini-map radar
        composeTestRule.onNodeWithTag("risk_jump_${RiskContinent.EUROPE.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_minimap_indicator").assertIsDisplayed()
    }

    @Test
    fun territoryBadgeLayoutGuaranteesZeroOverlapBetweenCapitalCrownDeploymentAndLandmarks() {
        val center = Offset(500f, 300f)
        val scales = listOf(0.45f, 0.8f, 1.0f, 1.5f, 2.2f, 3.5f)
        for (effectiveScale in scales) {
            for (isSelected in listOf(false, true)) {
                val r = RiskMapBadgeLayout.medallionRadius(effectiveScale, isSelected)
                val crown = RiskMapBadgeLayout.capitalCrownBadge(center, r)
                val staged = RiskMapBadgeLayout.stagedReinforceBadge(center, r)
                val city = RiskMapBadgeLayout.cityCitadelBadge(center, r)
                val airfield = RiskMapBadgeLayout.airfieldBadge(center, r)
                val flagAnchor = RiskMapBadgeLayout.ownerFlagAnchor(center, r)

                fun dist(a: Offset, b: Offset): Float = hypot(a.x - b.x, a.y - b.y)

                // Every satellite clears the central army medallion with positive gap
                assertTrue(
                    "Capital crown must not overlap army medallion at scale=$effectiveScale",
                    dist(crown.center, center) >= r + crown.radius + 2.0f,
                )
                assertTrue(
                    "Staged +N badge must not overlap army medallion at scale=$effectiveScale",
                    dist(staged.center, center) >= r + staged.radius + 2.0f,
                )
                assertTrue(
                    "City badge must not overlap army medallion at scale=$effectiveScale",
                    dist(city.center, center) >= r + city.radius + 2.0f,
                )
                assertTrue(
                    "Airfield badge must not overlap army medallion at scale=$effectiveScale",
                    dist(airfield.center, center) >= r + airfield.radius + 2.0f,
                )

                // Critical fix: Capital Crown and Staged +N troop deployment badge never overlap
                assertTrue(
                    "Capital crown must never overlap +N deployment badge at scale=$effectiveScale",
                    dist(crown.center, staged.center) >= crown.radius + staged.radius + 5.0f,
                )
                // Staged +N badge never overlaps City Citadel or Airfield
                assertTrue(
                    "Staged +N badge must not overlap City Citadel at scale=$effectiveScale",
                    dist(staged.center, city.center) >= staged.radius + city.radius + 4.0f,
                )
                assertTrue(
                    "City Citadel and Airfield must not overlap at scale=$effectiveScale",
                    dist(city.center, airfield.center) >= city.radius + airfield.radius + 4.0f,
                )
                // Flag pennant stays cleanly to the right of both medallion and crown
                assertTrue(
                    "Owner flag anchor must stay right of army medallion and crown",
                    flagAnchor.x > center.x + r && flagAnchor.x > crown.center.x + crown.radius,
                )
            }
        }
    }

    @Test
    fun attackAutoZoomFramesInteriorOriginAndTargetsAndSkipsWorldMapEdges() {
        val w = 1080f
        val h = 760f

        // Interior territory: Ukraine attacking Ural, Southern Europe, and Middle East
        val targets = setOf("ural", "southern_europe", "middle_east")
        val target = RiskMapViewportMath.computeAttackAutoZoom(
            originId = "ukraine",
            validTargetIds = targets,
            viewportWidth = w,
            viewportHeight = h,
        )
        assertNotNull("Interior territory attack should produce an auto-zoom target", target)
        val zoom = target!!
        assertTrue(
            "Auto-zoom scale should be within configured range, got ${zoom.scale}",
            zoom.scale in RiskMapViewportMath.ATTACK_AUTO_ZOOM_MIN_SCALE..RiskMapViewportMath.ATTACK_AUTO_ZOOM_MAX_SCALE,
        )

        // Verify origin and every valid target center project cleanly inside the visible viewport
        for (id in targets + "ukraine") {
            val def = RiskWorldAtlas.byId[id]!!
            val screen = RiskMapViewportMath.mapToScreen(def.center, zoom.scale, zoom.pan, w, h)
            assertTrue("Territory $id x=${screen.x} should be visible within 0..$w", screen.x in 20f..(w - 20f))
            assertTrue("Territory $id y=${screen.y} should be visible within 0..$h", screen.y in 20f..(h - 20f))
        }

        // World-map edge territories (start & end of map) must NOT auto-zoom
        assertNull(
            "Japan (far-east edge of world map) should not auto-zoom",
            RiskMapViewportMath.computeAttackAutoZoom("japan", setOf("mongolia", "kamchatka"), w, h),
        )
        assertNull(
            "Alaska (far-west edge of North America) should not auto-zoom",
            RiskMapViewportMath.computeAttackAutoZoom("alaska", setOf("northwest_territory", "alberta", "kamchatka"), w, h),
        )
        assertNull(
            "Kamchatka (far-east edge) should not auto-zoom",
            RiskMapViewportMath.computeAttackAutoZoom("kamchatka", setOf("alaska", "yakutsk", "japan"), w, h),
        )
        assertNull(
            "Eastern Australia (far-east edge) should not auto-zoom",
            RiskMapViewportMath.computeAttackAutoZoom("eastern_australia", setOf("new_guinea", "western_australia"), w, h),
        )
        assertNull(
            "Empty valid targets should not auto-zoom",
            RiskMapViewportMath.computeAttackAutoZoom("ukraine", emptySet(), w, h),
        )
    }

    @Test
    fun attackSelectionAutoZoomsInteriorTerritoryInCanvas() {
        val state = createAttackPhaseState(originId = "ukraine", enemyNeighborId = "ural")
        val strings = RiskStringBundle(isPersian = false)

        composeTestRule.setContent {
            GuildHallTheme {
                Box(modifier = Modifier.size(width = 400.dp, height = 320.dp)) {
                    RiskWorldMapCanvas(
                        state = state,
                        strings = strings,
                        selectedOriginId = "ukraine",
                        selectedTargetId = null,
                        lastConqueredTerritoryId = null,
                        onTerritoryTapped = {},
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        // Auto-zoom brings scale > 1.15x, revealing mini-map indicator and reset button
        composeTestRule.onNodeWithTag("risk_minimap_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_zoom_reset").assertIsDisplayed()
    }

    @Test
    fun attackSelectionOnWorldMapEdgeDoesNotAutoZoomInCanvas() {
        val state = createAttackPhaseState(originId = "japan", enemyNeighborId = "mongolia")
        val strings = RiskStringBundle(isPersian = false)

        composeTestRule.setContent {
            GuildHallTheme {
                Box(modifier = Modifier.size(width = 400.dp, height = 320.dp)) {
                    RiskWorldMapCanvas(
                        state = state,
                        strings = strings,
                        selectedOriginId = "japan",
                        selectedTargetId = null,
                        lastConqueredTerritoryId = null,
                        onTerritoryTapped = {},
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        // Edge origin stays unzoomed at full world view (faction legend shown, no mini-map)
        composeTestRule.onNodeWithTag("risk_map_faction_legend").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_minimap_indicator").assertDoesNotExist()
    }

    @Test
    fun autoZoomToggleDisablesAttackAutoZoomWhenTurnedOff() {
        val state = createAttackPhaseState(originId = "ukraine", enemyNeighborId = "ural")
        val strings = RiskStringBundle(isPersian = false)

        composeTestRule.setContent {
            GuildHallTheme {
                Box(modifier = Modifier.size(width = 400.dp, height = 320.dp)) {
                    RiskWorldMapCanvas(
                        state = state,
                        strings = strings,
                        selectedOriginId = "ukraine",
                        selectedTargetId = null,
                        lastConqueredTerritoryId = null,
                        autoZoomEnabled = false,
                        onToggleAutoZoom = {},
                        onTerritoryTapped = {},
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_map_auto_zoom_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_faction_legend").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_minimap_indicator").assertDoesNotExist()
    }

    @Test
    fun remoteAttackSelectionFollowsOtherPlayerWhenAutoZoomIsEnabled() {
        val state = createAttackPhaseState(originId = "ukraine", enemyNeighborId = "ural").copy(
            activeAttackOriginId = "ukraine",
            activeAttackTargetId = "ural",
        )
        val strings = RiskStringBundle(isPersian = false)

        composeTestRule.setContent {
            GuildHallTheme {
                Box(modifier = Modifier.size(width = 400.dp, height = 320.dp)) {
                    RiskWorldMapCanvas(
                        state = state,
                        strings = strings,
                        selectedOriginId = null, // Watching another player's turn
                        selectedTargetId = null,
                        lastConqueredTerritoryId = null,
                        autoZoomEnabled = true,
                        onToggleAutoZoom = {},
                        onTerritoryTapped = {},
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        // Spectator with Auto-Zoom ON automatically follows the remote player's selected territory
        composeTestRule.onNodeWithTag("risk_minimap_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_zoom_reset").assertIsDisplayed()
    }

    @Test
    fun everyNonTouchingTerritoryConnectionIsMarkedInWorldAtlasSeaLanes() {
        val seaLanePairs = RiskWorldAtlas.seaLanes.map { lane ->
            if (lane.fromId < lane.toId) lane.fromId to lane.toId else lane.toId to lane.fromId
        }.toSet()

        // Verify key previously-unmarked connections are explicitly present
        assertTrue("Egypt <-> Middle East must be marked", ("egypt" to "middle_east") in seaLanePairs)
        assertTrue("East Africa <-> Middle East must be marked", ("east_africa" to "middle_east") in seaLanePairs)
        assertTrue("Greenland <-> Ontario must be marked", ("greenland" to "ontario") in seaLanePairs)
        assertTrue("Northern Europe <-> Scandinavia must be marked", ("northern_europe" to "scandinavia") in seaLanePairs)
        assertTrue("Kamchatka <-> Mongolia must be marked", ("kamchatka" to "mongolia") in seaLanePairs)

        fun ptSegDist(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
            val dx = bx - ax
            val dy = by - ay
            val l2 = dx * dx + dy * dy
            if (l2 <= 0.0001f) return hypot(px - ax, py - ay)
            val t = (((px - ax) * dx + (py - ay) * dy) / l2).coerceIn(0f, 1f)
            return hypot(px - (ax + t * dx), py - (ay + t * dy))
        }

        fun minPolygonGap(idA: String, idB: String): Float {
            val pA = RiskWorldAtlas.byId[idA]!!.polygon
            val pB = RiskWorldAtlas.byId[idB]!!.polygon
            var best = Float.MAX_VALUE
            for (i in pA.indices) {
                val a1 = pA[i]
                val a2 = pA[(i + 1) % pA.size]
                for (j in pB.indices) {
                    val b1 = pB[j]
                    val b2 = pB[(j + 1) % pB.size]
                    best = minOf(
                        best,
                        ptSegDist(a1.x, a1.y, b1.x, b1.y, b2.x, b2.y),
                        ptSegDist(a2.x, a2.y, b1.x, b1.y, b2.x, b2.y),
                        ptSegDist(b1.x, b1.y, a1.x, a1.y, a2.x, a2.y),
                        ptSegDist(b2.x, b2.y, a1.x, a1.y, a2.x, a2.y),
                    )
                }
            }
            return best
        }

        val missing = mutableListOf<String>()
        for (def in RiskWorldAtlas.territories) {
            for (neighborId in def.neighbors) {
                if (def.id >= neighborId) continue
                val gap = minPolygonGap(def.id, neighborId)
                if (gap > 1.5f && (def.id to neighborId) !in seaLanePairs) {
                    missing.add("${def.id} <-> $neighborId (gap=$gap)")
                }
            }
        }
        assertTrue("Unmarked water-separated territory connections found: $missing", missing.isEmpty())
    }
}

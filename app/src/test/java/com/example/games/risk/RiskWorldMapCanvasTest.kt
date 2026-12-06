package com.example.games.risk

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.RiskBattleReport
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskTerritoryState
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.risk.ui.RiskStringBundle
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import com.example.games.risk.ui.components.RiskMapBadgeLayout
import com.example.games.risk.ui.components.RiskMapViewportMath
import com.example.games.risk.ui.components.RiskTerritoryChargeDetector
import com.example.games.risk.ui.components.RiskTerritoryChargeEvent
import com.example.games.risk.ui.components.RiskTopWarHud
import com.example.games.risk.ui.components.RiskWorldMapCanvas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

        // Canvas, continent ribbon, floating map layers button, faction legend, and zoom controls render cleanly
        composeTestRule.onNodeWithTag("risk_world_map_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_continent_jump_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_options_fab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_options_popover").assertDoesNotExist()
        composeTestRule.onNodeWithTag("risk_map_faction_legend").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_zoom_in").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_zoom_out").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_jump_${RiskContinent.NORTH_AMERICA.id}").assertIsDisplayed()

        // Open floating Map Options popover and toggle Territory Flags cleanly
        composeTestRule.onNodeWithTag("risk_map_options_fab").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_map_options_popover").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_data_layer_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_data_layer_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_map_data_layer_toggle").performClick()
        composeTestRule.waitForIdle()
        // Close popover via fab
        composeTestRule.onNodeWithTag("risk_map_options_fab").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_map_options_popover").assertDoesNotExist()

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
        composeTestRule.onNodeWithTag("risk_map_options_fab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_options_fab").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_map_auto_zoom_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_faction_legend").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_minimap_indicator").assertDoesNotExist()
    }

    @Test
    fun mapOptionsPopoverGroupsAutoZoomFlagsRivalDiceAndResetViewAndDecluttersTopHud() {
        val state = createSampleState()
        val strings = RiskStringBundle(isPersian = false)
        var autoZoomToggleCount = 0
        var rivalDiceToggleCount = 0

        composeTestRule.setContent {
            GuildHallTheme {
                Box(modifier = Modifier.size(width = 480.dp, height = 360.dp)) {
                    RiskWorldMapCanvas(
                        state = state,
                        strings = strings,
                        selectedOriginId = "ukraine",
                        selectedTargetId = null,
                        lastConqueredTerritoryId = null,
                        autoZoomEnabled = true,
                        onToggleAutoZoom = { autoZoomToggleCount++ },
                        showOtherPlayersDiceRolls = true,
                        onToggleOtherPlayersDiceRolls = { rivalDiceToggleCount++ },
                        onTerritoryTapped = {},
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        // By default, map toggles are tucked cleanly inside the Floating Map Layers popover
        composeTestRule.onNodeWithTag("risk_map_options_fab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_options_popover").assertDoesNotExist()
        composeTestRule.onNodeWithTag("risk_map_auto_zoom_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("risk_map_data_layer_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("risk_hud_rival_dice_toggle").assertDoesNotExist()

        // Open popover -> all 4 controls present; Reset View disabled while already at 100%
        composeTestRule.onNodeWithTag("risk_map_options_fab").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_map_options_popover").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_auto_zoom_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_data_layer_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_hud_rival_dice_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("risk_map_reset_view_btn").assertIsDisplayed().assertIsNotEnabled()

        // Tapping Auto-Zoom and Rival Dice rows invokes their callbacks
        composeTestRule.onNodeWithTag("risk_map_auto_zoom_toggle").performClick()
        composeTestRule.onNodeWithTag("risk_hud_rival_dice_toggle").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, autoZoomToggleCount)
        assertEquals(1, rivalDiceToggleCount)

        // Close popover, zoom in, re-open popover -> Reset Map View is enabled and restores full globe view
        composeTestRule.onNodeWithTag("risk_map_options_fab").performClick()
        composeTestRule.onNodeWithTag("risk_map_zoom_in").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_minimap_indicator").assertIsDisplayed()

        composeTestRule.onNodeWithTag("risk_map_options_fab").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_map_reset_view_btn").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        // Popover closes automatically on reset and map returns to full view
        composeTestRule.onNodeWithTag("risk_map_options_popover").assertDoesNotExist()
        composeTestRule.onNodeWithTag("risk_map_faction_legend").assertIsDisplayed()
    }

    @Test
    fun topWarHudNoLongerShowsRivalDiceChip() {
        val state = createSampleState()
        val strings = RiskStringBundle(isPersian = false)

        composeTestRule.setContent {
            GuildHallTheme {
                RiskTopWarHud(
                    state = state,
                    strings = strings,
                    viewingPlayer = state.players.first(),
                    soundEnabled = true,
                    isOnlineMatch = false,
                    unreadChatCount = 0,
                    compactLandscape = true,
                    isBattleLogExpanded = false,
                    onToggleSound = {},
                    onOpenCards = {},
                    onOpenMission = {},
                    onOpenRules = {},
                    onOpenBattleLog = {},
                    onOpenRoomChat = {},
                    onExitMatch = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("risk_hud_rival_dice_toggle").assertDoesNotExist()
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

    @Test
    fun enemyChargeDetectorIdentifiesBotReinforceFortifyAccumulationAndIgnoresLocalHumanAndCombat() {
        val base = createSampleState()
        val human = base.players.first { !it.isBot }
        val bot = base.players.first { it.isBot }
        val humanIdx = base.players.indexOfFirst { it.id == human.id }
        val botIdx = base.players.indexOfFirst { it.id == bot.id }

        val terADef = RiskWorldAtlas.territories.first { it.neighbors.size >= 2 }
        val terAId = terADef.id
        val terBId = terADef.neighbors.first()
        val terCId = RiskWorldAtlas.territories.first { it.id != terAId && it.id != terBId }.id

        val initialTerritories = base.territories.toMutableMap().apply {
            this[terAId] = RiskTerritoryState(terAId, ownerId = bot.id, armies = 2)
            this[terBId] = RiskTerritoryState(terBId, ownerId = bot.id, armies = 4)
            this[terCId] = RiskTerritoryState(terCId, ownerId = human.id, armies = 2)
        }
        val prevReinforce = base.copy(
            mode = GameMode.PASS_AND_PLAY.name,
            turnNumber = 3,
            activePlayerIndex = botIdx,
            phase = RiskPhase.REINFORCE.name,
            territories = initialTerritories,
        )

        // 1. Bot places +3 armies on terAId during REINFORCE
        val nextReinforce1 = prevReinforce.copy(
            revision = prevReinforce.revision + 1,
            territories = initialTerritories + (
                terAId to RiskTerritoryState(terAId, ownerId = bot.id, armies = 5)
            ),
        )
        val charge1 = RiskTerritoryChargeDetector.detectEnemyCharge(
            prev = prevReinforce,
            next = nextReinforce1,
            localPlayerId = human.id,
            previousTurnCharges = emptyMap(),
        )
        assertNotNull("Expected enemy REINFORCE charge event", charge1)
        assertEquals(bot.id, charge1!!.playerId)
        assertEquals(terAId, charge1.territoryId)
        assertEquals(3, charge1.addedArmies)
        assertEquals(3, charge1.totalAddedThisTurnOnTerritory)
        assertEquals(5, charge1.resultingArmies)
        assertNull(charge1.fromTerritoryId)

        // 2. Same-turn accumulation (+2 more on terAId -> +5 total on this turn)
        val nextReinforce2 = nextReinforce1.copy(
            revision = nextReinforce1.revision + 1,
            territories = nextReinforce1.territories + (
                terAId to RiskTerritoryState(terAId, ownerId = bot.id, armies = 7)
            ),
        )
        val charge2 = RiskTerritoryChargeDetector.detectEnemyCharge(
            prev = nextReinforce1,
            next = nextReinforce2,
            localPlayerId = human.id,
            previousTurnCharges = mapOf(terAId to 3),
        )
        assertNotNull("Expected accumulated charge event", charge2)
        assertEquals(2, charge2!!.addedArmies)
        assertEquals(5, charge2.totalAddedThisTurnOnTerritory)
        assertEquals(7, charge2.resultingArmies)

        // 3. Bot end-of-turn FORTIFY moves 2 armies from terBId -> terAId (turn advances immediately)
        val nextFortify = nextReinforce2.copy(
            turnNumber = 4,
            activePlayerIndex = humanIdx,
            phase = RiskPhase.REINFORCE.name,
            revision = nextReinforce2.revision + 1,
            territories = nextReinforce2.territories + mapOf(
                terBId to RiskTerritoryState(terBId, ownerId = bot.id, armies = 2),
                terAId to RiskTerritoryState(terAId, ownerId = bot.id, armies = 9),
            ),
        )
        val fortifyCharge = RiskTerritoryChargeDetector.detectEnemyCharge(
            prev = nextReinforce2,
            next = nextFortify,
            localPlayerId = human.id,
            previousTurnCharges = mapOf(terAId to 5),
        )
        assertNotNull("Expected enemy FORTIFY charge event", fortifyCharge)
        assertEquals(bot.id, fortifyCharge!!.playerId)
        assertEquals(terAId, fortifyCharge.territoryId)
        assertEquals(terBId, fortifyCharge.fromTerritoryId)
        assertEquals(2, fortifyCharge.addedArmies)
        assertEquals(7, fortifyCharge.totalAddedThisTurnOnTerritory)
        assertEquals(9, fortifyCharge.resultingArmies)

        // 4. Online remote player charge is detected for local observers, ignored for the acting player
        val onlinePlayers = base.players.map {
            if (it.id == bot.id) it.copy(id = "remote_p2", name = "Sara", isBot = false) else it
        }
        val prevOnline = prevReinforce.copy(
            mode = GameMode.ONLINE.name,
            players = onlinePlayers,
            activePlayerIndex = botIdx,
            territories = initialTerritories + (
                terAId to RiskTerritoryState(terAId, ownerId = "remote_p2", armies = 3)
            ),
        )
        val nextOnline = prevOnline.copy(
            revision = prevOnline.revision + 1,
            territories = prevOnline.territories + (
                terAId to RiskTerritoryState(terAId, ownerId = "remote_p2", armies = 6)
            ),
        )
        val onlineCharge = RiskTerritoryChargeDetector.detectEnemyCharge(
            prev = prevOnline,
            next = nextOnline,
            localPlayerId = human.id,
            previousTurnCharges = emptyMap(),
        )
        assertNotNull("Expected remote online enemy charge", onlineCharge)
        assertEquals("remote_p2", onlineCharge!!.playerId)
        assertEquals(3, onlineCharge.addedArmies)

        val selfOnlineIgnored = RiskTerritoryChargeDetector.detectEnemyCharge(
            prev = prevOnline,
            next = nextOnline,
            localPlayerId = "remote_p2",
            previousTurnCharges = emptyMap(),
        )
        assertNull("Online acting player should not see enemy charge FX for self", selfOnlineIgnored)

        // 5. Local human Pass-and-Play reinforce is ignored
        val prevHuman = prevReinforce.copy(
            activePlayerIndex = humanIdx,
            phase = RiskPhase.REINFORCE.name,
        )
        val nextHuman = prevHuman.copy(
            revision = prevHuman.revision + 1,
            territories = prevHuman.territories + (
                terCId to RiskTerritoryState(terCId, ownerId = human.id, armies = 5)
            ),
        )
        val humanCharge = RiskTerritoryChargeDetector.detectEnemyCharge(
            prev = prevHuman,
            next = nextHuman,
            localPlayerId = human.id,
            previousTurnCharges = emptyMap(),
        )
        assertNull("Local human reinforcement must not trigger enemy charge FX", humanCharge)

        // 6. Combat resolution (with lastBattleReport) must not misclassify occupation as charge FX
        val nextCombat = nextReinforce1.copy(
            lastBattleReport = RiskBattleReport(
                attackerId = bot.id,
                defenderId = human.id,
                fromTerritoryId = terBId,
                toTerritoryId = terAId,
                attackerDice = listOf(6, 5),
                defenderDice = listOf(1),
                attackerLosses = 0,
                defenderLosses = 1,
                conquered = true,
            ),
        )
        val combatIgnored = RiskTerritoryChargeDetector.detectEnemyCharge(
            prev = prevReinforce,
            next = nextCombat,
            localPlayerId = human.id,
            previousTurnCharges = emptyMap(),
        )
        assertNull("Combat transition must not emit enemy charge FX", combatIgnored)
    }

    @Test
    fun worldMapDisplaysBoldEnemyChargeCalloutAndRendersSurgeFxCleanly() {
        val base = createSampleState()
        val bot = base.players.first { it.isBot }
        val botIdx = base.players.indexOfFirst { it.id == bot.id }

        val targetDef = RiskWorldAtlas.territories.first { it.neighbors.isNotEmpty() }
        val sourceDef = RiskWorldAtlas.byId[targetDef.neighbors.first()]!!

        val updatedTerritories = base.territories + mapOf(
            targetDef.id to RiskTerritoryState(targetDef.id, ownerId = bot.id, armies = 6),
            sourceDef.id to RiskTerritoryState(sourceDef.id, ownerId = bot.id, armies = 3),
        )
        val state = base.copy(
            activePlayerIndex = botIdx,
            phase = RiskPhase.REINFORCE.name,
            territories = updatedTerritories,
        )

        val activeChargeState = mutableStateOf(
            RiskTerritoryChargeEvent(
                eventId = "charge-test-1",
                playerId = bot.id,
                playerName = bot.name,
                playerColorIndex = bot.colorIndex,
                territoryId = targetDef.id,
                addedArmies = 4,
                totalAddedThisTurnOnTerritory = 4,
                resultingArmies = 6,
                fromTerritoryId = null,
                turnNumber = 1,
            ),
        )
        val turnChargesState = mutableStateOf(mapOf(targetDef.id to 4))

        composeTestRule.setContent {
            RiskWorldMapCanvas(
                state = state,
                strings = RiskStringBundle(isPersian = false),
                selectedOriginId = null,
                selectedTargetId = null,
                lastConqueredTerritoryId = null,
                onTerritoryTapped = {},
                activeTerritoryCharge = activeChargeState.value,
                activeEnemyTurnCharges = turnChargesState.value,
            )
        }

        val callout = composeTestRule.onNodeWithTag("risk_enemy_charge_callout")
        callout.assertIsDisplayed()
        callout.assertTextContains("CHARGING", substring = true)
        callout.assertTextContains(bot.name, substring = true)
        callout.assertTextContains("+4", substring = true)
        callout.assertTextContains(targetDef.nameEn, substring = true)

        // Transition to FORTIFYING event with source -> target march arc
        composeTestRule.runOnIdle {
            activeChargeState.value = activeChargeState.value.copy(
                eventId = "charge-test-2",
                addedArmies = 3,
                totalAddedThisTurnOnTerritory = 7,
                resultingArmies = 9,
                fromTerritoryId = sourceDef.id,
            )
            turnChargesState.value = mapOf(targetDef.id to 7)
        }
        composeTestRule.waitForIdle()

        callout.assertIsDisplayed()
        callout.assertTextContains("FORTIFYING", substring = true)
        callout.assertTextContains(bot.name, substring = true)
        callout.assertTextContains("+3", substring = true)
        callout.assertTextContains(sourceDef.nameEn, substring = true)
        callout.assertTextContains(targetDef.nameEn, substring = true)
    }

    @Test
    fun `charge fx render gate clears immediately when active event clears or finishes`() {
        val sample = RiskTerritoryChargeEvent(
            eventId = "charge_rev5_p2_brazil",
            playerId = "p2",
            playerName = "Bot",
            playerColorIndex = 1,
            territoryId = "brazil",
            addedArmies = 3,
            totalAddedThisTurnOnTerritory = 3,
            resultingArmies = 6,
        )
        assertTrue(RiskTerritoryChargeDetector.isChargeFxRenderable(sample, sample, 0.0f))
        assertTrue(RiskTerritoryChargeDetector.isChargeFxRenderable(sample, sample, 0.5f))
        // Completed progress must stop rendering even if event hasn't cleared yet
        assertFalse(RiskTerritoryChargeDetector.isChargeFxRenderable(sample, sample, 0.995f))
        assertFalse(RiskTerritoryChargeDetector.isChargeFxRenderable(sample, sample, 1.0f))
        // Mid-flight cancellation / clearing active event must stop rendering immediately even at progress=0.5f
        assertFalse(RiskTerritoryChargeDetector.isChargeFxRenderable(null, sample, 0.5f))
        // Mismatched eventIds must never render stale event bubbles
        assertFalse(
            RiskTerritoryChargeDetector.isChargeFxRenderable(
                activeEvent = sample.copy(eventId = "charge_rev6_p2_peru"),
                renderedEvent = sample,
                progress = 0.4f,
            ),
        )
    }

    @Test
    fun `clearing activeTerritoryCharge mid-flight and after completion leaves zero lingering callout`() {
        val base = RiskEngine.createNewMatch(
            seats = listOf(
                LobbySeat(id = "p1", name = "Human", colorIndex = 0, isBot = false),
                LobbySeat(id = "p2", name = "Napoleon", colorIndex = 2, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = RiskVictoryMode.WORLD_DOMINATION,
            setupStyle = RiskSetupStyle.AUTO_DEAL,
            sessionId = "charge-clear-test",
            random = Random(31L),
        )
        val bot = base.players[1]
        val targetDef = RiskWorldAtlas.territories.first()

        val initialCharge = RiskTerritoryChargeEvent(
            eventId = "charge-clear-1",
            playerId = bot.id,
            playerName = bot.name,
            playerColorIndex = bot.colorIndex,
            territoryId = targetDef.id,
            addedArmies = 4,
            totalAddedThisTurnOnTerritory = 4,
            resultingArmies = 8,
            fromTerritoryId = null,
            turnNumber = 1,
        )
        val activeChargeState = mutableStateOf<RiskTerritoryChargeEvent?>(initialCharge)
        val turnChargesState = mutableStateOf(mapOf(targetDef.id to 4))

        composeTestRule.mainClock.autoAdvance = false
        try {
            composeTestRule.setContent {
                RiskWorldMapCanvas(
                    state = base,
                    strings = RiskStringBundle(isPersian = false),
                    selectedOriginId = null,
                    selectedTargetId = null,
                    lastConqueredTerritoryId = null,
                    onTerritoryTapped = {},
                    activeTerritoryCharge = activeChargeState.value,
                    activeEnemyTurnCharges = turnChargesState.value,
                )
            }

            // Mid-flight (450ms into 1050ms animation)
            composeTestRule.mainClock.advanceTimeBy(450L)
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("risk_enemy_charge_callout").assertIsDisplayed()

            // Simulate early interruption (e.g. bot transitions immediately to attack or turn ends)
            composeTestRule.runOnIdle {
                activeChargeState.value = null
                turnChargesState.value = emptyMap()
            }
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("risk_enemy_charge_callout").assertDoesNotExist()

            // Second charge runs past full 1050ms duration and clears cleanly with auto-advance enabled
            composeTestRule.mainClock.autoAdvance = true
            composeTestRule.runOnIdle {
                activeChargeState.value = initialCharge.copy(eventId = "charge-clear-2")
                turnChargesState.value = mapOf(targetDef.id to 4)
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("risk_enemy_charge_callout").assertIsDisplayed()

            composeTestRule.runOnIdle {
                activeChargeState.value = null
                turnChargesState.value = emptyMap()
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("risk_enemy_charge_callout").assertDoesNotExist()
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }
    }
}

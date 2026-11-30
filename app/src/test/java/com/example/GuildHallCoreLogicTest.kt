package com.example

import com.example.core.update.GitHubUpdateManager
import com.example.core.update.UpdateCheckState
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.ActionTypes
import com.example.games.chinatown.model.BuildingPlacementState
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.LobbySeat
import com.example.games.chinatown.model.PlayerAction
import com.example.games.chinatown.model.StagedBuildPlacement
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuildHallCoreLogicTest {

    @Test
    fun `BuildingPlacementState caps unfinalized history to last 3 actions and supports pop and lot removal`() {
        var state = BuildingPlacementState()
        assertFalse(state.canUndo)
        assertEquals(3, state.remainingUndoSlots)

        val a1 = StagedBuildPlacement("p1", 1, BusinessType.TEA_HOUSE.name)
        val a2 = StagedBuildPlacement("p1", 2, BusinessType.FLORIST.name)
        val a3 = StagedBuildPlacement("p1", 3, BusinessType.LAUNDRY.name)
        val a4 = StagedBuildPlacement("p1", 4, BusinessType.DIM_SUM.name)

        state = state
            .recordPlacement(a1)
            .recordPlacement(a2)
            .recordPlacement(a3)
            .recordPlacement(a4)

        assertEquals(BuildingPlacementState.MAX_UNDO_HISTORY, state.undoCount)
        assertEquals(listOf(a2, a3, a4), state.recentActions)
        assertFalse(state.isStagedLot(1))
        assertTrue(state.isStagedLot(4))

        val (popped, afterPop) = state.popLast()
        assertEquals(a4, popped)
        assertEquals(listOf(a2, a3), afterPop.recentActions)

        val (lifted, afterLift) = afterPop.removeForLot(2)
        assertEquals(a2, lifted)
        assertEquals(listOf(a3), afterLift.recentActions)

        assertTrue(afterLift.clear().recentActions.isEmpty())
    }

    @Test
    fun `ChinatownEngine UNDO_BUILD reverts last 3 unfinalized placements and blocks after confirmation`() {
        val seats = listOf(
            LobbySeat("p1", "Mei", 0),
            LobbySeat("p2", "Ray", 1),
            LobbySeat("p3", "Lin", 2),
        )
        val base = ChinatownEngine.createNewGame("undo_test", GameMode.PASS_AND_PLAY, seats, seed = 42L)
        val ownedLots = listOf(1, 2, 3, 4)
        val updatedBoard = base.boardLots.toMutableMap()
        ownedLots.forEach { lotId ->
            updatedBoard[lotId.toString()] = base.lot(lotId).copy(ownerId = "p1", businessType = null)
        }
        val startingHand = listOf(
            BusinessType.TEA_HOUSE.name,
            BusinessType.FLORIST.name,
            BusinessType.LAUNDRY.name,
            BusinessType.DIM_SUM.name,
        )
        var state = base.copy(
            phase = GamePhase.BUILD.name,
            boardLots = updatedBoard,
            players = base.players.map { p ->
                if (p.id == "p1") p.copy(shopHand = startingHand, doneBuilding = false) else p
            },
        )

        // Place 4 shops -> only last 3 remain in BuildingPlacementState undo buffer
        ownedLots.zip(startingHand).forEachIndexed { idx, (lotId, shop) ->
            state = ChinatownEngine.applyAction(
                state,
                PlayerAction(
                    actionId = "place_$idx",
                    senderId = "p1",
                    actionType = ActionTypes.PLACE_SHOP,
                    targetLotId = lotId,
                    shopType = shop,
                ),
            ).getOrThrow()
        }

        val placementState = state.buildingPlacementStateFor("p1")
        assertEquals(3, placementState.undoCount)
        assertEquals(listOf(2, 3, 4), placementState.recentActions.map { it.lotId })

        // Undo last (lot #4)
        state = ChinatownEngine.applyAction(
            state,
            PlayerAction(actionId = "undo_last", senderId = "p1", actionType = ActionTypes.UNDO_BUILD),
        ).getOrThrow()
        assertNull(state.lot(4).businessType)
        assertTrue(state.playerById("p1")!!.shopHand.contains(BusinessType.DIM_SUM.name))
        assertEquals(2, state.buildingPlacementStateFor("p1").undoCount)

        // Lift specific lot #2
        state = ChinatownEngine.applyAction(
            state,
            PlayerAction(
                actionId = "undo_lot2",
                senderId = "p1",
                actionType = ActionTypes.UNDO_BUILD,
                targetLotId = 2,
            ),
        ).getOrThrow()
        assertNull(state.lot(2).businessType)
        assertEquals(1, state.buildingPlacementStateFor("p1").undoCount)

        // Finalize building -> undo must be rejected
        state = ChinatownEngine.applyAction(
            state,
            PlayerAction(
                actionId = "done_p1",
                senderId = "p1",
                actionType = ActionTypes.TOGGLE_DONE_BUILDING,
                doneFlag = true,
            ),
        ).getOrThrow()
        val blockedUndo = ChinatownEngine.applyAction(
            state,
            PlayerAction(actionId = "undo_after_done", senderId = "p1", actionType = ActionTypes.UNDO_BUILD),
        )
        assertTrue(blockedUndo.isFailure)
    }

    @Test
    fun `GitHubUpdateManager uses OkHttp GitHub API v3 headers and detects newer APK release`() = runTest {
        var capturedAccept: String? = null
        var capturedApiVersion: String? = null
        var capturedUrl: String? = null

        val mockJson = """
            {
              "tag_name": "v1.4.0",
              "name": "GuildHall v1.4.0",
              "body": "- Added Risk parchment map\n- Added Chinatown undo",
              "html_url": "https://github.com/mkiani12/GuildHall/releases/tag/v1.4.0",
              "published_at": "2026-11-30T10:00:00Z",
              "assets": [
                {
                  "name": "GuildHall-v1.4.0-release.apk",
                  "content_type": "application/vnd.android.package-archive",
                  "size": 18432000,
                  "browser_download_url": "https://github.com/mkiani12/GuildHall/releases/download/v1.4.0/GuildHall-v1.4.0-release.apk"
                }
              ]
            }
        """.trimIndent()

        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                capturedUrl = req.url.toString()
                capturedAccept = req.header("Accept")
                capturedApiVersion = req.header("X-GitHub-Api-Version")
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(mockJson.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val manager = GitHubUpdateManager(httpClient = client)
        val result = manager.checkForUpdates(currentVersion = "1.0.0")

        assertEquals(GitHubUpdateManager.LATEST_RELEASE_API_URL, capturedUrl)
        assertEquals("application/vnd.github+json", capturedAccept)
        assertEquals(GitHubUpdateManager.GITHUB_API_VERSION, capturedApiVersion)
        assertTrue(result is UpdateCheckState.UpdateAvailable)

        val update = result as UpdateCheckState.UpdateAvailable
        assertEquals("v1.4.0", update.release.tagName)
        assertEquals("GuildHall-v1.4.0-release.apk", update.release.apkAssetName)
        assertNotNull(update.release.apkDownloadUrl)
        assertEquals(1, update.release.assets.size)

        val sameResult = manager.checkForUpdates(currentVersion = "1.4.0")
        assertTrue(sameResult is UpdateCheckState.UpToDate)

        val notFoundClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(404)
                    .message("Not Found")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
        val noneResult = GitHubUpdateManager(httpClient = notFoundClient).checkForUpdates("1.0.0")
        assertTrue(noneResult is UpdateCheckState.NoReleasesYet)
    }
}

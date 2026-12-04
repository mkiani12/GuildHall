package com.example.core.multiplayer.nearby

import android.Manifest
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.profile.UserPreferencesStore
import com.example.core.registry.GameCatalog
import com.example.games.chinatown.model.LobbySeat
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NearbyBeaconAndReconnectTest {

    @Test
    fun beaconRejectsPhantomGuildHallUnformattedWrongGameWrongServiceAndSelfHosted() {
        val localId = "gh_self123456"
        val serviceId = "com.guildhall.nearby.risk.v2"

        // Phantom / raw app-name / legacy unformatted endpoints must NEVER pass validation
        assertNull(NearbyTableBeacon.parse("GuildHall", GameCatalog.RISK_ID, localId, serviceId, serviceId))
        assertNull(NearbyTableBeacon.parse("guildhall", GameCatalog.RISK_ID, localId, serviceId, serviceId))
        assertNull(NearbyTableBeacon.parse("Guild Commander", GameCatalog.RISK_ID, localId, serviceId, serviceId))
        assertNull(NearbyTableBeacon.parse("", GameCatalog.RISK_ID, localId, serviceId, serviceId))
        assertNull(NearbyTableBeacon.parse("GH1|risk|host1|abc|L|Alice", GameCatalog.RISK_ID, localId, serviceId, serviceId))

        // Valid beacon for Risk
        val encodedRisk = NearbyTableBeacon.encode(
            gameId = GameCatalog.RISK_ID,
            hostPlayerId = "gh_host999999",
            sessionNonce = "n12345",
            inMatch = false,
            displayName = "Commander | Sara",
        )
        val parsedRisk = NearbyTableBeacon.parse(
            rawEndpointName = encodedRisk,
            expectedGameId = GameCatalog.RISK_ID,
            localPlayerId = localId,
            expectedServiceId = serviceId,
            actualServiceId = serviceId,
        )
        assertNotNull(parsedRisk)
        assertEquals(GameCatalog.RISK_ID, parsedRisk!!.gameId)
        assertEquals("gh_host999999", parsedRisk.hostPlayerId)
        assertEquals("n12345", parsedRisk.sessionNonce)
        assertFalse(parsedRisk.inMatch)
        assertEquals("Commander   Sara", parsedRisk.displayName)

        // Wrong game must be rejected (e.g., Risk room scanned inside Chinatown lobby)
        assertNull(
            NearbyTableBeacon.parse(
                rawEndpointName = encodedRisk,
                expectedGameId = GameCatalog.CHINATOWN_ID,
                localPlayerId = localId,
                expectedServiceId = serviceId,
                actualServiceId = serviceId,
            )
        )

        // Wrong serviceId must be rejected
        assertNull(
            NearbyTableBeacon.parse(
                rawEndpointName = encodedRisk,
                expectedGameId = GameCatalog.RISK_ID,
                localPlayerId = localId,
                expectedServiceId = serviceId,
                actualServiceId = "com.other.service",
            )
        )

        // Self-advertised beacon must be rejected so a host never sees their own phantom table
        val selfBeacon = NearbyTableBeacon.encode(
            gameId = GameCatalog.RISK_ID,
            hostPlayerId = localId,
            sessionNonce = "n99999",
            inMatch = true,
            displayName = "My Table",
        )
        assertNull(
            NearbyTableBeacon.parse(
                rawEndpointName = selfBeacon,
                expectedGameId = GameCatalog.RISK_ID,
                localPlayerId = localId,
                expectedServiceId = serviceId,
                actualServiceId = serviceId,
            )
        )

        // In-match Persian host beacon round-trips cleanly
        val persianMatchBeacon = NearbyTableBeacon.encode(
            gameId = GameCatalog.CHINATOWN_ID,
            hostPlayerId = "gh_host_fa01",
            sessionNonce = "fa8812",
            inMatch = true,
            displayName = "میزبان آرتین",
        )
        val parsedFa = NearbyTableBeacon.parse(
            rawEndpointName = persianMatchBeacon,
            expectedGameId = GameCatalog.CHINATOWN_ID,
            localPlayerId = localId,
        )
        assertNotNull(parsedFa)
        assertTrue(parsedFa!!.inMatch)
        assertEquals("میزبان آرتین", parsedFa.displayName)
    }

    @Test
    fun mergeDiscoveredTableDeduplicatesByBothHostPlayerIdAndEndpointId() {
        val t1 = DiscoveredTable(
            endpointId = "ep_wifi_1",
            tableName = "Host A",
            gameId = GameCatalog.RISK_ID,
            hostPlayerId = "gh_host_a",
            sessionNonce = "s1",
            inMatch = false,
        )
        val t1RestartedBt = t1.copy(
            endpointId = "ep_bt_2",
            sessionNonce = "s2",
            inMatch = true,
        )
        val t2 = DiscoveredTable(
            endpointId = "ep_wifi_3",
            tableName = "Host B",
            gameId = GameCatalog.RISK_ID,
            hostPlayerId = "gh_host_b",
            sessionNonce = "s3",
            inMatch = false,
        )

        val step1 = NearbyTableBeacon.mergeDiscoveredTable(emptyList(), t1)
        val step2 = NearbyTableBeacon.mergeDiscoveredTable(step1, t1RestartedBt)
        val step3 = NearbyTableBeacon.mergeDiscoveredTable(step2, t2)

        assertEquals(1, step2.size)
        assertEquals("ep_bt_2", step2.single().endpointId)
        assertTrue(step2.single().inMatch)

        assertEquals(2, step3.size)
        assertEquals(setOf("gh_host_a", "gh_host_b"), step3.map { it.hostPlayerId }.toSet())
    }

    @Test
    fun upsertLobbySeatNeverDuplicatesSamePlayerId() {
        val hostSeat = LobbySeat(
            id = "gh_host_1",
            name = "Host",
            colorIndex = 0,
            ready = true,
            host = true,
            avatarId = 0,
        )
        val afterFirstJoin = NearbySeatReconciler.upsertLobbySeat(
            currentSeats = listOf(hostSeat),
            incomingPlayerId = "gh_guest_1",
            incomingName = "Ali",
            incomingAvatarId = 2,
            maxPlayers = 6,
        )
        assertEquals(2, afterFirstJoin.size)
        assertEquals("gh_guest_1", afterFirstJoin[1].id)
        assertEquals(1, afterFirstJoin[1].colorIndex)

        // Same player reconnects to lobby with updated name & avatar -> updated in place, no duplicate!
        val afterReconnect = NearbySeatReconciler.upsertLobbySeat(
            currentSeats = afterFirstJoin,
            incomingPlayerId = "gh_guest_1",
            incomingName = "Ali Commander",
            incomingAvatarId = 4,
            maxPlayers = 6,
        )
        assertEquals(2, afterReconnect.size)
        assertEquals("Ali Commander", afterReconnect[1].name)
        assertEquals(4, afterReconnect[1].avatarId)
        assertEquals(1, afterReconnect[1].colorIndex)
    }

    @Test
    fun liveMatchReconnectReclaimsExactSeatByIdOrFallbackAndRejectsStrangers() {
        val seats = listOf(
            NearbySeatReconciler.LiveSeatCandidate(
                playerId = "gh_host_1",
                name = "Host",
                avatarId = 0,
                isHost = true,
                isBot = false,
                isOriginalHumanSeat = true,
                isDisconnected = false,
                isEliminated = false,
            ),
            NearbySeatReconciler.LiveSeatCandidate(
                playerId = "gh_guest_a",
                name = "Nima",
                avatarId = 3,
                isHost = false,
                isBot = true,
                isOriginalHumanSeat = true,
                isDisconnected = true,
                isEliminated = false,
            ),
            NearbySeatReconciler.LiveSeatCandidate(
                playerId = "gh_guest_b",
                name = "Mina",
                avatarId = 5,
                isHost = false,
                isBot = false,
                isOriginalHumanSeat = true,
                isDisconnected = false,
                isEliminated = false,
            ),
        )

        // 1. Primary path: returning guest presents their persistent device playerId
        val byId = NearbySeatReconciler.resolveLiveMatchReconnect(
            seats = seats,
            incomingPlayerId = "gh_guest_a",
            incomingName = "Nima Renamed",
            incomingAvatarId = 1,
        )
        assertTrue(byId is NearbySeatReconciler.LiveReconnectMatch.Reclaimed)
        val reclaimedById = byId as NearbySeatReconciler.LiveReconnectMatch.Reclaimed
        assertEquals("gh_guest_a", reclaimedById.canonicalPlayerId)
        assertFalse(reclaimedById.reassignedId)

        // 2. Fallback path: guest cleared app data so ID changed, but matches disconnected/bot-held human seat by name + avatar
        val byFallback = NearbySeatReconciler.resolveLiveMatchReconnect(
            seats = seats,
            incomingPlayerId = "gh_new_device_id",
            incomingName = "  nima  ",
            incomingAvatarId = 3,
        )
        assertTrue(byFallback is NearbySeatReconciler.LiveReconnectMatch.Reclaimed)
        val reclaimedByFallback = byFallback as NearbySeatReconciler.LiveReconnectMatch.Reclaimed
        assertEquals("gh_guest_a", reclaimedByFallback.canonicalPlayerId)
        assertTrue(reclaimedByFallback.reassignedId)

        // 3. Stranger mid-match MUST be rejected (never added as a duplicate seat)
        val stranger = NearbySeatReconciler.resolveLiveMatchReconnect(
            seats = seats,
            incomingPlayerId = "gh_stranger_99",
            incomingName = "Unknown Guest",
            incomingAvatarId = 2,
        )
        assertEquals(NearbySeatReconciler.LiveReconnectMatch.RejectedAlreadyInProgress, stranger)

        // 4. Connected player's name cannot be hijacked via fallback by another device ID
        val hijackAttempt = NearbySeatReconciler.resolveLiveMatchReconnect(
            seats = seats,
            incomingPlayerId = "gh_other_device",
            incomingName = "Mina",
            incomingAvatarId = 5,
        )
        assertEquals(NearbySeatReconciler.LiveReconnectMatch.RejectedAlreadyInProgress, hijackAttempt)
    }

    @Test
    fun devicePlayerIdPersistsStablyAcrossRepeatedCalls() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = UserPreferencesStore(context)

        val first = store.getOrCreateDevicePlayerId()
        val second = store.getOrCreateDevicePlayerId()

        assertTrue("Device ID must use gh_ prefix, got $first", first.startsWith("gh_"))
        assertEquals("Device ID must remain stable across calls/restarts", first, second)
    }

    @Test
    fun nearbyRadioHelperSelectsExactSdkPermissionsAndDiagnosesRadioError8007() {
        // Android 13+ (API 33+): must NOT request ACCESS_FINE_LOCATION (manifest maxSdkVersion=32)
        val api34Perms = NearbyRadioHelper.requiredPermissionsForSdk(34)
        assertTrue(Manifest.permission.BLUETOOTH_SCAN in api34Perms)
        assertTrue(Manifest.permission.BLUETOOTH_ADVERTISE in api34Perms)
        assertTrue(Manifest.permission.BLUETOOTH_CONNECT in api34Perms)
        assertTrue(Manifest.permission.NEARBY_WIFI_DEVICES in api34Perms)
        assertFalse(Manifest.permission.ACCESS_FINE_LOCATION in api34Perms)

        // Android 12 (API 31-32): requires BT perms + ACCESS_FINE_LOCATION, not NEARBY_WIFI_DEVICES
        val api31Perms = NearbyRadioHelper.requiredPermissionsForSdk(31)
        assertTrue(Manifest.permission.BLUETOOTH_ADVERTISE in api31Perms)
        assertTrue(Manifest.permission.ACCESS_FINE_LOCATION in api31Perms)
        assertFalse(Manifest.permission.NEARBY_WIFI_DEVICES in api31Perms)

        // Android 11 (API 30): requires ACCESS_FINE_LOCATION
        val api30Perms = NearbyRadioHelper.requiredPermissionsForSdk(30)
        assertEquals(listOf(Manifest.permission.ACCESS_FINE_LOCATION), api30Perms)

        // STATUS_RADIO_ERROR (8007) and already-advertising/discovering must be retryable
        assertTrue(NearbyRadioHelper.isRetryableRadioError(ConnectionsStatusCodes.STATUS_RADIO_ERROR))
        assertTrue(NearbyRadioHelper.isRetryableRadioError(ConnectionsStatusCodes.STATUS_ALREADY_ADVERTISING))
        assertTrue(NearbyRadioHelper.isRetryableRadioError(ConnectionsStatusCodes.STATUS_ALREADY_DISCOVERING))
        assertFalse(NearbyRadioHelper.isRetryableRadioError(ConnectionsStatusCodes.STATUS_CONNECTION_REJECTED))

        // Diagnostics replace cryptic 8007 code with clear actionable steps
        val btWifiOff = NearbyRadioHelper.diagnoseRadioError(
            isHosting = true,
            statusCode = ConnectionsStatusCodes.STATUS_RADIO_ERROR,
            fallbackMessage = "8007: STATUS_RADIO_ERROR",
            snapshot = RadioHardwareSnapshot(bluetoothEnabled = false, wifiEnabled = false, locationEnabled = true, sdkInt = 34),
        )
        assertTrue(btWifiOff.contains("Bluetooth and Wi-Fi are turned off"))
        assertFalse(btWifiOff.contains("8007"))

        val btOffOnly = NearbyRadioHelper.diagnoseRadioError(
            isHosting = true,
            statusCode = ConnectionsStatusCodes.STATUS_RADIO_ERROR,
            fallbackMessage = "8007: STATUS_RADIO_ERROR",
            snapshot = RadioHardwareSnapshot(bluetoothEnabled = false, wifiEnabled = true, locationEnabled = true, sdkInt = 34),
        )
        assertTrue(btOffOnly.contains("Bluetooth is turned off"))

        val radiosBusy = NearbyRadioHelper.diagnoseRadioError(
            isHosting = true,
            statusCode = ConnectionsStatusCodes.STATUS_RADIO_ERROR,
            fallbackMessage = "8007: STATUS_RADIO_ERROR",
            snapshot = RadioHardwareSnapshot(bluetoothEnabled = true, wifiEnabled = true, locationEnabled = true, sdkInt = 34),
        )
        assertTrue(radiosBusy.contains("radio is busy or unavailable"))
    }
}

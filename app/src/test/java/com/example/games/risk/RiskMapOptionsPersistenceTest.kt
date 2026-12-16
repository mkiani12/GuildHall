package com.example.games.risk

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.core.profile.UserPreferencesStore
import com.example.games.risk.viewmodel.RiskSessionViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RiskMapOptionsPersistenceTest {

    private val app: Application
        get() = ApplicationProvider.getApplicationContext()

    @After
    fun resetMapOptionPreferences() = runBlocking {
        val store = UserPreferencesStore(app)
        store.saveRiskMapAutoZoomEnabled(true)
        store.saveRiskShowOtherPlayersDiceRolls(true)
        store.saveRiskShowOwnerFlagsLayer(true)
    }

    @Test
    fun mapOptionTogglesPersistAndReloadInFreshViewModel() = runBlocking {
        val store = UserPreferencesStore(app)
        store.saveRiskMapAutoZoomEnabled(true)
        store.saveRiskShowOtherPlayersDiceRolls(true)
        store.saveRiskShowOwnerFlagsLayer(true)

        val firstViewModel = RiskSessionViewModel(app)
        firstViewModel.toggleMapAutoZoom()
        firstViewModel.toggleShowOtherPlayersDiceRolls()
        firstViewModel.toggleShowOwnerFlagsLayer()
        shadowOf(Looper.getMainLooper()).idle()

        assertFalse(firstViewModel.uiState.value.mapAutoZoomEnabled)
        assertFalse(firstViewModel.uiState.value.showOtherPlayersDiceRolls)
        assertFalse(firstViewModel.uiState.value.showOwnerFlagsLayer)

        withTimeout(5_000) {
            while (
                store.riskMapAutoZoomEnabled.first() ||
                store.riskShowOtherPlayersDiceRolls.first() ||
                store.riskShowOwnerFlagsLayer.first()
            ) {
                shadowOf(Looper.getMainLooper()).idle()
                delay(25)
            }
        }

        val restartedViewModel = RiskSessionViewModel(app)
        withTimeout(5_000) {
            while (
                restartedViewModel.uiState.value.mapAutoZoomEnabled ||
                restartedViewModel.uiState.value.showOtherPlayersDiceRolls ||
                restartedViewModel.uiState.value.showOwnerFlagsLayer
            ) {
                shadowOf(Looper.getMainLooper()).idle()
                delay(25)
            }
        }

        assertFalse(restartedViewModel.uiState.value.mapAutoZoomEnabled)
        assertFalse(restartedViewModel.uiState.value.showOtherPlayersDiceRolls)
        assertFalse(restartedViewModel.uiState.value.showOwnerFlagsLayer)
    }
}

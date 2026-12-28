package com.example.a214085_hehoule_rimaniza_project2

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.example.a214085_hehoule_rimaniza_project2.data.*
import com.example.a214085_hehoule_rimaniza_project2.data.repository.*
import com.example.a214085_hehoule_rimaniza_project2.sensors.LocationSource
import com.example.a214085_hehoule_rimaniza_project2.viewmodel.HydrationViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectedViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()
    private val location = FakeLocation()
    private val weather = FakeWeather()
    private val cloud = FakeCommunity()
    private lateinit var vm: HydrationViewModel
    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        vm = ViewModelProvider(store, HydrationViewModel.factory(LocalData(), weather, location, cloud))[HydrationViewModel::class.java]
    }
    @After fun cleanup() { store.clear(); Dispatchers.resetMain() }

    @Test fun locationIsPassedToApiAndResultAppears() = runTest(dispatcher) {
        vm.locateAndLoadWeather(); advanceUntilIdle()
        assertEquals(location.position, weather.received)
        assertEquals(31.5, vm.connectedUiState.value.weather!!.temperatureC, 0.001)
        assertFalse(vm.connectedUiState.value.isLocating)
        assertFalse(vm.connectedUiState.value.isWeatherLoading)
    }
    @Test fun deniedPermissionDoesNotCallApi() = runTest(dispatcher) {
        location.failure = SecurityException()
        vm.locateAndLoadWeather(); advanceUntilIdle()
        assertNull(weather.received)
        assertNull(vm.connectedUiState.value.position)
        assertNotNull(vm.connectedUiState.value.weatherError)
    }
    @Test fun apiFailureKeepsLocationAndAllowsRetry() = runTest(dispatcher) {
        weather.fail = true
        vm.locateAndLoadWeather(); advanceUntilIdle()
        assertNotNull(vm.connectedUiState.value.position)
        assertNull(vm.connectedUiState.value.weather)
        assertNotNull(vm.connectedUiState.value.weatherError)
        weather.fail = false
        vm.locateAndLoadWeather(); advanceUntilIdle()
        assertNotNull(vm.connectedUiState.value.weather)
        assertNull(vm.connectedUiState.value.weatherError)
    }
    @Test fun leavingPageCancelsLocationAndNeverFetchesWeather() = runTest(dispatcher) {
        location.wait = true
        vm.locateAndLoadWeather(); runCurrent()
        vm.stopLocationRequest(); advanceUntilIdle()
        assertTrue(location.wasCancelled)
        assertFalse(vm.connectedUiState.value.isLocating)
        assertNull(weather.received)
    }
    @Test fun noUploadWithoutConsentOrAccurateFreshLocation() = runTest(dispatcher) {
        assertNotNull(vm.publishPoint("Library", "", true))
        location.position = location.position.copy(accuracyMeters = 200f)
        vm.locateAndLoadWeather(); advanceUntilIdle()
        assertNotNull(vm.publishPoint("Library", "", true))
        location.position = location.position.copy(accuracyMeters = 5f, capturedAtMillis = System.currentTimeMillis() - 700000)
        vm.locateAndLoadWeather(); advanceUntilIdle()
        assertNotNull(vm.publishPoint("Library", "", true))
        location.position = location.position.copy(capturedAtMillis = System.currentTimeMillis())
        vm.locateAndLoadWeather(); advanceUntilIdle()
        assertNotNull(vm.publishPoint("Library", "", false))
        assertEquals(0, cloud.published)
    }
    @Test fun successMessageWaitsForServerConfirmation() = runTest(dispatcher) {
        vm.locateAndLoadWeather(); advanceUntilIdle()
        cloud.ack = CompletableDeferred()
        assertNull(vm.publishPoint("Library", "Public entrance", true))
        runCurrent()
        assertTrue(vm.connectedUiState.value.isPublishing)
        assertFalse(vm.connectedUiState.value.cloudMessage.orEmpty().startsWith("Saved"))
        assertNotNull(vm.publishPoint("Library", "", true))
        cloud.ack!!.complete(Unit); advanceUntilIdle()
        assertEquals(1, cloud.published)
        assertFalse(vm.connectedUiState.value.isPublishing)
        assertTrue(vm.connectedUiState.value.cloudMessage.orEmpty().startsWith("Saved to Firestore"))
    }
    @Test fun failedCloudUploadDoesNotClaimSuccess() = runTest(dispatcher) {
        vm.locateAndLoadWeather(); advanceUntilIdle()
        cloud.fail = true
        vm.publishPoint("Library", "", true); advanceUntilIdle()
        assertNotNull(vm.connectedUiState.value.cloudError)
        assertNull(vm.connectedUiState.value.cloudMessage)
        assertFalse(vm.connectedUiState.value.isPublishing)
    }
    @Test fun cacheMetadataAndOwnershipAreRespected() = runTest(dispatcher) {
        vm.connectCommunity(); advanceUntilIdle()
        assertTrue(vm.connectedUiState.value.cloudFromCache)
        cloud.snapshots.value = CommunitySnapshot(listOf(
            RefillPoint("mine", "student", "Library", "", 3.0, 101.0, 1L, false),
            RefillPoint("other", "other-user", "Cafe", "", 3.0, 101.0, 1L, false)), false)
        advanceUntilIdle()
        assertFalse(vm.connectedUiState.value.cloudFromCache)
        vm.deletePoint("other"); advanceUntilIdle()
        assertNull(cloud.deleted)
        vm.deletePoint("mine"); advanceUntilIdle()
        assertEquals("mine", cloud.deleted)
    }

    @Test fun locationSortsExistingPointsWithoutPublishing() = runTest(dispatcher) {
        vm.connectCommunity()
        val far = RefillPoint("far", "someone", "Cafe", "", 3.93, 101.78, 2L, false)
        val close = far.copy(id = "near", latitude = 2.93, updatedAtMillis = 1L)
        cloud.snapshots.value = CommunitySnapshot(listOf(far, close), false)
        advanceUntilIdle()
        assertEquals("far", vm.connectedUiState.value.points.first().id)
        vm.locateAndLoadWeather()
        advanceUntilIdle()
        val sorted = vm.connectedUiState.value.points
        assertEquals("near", sorted.first().id)
        assertEquals(0.0, sorted.first().distanceKm!!, 0.001)
        assertEquals(111.195, sorted.last().distanceKm!!, 0.01)
        assertEquals(0, cloud.published)
    }

    private class FakeLocation : LocationSource {
        var position = DevicePosition(2.93, 101.78, 5f, System.currentTimeMillis(), "gps")
        var failure: Exception? = null
        var wait = false
        var wasCancelled = false
        override suspend fun currentPosition(): DevicePosition {
            failure?.let { throw it }
            if (wait) try { awaitCancellation() } finally { wasCancelled = true }
            return position
        }
    }
    private class FakeWeather : WeatherRepository {
        var received: DevicePosition? = null
        var fail = false
        override suspend fun fetch(position: DevicePosition): WeatherReading {
            received = position
            if (fail) throw IOException("Test network error")
            return WeatherReading(31.5, 70, 3, 1700000000, System.currentTimeMillis())
        }
    }
    private class FakeCommunity : CommunityRepository {
        override val isConfigured = true
        val snapshots = MutableStateFlow(CommunitySnapshot(emptyList(), true))
        var ack: CompletableDeferred<Unit>? = null
        var fail = false
        var published = 0
        var deleted: String? = null
        override suspend fun signIn() = "student"
        override fun observePoints() = snapshots
        override suspend fun publish(id: String, name: String, note: String, position: DevicePosition) {
            if (fail) throw IOException("Test write error")
            ack?.await(); published++
        }
        override suspend fun delete(id: String) { deleted = id }
    }
    private class LocalData : HydrationRepository {
        private val entries = MutableStateFlow<List<WaterEntry>>(emptyList())
        private val settings = MutableStateFlow<GoalSettings?>(GoalSettings())
        override fun getAll() = entries
        override fun observeSettings() = settings
        override suspend fun initialize() = Unit
        override suspend fun insert(entry: WaterEntry): Long = error("Unused in these tests")
        override suspend fun update(entry: WaterEntry) = Unit
        override suspend fun delete(id: Long) = Unit
        override suspend fun clearRecords() = Unit
        override suspend fun saveSettings(settings: GoalSettings) = Unit
    }
}

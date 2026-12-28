package com.example.a214085_hehoule_rimaniza_project2

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.example.a214085_hehoule_rimaniza_project2.data.GoalSettings
import com.example.a214085_hehoule_rimaniza_project2.data.WaterEntry
import com.example.a214085_hehoule_rimaniza_project2.data.repository.HydrationRepository
import com.example.a214085_hehoule_rimaniza_project2.viewmodel.HydrationViewModel
import com.example.a214085_hehoule_rimaniza_project2.viewmodel.SaveResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HydrationViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val stores = mutableListOf<ViewModelStore>()
    private val repository = FakeRepository()
    private lateinit var vm: HydrationViewModel

    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        vm = newViewModel()
    }
    private fun newViewModel(): HydrationViewModel {
        val store = ViewModelStore().also { stores.add(it) }
        return ViewModelProvider(store, HydrationViewModel.factory(repository))[HydrationViewModel::class.java]
    }
    @After fun cleanup() {
        stores.forEach { it.clear() }
        Dispatchers.resetMain()
    }

    // 观察仓库的新数据，而不是手动向界面列表追加记录。
    @Test fun addEditDeleteUpdatesStatistics() = runTest(dispatcher) {
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isLoading)
        assertNull(vm.saveEntry(" Water ", "8"))
        advanceUntilIdle()
        assertNull(vm.saveEntry("Juice", "12"))
        advanceUntilIdle()
        assertEquals(20.0, vm.uiState.value.totalOz, 0.001)
        assertEquals(44.0, vm.uiState.value.remainingOz, 0.001)
        assertEquals(6, vm.uiState.value.cupsRemaining)
        val id = vm.uiState.value.entries.first().id
        assertEquals("Water", vm.uiState.value.entries.first().drinkName)
        assertNull(vm.saveEntry("Tea", "10.5", id))
        advanceUntilIdle()
        assertEquals(22.5, vm.uiState.value.totalOz, 0.001)
        assertNull(vm.deleteEntry(id))
        advanceUntilIdle()
        assertEquals(12.0, vm.uiState.value.totalOz, 0.001)
    }

    @Test fun invalidInputNeverWrites() = runTest(dispatcher) {
        advanceUntilIdle()
        for (input in listOf("", "0", "-2", "abc", "NaN", "Infinity", "0.01", "10001")) {
            assertNotNull(vm.saveEntry("Water", input))
        }
        assertNotNull(vm.saveEntry(" ", "8"))
        assertNotNull(vm.saveEntry("Water", "8", 99))
        assertNotNull(vm.updateGoal("0", "8"))
        assertNotNull(vm.updateGoal("64", "0"))
        advanceUntilIdle()
        assertTrue(repository.records.value.isEmpty())
        assertEquals(64.0, vm.uiState.value.dailyGoalOz, 0.001)
    }

    @Test fun failedWriteHasNoSuccessEventAndCanRetry() = runTest(dispatcher) {
        advanceUntilIdle()
        repository.failWrites = true
        val event = backgroundScope.async { vm.saveResults.first() }
        vm.saveEntry("Water", "8")
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.operationError)
        assertTrue(vm.uiState.value.entries.isEmpty())
        assertFalse(vm.uiState.value.isSaving)
        assertFalse(event.isCompleted)
        repository.failWrites = false
        vm.dismissError()
        vm.saveEntry("Water", "8")
        advanceUntilIdle()
        assertEquals(SaveResult.RECORD_SAVED, event.await())
        assertEquals(8.0, vm.uiState.value.totalOz, 0.001)
    }

    @Test fun duplicateTapIsBlockedWhileSaving() = runTest(dispatcher) {
        advanceUntilIdle()
        assertNull(vm.saveEntry("Water", "8"))
        assertNotNull(vm.saveEntry("Water", "8"))
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.entries.size)
    }

    @Test fun targetChangeAndClearKeepSettings() = runTest(dispatcher) {
        advanceUntilIdle()
        vm.saveEntry("Water", "80")
        advanceUntilIdle()
        assertEquals(0.0, vm.uiState.value.remainingOz, 0.001)
        assertEquals(100, vm.uiState.value.percent)
        vm.updateGoal("100", "12")
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.cupsRemaining)
        vm.startNewDay()
        advanceUntilIdle()
        assertEquals(0.0, vm.uiState.value.totalOz, 0.001)
        assertEquals(100.0, vm.uiState.value.dailyGoalOz, 0.001)
        assertEquals(9, vm.uiState.value.cupsRemaining)
    }

    // 新实例应重新读取仓库，不能把空列表覆盖到已有数据上。
    @Test fun newViewModelReadsExistingRepositoryData() = runTest(dispatcher) {
        advanceUntilIdle()
        vm.saveEntry("Water", "8")
        advanceUntilIdle()
        vm.updateGoal("80", "10")
        advanceUntilIdle()
        stores.first().clear()
        val reopened = newViewModel()
        advanceUntilIdle()
        assertEquals(8.0, reopened.uiState.value.totalOz, 0.001)
        assertEquals(80.0, reopened.uiState.value.dailyGoalOz, 0.001)
        assertEquals(10.0, reopened.uiState.value.cupSizeOz, 0.001)
    }

    private class FakeRepository : HydrationRepository {
        val records = MutableStateFlow<List<WaterEntry>>(emptyList())
        private val settings = MutableStateFlow<GoalSettings?>(null)
        var failWrites = false
        private var nextId = 1L
        override fun getAll() = records
        override fun observeSettings() = settings
        override suspend fun initialize() { if (settings.value == null) settings.value = GoalSettings() }
        private fun checkWrite() { check(!failWrites) { "Simulated disk error" } }
        override suspend fun insert(entry: WaterEntry): Long {
            checkWrite()
            val id = nextId++
            records.value = records.value + entry.copy(id = id)
            return id
        }
        override suspend fun update(entry: WaterEntry) {
            checkWrite()
            records.value = records.value.map { if (it.id == entry.id) entry else it }
        }
        override suspend fun delete(id: Long) { checkWrite(); records.value = records.value.filterNot { it.id == id } }
        override suspend fun clearRecords() { checkWrite(); records.value = emptyList() }
        override suspend fun saveSettings(settings: GoalSettings) { checkWrite(); this.settings.value = settings }
    }
}

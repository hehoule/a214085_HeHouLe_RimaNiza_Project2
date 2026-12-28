package com.example.a214085_hehoule_rimaniza_project2

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.a214085_hehoule_rimaniza_project2.data.GoalSettings
import com.example.a214085_hehoule_rimaniza_project2.data.WaterEntry
import com.example.a214085_hehoule_rimaniza_project2.data.local.HydrationDatabase
import com.example.a214085_hehoule_rimaniza_project2.data.repository.OfflineHydrationRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// 使用真实磁盘数据库，关闭并重新打开连接，验证数据不是仅存在内存中。
@RunWith(AndroidJUnit4::class)
class RoomPersistenceTest {
    private lateinit var context: Context
    private lateinit var database: HydrationDatabase
    private val testName = "project2_persistence_test.db"
    private fun openDatabase() = Room.databaseBuilder(context, HydrationDatabase::class.java, testName).build()

    @Before fun setup() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(testName)
        database = openDatabase()
    }
    @After fun cleanup() { database.close(); context.deleteDatabase(testName) }

    @Test fun recordsAndGoalsSurviveCloseAndReopen() = runBlocking {
        var repository = OfflineHydrationRepository(database.waterEntryDao(), database.goalSettingsDao())
        repository.initialize()
        val firstId = repository.insert(WaterEntry(drinkName = "Water", amountOz = 8.0))
        repository.saveSettings(GoalSettings(dailyGoalOz = 80.0, cupSizeOz = 10.0))
        database.close()
        database = openDatabase()
        repository = OfflineHydrationRepository(database.waterEntryDao(), database.goalSettingsDao())
        repository.initialize()
        assertEquals(8.0, repository.getAll().first().single().amountOz, 0.001)
        assertEquals(80.0, repository.observeSettings().first()!!.dailyGoalOz, 0.001)
        repository.update(WaterEntry(firstId, "Juice", 12.0))
        database.close()
        database = openDatabase()
        val restored = database.waterEntryDao().getAll().first().single()
        assertEquals("Juice", restored.drinkName)
        assertEquals(12.0, restored.amountOz, 0.001)
        val secondId = database.waterEntryDao().insert(WaterEntry(drinkName = "Tea", amountOz = 6.0))
        assertTrue(secondId > firstId)
        database.waterEntryDao().delete(firstId)
        database.close()
        database = openDatabase()
        assertEquals(secondId, database.waterEntryDao().getAll().first().single().id)
        database.waterEntryDao().deleteAll()
        database.close()
        database = openDatabase()
        assertTrue(database.waterEntryDao().getAll().first().isEmpty())
        assertEquals(10.0, database.goalSettingsDao().observe().first()!!.cupSizeOz, 0.001)
    }

    @Test fun flowReceivesNewRowsWithoutManualReload() = runBlocking {
        withTimeout(10000) {
            val observed = async { database.waterEntryDao().getAll().first { it.isNotEmpty() } }
            database.waterEntryDao().insert(WaterEntry(drinkName = "Water", amountOz = 8.0))
            assertEquals(8.0, observed.await().single().amountOz, 0.001)
        }
    }
}

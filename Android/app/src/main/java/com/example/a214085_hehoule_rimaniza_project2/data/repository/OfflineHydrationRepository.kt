package com.example.a214085_hehoule_rimaniza_project2.data.repository

import com.example.a214085_hehoule_rimaniza_project2.data.GoalSettings
import com.example.a214085_hehoule_rimaniza_project2.data.WaterEntry
import com.example.a214085_hehoule_rimaniza_project2.data.local.GoalSettingsDao
import com.example.a214085_hehoule_rimaniza_project2.data.local.WaterEntryDao
import kotlinx.coroutines.flow.Flow

// 仓库连接状态管理类和两个数据访问接口，所有真实数据来自本地数据库。
class OfflineHydrationRepository(
    private val entryDao: WaterEntryDao,
    private val settingsDao: GoalSettingsDao
) : HydrationRepository {
    override fun getAll(): Flow<List<WaterEntry>> = entryDao.getAll()
    override fun observeSettings(): Flow<GoalSettings?> = settingsDao.observe()
    override suspend fun initialize() = settingsDao.insertDefault(GoalSettings())
    override suspend fun insert(entry: WaterEntry): Long = entryDao.insert(entry)
    override suspend fun update(entry: WaterEntry) {
        check(entryDao.update(entry) == 1) { "Record no longer exists" }
    }
    override suspend fun delete(id: Long) {
        check(entryDao.delete(id) == 1) { "Record no longer exists" }
    }
    override suspend fun clearRecords() = entryDao.deleteAll()
    override suspend fun saveSettings(settings: GoalSettings) = settingsDao.save(settings)
}

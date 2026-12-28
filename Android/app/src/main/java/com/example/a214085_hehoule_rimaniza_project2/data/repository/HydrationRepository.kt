package com.example.a214085_hehoule_rimaniza_project2.data.repository

import com.example.a214085_hehoule_rimaniza_project2.data.GoalSettings
import com.example.a214085_hehoule_rimaniza_project2.data.WaterEntry
import kotlinx.coroutines.flow.Flow

// 状态管理类依赖这个接口，界面不直接操作数据库。
interface HydrationRepository {
    fun getAll(): Flow<List<WaterEntry>>
    fun observeSettings(): Flow<GoalSettings?>
    suspend fun initialize()
    suspend fun insert(entry: WaterEntry): Long
    suspend fun update(entry: WaterEntry)
    suspend fun delete(id: Long)
    suspend fun clearRecords()
    suspend fun saveSettings(settings: GoalSettings)
}

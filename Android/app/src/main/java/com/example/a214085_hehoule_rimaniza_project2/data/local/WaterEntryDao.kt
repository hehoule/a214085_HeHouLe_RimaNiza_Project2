package com.example.a214085_hehoule_rimaniza_project2.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.a214085_hehoule_rimaniza_project2.data.WaterEntry
import kotlinx.coroutines.flow.Flow

// 数据访问接口声明数据库操作，具体实现由编译工具自动生成。
@Dao
interface WaterEntryDao {
    @Insert
    suspend fun insert(entry: WaterEntry): Long

    // 数据表变化后自动发送新列表；编号递增保持稳定顺序。
    @Query("SELECT * FROM water_entries ORDER BY id ASC")
    fun getAll(): Flow<List<WaterEntry>>

    @Update
    suspend fun update(entry: WaterEntry): Int

    @Query("DELETE FROM water_entries WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Query("DELETE FROM water_entries")
    suspend fun deleteAll()
}

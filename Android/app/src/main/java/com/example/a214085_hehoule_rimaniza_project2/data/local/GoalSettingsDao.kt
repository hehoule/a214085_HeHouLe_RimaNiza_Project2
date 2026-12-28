package com.example.a214085_hehoule_rimaniza_project2.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.example.a214085_hehoule_rimaniza_project2.data.GoalSettings
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalSettingsDao {
    // 只在首次启动时插入默认值，已有设置不会被覆盖。
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDefault(settings: GoalSettings)

    @Query("SELECT * FROM goal_settings WHERE id = 1")
    fun observe(): Flow<GoalSettings?>

    @Upsert
    suspend fun save(settings: GoalSettings)
}

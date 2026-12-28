package com.example.a214085_hehoule_rimaniza_project2.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.a214085_hehoule_rimaniza_project2.data.GoalSettings
import com.example.a214085_hehoule_rimaniza_project2.data.WaterEntry

// 数据库文件保存在应用内部存储中，关闭进程不会删除它。
@Database(entities = [WaterEntry::class, GoalSettings::class], version = 1, exportSchema = true)
abstract class HydrationDatabase : RoomDatabase() {
    abstract fun waterEntryDao(): WaterEntryDao
    abstract fun goalSettingsDao(): GoalSettingsDao

    companion object {
        const val DATABASE_NAME = "h2o_flow.db"
        @Volatile private var instance: HydrationDatabase? = null

        // 整个应用只创建一个数据库实例，使用应用上下文避免引用页面。
        fun getDatabase(context: Context): HydrationDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                HydrationDatabase::class.java,
                DATABASE_NAME
            ).build().also { instance = it }
        }
    }
}

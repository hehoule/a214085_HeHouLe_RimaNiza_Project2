package com.example.a214085_hehoule_rimaniza_project2

import android.app.Application
import com.example.a214085_hehoule_rimaniza_project2.data.repository.OpenMeteoWeatherRepository
import com.example.a214085_hehoule_rimaniza_project2.data.repository.FirestoreCommunityRepository
import com.example.a214085_hehoule_rimaniza_project2.sensors.DeviceLocationSource
import com.example.a214085_hehoule_rimaniza_project2.data.local.HydrationDatabase
import com.example.a214085_hehoule_rimaniza_project2.data.repository.HydrationRepository
import com.example.a214085_hehoule_rimaniza_project2.data.repository.OfflineHydrationRepository

// 应用级依赖在首次使用时创建，所有页面共用同一个仓库。
class HydrationApplication : Application() {
    val weatherRepository by lazy { OpenMeteoWeatherRepository.create() }
    val locationSource by lazy { DeviceLocationSource(this) }
    val communityRepository by lazy { FirestoreCommunityRepository(this) }
    val repository: HydrationRepository by lazy {
        val database = HydrationDatabase.getDatabase(this)
        OfflineHydrationRepository(database.waterEntryDao(), database.goalSettingsDao())
    }
}

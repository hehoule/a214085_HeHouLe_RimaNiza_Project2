package com.example.a214085_hehoule_rimaniza_project2.data

// 定位与天气只在需要时获取，个人饮水记录仍单独保存在本地数据库。
data class DevicePosition(val latitude: Double, val longitude: Double, val accuracyMeters: Float,
    val capturedAtMillis: Long, val provider: String)
data class WeatherReading(val temperatureC: Double, val humidityPercent: Int, val weatherCode: Int,
    val observedAtSeconds: Long, val fetchedAtMillis: Long)
data class RefillPoint(val id: String, val ownerId: String, val name: String, val note: String,
    val latitude: Double, val longitude: Double, val updatedAtMillis: Long?, val pending: Boolean, val distanceKm: Double? = null)
data class CommunitySnapshot(val points: List<RefillPoint>, val fromCache: Boolean)
data class ConnectedUiState(
    val position: DevicePosition? = null,
    val weather: WeatherReading? = null,
    val isLocating: Boolean = false,
    val isWeatherLoading: Boolean = false,
    val weatherError: String? = null,
    val lastPublishedId: String? = null,
    val cloudConfigured: Boolean = false,
    val cloudLoading: Boolean = false,
    val cloudError: String? = null,
    val cloudMessage: String? = null,
    val cloudFromCache: Boolean = true,
    val cloudUserId: String? = null,
    val points: List<RefillPoint> = emptyList(),
    val isPublishing: Boolean = false,
    val deletingId: String? = null
)

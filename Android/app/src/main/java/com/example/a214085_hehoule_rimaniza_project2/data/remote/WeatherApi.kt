package com.example.a214085_hehoule_rimaniza_project2.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

// 接口定义真实网络请求，数据来自服务端，不内置模拟天气。
interface WeatherApi {
    @GET("v1/forecast")
    suspend fun currentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") fields: String = "temperature_2m,relative_humidity_2m,weather_code",
        @Query("timezone") timezone: String = "auto",
        @Query("timeformat") timeFormat: String = "unixtime"
    ): WeatherResponse
}

data class WeatherResponse(val current: CurrentWeather?)
data class CurrentWeather(
    @SerializedName("temperature_2m") val temperature: Double?,
    @SerializedName("relative_humidity_2m") val humidity: Int?,
    @SerializedName("weather_code") val weatherCode: Int?,
    val time: Long?
)

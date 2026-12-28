package com.example.a214085_hehoule_rimaniza_project2.data.repository

import com.example.a214085_hehoule_rimaniza_project2.data.DevicePosition
import com.example.a214085_hehoule_rimaniza_project2.data.WeatherReading
import com.example.a214085_hehoule_rimaniza_project2.data.remote.WeatherApi
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

interface WeatherRepository {
    suspend fun fetch(position: DevicePosition): WeatherReading
}

class OpenMeteoWeatherRepository(private val api: WeatherApi) : WeatherRepository {
    override suspend fun fetch(position: DevicePosition): WeatherReading {
        val result = api.currentWeather(position.latitude, position.longitude).current
            ?: throw IOException("Weather response has no current conditions")
        val temperature = result.temperature?.takeIf { it.isFinite() }
            ?: throw IOException("Missing temperature")
        val humidity = result.humidity?.takeIf { it in 0..100 } ?: throw IOException("Missing humidity")
        return WeatherReading(temperature, humidity, result.weatherCode ?: throw IOException("Missing weather code"),
            result.time ?: throw IOException("Missing weather time"), System.currentTimeMillis())
    }
    companion object {
        fun create(): OpenMeteoWeatherRepository {
            val client = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS).callTimeout(30, TimeUnit.SECONDS).build()
            val api = Retrofit.Builder().baseUrl("https://api.open-meteo.com/")
                .client(client).addConverterFactory(GsonConverterFactory.create()).build()
                .create(WeatherApi::class.java)
            return OpenMeteoWeatherRepository(api)
        }
    }
}

package com.example.a214085_hehoule_rimaniza_project2.sensors

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.a214085_hehoule_rimaniza_project2.data.DevicePosition
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

interface LocationSource { suspend fun currentPosition(): DevicePosition }

// 使用系统定位硬件接口，只监听本次请求，成功、超时或取消后移除监听。
class DeviceLocationSource(context: Context) : LocationSource {
    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    @SuppressLint("MissingPermission")
    override suspend fun currentPosition(): DevicePosition = withTimeout(25000) {
        val fine = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) throw SecurityException("Location permission is required")
        val provider = when {
            fine && manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> throw IllegalStateException("Turn on device location, then try again.")
        }
        suspendCancellableCoroutine { continuation ->
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (!continuation.isActive) return
                    manager.removeUpdates(this)
                    continuation.resume(DevicePosition(location.latitude, location.longitude, if (location.hasAccuracy()) location.accuracy else Float.NaN,
                        location.time, location.provider ?: provider))
                }
                override fun onProviderDisabled(name: String) {
                    if (name == provider && continuation.isActive) {
                        manager.removeUpdates(this)
                        continuation.resumeWithException(IllegalStateException("Location was turned off."))
                    }
                }
                override fun onProviderEnabled(name: String) = Unit
                @Deprecated("旧系统兼容回调")
                override fun onStatusChanged(name: String?, status: Int, extras: Bundle?) = Unit
            }
            continuation.invokeOnCancellation { manager.removeUpdates(listener) }
            try {
                manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
                if (!continuation.isActive) manager.removeUpdates(listener)
            } catch (error: Exception) {
                manager.removeUpdates(listener)
                if (continuation.isActive) continuation.resumeWithException(error)
            }
        }
    }
}

package com.example.a214085_hehoule_rimaniza_project2.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.a214085_hehoule_rimaniza_project2.data.*
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WeatherScreen(state: ConnectedUiState, onBack: () -> Unit, onLocate: () -> Unit,
    onDenied: () -> Unit, onStop: () -> Unit, onPlan: () -> Unit, onCommunity: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true || result[Manifest.permission.ACCESS_COARSE_LOCATION] == true) onLocate()
        else onDenied()
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) onStop() }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); onStop() }
    }
    Page("Location & weather", onBack) {
        Text("Check local conditions before you head out with your water bottle.")
        Text("Your coordinates are sent to Open-Meteo when you request weather. They are shared with the community only if you choose to publish a refill point.", style = MaterialTheme.typography.bodySmall)
        Button(onClick = {
            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (fine || coarse) onLocate() else permissions.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }, enabled = !state.isLocating && !state.isWeatherLoading, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.isLocating) "Getting device location..." else if (state.isWeatherLoading) "Loading live weather..." else "Use my location & refresh weather")
        }
        if (state.isLocating || state.isWeatherLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.weatherError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        state.position?.let { position ->
            StatCard("Device location", String.format(Locale.US, "%.5f, %.5f", position.latitude, position.longitude),
                "Provider: ${position.provider} • ${if (position.accuracyMeters.isFinite()) "accuracy about ${position.accuracyMeters.toInt()} m" else "accuracy unknown"}")
            Text("Location time: ${DateFormat.getTimeInstance().format(Date(position.capturedAtMillis))}", style = MaterialTheme.typography.bodySmall)
        }
        state.weather?.let { weather ->
            StatCard("Current weather", "${oz(weather.temperatureC)} °C", "Humidity: ${weather.humidityPercent}% • ${weatherLabel(weather.weatherCode)}")
            Text("Weather time: ${DateFormat.getDateTimeInstance().format(Date(weather.observedAtSeconds * 1000))}")
            Text("Fetched: ${DateFormat.getTimeInstance().format(Date(weather.fetchedAtMillis))}", style = MaterialTheme.typography.bodySmall)
            Text(if (weather.temperatureC >= 30) "Warm conditions. Check your remaining plan before heading out."
                else "Plan your drinks around your own goal and daily activities.")
        }
        Action("Open my remaining plan", onPlan)
        OutlinedButton(onClick = onCommunity, modifier = Modifier.fillMaxWidth()) { Text("Find or share a refill point") }
        TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }) { Text("Device location settings") }
        TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.parse("package:${context.packageName}"))) }) { Text("App permissions") }
        Text("Weather data: Open-Meteo (CC BY 4.0). Weather provides context and does not change your personal drinking goal.", style = MaterialTheme.typography.bodySmall)
    }
}

private fun weatherLabel(code: Int): String = when (code) {
    0 -> "Clear"
    1, 2, 3 -> "Partly cloudy / cloudy"
    45, 48 -> "Fog"
    in 51..57 -> "Drizzle"
    in 61..67 -> "Rain"
    in 71..77 -> "Snow"
    in 80..82 -> "Rain showers"
    in 85..86 -> "Snow showers"
    in 95..99 -> "Thunderstorm"
    else -> "Weather code $code"
}

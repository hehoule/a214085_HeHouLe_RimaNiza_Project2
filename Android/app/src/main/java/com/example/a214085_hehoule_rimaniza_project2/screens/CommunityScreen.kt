package com.example.a214085_hehoule_rimaniza_project2.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.a214085_hehoule_rimaniza_project2.data.*
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.awaitCancellation
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CommunityScreen(state: ConnectedUiState, onBack: () -> Unit, onConnect: () -> Unit,
    onDisconnect: () -> Unit, onLocate: () -> Unit, onPublish: (String, String, Boolean) -> String?, onDelete: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var consent by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var lastSeen by rememberSaveable { mutableStateOf(state.lastPublishedId) }
    LaunchedEffect(state.lastPublishedId) {
        if (lastSeen != state.lastPublishedId) {
            name = ""
            note = ""
            error = null
            consent = false
            lastSeen = state.lastPublishedId
        }
    }
    LaunchedEffect(state.position?.capturedAtMillis) { consent = false }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            onConnect()
            try { awaitCancellation() } finally { onDisconnect() }
        }
    }
    Page("Community refill points", onBack) {
        Text("Find a refill stop or share one with other students.")
        if (!state.cloudConfigured) {
            StatCard("Community unavailable", "Cloud setup needed", "Community sharing is unavailable in this build. You can still use your personal log and weather.")
        } else {
            if (state.cloudLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(if (state.cloudFromCache) "Cached / awaiting server data. Cloud connection is not yet confirmed."
                else "Live community list received from Firestore.", style = MaterialTheme.typography.bodySmall)
            if (state.cloudUserId == null) state.cloudError?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            OutlinedButton(onClick = onConnect, enabled = !state.cloudLoading) { Text("Reconnect / refresh community") }
            Text("Share a public refill point", style = MaterialTheme.typography.titleLarge)
            Text("Stand at the refill point, get a fresh location, and confirm before sharing. Do not publish your home or private location.")
            state.position?.let {
                if (it.accuracyMeters.isFinite()) {
                    Text(String.format(Locale.US, "Location to share: %.5f, %.5f (±%.0f m)", it.latitude, it.longitude, it.accuracyMeters))
                } else Text("Accuracy unknown. Refresh location before sharing.")
            } ?: Text("No device location yet.")
            OutlinedButton(onClick = onLocate, enabled = !state.isPublishing) { Text("Get / refresh location") }
            OutlinedTextField(value = name, onValueChange = { name = it; error = null }, label = { Text("Place name") },
                singleLine = true, enabled = !state.isPublishing, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = note, onValueChange = { note = it; error = null }, label = { Text("Access note (optional)") },
                supportingText = { Text("For example: beside the library entrance") },
                enabled = !state.isPublishing, modifier = Modifier.fillMaxWidth())
            Row {
                Checkbox(checked = consent, onCheckedChange = { consent = it; error = null }, enabled = !state.isPublishing)
                Text("I am sharing a public refill point and agree to publish its name, note and coordinates.", modifier = Modifier.padding(top = 8.dp))
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { error = onPublish(name, note, consent) },
                enabled = !state.isPublishing && state.deletingId == null && state.cloudUserId != null,
                modifier = Modifier.fillMaxWidth()) { Text(if (state.isPublishing) "Waiting for cloud confirmation..." else "Publish refill point") }
            if (state.cloudMessage != null) Text(state.cloudMessage, style = MaterialTheme.typography.bodyMedium)
            if (state.cloudUserId != null && state.cloudError != null) Text(state.cloudError, color = MaterialTheme.colorScheme.error)
            Text(if (state.position == null) "Latest community points" else "Nearest of the latest 50 points", style = MaterialTheme.typography.titleLarge)
            if (state.points.isEmpty() && !state.cloudLoading) Text(if (state.cloudFromCache)
                "No cached points. Connect to load the community list." else "No points shared yet.")
            state.points.forEach { point ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(point.name, style = MaterialTheme.typography.titleMedium)
                        point.distanceKm?.let { km ->
                            Text(String.format(Locale.US, "%.2f km away • straight line", km))
                        }
                        if (point.note.isNotBlank()) Text(point.note)
                        Text(String.format(Locale.US, "%.5f, %.5f", point.latitude, point.longitude))
                        Text(if (point.pending) "Pending upload — not yet confirmed" else if (state.cloudFromCache) "Cached copy" else "Synced with Firestore")
                        point.updatedAtMillis?.let { Text(DateFormat.getDateTimeInstance().format(Date(it)), style = MaterialTheme.typography.bodySmall) }
                        TextButton(onClick = {
                            val url = "https://www.google.com/maps/search/?api=1&query=${point.latitude},${point.longitude}"
                            try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                            catch (_: android.content.ActivityNotFoundException) { error = "No map or browser app is available on this device." }
                        }) { Text("Open location on map") }
                        if (point.ownerId == state.cloudUserId) TextButton(onClick = { deleteId = point.id },
                            enabled = state.deletingId == null && !point.pending && !state.isPublishing) { Text("Delete my point") }
                    }
                }
            }
            Text("Community locations are user submitted. Check access on site. Only your own points can be deleted from this installation.", style = MaterialTheme.typography.bodySmall)
        }
    }
    if (deleteId != null) AlertDialog(onDismissRequest = { deleteId = null }, title = { Text("Delete your refill point?") },
        text = { Text("This removes it from the shared community list.") },
        confirmButton = { TextButton(onClick = { deleteId?.let(onDelete); deleteId = null }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { deleteId = null }) { Text("Cancel") } })
}

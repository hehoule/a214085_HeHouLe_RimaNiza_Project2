package com.example.a214085_hehoule_rimaniza_project2.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.a214085_hehoule_rimaniza_project2.data.*
@Composable
fun DashboardScreen(state: HydrationUiState, onAdd: () -> Unit, onHistory: () -> Unit,
    onPlan: () -> Unit, onGoal: () -> Unit, onNewDay: () -> Unit, onWeather: () -> Unit, onCommunity: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    Page("H2O FLOW") {
        Text("A214085 • He Houle • Project 2", style = MaterialTheme.typography.labelMedium)
        Text("SDG 3 • Good Health and Well-being")
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Today • ${state.entries.size} " + if (state.entries.size == 1) "drink" else "drinks")
                Text("${oz(state.totalOz)} oz", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth().height(8.dp))
                Text("${state.percent}% of your ${oz(state.dailyGoalOz)} oz goal")
                HorizontalDivider()
                Text(if (state.goalReached) "Goal reached" else "${oz(state.remainingOz)} oz to go",
                    style = MaterialTheme.typography.titleLarge)
                if (!state.goalReached) Text("${state.cupsRemaining} cup equivalents • ${oz(state.cupSizeOz)} oz per cup")
            }
        }
        Action("Add drink", onAdd)
        OutlinedButton(onClick = onHistory, modifier = Modifier.fillMaxWidth()) { Text("View intake history") }
        Text("Before you head out", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = onWeather, modifier = Modifier.weight(1f)) { Text("Location & live weather") }
            FilledTonalButton(onClick = onCommunity, modifier = Modifier.weight(1f)) { Text("Community refill points") }
        }
        Text("Your plan", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = onPlan, modifier = Modifier.fillMaxWidth()) { Text("My remaining plan") }
        OutlinedButton(onClick = onGoal, modifier = Modifier.fillMaxWidth()) { Text("Personal goal & cup size") }
        Text("Your drinks and goal are saved on this device. Start a new day manually.", style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = { confirm = true }) { Text("Start a new day") }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Start a new day?") },
        text = { Text("This clears all current records. Your goal and cup size stay the same.") },
        confirmButton = { TextButton(onClick = { onNewDay(); confirm = false }) { Text("Clear records") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
}

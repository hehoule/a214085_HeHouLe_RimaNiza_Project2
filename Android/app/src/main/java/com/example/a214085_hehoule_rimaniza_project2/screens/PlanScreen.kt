package com.example.a214085_hehoule_rimaniza_project2.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.a214085_hehoule_rimaniza_project2.data.*
@Composable
fun PlanScreen(state: HydrationUiState, onBack: () -> Unit, onAdd: () -> Unit, onGoal: () -> Unit) {
    Page("My remaining plan", onBack) {
        StatCard("Remaining toward your goal", "${oz(state.remainingOz)} oz", "Based on ${oz(state.totalOz)} oz recorded")
        StatCard("Cup equivalents remaining", "${state.cupsRemaining}", "Using your ${oz(state.cupSizeOz)} oz cup; the last cup may be partial.")
        Text(if (state.goalReached) "Your chosen goal is complete. No remaining amount is needed to reach it."
            else "Use this remaining amount to plan your drinks during the day.")
        Text("Remaining = goal − recorded total, with a minimum of zero. Cups are rounded up.")
        Action("Record a drink", onAdd)
        OutlinedButton(onClick = onGoal, modifier = Modifier.fillMaxWidth()) { Text("Adjust my goal") }
        Text("This is a personal tracking goal, not a medical recommendation.", style = MaterialTheme.typography.bodySmall)
    }
}

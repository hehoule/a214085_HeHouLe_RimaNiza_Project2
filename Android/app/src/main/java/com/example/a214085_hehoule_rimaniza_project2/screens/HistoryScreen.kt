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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items

@Composable
fun HistoryScreen(state: HydrationUiState, onBack: () -> Unit, onAdd: () -> Unit, onDetail: (Long) -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("Back") }
        Text("Intake history", style = MaterialTheme.typography.headlineLarge)
        Text("Current day: ${oz(state.totalOz)} / ${oz(state.dailyGoalOz)} oz")
        Action("Add drink", onAdd)
        if (state.entries.isEmpty()) Text("No drinks recorded yet. Add your first drink to begin.")
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.entries.reversed(), key = { it.id }) { entry ->
                OutlinedCard(onClick = { onDetail(entry.id) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(entry.drinkName, style = MaterialTheme.typography.titleMedium)
                        Text("${oz(entry.amountOz)} oz • Tap to view or edit")
                    }
                }
            }
        }
    }
}

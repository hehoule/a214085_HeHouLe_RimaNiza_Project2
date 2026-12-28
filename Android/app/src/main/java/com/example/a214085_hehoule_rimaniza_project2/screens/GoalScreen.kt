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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
@Composable
fun GoalScreen(state: HydrationUiState, onBack: () -> Unit, onSave: (String, String) -> String?) {
    var goal by rememberSaveable { mutableStateOf(state.dailyGoalOz.toString()) }
    var cup by rememberSaveable { mutableStateOf(state.cupSizeOz.toString()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    Page("Personal goal", onBack) {
        Text("Choose a goal and the size of the cup you usually use.")
        OutlinedTextField(value = goal, onValueChange = { goal = it; error = null }, label = { Text("Daily goal in oz") },
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = cup, onValueChange = { cup = it; error = null }, label = { Text("Usual cup size in oz") },
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Action("Save goal") { error = onSave(goal, cup) }
        Text("64 oz and 8 oz are editable example settings, not advice for everyone.")
        Text("Changing your goal keeps your existing drink records.")
    }
}

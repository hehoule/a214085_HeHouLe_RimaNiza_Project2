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
fun DetailScreen(entry: WaterEntry?, onBack: () -> Unit, onSave: (String, String) -> String?, onDelete: () -> Unit) {
    if (entry == null) {
        Page("Record unavailable", onBack) { Text("This record is no longer in your saved history.") }
        return
    }
    var name by rememberSaveable(entry.id) { mutableStateOf(entry.drinkName) }
    var amount by rememberSaveable(entry.id) { mutableStateOf(entry.amountOz.toString()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    Page("Drink details", onBack) {
        Text("Record #${entry.id} • ${entry.drinkName}")
        Text("Correct a mistake here. All summaries update after saving.")
        OutlinedTextField(value = name, onValueChange = { name = it; error = null }, label = { Text("Drink name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = amount, onValueChange = { amount = it; error = null }, label = { Text("Amount in oz") },
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Action("Save changes") { error = onSave(name, amount) }
        OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) { Text("Delete record") }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Delete this drink?") },
        text = { Text("The total and remaining plan will be recalculated.") },
        confirmButton = { TextButton(onClick = { confirm = false; onDelete() }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
}

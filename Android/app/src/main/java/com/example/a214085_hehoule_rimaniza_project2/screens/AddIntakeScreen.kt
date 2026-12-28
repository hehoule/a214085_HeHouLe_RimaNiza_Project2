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
fun AddIntakeScreen(onBack: () -> Unit, onSave: (String, String) -> String?) {
    var name by rememberSaveable { mutableStateOf("Water") }
    var amount by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    Page("Add drink", onBack) {
        Text("Log the drink and volume you actually had.")
        OutlinedTextField(value = name, onValueChange = { name = it; error = null }, label = { Text("Drink name") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = amount, onValueChange = { amount = it; error = null }, label = { Text("Amount in oz") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Action("Save intake") { error = onSave(name, amount) }
        Text("Your dashboard, history and plan update together.")
    }
}

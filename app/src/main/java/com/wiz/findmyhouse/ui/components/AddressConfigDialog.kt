package com.wiz.findmyhouse.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wiz.findmyhouse.model.AddressSuggestion
import androidx.compose.material3.MaterialTheme

@Composable
fun AddressConfigDialog(
    suggestions: List<AddressSuggestion>,
    isSearching: Boolean,
    onQueryChanged: (String) -> Unit,
    onDismiss: () -> Unit,
    onSelected: (String, org.osmdroid.util.GeoPoint) -> Unit
) {
    var query by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configurar casa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onQueryChanged(it)
                    },
                    label = { Text("Buscar dirección") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (isSearching) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                suggestions.forEach { res ->
                    TextButton(onClick = { onSelected(res.label, res.point) }) {
                        Text(res.label, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

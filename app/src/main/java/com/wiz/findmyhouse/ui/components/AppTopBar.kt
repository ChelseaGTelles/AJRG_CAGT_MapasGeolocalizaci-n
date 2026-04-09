package com.wiz.findmyhouse.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(homeAddress: String, onConfigClick: () -> Unit) {
    TopAppBar(
        title = {
            Column {
                Text("Find My House", style = MaterialTheme.typography.titleMedium)
                Text(homeAddress, style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
        },
        actions = {
            IconButton(onClick = onConfigClick) {
                Icon(Icons.Default.Settings, contentDescription = "Configurar")
            }
        }
    )
}

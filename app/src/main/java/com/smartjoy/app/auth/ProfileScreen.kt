package com.smartjoy.app.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ProfileScreen(
    uiState: AuthUiState,
    onUpdateName: (String) -> Unit,
    onOpenNavigation: () -> Unit,
    onOpenChildTracking: () -> Unit,
    onOpenDangerZone: () -> Unit,
    onLogout: () -> Unit
) {
    var editing by remember { mutableStateOf(false) }
    var nameInput by remember(uiState.user?.name) { mutableStateOf(uiState.user?.name.orEmpty()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Welcome to SmartJoy", style = MaterialTheme.typography.headlineMedium)

        Spacer(modifier = Modifier.padding(16.dp))

        if (editing) {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text("Full Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.padding(8.dp))
            Row(horizontalArrangement = Arrangement.Center) {
                Button(onClick = {
                    onUpdateName(nameInput.trim())
                    editing = false
                }) {
                    Text("Save")
                }
                Spacer(modifier = Modifier.padding(6.dp))
                OutlinedButton(onClick = {
                    editing = false
                    nameInput = uiState.user?.name.orEmpty()
                }) {
                    Text("Cancel")
                }
            }
        } else {
            Text(text = "Name: ${uiState.user?.name.orEmpty().ifBlank { "-" }}")
            Text(text = "Email: ${uiState.user?.email.orEmpty()}")
            Text(
                text = if (uiState.isEmailVerified) "Email verified" else "Email not verified",
                color = if (uiState.isEmailVerified) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                }
            )
            Spacer(modifier = Modifier.padding(8.dp))
            OutlinedButton(onClick = { editing = true }) {
                Text("Edit Name")
            }
        }

        uiState.infoMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.padding(16.dp))

        Button(
            onClick = onOpenNavigation,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Open Smart Navigation")
        }

        Spacer(modifier = Modifier.padding(8.dp))

        Button(
            onClick = onOpenChildTracking,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Open Child Tracking")
        }

        Spacer(modifier = Modifier.padding(8.dp))

        Button(
            onClick = onOpenDangerZone,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Open Danger Zone Alerts")
        }

        Spacer(modifier = Modifier.padding(8.dp))

        Button(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Log Out")
        }
    }
}

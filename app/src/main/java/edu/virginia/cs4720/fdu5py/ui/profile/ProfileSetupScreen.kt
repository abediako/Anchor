
package edu.virginia.cs4720.fdu5py.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ProfileSetupScreen(
    uiState: ProfileUiState,
    onComplete: (String, String) -> Unit,
    onSignOut: () -> Unit
) {
    var displayName by rememberSaveable {
        mutableStateOf(uiState.user?.displayName.orEmpty())
    }

    var username by rememberSaveable {
        mutableStateOf("")
    }

    val validUsername =
        Regex("^[a-z0-9_]{3,20}$").matches(
            username.trim().removePrefix("@").lowercase()
        )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Welcome to Anchor",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "Set up your profile to start exploring."
        )

        Spacer(Modifier.height(32.dp))

        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("Display name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Username") },
            prefix = { Text("@") },
            singleLine = true,
            supportingText = {
                Text("3–20 characters: letters, numbers, underscores.")
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        if (uiState.errorMessage != null) {
            Text(
                text = uiState.errorMessage,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(12.dp))
        }

        Button(
            onClick = {
                onComplete(
                    displayName,
                    username.trim().removePrefix("@").lowercase()
                )
            },
            enabled = !uiState.isSaving &&
                    displayName.isNotBlank() &&
                    validUsername,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (uiState.isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text("Continue to Anchor")
            }
        }

        Spacer(Modifier.height(8.dp))

        TextButton(onClick = onSignOut) {
            Text("Sign Out")
        }
    }
}

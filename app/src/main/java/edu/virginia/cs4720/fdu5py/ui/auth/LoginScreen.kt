
package edu.virginia.cs4720.fdu5py.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.exceptions.GetCredentialCancellationException
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

@Composable
fun LoginScreen(
    uiState: AuthUiState,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String) -> Unit,
    onClearError: () -> Unit,
    onGoogleSignIn: (String) -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegistering by rememberSaveable {
        mutableStateOf(false)
    }
    var showPassword by rememberSaveable {
        mutableStateOf(false)
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isGoogleLoading by remember {
        mutableStateOf(false)
    }
    var googleError by remember {
        mutableStateOf<String?>(null)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Anchor",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "Less scrolling. More living.",
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (isRegistering)
                    "Create your account"
                else
                    "Welcome back",
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    onClearError()
                },
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    onClearError()
                },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation =
                    if (showPassword)
                        VisualTransformation.None
                    else
                        PasswordVisualTransformation(),
                trailingIcon = {
                    TextButton(
                        onClick = {
                            showPassword = !showPassword
                        }
                    ) {
                        Text(
                            if (showPassword) "Hide" else "Show"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (uiState.errorMessage != null) {
                Text(
                    text = uiState.errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    if (isRegistering) {
                        onRegister(email, password)
                    } else {
                        onLogin(email.trim(), password)
                    }
                },
                enabled = !uiState.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        if (isRegistering)
                            "Create Account"
                        else
                            "Sign In"
                    )
                }
            }

            TextButton(
                enabled = !uiState.isLoading && !isGoogleLoading,
                onClick = {
                    isRegistering = !isRegistering
                    onClearError()
                }
            )
            {
                Text(
                    if (isRegistering)
                        "Already have an account? Sign In"
                    else
                        "Don't have an account? Register"
                )
            }

            Text("or continue with")

            OutlinedButton(
                onClick = {
                    scope.launch {
                        isGoogleLoading = true
                        googleError = null

                        try {
                            val idToken = getGoogleIdToken(context)
                            onGoogleSignIn(idToken)
                        } catch (e: Exception) {
                            googleError =
                                e.localizedMessage ?: "Google sign-in failed."
                        } finally {
                            isGoogleLoading = false
                        }
                    }
                },
                enabled = !uiState.isLoading && !isGoogleLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (isGoogleLoading) "Connecting to Google..."
                    else "Continue with Google"
                )
            }

            googleError?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error
                )
            }

        }
    }
}
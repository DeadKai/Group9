package com.pouch.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import com.pouch.R
import com.pouch.ui.common.LoadingButton

/** Signs in to Pouch or creates an account with a display name. */
@Composable
fun AuthScreen(viewModel: AuthViewModel) {
    var isSignUp by rememberSaveable { mutableStateOf(false) }
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Column(Modifier.widthIn(max = 440.dp).fillMaxWidth().padding(horizontal = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.pouch_logo),
                    contentDescription = "Pouch logo",
                    modifier = Modifier.size(48.dp),
                    contentScale = ContentScale.Fit
                )

                Text(
                    text = "Pouch",
                    style = MaterialTheme.typography.titleMedium
                )
            }

        }

        Surface(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.surface,
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(!isSignUp, {
                        isSignUp = false
                        viewModel.clearErrors()
                    }, SegmentedButtonDefaults.itemShape(0, 2), enabled = !viewModel.isLoading, icon = {}) {
                        Text("Log in")
                    }
                    SegmentedButton(isSignUp, {
                        isSignUp = true
                        viewModel.clearErrors()
                    }, SegmentedButtonDefaults.itemShape(1, 2), enabled = !viewModel.isLoading, icon = {}) {
                        Text("Sign up")
                    }
                }

                if (isSignUp) {
                    AuthField(
                        "Full name", fullName, { fullName = it; viewModel.onNameChanged() },
                        !viewModel.isLoading, error = viewModel.nameError,
                    )
                }
                AuthField(
                    "Email", email, { email = it; viewModel.onEmailChanged() },
                    !viewModel.isLoading, KeyboardType.Email, error = viewModel.emailError,
                )
                AuthField(
                    "Password", password, { password = it; viewModel.onPasswordChanged() },
                    !viewModel.isLoading, KeyboardType.Password,
                    error = viewModel.passwordError,
                    hint = if (isSignUp) "At least 6 characters" else null,
                    transformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailing = {
                        TextButton(onClick = { showPassword = !showPassword }) {
                            Text(if (showPassword) "Hide" else "Show")
                        }
                    },
                )

                viewModel.errorMessage?.let {
                    Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall)
                }
                LoadingButton(
                    text = if (isSignUp) "Create account" else "Log in",
                    loadingText = if (isSignUp) "Creating account…" else "Logging in…",
                    isLoading = viewModel.isLoading,
                    onClick = {
                        if (isSignUp) viewModel.signUp(fullName, email, password)
                        else viewModel.signIn(email, password)
                    },
                )
            }
        }
    }
}

/** Shows a labeled input using the authentication form palette. */
@Composable
private fun AuthField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    enabled: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    transformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
    error: String? = null,
    hint: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = (error ?: hint)?.let { text -> { Text(text) } },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = transformation,
        trailingIcon = trailing,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceVariant,
            unfocusedContainerColor = colors.surfaceVariant,
        ),
    )
}

package org.umn.lensspent.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import org.umn.lensspent.AppViewModelProvider
import org.umn.lensspent.ui.components.pageBarColors

/**
 * "Set a new password", reachable only after a recovery link has been exchanged.
 *
 * The screen is gated on [AccountViewModel.recoveryReady] rather than on a navigation argument, so a
 * link that is expired, already used, or opened on the wrong device cannot reach it: those cases have no
 * session behind them and the account screen explains what to do instead.
 *
 * The new password is confirmed twice because a mistyped reset locks the user out of an account they
 * just proved they own, which is the worst possible moment to guess.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetNewPasswordScreen(
    onDone: () -> Unit,
    viewModel: AccountViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val ready by viewModel.recoveryReady.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val longEnough = password.length >= 8
    val matches = password == confirm
    val canSave = !busy && longEnough && matches

    Scaffold(topBar = { androidx.compose.material3.TopAppBar(colors = pageBarColors(), title = { }) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Set a new password", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = viewModel.recoveryEmail?.let { "for $it" } ?: "for your account",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Your expenses and anything waiting to sync stay on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("New password") },
                enabled = !busy,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation(),
                isError = password.isNotEmpty() && !longEnough,
                supportingText = {
                    if (password.isNotEmpty() && !longEnough) Text("Use at least 8 characters.")
                },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = confirm,
                onValueChange = { confirm = it },
                label = { Text("Confirm new password") },
                enabled = !busy,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation(),
                isError = confirm.isNotEmpty() && !matches,
                supportingText = {
                    if (confirm.isNotEmpty() && !matches) Text("The two passwords don’t match.")
                },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                onClick = {
                    val value = password
                    password = ""
                    confirm = ""
                    busy = true
                    scope.launch {
                        try {
                            viewModel.completePasswordReset(value)
                        } finally {
                            busy = false
                        }
                        onDone()
                    }
                }
            ) { Text("Save new password") }

            if (!ready) {
                // The gate: without an exchanged recovery link there is nothing to set a password for.
                Text(
                    "This link has expired or was already used. Request a new one from My account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                TextButton(onClick = { viewModel.cancelPasswordReset(); onDone() }) {
                    Text("Back to my account")
                }
            } else {
                TextButton(enabled = !busy, onClick = { viewModel.cancelPasswordReset(); onDone() }) {
                    Text("Cancel")
                }
            }
            if (busy) Text("Saving…", style = MaterialTheme.typography.bodySmall)
            message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

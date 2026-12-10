package org.umn.lensspent.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import org.umn.lensspent.AppViewModelProvider
import org.umn.lensspent.R
import org.umn.lensspent.data.sync.ExpenseSync
import org.umn.lensspent.data.local.UserPreferencesRepository
import org.umn.lensspent.ui.components.pageBarColors

class AccountViewModel(
    private val sync: ExpenseSync,
    private val preferences: UserPreferencesRepository
) : ViewModel() {
    val available = sync.configured
    val account = sync.account
    val message = sync.accountMessage

    /** The greeting name, which lives in the profile the account row stands for. */
    val username = preferences.username

    suspend fun setName(name: String) = preferences.setUsername(name)

    suspend fun google(): Uri? = sync.startGoogle()
    suspend fun signIn(email: String, password: String) = sync.signIn(email, password)
    suspend fun signUp(email: String, password: String?) = sync.signUp(email, password)
    suspend fun checkVerification() = sync.refreshAccount()
    suspend fun finishPassword(password: String) = sync.finishEmailAccount(password)
    suspend fun signOut() = sync.signOut()
    fun clearMessage() = sync.clearAccountMessage()

    /** Asks for a recovery email. The reply is the same whether or not the address is registered. */
    suspend fun requestPasswordReset(email: String) = sync.requestPasswordReset(email)

    /** True once a recovery link has been exchanged; the new-password screen is gated on this. */
    val recoveryReady = sync.recoveryReady
    val recoveryEmail: String? get() = sync.recoveryEmail
    suspend fun completePasswordReset(password: String) = sync.completePasswordReset(password)
    fun cancelPasswordReset() = sync.cancelPasswordReset()
}

private enum class AccountForm { Choices, SignUp, SignIn, ResetRequest }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    onNavigateBack: () -> Unit,
    onDone: () -> Unit = onNavigateBack,
    inOnboarding: Boolean = false,
    viewModel: AccountViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val account by viewModel.account.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var form by rememberSaveable { mutableStateOf(AccountForm.Choices) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var localMessage by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val submit: (suspend () -> Unit) -> Unit = { action ->
        if (!busy) {
            busy = true
            localMessage = null
            scope.launch {
                try {
                    action()
                } finally {
                    busy = false
                }
            }
        }
    }
    val launchGoogle = {
        submit {
            viewModel.google()?.let { url ->
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, url))
                } catch (_: ActivityNotFoundException) {
                    localMessage = "Open a web browser to continue with Google."
                }
            }
        }
    }
    // A failure from a previous visit should not greet the user as if it just happened.
    DisposableEffect(Unit) {
        viewModel.clearMessage()
        onDispose { }
    }

    // Inside onboarding this page is a step, not a destination: once an account is established there is
    // nothing left to decide here, so the profile page follows on its own. The password and verify-email
    // branches still wait, because those are steps the user has to finish first.
    val signedIn = account.email != null && !account.guest && !account.needsPassword
    LaunchedEffect(inOnboarding, signedIn) {
        if (inOnboarding && signedIn && !busy) onDone()
    }

    Scaffold(topBar = {
        CenterAlignedTopAppBar(
            title = { Text(if (inOnboarding) "Connect on this phone" else "My account") },
            colors = pageBarColors(),
            navigationIcon = {
                if (!inOnboarding) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            }
        )
    }) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val verifiedEmail = account.email
            val linkEmail = account.emailToVerify
            when {
                !viewModel.available -> Text("Account sign-in is unavailable in this build.")
                account.needsPassword -> {
                    Text("Set your password", style = MaterialTheme.typography.headlineSmall)
                    Text("Your email is verified. Choose a password to use on another device.")
                    PasswordField(password, { password = it }, busy)
                    Button(
                        enabled = !busy && password.length >= 8,
                        onClick = {
                            val value = password
                            password = ""
                            submit { viewModel.finishPassword(value) }
                        }
                    ) { Text("Save password") }
                }
                verifiedEmail != null && !account.guest && form != AccountForm.SignIn -> {
                    Text("Signed in", style = MaterialTheme.typography.headlineSmall)
                    Text(verifiedEmail)
                    Text("Sign in with the same account to restore your synced expenses on another device.")
                    TextButton(enabled = !busy, onClick = launchGoogle) {
                        Icon(
                            painter = painterResource(R.drawable.ic_google),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = Color.Unspecified
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Sign in again with Google")
                    }
                    TextButton(onClick = { form = AccountForm.SignIn; email = verifiedEmail }) {
                        Text("Sign in with another account")
                    }
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    ProfileNameRow()
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    Text(
                        "Signing out turns Cloud Sync off and forgets the session. Your expenses stay on this device.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { submit { viewModel.signOut() } }
                    ) { Text("Sign out") }
                }
                linkEmail != null && account.guest -> {
                    Text("Verify your email", style = MaterialTheme.typography.headlineSmall)
                    Text("Open the verification link sent to $linkEmail, then return here.")
                    Button(enabled = !busy, onClick = { submit { viewModel.checkVerification() } }) {
                        Text("I verified my email")
                    }
                    TextButton(enabled = !busy, onClick = {
                        email = linkEmail
                        submit { viewModel.signUp(linkEmail, null) }
                    }) { Text("Resend email") }
                }
                form == AccountForm.Choices -> {
                    Text("Keep your expenses with you", style = MaterialTheme.typography.headlineSmall)
                    Text(if (account.guest) {
                        "Link a sign-in to your guest account to keep your synced expenses."
                    } else {
                        "An account lets you sync and restore expenses. You can start tracking and set this up later in Settings."
                    })
                    // The name is part of this identity whether or not an account exists yet, so it is
                    // editable here rather than only after signing in.
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    ProfileNameRow(viewModel)
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    OutlinedButton(enabled = !busy, modifier = Modifier.fillMaxWidth(),
                        onClick = launchGoogle) {
                        Icon(
                            painter = painterResource(R.drawable.ic_google),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            // Unspecified keeps the vector's own four brand colours; the default tint
                            // would flatten the mark into a single content colour.
                            tint = Color.Unspecified
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Continue with Google")
                    }
                    Button(enabled = !busy, modifier = Modifier.fillMaxWidth(),
                        onClick = { form = AccountForm.SignUp }) {
                        Text("Sign up with email")
                    }
                    if (!account.guest) {
                        TextButton(enabled = !busy, onClick = { form = AccountForm.SignIn }) {
                            Text("Already registered? Sign in")
                        }
                    }
                }
                form == AccountForm.ResetRequest -> {
                    Text("Reset your password", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Enter the email for your account and we'll send a link to set a new password. " +
                            "Open the link on this phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        enabled = !busy,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                    val addressReady = Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
                    Button(
                        enabled = !busy && addressReady,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val address = email.trim()
                            submit { viewModel.requestPasswordReset(address) }
                        }
                    ) { Text("Send reset link") }
                    TextButton(enabled = !busy, onClick = { form = AccountForm.SignIn }) {
                        Text("Back to sign in")
                    }
                }
                else -> {
                    val signingUp = form == AccountForm.SignUp
                    val linkGuest = signingUp && account.guest
                    Text(if (signingUp) "Create your account" else "Sign in with email",
                        style = MaterialTheme.typography.headlineSmall)
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        enabled = !busy,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!linkGuest) PasswordField(password, { password = it }, busy)
                    if (signingUp && !linkGuest) {
                        Text("Use at least 8 characters.", style = MaterialTheme.typography.bodySmall)
                    }
                    val ready = Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() &&
                        (linkGuest || if (signingUp) password.length >= 8 else password.isNotEmpty())
                    Button(enabled = !busy && ready, modifier = Modifier.fillMaxWidth(), onClick = {
                        val value = password
                        val address = email.trim()
                        password = ""
                        submit {
                            if (signingUp) viewModel.signUp(address, value.takeUnless { linkGuest })
                            else {
                                viewModel.signIn(address, value)
                                if (viewModel.message.value == "Signed in") form = AccountForm.Choices
                            }
                        }
                    }) {
                        Text(when {
                            linkGuest -> "Send verification email"
                            signingUp -> "Create account"
                            else -> "Sign in"
                        })
                    }
                    TextButton(enabled = !busy, onClick = {
                        form = AccountForm.Choices
                        password = ""
                    }) { Text("Back to sign-in options") }
                    // Offered on the sign-in form, where someone who has forgotten a password actually
                    // arrives. Not shown while signing up: there is no password to recover yet.
                    if (!signingUp && !linkGuest) {
                        TextButton(enabled = !busy, onClick = {
                            form = AccountForm.ResetRequest
                            password = ""
                        }) { Text("Forgot password?") }
                    }
                }
            }
            if (viewModel.available && (verifiedEmail == null || account.guest || account.needsPassword)) {
                TextButton(enabled = !busy, onClick = onDone) { Text("Set up later") }
            }
            if (busy) Text("Please wait…")
            (localMessage ?: message)?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun ProfileNameRow(viewModel: AccountViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val name by viewModel.username.collectAsStateWithLifecycle(initialValue = "")
    var editing by remember { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Display name", style = MaterialTheme.typography.titleSmall)
            Text(
                name.ifBlank { "Not set — the dashboard greets you without one" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = {
            draft = name
            editing = true
        }) { Text(if (name.isBlank()) "Add" else "Edit") }
    }

    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Display name") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Your name") },
                    placeholder = { Text("Optional") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val value = draft
                    editing = false
                    scope.launch { viewModel.setName(value) }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PasswordField(value: String, onChange: (String) -> Unit, busy: Boolean) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text("Password") },
        enabled = !busy,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth()
    )
}

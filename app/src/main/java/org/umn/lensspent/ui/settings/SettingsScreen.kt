package org.umn.lensspent.ui.settings

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale
import org.umn.lensspent.AppViewModelProvider
import org.umn.lensspent.BuildConfig
import kotlinx.coroutines.launch
import org.umn.lensspent.data.local.NoBudgetIdr
import org.umn.lensspent.data.local.ThemePreference
import org.umn.lensspent.data.model.MerchantCorrection
import org.umn.lensspent.formatIDR
import org.umn.lensspent.ui.budgetSupportingText
import org.umn.lensspent.ui.components.entryFieldColors
import org.umn.lensspent.ui.components.pageBarColors
import org.umn.lensspent.ui.parseBudgetInput

private enum class SettingsEditor { Budget, Appearance, Privacy, CloudSync, About, Corrections }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onOpenAccount: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingCsv by viewModel.pendingCsvExport.collectAsStateWithLifecycle()
    val confirmExport by viewModel.isConfirmingExport.collectAsStateWithLifecycle()
    val confirmRemoval by viewModel.isConfirmingReceiptRemoval.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val cloudSync by viewModel.cloudSyncState.collectAsStateWithLifecycle()
    val corrections by viewModel.merchantCorrections.collectAsStateWithLifecycle()
    val syncEnabled = cloudSync.enabled
    val scope = rememberCoroutineScope()
    var savingSync by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    var editor by rememberSaveable { mutableStateOf<SettingsEditor?>(null) }
    val closeEditor = { editor = null }

    LaunchedEffect(Unit) { viewModel.refreshReceiptSize() }
    LaunchedEffect(pendingCsv) {
        val csv = pendingCsv ?: return@LaunchedEffect
        val opened = runCatching {
            context.startActivity(Intent.createChooser(transactionsCsvIntent(csv), "Export transactions"))
        }.isSuccess
        if (opened) {
            viewModel.onCsvExportHandled()
        } else {
            viewModel.onCsvExportFailed()
            snackbar.showSnackbar("Couldn’t open the share menu.")
        }
    }

    when (editor) {
        SettingsEditor.Budget -> BudgetDialog(state.monthlyBudgetIdr, closeEditor) { amount ->
            viewModel.onBudgetConfirmed(amount)
            closeEditor()
        }
        SettingsEditor.Appearance -> ThemeDialog(state.themePreference, closeEditor) { theme ->
            viewModel.onThemeSelected(theme)
            closeEditor()
        }
        SettingsEditor.Privacy -> AlertDialog(
            onDismissRequest = closeEditor,
            title = { Text("Data & privacy") },
            text = {
                Text("Receipt photos and recognition stay on this device. " +
                    if (syncEnabled) "Test sync sends new expense details to Supabase."
                    else "New expenses are stored on this device.")
            },
            confirmButton = { TextButton(onClick = closeEditor) { Text("Done") } },
            dismissButton = {
                TextButton(onClick = {
                    closeEditor()
                    viewModel.onReceiptRemovalRequested()
                }) { Text("Delete receipt photos") }
            }
        )
        SettingsEditor.CloudSync -> AlertDialog(
            onDismissRequest = closeEditor,
            title = { Text(if (cloudSync.needsAccount) "Sign in to sync" else "Cloud sync") },
            text = {
                Text(when {
                    cloudSync.needsAccount ->
                        "Cloud sync keeps a copy of your expenses in your own account, so you can restore " +
                            "them on another phone if this one is lost.\n\n" +
                            "Sign in first and sync switches on by itself. Your expenses and receipt photos " +
                            "stay on this device either way."
                    syncEnabled ->
                        "Pausing stops uploads. Expenses already uploaded stay in your account."
                    else ->
                        "Sync new expense details to your own account, so they can be restored on another " +
                            "phone. Existing expenses and receipt photos stay on this device."
                })
            },
            confirmButton = {
                if (cloudSync.needsAccount) {
                    TextButton(onClick = {
                        closeEditor()
                        onOpenAccount()
                    }) { Text("Set up an account") }
                } else {
                    TextButton(enabled = !savingSync, onClick = {
                        savingSync = true
                        scope.launch {
                            val saved = viewModel.setCloudSyncEnabled(!syncEnabled)
                            savingSync = false
                            closeEditor()
                            if (!saved) snackbar.showSnackbar("Couldn’t update cloud sync.")
                        }
                    }) { Text(if (syncEnabled) "Pause sync" else "Turn on sync") }
                }
            },
            dismissButton = { TextButton(onClick = closeEditor) { Text(if (cloudSync.needsAccount) "Not now" else "Cancel") } }
        )
        SettingsEditor.Corrections -> CorrectionsDialog(
            corrections = corrections,
            onForget = viewModel::forgetMerchantCorrection,
            onDismiss = closeEditor
        )
        SettingsEditor.About -> AlertDialog(
            onDismissRequest = closeEditor,
            title = { Text("About LensSpent") },
            text = { Text("Version ${BuildConfig.VERSION_NAME}. Scan receipts and track your spending offline.") },
            confirmButton = { TextButton(onClick = closeEditor) { Text("Done") } }
        )
        null -> Unit
    }

    if (confirmExport) {
        CsvExportConfirmationDialog(viewModel::onExportDismissed, viewModel::onExportConfirmed)
    }
    if (confirmRemoval) {
        ReceiptRemovalConfirmationDialog(viewModel::onReceiptRemovalDismissed, viewModel::onReceiptRemovalConfirmed)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                colors = pageBarColors(),
                title = { Text("Settings", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingsCard {
                // One row for the person using the app. The account and the display name used to be
                // separate, which read as two identities when there is only ever one: the account is
                // the main thing here, and the name is a detail inside it.
                SettingsRow(
                    Icons.Default.Person,
                    "My account",
                    accountSummary(cloudSync, state.username),
                    profile = true,
                    onClick = onOpenAccount
                )
            }
            SettingsCard {
                SettingsRow(Icons.Default.AccountBalanceWallet, "Monthly budget",
                    if (state.monthlyBudgetIdr > NoBudgetIdr) formatIDR(state.monthlyBudgetIdr) else "Set a limit") {
                    editor = SettingsEditor.Budget
                }
                SettingsDivider()
                SettingsRow(Icons.Default.Lock, "Data & privacy",
                    if (state.storedReceiptBytes > 0) "${formatBytes(state.storedReceiptBytes)} of receipt photos"
                    else "Stored on this device") {
                    editor = SettingsEditor.Privacy
                }
                if (cloudSync.available) {
                    SettingsDivider()
                    SettingsRow(Icons.Default.Sync, "Cloud sync", cloudSync.status) {
                        editor = SettingsEditor.CloudSync
                    }
                }
                SettingsDivider()
                SettingsRow(Icons.Default.Share, "Export data", "Share your ledger as CSV",
                    onClick = viewModel::onExportRequested)
                SettingsDivider()
                SettingsRow(
                    Icons.Default.AutoFixHigh,
                    "Scan corrections",
                    when {
                        corrections.isEmpty() -> "Nothing remembered yet"
                        corrections.size == 1 -> "1 merchant remembered"
                        else -> "${corrections.size} merchants remembered"
                    }
                ) {
                    editor = SettingsEditor.Corrections
                }
                SettingsDivider()
                SettingsRow(Icons.Default.Palette, "Appearance", state.themePreference.label()) {
                    editor = SettingsEditor.Appearance
                }
                SettingsDivider()
                SettingsRow(Icons.Default.Info, "About LensSpent", "Version ${BuildConfig.VERSION_NAME}") {
                    editor = SettingsEditor.About
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.fillMaxWidth()) { content() }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(Modifier.padding(start = 49.dp))
}

/**
 * The one line under "My account".
 *
 * The name leads when there is one, because that is what the user chose to be called; the account state
 * follows it. Without a name the account state speaks alone. Both halves were separate rows before, which
 * read as two people on one device.
 */
private fun accountSummary(sync: CloudSyncUiState, username: String): String {
    val account = when {
        !sync.available -> null
        sync.needsAccount -> "Not signed in"
        else -> "Signed in"
    }
    return listOfNotNull(username.ifBlank { null }, account).joinToString(" · ")
        .ifBlank { "Add a display name" }
}

@Composable
private fun SettingsRow(icon: ImageVector, title: String, value: String, profile: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = if (profile) 72.dp else 58.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(if (profile) 44.dp else 24.dp).background(
                if (profile) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                CircleShape
            ),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CorrectionsDialog(
    corrections: List<MerchantCorrection>,
    onForget: suspend (String) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Scan corrections") },
        text = {
            if (corrections.isEmpty()) {
                Text(
                    "Nothing remembered yet. On a receipt you scan, tick \"Remember for future scans\" " +
                        "and the app will suggest your merchant name and category next time."
                )
            } else {
                Column(
                    Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "Applied as suggestions when the same shop is scanned again. Never an amount " +
                            "or a date.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    corrections.forEach { correction ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    // The normalized key is what the app matches on, so it is the
                                    // honest name for the entry when only a category was corrected.
                                    text = correction.correctedMerchant ?: correction.merchantKey,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (correction.correctedMerchant != null) {
                                        "from “${correction.merchantKey}”"
                                    } else {
                                        "category only"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = {
                                scope.launch { onForget(correction.merchantKey) }
                            }) { Text("Forget") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
private fun ThemeDialog(
    selected: ThemePreference,
    onDismiss: () -> Unit,
    onSelect: (ThemePreference) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Theme") },
        text = {
            Column(Modifier.selectableGroup()) {
                ThemePreference.entries.forEach { preference ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                            selected = preference == selected, role = Role.RadioButton,
                            onClick = { onSelect(preference) }
                        ),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == preference, onClick = null)
                        Text(preference.label())
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

private fun ThemePreference.label(): String = when (this) {
    ThemePreference.SYSTEM -> "Follow phone setting"
    ThemePreference.LIGHT -> "Light"
    ThemePreference.DARK -> "Dark"
}

@Composable
internal fun BudgetDialog(
    storedBudgetIdr: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var text by remember {
        mutableStateOf(if (storedBudgetIdr > NoBudgetIdr) storedBudgetIdr.toString() else "")
    }
    val parsed = parseBudgetInput(text)

    AlertDialog(
        // Back, or a tap outside: nothing has been written yet, so there is nothing to undo.
        onDismissRequest = onDismiss,
        title = { Text("Monthly budget") },
        text = {
            OutlinedTextField(
                colors = entryFieldColors(),
                value = text,
                onValueChange = { text = it },
                label = { Text("Amount") },
                singleLine = true,
                prefix = { Text("Rp") },
                isError = parsed == null,
                supportingText = { Text(budgetSupportingText(text, parsed)) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                // "Done" saves, as the button does: unreadable text leaves the dialog open, which is
                // the same thing the disabled button says.
                keyboardActions = KeyboardActions(onDone = { parsed?.let(onConfirm) }),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { parsed?.let(onConfirm) }, enabled = parsed != null) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/** Look and language: the two things about the app that are not about the spending. */

internal fun formatBytes(bytes: Long): String = when {
    bytes <= 0L -> "0 KB"
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
    else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}

@Composable
internal fun CsvExportConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(CsvExportDialogTitle) },
        text = { Text(CsvExportDialogBody) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Choose where to send") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

internal const val CsvExportDialogTitle = "Share your complete ledger?"

internal const val CsvExportDialogBody =
    "This creates a CSV containing every expense: date, merchant, category, amount and note. " +
        "The app hands it to whichever app you pick next, and that app's own privacy policy applies " +
        "to it from then on. Nothing is exported unless you choose a destination."

/** The receipt-image deletion disclosure: it removes photos, never ledger rows. */
@Composable
internal fun ReceiptRemovalConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete stored receipt images?") },
        text = {
            Text(
                "This removes the receipt photos and their OCR text from this device. Your " +
                    "expense history, amounts, categories and notes stay in the ledger."
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Delete images") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/**
 * The hand-off for an export: the whole CSV as the text of a share intent.
 *
 * Text rather than a written file, because a file needs a destination and, on older releases, a
 * storage permission to have one - while a text share reaches every target the user could want: mail,
 * a note, Drive, a spreadsheet app. The typed MIME is `text/plain` on purpose: most receivers, mail
 * clients above all, declare only that, and a CSV payload is text they will happily carry. Calling it
 * `text/csv` would hide the export from the apps people actually send things with.
 *
 * `NEW_TASK` is belt and braces - the caller is an activity today, and this keeps the same intent valid
 * if it is ever started from an application context, where the flag is required rather than optional.
 */
internal fun transactionsCsvIntent(csv: String): Intent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_SUBJECT, "LensSpent transactions")
    putExtra(Intent.EXTRA_TEXT, csv)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

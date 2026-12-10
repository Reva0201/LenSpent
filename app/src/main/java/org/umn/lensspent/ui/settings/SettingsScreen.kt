package org.umn.lensspent.ui.settings

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import kotlinx.coroutines.launch
import org.umn.lensspent.AppViewModelProvider
import org.umn.lensspent.BuildConfig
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

    // Everything here is a sheet rather than a centred dialog. A sheet rises from the bottom edge,
    // where the thumb already is, keeps the page's own colour behind it instead of a dim scrim, and
    // has room for the amount fields and lists these screens actually carry. The two confirmations
    // further down stay dialogs: a yes/no interrupt should be small and in the middle.
    when (editor) {
        SettingsEditor.Budget -> BudgetDialog(state.monthlyBudgetIdr, closeEditor) { amount ->
            viewModel.onBudgetConfirmed(amount)
            closeEditor()
        }
        SettingsEditor.Appearance -> ThemeSheet(
            selected = state.themePreference,
            onSelect = viewModel::onThemeSelected,
            onDismiss = closeEditor
        )
        SettingsEditor.Privacy -> PrivacySheet(
            storedBytes = state.storedReceiptBytes,
            syncEnabled = syncEnabled,
            onDeletePhotos = {
                closeEditor()
                viewModel.onReceiptRemovalRequested()
            },
            onDismiss = closeEditor
        )
        SettingsEditor.CloudSync -> CloudSyncSheet(
            state = cloudSync,
            saving = savingSync,
            onOpenAccount = {
                closeEditor()
                onOpenAccount()
            },
            onToggle = {
                savingSync = true
                scope.launch {
                    val saved = viewModel.setCloudSyncEnabled(!syncEnabled)
                    savingSync = false
                    closeEditor()
                    if (!saved) snackbar.showSnackbar("Couldn’t update cloud sync.")
                }
            },
            onDismiss = closeEditor
        )
        SettingsEditor.Corrections -> CorrectionsSheet(
            corrections = corrections,
            onForget = viewModel::forgetMerchantCorrection,
            onDismiss = closeEditor
        )
        SettingsEditor.About -> AboutSheet(onDismiss = closeEditor)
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

/**
 * The shell every settings sheet shares.
 *
 * The title sits at the top of the sheet's own content rather than in a bar, because the drag handle
 * above it already says "this is a layer". Bottom padding is generous: the last button has to clear
 * the gesture bar comfortably or a sheet feels like it is about to be swiped away.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            content()
        }
    }
}

@Composable
private fun CorrectionsSheet(
    corrections: List<MerchantCorrection>,
    onForget: suspend (String) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    SettingsSheet(title = "Scan corrections", onDismiss = onDismiss) {
        if (corrections.isEmpty()) {
            Text(
                "Nothing remembered yet. On a receipt you scan, tick “Remember for future scans” " +
                    "and the app will suggest your merchant name and category next time.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                "Applied as suggestions when the same shop is scanned again. Never an amount " +
                    "or a date.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(
                Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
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
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Done") }
    }
}

@Composable
private fun PrivacySheet(
    storedBytes: Long,
    syncEnabled: Boolean,
    onDeletePhotos: () -> Unit,
    onDismiss: () -> Unit
) {
    SettingsSheet(title = "Data & privacy", onDismiss = onDismiss) {
        Text(
            "Receipt photos and recognition stay on this device. " + if (syncEnabled) {
                "Sync sends new expense details — shop, amount, category, date — to your account. " +
                    "Photos are never uploaded."
            } else {
                "New expenses are stored on this device."
            },
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            if (storedBytes > 0) "${formatBytes(storedBytes)} of receipt photos are stored here."
            else "No receipt photos are stored here.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(onClick = onDeletePhotos, modifier = Modifier.fillMaxWidth()) {
            Text("Delete receipt photos")
        }
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Done") }
    }
}

@Composable
private fun CloudSyncSheet(
    state: CloudSyncUiState,
    saving: Boolean,
    onOpenAccount: () -> Unit,
    onToggle: () -> Unit,
    onDismiss: () -> Unit
) {
    SettingsSheet(
        title = if (state.needsAccount) "Sign in to sync" else "Cloud sync",
        onDismiss = onDismiss
    ) {
        Text(
            when {
                state.needsAccount ->
                    "Cloud sync keeps a copy of your expenses in your own account, so you can restore " +
                        "them on another phone if this one is lost.\n\n" +
                        "Sign in first and sync switches on by itself. Your expenses and receipt photos " +
                        "stay on this device either way."
                state.enabled ->
                    "Pausing stops uploads. Expenses already uploaded stay in your account."
                else ->
                    "Sync new expense details to your own account, so they can be restored on another " +
                        "phone. Existing expenses and receipt photos stay on this device."
            },
            style = MaterialTheme.typography.bodyMedium
        )
        if (state.needsAccount) {
            Button(onClick = onOpenAccount, modifier = Modifier.fillMaxWidth()) {
                Text("Set up an account")
            }
        } else {
            Button(
                enabled = !saving,
                onClick = onToggle,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (state.enabled) "Pause sync" else "Turn on sync") }
        }
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
            Text(if (state.needsAccount) "Not now" else "Cancel")
        }
    }
}

@Composable
private fun AboutSheet(onDismiss: () -> Unit) {
    SettingsSheet(title = "About LensSpent", onDismiss = onDismiss) {
        Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
        Text(
            "Scan receipts and track your spending offline. Recognition runs on the phone, so it " +
                "works without a connection, and receipt photos never leave this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Done") }
    }
}

@Composable
private fun ThemeSheet(
    selected: ThemePreference,
    onSelect: (ThemePreference) -> Unit,
    onDismiss: () -> Unit
) {
    SettingsSheet(title = "Appearance", onDismiss = onDismiss) {
        Column(Modifier.selectableGroup()) {
            ThemePreference.entries.forEach { preference ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).selectable(
                        selected = preference == selected, role = Role.RadioButton,
                        onClick = { onSelect(preference) }
                    ).padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = selected == preference, onClick = null)
                    Column {
                        Text(preference.label(), style = MaterialTheme.typography.titleSmall)
                        preference.note()?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Done") }
    }
}

/**
 * The one line under each choice where the label alone would leave a question.
 *
 * "Follow phone setting" is only obvious if the phone's own switch is not.
 */
private fun ThemePreference.note(): String? = when (this) {
    ThemePreference.SYSTEM -> "Matches the phone, including its automatic night switch."
    ThemePreference.LIGHT -> null
    ThemePreference.DARK -> null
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

    // Shared with the dashboard's budget card: the same number, asked the same way, wherever it is set.
    SettingsSheet(title = "Monthly budget", onDismiss = onDismiss) {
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
            // "Done" saves, as the button does: unreadable text leaves the sheet open, which is
            // the same thing the disabled button says.
            keyboardActions = KeyboardActions(onDone = { parsed?.let(onConfirm) }),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { parsed?.let(onConfirm) },
            enabled = parsed != null,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save budget") }
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Cancel") }
    }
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
    SettingsSheet(title = CsvExportDialogTitle, onDismiss = onDismiss) {
        Text(CsvExportDialogBody, style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onConfirm, modifier = Modifier.fillMaxWidth()) {
            Text("Choose where to send")
        }
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Cancel") }
    }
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
    SettingsSheet(title = "Delete stored receipt images?", onDismiss = onDismiss) {
        Text(
            "This removes the receipt photos and their OCR text from this device. Your " +
                "expense history, amounts, categories and notes stay in the ledger.",
            style = MaterialTheme.typography.bodyMedium
        )
        // Destructive actions are red, even here: the word "delete" is easier to skim past than a
        // colour that means "this one cannot be undone".
        Button(
            onClick = onConfirm,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            ),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Delete images") }
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Cancel") }
    }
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

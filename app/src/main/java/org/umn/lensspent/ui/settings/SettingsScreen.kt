package org.umn.lensspent.ui.settings

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale
import org.umn.lensspent.AppViewModelProvider
import org.umn.lensspent.data.local.ThemePreference
import org.umn.lensspent.ui.budgetSupportingText
import org.umn.lensspent.ui.parseBudgetInput
import org.umn.lensspent.ui.components.*
import org.umn.lensspent.ui.theme.*

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingCsv by viewModel.pendingCsvExport.collectAsStateWithLifecycle()
    val confirmingExport by viewModel.isConfirmingExport.collectAsStateWithLifecycle()
    val confirmingRemoval by viewModel.isConfirmingReceiptRemoval.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var editingBudget by rememberSaveable { mutableStateOf(false) }
    var exportFailed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.refreshReceiptSize() }
    LaunchedEffect(pendingCsv) {
        val csv = pendingCsv ?: return@LaunchedEffect
        val launched = runCatching {
            context.startActivity(Intent.createChooser(transactionsCsvIntent(csv), "Export transactions"))
        }.isSuccess
        exportFailed = !launched
        if (launched) viewModel.onCsvExportHandled() else viewModel.onCsvExportFailed()
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.xxl)) {
        LensHeader("Settings", onBack = onNavigateBack,
            subtitle = state.username.takeIf { it.isNotBlank() }?.let { "Tracking for $it" })
        LensPanel(Modifier.fillMaxWidth()) {
            LensSection("Monthly budget")
            if (state.monthlyBudgetIdr > 0L) MoneyReadout(state.monthlyBudgetIdr,
                style = LensType.moneyCompact, animate = false)
            else Text("No monthly budget set", style = LensType.body)
            LensButton("Edit budget", { editingBudget = true })
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            LensSection("Appearance")
            val options = ThemePreference.entries
            LensChoices(options.map { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                options.indexOf(state.themePreference), { viewModel.onThemeSelected(options[it]) })
            Text("Language · English", color = scheme.onSurfaceVariant, style = LensType.supporting)
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            LensSection("Privacy")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text("AI Insights networking", Modifier.weight(1f), style = LensType.row)
                Switch(
                    checked = state.aiNetworkEnabled && state.aiBackendConfigured,
                    onCheckedChange = viewModel::onAiNetworkEnabledChanged,
                    enabled = state.aiBackendConfigured,
                    modifier = Modifier.semantics { contentDescription = "AI Insights networking" }
                )
            }
            Text(aiPrivacySupportingText(state.aiBackendConfigured, state.aiNetworkEnabled,
                state.aiConsentGranted, state.aiAvailable), color = scheme.onSurfaceVariant, style = LensType.supporting)
        }
        LensPanel(Modifier.fillMaxWidth()) {
            LensSection("Data on this device")
            Text(formatBytes(state.storedReceiptBytes), style = LensType.moneyCompact)
            Text("Receipt images and on-device OCR are stored privately.", style = LensType.supporting)
            LensButton("Delete receipt photos", viewModel::onReceiptRemovalRequested, destructive = true)
            LensButton("Export transactions to CSV", {
                exportFailed = false
                viewModel.onExportRequested()
            })
            if (exportFailed) Text("Could not open the share sheet. Try again.", color = scheme.error, style = LensType.supporting)
        }
        Text("LensSpent 1.0", style = LensType.axis, color = scheme.onSurfaceVariant)
    }

    if (editingBudget) {
        BudgetDialog(state.monthlyBudgetIdr, { editingBudget = false }) {
            editingBudget = false
            viewModel.onBudgetConfirmed(it)
        }
    }
    if (confirmingExport) CsvExportConfirmationDialog(viewModel::onExportDismissed, viewModel::onExportConfirmed)
    if (confirmingRemoval) ReceiptRemovalConfirmationDialog(
        viewModel::onReceiptRemovalDismissed, viewModel::onReceiptRemovalConfirmed)
}

@Composable
private fun BudgetDialog(budget: Long, onDismiss: () -> Unit, onConfirm: (Long) -> Unit) {
    var text by rememberSaveable(budget) { mutableStateOf(if (budget == 0L) "" else budget.toString()) }
    val parsed = parseBudgetInput(text)
    LensDialog("Monthly budget", onDismiss, "Save", { parsed?.let(onConfirm) }, enabled = parsed != null) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            LensField(text, { text = it }, "Amount", prefix = "Rp", textStyle = LensType.value,
                error = parsed == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { parsed?.let(onConfirm) }))
            if (parsed != null && parsed > 0L) MoneyReadout(parsed, style = LensType.value, animate = false)
            else Text(budgetSupportingText(text, parsed), style = LensType.supporting)
        }
    }
}

internal fun aiPrivacySupportingText(
    backendConfigured: Boolean,
    networkEnabled: Boolean,
    consentGranted: Boolean,
    available: Boolean
): String = when {
    !backendConfigured ->
        "Unavailable in this build: no secure AI backend is configured. No API key is stored in the app."
    !networkEnabled -> "Off. Nothing about your spending is sent anywhere."
    !consentGranted ->
        "On, but not enabled yet: you will be asked to review what is sent before the first question."
    available ->
        "On. Your typed question and monthly totals by category are sent; receipts, notes and merchants never are."
    else -> "Off."
}

internal fun formatBytes(bytes: Long): String = when {
    bytes <= 0L -> "0 KB"
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
    else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}

@Composable
internal fun CsvExportConfirmationDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    LensDialog(CsvExportDialogTitle, onDismiss, "Choose where to send", onConfirm) {
        Text(CsvExportDialogBody, style = LensType.body)
    }
}

internal const val CsvExportDialogTitle = "Share your complete ledger?"
internal const val CsvExportDialogBody =
    "This creates a CSV containing every expense: date, merchant, category, amount and note. " +
        "The app hands it to whichever app you pick next, and that app's own privacy policy applies " +
        "to it from then on. Nothing is exported unless you choose a destination."

@Composable
internal fun ReceiptRemovalConfirmationDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    LensDialog("Delete stored receipt images?", onDismiss, "Delete images", onConfirm, destructive = true) {
        Text("This removes the receipt photos and their OCR text from this device. Your expense history, " +
            "amounts, categories and notes stay in the ledger.", style = LensType.body)
    }
}

internal fun transactionsCsvIntent(csv: String): Intent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_SUBJECT, "LensSpent transactions")
    putExtra(Intent.EXTRA_TEXT, csv)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

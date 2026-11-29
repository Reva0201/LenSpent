package org.umn.lensspent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.lensspent.ui.components.*
import org.umn.lensspent.ui.theme.*

@Composable
fun AddExpenseScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    transactionId: Long? = null,
    viewModel: AddExpenseViewModel = viewModel(
        key = "add-expense-${transactionId ?: "new"}",
        factory = AppViewModelProvider.addExpenseFactory(transactionId)
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val scheme = MaterialTheme.colorScheme
    LaunchedEffect(saved) { if (saved) onSaved() }

    Scaffold(
        modifier = Modifier.imePadding(),
        bottomBar = {
            if (!state.isPreparingEdit && !state.isMissingEdit) {
                Column(
                    Modifier.fillMaxWidth().background(scheme.surfaceContainerLow)
                        .navigationBarsPadding().padding(horizontal = Spacing.xl, vertical = Spacing.xs),
                    horizontalAlignment = Alignment.End
                ) {
                    if (!state.canSave && !state.isSaving) {
                        Text("Complete the required fields to save.", style = LensType.supporting,
                            color = scheme.onSurfaceVariant)
                    }
                    LensButton(
                        when {
                            state.isSaving -> "Saving"
                            state.isEditing -> "Save changes"
                            else -> "Save expense"
                        },
                        viewModel::save, primary = true, enabled = state.canSave && !state.isSaving
                    )
                }
            }
        }
    ) { inset ->
        Column(
            Modifier.fillMaxSize().padding(inset).verticalScroll(rememberScrollState()).padding(Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            LensHeader(if (state.isEditing) "Edit expense" else "New expense", onBack = onBack)
            when {
                state.isPreparingEdit -> LensLoading("Opening saved expense")
                state.isMissingEdit -> LensState("Expense unavailable", "This expense is no longer in the ledger.",
                    error = true) { LensButton("Go back", onBack) }
                else -> {
                    val enabled = !state.isSaving
                    LensPanel(Modifier.fillMaxWidth()) {
                        Text("Expense amount", style = LensType.label)
                        LensField(state.amountText, viewModel::onAmountChange, "Amount",
                            error = state.amountError, enabled = enabled, prefix = "Rp",
                            textStyle = LensType.moneyCompact,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }))
                        val amount = state.amountRupiah
                        if (amount != null && !state.amountError) {
                            Text(buildAnnotatedString {
                                append("Saves as ")
                                withStyle(LensType.value.toSpanStyle()) { append(formatIDR(amount)) }
                            }, style = LensType.supporting)
                        } else {
                            Text(state.amountSupportingText, style = LensType.supporting,
                                color = if (state.amountError) scheme.error else scheme.onSurfaceVariant)
                        }
                    }
                    LensField(state.merchant, viewModel::onMerchantChange, "Merchant",
                        supporting = if (state.merchantError) "Enter a merchant." else null,
                        error = state.merchantError, enabled = enabled,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next))
                    LensSection("Category")
                    if (state.categoryError) Text("Choose a category.", color = scheme.error, style = LensType.supporting)
                    LensCategoryPicker(state.categories, state.selectedCategoryId, viewModel::onCategorySelected,
                        enabled = enabled)
                    LensSection("Date")
                    StepperHeader(dayLabel(state.selectedDate), state.canStepForward && enabled,
                        { if (enabled) viewModel.onDayStep(it.toLong()) })
                    LensField(state.note, viewModel::onNoteChange, "Note (optional)",
                        supporting = "${state.note.length} / $NoteMaxLength", error = state.noteOverLimit,
                        enabled = enabled, singleLine = false,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                }
            }
        }
    }
}

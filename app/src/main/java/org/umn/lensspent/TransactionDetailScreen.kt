package org.umn.lensspent

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import org.umn.lensspent.data.model.Transaction
import org.umn.lensspent.ui.components.*
import org.umn.lensspent.ui.theme.*

@Composable
fun TransactionDetailScreen(
    transactionId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onNavigateToHome: () -> Unit,
    viewModel: TransactionDetailViewModel = viewModel(
        key = "transaction-detail-$transactionId",
        factory = AppViewModelProvider.transactionDetailFactory(transactionId)
    ),
    heroModifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val confirm by viewModel.confirmingDelete.collectAsStateWithLifecycle()
    val finished by viewModel.finished.collectAsStateWithLifecycle()
    val motion = rememberAnimationsEnabled()
    val scheme = MaterialTheme.colorScheme

    LaunchedEffect(finished, motion) {
        if (finished) {
            if (motion) delay(Motion.Standard.toLong())
            onBack()
        }
    }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg)
    ) {
        LensBack(onBack)
        AnimatedVisibility(!finished, exit = fadeOut(motionTween(Motion.Standard, motion)) +
            scaleOut(motionTween(Motion.Standard, motion), targetScale = 0.94f)) {
            when (val current = state) {
                TransactionDetailUiState.Loading -> LensLoading("Opening expense")
                TransactionDetailUiState.Missing -> LensState(
                    "Expense unavailable", "This expense is no longer in the ledger.", error = true
                ) { LensButton("Back to dashboard", onNavigateToHome) }
                is TransactionDetailUiState.Found -> ExpenseRecord(current.transaction, onEdit,
                    viewModel::requestDelete, heroModifier)
            }
        }
    }

    if (confirm) {
        LensDialog("Delete this expense?", viewModel::cancelDelete, "Delete", viewModel::confirmDelete,
            cancelLabel = "Keep", destructive = true) {
            Text("This removes the expense from your spending history and deletes its receipt photo, if present.",
                style = LensType.body, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ExpenseRecord(transaction: Transaction, onEdit: () -> Unit, onDelete: () -> Unit, heroModifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxl)) {
        LensPanel(heroModifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                LensCategoryMarker(transaction.category)
                Text(transaction.category.name, style = LensType.label, modifier = Modifier.weight(1f))
            }
            Text(transaction.merchant, style = LensType.screen)
            MoneyReadout(transaction.amount, animate = false)
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            DetailValue("Date and time",
                formatTransactionDate(transaction.occurredAt) + " · " + formatTransactionTime(transaction.occurredAt),
                data = true)
            DetailValue("Note", transaction.note?.takeIf { it.isNotBlank() } ?: "No note")
            DetailValue("Added", if (transaction.captureId == null) "By hand" else "From a receipt photo")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            LensButton("Edit expense", onEdit, Modifier.weight(1f), primary = true)
            LensButton("Delete", onDelete, Modifier.weight(1f), destructive = true)
        }
    }
}

@Composable
private fun DetailValue(label: String, value: String, data: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        Text(label, style = LensType.label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = if (data) LensType.value else LensType.body)
    }
}

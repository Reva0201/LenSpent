package org.umn.lensspent

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.lensspent.data.model.Transaction
import org.umn.lensspent.ui.components.CategoryBadge
import org.umn.lensspent.ui.components.CountUpAmount
import org.umn.lensspent.ui.components.LedgerRow
import org.umn.lensspent.ui.components.LedgerRule
import org.umn.lensspent.ui.components.LoadingPanel
import org.umn.lensspent.ui.components.Perforation
import org.umn.lensspent.ui.components.ReceiptPaperShape
import org.umn.lensspent.ui.settings.BudgetDialog
import org.umn.lensspent.ui.settings.SettingsViewModel
import org.umn.lensspent.ui.theme.LocalLensDarkTheme
import org.umn.lensspent.ui.theme.Motion
import org.umn.lensspent.ui.theme.ReceiptInk
import org.umn.lensspent.ui.theme.ReceiptPaper
import org.umn.lensspent.ui.theme.ReceiptPaperDark
import org.umn.lensspent.ui.theme.motionTween
import org.umn.lensspent.ui.theme.rememberAnimationsEnabled
import org.umn.lensspent.ui.theme.tabular

@Composable
fun HomeScreen(
    username: String,
    onNavigateToHistory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAddExpense: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    bottomBar: @Composable () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editingBudget by rememberSaveable { mutableStateOf(false) }
    if (editingBudget) {
        val settings: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
        BudgetDialog(state.monthlyBudget, onDismiss = { editingBudget = false }) { amount ->
            settings.onBudgetConfirmed(amount)
            editingBudget = false
        }
    }

    Scaffold(bottomBar = bottomBar) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item("header") { DashboardHeader(username, onNavigateToSettings) }
            item("budget") {
                if (state.isLoading) LoadingPanel("Opening your ledger")
                else BudgetReceipt(state, onEdit = { editingBudget = true })
            }
            if (!state.isLoading) {
                item("categories") { MonthCategories(state) }
                item("recent") { RecentExpenses(state.recentTransactions, onNavigateToHistory,
                    onNavigateToAddExpense, onOpenTransaction) }
            }
        }
    }
}

@Composable
private fun DashboardHeader(username: String, onSettings: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.lens_mark), null, Modifier.size(23.dp),
                tint = MaterialTheme.colorScheme.primary)
            Text("LensSpent", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary)
            FilledTonalIconButton(onClick = onSettings) {
                Icon(Icons.Default.Settings, "Settings")
            }
        }
        if (username.isNotBlank()) {
            Text("Hi, $username", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun BudgetReceipt(state: HomeUiState, onEdit: () -> Unit) {
    val progress by animateFloatAsState(state.budgetUsedFraction,
        motionTween(Motion.Deliberate, rememberAnimationsEnabled(), Motion.Decelerate),
        label = "Monthly budget progress")
    val label = state.spentLabel
    val dark = LocalLensDarkTheme.current
    // The card is a printed receipt: warm sand paper with the app's own ink on it. In light mode that
    // means dark text, because light text on sand is unreadable; in dark mode the stock darkens and the
    // ink stays the light text the rest of the dashboard already uses.
    val paper = if (dark) ReceiptPaperDark else ReceiptPaper
    val paperInk = if (dark) Color(0xFFF4F5F8) else ReceiptInk
    val accent = if (dark) Color(0xFFCBBF9C) else Color(0xFF2B2F36)
    val rule = paperInk.copy(alpha = 0.34f)
    Surface(onClick = onEdit, modifier = Modifier.fillMaxWidth(), shape = ReceiptPaperShape,
        contentColor = paperInk, color = paper) {
        Column(
            Modifier.background(paper)
                .padding(start = 17.dp, end = 17.dp, top = 14.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                Text(state.monthName, style = MaterialTheme.typography.labelMedium)
                Icon(Icons.Default.Edit, "Edit monthly budget", Modifier.size(17.dp))
            }
            CountUpAmount(state.monthTotal, MaterialTheme.typography.displayMedium, paperInk)
            if (state.hasBudget) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = accent, trackColor = rule, gapSize = 0.dp, drawStopIndicator = {})
                Perforation(rule)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Overspending floors "left to spend" at zero, which would read as a full budget rather
                    // than a spent one, so the figure names the overage instead of showing nothing.
                    BudgetFigure(state.remainingLabel, state.remainingAmount, Modifier.weight(1f))
                    BudgetFigure("Monthly budget", state.monthlyBudget, Modifier.weight(1f))
                }
            } else {
                Text("Set a monthly budget", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun BudgetFigure(label: String, amount: Long, modifier: Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(formatIDR(amount).replace(".", ".\u200B"), style = MaterialTheme.typography.titleSmall.tabular)
    }
}

@Composable
private fun MonthCategories(state: HomeUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Spending by category", Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleLarge)
            Text("This month", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (state.monthCategories.isEmpty()) {
            Text("No expenses this month", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            BoxWithConstraints {
                val columns = if (maxWidth < 320.dp || LocalDensity.current.fontScale >= 1.45f) 1 else 2
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.monthCategories.take(4).chunked(columns).forEach { categories ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            categories.forEach { entry ->
                                Surface(Modifier.weight(1f), shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                    Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        CategoryBadge(entry.category, size = 30.dp)
                                        BudgetFigure(entry.category.name, entry.amount, Modifier.weight(1f))
                                    }
                                }
                            }
                            if (categories.size < columns) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardSection(title: String, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        TextButton(onClick = onClick) { Text(action) }
    }
}

@Composable
private fun RecentExpenses(recent: List<Transaction>, onHistory: () -> Unit, onAdd: () -> Unit,
                           onOpen: (Long) -> Unit) {
    Column {
        DashboardSection("Recent expenses", "See all", onHistory)
        Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
            Column {
                if (recent.isEmpty()) {
                    Text("No expenses yet", Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                recent.take(3).forEachIndexed { index, expense ->
                    if (index > 0) LedgerRule()
                    LedgerRow(title = expense.merchant,
                        subtitle = "${expense.category.name} · ${formatTransactionDate(expense.occurredAt)}",
                        amount = formatIDR(expense.amount), leading = { CategoryBadge(expense.category, size = 32.dp) },
                        onClick = { onOpen(expense.id) })
                }
            }
        }
        TextButton(onClick = onAdd, modifier = Modifier.align(Alignment.End)) {
            Icon(Icons.Default.Add, null, Modifier.size(18.dp))
            Text("Add expense", Modifier.padding(start = 5.dp))
        }
    }
}

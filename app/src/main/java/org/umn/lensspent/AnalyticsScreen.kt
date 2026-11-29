package org.umn.lensspent

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch
import org.umn.lensspent.data.SpendingAggregator
import org.umn.lensspent.data.localDate
import org.umn.lensspent.ui.components.*
import org.umn.lensspent.ui.theme.*

private val Compartments = listOf("Daily", "Weekly", "Yearly", "Categories")
private val HistoryDate = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)

@Composable
fun AnalyticsScreen(
    onNavigateBack: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    viewModel: AnalyticsViewModel = viewModel(factory = AppViewModelProvider.Factory),
    expenseBounds: @Composable (Long) -> Modifier = { Modifier }
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pager = rememberPagerState { Compartments.size }
    val historyScroll = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val motion = rememberAnimationsEnabled()
    val history = remember(state.history) { state.history.groupBy { it.localDate() } }
    val categoriesOnly = pager.currentPage == Compartments.lastIndex

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.xl, vertical = Spacing.xs),
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Trends", Modifier.weight(1f), style = LensType.screen)
            LensBack(onNavigateBack)
        }
        HorizontalPager(
            pager,
            modifier = Modifier.weight(if (categoriesOnly) 1f else 1.3f).fillMaxWidth(),
            key = { Compartments[it] }
        ) { page ->
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = Spacing.xl, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                if (state.isLoading) {
                    item("trends-loading") { LensLoading("Reading spending history") }
                } else {
                    when (page) {
                        0 -> item("daily") {
                            LensPanel(Modifier.fillMaxWidth()) {
                                StepperHeader(dayLabel(state.selectedDate), state.canStepForwardDay, viewModel::stepDay)
                                Text("Daily total", style = LensType.label)
                                MoneyReadout(state.selectedDateTotal)
                                if (state.hasPurchases) {
                                    Text("${state.selectedDay.purchaseCount} expenses", style = LensType.body)
                                    Text("Largest expense", style = LensType.label)
                                    state.selectedDay.largest?.let { largest ->
                                        Text(largest.merchant, style = LensType.body)
                                        MoneyReadout(largest.amount, style = LensType.value, animate = false)
                                    }
                                } else {
                                    Text("No expenses recorded for this day.", style = LensType.supporting)
                                }
                            }
                        }
                        1 -> item("weekly") {
                            LensPanel(Modifier.fillMaxWidth()) {
                                StepperHeader(dateRangeLabel(state.weekStart, state.weekStart.plusDays(6)),
                                    state.canStepForwardWeek, viewModel::stepWeek)
                                TrendPeriod("Total this week", state.weekAmounts, SpendingAggregator.dailyLabels)
                            }
                        }
                        2 -> item("yearly") {
                            LensPanel(Modifier.fillMaxWidth()) {
                                TrendPeriod("${state.year} total", state.yearAmounts, SpendingAggregator.monthlyLabels)
                            }
                        }
                        else -> {
                            item("category-total") {
                                LensPanel(Modifier.fillMaxWidth()) {
                                    Text("${state.monthName} by category", style = LensType.section)
                                    MoneyReadout(state.monthTotal)
                                }
                            }
                            if (state.categoryTotals.isEmpty()) {
                                item("category-empty") {
                                    LensState("No category spending", "Expenses from this month will appear here.")
                                }
                            }
                            items(state.categoryTotals, key = { it.category.id }) { summary ->
                                LensPanel(Modifier.fillMaxWidth()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                        LensCategoryMarker(summary.category)
                                        Column(Modifier.weight(1f)) {
                                            Text(summary.category.name, style = LensType.row)
                                            MoneyReadout(summary.amount, style = LensType.value, animate = false)
                                            Text("${(summary.share * 100f).toInt()}% of this month", style = LensType.label)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(!categoriesOnly, modifier = Modifier.weight(1f),
            enter = fadeIn(motionTween(Motion.Standard, motion)),
            exit = fadeOut(motionTween(Motion.Quick, motion))) {
            LazyColumn(
                Modifier.fillMaxSize(), state = historyScroll,
                contentPadding = PaddingValues(horizontal = Spacing.xl, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                item("history-title") {
                    LensSection("All transactions") {
                        Text("${state.history.size} expenses", style = LensType.supporting)
                    }
                }
                if (!state.isLoading && history.isEmpty()) {
                    item("history-empty") { LensState("No expenses yet", "Saved expenses will appear here.") }
                }
                history.forEach { (date, rows) ->
                    item("date-$date") {
                        Text(date.format(HistoryDate), Modifier.padding(top = Spacing.sm),
                            style = LensType.axis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(rows, key = { it.id }) { transaction ->
                        LensExpenseRow(transaction, { onOpenTransaction(transaction.id) }, expenseBounds(transaction.id))
                    }
                }
            }
        }
        LensChoices(Compartments, pager.currentPage, { page ->
            scope.launch {
                if (motion) pager.animateScrollToPage(page, animationSpec = motionTween(Motion.Standard))
                else pager.scrollToPage(page)
            }
        }, Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = Spacing.xl, vertical = Spacing.xs))
    }
}

@Composable
private fun TrendPeriod(title: String, values: List<Long>, labels: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(title, style = LensType.label)
        MoneyReadout(values.sum(), style = LensType.moneyShort)
        if (values.any { it > 0L }) {
            LensPlot(values, labels, initialSelection = values.indexOfLast { it > 0L })
        } else {
            LensState("No spending in this period", "Expenses from this period will appear here.")
        }
    }
}

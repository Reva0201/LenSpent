package org.umn.lensspent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch
import org.umn.lensspent.data.DaySummary
import org.umn.lensspent.data.SpendingAggregator
import org.umn.lensspent.data.model.Transaction
import org.umn.lensspent.ui.components.CategoryBadge
import org.umn.lensspent.ui.components.CategoryShareRow
import org.umn.lensspent.ui.components.LedgerRow
import org.umn.lensspent.ui.components.LedgerRule
import org.umn.lensspent.ui.components.LoadingPanel
import org.umn.lensspent.ui.components.SegmentedTabs
import org.umn.lensspent.ui.components.entryFieldColors
import org.umn.lensspent.ui.components.pageBarColors
import org.umn.lensspent.ui.theme.Motion
import org.umn.lensspent.ui.theme.Spacing
import org.umn.lensspent.ui.theme.motionTween
import org.umn.lensspent.ui.theme.rememberAnimationsEnabled
import org.umn.lensspent.ui.theme.syncOkColor

private val AnalyticsTabs = listOf("Daily", "Weekly", "Half-year", "Categories")

private val HistoryDateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)

/** "11-09-2026 - 18-09-2026": the week the stepper is currently on, Monday through Sunday. */
private fun weekRangeLabel(weekStart: LocalDate): String =
    dateRangeLabel(weekStart, weekStart.plusDays(6))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    onOpenTransaction: (Long) -> Unit,
    bottomBar: @Composable () -> Unit,
    viewModel: AnalyticsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { AnalyticsTabs.size })
    val scope = rememberCoroutineScope()
    val animationsEnabled = rememberAnimationsEnabled()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = bottomBar,
        topBar = {
            TopAppBar(
                colors = pageBarColors(),
                title = { Text("Trends", style = MaterialTheme.typography.headlineMedium) },
                windowInsets = TopAppBarDefaults.windowInsets
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (!uiState.isLoading) {
                Surface(
                    Modifier.fillMaxWidth().padding(horizontal = Spacing.lg),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Column(Modifier.padding(Spacing.lg)) {
                        Text("Spent in ${uiState.monthName}", style = MaterialTheme.typography.labelLarge)
                        Text(formatIDR(uiState.monthTotal), style = MaterialTheme.typography.displaySmall)
                    }
                }
            }
            // The tab strip stays put while the compartment below it scrolls: switching periods
            // should not require scrolling back to the top first.
            SegmentedTabs(
                options = AnalyticsTabs,
                selectedIndex = pagerState.currentPage,
                onSelect = { index ->
                    scope.launch {
                        // Same duration and curve as the pill, so the strip and the page it controls
                        // move as one object. The default pager spring overshoots slightly, which read
                        // as a wobble on a screen of otherwise still content.
                        pagerState.animateScrollToPage(
                            index,
                            animationSpec = motionTween(
                                Motion.Standard,
                                animationsEnabled,
                                Motion.StandardEasing
                            )
                        )
                    }
                },
                modifier = Modifier.padding(
                    start = Spacing.lg,
                    end = Spacing.lg,
                    top = Spacing.sm,
                    bottom = Spacing.sm
                )
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                key = { page -> AnalyticsTabs[page] }
            ) { page ->
                val contentPadding = PaddingValues(
                    start = Spacing.lg,
                    end = Spacing.lg,
                    top = Spacing.sm,
                    bottom = Spacing.xxxl
                )
                when (page) {
                    0 -> DailyPage(
                        state = uiState,
                        onOffsetChange = viewModel::stepDay,
                        contentPadding = contentPadding,
                        onOpenTransaction = onOpenTransaction
                    )

                    1 -> ChartPage(
                        title = if (uiState.canStepForwardWeek) "Weekly spending" else "This week",
                        data = uiState.weekSeries,
                        labels = SpendingAggregator.dailyLabels,
                        contentPadding = contentPadding
                    ) {
                        StepperHeader(
                            label = weekRangeLabel(uiState.weekStart),
                            nextEnabled = uiState.canStepForwardWeek,
                            onStep = viewModel::stepWeek
                        )
                    }

                    2 -> ChartPage(
                        title = "${uiState.year} · ${uiState.halfTitle}",
                        data = uiState.halfSeries,
                        labels = uiState.halfLabels,
                        contentPadding = contentPadding
                    ) {
                        StepperHeader(
                            label = if (uiState.half == 0) {
                                "Jan – Jun ${uiState.year}"
                            } else {
                                "Jul – Dec ${uiState.year}"
                            },
                            nextEnabled = uiState.canStepForwardHalf,
                            onStep = viewModel::stepHalf
                        )
                    }

                    else -> CategoryPage(
                        state = uiState,
                        contentPadding = contentPadding
                    )
                }
            }

        }
    }
}

/**
 * The fourth compartment: where the month's money actually went.
 *
 * Ranked bars rather than a donut: nine categories are easier to compare as lengths than as arcs, and
 * each row can carry its own amount without a legend.
 */
@Composable
private fun CategoryPage(
    state: AnalyticsUiState,
    contentPadding: PaddingValues
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        item {
            Column(
                modifier = Modifier.padding(bottom = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.xxs)
            ) {
                Text(
                    text = "By category",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${state.monthName} · ${formatIDR(state.monthTotal)} spent",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (state.categoryTotals.isEmpty()) {
            item {
                Text(
                    text = "No spending recorded this month yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(state.categoryTotals, key = { it.category.id }) { total ->
                CategoryShareRow(
                    category = total.category,
                    amount = total.amount,
                    share = total.share,
                    formattedAmount = formatIDR(total.amount)
                )
            }
        }

    }
}

/** Chart compartment: an optional header, the shared bar chart, then the ledger that produced it. */
@Composable
private fun ChartPage(
    title: String,
    data: List<Float>,
    labels: List<String>,
    contentPadding: PaddingValues,
    header: (@Composable () -> Unit)? = null
) {
    // The chart is sized from the height the compartment actually has rather than a fixed number.
    // A fixed 160dp was correct on a 360dp phone and left a dead band under the axis on a wide one;
    // a fixed 208dp was correct when wide and pushed the month axis under the ledger. Measuring the
    // column keeps the plot as tall as the space allows on every device, with a floor so the bars
    // never collapse and a ceiling so a tablet does not turn one week into a skyscraper.
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val fontScale = LocalDensity.current.fontScale.coerceAtMost(1.6f)
        val reserved = (if (header == null) 100.dp else 148.dp) * fontScale
        val chartHeight = if (data.any { it > 0f }) (maxHeight - reserved).coerceIn(116.dp, 280.dp) else 104.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            if (header != null) {
                header()
            }

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = formatIDR(data.sum().toLong()) + " spent in this period",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
                SpendingBarChart(
                    data = data,
                    labels = labels,
                    barAreaHeight = chartHeight,
                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)
                )
            }
        }
    }
}

/**
 * Daily compartment: the stepper, the day's spend, and how it is made up.
 *
 * The day's totals sit together at the top, then the ledger. The stat row is allowed to stack when
 * the font scale would otherwise squeeze two amounts onto one line.
 */
@Composable
private fun DailyPage(
    state: AnalyticsUiState,
    onOffsetChange: (Int) -> Unit,
    contentPadding: PaddingValues,
    onOpenTransaction: (Long) -> Unit
) {
    val date = state.selectedDate
    val spent = state.selectedDateTotal
    val dayExpenses = remember(date, state.history) {
        val zone = ZoneId.systemDefault()
        val start = SpendingAggregator.startOfDayMillis(date, zone)
        val end = SpendingAggregator.startOfDayMillis(date.plusDays(1), zone)
        state.history.filter { it.occurredAt >= start && it.occurredAt < end }
    }
    val context = if (date == state.today) {
        "on this day so far"
    } else {
        "on ${dayName(date)}"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        item {
            StepperHeader(
                label = dayLabel(date),
                nextEnabled = state.canStepForwardDay,
                onStep = onOffsetChange
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    text = if (state.hasPurchases) "You have spent" else "Nothing recorded",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatIDR(spent),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = context,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (state.hasPurchases) {
            item {
                DayStatRow(
                    summary = state.selectedDay,
                    modifier = Modifier.padding(top = Spacing.md, bottom = Spacing.md)
                )
            }
        }

        items(dayExpenses, key = { it.id }) { transaction ->
            HistoryExpenseRow(transaction, onOpenTransaction)
        }

    }
}

/**
 * The ledger's sync state, in the History app bar.
 *
 * A word plus a dot rather than an icon alone: "Syncing" and "Up to date" are the two states a user
 * actually needs to tell apart, and a spinner with no text is ambiguous about whether it is working or
 * stuck. The count of waiting rows appears only when there is something waiting, so a synced ledger
 * says nothing extra.
 */
@Composable
private fun SyncBadge(status: HistorySyncStatus, pendingCount: Int) {
    if (status == HistorySyncStatus.Unavailable) return

    val scheme = MaterialTheme.colorScheme
    val ok = syncOkColor()
    val (label, tint) = when (status) {
        // Green in both schemes: a synced ledger is the one state that must never look neutral, because
        // "grey dot" is how the badge says "off" or "unknown" everywhere else.
        HistorySyncStatus.UpToDate -> "Synced" to ok
        HistorySyncStatus.Syncing -> "Syncing" to ok
        HistorySyncStatus.Failed -> "Retrying" to scheme.error
        HistorySyncStatus.Off -> "Sync off" to scheme.onSurfaceVariant
        HistorySyncStatus.SignInRequired -> "Not signed in" to scheme.onSurfaceVariant
        HistorySyncStatus.Unavailable -> return
    }
    val detail = if (pendingCount > 0) "$label · $pendingCount" else label

    Row(
        modifier = Modifier
            .padding(end = Spacing.md)
            .clip(MaterialTheme.shapes.large)
            .background(scheme.surfaceContainerHigh)
            .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (status == HistorySyncStatus.Syncing) {
            CircularProgressIndicator(
                modifier = Modifier.size(12.dp),
                strokeWidth = 1.5.dp,
                color = tint
            )
        } else {
            Box(Modifier.size(8.dp).clip(CircleShape).background(tint))
        }
        Text(detail, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerHistoryScreen(
    onOpenTransaction: (Long) -> Unit,
    bottomBar: @Composable () -> Unit,
    viewModel: AnalyticsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val pendingExpenses by viewModel.pendingExpenseIds.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<Long?>(null) }
    val categories = remember(state.history) { state.history.map(Transaction::category).distinctBy { it.id } }
    val visible = remember(state.history, query, selectedCategory) {
        val search = query.trim()
        state.history.filter { transaction ->
            (selectedCategory == null || transaction.category.id == selectedCategory) &&
                (transaction.merchant.contains(search, ignoreCase = true) ||
                    transaction.note.orEmpty().contains(search, ignoreCase = true))
        }
    }
    Scaffold(bottomBar = bottomBar, topBar = {
        TopAppBar(
            title = { Text("History", style = MaterialTheme.typography.headlineMedium) },
            actions = { SyncBadge(syncStatus, pendingExpenses.size) },
            colors = pageBarColors()
        )
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = Spacing.xxl)) {
            if (state.isLoading) {
                item { LoadingPanel("Opening your ledger", modifier = Modifier.padding(horizontal = Spacing.lg)) }
            } else {
                item {
                    OutlinedTextField(
                        query, { query = it },
                        Modifier.fillMaxWidth().padding(horizontal = Spacing.lg),
                        label = { Text("Search expenses") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        colors = entryFieldColors()
                    )
                    LazyRow(contentPadding = PaddingValues(horizontal = Spacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        item {
                            FilterChip(selectedCategory == null, { selectedCategory = null }, { Text("All") })
                        }
                        items(categories, key = { it.id }) { category ->
                            FilterChip(selectedCategory == category.id, { selectedCategory = category.id },
                                { Text(category.name) })
                        }
                    }
                    val count = visible.size
                    Text(if (count == 1) "1 expense" else "$count expenses",
                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (visible.isEmpty() && state.history.isNotEmpty()) {
                    item { Text("No matching expenses", Modifier.padding(Spacing.lg)) }
                } else {
                    historyItems(visible, pendingExpenses, onOpenTransaction)
                }
            }
        }
    }
}

/**
 * The selected day's two numbers: how many expenses were logged, and the largest.
 *
 * Flat groupings rather than two raised cards, and a column on a narrow or large-text phone so the
 * amount and its merchant never have to be ellipsized to fit.
 */
@Composable
private fun DayStatRow(summary: DaySummary, modifier: Modifier = Modifier) {
    val largest = summary.largest
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        DayStat(
            value = summary.purchaseCount.toString(),
            label = if (summary.purchaseCount == 1) "purchase" else "purchases",
            supporting = null,
            modifier = Modifier.weight(1f)
        )
        largest?.let {
            DayStat(
                value = formatIDR(it.amount),
                label = "biggest expense",
                supporting = it.merchant,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DayStat(
    value: String,
    label: String,
    supporting: String?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .heightIn(min = 96.dp)
            .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (supporting != null) {
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** A LazyListScope helper for the shared, date-grouped ledger. */
private fun androidx.compose.foundation.lazy.LazyListScope.historyItems(
    history: List<Transaction>,
    pendingExpenses: Set<Long>,
    onOpenTransaction: (Long) -> Unit
) {
    if (history.isEmpty()) {
        item {
            Text(
                text = "No spending recorded yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = Spacing.md)
            )
        }
        return
    }

    val grouped = history
        .groupBy {
            java.time.Instant.ofEpochMilli(it.occurredAt)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
        }
        .toSortedMap(compareByDescending { it })

    grouped.forEach { (date, transactions) ->
        item(key = "date-$date") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Text(
                    text = date.format(HistoryDateFormatter),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
        items(transactions, key = { it.id }) { txn ->
            HistoryExpenseRow(txn, onOpenTransaction, Modifier.animateItem(), pending = txn.id in pendingExpenses)
        }
    }
}

@Composable
private fun HistoryExpenseRow(
    transaction: Transaction,
    onOpenTransaction: (Long) -> Unit,
    modifier: Modifier = Modifier,
    pending: Boolean = false
) {
    LedgerRow(
        title = transaction.merchant,
        subtitle = "${transaction.category.name} · ${formatTransactionTime(transaction.occurredAt)}" +
            if (pending) " · Pending sync" else "",
        amount = formatIDR(transaction.amount),
        leading = { CategoryBadge(transaction.category, size = 40.dp) },
        onClick = { onOpenTransaction(transaction.id) },
        modifier = modifier
    )
    LedgerRule()
}

package sjrah.saku.feature.expenses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuCalendar
import sjrah.saku.designsystem.components.SakuCalendarIntensity
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuChromeEdge
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuMerchantSpend
import sjrah.saku.designsystem.components.SakuSheet
import sjrah.saku.designsystem.components.SakuSpendStats
import sjrah.saku.designsystem.components.charts.SakuChartDatum
import sjrah.saku.designsystem.components.charts.SakuChartSlice
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.LocalSakuToast
import sjrah.saku.designsystem.components.SakuTextField
import sjrah.saku.designsystem.components.SakuToastData
import sjrah.saku.designsystem.components.SakuToastDuration
import sjrah.saku.designsystem.components.SakuToastTone
import sjrah.saku.designsystem.components.SakuThemeToggle
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.SakuTopBar
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.rememberSakuChrome
import sjrah.saku.designsystem.components.sakuChrome
import sjrah.saku.saveExport
import sjrah.saku.domain.CalendarDay
import sjrah.saku.domain.CalendarMonth
import sjrah.saku.domain.DaySpend
import sjrah.saku.domain.PeriodSelection
import sjrah.saku.domain.Transaction
import sjrah.saku.domain.TransactionKind
import sjrah.saku.domain.csvFileName
import sjrah.saku.domain.transactionsToCsv
import sjrah.saku.domain.formatUsd
import sjrah.saku.domain.expenseStats
import sjrah.saku.domain.sampleLedger
import sjrah.saku.domain.sampleToday

/**
 * Transactions, led by a calendar (design: `design/screens/transaction_history_filter` for the ledger,
 * with the calendar and the period model added on top).
 *
 * The page is one question — what happened in this period — so it has one state: what the calendar
 * has selected. Everything below it is derived: the cashflow totals, the day groups, the CSV of the
 * rows on screen. Tapping a day shows that day; dragging across days shows the span; the ledger,
 * totals and export follow without any of them being told separately.
 *
 * The chart cards that used to sit here are gone: Budgets already plots velocity and the six-month
 * trend from its own fixture, and the category donut moved into the spend-stats sheet where "where
 * did it go" is the question being asked.
 *
 * @param initialSelection the period to open on — the screenshot harness starts on a dragged range.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpensesScreen(
    modifier: Modifier = Modifier,
    initialSelection: PeriodSelection = PeriodSelection.Day(sampleToday),
    /** Opens the stats sheet on first composition — used by the screenshot harness. */
    openStats: Boolean = false,
    /**
     * Opens this row's detail sheet on first composition — used by the screenshot harness, which
     * needs the sheet up without driving a tap.
     */
    initialDetailId: String? = null,
    /** Which of that row's proofs to open over the sheet; null leaves the sheet alone. */
    initialProofIndex: Int? = null,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing
    val chrome = rememberSakuChrome()
    val scrollState = rememberScrollState()
    SakuChromeScrollDriver(scrollState)

    var month by remember { mutableStateOf(CalendarMonth.of(sampleToday)) }
    var selection by remember { mutableStateOf(initialSelection) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(TxFilter.All) }
    // The day a drag started on; the span grows from it while the finger moves.
    var rangeAnchor by remember { mutableStateOf<CalendarDay?>(null) }
    var exportMessage by remember { mutableStateOf<String?>(null) }
    var statsOpen by remember { mutableStateOf(openStats) }
    // The row whose detail is open. One sheet at a time: a second tap replaces the first.
    var detailRow by remember {
        mutableStateOf(initialDetailId?.let { id -> sampleLedger.transactions.firstOrNull { it.id == id } })
    }
    val toast = LocalSakuToast.current

    val heat = remember(month) { sampleLedger.spentByDay(PeriodSelection.Month(month)) }
    val hottestDay = heat.values.maxOrNull() ?: 0
    val selectedDays = remember(selection, month) {
        month.days().filter { it in selection }.map { it.day }.toSet()
    }
    val days = remember(selection, query, filter) { sampleLedger.days(selection).filtered(query, filter) }
    val income = sampleLedger.incomeIn(selection)
    val outflow = sampleLedger.outflowIn(selection)
    val rowCount = days.sumOf { it.count }
    val stats = remember(selection) { sampleLedger.expenseStats(selection) }
    // The rail under each merchant is relative to the leader, so a quiet period still shows a
    // ranking instead of five near-empty bars.
    val merchantRows = remember(stats) {
        val leader = stats.merchants.firstOrNull()?.cents ?: 0
        stats.merchants.take(MerchantRows).map { merchant ->
            SakuMerchantSpend(
                name = merchant.merchant,
                countLabel = "${merchant.count}\u00D7",
                amountLabel = formatUsd(merchant.cents),
                share = if (leader > 0) merchant.cents.toFloat() / leader else 0f,
            )
        }
    }
    val categorySlices = remember(stats, colors, semantic) {
        val palette = listOf(colors.primaryContainer, colors.primary, semantic.success, semantic.warning)
        stats.categories.mapIndexed { index, category ->
            SakuChartSlice(
                label = category.pocket,
                value = category.share * 100f,
                color = palette[index % palette.size],
            )
        }
    }

    // A different period is a different report; leaving the old one open would lie about it.
    var reportedSelection by remember { mutableStateOf(selection) }
    LaunchedEffect(selection) {
        if (selection != reportedSelection) {
            reportedSelection = selection
            statsOpen = false
            detailRow = null
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        SakuTopBar(
            title = "Saku",
            subtitle = "Transactions",
            modifier = Modifier
                .padding(horizontal = spacing.pageMargin, vertical = spacing.sm)
                .sakuChrome(chrome, SakuChromeEdge.Top),
            actions = {
                SakuThemeToggle()
                SakuIconButton(
                    icon = SakuIcons.Notifications,
                    contentDescription = "Open notifications",
                    onClick = {},
                )
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.pageMargin)
                .padding(top = spacing.lg, bottom = 72.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.section),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                SakuTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search merchant, pocket, or note...",
                    leadingIcon = SakuIcons.Search,
                    minHeight = 48.dp,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    TxFilter.entries.forEach { option ->
                        SakuChip(
                            text = option.label,
                            variant = SakuChipVariant.Filter,
                            selected = filter == option,
                            onClick = { filter = option },
                        )
                    }
                }
            }

            SakuCard(variant = SakuCardVariant.Action) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    SakuCalendar(
                        monthLabel = month.label,
                        daysInMonth = month.daysInMonth,
                        leadingBlanks = month.leadingBlanks,
                        selected = selectedDays,
                        today = if (sampleToday in month) sampleToday.day else null,
                        intensityOf = { day ->
                            intensity(
                                spend = heat[CalendarDay(month.year, month.month, day)] ?: 0,
                                hottest = hottestDay,
                            )
                        },
                        enabledOf = { day ->
                            CalendarDay(month.year, month.month, day) <= sampleToday
                        },
                        onDayTap = { day ->
                            rangeAnchor = null
                            selection = PeriodSelection.Day(CalendarDay(month.year, month.month, day))
                        },
                        onRangeStart = { day ->
                            val anchored = CalendarDay(month.year, month.month, day)
                            rangeAnchor = anchored
                            selection = PeriodSelection.Day(anchored)
                        },
                        onRangeExtend = { day ->
                            val anchor = rangeAnchor
                            if (anchor != null) {
                                selection = PeriodSelection.Range.of(
                                    anchor,
                                    CalendarDay(month.year, month.month, day),
                                )
                            }
                        },
                        onRangeEnd = { rangeAnchor = null },
                        onPreviousMonth = { month = month.previous() },
                        onNextMonth = { month = month.next() },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SakuMono(
                            text = "${selection.label} · ${formatUsd(outflow)} · $rowCount tx",
                            level = MonoLevel.Small,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                        )
                        SakuChip(
                            text = "Today",
                            onClick = {
                                month = CalendarMonth.of(sampleToday)
                                selection = PeriodSelection.Day(sampleToday)
                            },
                            containerColor = colors.surfaceContainerHigh,
                            contentColor = colors.onSurface,
                        )
                        SakuChip(
                            text = "Stats",
                            onClick = { statsOpen = true },
                            leadingIcon = SakuIcons.ShowChart,
                            containerColor = colors.primaryContainer,
                            contentColor = colors.onPrimaryContainer,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                CashflowCard(
                    label = "${selection.label} inflow",
                    amount = "+${formatUsd(income)}",
                    amountColor = semantic.positive,
                    modifier = Modifier.weight(1f),
                )
                CashflowCard(
                    label = "${selection.label} outflow",
                    amount = "-${formatUsd(outflow)}",
                    amountColor = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }

            if (days.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    SakuChip(
                        text = "Download CSV · $rowCount rows",
                        onClick = {
                            // What is on screen, not the whole month: a filtered export is the one
                            // people regret.
                            val name = csvFileName(selection)
                            val visible = days.flatMap { it.transactions }
                            exportMessage = if (saveExport(name, transactionsToCsv(visible))) {
                                "Saved $name"
                            } else {
                                "Could not save the file on this device"
                            }
                        },
                        leadingIcon = SakuIcons.Description,
                        containerColor = colors.surfaceContainerHigh,
                        contentColor = colors.onSurface,
                    )
                    exportMessage?.let { message ->
                        SakuMono(
                            text = message,
                            level = MonoLevel.Small,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                }
            }

            if (days.isEmpty()) {
                SakuCard(variant = SakuCardVariant.Action) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        SakuTitle(text = "Nothing matches yet", level = TitleLevel.Small)
                        SakuBody(
                            text = when {
                                query.isNotBlank() -> "No transactions match \"$query\"."
                                filter != TxFilter.All -> "No ${filter.label.lowercase()} in ${selection.label}."
                                else -> "Nothing was recorded in ${selection.label}."
                            },
                            level = BodyLevel.Medium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            } else {
                days.forEach { day ->
                    DaySection(day, onOpenRow = { detailRow = it })
                }
            }
        }
    }

    detailRow?.let { row ->
        TransactionDetailSheet(
            row = row,
            onDismiss = { detailRow = null },
            onAddProof = {
                // The picker is a platform seam like the CSV export's: say so instead of pretending.
                toast?.show(
                    SakuToastData(
                        title = "Not wired yet",
                        message = "Attaching a proof needs the document picker.",
                        tone = SakuToastTone.Neutral,
                        duration = SakuToastDuration.Long,
                    ),
                )
            },
            initialProofIndex = initialProofIndex,
        )
    }

    if (statsOpen) {
        SakuSheet(onDismiss = { statsOpen = false }) {
            SakuSpendStats(
                periodLabel = selection.label,
                totalLabel = formatUsd(stats.totalCents),
                summaryLabel = if (stats.dayCount == 0) {
                    "no spending"
                } else {
                    "${stats.dayCount} days \u00B7 ${formatUsd(stats.averagePerDayCents)}/day"
                },
                biggestDayLabel = stats.biggestDay?.let { day ->
                    "biggest \u00B7 ${day.day.label} \u00B7 ${formatUsd(day.spentCents)}"
                }.orEmpty(),
                merchants = merchantRows,
                slices = categorySlices,
                rhythm = stats.byWeekday.map { SakuChartDatum(it.label, it.value) },
            )
        }
    }
}

/** How many ranked merchants fit in a sheet before it becomes a list you scroll past. */
private const val MerchantRows = 5

/** One day's rows: the day and what it took, then the rows themselves. */
@Composable
private fun DaySection(day: DaySpend, onOpenRow: (Transaction) -> Unit) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuLabel(
                text = day.day.label,
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
            )
            SakuMono(
                text = if (day.spentCents > 0) "-${formatUsd(day.spentCents)}" else "",
                level = MonoLevel.Small,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        SakuListCard {
            day.transactions.forEachIndexed { index, row ->
                TransactionRow(
                    row = row,
                    showDivider = index > 0,
                    onClick = { onOpenRow(row) },
                )
            }
        }
    }
}

@Composable
private fun CashflowCard(
    label: String,
    amount: String,
    amountColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    SakuCard(
        modifier = modifier,
        variant = SakuCardVariant.Action,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(SakuTheme.spacing.xs)) {
            SakuLabel(
                text = label,
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
                maxLines = 2,
            )
            SakuTitle(
                text = amount,
                level = TitleLevel.Large,
                numeric = true,
                color = amountColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TransactionRow(
    row: Transaction,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val amountColor = when (row.kind) {
        TransactionKind.Expense -> colors.onSurface
        TransactionKind.Income -> semantic.positive
        TransactionKind.Transfer -> colors.primary
    }
    val iconColor = when (row.kind) {
        TransactionKind.Expense -> colors.onSurfaceVariant
        TransactionKind.Income -> semantic.positive
        TransactionKind.Transfer -> colors.primary
    }

    SakuListRow(
        title = row.merchant,
        subtitle = "${row.pocket} · ${row.time}",
        icon = row.pocket.icon(),
        showDivider = showDivider,
        iconContentColor = iconColor,
        onClick = onClick,
        trailing = {
            SakuMono(
                text = row.amountLabel,
                level = MonoLevel.Medium,
                color = amountColor,
                maxLines = 1,
            )
        },
    )
}

/** Four buckets is as much shape as a 34dp cell can carry. */
private fun intensity(spend: Int, hottest: Int): SakuCalendarIntensity = when {
    spend <= 0 || hottest <= 0 -> SakuCalendarIntensity.None
    spend <= hottest / 3 -> SakuCalendarIntensity.Low
    spend <= hottest * 2 / 3 -> SakuCalendarIntensity.Medium
    else -> SakuCalendarIntensity.High
}

internal fun String.icon(): ImageVector = when (this) {
    "Groceries" -> SakuIcons.ShoppingBag
    "Dining" -> SakuIcons.Restaurant
    "Transport" -> SakuIcons.LocalGasStation
    "Subs" -> SakuIcons.SmartToy
    "Income" -> SakuIcons.SouthWest
    else -> SakuIcons.SwapHoriz
}

private enum class TxFilter(val label: String) {
    All("All"),
    Expense("Expenses"),
    Income("Income"),
    Transfer("Transfers"),
}

/** The visible rows: the calendar's period, narrowed by the chips and the search field. */
private fun List<DaySpend>.filtered(query: String, filter: TxFilter): List<DaySpend> {
    val needle = query.trim()
    val matchesType = { row: Transaction ->
        when (filter) {
            TxFilter.All -> true
            TxFilter.Expense -> row.kind == TransactionKind.Expense
            TxFilter.Income -> row.kind == TransactionKind.Income
            TxFilter.Transfer -> row.kind == TransactionKind.Transfer
        }
    }
    val matchesQuery = { row: Transaction ->
        needle.isEmpty() ||
            row.merchant.contains(needle, ignoreCase = true) ||
            row.pocket.contains(needle, ignoreCase = true) ||
            row.note.contains(needle, ignoreCase = true)
    }
    return mapNotNull { day ->
        val rows = day.transactions.filter { matchesType(it) && matchesQuery(it) }
        if (rows.isEmpty()) null else day.copy(transactions = rows)
    }
}

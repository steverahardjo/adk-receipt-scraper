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
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.LocalSakuCurrency
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuCalendar
import sjrah.saku.designsystem.components.SakuCalendarIntensity
import sjrah.saku.designsystem.components.SakuCalendarMarker
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuChromeScaffold
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuMerchantSpend
import sjrah.saku.designsystem.components.SakuSheet
import sjrah.saku.designsystem.components.SakuSpendStats
import sjrah.saku.designsystem.components.charts.SakuChartSlice
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuSegment
import sjrah.saku.designsystem.components.SakuSegmentedControl
import sjrah.saku.designsystem.components.SakuTextField
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.SakuTopBar
import sjrah.saku.designsystem.components.SakuTopBarActions
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.rememberSakuChrome
import sjrah.saku.saveExport
import sjrah.saku.domain.CalendarDay
import sjrah.saku.domain.CalendarMonth
import sjrah.saku.domain.Commitment
import sjrah.saku.domain.CommitmentLedger
import sjrah.saku.domain.PeriodSelection
import sjrah.saku.domain.csvFileName
import sjrah.saku.domain.transactionsToCsv
import sjrah.saku.domain.formatMoney
import sjrah.saku.domain.expenseStats
import sjrah.saku.domain.sampleCommitments
import sjrah.saku.domain.sampleLedger
import sjrah.saku.domain.sampleToday
import sjrah.saku.localization.*

/** The two halves of the same month: what was recorded, and what is still coming. */
enum class ExpensesSegment {
    Ledger,
    Scheduled,
}

private fun ExpensesSegment.label(strings: ExpensesStrings): String = when (this) {
    ExpensesSegment.Ledger -> strings.segmentLedger
    ExpensesSegment.Scheduled -> strings.segmentScheduled
}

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
 * @param initialSegment which half of the month opens; the shell can also request one while the
 *   screen is alive (a saved bill lands on `Scheduled`, a Home "See all" opens the schedule).
 * @param commitments the schedule the shell owns; settled and rolled here on read.
 * @param onCommitmentsChange writes a settled or cancelled commitment back to the shell.
 * @param onNewCommitment opens the create chooser from the schedule's own `New` chip.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpensesScreen(
    modifier: Modifier = Modifier,
    initialSelection: PeriodSelection = PeriodSelection.Day(sampleToday),
    initialSegment: ExpensesSegment = ExpensesSegment.Ledger,
    requestedSegment: ExpensesSegment? = null,
    onSegmentRequestConsumed: () -> Unit = {},
    commitments: CommitmentLedger = sampleCommitments,
    onCommitmentsChange: (CommitmentLedger) -> Unit = {},
    commitmentToOpen: Commitment? = null,
    onCommitmentOpened: () -> Unit = {},
    onNewCommitment: () -> Unit = {},
    /** Opens the stats sheet on first composition — used by the screenshot harness. */
    openStats: Boolean = false,
    /**
     * Opens this row's detail sheet on first composition — used by the screenshot harness, which
     * needs the sheet up without driving a tap.
     */
    initialDetailId: String? = null,
    /** Which of that row's proofs to open over the sheet; null leaves the sheet alone. */
    initialProofIndex: Int? = null,
    /** Opens this commitment's detail on first composition — used by the screenshot harness. */
    initialCommitmentId: String? = null,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val labels = strings.labels
    val copy = strings.expenses
    val currency = LocalSakuCurrency.current
    val chrome = rememberSakuChrome()
    val scrollState = rememberScrollState()
    SakuChromeScrollDriver(scrollState)

    var month by remember { mutableStateOf(CalendarMonth.of(sampleToday)) }
    var selection by remember { mutableStateOf(initialSelection) }
    var segment by remember { mutableStateOf(initialSegment) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(TxFilter.All) }
    // The day a drag started on; the span grows from it while the finger moves.
    var rangeAnchor by remember { mutableStateOf<CalendarDay?>(null) }
    var exportMessage by remember { mutableStateOf<String?>(null) }
    var statsOpen by remember { mutableStateOf(openStats) }
    // The row whose detail is open. One sheet at a time: a second tap replaces the first.
    val detail = rememberTransactionDetailState(
        initialRow = initialDetailId?.let { id -> sampleLedger.transactions.firstOrNull { it.id == id } },
    )
    // The schedule as it stands today, settled and rolled on read exactly as Home reads it.
    val schedule = remember(commitments) {
        commitments.settledAndExpanded(sampleLedger, today = sampleToday)
    }
    val commitmentDetail = rememberCommitmentDetailState(
        initial = initialCommitmentId?.let { id -> schedule.commitment(id) },
    )
    // A shell request (a saved bill, or Home's "See all") flips the page once and is cleared.
    LaunchedEffect(requestedSegment) {
        if (requestedSegment != null) {
            segment = requestedSegment
            onSegmentRequestConsumed()
        }
    }
    LaunchedEffect(commitmentToOpen) {
        val requested = commitmentToOpen
        if (requested != null) {
            commitmentDetail.open(schedule.commitment(requested.id) ?: requested)
            onCommitmentOpened()
        }
    }

    val period = remember(selection) { sampleLedger.period(selection) }
    val heat = remember(month) { sampleLedger.spentByDay(PeriodSelection.Month(month)) }
    val heatByDay = remember(heat) { heat.entries.associate { (date, cents) -> date.day to cents } }
    val hottestDay = remember(heat) { heat.values.maxOrNull() ?: 0 }
    val intensityByDay = remember(heatByDay, hottestDay, month) {
        (1..month.daysInMonth).associateWith { day ->
            intensity(spend = heatByDay[day] ?: 0, hottest = hottestDay)
        }
    }
    val selectedDays = remember(selection, month) {
        month.days().filter { it in selection }.map { it.day }.toSet()
    }
    val days = remember(period, query, filter) { period.days.filtered(query, filter) }
    val income = period.incomeCents
    val outflow = period.outflowCents
    val rowCount = days.sumOf { it.count }
    val stats = remember(period) { period.expenseStats() }
    // The calendar's schedule layer: open items by day, so a future day is tappable only when there
    // is something to open and a past day can carry both a spend figure and a marker.
    val scheduledByDay = remember(schedule) {
        schedule.commitments.filter { it.isOpen }.groupBy { it.dueDay }
    }
    val markedDays = remember(schedule, month) { schedule.daysWithCommitments(month) }
    val markerByDay = remember(scheduledByDay, month) {
        (1..month.daysInMonth).associateWith { day ->
            val date = CalendarDay(month.year, month.month, day)
            val items = scheduledByDay[date].orEmpty()
            when {
                items.any { it.dueDay < sampleToday } -> SakuCalendarMarker.Overdue
                items.isNotEmpty() -> SakuCalendarMarker.Scheduled
                else -> SakuCalendarMarker.None
            }
        }
    }
    val enabledDays = remember(month, markedDays) {
        (1..month.daysInMonth).filter { day ->
            val date = CalendarDay(month.year, month.month, day)
            date <= sampleToday || date in markedDays
        }.toSet()
    }
    val upcoming = remember(schedule) { schedule.upcoming(sampleToday, days = ScheduleWindowDays) }
    val dueCents = remember(schedule) { schedule.dueCents(sampleToday, days = ScheduleWindowDays) }
    val selectedCommitments = remember(selection, schedule) {
        schedule.commitments.filter { it.isOpen && it.dueDay in selection }
            .sortedWith(compareBy({ it.dueDay }, { it.id }))
    }
    // The rail under each merchant is relative to the leader, so a quiet period still shows a
    // ranking instead of five near-empty bars.
    val merchantRows = remember(stats, currency) {
        val leader = stats.merchants.firstOrNull()?.cents ?: 0
        stats.merchants.take(MerchantRows).map { merchant ->
            SakuMerchantSpend(
                name = merchant.merchant,
                countLabel = "${merchant.count}\u00D7",
                amountLabel = formatMoney(merchant.cents, currency),
                share = if (leader > 0) merchant.cents.toFloat() / leader else 0f,
            )
        }
    }
    val palette = SakuTheme.chartPalette
    val categorySlices = remember(stats, palette, labels) {
        stats.categories.mapIndexed { index, category ->
            SakuChartSlice(
                label = labels.pocket(category.pocket),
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
            detail.close()
            commitmentDetail.close()
        }
    }

    SakuChromeScaffold(
        modifier = modifier.fillMaxSize(),
        header = {
            SakuTopBar(
                title = SakuStrings.current.expenses.title,
                modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = spacing.sm),
                chrome = chrome,
                actions = { SakuTopBarActions() },
            )
        },
    ) { topInset ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.pageMargin)
                .padding(top = topInset + spacing.lg, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.section),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                SakuTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = copy.searchPlaceholder,
                    leadingIcon = SakuIcons.Search,
                    minHeight = 48.dp,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    TxFilter.entries.forEach { option ->
                        SakuChip(
                            text = option.label(copy),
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
                        monthLabel = labels.monthLabel(month),
                        daysInMonth = month.daysInMonth,
                        leadingBlanks = month.leadingBlanks,
                        selected = selectedDays,
                        today = if (sampleToday in month) sampleToday.day else null,
                        intensityOf = { day -> intensityByDay[day] ?: SakuCalendarIntensity.None },
                        markerOf = { day -> markerByDay[day] ?: SakuCalendarMarker.None },
                        // A future day is tappable only when the schedule has something on it; an
                        // empty future is not a place to invite a tap.
                        enabledOf = { day -> day in enabledDays },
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
                            text = copy.periodSummaryTemplate.fill(
                                labels.periodLabel(selection),
                                formatMoney(outflow, currency),
                                rowCount,
                            ),
                            level = MonoLevel.Small,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                        )
                        SakuChip(
                            text = copy.today,
                            onClick = {
                                month = CalendarMonth.of(sampleToday)
                                selection = PeriodSelection.Day(sampleToday)
                            },
                            containerColor = colors.surfaceContainerHigh,
                            contentColor = colors.onSurface,
                        )
                        if (segment == ExpensesSegment.Ledger) {
                            SakuChip(
                                text = copy.stats,
                                onClick = { statsOpen = true },
                                leadingIcon = SakuIcons.ShowChart,
                                containerColor = colors.primaryContainer,
                                contentColor = colors.onPrimaryContainer,
                            )
                        }
                    }

                    SakuSegmentedControl(
                        segments = ExpensesSegment.entries.map { SakuSegment(label = it.label(copy)) },
                        selectedIndex = segment.ordinal,
                        onSelect = { index -> segment = ExpensesSegment.entries[index] },
                    )
                }
            }

            if (segment == ExpensesSegment.Ledger) {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                    CashflowCard(
                        label = copy.inflowTemplate.fill(labels.periodLabel(selection)),
                        amount = "+${formatMoney(income, currency)}",
                        amountColor = semantic.positive,
                        modifier = Modifier.weight(1f),
                    )
                    CashflowCard(
                        label = copy.outflowTemplate.fill(labels.periodLabel(selection)),
                        amount = "-${formatMoney(outflow, currency)}",
                        amountColor = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }

                // A future day is open because the schedule has something on it; show that thing
                // here instead of the "nothing was recorded" card the day would otherwise get.
                if (selectedCommitments.isNotEmpty()) {
                    SelectedSchedule(
                        label = labels.periodLabel(selection),
                        commitments = selectedCommitments,
                        today = sampleToday,
                        onOpen = commitmentDetail::open,
                    )
                }

                if (days.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        SakuChip(
                            text = copy.downloadCsvTemplate.fill(rowCount),
                            onClick = {
                                // What is on screen, not the whole month: a filtered export is the
                                // one people regret.
                                val name = csvFileName(selection)
                                val visible = days.flatMap { it.transactions }
                                exportMessage = if (saveExport(name, transactionsToCsv(visible, currency))) {
                                    copy.exportSavedTemplate.fill(name)
                                } else {
                                    copy.exportFailed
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

                if (days.isEmpty() && selectedCommitments.isEmpty()) {
                    SakuCard(variant = SakuCardVariant.Action) {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                            SakuTitle(text = copy.nothingMatchesTitle, level = TitleLevel.Small)
                            SakuBody(
                                text = when {
                                    query.isNotBlank() -> copy.noQueryMatchesTemplate.fill(query)
                                    filter != TxFilter.All ->
                                        copy.noFilterMatchesTemplate.fill(
                                            filter.label(copy).lowercase(),
                                            labels.periodLabel(selection),
                                        )
                                    else -> copy.nothingRecordedTemplate.fill(labels.periodLabel(selection))
                                },
                                level = BodyLevel.Medium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                } else if (days.isNotEmpty()) {
                    ExpenseList(days = days, onOpenRow = detail::open)
                }
            } else {
                ScheduledBody(
                    upcoming = upcoming,
                    dueCents = dueCents,
                    today = sampleToday,
                    onOpen = commitmentDetail::open,
                    onNew = onNewCommitment,
                )
            }
        }
    }

    TransactionDetailHost(state = detail, initialProofIndex = initialProofIndex)
    CommitmentDetailHost(
        state = commitmentDetail,
        today = sampleToday,
        onSettle = { commitment, status ->
            // Write back to the stored commitment; the schedule derives its settled copy on read.
            val stored = commitments.commitment(commitment.id) ?: commitment
            onCommitmentsChange(commitments.updating(stored.copy(status = status)))
        },
    )

    if (statsOpen) {
        SakuSheet(onDismiss = { statsOpen = false }) {
            SakuSpendStats(
                periodLabel = selection.label,
                totalLabel = formatMoney(stats.totalCents, currency),
                summaryLabel = if (stats.dayCount == 0) {
                    "no spending"
                } else {
                    "${stats.dayCount} days \u00B7 ${formatMoney(stats.averagePerDayCents, currency)}/day"
                },
                biggestDayLabel = stats.biggestDay?.let { day ->
                    "biggest \u00B7 ${day.day.label} \u00B7 ${formatMoney(day.spentCents, currency)}"
                }.orEmpty(),
                merchants = merchantRows,
                slices = categorySlices,
                rhythm = stats.byWeekday,
            )
        }
    }
}

/** How many ranked merchants fit in a sheet before it becomes a list you scroll past. */
private const val MerchantRows = 5

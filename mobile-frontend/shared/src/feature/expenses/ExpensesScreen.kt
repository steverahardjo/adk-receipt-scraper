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
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuCalendar
import sjrah.saku.designsystem.components.SakuCalendarIntensity
import sjrah.saku.designsystem.components.SakuCalendarMarker
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuChromeEdge
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuMerchantSpend
import sjrah.saku.designsystem.components.SakuSheet
import sjrah.saku.designsystem.components.SakuSpendStats
import sjrah.saku.designsystem.components.charts.SakuChartSlice
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuSegment
import sjrah.saku.designsystem.components.SakuSegmentedControl
import sjrah.saku.designsystem.components.SakuTextField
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
import sjrah.saku.domain.Commitment
import sjrah.saku.domain.CommitmentLedger
import sjrah.saku.domain.CommitmentStatus
import sjrah.saku.domain.DaySpend
import sjrah.saku.domain.PeriodSelection
import sjrah.saku.domain.Transaction
import sjrah.saku.domain.TransactionKind
import sjrah.saku.domain.csvFileName
import sjrah.saku.domain.transactionsToCsv
import sjrah.saku.domain.formatUsd
import sjrah.saku.domain.expenseStats
import sjrah.saku.domain.sampleCommitments
import sjrah.saku.domain.sampleLedger
import sjrah.saku.domain.sampleToday

/** The two halves of the same month: what was recorded, and what is still coming. */
enum class ExpensesSegment(val label: String) {
    Ledger("Ledger"),
    Scheduled("Scheduled"),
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
    val palette = SakuTheme.chartPalette
    val categorySlices = remember(stats, palette) {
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
            detail.close()
            commitmentDetail.close()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        SakuTopBar(
            title = "Expenses",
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
                .padding(top = spacing.lg, bottom = 88.dp),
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
                        if (segment == ExpensesSegment.Ledger) {
                            SakuChip(
                                text = "Stats",
                                onClick = { statsOpen = true },
                                leadingIcon = SakuIcons.ShowChart,
                                containerColor = colors.primaryContainer,
                                contentColor = colors.onPrimaryContainer,
                            )
                        }
                    }

                    SakuSegmentedControl(
                        segments = ExpensesSegment.entries.map { SakuSegment(label = it.label) },
                        selectedIndex = segment.ordinal,
                        onSelect = { index -> segment = ExpensesSegment.entries[index] },
                    )
                }
            }

            if (segment == ExpensesSegment.Ledger) {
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

                // A future day is open because the schedule has something on it; show that thing
                // here instead of the "nothing was recorded" card the day would otherwise get.
                if (selectedCommitments.isNotEmpty()) {
                    SelectedSchedule(
                        label = selection.label,
                        commitments = selectedCommitments,
                        today = sampleToday,
                        onOpen = commitmentDetail::open,
                    )
                }

                if (days.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        SakuChip(
                            text = "Download CSV · $rowCount rows",
                            onClick = {
                                // What is on screen, not the whole month: a filtered export is the
                                // one people regret.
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

                if (days.isEmpty() && selectedCommitments.isEmpty()) {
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
                rhythm = stats.byWeekday,
            )
        }
    }
}

/** How many ranked merchants fit in a sheet before it becomes a list you scroll past. */
private const val MerchantRows = 5

/** The schedule window: a month forward is far enough to plan, short enough to stay a list. */
private const val ScheduleWindowDays = 30

/**
 * The schedule half of the page: what is coming in the next thirty days, grouped by how soon.
 *
 * A forward schedule is read in the future tense, so the groups are weeks rather than days — a day
 * heading over one row is three lines of chrome for one line of content. Overdue items sort first
 * and are counted on their own line in coral; a `null` amount prints `Amount TBD` and is excluded
 * from the total by the domain, never rendered as zero.
 */
@Composable
private fun ScheduledBody(
    upcoming: List<Commitment>,
    dueCents: Int,
    today: CalendarDay,
    onOpen: (Commitment) -> Unit,
    onNew: () -> Unit,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing
    val overdueCount = upcoming.count { it.dueDay < today }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.section)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SakuMono(
                    text = "Scheduled · next $ScheduleWindowDays days · ${formatUsd(dueCents)} due",
                    level = MonoLevel.Small,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
                if (overdueCount > 0) {
                    SakuMono(
                        text = "$overdueCount overdue",
                        level = MonoLevel.Caption,
                        color = semantic.negative,
                        maxLines = 1,
                    )
                }
            }
            if (upcoming.isNotEmpty()) {
                SakuChip(
                    text = "New",
                    variant = SakuChipVariant.Action,
                    onClick = onNew,
                    leadingIcon = SakuIcons.Add,
                )
            }
        }

        if (upcoming.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SakuBody(
                    text = "Nothing scheduled in the next $ScheduleWindowDays days.",
                    level = BodyLevel.Medium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                SakuChip(
                    text = "New",
                    variant = SakuChipVariant.Action,
                    onClick = onNew,
                    leadingIcon = SakuIcons.Add,
                )
            }
        } else {
            scheduleGroups(upcoming, today).forEach { group ->
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SakuMono(
                        text = "${group.label} · ${group.items.size}",
                        level = MonoLevel.Caption,
                        color = if (group.urgent) semantic.negative else colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                    SakuListCard {
                        group.items.forEachIndexed { index, commitment ->
                            CommitmentRow(
                                commitment = commitment,
                                today = today,
                                showDivider = index > 0,
                                onClick = { onOpen(commitment) },
                                modifier = Modifier.padding(horizontal = spacing.lg),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A day the calendar opened because the schedule is there: what is on that day, not an empty ledger. */
@Composable
private fun SelectedSchedule(
    label: String,
    commitments: List<Commitment>,
    today: CalendarDay,
    onOpen: (Commitment) -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        SakuMono(
            text = "$label · scheduled",
            level = MonoLevel.Caption,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
        SakuListCard {
            commitments.forEachIndexed { index, commitment ->
                CommitmentRow(
                    commitment = commitment,
                    today = today,
                    showDivider = index > 0,
                    onClick = { onOpen(commitment) },
                    modifier = Modifier.padding(horizontal = spacing.lg),
                )
            }
        }
    }
}

private data class CommitmentGroup(
    val label: String,
    val items: List<Commitment>,
    val urgent: Boolean = false,
)

/** The forward window split into the three weeks a reader plans in, plus what is already late. */
private fun scheduleGroups(
    upcoming: List<Commitment>,
    today: CalendarDay,
): List<CommitmentGroup> {
    val overdue = upcoming.filter { it.dueDay < today }
    val ahead = upcoming.filter { it.dueDay >= today }
    val thisWeek = ahead.filter { today.daysUntil(it.dueDay) in 0..6 }
    val nextWeek = ahead.filter { today.daysUntil(it.dueDay) in 7..13 }
    val later = ahead.filter { today.daysUntil(it.dueDay) >= 14 }
    return listOf(
        CommitmentGroup("OVERDUE", overdue, urgent = true),
        CommitmentGroup("THIS WEEK", thisWeek),
        CommitmentGroup("NEXT WEEK", nextWeek),
        CommitmentGroup("LATER", later),
    ).filter { it.items.isNotEmpty() }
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

/** Four buckets is as much shape as a 34dp cell can carry. */
private fun intensity(spend: Int, hottest: Int): SakuCalendarIntensity = when {
    spend <= 0 || hottest <= 0 -> SakuCalendarIntensity.None
    spend <= hottest / 3 -> SakuCalendarIntensity.Low
    spend <= hottest * 2 / 3 -> SakuCalendarIntensity.Medium
    else -> SakuCalendarIntensity.High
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

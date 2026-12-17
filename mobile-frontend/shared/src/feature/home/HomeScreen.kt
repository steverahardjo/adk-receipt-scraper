package sjrah.saku.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuBrandIcons
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuChromeEdge
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuDeltaBadge
import sjrah.saku.designsystem.components.SakuDisplay
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuProfileButton
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuProgressBar
import sjrah.saku.designsystem.components.SakuStatTile
import sjrah.saku.designsystem.components.SakuStratifiedBar
import sjrah.saku.designsystem.components.SakuStratum
import sjrah.saku.designsystem.components.SakuThemeToggle
import sjrah.saku.designsystem.components.SakuTopBar
import sjrah.saku.designsystem.components.rememberSakuChrome
import sjrah.saku.designsystem.components.sakuChrome
import sjrah.saku.domain.Liquidity
import sjrah.saku.domain.NetWorthRange
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.formatUsd
import sjrah.saku.domain.BudgetPeriod
import sjrah.saku.domain.BudgetSnapshot
import sjrah.saku.domain.CalendarMonth
import sjrah.saku.domain.CommitmentLedger
import sjrah.saku.domain.Goal
import sjrah.saku.domain.sampleBudget
import sjrah.saku.domain.sampleCommitments
import sjrah.saku.domain.sampleToday
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.domain.Commitment
import sjrah.saku.feature.expenses.CommitmentDetailHost
import sjrah.saku.feature.expenses.CommitmentRow
import sjrah.saku.feature.expenses.rememberCommitmentDetailState
import sjrah.saku.feature.funds.FundsFilter
import sjrah.saku.domain.PeriodSelection
import sjrah.saku.domain.sampleLedger
import sjrah.saku.domain.sampleMonth
import sjrah.saku.feature.expenses.ExpenseRows
import sjrah.saku.feature.expenses.TransactionDetailHost
import sjrah.saku.feature.expenses.rememberTransactionDetailState
import sjrah.saku.domain.SampleUser
import sjrah.saku.domain.sampleNetWorth
import sjrah.saku.domain.samplePortfolio
import kotlin.math.roundToInt

/**
 * Home / net worth overview (design: `design/screens/home_net_worth_overview`).
 *
 * Header + hero sit on the darkest surface; everything below rides on an elevated sheet that overlaps
 * it, exactly like the mockup's "bottom 70%" overlay.
 *
 * The hero answers "how much, and where" — the figure, the two lanes it is made of, and the pages of
 * evidence behind it. The sheet below is a stack of widgets, each answering one question with one
 * figure and a way into the page that owns the answer: what this month has cost, what is still coming,
 * what the goals are doing, and what actually happened. A dashboard is skimmed, not read, so no widget
 * may need a second glance to be understood.
 *
 * The Sources & pockets deck used to live here and moved to Funds; "Where it sits" moved with it, since
 * an inventory of eight kinds is a vault reading and not a dashboard one.
 */
@Composable
fun HomeScreen(
    onLogExpense: () -> Unit,
    onAskSakuAi: () -> Unit,
    onSeeAllExpenses: () -> Unit,
    onOpenScheduled: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFunds: (FundsFilter) -> Unit,
    modifier: Modifier = Modifier,
    /** The vault the tiers and shares are drawn from; the shell owns it so Funds and Home agree. */
    portfolio: PortfolioSnapshot = samplePortfolio,
    /** The month's caps, which "This month" reads against — the same snapshot Budgets draws. */
    budget: BudgetSnapshot = sampleBudget(BudgetPeriod.December),
    /** The schedule; settled and rolled here, because the fixture is written as it was entered. */
    commitments: CommitmentLedger = sampleCommitments,
    /** Writes a settled or cancelled commitment back, so the ledger the shell owns stays the truth. */
    onCommitmentsChange: (CommitmentLedger) -> Unit = {},
    /** Hero page to start on, as an index into [HeroPage]; the screenshot harness opens the charts. */
    initialHeroPage: Int = 0,
    /** A commitment the shell asked to open, e.g. from the toast that announced it. */
    commitmentToOpen: Commitment? = null,
    /** Clears the hand-off once the sheet is up, so coming back later does not reopen it. */
    onCommitmentOpened: () -> Unit = {},
    /** Opens the create chooser — the same one the dock's disc opens. */
    onCreateCommitment: () -> Unit = {},
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing
    val motion = SakuTheme.motion
    val chrome = rememberSakuChrome()
    val scrollState = rememberScrollState()
    SakuChromeScrollDriver(scrollState)
    var heroPage by remember {
        mutableStateOf(HeroPage.entries[initialHeroPage.coerceIn(0, HeroPage.entries.lastIndex)])
    }
    // The point under the finger, or null while the chart is only being read.
    var scrubIndex by remember { mutableStateOf<Int?>(null) }
    // The row whose detail is open; the strip below the fold opens the same sheet Expenses does.
    val detail = rememberTransactionDetailState()
    // The commitment whose sheet is open — the same host Expenses will use for its schedule.
    val commitmentDetail = rememberCommitmentDetailState()
    // A commitment handed over by the shell — the "View" on the toast that announced it. Opening it
    // here and reporting it back keeps the row one source of truth: the ledger the shell owns.
    LaunchedEffect(commitmentToOpen) {
        if (commitmentToOpen != null) {
            commitmentDetail.open(commitmentToOpen)
            onCommitmentOpened()
        }
    }
    // What actually happened, newest first: three rows is a strip, not a ledger read.
    val recentRows = remember { sampleLedger.inPeriod(PeriodSelection.Month(sampleMonth)).take(RecentCount) }
    // The schedule as it stands today. Settled first, then rolled forward: a subscription the ledger
    // already paid reads as paid, and an unpaid repeating one moves to the occurrence that is next due
    // rather than sitting in a month that has gone.
    val schedule = remember(commitments) {
        commitments.settledAndExpanded(sampleLedger, today = sampleToday)
    }
    val strata = remember(portfolio, colors, semantic) {
        Liquidity.entries.map { liquidity ->
            SakuStratum(
                label = liquidity.label,
                amountLabel = formatUsd(portfolio.total(liquidity), compact = true),
                fraction = portfolio.share(liquidity),
                color = when (liquidity) {
                    Liquidity.Liquid -> colors.primaryContainer
                    Liquidity.Illiquid -> semantic.positive
                },
            )
        }
    }
    val currentHeroPage by rememberUpdatedState(heroPage)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surfaceContainerLowest),
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize(),
    ) {
        // Floating header rides the shell's chrome state: it slides away as the page scrolls down
        // and comes back on the way up, rather than covering the pockets it is summarising.
        SakuTopBar(
            title = "Home",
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
                .verticalScroll(scrollState),
        ) {
            Column(
                modifier = Modifier.padding(
                    start = spacing.pageMargin,
                    end = spacing.pageMargin,
                    bottom = spacing.lg,
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.lg),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        SakuLabel(
                            text = "Total net worth",
                            level = LabelLevel.Medium,
                            color = colors.onSurfaceVariant,
                        )
                        SakuDisplay(text = "$42,850.00")
                    }
                    SakuDeltaBadge(text = "+3.4% 30d")
                    // The face belongs with the person, not with the system: settings stays one tap
                    // from the top of the app without sitting in a bar every tab shares.
                    SakuProfileButton(
                        initials = SampleUser.initials,
                        onClick = onOpenSettings,
                    )
                }

                Column(
                    modifier = Modifier.padding(top = spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.outlineVariant),
                    )

                    // The hero figure is a sum; this says what it is made of, and each band is a way
                    // into the lane that holds it.
                    SakuStratifiedBar(
                        strata = strata,
                        onSelectStratum = { index ->
                            onOpenFunds(FundsFilter(Liquidity.entries[index]))
                        },
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            // Swipe the hero the way the pocket deck swipes: stats, this week, since
                            // start. The chart's own scrub layer eats drags inside its plot, so the
                            // page dots below stay the honest way out of it.
                            .pointerInput(HeroPage.entries.size) {
                                var travelled = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { travelled = 0f },
                                    onHorizontalDrag = { _, delta -> travelled += delta },
                                    onDragEnd = {
                                        val threshold = 48.dp.toPx()
                                        val pageCount = HeroPage.entries.size
                                        val current = currentHeroPage.ordinal
                                        when {
                                            travelled <= -threshold ->
                                                heroPage = HeroPage.entries[(current + 1) % pageCount]

                                            travelled >= threshold ->
                                                heroPage = HeroPage.entries[(current - 1 + pageCount) % pageCount]
                                        }
                                    },
                                )
                            },
                    ) {
                        AnimatedContent(
                            targetState = heroPage,
                            transitionSpec = { heroPageTransition(motion) },
                            label = "HeroPage",
                            modifier = Modifier.fillMaxWidth(),
                        ) { page ->
                            when (page) {
                                HeroPage.Stats -> HeroStats(
                                    portfolio = portfolio,
                                    onOpenFunds = onOpenFunds,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                else -> NetWorthTrendPage(
                                    trend = sampleNetWorth,
                                    range = page.range ?: NetWorthRange.Week,
                                    scrubIndex = scrubIndex,
                                    onScrub = { scrubIndex = it },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    HeroPageDots(
                        pages = HeroPage.entries,
                        selectedIndex = heroPage.ordinal,
                        onSelect = { index ->
                            scrubIndex = null
                            heroPage = HeroPage.entries[index]
                        },
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                    SakuButton(
                        text = "Log expense",
                        onClick = onLogExpense,
                        icon = SakuIcons.Add,
                        modifier = Modifier.weight(1f),
                    )
                    SakuButton(
                        text = "Ask Saku AI",
                        onClick = onAskSakuAi,
                        variant = SakuButtonVariant.Tonal,
                        icon = SakuBrandIcons.Gemini,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Elevated sheet: rounded top, overlapping the header backdrop by 12dp.
            Column(
                modifier = Modifier
                    .offset(y = (-12).dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(colors.surface)
                    .padding(
                        start = spacing.pageMargin,
                        end = spacing.pageMargin,
                        top = spacing.md,
                        // Clears the dock and the disc standing above it.
                        bottom = 88.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(spacing.section),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(SakuShapes.pill)
                        .background(colors.outlineVariant),
                )

                ThisMonthWidget(
                    budget = budget,
                    schedule = schedule,
                    onOpen = onOpenBudgets,
                )

                ComingUpWidget(
                    schedule = schedule,
                    onOpen = onOpenScheduled,
                    onOpenCommitment = { commitmentDetail.open(it) },
                    onCreateCommitment = onCreateCommitment,
                )

                GoalsWidget(
                    portfolio = portfolio,
                    onOpen = { onOpenFunds(FundsFilter(Liquidity.Illiquid)) },
                )

                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    SakuSectionHeader(title = "Recent expenses") {
                        SakuLabel(
                            text = "Budgets",
                            level = LabelLevel.Medium,
                            color = colors.primary,
                            modifier = Modifier
                                .clip(SakuShapes.pill)
                                .clickable(onClick = onOpenBudgets)
                                .padding(horizontal = spacing.sm, vertical = spacing.xs),
                        )
                        SakuLabel(
                            text = "See all",
                            level = LabelLevel.Medium,
                            color = colors.primary,
                            modifier = Modifier
                                .clip(SakuShapes.pill)
                                .clickable(onClick = onSeeAllExpenses)
                                .padding(horizontal = spacing.sm, vertical = spacing.xs),
                        )
                    }

                    // The ledger's own rows, not a hardcoded copy of them: the same component
                    // Expenses draws, so the amounts, icons and tap-through cannot drift apart.
                    ExpenseRows(
                        transactions = recentRows,
                        onOpenRow = { detail.open(it) },
                    )
                }
            }
        }
    }

    }

    // Outside the page's scroll column and inside the shell's Box: a sheet is an overlay, not a
    // section of the page it was opened from.
    TransactionDetailHost(state = detail)
    CommitmentDetailHost(
        state = commitmentDetail,
        today = sampleToday,
        onSettle = { commitment, status ->
            // The row the sheet was opened from is a *settled* copy of a stored commitment; the write
            // goes to the stored one, matched by id, and the schedule re-derives from it.
            val stored = commitments.commitment(commitment.id) ?: commitment
            onCommitmentsChange(commitments.updating(stored.copy(status = status)))
        },
    )
}

/** How many charges the recent strip shows before "See all" is the honest way on. */
private const val RecentCount = 3

@Composable
private fun HeroStats(
    portfolio: PortfolioSnapshot,
    onOpenFunds: (FundsFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = SakuTheme.spacing
    val semantic = SakuTheme.semantic
    val weekChange = sampleNetWorth.changeCents(NetWorthRange.Week)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        // Three tiers, one row: liquid, illiquid, and what the week did. The goals tile moved to the
        // sheet's own Goals widget, which has room to draw each goal's rail rather than one figure.
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
            SakuStatTile(
                label = "Liquid",
                value = formatUsd(portfolio.liquidCents, compact = true),
                caption = "${portfolio.count(Liquidity.Liquid)} accounts",
                modifier = Modifier.weight(1f),
                onClick = { onOpenFunds(FundsFilter(Liquidity.Liquid)) },
            )
            SakuStatTile(
                label = "Illiquid",
                value = formatUsd(portfolio.illiquidCents, compact = true),
                caption = "${portfolio.count(Liquidity.Illiquid)} holdings",
                modifier = Modifier.weight(1f),
                onClick = { onOpenFunds(FundsFilter(Liquidity.Illiquid)) },
            )
            SakuStatTile(
                label = "7d change",
                value = sampleNetWorth.changeLabel(NetWorthRange.Week),
                caption = "this week",
                valueColor = if (weekChange >= 0) semantic.positive else semantic.negative,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * One dashboard widget: the question it answers, its single figure, and the way into the page that
 * owns the answer.
 *
 * The header is the tap target, not the whole card: the body holds rails and rows that are readings in
 * their own right, and a card that opened a page every time somebody tried to read it would be a trap.
 *
 * A widget that has nothing to say is not drawn at all — an empty card is a promise of content that is
 * not there, and Home's job is the figure at the top, not a checklist of sections.
 */
@Composable
private fun HomeWidget(
    title: String,
    figure: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    figureColor: Color = Color.Unspecified,
    /** A verb that belongs to the widget rather than to the page it opens. */
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    SakuCard(
        modifier = modifier.fillMaxWidth(),
        variant = SakuCardVariant.Action,
        contentPadding = PaddingValues(spacing.md),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SakuShapes.sm)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuLabel(
                text = title,
                level = LabelLevel.Large,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            action?.invoke()
            SakuMono(
                text = figure,
                level = MonoLevel.Small,
                color = figureColor,
                maxLines = 1,
            )
            Icon(
                imageVector = SakuIcons.ChevronRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
        content()
    }
}

/**
 * What the month has cost against its cap, and what is still owed in it.
 *
 * Spent and committed are printed apart because they are different questions — the rail draws what has
 * happened, the sentence says what has not yet — and Budgets owns both figures' detail.
 */
@Composable
private fun ThisMonthWidget(
    budget: BudgetSnapshot,
    schedule: CommitmentLedger,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing
    val remaining = budget.capCents - budget.spentCents
    val owed = schedule.owedIn(sampleMonth)
    val progress = if (budget.capCents <= 0) 0f else budget.spentCents.toFloat() / budget.capCents

    HomeWidget(
        title = "This month",
        figure = "${formatUsd(budget.spentCents, compact = true)} of " +
            formatUsd(budget.capCents, compact = true),
        onClick = onOpen,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(top = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            SakuProgressBar(
                progress = progress.coerceIn(0f, 1f),
                color = if (remaining < 0) semantic.negative else colors.primary,
                trackColor = colors.surfaceContainerHighest,
                height = 6.dp,
            )
            SakuMono(
                text = buildString {
                    append(
                        if (remaining < 0) {
                            "${formatUsd(-remaining, compact = true)} over"
                        } else {
                            "${formatUsd(remaining, compact = true)} left"
                        },
                    )
                    append(" \u00B7 ")
                    append(
                        when (owed.size) {
                            0 -> "nothing due"
                            1 -> "1 still due"
                            else -> "${owed.size} still due"
                        },
                    )
                },
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/**
 * The next few things with a date, overdue first, and what they add up to.
 *
 * A window of seven days rather than thirty: what Home promises is "this week", and a month-long list
 * on a dashboard is a page that has lost its opinion. `See all` on Expenses is the way to the schedule.
 */
@Composable
private fun ComingUpWidget(
    schedule: CommitmentLedger,
    onOpen: () -> Unit,
    onOpenCommitment: (Commitment) -> Unit,
    onCreateCommitment: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val upcoming = schedule.upcoming(sampleToday, days = ComingUpDays).take(ComingUpCount)

    HomeWidget(
        title = "Coming up",
        // An empty week is not a zero: nothing is due because nothing is scheduled, and the widget
        // says which of the two it is.
        figure = if (upcoming.isEmpty()) {
            "Nothing due"
        } else {
            "${formatUsd(schedule.dueCents(sampleToday, days = ComingUpDays))} due"
        },
        onClick = onOpen,
        modifier = modifier,
        action = {
            // The schedule is the page this action most obviously belongs to, and the page has no
            // way to add to it — so the way in lives here, where the empty week is felt.
            SakuChip(
                text = "Plan",
                variant = SakuChipVariant.Action,
                onClick = onCreateCommitment,
            )
        },
    ) {
        if (upcoming.isEmpty()) {
            SakuBody(
                text = "Nothing scheduled. Add a bill or a booking.",
                level = BodyLevel.Medium,
                color = colors.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = spacing.xs)
                    .clip(SakuShapes.sm)
                    .clickable(role = Role.Button, onClick = onCreateCommitment)
                    .padding(vertical = spacing.xs),
            )
        } else {
            Column(modifier = Modifier.padding(top = spacing.xs)) {
                upcoming.forEachIndexed { index, commitment ->
                    CommitmentRow(
                        commitment = commitment,
                        today = sampleToday,
                        showDivider = index > 0,
                        onClick = { onOpenCommitment(commitment) },
                    )
                }
            }
        }
    }
}

/**
 * How far each goal has got, one rail apiece, with the pair and the month it is heading for.
 *
 * The pace verdict is printed because it is the goal's own answer to "is this going to happen" — the
 * card in Funds prints the same words, so the two screens cannot disagree.
 */
@Composable
private fun GoalsWidget(
    portfolio: PortfolioSnapshot,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (portfolio.goals.isEmpty()) return

    HomeWidget(
        title = "Goals",
        figure = "${(portfolio.goalsProgress * 100).roundToInt()}% funded",
        onClick = onOpen,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(top = SakuTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(SakuTheme.spacing.md),
        ) {
            portfolio.goals.forEach { goal -> GoalRail(goal = goal, onClick = onOpen) }
        }
    }
}

/** One goal's rail: what it is for, how much of it is funded, and when it is meant to land. */
@Composable
private fun GoalRail(goal: Goal, onClick: () -> Unit) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SakuShapes.sm)
            .clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuBody(
                text = goal.title,
                level = BodyLevel.Medium,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            SakuMono(
                text = "${(goal.progress * 100).roundToInt()}%",
                level = MonoLevel.Caption,
                color = if (goal.progress >= 1f) semantic.positive else colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        SakuProgressBar(
            progress = goal.progress,
            color = semantic.positive,
            trackColor = colors.surfaceContainerHighest,
            height = 4.dp,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuMono(
                text = goal.fundingLabel,
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            SakuMono(
                text = "${goal.dueLabel} \u00B7 ${goal.paceLabel(sampleMonth)}",
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** What "coming up" means on Home: this week, not the whole schedule. */
private const val ComingUpDays = 7

/** Three rows is a glance; the fourth is a list nobody finishes on a dashboard. */
private const val ComingUpCount = 3



package sjrah.saku.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuBrandIcons
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuDeltaBadge
import sjrah.saku.designsystem.components.SakuDisplay
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuProfileButton
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuStatTile
import sjrah.saku.designsystem.components.SakuChromeScaffold
import sjrah.saku.designsystem.components.SakuTopBar
import sjrah.saku.designsystem.components.SakuTopBarActions
import sjrah.saku.designsystem.components.rememberSakuChrome
import sjrah.saku.domain.Liquidity
import sjrah.saku.domain.NetWorthRange
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.designsystem.LocalSakuCurrency
import sjrah.saku.domain.formatMoney
import sjrah.saku.domain.BudgetPeriod
import sjrah.saku.domain.BudgetSnapshot
import sjrah.saku.domain.CommitmentLedger
import sjrah.saku.domain.sampleBudget
import sjrah.saku.domain.sampleCommitments
import sjrah.saku.domain.sampleToday
import sjrah.saku.domain.Commitment
import sjrah.saku.feature.expenses.CommitmentDetailHost
import sjrah.saku.feature.expenses.rememberCommitmentDetailState
import sjrah.saku.feature.funds.FundsFilter
import sjrah.saku.feature.funds.LiquidityStrata
import sjrah.saku.domain.PeriodSelection
import sjrah.saku.domain.sampleLedger
import sjrah.saku.domain.sampleMonth
import sjrah.saku.feature.expenses.ExpenseRows
import sjrah.saku.feature.expenses.TransactionDetailHost
import sjrah.saku.feature.expenses.rememberTransactionDetailState
import sjrah.saku.domain.SakuUser
import sjrah.saku.domain.SampleUser
import sjrah.saku.domain.sampleNetWorth
import sjrah.saku.domain.samplePortfolio
import sjrah.saku.localization.*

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
    /** The signed-in profile; the shell owns it so onboarding's name lands on the avatar. */
    user: SakuUser = SampleUser,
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
    val strings = SakuStrings.current
    val currency = LocalSakuCurrency.current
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
    // The week's move drives both the badge and the stat tile; read it once so they cannot disagree.
    val weekChange = sampleNetWorth.changeCents(NetWorthRange.Week)
    val currentHeroPage by rememberUpdatedState(heroPage)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surfaceContainerLowest),
    ) {
        SakuChromeScaffold(
            modifier = Modifier.fillMaxSize(),
            header = {
                // The header sits over the page: content scrolls under it and its pill fades out.
                SakuTopBar(
                    title = SakuStrings.current.home.title,
                    modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = spacing.sm),
                    chrome = chrome,
                    actions = { SakuTopBarActions() },
                )
            },
        ) { topInset ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
            ) {
                Column(
                    modifier = Modifier.padding(
                        start = spacing.pageMargin,
                        end = spacing.pageMargin,
                        top = topInset,
                        bottom = spacing.lg,
                    ),
                verticalArrangement = Arrangement.spacedBy(spacing.lg),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        SakuLabel(
                            text = strings.home.totalNetWorth,
                            level = LabelLevel.Medium,
                            color = colors.onSurfaceVariant,
                        )
                        SakuDisplay(text = formatMoney(portfolio.netWorthCents, currency))
                        // The week's move gets its own line: sharing the row with the profile
                        // button left the badge cramped against it.
                        SakuDeltaBadge(
                            text = strings.labels.netWorthPercentLabel(sampleNetWorth, NetWorthRange.Week),
                            positive = weekChange >= 0,
                            modifier = Modifier.padding(top = spacing.xs),
                        )
                    }
                    // The face belongs with the person, not with the system: settings stays one tap
                    // from the top of the app without sitting in a bar every tab shares.
                    SakuProfileButton(
                        initials = user.initials,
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
                    LiquidityStrata(
                        portfolio = portfolio,
                        onSelectStratum = { liquidity -> onOpenFunds(FundsFilter(liquidity)) },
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
                                    weekChange = weekChange,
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
                        text = SakuStrings.current.home.logExpense,
                        onClick = onLogExpense,
                        icon = SakuIcons.Add,
                        modifier = Modifier.weight(1f),
                    )
                    SakuButton(
                        text = SakuStrings.current.home.askSakuAi,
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
                    SakuSectionHeader(title = strings.home.recentExpenses) {
                        SakuLabel(
                            text = strings.home.budgets,
                            level = LabelLevel.Medium,
                            color = colors.primary,
                            modifier = Modifier
                                .clip(SakuShapes.pill)
                                .clickable(onClick = onOpenBudgets)
                                .padding(horizontal = spacing.sm, vertical = spacing.xs),
                        )
                        SakuLabel(
                            text = strings.home.seeAll,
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
    weekChange: Int,
    onOpenFunds: (FundsFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = SakuTheme.spacing
    val semantic = SakuTheme.semantic
    val strings = SakuStrings.current
    val labels = strings.labels
    val home = strings.home
    val currency = LocalSakuCurrency.current

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        // Three tiers, one row: liquid, illiquid, and what the week did. The goals tile moved to the
        // sheet's own Goals widget, which has room to draw each goal's rail rather than one figure.
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
            SakuStatTile(
                label = labels.liquidity(Liquidity.Liquid),
                value = formatMoney(portfolio.liquidCents, currency, compact = true),
                caption = (if (portfolio.count(Liquidity.Liquid) == 1) home.accountCountOne else home.accountCountMany)
                    .fill(portfolio.count(Liquidity.Liquid)),
                modifier = Modifier.weight(1f),
                onClick = { onOpenFunds(FundsFilter(Liquidity.Liquid)) },
            )
            SakuStatTile(
                label = labels.liquidity(Liquidity.Illiquid),
                value = formatMoney(portfolio.illiquidCents, currency, compact = true),
                caption = (if (portfolio.count(Liquidity.Illiquid) == 1) home.holdingCountOne else home.holdingCountMany)
                    .fill(portfolio.count(Liquidity.Illiquid)),
                modifier = Modifier.weight(1f),
                onClick = { onOpenFunds(FundsFilter(Liquidity.Illiquid)) },
            )
            SakuStatTile(
                label = home.sevenDayChange,
                value = sampleNetWorth.changeLabel(NetWorthRange.Week, currency),
                caption = home.thisWeek,
                valueColor = if (weekChange >= 0) semantic.positive else semantic.negative,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

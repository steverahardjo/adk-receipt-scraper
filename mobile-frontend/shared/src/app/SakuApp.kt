package sjrah.saku.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.LocalSakuAppearance
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.SakuThemeMode
import sjrah.saku.designsystem.components.LocalSakuChrome
import sjrah.saku.designsystem.components.SakuDock
import sjrah.saku.designsystem.components.SakuDockItem
import sjrah.saku.designsystem.components.SakuToastData
import sjrah.saku.designsystem.components.SakuToastDuration
import sjrah.saku.designsystem.components.SakuToastHost
import sjrah.saku.designsystem.components.SakuToastProvider
import sjrah.saku.designsystem.components.SakuToastState
import sjrah.saku.designsystem.components.SakuToastTone
import sjrah.saku.designsystem.components.rememberSakuToastState
import sjrah.saku.designsystem.components.rememberSakuChromeState
import sjrah.saku.feature.addrecord.AddRecordScreen
import sjrah.saku.feature.commitment.AddCommitmentScreen
import sjrah.saku.feature.aiplanner.AiPlannerScreen
import sjrah.saku.feature.budgets.BudgetsScreen
import sjrah.saku.feature.create.CreateSheet
import sjrah.saku.feature.create.CreateSheetState
import sjrah.saku.feature.create.rememberCreateSheetState
import sjrah.saku.feature.expenses.ExpensesScreen
import sjrah.saku.feature.expenses.ExpensesSegment
import sjrah.saku.feature.funds.FundsScreen
import sjrah.saku.feature.home.HomeScreen
import sjrah.saku.domain.CalendarDay
import sjrah.saku.feature.funds.AddAssetScreen
import sjrah.saku.feature.funds.AddGoalScreen
import sjrah.saku.feature.funds.FundsFilter
import sjrah.saku.domain.Liquidity
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.formatUsd
import sjrah.saku.domain.Commitment
import sjrah.saku.domain.CommitmentKind
import sjrah.saku.domain.CommitmentLedger
import sjrah.saku.domain.sampleCommitments
import sjrah.saku.domain.samplePortfolio
import sjrah.saku.domain.plus
import sjrah.saku.feature.funds.AddAssetMode
import sjrah.saku.domain.PeriodSelection
import sjrah.saku.domain.SakuPreferences
import sjrah.saku.domain.newInbox
import sjrah.saku.domain.sampleToday
import sjrah.saku.feature.onboarding.OnboardingScreen
import sjrah.saku.feature.settings.DaemonAppsScreen
import sjrah.saku.feature.settings.SettingsScreen
import sjrah.saku.feature.splash.SplashScreen
import sjrah.saku.feature.welcome.WelcomeScreen
import sjrah.saku.navigation.SakuNavigator
import sjrah.saku.navigation.SakuRoute
import sjrah.saku.navigation.SakuTab
import sjrah.saku.navigation.rememberSakuNavigator
import sjrah.saku.designsystem.rememberSakuAppearanceState

/**
 * The app shell: a phone-width column on desktop, the current destination, and the floating tab bar.
 *
 * Width is capped at 420dp so the mobile layout stays honest in a desktop window; on a phone the cap
 * never applies.
 */
@Composable
fun SakuApp(
    modifier: Modifier = Modifier,
    appearance: SakuThemeMode = SakuThemeMode.System,
    openFundsDetail: Boolean = false,
    homeHeroPage: Int = 0,
    openExpensesRange: Boolean = false,
    openExpensesStats: Boolean = false,
    openExpensesDetailId: String? = null,
    openExpensesProof: Boolean = false,
    openFundsIlliquid: Boolean = false,
) {
    val appearanceState = rememberSakuAppearanceState(appearance)

    SakuTheme(darkTheme = appearanceState.isDark) {
        CompositionLocalProvider(LocalSakuAppearance provides appearanceState) {
            SakuAppContent(
                modifier,
                openFundsDetail = openFundsDetail,
                homeHeroPage = homeHeroPage,
                openExpensesRange = openExpensesRange,
                openExpensesStats = openExpensesStats,
                openExpensesDetailId = openExpensesDetailId,
                openExpensesProof = openExpensesProof,
                openFundsIlliquid = openFundsIlliquid,
            )
        }
    }
}

/** Shell layout, rendered inside the resolved [SakuTheme]. */
@Composable
private fun SakuAppContent(
    modifier: Modifier = Modifier,
    openFundsDetail: Boolean = false,
    homeHeroPage: Int = 0,
    openExpensesRange: Boolean = false,
    openExpensesStats: Boolean = false,
    openExpensesDetailId: String? = null,
    openExpensesProof: Boolean = false,
    openFundsIlliquid: Boolean = false,
) {
    val navigator = rememberSakuNavigator()
    val toastState = rememberSakuToastState()
    // Clear of the dock *and* the disc standing 14dp proud of its top edge.
    val toastInset = if (navigator.current is SakuRoute.Tab) 96.dp else SakuTheme.spacing.xl

    SakuToastProvider(toastState) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(SakuTheme.colors.background),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxSize()
                    .safeDrawingPadding(),
            ) {
                SakuDestination(
                    navigator,
                    toastState,
                    openFundsDetail = openFundsDetail,
                    homeHeroPage = homeHeroPage,
                    openExpensesRange = openExpensesRange,
                    openExpensesStats = openExpensesStats,
                    openExpensesDetailId = openExpensesDetailId,
                    openExpensesProof = openExpensesProof,
                    openFundsIlliquid = openFundsIlliquid,
                )

                SakuToastHost(
                    state = toastState,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    bottomPadding = toastInset,
                )
            }
        }
    }
}

@Composable
private fun SakuDestination(
    navigator: SakuNavigator,
    toastState: SakuToastState,
    openFundsDetail: Boolean = false,
    homeHeroPage: Int = 0,
    openExpensesRange: Boolean = false,
    openExpensesStats: Boolean = false,
    openExpensesDetailId: String? = null,
    openExpensesProof: Boolean = false,
    openFundsIlliquid: Boolean = false,
    addAssetMode: AddAssetMode = AddAssetMode.Form,
    addAssetPayload: String? = null,
    openCreateSheet: Boolean = false,
    openExpensesScheduled: Boolean = false,
    openExpensesCommitmentId: String? = null,
) {
    val motion = SakuTheme.motion
    // Settings state lives in the shell so switches and the AI key survive navigating away.
    val preferences = remember { SakuPreferences(inbox = newInbox().copy(storedCount = 3)) }
    // The vault too: a holding added on the add-holding route has to be in Funds and on Home the
    // moment the route closes, and the only honest way to get that is one copy in one place.
    var portfolio by remember { mutableStateOf(samplePortfolio) }
    // The schedule the shell owns: a bill marked paid on Home must stay paid when Funds is visited in
    // between, so the ledger lives here rather than in the screen that happens to draw it.
    var commitments by remember { mutableStateOf(sampleCommitments) }
    // Which lane Funds should open on. Hoisted because the add flow knows where the new holding went
    // and Funds is remounted by the route change, so it cannot remember the lane itself.
    var fundsLane by remember {
        mutableStateOf(if (openFundsIlliquid) Liquidity.Illiquid else Liquidity.Liquid)
    }
    // The commitment the last toast asked to see. Home owns the sheet, so the shell hands it the row
    // and Home clears it once the sheet is open — the same hand-off as `fundsLane` above.
    var commitmentToOpen by remember { mutableStateOf<Commitment?>(null) }
    // Which half of Expenses the shell wants opened next — a saved bill lands on Scheduled, and
    // Home's "See all" opens the same half. Cleared by Expenses once it has read it.
    var expensesSegmentRequest by remember { mutableStateOf<ExpensesSegment?>(null) }
    // The chooser behind the dock's disc: what the one create action offers before a form exists.
    val createSheet = rememberCreateSheetState(openCreateSheet)
    val enter = tween<Float>(motion.surfaceEnterDurationMillis, easing = motion.surfaceEnterEasing)
    val exit = tween<Float>(motion.surfaceExitDurationMillis, easing = motion.surfaceExitEasing)

    AnimatedContent(
        targetState = navigator.current,
        transitionSpec = {
            (fadeIn(enter) + scaleIn(initialScale = 0.98f, animationSpec = enter)) togetherWith fadeOut(exit)
        },
        label = "SakuRoute",
    ) { route ->
        when (route) {
            SakuRoute.Splash -> SplashScreen(
                onFinished = { navigator.resetTo(SakuRoute.Welcome) },
            )

            SakuRoute.Welcome -> WelcomeScreen(
                onSignIn = { navigator.navigateTo(SakuRoute.Onboarding) },
                onReplayIntro = { navigator.resetTo(SakuRoute.Splash) },
            )

            SakuRoute.Onboarding -> OnboardingScreen(
                onBack = { navigator.back() },
                onFinish = { agentic ->
                    navigator.resetTo(
                        SakuRoute.Tab(if (agentic) SakuTab.AiPlanner else SakuTab.Home),
                    )
                },
            )

            is SakuRoute.Tab -> TabbedDestination(
                tab = route.tab,
                onSelectTab = navigator::selectTab,
                navigator = navigator,
                onAdd = { createSheet.show() },
                createSheet = createSheet,
                portfolio = portfolio,
                commitments = commitments,
                onCommitmentsChange = { commitments = it },
                fundsLane = fundsLane,
                onFundsLaneChange = { fundsLane = it },
                openFundsDetail = openFundsDetail,
                homeHeroPage = homeHeroPage,
                openExpensesRange = openExpensesRange,
                openExpensesStats = openExpensesStats,
                openExpensesDetailId = openExpensesDetailId,
                openExpensesProof = openExpensesProof,
                commitmentToOpen = commitmentToOpen,
                onCommitmentOpened = { commitmentToOpen = null },
                onOpenBudgets = { navigator.navigateTo(SakuRoute.Budgets) },
                expensesSegmentRequest = expensesSegmentRequest,
                onExpensesSegmentConsumed = { expensesSegmentRequest = null },
                openExpensesScheduled = openExpensesScheduled,
                openExpensesCommitmentId = openExpensesCommitmentId,
                onOpenExpensesScheduled = {
                    expensesSegmentRequest = ExpensesSegment.Scheduled
                    navigator.selectTab(SakuTab.Expenses)
                },
            )

            SakuRoute.AddRecord -> AddRecordScreen(
                onBack = { navigator.back() },
                onSave = {
                    navigator.back()
                    navigator.selectTab(SakuTab.Home)
                    toastState.show(
                        SakuToastData(
                            title = "Saved",
                            message = "Expense added to Dining.",
                            tone = SakuToastTone.Success,
                            duration = SakuToastDuration.Long,
                            actionLabel = "View",
                            onAction = { navigator.selectTab(SakuTab.Expenses) },
                        ),
                    )
                },
            )

            SakuRoute.Budgets -> BudgetsScreen(
                onBack = { navigator.back() },
                commitments = commitments,
            )

            is SakuRoute.AddCommitment -> AddCommitmentScreen(
                kind = route.kind,
                ledger = commitments,
                onBack = { navigator.back() },
                onSave = { commitment ->
                    commitments = commitments + commitment
                    navigator.back()
                    // Saving a dated thing is a statement about the schedule, so the page that owns
                    // the schedule opens on the half that now holds it.
                    navigator.selectTab(SakuTab.Expenses)
                    expensesSegmentRequest = ExpensesSegment.Scheduled
                    toastState.show(
                        SakuToastData(
                            title = if (commitment.kind == CommitmentKind.Booking) {
                                "Booking added"
                            } else {
                                "Bill added"
                            },
                            // The target, not the verb: what was just written down and when it lands.
                            message = "${commitment.title} \u00B7 ${commitment.dueDay.day} " +
                                "${commitment.dueDay.monthLabel} ${commitment.dueDay.year}",
                            tone = SakuToastTone.Success,
                            duration = SakuToastDuration.Long,
                            actionLabel = "View",
                            onAction = {
                                commitmentToOpen = commitment
                                expensesSegmentRequest = ExpensesSegment.Scheduled
                                navigator.selectTab(SakuTab.Expenses)
                            },
                        ),
                    )
                },
            )

            is SakuRoute.AddAsset -> AddAssetScreen(
                liquidity = route.liquidity,
                portfolio = portfolio,
                initialMode = addAssetMode,
                initialPayload = addAssetPayload,
                onBack = { navigator.back() },
                onSave = { asset ->
                    portfolio = portfolio + asset
                    fundsLane = asset.kind.liquidity
                    navigator.selectTab(SakuTab.Funds)
                    toastState.show(
                        SakuToastData(
                            title = "Added",
                            message = "${asset.name} \u00B7 ${asset.kind.label} \u00B7 ${asset.amountLabel}",
                            tone = SakuToastTone.Success,
                            duration = SakuToastDuration.Long,
                            actionLabel = "View",
                            onAction = { navigator.selectTab(SakuTab.Funds) },
                        ),
                    )
                },
            )

            SakuRoute.AddGoal -> AddGoalScreen(
                portfolio = portfolio,
                onBack = { navigator.back() },
                onSave = { goal ->
                    portfolio = portfolio + goal
                    // A new goal always belongs to the illiquid lane's goal list, so that is the lane
                    // to come back to — otherwise saving a goal drops you on a page that hides it.
                    fundsLane = Liquidity.Illiquid
                    navigator.selectTab(SakuTab.Funds)
                    toastState.show(
                        SakuToastData(
                            title = "Goal added",
                            message = "${goal.title} \u00B7 ${formatUsd(goal.targetCents, compact = true)} " +
                                "by ${goal.dueLabel}",
                            tone = SakuToastTone.Success,
                            duration = SakuToastDuration.Long,
                            actionLabel = "View",
                            onAction = { navigator.selectTab(SakuTab.Funds) },
                        ),
                    )
                },
            )

            SakuRoute.Settings -> SettingsScreen(
                preferences = preferences,
                onBack = { navigator.back() },
                onOpenBudgets = { navigator.navigateTo(SakuRoute.Budgets) },
                onOpenDaemonApps = { navigator.navigateTo(SakuRoute.DaemonApps) },
                onSignOut = { navigator.resetTo(SakuRoute.Welcome) },
            )

            SakuRoute.DaemonApps -> DaemonAppsScreen(
                preferences = preferences,
                onBack = { navigator.back() },
            )
        }
    }
}

@Composable
private fun TabbedDestination(
    tab: SakuTab,
    onSelectTab: (SakuTab) -> Unit,
    navigator: SakuNavigator,
    onAdd: () -> Unit,
    createSheet: CreateSheetState,
    onOpenBudgets: () -> Unit,
    portfolio: PortfolioSnapshot = samplePortfolio,
    commitments: CommitmentLedger = sampleCommitments,
    onCommitmentsChange: (CommitmentLedger) -> Unit = {},
    fundsLane: Liquidity = Liquidity.Liquid,
    onFundsLaneChange: (Liquidity) -> Unit = {},
    openFundsDetail: Boolean = false,
    homeHeroPage: Int = 0,
    openExpensesRange: Boolean = false,
    openExpensesStats: Boolean = false,
    openExpensesDetailId: String? = null,
    openExpensesProof: Boolean = false,
    commitmentToOpen: Commitment? = null,
    onCommitmentOpened: () -> Unit = {},
    expensesSegmentRequest: ExpensesSegment? = null,
    onExpensesSegmentConsumed: () -> Unit = {},
    openExpensesScheduled: Boolean = false,
    openExpensesCommitmentId: String? = null,
    onOpenExpensesScheduled: () -> Unit = {},
) {
    val spacing = SakuTheme.spacing
    // The shell owns the chrome state so the nav bar it draws and the header each screen draws
    // collapse together; screens reach it through LocalSakuChrome.
    val chrome = rememberSakuChromeState()
    // What Home last asked Funds to open on. Cleared as soon as Funds has read it, so coming back to
    // the tab later opens the page, not the lane somebody tapped a minute ago.
    var fundsFilter by remember { mutableStateOf<FundsFilter?>(null) }
    // A tab switch is a fresh page: it should never open with the chrome already retracted.
    LaunchedEffect(tab) { chrome.expand() }

    CompositionLocalProvider(LocalSakuChrome provides chrome) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (tab) {
                SakuTab.Home -> HomeScreen(
                    portfolio = portfolio,
                    commitments = commitments,
                    onCommitmentsChange = onCommitmentsChange,
                    onLogExpense = { navigator.navigateTo(SakuRoute.AddRecord) },
                    onAskSakuAi = { onSelectTab(SakuTab.AiPlanner) },
                    onSeeAllExpenses = { onSelectTab(SakuTab.Expenses) },
                    onOpenScheduled = onOpenExpensesScheduled,
                    onOpenBudgets = onOpenBudgets,
                    onOpenSettings = { navigator.navigateTo(SakuRoute.Settings) },
                    commitmentToOpen = commitmentToOpen,
                    onCommitmentOpened = onCommitmentOpened,
                    onCreateCommitment = onAdd,
                    onOpenFunds = { filter ->
                        fundsFilter = filter
                        onSelectTab(SakuTab.Funds)
                    },
                    initialHeroPage = homeHeroPage,
                )

                SakuTab.Funds -> FundsScreen(
                    initialLane = fundsLane,
                    initialFilter = fundsFilter,
                    onFilterConsumed = { fundsFilter = null },
                    portfolio = portfolio,
                    onAddAsset = { lane -> navigator.navigateTo(SakuRoute.AddAsset(lane)) },
                    onLaneChange = onFundsLaneChange,
                    onAddGoal = { navigator.navigateTo(SakuRoute.AddGoal) },
                    openFirstDetail = openFundsDetail,
                )
                SakuTab.Expenses -> ExpensesScreen(
                    initialSelection = if (openExpensesRange) {
                        PeriodSelection.Range.of(CalendarDay(2026, 12, 7), CalendarDay(2026, 12, 12))
                    } else {
                        PeriodSelection.Day(sampleToday)
                    },
                    initialSegment = if (openExpensesScheduled) {
                        ExpensesSegment.Scheduled
                    } else {
                        ExpensesSegment.Ledger
                    },
                    requestedSegment = expensesSegmentRequest,
                    onSegmentRequestConsumed = onExpensesSegmentConsumed,
                    commitments = commitments,
                    onCommitmentsChange = onCommitmentsChange,
                    commitmentToOpen = commitmentToOpen,
                    onCommitmentOpened = onCommitmentOpened,
                    onNewCommitment = onAdd,
                    openStats = openExpensesStats,
                    initialDetailId = openExpensesDetailId,
                    initialProofIndex = if (openExpensesProof) 0 else null,
                    initialCommitmentId = openExpensesCommitmentId,
                )
                SakuTab.AiPlanner -> AiPlannerScreen()
            }

            // The dock: four tabs and the app's one create action. It does not ride the collapse —
            // navigation can afford to get out of the way, but the moment somebody decides to add
            // something is exactly the moment a hiding button would be gone.
            SakuDock(
                items = SakuTab.entries.map { SakuDockItem(label = it.label, icon = it.icon) },
                selectedIndex = SakuTab.entries.indexOf(tab),
                onSelect = { index -> onSelectTab(SakuTab.entries[index]) },
                onCreate = onAdd,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.sm),
            )

            // The chooser answers the disc. It closes itself on a pick, then the pick pushes the
            // route, so the sheet is never left sitting over the form it opened.
            if (createSheet.open) {
                CreateSheet(
                    onDismiss = createSheet::dismiss,
                    onExpense = { navigator.navigateTo(SakuRoute.AddRecord) },
                    onBill = { navigator.navigateTo(SakuRoute.AddCommitment(CommitmentKind.Bill)) },
                    onBooking = {
                        navigator.navigateTo(SakuRoute.AddCommitment(CommitmentKind.Booking))
                    },
                )
            }
        }
    }
}

/**
 * Convenience for previews and platform entry points that don't need a custom start route.
 *
 * @param initialToast raised once on first composition — used by the screenshot harness to capture
 *   the toast without driving a tap.
 */
@Composable
fun SakuPreviewApp(
    start: SakuRoute = SakuRoute.Tab(SakuTab.Home),
    appearance: SakuThemeMode = SakuThemeMode.System,
    initialToast: SakuToastData? = null,
    openFundsDetail: Boolean = false,
    homeHeroPage: Int = 0,
    openExpensesRange: Boolean = false,
    openExpensesStats: Boolean = false,
    openExpensesDetailId: String? = null,
    openExpensesProof: Boolean = false,
    openFundsIlliquid: Boolean = false,
    addAssetMode: AddAssetMode = AddAssetMode.Form,
    addAssetPayload: String? = null,
    openCreateSheet: Boolean = false,
    openExpensesScheduled: Boolean = false,
    openExpensesCommitmentId: String? = null,
) {
    val appearanceState = rememberSakuAppearanceState(appearance)
    val navigator = rememberSakuNavigator(start)
    SakuTheme(darkTheme = appearanceState.isDark) {
        CompositionLocalProvider(LocalSakuAppearance provides appearanceState) {
            val toastState = rememberSakuToastState()
            LaunchedEffect(Unit) {
                if (initialToast != null) toastState.show(initialToast)
            }
            SakuToastProvider(toastState) {
                Box(Modifier.fillMaxSize()) {
                    SakuDestination(
                        navigator,
                        toastState,
                        openFundsDetail = openFundsDetail,
                        homeHeroPage = homeHeroPage,
                        openExpensesRange = openExpensesRange,
                        openExpensesStats = openExpensesStats,
                        openExpensesDetailId = openExpensesDetailId,
                        openExpensesProof = openExpensesProof,
                        openFundsIlliquid = openFundsIlliquid,
                        addAssetMode = addAssetMode,
                        addAssetPayload = addAssetPayload,
                        openCreateSheet = openCreateSheet,
                        openExpensesScheduled = openExpensesScheduled,
                        openExpensesCommitmentId = openExpensesCommitmentId,
                    )
                    SakuToastHost(
                        state = toastState,
                        modifier = Modifier.align(Alignment.BottomCenter),
                        bottomPadding = 96.dp,
                    )
                }
            }
        }
    }
}

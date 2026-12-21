package sjrah.saku.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.*
import sjrah.saku.domain.*
import sjrah.saku.feature.addrecord.AddRecordScreen
import sjrah.saku.feature.auth.AuthDraft
import sjrah.saku.feature.auth.AuthMode
import sjrah.saku.feature.auth.AuthScreen
import sjrah.saku.feature.auth.WelcomeBackScreen
import sjrah.saku.feature.commitment.AddCommitmentScreen
import sjrah.saku.feature.aiplanner.AiPlannerScreen
import sjrah.saku.feature.budgets.BudgetsScreen
import sjrah.saku.feature.create.CreateAction
import sjrah.saku.feature.create.CreateSheet
import sjrah.saku.feature.create.CreateSheetState
import sjrah.saku.feature.create.rememberCreateSheetState
import sjrah.saku.feature.expenses.ExpensesScreen
import sjrah.saku.feature.expenses.ExpensesSegment
import sjrah.saku.feature.funds.FundsScreen
import sjrah.saku.feature.home.HomeScreen
import sjrah.saku.feature.funds.AddAssetScreen
import sjrah.saku.feature.funds.AddGoalScreen
import sjrah.saku.feature.funds.FundsFilter
import sjrah.saku.feature.funds.AddAssetMode
import sjrah.saku.feature.onboarding.OnboardingDraft
import sjrah.saku.feature.onboarding.OnboardingStep
import sjrah.saku.feature.onboarding.OnboardingScreen
import sjrah.saku.feature.settings.AiSettingsScreen
import sjrah.saku.feature.settings.DaemonAppsScreen
import sjrah.saku.feature.settings.InboxSettingsScreen
import sjrah.saku.feature.settings.LanguageSettingsScreen
import sjrah.saku.feature.settings.RatesSettingsScreen
import sjrah.saku.feature.settings.SettingsScreen
import sjrah.saku.feature.splash.SplashScreen
import sjrah.saku.navigation.SakuNavigator
import sjrah.saku.navigation.SakuRoute
import sjrah.saku.navigation.SakuTab
import sjrah.saku.navigation.rememberSakuNavigator
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.SakuStringsProvider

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
) {
    val catalog = rememberColorwayCatalog()
    val appearanceState = rememberSakuAppearanceState(appearance, colorways = catalog.colorways)

    SakuTheme(darkTheme = appearanceState.isDark, colorway = appearanceState.colorway) {
        CompositionLocalProvider(LocalSakuAppearance provides appearanceState) {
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
                        SakuDestination(navigator, toastState)

                        SakuToastHost(
                            state = toastState,
                            modifier = Modifier.align(Alignment.BottomCenter),
                            bottomPadding = toastInset,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Initial navigation state for previews and the screenshot harness.
 *
 * These are not product entry points: the real app always starts at the splash screen and opens
 * sheets through taps. Keeping them in one value keeps the shell signatures and the harness from
 * drifting apart.
 */
@Immutable
data class SakuPreviewOptions(
    val openFundsDetail: Boolean = false,
    val homeHeroPage: Int = 0,
    val openExpensesRange: Boolean = false,
    val openExpensesStats: Boolean = false,
    val openExpensesDetailId: String? = null,
    val openExpensesProof: Boolean = false,
    val openFundsIlliquid: Boolean = false,
    val addAssetMode: AddAssetMode = AddAssetMode.Form,
    val addAssetPayload: String? = null,
    val openCreateSheet: Boolean = false,
    val openExpensesScheduled: Boolean = false,
    val openExpensesCommitmentId: String? = null,
    val language: SakuLanguage = SakuLanguage.English,
    val colorway: String = SakuColorway.DefaultId,
    val onboardingStep: OnboardingStep = OnboardingStep.SignIn,
    val onboardingDraft: OnboardingDraft = OnboardingDraft(),
    val authDraft: AuthDraft = AuthDraft(),
    val user: SakuUser = SampleUser,
)

@Composable
private fun SakuDestination(
    navigator: SakuNavigator,
    toastState: SakuToastState,
    preview: SakuPreviewOptions = SakuPreviewOptions(),
) {
    val motion = SakuTheme.motion
    // Settings state lives in the shell so switches and the AI key survive navigating away.
    val preferences = remember {
        SakuPreferences(inbox = newInbox().copy(storedCount = 3), language = preview.language)
    }
    // The wizard's answers live in the shell so the provider below can preview language and currency
    // while the wizard is still open, and finishing can apply the whole draft in one go.
    var onboardingDraft by remember { mutableStateOf(preview.onboardingDraft) }
    // The register/login form and the step the wizard should open on; registration skips the
    // wizard's own identity step because the auth page already asked.
    var authDraft by remember { mutableStateOf(preview.authDraft) }
    var onboardingStep by remember { mutableStateOf(preview.onboardingStep) }
    // The signed-in profile and the cap the wizard can set; both start at the sample values.
    var user by remember { mutableStateOf(preview.user) }
    var monthlyCapCents by remember { mutableStateOf<Int?>(null) }
    // The vault too: a holding added on the add-holding route has to be in Funds and on Home the
    // moment the route closes, and the only honest way to get that is one copy in one place.
    var portfolio by remember { mutableStateOf(samplePortfolio) }
    // The schedule the shell owns: a bill marked paid on Home must stay paid when Funds is visited in
    // between, so the ledger lives here rather than in the screen that happens to draw it.
    var commitments by remember { mutableStateOf(sampleCommitments) }
    // Which lane Funds should open on. Hoisted because the add flow knows where the new holding went
    // and Funds is remounted by the route change, so it cannot remember the lane itself.
    var fundsLane by remember {
        mutableStateOf(if (preview.openFundsIlliquid) Liquidity.Illiquid else Liquidity.Liquid)
    }
    // The commitment the last toast asked to see. Home owns the sheet, so the shell hands it the row
    // and Home clears it once the sheet is open — the same hand-off as `fundsLane` above.
    var commitmentToOpen by remember { mutableStateOf<Commitment?>(null) }
    // Which half of Expenses the shell wants opened next — a saved bill lands on Scheduled, and
    // Home's "See all" opens the same half. Cleared by Expenses once it has read it.
    var expensesSegmentRequest by remember { mutableStateOf<ExpensesSegment?>(null) }
    // The chooser behind the dock's disc: what the one create action offers before a form exists.
    val createSheet = rememberCreateSheetState(preview.openCreateSheet)
    val enter = tween<Float>(motion.surfaceEnterDurationMillis, easing = motion.surfaceEnterEasing)
    val exit = tween<Float>(motion.surfaceExitDurationMillis, easing = motion.surfaceExitEasing)

    // While the wizard is open its draft is the preview: picking a language or currency re-renders
    // the remaining steps before anything is applied to preferences on finish.
    val onOnboarding = navigator.current == SakuRoute.Onboarding
    val activeLanguage = if (onOnboarding) onboardingDraft.language else preferences.language
    val activeCurrency = if (onOnboarding) onboardingDraft.currency else preferences.currency
    SakuStringsProvider(activeLanguage) {
        CompositionLocalProvider(LocalSakuCurrency provides activeCurrency) {
        val strings = SakuStrings.current
        val currency = LocalSakuCurrency.current
        val viewLabel = strings.app.view
        val savedTitle = strings.app.toastSaved
        val expenseAddedMessage = strings.app.toastExpenseAdded
        val bookingAddedTitle = strings.app.toastBookingAdded
        val billAddedTitle = strings.app.toastBillAdded
        val addedTitle = strings.app.toastAdded
        val goalAddedTitle = strings.app.toastGoalAdded

        AnimatedContent(
            targetState = navigator.current,
            transitionSpec = {
                (fadeIn(enter) + scaleIn(initialScale = 0.98f, animationSpec = enter)) togetherWith fadeOut(exit)
            },
            label = "SakuRoute",
        ) { route ->
            when (route) {
                SakuRoute.Splash -> SplashScreen(
                    onFinished = {
                        onboardingStep = OnboardingStep.SignIn
                        navigator.resetTo(SakuRoute.Auth)
                    },
                )

                SakuRoute.Auth -> AuthScreen(
                    draft = authDraft,
                    onDraftChange = { authDraft = it },
                    onSubmit = {
                        val draft = authDraft
                        val authenticated = draft.toUser()
                        if (authenticated != null) {
                            when (draft.mode) {
                                AuthMode.Login -> {
                                    user = authenticated
                                    navigator.resetTo(SakuRoute.WelcomeBack)
                                }

                                AuthMode.Register -> {
                                    onboardingDraft = OnboardingDraft(
                                        name = authenticated.name,
                                        email = authenticated.email,
                                        language = preferences.language,
                                        currency = preferences.currency,
                                    )
                                    onboardingStep = OnboardingStep.Language
                                    navigator.resetTo(SakuRoute.Onboarding)
                                }
                            }
                        }
                    },
                    onProvider = { provider ->
                        when (authDraft.mode) {
                            AuthMode.Login -> {
                                user = SampleUser
                                navigator.resetTo(SakuRoute.WelcomeBack)
                            }

                            AuthMode.Register -> {
                                onboardingDraft = OnboardingDraft(
                                    provider = provider,
                                    name = authDraft.name,
                                    email = authDraft.email,
                                    language = preferences.language,
                                    currency = preferences.currency,
                                )
                                onboardingStep = OnboardingStep.SignIn
                                navigator.resetTo(SakuRoute.Onboarding)
                            }
                        }
                    },
                )

                SakuRoute.WelcomeBack -> WelcomeBackScreen(
                    user = user,
                    onContinue = { navigator.resetTo(SakuRoute.Tab(SakuTab.Home)) },
                    onSwitchAccount = {
                        authDraft = AuthDraft(mode = AuthMode.Login)
                        navigator.resetTo(SakuRoute.Auth)
                    },
                )

                SakuRoute.Onboarding -> OnboardingScreen(
                    draft = onboardingDraft,
                    onDraftChange = { onboardingDraft = it },
                    onFinish = { draft ->
                        onboardingDraft = draft
                        onboardingStep = OnboardingStep.SignIn
                        user = draft.toUser()
                        preferences.language = draft.language
                        preferences.currency = draft.currency
                        draft.capCents()?.takeIf { it > 0 }?.let { monthlyCapCents = it }
                        var updated = portfolio
                        draft.account
                            ?.toAsset(updated, draft.currency, owedLabel = strings.funds.owed)
                            ?.let { updated = updated + it }
                        draft.goal
                            ?.toGoal(updated, draft.currency)
                            ?.let { updated = updated + it }
                        portfolio = updated
                        draft.bill
                            ?.toCommitment(commitments, draft.currency)
                            ?.let { commitments = commitments + it }
                        draft.reminders?.let {
                            preferences.billDateAlerts = it.billDateAlerts
                            preferences.budgetAlerts = it.budgetAlerts
                        }
                        navigator.resetTo(SakuRoute.Tab(SakuTab.Home))
                    },
                    initialStep = onboardingStep,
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
                    user = user,
                    monthlyCapCents = monthlyCapCents,
                    fundsLane = fundsLane,
                    onFundsLaneChange = { fundsLane = it },
                    preview = preview,
                    commitmentToOpen = commitmentToOpen,
                    onCommitmentOpened = { commitmentToOpen = null },
                    onOpenBudgets = { navigator.navigateTo(SakuRoute.Budgets) },
                    expensesSegmentRequest = expensesSegmentRequest,
                    onExpensesSegmentConsumed = { expensesSegmentRequest = null },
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
                                title = savedTitle,
                                message = expenseAddedMessage,
                                tone = SakuToastTone.Success,
                                duration = SakuToastDuration.Long,
                                actionLabel = viewLabel,
                                onAction = { navigator.selectTab(SakuTab.Expenses) },
                            ),
                        )
                    },
                )

                SakuRoute.Budgets -> BudgetsScreen(
                    onBack = { navigator.back() },
                    commitments = commitments,
                    initialCapCents = monthlyCapCents,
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
                                    bookingAddedTitle
                                } else {
                                    billAddedTitle
                                },
                                // The target, not the verb: what was just written down and when it lands.
                                message = "${commitment.title} \u00B7 ${commitment.dueDay.day} " +
                                    "${commitment.dueDay.monthLabel} ${commitment.dueDay.year}",
                                tone = SakuToastTone.Success,
                                duration = SakuToastDuration.Long,
                                actionLabel = viewLabel,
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
                    initialMode = preview.addAssetMode,
                    initialPayload = preview.addAssetPayload,
                    onBack = { navigator.back() },
                    onSave = { asset ->
                        portfolio = portfolio + asset
                        fundsLane = asset.kind.liquidity
                        navigator.selectTab(SakuTab.Funds)
                        toastState.show(
                            SakuToastData(
                                title = addedTitle,
                                message = "${asset.name} \u00B7 ${asset.kind.label} \u00B7 ${asset.amountLabel(currency)}",
                                tone = SakuToastTone.Success,
                                duration = SakuToastDuration.Long,
                                actionLabel = viewLabel,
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
                                title = goalAddedTitle,
                                message = "${goal.title} \u00B7 ${formatMoney(goal.targetCents, currency, compact = true)} " +
                                    "by ${goal.dueLabel}",
                                tone = SakuToastTone.Success,
                                duration = SakuToastDuration.Long,
                                actionLabel = viewLabel,
                                onAction = { navigator.selectTab(SakuTab.Funds) },
                            ),
                        )
                    },
                )

                SakuRoute.Settings -> SettingsScreen(
                    preferences = preferences,
                    user = user,
                    onBack = { navigator.back() },
                    onOpenBudgets = { navigator.navigateTo(SakuRoute.Budgets) },
                    onOpenInbox = { navigator.navigateTo(SakuRoute.SettingsInbox) },
                    onOpenAi = { navigator.navigateTo(SakuRoute.SettingsAi) },
                    onOpenRates = { navigator.navigateTo(SakuRoute.SettingsRates) },
                    onOpenLanguage = { navigator.navigateTo(SakuRoute.SettingsLanguage) },
                    onOpenDaemonApps = { navigator.navigateTo(SakuRoute.DaemonApps) },
                    onSignOut = {
                        onboardingDraft = OnboardingDraft()
                        onboardingStep = OnboardingStep.SignIn
                        authDraft = AuthDraft(mode = AuthMode.Login)
                        navigator.resetTo(SakuRoute.Auth)
                    },
                )

                SakuRoute.SettingsInbox -> InboxSettingsScreen(
                    preferences = preferences,
                    onBack = { navigator.back() },
                )

                SakuRoute.SettingsAi -> AiSettingsScreen(
                    preferences = preferences,
                    onBack = { navigator.back() },
                )

                SakuRoute.SettingsRates -> RatesSettingsScreen(
                    preferences = preferences,
                    onBack = { navigator.back() },
                )

                SakuRoute.SettingsLanguage -> LanguageSettingsScreen(
                    preferences = preferences,
                    onBack = { navigator.back() },
                )

                SakuRoute.DaemonApps -> DaemonAppsScreen(
                    preferences = preferences,
                    onBack = { navigator.back() },
                )
            }
        }
        }
    }
}

private fun SakuTab.label(strings: SakuStrings): String = when (this) {
    SakuTab.Home -> strings.app.tabHome
    SakuTab.Funds -> strings.app.tabFunds
    SakuTab.Expenses -> strings.app.tabExpenses
    SakuTab.AiPlanner -> strings.app.tabAiPlan
}

private val ExpenseCreateActions = listOf(CreateAction.Expense, CreateAction.Bill, CreateAction.Booking)
private val FundsCreateActions = listOf(CreateAction.Holding, CreateAction.Goal)

/**
 * What the dock's disc can add on one tab: spending pages create records, Funds creates holdings and
 * goals, and the cross-domain planner keeps every action available.
 */
private fun SakuTab.createActions(): List<CreateAction> = when (this) {
    SakuTab.Home,
    SakuTab.Expenses,
    -> ExpenseCreateActions

    SakuTab.Funds -> FundsCreateActions
    SakuTab.AiPlanner -> CreateAction.entries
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
    user: SakuUser = SampleUser,
    monthlyCapCents: Int? = null,
    fundsLane: Liquidity = Liquidity.Liquid,
    onFundsLaneChange: (Liquidity) -> Unit = {},
    preview: SakuPreviewOptions = SakuPreviewOptions(),
    commitmentToOpen: Commitment? = null,
    onCommitmentOpened: () -> Unit = {},
    expensesSegmentRequest: ExpensesSegment? = null,
    onExpensesSegmentConsumed: () -> Unit = {},
    onOpenExpensesScheduled: () -> Unit = {},
) {
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    // The shell owns the chrome state so the headers each screen draws fade as content scrolls
    // under them; screens reach it through LocalSakuChrome.
    val chrome = rememberSakuChromeState()
    // What Home last asked Funds to open on. Cleared as soon as Funds has read it, so coming back to
    // the tab later opens the page, not the lane somebody tapped a minute ago.
    var fundsFilter by remember { mutableStateOf<FundsFilter?>(null) }
    // A tab switch is a fresh page at the top: its header should start solid again.
    LaunchedEffect(tab) { chrome.reset() }
    val budget = remember(monthlyCapCents) {
        sampleBudget(BudgetPeriod.December).let {
            if (monthlyCapCents != null) it.copy(capCents = monthlyCapCents) else it
        }
    }
    val dockItems = remember(strings.language) {
        SakuTab.entries.map { SakuDockItem(label = it.label(strings), icon = it.icon) }
    }

    CompositionLocalProvider(LocalSakuChrome provides chrome) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (tab) {
                SakuTab.Home -> HomeScreen(
                    portfolio = portfolio,
                    commitments = commitments,
                    onCommitmentsChange = onCommitmentsChange,
                    user = user,
                    budget = budget,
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
                    initialHeroPage = preview.homeHeroPage,
                )

                SakuTab.Funds -> FundsScreen(
                    initialLane = fundsLane,
                    initialFilter = fundsFilter,
                    onFilterConsumed = { fundsFilter = null },
                    portfolio = portfolio,
                    onAddAsset = { lane -> navigator.navigateTo(SakuRoute.AddAsset(lane)) },
                    onLaneChange = onFundsLaneChange,
                    onAddGoal = { navigator.navigateTo(SakuRoute.AddGoal) },
                    openFirstDetail = preview.openFundsDetail,
                )
                SakuTab.Expenses -> ExpensesScreen(
                    initialSelection = if (preview.openExpensesRange) {
                        PeriodSelection.Range.of(CalendarDay(2026, 12, 7), CalendarDay(2026, 12, 12))
                    } else {
                        PeriodSelection.Day(sampleToday)
                    },
                    initialSegment = if (preview.openExpensesScheduled) {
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
                    openStats = preview.openExpensesStats,
                    initialDetailId = preview.openExpensesDetailId,
                    initialProofIndex = if (preview.openExpensesProof) 0 else null,
                    initialCommitmentId = preview.openExpensesCommitmentId,
                )
                SakuTab.AiPlanner -> AiPlannerScreen(portfolio = portfolio)
            }

            // The dock: four tabs and the app's one create action. It does not ride the collapse —
            // navigation can afford to get out of the way, but the moment somebody decides to add
            // something is exactly the moment a hiding button would be gone.
            SakuDock(
                items = dockItems,
                selectedIndex = SakuTab.entries.indexOf(tab),
                onSelect = { index -> onSelectTab(SakuTab.entries[index]) },
                onCreate = onAdd,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.sm),
            )

            // The chooser answers the disc with the actions the current page's domain owns. It
            // closes itself on a pick, then the pick pushes the route, so the sheet is never left
            // sitting over the form it opened.
            if (createSheet.open) {
                CreateSheet(
                    actions = tab.createActions(),
                    onDismiss = createSheet::dismiss,
                    onSelect = { action ->
                        when (action) {
                            CreateAction.Expense -> navigator.navigateTo(SakuRoute.AddRecord)
                            CreateAction.Bill -> navigator.navigateTo(
                                SakuRoute.AddCommitment(CommitmentKind.Bill),
                            )
                            CreateAction.Booking -> navigator.navigateTo(
                                SakuRoute.AddCommitment(CommitmentKind.Booking),
                            )
                            CreateAction.Holding -> navigator.navigateTo(SakuRoute.AddAsset(fundsLane))
                            CreateAction.Goal -> navigator.navigateTo(SakuRoute.AddGoal)
                        }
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
    preview: SakuPreviewOptions = SakuPreviewOptions(),
) {
    val catalog = rememberColorwayCatalog()
    val appearanceState = rememberSakuAppearanceState(
        initialMode = appearance,
        initialColorwayId = preview.colorway,
        colorways = catalog.colorways,
    )
    val navigator = rememberSakuNavigator(start)
    SakuTheme(darkTheme = appearanceState.isDark, colorway = appearanceState.colorway) {
        CompositionLocalProvider(LocalSakuAppearance provides appearanceState) {
            val toastState = rememberSakuToastState()
            LaunchedEffect(Unit) {
                if (initialToast != null) toastState.show(initialToast)
            }
            SakuToastProvider(toastState) {
                Box(Modifier.fillMaxSize()) {
                    SakuDestination(navigator, toastState, preview)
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

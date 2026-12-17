package sjrah.saku

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.EncodedImageFormat
import sjrah.saku.app.SakuPreviewApp
import sjrah.saku.designsystem.components.SakuToastData
import sjrah.saku.designsystem.components.SakuToastDuration
import sjrah.saku.designsystem.components.SakuToastTone
import sjrah.saku.designsystem.SakuThemeMode
import sjrah.saku.domain.CommitmentKind
import sjrah.saku.domain.Liquidity
import sjrah.saku.feature.funds.AddAssetMode
import sjrah.saku.nfc.DEMO_HOLDING_PAYLOAD
import sjrah.saku.navigation.SakuRoute
import sjrah.saku.navigation.SakuTab
import java.io.File

/**
 * Headless screenshot harness.
 *
 * Renders the app shell at a fixed phone viewport into PNGs, so UI work can be diffed against the
 * Stitch mockups in `design/screens` without a display or a screen-capture permission:
 *
 * ```bash
 * ./kotlin run -m desktopApp -- --screenshot build/screenshots
 * ```
 *
 * The frame clock is advanced past the route transitions before capturing, otherwise the entering
 * screen is caught mid-fade.
 *
 * @param only capture names (or prefixes) to render; empty renders the whole set. Prefixes exist so
 *   `--only funds` re-renders the five funds shots instead of the thirty the file knows about.
 */
fun renderScreenshots(outputDir: String, only: List<String> = emptyList()) {
    val directory = File(outputDir).apply { mkdirs() }
    val selected = { name: String ->
        only.isEmpty() || only.any { name == it || name.startsWith(it) }
    }

    val captures = listOf(
        Capture("home-dark", SakuThemeMode.Dark, SakuRoute.Tab(SakuTab.Home)),
        Capture("home-light", SakuThemeMode.Light, SakuRoute.Tab(SakuTab.Home)),
        // The dock and the chooser behind its disc: the two things every screen now shares, so they
        // get both themes. `dock-*` is Home because the disc has to be loud on the busiest page.
        Capture("dock-dark", SakuThemeMode.Dark, SakuRoute.Tab(SakuTab.Home), height = 900),
        Capture("dock-light", SakuThemeMode.Light, SakuRoute.Tab(SakuTab.Home), height = 900),
        Capture(
            name = "create-sheet-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Home),
            openCreateSheet = true,
            height = 1500,
        ),
        Capture(
            name = "create-sheet-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Home),
            openCreateSheet = true,
            height = 1500,
        ),
        Capture(
            name = "add-booking-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.AddCommitment(CommitmentKind.Booking),
            height = 1500,
        ),
        Capture(
            name = "add-booking-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.AddCommitment(CommitmentKind.Booking),
            height = 1500,
        ),
        Capture("welcome-dark", SakuThemeMode.Dark, SakuRoute.Welcome),
        Capture("welcome-light", SakuThemeMode.Light, SakuRoute.Welcome),
        Capture("onboarding-dark", SakuThemeMode.Dark, SakuRoute.Onboarding),
        Capture("onboarding-light", SakuThemeMode.Light, SakuRoute.Onboarding),
        Capture("ai-planner-dark", SakuThemeMode.Dark, SakuRoute.Tab(SakuTab.AiPlanner), height = 1500),
        Capture("ai-planner-light", SakuThemeMode.Light, SakuRoute.Tab(SakuTab.AiPlanner), height = 1500),
        Capture(
            name = "funds-detail-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Funds),
            openFundsDetail = true,
            height = 1000,
        ),
        Capture(
            name = "funds-detail-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Funds),
            openFundsDetail = true,
            height = 1000,
        ),
        Capture(
            name = "home-trend-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Home),
            homeHeroPage = 1,
        ),
        Capture(
            name = "home-trend-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Home),
            homeHeroPage = 1,
        ),
        Capture(
            name = "home-trend-history-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Home),
            homeHeroPage = 2,
        ),
        Capture(
            name = "home-trend-history-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Home),
            homeHeroPage = 2,
        ),
        Capture("add-record-dark", SakuThemeMode.Dark, SakuRoute.AddRecord),
        Capture("add-record-light", SakuThemeMode.Light, SakuRoute.AddRecord),
        Capture("expenses-dark", SakuThemeMode.Dark, SakuRoute.Tab(SakuTab.Expenses), height = 1500),
        Capture("expenses-light", SakuThemeMode.Light, SakuRoute.Tab(SakuTab.Expenses), height = 1500),
        Capture(
            name = "expenses-range-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Expenses),
            openExpensesRange = true,
            height = 1500,
        ),
        Capture(
            name = "expenses-range-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Expenses),
            openExpensesRange = true,
            height = 1500,
        ),
        Capture(
            name = "expenses-stats-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Expenses),
            openExpensesRange = true,
            openExpensesStats = true,
            height = 1500,
        ),
        Capture(
            name = "expenses-stats-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Expenses),
            openExpensesRange = true,
            openExpensesStats = true,
            height = 1500,
        ),
        Capture(
            name = "expenses-detail-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Expenses),
            openExpensesDetailId = "t30",
            height = 1500,
        ),
        Capture(
            name = "expenses-detail-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Expenses),
            openExpensesDetailId = "t30",
            height = 1500,
        ),
        Capture(
            name = "expenses-detail-invoice-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Expenses),
            openExpensesDetailId = "t03",
            openExpensesRange = true,
            height = 1500,
        ),
        Capture(
            name = "expenses-proof-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Expenses),
            openExpensesDetailId = "t30",
            openExpensesProof = true,
            height = 1500,
        ),
        Capture(
            name = "expenses-proof-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Expenses),
            openExpensesDetailId = "t30",
            openExpensesProof = true,
            height = 1500,
        ),
        // The schedule half of Expenses: the calendar's markers, the week groups, and the two
        // commitment sheets (a bill with a figure, a booking with an unknown price and a PDF).
        Capture(
            name = "expenses-scheduled-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Expenses),
            openExpensesScheduled = true,
            height = 1500,
        ),
        Capture(
            name = "expenses-scheduled-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Expenses),
            openExpensesScheduled = true,
            height = 1500,
        ),
        Capture(
            name = "expenses-commitment-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Expenses),
            openExpensesScheduled = true,
            openExpensesCommitmentId = "electricity",
            height = 1500,
        ),
        Capture(
            name = "expenses-commitment-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Expenses),
            openExpensesScheduled = true,
            openExpensesCommitmentId = "electricity",
            height = 1500,
        ),
        Capture(
            name = "expenses-commitment-booking-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Expenses),
            openExpensesScheduled = true,
            openExpensesCommitmentId = "flight-sin",
            height = 1500,
        ),
        Capture(
            name = "expenses-commitment-booking-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Expenses),
            openExpensesScheduled = true,
            openExpensesCommitmentId = "flight-sin",
            height = 1500,
        ),
        Capture("funds-liquid-dark", SakuThemeMode.Dark, SakuRoute.Tab(SakuTab.Funds), height = 1700),
        Capture("funds-liquid-light", SakuThemeMode.Light, SakuRoute.Tab(SakuTab.Funds), height = 1700),
        Capture(
            name = "funds-illiquid-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Funds),
            openFundsIlliquid = true,
            height = 1700,
        ),
        Capture(
            name = "funds-illiquid-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Funds),
            openFundsIlliquid = true,
            height = 1700,
        ),
        Capture("budgets-dark", SakuThemeMode.Dark, SakuRoute.Budgets, height = 1380),        Capture("budgets-light", SakuThemeMode.Light, SakuRoute.Budgets, height = 1380),
        Capture(
            name = "add-asset-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.AddAsset(Liquidity.Liquid),
            height = 1300,
        ),
        Capture(
            name = "add-asset-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.AddAsset(Liquidity.Liquid),
            height = 1300,
        ),
        Capture(
            name = "add-asset-scan-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.AddAsset(Liquidity.Liquid),
            addAssetMode = AddAssetMode.Tag,
            height = 1000,
        ),
        Capture(
            name = "add-asset-tagged-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.AddAsset(Liquidity.Liquid),
            addAssetPayload = DEMO_HOLDING_PAYLOAD,
            height = 1300,
        ),
        Capture(
            name = "add-asset-illiquid-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.AddAsset(Liquidity.Illiquid),
            height = 1300,
        ),
        // The goal form is the first screen whose content is arithmetic, so it gets both themes: the
        // pace readout is the part most likely to lose contrast on the lowest surface in light mode.
        Capture("add-goal-dark", SakuThemeMode.Dark, SakuRoute.AddGoal, height = 1500),
        Capture("add-goal-light", SakuThemeMode.Light, SakuRoute.AddGoal, height = 1500),
        Capture("daemon-apps-dark", SakuThemeMode.Dark, SakuRoute.DaemonApps, height = 1240),
        Capture("daemon-apps-light", SakuThemeMode.Light, SakuRoute.DaemonApps, height = 1240),
        Capture("settings-dark", SakuThemeMode.Dark, SakuRoute.Settings, height = 3500),
        Capture("settings-light", SakuThemeMode.Light, SakuRoute.Settings, height = 3500),
        Capture(
            name = "toast-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Home),
            toast = SakuToastData(
                title = "Saved",
                message = "Expense added to Dining.",
                tone = SakuToastTone.Success,
                duration = SakuToastDuration.Long,
                actionLabel = "View",
            ),
        ),
        Capture(
            name = "toast-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Home),
            toast = SakuToastData(
                message = "You are R$120 over your dining budget.",
                tone = SakuToastTone.Warning,
                duration = SakuToastDuration.Indefinite,
            ),
        ),
    )

    val wanted = captures.filter { selected(it.name) }
    check(wanted.isNotEmpty()) { "no capture matches ${only.joinToString()} " }

    for (capture in wanted) {
        val file = File(directory, "${capture.name}.png")
        file.writeBytes(
            renderRoute(
                mode = capture.mode,
                route = capture.route,
                toast = capture.toast,
                openFundsDetail = capture.openFundsDetail,
                homeHeroPage = capture.homeHeroPage,
                openExpensesRange = capture.openExpensesRange,
                openExpensesStats = capture.openExpensesStats,
                openExpensesDetailId = capture.openExpensesDetailId,
                openExpensesProof = capture.openExpensesProof,
                openExpensesScheduled = capture.openExpensesScheduled,
                openExpensesCommitmentId = capture.openExpensesCommitmentId,
                openFundsIlliquid = capture.openFundsIlliquid,
                addAssetMode = capture.addAssetMode,
                addAssetPayload = capture.addAssetPayload,
                openCreateSheet = capture.openCreateSheet,
                height = capture.height,
            ),
        )
        println("wrote ${file.path} (${file.length()} bytes)")
    }
    println("rendered ${wanted.size} of ${captures.size} captures")
}

/** One screenshot: a route, a theme, an optional toast, and an optional open pocket overlay. */
private data class Capture(
    val name: String,
    val mode: SakuThemeMode,
    val route: SakuRoute,
    val toast: SakuToastData? = null,
    val openFundsDetail: Boolean = false,
    val homeHeroPage: Int = 0,
    val openExpensesRange: Boolean = false,
    val openExpensesStats: Boolean = false,
    val openExpensesDetailId: String? = null,
    val openExpensesProof: Boolean = false,
    val openExpensesScheduled: Boolean = false,
    val openExpensesCommitmentId: String? = null,
    val openFundsIlliquid: Boolean = false,
    val addAssetMode: AddAssetMode = AddAssetMode.Form,
    val addAssetPayload: String? = null,
    val openCreateSheet: Boolean = false,
    val height: Int = 884,
)

private fun renderRoute(
    mode: SakuThemeMode,
    route: SakuRoute,
    toast: SakuToastData? = null,
    openFundsDetail: Boolean = false,
    homeHeroPage: Int = 0,
    openExpensesRange: Boolean = false,
    openExpensesStats: Boolean = false,
    openExpensesDetailId: String? = null,
    openExpensesProof: Boolean = false,
    openExpensesScheduled: Boolean = false,
    openExpensesCommitmentId: String? = null,
    openFundsIlliquid: Boolean = false,
    addAssetMode: AddAssetMode = AddAssetMode.Form,
    addAssetPayload: String? = null,
    openCreateSheet: Boolean = false,
    height: Int = 884,
): ByteArray {
    val scene = ImageComposeScene(width = 390, height = height, density = Density(1f)) {
        SakuPreviewApp(
            start = route,
            appearance = mode,
            initialToast = toast,
            openFundsDetail = openFundsDetail,
            homeHeroPage = homeHeroPage,
            openExpensesRange = openExpensesRange,
            openExpensesStats = openExpensesStats,
            openExpensesDetailId = openExpensesDetailId,
            openExpensesProof = openExpensesProof,
            openExpensesScheduled = openExpensesScheduled,
            openExpensesCommitmentId = openExpensesCommitmentId,
            openFundsIlliquid = openFundsIlliquid,
            addAssetMode = addAssetMode,
            addAssetPayload = addAssetPayload,
            openCreateSheet = openCreateSheet,
        )
    }
    try {
        // Settle composition, then advance well past every enter animation before capturing.
        scene.render(0L)
        scene.render(16_000_000L)
        // Vico models are produced off the main thread; give the continuation a beat before
        // advancing the frame clock again.
        repeat(4) {
            Thread.sleep(50)
            scene.render(16_000_000L)
        }
        scene.render(500_000_000L)
        val image = scene.render(2_000_000_000L)
        return image.encodeToData(EncodedImageFormat.PNG)?.bytes
            ?: error("failed to encode screenshot")
    } finally {
        scene.close()
    }
}

package sjrah.saku

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.EncodedImageFormat
import sjrah.saku.app.SakuPreviewApp
import sjrah.saku.app.SakuPreviewOptions
import sjrah.saku.designsystem.*
import sjrah.saku.domain.*
import sjrah.saku.feature.auth.AuthDraft
import sjrah.saku.feature.auth.AuthMode
import sjrah.saku.feature.onboarding.OnboardingDraft
import sjrah.saku.feature.onboarding.OnboardingStep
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
fun renderScreenshots(
    outputDir: String,
    only: List<String> = emptyList(),
    language: SakuLanguage = SakuLanguage.English,
    colorway: String? = null,
) {
    val directory = File(outputDir).apply { mkdirs() }
    val selected = { name: String ->
        only.isEmpty() || only.any { name == it || name.startsWith(it) }
    }

    val captures = listOf(
        Capture("home-dark", SakuThemeMode.Dark, SakuRoute.Tab(SakuTab.Home)),
        Capture("home-light", SakuThemeMode.Light, SakuRoute.Tab(SakuTab.Home)),
        Capture(
            name = "home-vampire-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Home),
            preview = SakuPreviewOptions(colorway = "vampire"),
        ),
        Capture(
            name = "home-vampire-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Home),
            preview = SakuPreviewOptions(colorway = "vampire"),
        ),
        // The dock and the chooser behind its disc: the two things every screen now shares, so they
        // get both themes. `dock-*` is Home because the disc has to be loud on the busiest page.
        Capture("dock-dark", SakuThemeMode.Dark, SakuRoute.Tab(SakuTab.Home), height = 900),
        Capture("dock-light", SakuThemeMode.Light, SakuRoute.Tab(SakuTab.Home), height = 900),
        Capture(
            name = "create-sheet-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Home),
            preview = SakuPreviewOptions(openCreateSheet = true),
            height = 1500,
        ),
        Capture(
            name = "create-sheet-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Home),
            preview = SakuPreviewOptions(openCreateSheet = true),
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
        // Every wizard step in both themes, plus one showing an Indonesian/IDR choice rendering the
        // remaining steps before the draft is applied.
        *OnboardingStep.entries.flatMap { step ->
            listOf(
                Capture(
                    name = "onboarding-${step.number}-dark",
                    mode = SakuThemeMode.Dark,
                    route = SakuRoute.Onboarding,
                    preview = SakuPreviewOptions(onboardingStep = step),
                ),
                Capture(
                    name = "onboarding-${step.number}-light",
                    mode = SakuThemeMode.Light,
                    route = SakuRoute.Onboarding,
                    preview = SakuPreviewOptions(onboardingStep = step),
                ),
            )
        }.toTypedArray(),
        Capture(
            name = "onboarding-3-id-idr-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Onboarding,
            preview = SakuPreviewOptions(
                onboardingStep = OnboardingStep.Currency,
                onboardingDraft = OnboardingDraft(
                    language = SakuLanguage.Indonesian,
                    currency = SakuCurrency.Idr,
                ),
            ),
        ),
        // The auth gate and the returning-user landing. Login and register share one page, so the
        // register tab gets its own capture with the mode flipped and the name field filled in.
        Capture("auth-login-dark", SakuThemeMode.Dark, SakuRoute.Auth, height = 1100),
        Capture("auth-login-light", SakuThemeMode.Light, SakuRoute.Auth, height = 1100),
        Capture(
            name = "auth-register-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Auth,
            preview = SakuPreviewOptions(
                authDraft = AuthDraft(
                    mode = AuthMode.Register,
                    name = "Sara Rahmawati",
                    email = "sara@example.com",
                    password = "secret",
                ),
            ),
            height = 1100,
        ),
        Capture(
            name = "auth-register-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Auth,
            preview = SakuPreviewOptions(
                authDraft = AuthDraft(
                    mode = AuthMode.Register,
                    name = "Sara Rahmawati",
                    email = "sara@example.com",
                    password = "secret",
                ),
            ),
            height = 1100,
        ),
        Capture("welcome-back-dark", SakuThemeMode.Dark, SakuRoute.WelcomeBack),
        Capture("welcome-back-light", SakuThemeMode.Light, SakuRoute.WelcomeBack),
        Capture("ai-planner-dark", SakuThemeMode.Dark, SakuRoute.Tab(SakuTab.AiPlanner), height = 1500),
        Capture("ai-planner-light", SakuThemeMode.Light, SakuRoute.Tab(SakuTab.AiPlanner), height = 1500),
        Capture(
            name = "funds-detail-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Funds),
            preview = SakuPreviewOptions(openFundsDetail = true),
            height = 1000,
        ),
        Capture(
            name = "funds-detail-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Funds),
            preview = SakuPreviewOptions(openFundsDetail = true),
            height = 1000,
        ),
        Capture(
            name = "home-trend-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Home),
            preview = SakuPreviewOptions(homeHeroPage = 1),
        ),
        Capture(
            name = "home-trend-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Home),
            preview = SakuPreviewOptions(homeHeroPage = 1),
        ),
        Capture(
            name = "home-trend-history-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Home),
            preview = SakuPreviewOptions(homeHeroPage = 2),
        ),
        Capture(
            name = "home-trend-history-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Home),
            preview = SakuPreviewOptions(homeHeroPage = 2),
        ),
        Capture("add-record-dark", SakuThemeMode.Dark, SakuRoute.AddRecord),
        Capture("add-record-light", SakuThemeMode.Light, SakuRoute.AddRecord),
        Capture("expenses-dark", SakuThemeMode.Dark, SakuRoute.Tab(SakuTab.Expenses), height = 1500),
        Capture("expenses-light", SakuThemeMode.Light, SakuRoute.Tab(SakuTab.Expenses), height = 1500),
        Capture(
            name = "expenses-range-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Expenses),
            preview = SakuPreviewOptions(openExpensesRange = true),
            height = 1500,
        ),
        Capture(
            name = "expenses-range-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Expenses),
            preview = SakuPreviewOptions(openExpensesRange = true),
            height = 1500,
        ),
        Capture(
            name = "expenses-stats-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Expenses),
            preview = SakuPreviewOptions(
                openExpensesRange = true,
                openExpensesStats = true,
            ),
            height = 1500,
        ),
        Capture(
            name = "expenses-stats-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Expenses),
            preview = SakuPreviewOptions(
                openExpensesRange = true,
                openExpensesStats = true,
            ),
            height = 1500,
        ),
        Capture(
            name = "expenses-detail-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Expenses),
            preview = SakuPreviewOptions(openExpensesDetailId = "t30"),
            height = 1500,
        ),
        Capture(
            name = "expenses-detail-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Expenses),
            preview = SakuPreviewOptions(openExpensesDetailId = "t30"),
            height = 1500,
        ),
        Capture(
            name = "expenses-detail-invoice-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Expenses),
            preview = SakuPreviewOptions(
                openExpensesDetailId = "t03",
                openExpensesRange = true,
            ),
            height = 1500,
        ),
        Capture(
            name = "expenses-proof-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Expenses),
            preview = SakuPreviewOptions(
                openExpensesDetailId = "t30",
                openExpensesProof = true,
            ),
            height = 1500,
        ),
        Capture(
            name = "expenses-proof-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Expenses),
            preview = SakuPreviewOptions(
                openExpensesDetailId = "t30",
                openExpensesProof = true,
            ),
            height = 1500,
        ),
        // The schedule half of Expenses: the calendar's markers, the week groups, and the two
        // commitment sheets (a bill with a figure, a booking with an unknown price and a PDF).
        Capture(
            name = "expenses-scheduled-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Expenses),
            preview = SakuPreviewOptions(openExpensesScheduled = true),
            height = 1500,
        ),
        Capture(
            name = "expenses-scheduled-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Expenses),
            preview = SakuPreviewOptions(openExpensesScheduled = true),
            height = 1500,
        ),
        Capture(
            name = "expenses-commitment-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Expenses),
            preview = SakuPreviewOptions(
                openExpensesScheduled = true,
                openExpensesCommitmentId = "electricity",
            ),
            height = 1500,
        ),
        Capture(
            name = "expenses-commitment-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Expenses),
            preview = SakuPreviewOptions(
                openExpensesScheduled = true,
                openExpensesCommitmentId = "electricity",
            ),
            height = 1500,
        ),
        Capture(
            name = "expenses-commitment-booking-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Expenses),
            preview = SakuPreviewOptions(
                openExpensesScheduled = true,
                openExpensesCommitmentId = "flight-sin",
            ),
            height = 1500,
        ),
        Capture(
            name = "expenses-commitment-booking-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Expenses),
            preview = SakuPreviewOptions(
                openExpensesScheduled = true,
                openExpensesCommitmentId = "flight-sin",
            ),
            height = 1500,
        ),
        Capture("funds-liquid-dark", SakuThemeMode.Dark, SakuRoute.Tab(SakuTab.Funds), height = 1700),
        Capture("funds-liquid-light", SakuThemeMode.Light, SakuRoute.Tab(SakuTab.Funds), height = 1700),
        Capture(
            name = "funds-illiquid-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Tab(SakuTab.Funds),
            preview = SakuPreviewOptions(openFundsIlliquid = true),
            height = 1700,
        ),
        Capture(
            name = "funds-illiquid-light",
            mode = SakuThemeMode.Light,
            route = SakuRoute.Tab(SakuTab.Funds),
            preview = SakuPreviewOptions(openFundsIlliquid = true),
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
            preview = SakuPreviewOptions(addAssetMode = AddAssetMode.Tag),
            height = 1000,
        ),
        Capture(
            name = "add-asset-tagged-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.AddAsset(Liquidity.Liquid),
            preview = SakuPreviewOptions(addAssetPayload = DEMO_HOLDING_PAYLOAD),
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
        Capture("settings-dark", SakuThemeMode.Dark, SakuRoute.Settings, height = 2050),
        Capture("settings-inbox-dark", SakuThemeMode.Dark, SakuRoute.SettingsInbox),
        Capture("settings-inbox-light", SakuThemeMode.Light, SakuRoute.SettingsInbox),
        Capture("settings-ai-dark", SakuThemeMode.Dark, SakuRoute.SettingsAi),
        Capture("settings-ai-light", SakuThemeMode.Light, SakuRoute.SettingsAi),
        Capture("settings-rates-dark", SakuThemeMode.Dark, SakuRoute.SettingsRates),
        Capture("settings-rates-light", SakuThemeMode.Light, SakuRoute.SettingsRates),
        Capture("settings-language-dark", SakuThemeMode.Dark, SakuRoute.SettingsLanguage),
        Capture("settings-language-light", SakuThemeMode.Light, SakuRoute.SettingsLanguage),
        Capture("settings-light", SakuThemeMode.Light, SakuRoute.Settings, height = 2050),
        Capture(
            name = "settings-vampire-dark",
            mode = SakuThemeMode.Dark,
            route = SakuRoute.Settings,
            preview = SakuPreviewOptions(colorway = "vampire"),
            height = 2050,
        ),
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
        // The header stays pinned over scrolled content and fades its pill; these show the state
        // that only appears once a page has moved under it.
        *listOf(
            "home" to SakuRoute.Tab(SakuTab.Home),
            "funds" to SakuRoute.Tab(SakuTab.Funds),
            "expenses" to SakuRoute.Tab(SakuTab.Expenses),
            "ai-planner" to SakuRoute.Tab(SakuTab.AiPlanner),
            "settings" to SakuRoute.Settings,
        ).flatMap { (name, route) ->
            listOf(
                Capture(
                    name = "scrolled-$name-dark",
                    mode = SakuThemeMode.Dark,
                    route = route,
                    scroll = 320f,
                ),
                Capture(
                    name = "scrolled-$name-light",
                    mode = SakuThemeMode.Light,
                    route = route,
                    scroll = 320f,
                ),
            )
        }.toTypedArray(),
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
                preview = capture.preview.copy(
                    language = language,
                    colorway = colorway ?: capture.preview.colorway,
                ),
                height = capture.height,
                scroll = capture.scroll,
            ),
        )
        println("wrote ${file.path} (${file.length()} bytes)")
    }
    println("rendered ${wanted.size} of ${captures.size} captures")
}

/** One screenshot: a route, a theme, an optional toast, an open pocket overlay, and a scroll offset. */
private data class Capture(
    val name: String,
    val mode: SakuThemeMode,
    val route: SakuRoute,
    val toast: SakuToastData? = null,
    val preview: SakuPreviewOptions = SakuPreviewOptions(),
    val height: Int = 884,
    val scroll: Float = 0f,
)

private fun renderRoute(
    mode: SakuThemeMode,
    route: SakuRoute,
    toast: SakuToastData? = null,
    preview: SakuPreviewOptions = SakuPreviewOptions(),
    height: Int = 884,
    scroll: Float = 0f,
): ByteArray {
    val scene = ImageComposeScene(width = 390, height = height, density = Density(1f)) {
        SakuPreviewApp(
            start = route,
            appearance = mode,
            initialToast = toast,
            preview = preview,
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
        if (scroll != 0f) {
            // A wheel event at the middle of the page drives the same scroll state a finger would.
            scene.sendPointerEvent(
                eventType = PointerEventType.Scroll,
                position = Offset(195f, height / 2f),
                scrollDelta = Offset(0f, scroll),
            )
            // Let the scroll state settle, then advance past the header fade/settle animations.
            scene.render(16_000_000L)
            repeat(4) {
                Thread.sleep(50)
                scene.render(100_000_000L)
            }
            scene.render(500_000_000L)
            scene.render(1_000_000_000L)
        }
        val image = scene.render(2_000_000_000L)
        return image.encodeToData(EncodedImageFormat.PNG)?.bytes
            ?: error("failed to encode screenshot")
    } finally {
        scene.close()
    }
}

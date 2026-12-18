package sjrah.saku

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import sjrah.saku.app.SakuPreviewApp
import sjrah.saku.app.SakuPreviewOptions
import sjrah.saku.designsystem.SakuColorway
import sjrah.saku.designsystem.SakuThemeMode
import sjrah.saku.domain.SakuLanguage
import sjrah.saku.feature.onboarding.OnboardingStep
import sjrah.saku.navigation.SakuRoute
import sjrah.saku.navigation.SakuTab

fun main(args: Array<String>) {
    // Headless capture mode: `./kotlin run -m desktopApp -- --screenshot <dir>`.
    val screenshotFlag = args.indexOf("--screenshot")
    if (screenshotFlag >= 0) {
        // `--only funds,home` narrows the run to those captures or prefixes.
        val only = args.valueFor("--only")
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()
        val language = args.valueFor("--language")?.let(::parseLanguage) ?: SakuLanguage.English
        val colorway = args.valueFor("--colorway")?.let(::parseColorway)
        renderScreenshots(
            outputDir = args.getOrNull(screenshotFlag + 1) ?: "build/screenshots",
            only = only,
            language = language,
            colorway = colorway,
        )
        return
    }

    // Direct-route preview mode: `./kotlin run -m desktopApp -- --route expenses --appearance dark`.
    // The wizard opens at a chosen step with `--route onboarding --step 3` (or `onboarding-3`).
    val routeArg = args.valueFor("--route")
    val start = routeArg?.let(::parseRoute)
    val stepArg = args.valueFor("--step")
        ?: routeArg?.takeIf { it.lowercase().startsWith("onboarding-") }?.substringAfter('-')
    val onboardingStep = stepArg?.let(::parseOnboardingStep) ?: OnboardingStep.SignIn
    val appearance = args.valueFor("--appearance")?.let(::parseAppearance) ?: SakuThemeMode.System
    val language = args.valueFor("--language")?.let(::parseLanguage) ?: SakuLanguage.English
    val colorway = args.valueFor("--colorway")?.let(::parseColorway) ?: SakuColorway.Indigo

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Saku",
            state = rememberWindowState(size = DpSize(390.dp, 884.dp)),
        ) {
            if (start == null) {
                App()
            } else {
                SakuPreviewApp(
                    start = start,
                    appearance = appearance,
                    preview = SakuPreviewOptions(
                        language = language,
                        colorway = colorway,
                        onboardingStep = onboardingStep,
                    ),
                )
            }
        }
    }
}

private fun Array<String>.valueFor(flag: String): String? {
    val index = indexOf(flag)
    return if (index >= 0) getOrNull(index + 1) else null
}

private fun parseRoute(value: String): SakuRoute = when (value.lowercase()) {
    "splash" -> SakuRoute.Splash
    "onboarding" -> SakuRoute.Onboarding
    "home" -> SakuRoute.Tab(SakuTab.Home)
    "funds" -> SakuRoute.Tab(SakuTab.Funds)
    "expenses" -> SakuRoute.Tab(SakuTab.Expenses)
    "ai", "ai-plan", "planner" -> SakuRoute.Tab(SakuTab.AiPlanner)
    "add", "add-record", "record" -> SakuRoute.AddRecord
    "goal", "add-goal", "new-goal" -> SakuRoute.AddGoal
    "budgets" -> SakuRoute.Budgets
    "settings" -> SakuRoute.Settings
    "settings-inbox" -> SakuRoute.SettingsInbox
    "settings-ai" -> SakuRoute.SettingsAi
    "settings-rates" -> SakuRoute.SettingsRates
    "settings-language" -> SakuRoute.SettingsLanguage
    "daemon-apps" -> SakuRoute.DaemonApps
    else -> if (value.lowercase().matches(Regex("onboarding-[1-7]"))) {
        SakuRoute.Onboarding
    } else {
        error("Unknown route \"$value\". Try one of: splash, onboarding, onboarding-1..7, home, funds, expenses, ai, add, goal, budgets, settings, settings-inbox, settings-ai, settings-rates, settings-language, daemon-apps.")
    }
}

private fun parseOnboardingStep(value: String): OnboardingStep =
    value.toIntOrNull()?.let { OnboardingStep.entries.getOrNull(it - 1) }
        ?: error("Unknown onboarding step \"$value\". Try 1..7.")

private fun parseAppearance(value: String): SakuThemeMode = when (value.lowercase()) {
    "dark" -> SakuThemeMode.Dark
    "light" -> SakuThemeMode.Light
    "system" -> SakuThemeMode.System
    else -> error("Unknown appearance \"$value\". Try dark, light or system.")
}

private fun parseColorway(value: String): SakuColorway = when (value.lowercase()) {
    "indigo" -> SakuColorway.Indigo
    "vampire" -> SakuColorway.Vampire
    else -> error("Unknown colorway \"$value\". Try indigo or vampire.")
}

private fun parseLanguage(value: String): SakuLanguage = SakuLanguage.entries.firstOrNull {
    it.languageCode.equals(value, ignoreCase = true) ||
        it.tag.equals(value, ignoreCase = true) ||
        it.label.equals(value, ignoreCase = true)
} ?: error(
    "Unknown language \"$value\". Try " + SakuLanguage.entries.joinToString { it.languageCode },
)

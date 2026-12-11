package sjrah.saku

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import sjrah.saku.app.SakuPreviewApp
import sjrah.saku.designsystem.SakuThemeMode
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
        renderScreenshots(
            outputDir = args.getOrNull(screenshotFlag + 1) ?: "build/screenshots",
            only = only,
        )
        return
    }

    // Direct-route preview mode: `./kotlin run -m desktopApp -- --route expenses --appearance dark`.
    val start = args.valueFor("--route")?.let(::parseRoute)
    val appearance = args.valueFor("--appearance")?.let(::parseAppearance) ?: SakuThemeMode.System

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Saku",
            state = rememberWindowState(size = DpSize(390.dp, 884.dp)),
        ) {
            if (start == null) App() else SakuPreviewApp(start = start, appearance = appearance)
        }
    }
}

private fun Array<String>.valueFor(flag: String): String? {
    val index = indexOf(flag)
    return if (index >= 0) getOrNull(index + 1) else null
}

private fun parseRoute(value: String): SakuRoute = when (value.lowercase()) {
    "splash" -> SakuRoute.Splash
    "welcome" -> SakuRoute.Welcome
    "onboarding" -> SakuRoute.Onboarding
    "home" -> SakuRoute.Tab(SakuTab.Home)
    "funds" -> SakuRoute.Tab(SakuTab.Funds)
    "expenses" -> SakuRoute.Tab(SakuTab.Expenses)
    "ai", "ai-plan", "planner" -> SakuRoute.Tab(SakuTab.AiPlanner)
    "add", "add-record", "record" -> SakuRoute.AddRecord
    "goal", "add-goal", "new-goal" -> SakuRoute.AddGoal
    "budgets" -> SakuRoute.Budgets
    else -> error("Unknown route \"$value\". Try one of: home, funds, expenses, ai, add, goal, budgets.")
}

private fun parseAppearance(value: String): SakuThemeMode = when (value.lowercase()) {
    "dark" -> SakuThemeMode.Dark
    "light" -> SakuThemeMode.Light
    "system" -> SakuThemeMode.System
    else -> error("Unknown appearance \"$value\". Try dark, light or system.")
}

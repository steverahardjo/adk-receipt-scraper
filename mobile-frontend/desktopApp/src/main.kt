package sjrah.saku

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main(args: Array<String>) {
    // Headless capture mode: `./kotlin run -m desktopApp -- --screenshot <dir>`.
    val screenshotFlag = args.indexOf("--screenshot")
    if (screenshotFlag >= 0) {
        renderScreenshots(args.getOrNull(screenshotFlag + 1) ?: "build/screenshots")
        return
    }

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Saku",
            state = rememberWindowState(size = DpSize(390.dp, 884.dp)),
        ) {
            App()
        }
    }
}

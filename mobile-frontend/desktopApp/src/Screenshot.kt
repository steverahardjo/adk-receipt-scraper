package sjrah.saku

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.EncodedImageFormat
import sjrah.saku.app.SakuPreviewApp
import sjrah.saku.designsystem.SakuThemeMode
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
 */
fun renderScreenshots(outputDir: String) {
    val directory = File(outputDir).apply { mkdirs() }

    val captures = listOf(
        "home-dark" to (SakuThemeMode.Dark to SakuRoute.Tab(SakuTab.Home)),
        "home-light" to (SakuThemeMode.Light to SakuRoute.Tab(SakuTab.Home)),
        "welcome-dark" to (SakuThemeMode.Dark to SakuRoute.Welcome),
        "onboarding-dark" to (SakuThemeMode.Dark to SakuRoute.Onboarding),
        "welcome-light" to (SakuThemeMode.Light to SakuRoute.Welcome),
        "onboarding-light" to (SakuThemeMode.Light to SakuRoute.Onboarding),
    )

    for ((name, target) in captures) {
        val (mode, route) = target
        val file = File(directory, "$name.png")
        file.writeBytes(renderRoute(mode, route))
        println("wrote ${file.path} (${file.length()} bytes)")
    }
}

private fun renderRoute(mode: SakuThemeMode, route: SakuRoute): ByteArray {
    val scene = ImageComposeScene(width = 390, height = 884, density = Density(1f)) {
        SakuPreviewApp(start = route, appearance = mode)
    }
    try {
        // Settle composition, then advance well past every enter animation before capturing.
        scene.render(0L)
        scene.render(16_000_000L)
        scene.render(500_000_000L)
        val image = scene.render(2_000_000_000L)
        return image.encodeToData(EncodedImageFormat.PNG)?.bytes
            ?: error("failed to encode screenshot")
    } finally {
        scene.close()
    }
}

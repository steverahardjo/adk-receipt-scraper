package sjrah.saku

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.reload.DevelopmentEntryPoint
import sjrah.saku.app.SakuApp

/**
 * Application root.
 *
 * The shell owns the theme so the appearance toggle can flip between the obsidian (default) and
 * porcelain (light) schemes at runtime.
 */
@Composable
@Preview
@DevelopmentEntryPoint
fun App() {
    SakuApp()
}

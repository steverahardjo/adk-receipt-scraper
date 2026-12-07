package sjrah.saku

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.reload.DevelopmentEntryPoint
import sjrah.saku.app.SakuApp
import sjrah.saku.designsystem.SakuTheme

/**
 * Application root. The design system wraps everything, then the shell decides what to show.
 */
@Composable
@Preview
@DevelopmentEntryPoint
fun App() {
    SakuTheme {
        SakuApp()
    }
}

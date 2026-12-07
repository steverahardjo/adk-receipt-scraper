package sjrah.saku.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spacing scale from `design/design-system.md`. A strict 4dp/8dp grid: the named steps map to the
 * `gutter-*` tokens, [pageMargin] to the 16dp horizontal screen padding, and [section] to the 24dp
 * vertical rhythm between sections.
 */
@Immutable
data class SakuSpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 24.dp,
    val section: Dp = 24.dp,
    val pageMargin: Dp = 16.dp,
) {
    /** Vertical gap between top-level sections. */
    val screen: Dp get() = section
}

internal val LocalSakuSpacing = staticCompositionLocalOf { SakuSpacing() }

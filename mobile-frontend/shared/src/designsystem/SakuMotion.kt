package sjrah.saku.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.EaseOut
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Motion tokens from `design/design-system.md`.
 *
 * Taps and tab switches settle in [stateChangeDurationMillis] (120ms); sheets and chat expansions
 * enter in [surfaceEnterDurationMillis] (240ms) with a smooth deceleration, and leave faster.
 */
@Immutable
data class SakuMotion(
    val stateChangeDurationMillis: Int = 120,
    val surfaceEnterDurationMillis: Int = 240,
    val surfaceExitDurationMillis: Int = 160,
    val stateChangeEasing: Easing = EaseOut,
    val surfaceEnterEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f),
    val surfaceExitEasing: Easing = CubicBezierEasing(0.3f, 0f, 1f, 1f),
)

internal val LocalSakuMotion = staticCompositionLocalOf { SakuMotion() }

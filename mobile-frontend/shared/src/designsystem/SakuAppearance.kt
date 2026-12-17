package sjrah.saku.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.stringResource
import sjrah.saku.resources.*

/**
 * How the app decides between the obsidian (dark) and porcelain (light) schemes.
 *
 * [System] follows the platform; the explicit values are for the in-app toggle. Saku ships dark-first —
 * the obsidian scheme is the designed default — but every screen must hold up in light.
 */
@Immutable
enum class SakuThemeMode(val label: String) {
    System("System"),
    Light("Light"),
    Dark("Dark"),
}

/** The mode's translated name in settings and accessibility descriptions. */
@Composable
fun SakuThemeMode.localizedLabel(): String = stringResource(
    when (this) {
        SakuThemeMode.System -> Res.string.theme_system
        SakuThemeMode.Light -> Res.string.theme_light
        SakuThemeMode.Dark -> Res.string.theme_dark
    },
)

/** The icon that represents each mode in the toggle. */
val SakuThemeMode.icon: ImageVector
    get() = when (this) {
        SakuThemeMode.System -> SakuIcons.Contrast
        SakuThemeMode.Light -> SakuIcons.LightMode
        SakuThemeMode.Dark -> SakuIcons.DarkMode
    }

/**
 * In-memory appearance state: the user's chosen [SakuThemeMode] and the platform's current
 * preference.
 *
 * Persisting the choice belongs to the settings/domain layer; until then a process restart falls back
 * to [SakuThemeMode.System].
 */
@Stable
class SakuAppearanceState internal constructor(
    initialMode: SakuThemeMode,
    systemInDarkTheme: Boolean,
) {
    var mode: SakuThemeMode by mutableStateOf(initialMode)
        private set

    internal var systemDark: Boolean by mutableStateOf(systemInDarkTheme)

    /** Resolved scheme: explicit choice wins, otherwise the platform decides. */
    val isDark: Boolean
        get() = when (mode) {
            SakuThemeMode.System -> systemDark
            SakuThemeMode.Light -> false
            SakuThemeMode.Dark -> true
        }

    fun selectMode(mode: SakuThemeMode) {
        this.mode = mode
    }

    /** System → Light → Dark → System. */
    fun cycle() {
        val modes = SakuThemeMode.entries
        mode = modes[(mode.ordinal + 1) % modes.size]
    }
}

/**
 * Creates the appearance state and keeps it in sync with the platform setting.
 *
 * The state survives platform changes: only [SakuAppearanceState.systemDark] is updated, so an
 * explicit Light/Dark choice keeps winning.
 */
@Composable
fun rememberSakuAppearanceState(
    initialMode: SakuThemeMode = SakuThemeMode.System,
): SakuAppearanceState {
    val systemDark = isSystemInDarkTheme()
    val state = remember { SakuAppearanceState(initialMode, systemDark) }
    SideEffect { state.systemDark = systemDark }
    return state
}

/** Ambient appearance controller, provided by the app shell so any screen can offer a theme toggle. */
val LocalSakuAppearance = staticCompositionLocalOf<SakuAppearanceState?> { null }

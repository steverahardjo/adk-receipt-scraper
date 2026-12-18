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
import sjrah.saku.localization.SakuStrings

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
fun SakuThemeMode.localizedLabel(): String {
    val strings = SakuStrings.current.app
    return when (this) {
        SakuThemeMode.System -> strings.themeSystem
        SakuThemeMode.Light -> strings.themeLight
        SakuThemeMode.Dark -> strings.themeDark
    }
}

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
    initialColorwayId: String = SakuColorway.DefaultId,
) {
    var mode: SakuThemeMode by mutableStateOf(initialMode)
        private set

    /** The id the user picked; resolved against [colorways] on read. */
    var colorwayId: String by mutableStateOf(initialColorwayId)
        private set

    /** Colorways the loaded catalog offers; empty until the JSON files parse. */
    internal var colorways: List<SakuColorway> by mutableStateOf(emptyList())

    internal var systemDark: Boolean by mutableStateOf(systemInDarkTheme)

    /** Resolved scheme: explicit choice wins, otherwise the platform decides. */
    val isDark: Boolean
        get() = when (mode) {
            SakuThemeMode.System -> systemDark
            SakuThemeMode.Light -> false
            SakuThemeMode.Dark -> true
        }

    /** The loaded colorway for [colorwayId], or the built-in fallback while the catalog loads. */
    val colorway: SakuColorway
        get() = colorways.firstOrNull { it.id == colorwayId } ?: SakuColorway.Fallback

    /** What settings offers: the catalog when loaded, otherwise the single fallback. */
    val availableColorways: List<SakuColorway>
        get() = colorways.ifEmpty { listOf(SakuColorway.Fallback) }

    fun selectMode(mode: SakuThemeMode) {
        this.mode = mode
    }

    fun selectColorway(colorway: SakuColorway) {
        colorwayId = colorway.id
    }

    /** System → Light → Dark → System. */
    fun cycle() {
        val modes = SakuThemeMode.entries
        mode = modes[(mode.ordinal + 1) % modes.size]
    }
}

/**
 * Creates the appearance state and keeps it in sync with the platform setting and the loaded
 * colorway catalog.
 *
 * The state survives platform changes: only [SakuAppearanceState.systemDark] is updated, so an
 * explicit Light/Dark choice keeps winning.
 */
@Composable
fun rememberSakuAppearanceState(
    initialMode: SakuThemeMode = SakuThemeMode.System,
    initialColorwayId: String = SakuColorway.DefaultId,
    colorways: List<SakuColorway> = emptyList(),
): SakuAppearanceState {
    val systemDark = isSystemInDarkTheme()
    val state = remember { SakuAppearanceState(initialMode, systemDark, initialColorwayId) }
    SideEffect {
        state.systemDark = systemDark
        state.colorways = colorways
    }
    return state
}

/** Ambient appearance controller, provided by the app shell so any screen can offer a theme toggle. */
val LocalSakuAppearance = staticCompositionLocalOf<SakuAppearanceState?> { null }

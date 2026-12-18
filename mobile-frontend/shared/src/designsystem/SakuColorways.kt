package sjrah.saku.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import sjrah.saku.localization.SakuStrings

/**
 * The palettes the app can wear. Each choice carries a full light and dark scheme plus its semantic
 * financial colours, so switching a colorway never leaves one surface or one delta behind.
 */
enum class SakuColorway {
    /** The original Linear-inspired obsidian and indigo-violet look. */
    Indigo,

    /**
     * The Vampire colorway, imported from the VS Code "Vampire" theme (ebenjs): a Dracula-derived
     * night palette of slate-teal surfaces, icy cyan text and hot crimson accents.
     */
    Vampire,
}

/** The two colour schemes and semantic sets one [SakuColorway] resolves to. */
@Immutable
data class SakuColorwayPalette(
    val light: ColorScheme,
    val dark: ColorScheme,
    val lightSemantic: SakuSemanticColors,
    val darkSemantic: SakuSemanticColors,
)

val SakuColorway.palette: SakuColorwayPalette
    get() = when (this) {
        SakuColorway.Indigo -> IndigoColorwayPalette
        SakuColorway.Vampire -> VampireColorwayPalette
    }

@Composable
fun SakuColorway.localizedLabel(): String {
    val strings = SakuStrings.current.app
    return when (this) {
        SakuColorway.Indigo -> strings.colorwayIndigo
        SakuColorway.Vampire -> strings.colorwayVampire
    }
}

@Composable
fun SakuColorway.localizedVibe(): String {
    val strings = SakuStrings.current.app
    return when (this) {
        SakuColorway.Indigo -> strings.colorwayIndigoVibe
        SakuColorway.Vampire -> strings.colorwayVampireVibe
    }
}

internal val IndigoColorwayPalette = SakuColorwayPalette(
    light = SakuLightColorScheme,
    dark = SakuDarkColorScheme,
    lightSemantic = SakuLightSemanticColors,
    darkSemantic = SakuDarkSemanticColors,
)

/**
 * Palette source: `ebenjs/vampire-vscode-theme` (Dracula lineage).
 *
 * Editor background `#252C30`, sidebar `#263035`, activity `#344248`, foreground `#8BDEFF`,
 * accent `#FF3E6D`, plus Dracula's purple `#C792EA`, cyan `#89DDFF`, green `#50FA7B` and
 * yellow `#FFCB6B`. The surface ramp follows the same cool slate-teal family rather than neutral
 * grey, so the whole app reads as the theme rather than a recoloured accent.
 */
internal val VampireColorwayPalette = SakuColorwayPalette(
    light = lightColorScheme(
        primary = Color(0xFFA61E49),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFF3E6D),
        onPrimaryContainer = Color(0xFFFFFFFF),
        inversePrimary = Color(0xFFFFB1C8),
        secondary = Color(0xFF6B4A7A),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFEAD7F2),
        onSecondaryContainer = Color(0xFF3A1E4A),
        tertiary = Color(0xFF0E6A82),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFF89DDFF),
        onTertiaryContainer = Color(0xFF032B33),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF93000A),
        background = Color(0xFFFBF4F7),
        onBackground = Color(0xFF241A20),
        surface = Color(0xFFFBF4F7),
        onSurface = Color(0xFF241A20),
        surfaceBright = Color(0xFFFBF4F7),
        surfaceDim = Color(0xFFDDD0D5),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF6EBEF),
        surfaceContainer = Color(0xFFF0E3E8),
        surfaceContainerHigh = Color(0xFFEADBE1),
        surfaceContainerHighest = Color(0xFFE4D4DA),
        surfaceVariant = Color(0xFFEAD8DE),
        onSurfaceVariant = Color(0xFF57434A),
        outline = Color(0xFF897178),
        outlineVariant = Color(0xFFD7BFC6),
        inverseSurface = Color(0xFF392E33),
        inverseOnSurface = Color(0xFFFDEFF4),
        scrim = Color(0xFF000000),
    ),
    dark = darkColorScheme(
        primary = Color(0xFFFFB1C8),
        onPrimary = Color(0xFF5C0B27),
        primaryContainer = Color(0xFFFF3E6D),
        onPrimaryContainer = Color(0xFFFFF0F4),
        inversePrimary = Color(0xFFB31E48),
        secondary = Color(0xFFDDB9EC),
        onSecondary = Color(0xFF3A1E4A),
        secondaryContainer = Color(0xFF523264),
        onSecondaryContainer = Color(0xFFF0D7FA),
        tertiary = Color(0xFF89DDFF),
        onTertiary = Color(0xFF003543),
        tertiaryContainer = Color(0xFF1E5566),
        onTertiaryContainer = Color(0xFFD7F7FF),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = Color(0xFF1E2428),
        onBackground = Color(0xFFE0F2F7),
        surface = Color(0xFF1E2428),
        onSurface = Color(0xFFE0F2F7),
        surfaceBright = Color(0xFF39464C),
        surfaceDim = Color(0xFF1E2428),
        surfaceContainerLowest = Color(0xFF151A1D),
        surfaceContainerLow = Color(0xFF252C30),
        surfaceContainer = Color(0xFF2B3439),
        surfaceContainerHigh = Color(0xFF344248),
        surfaceContainerHighest = Color(0xFF3F4E55),
        surfaceVariant = Color(0xFF3F4E55),
        onSurfaceVariant = Color(0xFFA8C0C8),
        outline = Color(0xFF71878F),
        outlineVariant = Color(0xFF3F4E55),
        inverseSurface = Color(0xFFE0F2F7),
        inverseOnSurface = Color(0xFF1E2428),
        scrim = Color(0xFF000000),
    ),
    lightSemantic = SakuSemanticColors(
        success = Color(0xFF059669),
        onSuccess = Color(0xFFFFFFFF),
        successContainer = Color(0xFFD1FAE5),
        onSuccessContainer = Color(0xFF064E3B),
        warning = Color(0xFFF59E0B),
        onWarning = Color(0xFF1B1B22),
        warningContainer = Color(0xFFFEF3C7),
        onWarningContainer = Color(0xFF78350F),
        positive = Color(0xFF059669),
        negative = Color(0xFFBA1A1A),
        pending = Color(0xFFF59E0B),
    ),
    darkSemantic = SakuSemanticColors(
        success = Color(0xFF50FA7B),
        onSuccess = Color(0xFF052E1F),
        successContainer = Color(0xFF0E5C3A),
        onSuccessContainer = Color(0xFFA7F3D0),
        warning = Color(0xFFFFCB6B),
        onWarning = Color(0xFF482900),
        warningContainer = Color(0xFF5A3A00),
        onWarningContainer = Color(0xFFFFE0B2),
        positive = Color(0xFF50FA7B),
        negative = Color(0xFFFF5555),
        pending = Color(0xFFFFCB6B),
    ),
)

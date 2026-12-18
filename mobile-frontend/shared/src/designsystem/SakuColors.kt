package sjrah.saku.designsystem

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Raw Saku palette. Mirrors the `colors` block of `design/design-system.md`.
 *
 * Linear-inspired obsidian surfaces with an indigo-violet primary. Semantic hues are reserved for
 * financial deltas, budget thresholds and validation states — never for decoration.
 */
object SakuPalette {
    /** Indigo-violet primary container, the only accent colour used for affordances. */
    val Indigo = Color(0xFF5E6AD2)

    val Success = Color(0xFF10B981)
    val Warning = Color(0xFFF59E0B)

    /** Positive/negative financial deltas, one value per theme. */
    val PositiveLight = Color(0xFF059669)
    val PositiveDark = Color(0xFF34D399)

    // Obsidian surface ramp, darkest first.
    val ObsidianLowest = Color(0xFF0D0E14)
    val ObsidianBase = Color(0xFF121319)
    val ObsidianLow = Color(0xFF1B1B22)
    val ObsidianContainer = Color(0xFF1F1F26)
    val ObsidianHigh = Color(0xFF292930)
    val ObsidianHighest = Color(0xFF34343B)

    // Lavender-tinted light ramp, brightest first.
    val Porcelain = Color(0xFFFBF8FF)
    val PorcelainLow = Color(0xFFF5F2FC)
    val PorcelainContainer = Color(0xFFEFECF6)
}

/**
 * Semantic colours Material 3 has no slot for. Read through [SakuTheme.semantic].
 */
@Immutable
data class SakuSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    /** Emerald used for net-worth growth, positive returns and inflows. */
    val positive: Color,
    /** Coral used for overspending, losses and outflows. */
    val negative: Color,
    /** Amber used for scheduled or unsettled figures still waiting on a date. */
    val pending: Color,
)

internal val SakuLightSemanticColors = SakuSemanticColors(
    success = Color(0xFF059669),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFD1FAE5),
    onSuccessContainer = Color(0xFF064E3B),
    warning = Color(0xFFF59E0B),
    onWarning = Color(0xFF1B1B22),
    warningContainer = Color(0xFFFEF3C7),
    onWarningContainer = Color(0xFF78350F),
    positive = SakuPalette.PositiveLight,
    negative = Color(0xFFBA1A1A),
    pending = Color(0xFFF59E0B),
)

internal val SakuDarkSemanticColors = SakuSemanticColors(
    success = Color(0xFF34D399),
    onSuccess = Color(0xFF052E1F),
    successContainer = Color(0xFF064E3B),
    onSuccessContainer = Color(0xFFA7F3D0),
    warning = Color(0xFFFFB867),
    onWarning = Color(0xFF482900),
    warningContainer = Color(0xFF482900),
    onWarningContainer = Color(0xFFFFDCC0),
    positive = SakuPalette.PositiveDark,
    negative = Color(0xFFFFB4AB),
    pending = Color(0xFFFFB867),
)

internal val LocalSakuSemanticColors = staticCompositionLocalOf { SakuDarkSemanticColors }

/** Light scheme: lavender off-white, indigo-violet actions. */
val SakuLightColorScheme = lightColorScheme(
    primary = Color(0xFF4450B7),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF5E6AD2),
    onPrimaryContainer = Color(0xFFFDFAFF),
    inversePrimary = Color(0xFFBDC2FF),
    secondary = Color(0xFF575B84),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCBCEFE),
    onSecondaryContainer = Color(0xFF52577F),
    tertiary = Color(0xFF834F00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFA56500),
    onTertiaryContainer = Color(0xFFFFFAF8),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFFBF8FF),
    onBackground = Color(0xFF1B1B22),
    surface = Color(0xFFFBF8FF),
    onSurface = Color(0xFF1B1B22),
    surfaceBright = Color(0xFFFBF8FF),
    surfaceDim = Color(0xFFDBD9E2),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F2FC),
    surfaceContainer = Color(0xFFEFECF6),
    surfaceContainerHigh = Color(0xFFE9E7F0),
    surfaceContainerHighest = Color(0xFFE4E1EB),
    surfaceVariant = Color(0xFFE2E1F1),
    onSurfaceVariant = Color(0xFF454652),
    outline = Color(0xFF767684),
    outlineVariant = Color(0xFFC6C5D5),
    inverseSurface = Color(0xFF303037),
    inverseOnSurface = Color(0xFFF2EFF9),
    scrim = Color(0xFF000000),
)

/** Dark scheme: deep obsidian layers, indigo-violet primary. */
val SakuDarkColorScheme = darkColorScheme(
    primary = Color(0xFFBDC2FF),
    onPrimary = Color(0xFF121F8B),
    primaryContainer = Color(0xFF5E6AD2),
    onPrimaryContainer = Color(0xFFFDFAFF),
    inversePrimary = Color(0xFF4854BB),
    secondary = Color(0xFFC0C3F2),
    onSecondary = Color(0xFF292D53),
    secondaryContainer = Color(0xFF42466E),
    onSecondaryContainer = Color(0xFFB1B5E3),
    tertiary = Color(0xFFFFB867),
    onTertiary = Color(0xFF482900),
    tertiaryContainer = Color(0xFFA56500),
    onTertiaryContainer = Color(0xFFFFFAF8),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF121319),
    onBackground = Color(0xFFE4E1EB),
    surface = Color(0xFF121319),
    onSurface = Color(0xFFE4E1EB),
    surfaceBright = Color(0xFF393840),
    surfaceDim = Color(0xFF121319),
    surfaceContainerLowest = Color(0xFF0D0E14),
    surfaceContainerLow = Color(0xFF1B1B22),
    surfaceContainer = Color(0xFF1F1F26),
    surfaceContainerHigh = Color(0xFF292930),
    surfaceContainerHighest = Color(0xFF34343B),
    surfaceVariant = Color(0xFF454652),
    onSurfaceVariant = Color(0xFFC6C5D5),
    outline = Color(0xFF908F9E),
    outlineVariant = Color(0xFF454652),
    inverseSurface = Color(0xFFE4E1EB),
    inverseOnSurface = Color(0xFF303037),
    scrim = Color(0xFF000000),
)

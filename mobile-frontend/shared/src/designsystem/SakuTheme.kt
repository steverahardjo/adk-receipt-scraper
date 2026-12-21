package sjrah.saku.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember

/**
 * Applies the Saku design system: obsidian/indigo colour scheme, Space Grotesk + Geist + Space Mono
 * type scale, 4/8dp spacing, pocket-soft shapes and the 120/240ms motion scale.
 *
 * ```kotlin
 * SakuTheme {
 *     SakuButton(text = "Log expense", onClick = {})
 * }
 * ```
 */
@Composable
fun SakuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorway: SakuColorway = SakuColorway.Fallback,
    content: @Composable () -> Unit,
) {
    val palette = colorway.palette
    val colorScheme: ColorScheme = if (darkTheme) palette.dark else palette.light
    val semanticColors = if (darkTheme) palette.darkSemantic else palette.lightSemantic
    val spacing = remember { SakuSpacing() }
    val motion = remember { SakuMotion() }
    val typography = rememberSakuTypography()

    CompositionLocalProvider(
        LocalSakuSemanticColors provides semanticColors,
        LocalSakuSpacing provides spacing,
        LocalSakuMotion provides motion,
        LocalSakuTypography provides typography,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography.material,
            shapes = SakuMaterialShapes,
        ) {
            // Material 3 leaves LocalContentColor to `Surface`; Saku draws its own containers, so make
            // `onSurface` the ambient default and let text/icons inherit it.
            CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface, content = content)
        }
    }
}

/** Accessors for the design tokens, in the spirit of `MaterialTheme`. */
object SakuTheme {
    /** Material 3 colours, including the full obsidian surface ramp. */
    val colors: ColorScheme
        @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme

    /** Success/warning/semantic-delta colours Material 3 has no slot for. */
    val semantic: SakuSemanticColors
        @Composable @ReadOnlyComposable get() = LocalSakuSemanticColors.current

    /** 4/8dp spacing grid. */
    val spacing: SakuSpacing
        @Composable @ReadOnlyComposable get() = LocalSakuSpacing.current

    /** 120ms state changes, 240ms surface entrances. */
    val motion: SakuMotion
        @Composable @ReadOnlyComposable get() = LocalSakuMotion.current

    /** Shorthand for `typography.scale`. */
    val type: SakuTypeScale
        @Composable @ReadOnlyComposable get() = LocalSakuTypography.current.scale

    /** Ordered chart colours, shared by charts and callers that build slices by hand. */
    val chartPalette: List<androidx.compose.ui.graphics.Color>
        @Composable
        get() {
            val resolvedColors = SakuTheme.colors
            val resolvedSemantic = SakuTheme.semantic
            return remember(resolvedColors, resolvedSemantic) {
                listOf(
                    resolvedColors.primaryContainer,
                    resolvedColors.primary,
                    resolvedSemantic.success,
                    resolvedSemantic.warning,
                )
            }
        }
}

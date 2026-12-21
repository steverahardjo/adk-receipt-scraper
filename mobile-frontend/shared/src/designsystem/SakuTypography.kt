package sjrah.saku.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import sjrah.saku.resources.Res
import sjrah.saku.resources.geist_medium
import sjrah.saku.resources.geist_regular
import sjrah.saku.resources.geist_semibold
import sjrah.saku.resources.space_grotesk_bold
import sjrah.saku.resources.space_grotesk_medium
import sjrah.saku.resources.space_grotesk_regular
import sjrah.saku.resources.space_grotesk_semibold
import sjrah.saku.resources.space_mono_bold
import sjrah.saku.resources.space_mono_regular

/**
 * The complete Saku type scale from `design/design-system.md`.
 *
 * Three families, each with a job:
 * - **Space Grotesk** ([headline]) — display figures and headlines, geometric and architectural.
 * - **Geist** ([body]) — UI labels, transaction rows, chat responses.
 * - **Space Mono** [mono] — currency tickers, account codes and tabular deltas.
 *
 * Numeric styles must be rendered with tabular figures; use [TextStyle.tabularNumbers] or the
 * `SakuAmount` helpers rather than applying `fontFeatureSettings` by hand.
 */
@Immutable
data class SakuTypeScale(
    val headline: FontFamily,
    val body: FontFamily,
    val mono: FontFamily,
) {
    // display
    val displayLarge = TextStyle(
        fontFamily = headline,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.75).sp,
    )
    val displayLargeMobile = TextStyle(
        fontFamily = headline,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
    )

    // headline
    val headlineLarge = TextStyle(
        fontFamily = headline,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.35).sp,
    )
    val headlineMedium = TextStyle(
        fontFamily = headline,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.25).sp,
    )
    val headlineSmall = TextStyle(
        fontFamily = headline,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
    )

    // title
    val titleLarge = TextStyle(
        fontFamily = body,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.15).sp,
    )
    val titleMedium = TextStyle(
        fontFamily = body,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val titleSmall = TextStyle(
        fontFamily = body,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    )

    // body
    val bodyLarge = TextStyle(
        fontFamily = body,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
    )
    val bodyMedium = TextStyle(
        fontFamily = body,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
    )
    val bodySmall = TextStyle(
        fontFamily = body,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
    )

    // label
    val labelLarge = TextStyle(
        fontFamily = body,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp,
    )
    val labelMedium = TextStyle(
        fontFamily = body,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp,
    )
    val labelSmall = TextStyle(
        fontFamily = body,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.3.sp,
    )

    // mono
    val monoMedium = TextStyle(
        fontFamily = mono,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
    )
    val monoSmall = TextStyle(
        fontFamily = mono,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
    )

    /**
     * `mono-caption` — the vault register's micro-label: uppercase, tracked +1.2sp, always a label
     * for something else rather than a figure of its own. Stated as a token so the tracking is a
     * type decision at every call site instead of a nudge applied by hand.
     */
    val monoCaption = TextStyle(
        fontFamily = mono,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 1.2.sp,
    )

    /** Material 3 typography slots, derived from the Saku scale so Material widgets stay on-brand. */
    fun toMaterialTypography(): Typography = Typography(
        displayLarge = displayLarge,
        displayMedium = displayLargeMobile,
        displaySmall = headlineLarge,
        headlineLarge = headlineLarge,
        headlineMedium = headlineMedium,
        headlineSmall = headlineSmall,
        titleLarge = titleLarge,
        titleMedium = titleMedium,
        titleSmall = titleSmall,
        bodyLarge = bodyLarge,
        bodyMedium = bodyMedium,
        bodySmall = bodySmall,
        labelLarge = labelLarge,
        labelMedium = labelMedium,
        labelSmall = labelSmall,
    )
}

/** Semantic type scale plus the Material 3 [Typography] built from it. */
@Immutable
data class SakuTypography(
    val scale: SakuTypeScale,
    val material: Typography,
)

/** Tabular figures for every number in the UI: currency, deltas, percentages. */
fun TextStyle.tabularNumbers(): TextStyle = copy(fontFeatureSettings = "tnum")

/**
 * Font resources can only be loaded inside composition, so the families are assembled here and
 * memoised by [rememberSakuTypography].
 */
@Composable
private fun sakuFontFamilies(): Triple<FontFamily, FontFamily, FontFamily> {
    val headline = FontFamily(
        Font(Res.font.space_grotesk_regular, FontWeight.Normal, FontStyle.Normal),
        Font(Res.font.space_grotesk_medium, FontWeight.Medium, FontStyle.Normal),
        Font(Res.font.space_grotesk_semibold, FontWeight.SemiBold, FontStyle.Normal),
        Font(Res.font.space_grotesk_bold, FontWeight.Bold, FontStyle.Normal),
    )
    val body = FontFamily(
        Font(Res.font.geist_regular, FontWeight.Normal, FontStyle.Normal),
        Font(Res.font.geist_medium, FontWeight.Medium, FontStyle.Normal),
        Font(Res.font.geist_semibold, FontWeight.SemiBold, FontStyle.Normal),
    )
    val mono = FontFamily(
        // Space Mono ships regular + bold only; map both the regular and medium slots onto regular.
        Font(Res.font.space_mono_regular, FontWeight.Normal, FontStyle.Normal),
        Font(Res.font.space_mono_regular, FontWeight.Medium, FontStyle.Normal),
        Font(Res.font.space_mono_bold, FontWeight.Bold, FontStyle.Normal),
    )
    return Triple(headline, body, mono)
}

private class SakuTypographyCache {
    var typography: SakuTypography? = null
}

@Composable
fun rememberSakuTypography(): SakuTypography {
    // Bundled fonts never change for the process, so build the families once even when the theme
    // recomposes for a mode or colorway switch.
    val cache = remember { SakuTypographyCache() }
    return cache.typography ?: buildSakuTypography().also { cache.typography = it }
}

@Composable
private fun buildSakuTypography(): SakuTypography {
    val (headline, body, mono) = sakuFontFamilies()
    val scale = SakuTypeScale(headline = headline, body = body, mono = mono)
    return SakuTypography(scale = scale, material = scale.toMaterialTypography())
}

internal val LocalSakuTypography = staticCompositionLocalOf<SakuTypography> {
    error("SakuTypography not provided — wrap the content in SakuTheme { }")
}

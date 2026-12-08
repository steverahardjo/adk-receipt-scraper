package sjrah.saku.designsystem.components.charts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.VicoTheme
import sjrah.saku.designsystem.SakuTheme

/**
 * One labelled value in a [SakuBarChart] or [SakuLineChart].
 *
 * Charts take plain floats so they stay presentational: screens format currency, percentages and
 * date ranges themselves.
 */
@Immutable
data class SakuChartDatum(val label: String, val value: Float)

/** One segment of a [SakuDonutChart]. */
@Immutable
data class SakuChartSlice(
    val label: String,
    val value: Float,
    val color: Color,
)

/** One row of a [SakuChartLegend]. */
@Immutable
data class SakuChartLegendItem(
    val label: String,
    val value: String,
    val color: Color,
)

/**
 * Maps the Saku palette onto Vico's default chart theme.
 *
 * Charts always pass explicit fills and text components, so this mostly catches Vico widgets the
 * Saku components don't wrap (candlesticks, markers) and keeps stray defaults on-brand instead of
 * Vico's stock colours.
 */
@Composable
internal fun rememberSakuVicoTheme(): VicoTheme {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    return remember(colors, semantic) {
        VicoTheme(
            candlestickCartesianLayerColors = VicoTheme.CandlestickCartesianLayerColors(
                bullish = semantic.positive,
                neutral = colors.outline,
                bearish = semantic.negative,
            ),
            columnCartesianLayerColors = listOf(
                colors.primaryContainer,
                colors.primary,
                semantic.success,
                semantic.warning,
            ),
            lineCartesianLayerColors = listOf(colors.primaryContainer, colors.primary),
            pieChartColors = listOf(
                colors.primaryContainer,
                colors.primary,
                semantic.success,
                semantic.warning,
            ),
            lineColor = colors.outlineVariant,
            textColor = colors.onSurfaceVariant,
        )
    }
}

/** Wraps chart content in the Saku-flavoured [VicoTheme]. */
@Composable
internal fun SakuChartTheme(content: @Composable () -> Unit) {
    ProvideVicoTheme(rememberSakuVicoTheme(), content)
}

/** Screen-reader summary for a labelled series, e.g. `Mon 42, Tue 56`. */
internal fun List<SakuChartDatum>.spokenSummary(): String =
    joinToString(separator = ", ") { datum -> "${datum.label} ${datum.value.toInt()}" }

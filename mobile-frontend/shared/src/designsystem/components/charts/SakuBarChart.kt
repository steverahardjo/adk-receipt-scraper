package sjrah.saku.designsystem.components.charts

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.ColumnCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.data.columnModel
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Insets
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.domain.ChartPoint
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.fill

/**
 * `bar-chart` — a compact column chart for daily spend velocity and other short series.
 *
 * Reads as a row of quiet capsules, with one emphasised column (by default the latest) carrying the
 * accent. Values are plotted from zero, the vertical axis is omitted and the x labels sit under the
 * bars in Space Mono — matching the spending-velocity block in
 * `design/screens/budget_spending_analytics`.
 *
 * ```kotlin
 * SakuBarChart(
 *     data = listOf(ChartPoint("M", 42f), ChartPoint("T", 56f)),
 *     highlightIndex = 5,
 * )
 * ```
 *
 * @param data labelled values, one column per entry, drawn left to right.
 * @param highlightIndex index of the accent column, or `null` for a uniform series.
 * @param barWidth column width; Vico centres each column in its slot, so leave room for the label.
 * @param height total chart height including the x-label row.
 */
@Composable
fun SakuBarChart(
    data: List<ChartPoint>,
    modifier: Modifier = Modifier,
    highlightIndex: Int? = data.lastIndex,
    barWidth: Dp = 26.dp,
    barCornerRadius: Dp = 6.dp,
    height: Dp = 148.dp,
    barColor: Color = Color.Unspecified,
    highlightColor: Color = Color.Unspecified,
    contentDescription: String? = null,
) {
    if (data.isEmpty()) return

    val colors = SakuTheme.colors
    val type = SakuTheme.type
    val motion = SakuTheme.motion
    val quietColor = if (barColor == Color.Unspecified) colors.surfaceContainerHighest else barColor
    val accentColor = if (highlightColor == Color.Unspecified) colors.primaryContainer else highlightColor
    val description = contentDescription ?: SakuStrings.current.components.barChartPrefix.fill(data.spokenSummary())
    val modelProducer = remember { CartesianChartModelProducer() }
    val values = remember(data) { data.map { it.value } }

    LaunchedEffect(modelProducer, values) {
        modelProducer.runTransaction {
            columnModel { series(values) }
        }
    }

    SakuChartTheme {
        val quietColumn = rememberLineComponent(
            fill = Fill(quietColor),
            thickness = barWidth,
            shape = RoundedCornerShape(barCornerRadius),
        )
        val accentColumn = rememberLineComponent(
            fill = Fill(accentColor),
            thickness = barWidth,
            shape = RoundedCornerShape(barCornerRadius),
        )
        val columnProvider = remember(quietColumn, accentColumn, highlightIndex) {
            object : ColumnCartesianLayer.ColumnProvider {
                override fun getColumn(
                    entry: ColumnCartesianLayerModel.Entry,
                    extraStore: ExtraStore,
                ) = if (entry.x.toInt() == highlightIndex) accentColumn else quietColumn

                override fun getWidestSeriesColumn(
                    seriesKey: Any,
                    seriesIndex: Int,
                    extraStore: ExtraStore,
                ) = accentColumn
            }
        }
        val xLabels = rememberAxisLabelComponent(
            style = type.monoSmall.copy(color = colors.onSurfaceVariant),
            margins = Insets(horizontal = 2.dp, vertical = 6.dp),
            padding = Insets.Zero,
        )
        val xFormatter = remember(data) {
            CartesianValueFormatter { _, value, _ ->
                data[value.toInt().coerceIn(data.indices)].label
            }
        }
        val chart = rememberCartesianChart(
            rememberColumnCartesianLayer(
                columnProvider = columnProvider,
                rangeProvider = remember { CartesianLayerRangeProvider.fixed(minY = 0.0) },
            ),
            bottomAxis = HorizontalAxis.rememberBottom(
                line = null,
                label = xLabels,
                tick = null,
                guideline = null,
                itemPlacer = remember { HorizontalAxis.ItemPlacer.aligned() },
                valueFormatter = xFormatter,
            ),
            getXStep = { _, _, _ -> 1.0 },
        )
        val animationSpec = remember(motion) {
            tween<Float>(motion.surfaceEnterDurationMillis, easing = motion.surfaceEnterEasing)
        }

        CartesianChartHost(
            chart = chart,
            modelProducer = modelProducer,
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .semantics(mergeDescendants = true) { this.contentDescription = description },
            scrollState = rememberVicoScrollState(scrollEnabled = false),
            animationSpec = animationSpec,
            initialAnimationSpec = animationSpec,
        )
    }
}

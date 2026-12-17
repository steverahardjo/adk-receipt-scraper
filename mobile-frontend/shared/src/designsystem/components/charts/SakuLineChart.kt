package sjrah.saku.designsystem.components.charts

import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisGuidelineComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.LineCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.layer.CartesianLayerPadding
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.common.DashedShape
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Insets
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import kotlin.math.roundToInt
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.domain.ChartPoint
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.fill

/** Horizontal breathing room between the plot and the chart edges; the scrub mapping shares it. */
private val PlotInset = 6.dp

/** The vertical extent of a series, derived once from its data and range mode. */
private class LineChartBounds(
    val span: Float,
    val rangeProvider: CartesianLayerRangeProvider,
)

/**
 * `line-chart` — a trend line over dashed horizontal gridlines.
 *
 * The design's six-month spend trend: an indigo polyline, dot markers on every point and an
 * emphasised final point in the positive (emerald) hue. The vertical axis is label-less — gridlines
 * only — so the line carries the story, and the value range is padded to the data instead of
 * starting at zero, which would flatten the shape.
 *
 * Pass [onScrub] to let a finger walk the line instead: the caller moves [highlightIndex] to the
 * reported index, so the accent point follows the finger and reads as a cursor.
 *
 * ```kotlin
 * SakuLineChart(
 *     data = months.map { ChartPoint(it.label, it.spend) },
 *     highlightIndex = months.lastIndex,
 * )
 * ```
 *
 * @param data labelled values, evenly spaced left to right.
 * @param highlightIndex index of the accent marker, or `null` for uniform markers.
 * @param showGrid draws three dashed horizontal guidelines when true.
 * @param height total chart height including the x-label row.
 * @param onScrub when set, dragging across the chart reports the index under the finger, and `null`
 *   once the finger lifts. Move [highlightIndex] to that index and the accent point becomes the scrub
 *   cursor, so the chart never has to guess the pixel the line passes through. `null` (the default)
 *   keeps the chart read-only.
 * @param tightRange fits the vertical range to the data's own spread instead of holding a floor of a
 *   fifth of the peak. Use it for series that do not start near zero, such as a net-worth balance.
 */
@Composable
fun SakuLineChart(
    data: List<ChartPoint>,
    modifier: Modifier = Modifier,
    lineColor: Color = Color.Unspecified,
    highlightIndex: Int? = data.lastIndex,
    highlightColor: Color = Color.Unspecified,
    showGrid: Boolean = true,
    height: Dp = 148.dp,
    contentDescription: String? = null,
    onScrub: ((Int?) -> Unit)? = null,
    tightRange: Boolean = false,
) {
    if (data.isEmpty()) return

    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val type = SakuTheme.type
    val motion = SakuTheme.motion
    val strokeColor = if (lineColor == Color.Unspecified) colors.primaryContainer else lineColor
    val accentColor = if (highlightColor == Color.Unspecified) semantic.positive else highlightColor
    val gridColor = colors.outlineVariant.copy(alpha = 0.45f)
    val description = contentDescription ?: SakuStrings.current.components.lineChartPrefix.fill(data.spokenSummary())
    val modelProducer = remember { CartesianChartModelProducer() }
    val values = remember(data) { data.map { it.value } }

    LaunchedEffect(modelProducer, values) {
        modelProducer.runTransaction {
            lineModel { series(values) }
        }
    }

    SakuChartTheme {
        val normalPointComponent = rememberShapeComponent(fill = Fill(strokeColor), shape = CircleShape)
        val accentPointComponent = rememberShapeComponent(fill = Fill(accentColor), shape = CircleShape)
        val normalPoint = remember(normalPointComponent) {
            LineCartesianLayer.Point(normalPointComponent, size = 6.dp)
        }
        val accentPoint = remember(accentPointComponent) {
            LineCartesianLayer.Point(accentPointComponent, size = 7.dp)
        }
        val pointProvider = remember(normalPoint, accentPoint, highlightIndex) {
            object : LineCartesianLayer.PointProvider {
                override fun getPoint(
                    entry: LineCartesianLayerModel.Entry,
                    extraStore: ExtraStore,
                ): LineCartesianLayer.Point =
                    if (entry.x.toInt() == highlightIndex) accentPoint else normalPoint

                override fun getLargestPoint(extraStore: ExtraStore) = accentPoint
            }
        }
        val line = LineCartesianLayer.Companion.rememberLine(
            fill = LineCartesianLayer.LineFill.single(Fill(strokeColor)),
            stroke = LineCartesianLayer.LineStroke.Continuous(
                thickness = 2.5.dp,
                cap = StrokeCap.Round,
            ),
            pointProvider = pointProvider,
            interpolator = LineCartesianLayer.Interpolator.Sharp,
        )
        val guideline = rememberAxisGuidelineComponent(
            fill = Fill(gridColor),
            thickness = 1.dp,
            shape = DashedShape(dashLength = 3.dp, gapLength = 3.dp),
        )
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
        val bounds = remember(data, tightRange) {
            val minValue = data.minOf { it.value }
            val maxValue = data.maxOf { it.value }
            val spread = maxValue - minValue
            // A spend series runs from near zero, so a floor of a fifth of its peak keeps the line
            // from filling the plot with noise. A net-worth series never comes near zero, and that
            // same floor would flatten it into a straight line; tightRange drops the floor.
            val span = if (tightRange) {
                spread.coerceAtLeast(maxValue * 0.01f).coerceAtLeast(1f)
            } else {
                spread.coerceAtLeast(maxValue * 0.2f).coerceAtLeast(1f)
            }
            LineChartBounds(
                span = span,
                rangeProvider = CartesianLayerRangeProvider.fixed(
                    minY = (minValue - span * 0.3f).toDouble(),
                    maxY = (maxValue + span * 0.3f).toDouble(),
                ),
            )
        }
        val rangeProvider = bounds.rangeProvider
        val gridStep = remember(bounds.span) { (bounds.span / 2f).toDouble() }
        val chart = rememberCartesianChart(
            rememberLineCartesianLayer(
                lineProvider = remember(line) { LineCartesianLayer.LineProvider.series(line) },
                rangeProvider = rangeProvider,
            ),
            startAxis = if (showGrid) {
                VerticalAxis.rememberStart(
                    line = null,
                    label = null,
                    tick = null,
                    guideline = guideline,
                    itemPlacer = remember(gridStep) {
                        VerticalAxis.ItemPlacer.step(step = { gridStep })
                    },
                )
            } else {
                null
            },
            bottomAxis = HorizontalAxis.rememberBottom(
                line = null,
                label = xLabels,
                tick = null,
                guideline = null,
                itemPlacer = remember { HorizontalAxis.ItemPlacer.aligned() },
                valueFormatter = xFormatter,
            ),
            layerPadding = { CartesianLayerPadding(scalableStart = PlotInset, scalableEnd = PlotInset) },
            getXStep = { _, _, _ -> 1.0 },
        )
        val animationSpec = remember(motion) {
            tween<Float>(motion.surfaceEnterDurationMillis, easing = motion.surfaceEnterEasing)
        }

        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .semantics(mergeDescendants = true) { this.contentDescription = description },
        ) {
            CartesianChartHost(
                chart = chart,
                modelProducer = modelProducer,
                modifier = Modifier.fillMaxSize(),
                scrollState = rememberVicoScrollState(scrollEnabled = false),
                animationSpec = animationSpec,
                initialAnimationSpec = animationSpec,
            )

            if (onScrub != null) {
                // The chart itself does not take touches (scrolling is off), so the scrub layer owns
                // the horizontal drag and reports which point the finger is nearest to.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .pointerInput(data, onScrub) {
                            val insets = PlotInset.toPx()
                            val span = (size.width - insets * 2).coerceAtLeast(1f)
                            fun indexAt(x: Float): Int {
                                val fraction = ((x - insets) / span).coerceIn(0f, 1f)
                                return (fraction * data.lastIndex).roundToInt()
                            }

                            detectDragGestures(
                                onDragStart = { offset -> onScrub(indexAt(offset.x)) },
                                onDragEnd = { onScrub(null) },
                                onDragCancel = { onScrub(null) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    onScrub(indexAt(change.position.x))
                                },
                            )
                        },
                )
            }
        }
    }
}

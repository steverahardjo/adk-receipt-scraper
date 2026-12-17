package sjrah.saku.designsystem.components.charts

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.pie.PieChart
import com.patrykandpatrick.vico.compose.pie.PieChartHost
import com.patrykandpatrick.vico.compose.pie.PieSize
import com.patrykandpatrick.vico.compose.pie.data.PieChartModelProducer
import com.patrykandpatrick.vico.compose.pie.data.pieModel
import com.patrykandpatrick.vico.compose.pie.rememberPieChart
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.fill

/**
 * `donut-chart` — the category-breakdown ring from `design/screens/budget_spending_analytics`.
 *
 * A quiet track ring sits under the coloured slices, the slices are separated by [sliceSpacing] and
 * the middle stays free for a total. Pair it with [SakuChartLegend] to reproduce the design's
 * donut-plus-legend row.
 *
 * ```kotlin
 * SakuDonutChart(
 *     slices = categories.map { SakuChartSlice(it.label, it.spend, it.color) },
 * ) {
 *     SakuMono("$2.2k")
 *     SakuLabel("Total", level = LabelLevel.Small)
 * }
 * ```
 *
 * @param slices categories; [SakuChartSlice.value] must be non-negative. Zero-value slices are
 *   skipped so legend entries for unused categories don't produce hairline slivers.
 * @param diameter outer diameter of the ring.
 * @param ringThickness thickness of the coloured band.
 * @param sliceSpacing gap between neighbouring slices.
 * @param trackColor ring drawn beneath the slices; defaults to `surfaceContainerHighest`.
 * @param center content drawn in the hole (total and caption, typically).
 */
@Composable
fun SakuDonutChart(
    slices: List<SakuChartSlice>,
    modifier: Modifier = Modifier,
    diameter: Dp = 128.dp,
    ringThickness: Dp = 16.dp,
    sliceSpacing: Dp = 2.dp,
    trackColor: Color = Color.Unspecified,
    startAngle: Float = -90f,
    contentDescription: String? = null,
    center: @Composable BoxScope.() -> Unit = {},
) {
    val colors = SakuTheme.colors
    val motion = SakuTheme.motion
    val visibleSlices = remember(slices) { slices.filter { it.value > 0f } }
    val track = if (trackColor == Color.Unspecified) colors.surfaceContainerHighest else trackColor
    val description = contentDescription ?: SakuStrings.current.components.donutChartPrefix.fill(
        visibleSlices.joinToString(separator = ", ") { slice -> "${slice.label} ${slice.value.toInt()}" },
    )
    val modelProducer = remember { PieChartModelProducer() }

    LaunchedEffect(modelProducer, visibleSlices) {
        modelProducer.runTransaction {
            pieModel { series(visibleSlices.map { it.value }) }
        }
    }

    SakuChartTheme {
        val sliceProvider = remember(visibleSlices) {
            PieChart.SliceProvider.series(
                visibleSlices.map { slice -> PieChart.Slice(fill = Fill(slice.color)) },
            )
        }
        val chart = rememberPieChart(
            sliceProvider = sliceProvider,
            spacing = sliceSpacing,
            outerSize = PieSize.Outer.Fill,
            innerSize = PieSize.Inner.fixed(diameter - ringThickness * 2),
            startAngle = startAngle,
        )
        val animationSpec = remember(motion) {
            tween<Float>(motion.surfaceEnterDurationMillis, easing = motion.surfaceEnterEasing)
        }

        Box(
            modifier = modifier
                .size(diameter)
                .drawBehind {
                    val thickness = ringThickness.toPx()
                    drawCircle(
                        color = track,
                        radius = (size.minDimension - thickness) / 2f,
                        style = Stroke(width = thickness),
                    )
                }
                .semantics(mergeDescendants = true) { this.contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            if (visibleSlices.isNotEmpty()) {
                PieChartHost(
                    chart = chart,
                    modelProducer = modelProducer,
                    modifier = Modifier.fillMaxSize(),
                    animationSpec = animationSpec,
                    chartAreaHeight = diameter,
                )
            }
            Box(
                modifier = Modifier.matchParentSize(),
                contentAlignment = Alignment.Center,
                content = { center() },
            )
        }
    }
}

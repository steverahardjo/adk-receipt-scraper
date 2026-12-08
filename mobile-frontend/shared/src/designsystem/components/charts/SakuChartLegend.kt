package sjrah.saku.designsystem.components.charts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono

/**
 * The legend rows that sit beside a [SakuDonutChart]: a colour dot, the category name and a
 * right-aligned tabular value.
 *
 * Legends are composed rather than baked into the chart so screens can lay them out beside the
 * donut, drop them below it on narrow widths, or swap in percentages.
 *
 * ```kotlin
 * SakuChartLegend(
 *     items = categories.map {
 *         SakuChartLegendItem(it.label, "${it.share}%", it.color)
 *     },
 * )
 * ```
 */
@Composable
fun SakuChartLegend(
    items: List<SakuChartLegendItem>,
    modifier: Modifier = Modifier,
    dotSize: Dp = 8.dp,
    itemSpacing: Dp = 8.dp,
    labelColor: Color = Color.Unspecified,
    valueColor: Color = Color.Unspecified,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val labelTint = if (labelColor == Color.Unspecified) colors.onSurface else labelColor
    val valueTint = if (valueColor == Color.Unspecified) colors.onSurfaceVariant else valueColor

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(itemSpacing),
    ) {
        items.forEach { item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs + 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(dotSize)
                            .clip(CircleShape)
                            .background(item.color),
                    )
                    SakuLabel(
                        text = item.label,
                        level = LabelLevel.Medium,
                        color = labelTint,
                        maxLines = 1,
                    )
                }
                SakuMono(
                    text = item.value,
                    level = MonoLevel.Small,
                    color = valueTint,
                    maxLines = 1,
                )
            }
        }
    }
}

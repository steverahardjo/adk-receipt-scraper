package sjrah.saku.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.charts.SakuBarChart
import sjrah.saku.designsystem.components.charts.SakuChartDatum
import sjrah.saku.designsystem.components.charts.SakuChartLegend
import sjrah.saku.designsystem.components.charts.SakuChartLegendItem
import sjrah.saku.designsystem.components.charts.SakuChartSlice
import sjrah.saku.designsystem.components.charts.SakuDonutChart

/** One ranked row in [SakuSpendStats]: who took the money, how often, how much, what share. */
data class SakuMerchantSpend(
    val name: String,
    val countLabel: String,
    val amountLabel: String,
    val share: Float,
)

/**
 * The body of the spend-stats sheet: where the money went, ranked, described and never editable.
 *
 * All props are already formatted — the sheet is a report, so currency, counts and the period caption
 * are composed by the caller and this component only lays them out. Sections with nothing to show are
 * omitted rather than rendered empty.
 *
 * @param summaryLabel the middle of the header line, e.g. `6 days · $68/day`.
 * @param biggestDayLabel the quietly proud line under it, e.g. `biggest day · Thu 11 · $132.00`.
 * @param merchants ranked rows, longest share last; the rail under each is [share] of the leader.
 * @param slices the category donut, in share order.
 * @param rhythm spend per weekday, `Mon`…`Sun`.
 */
@Composable
fun SakuSpendStats(
    periodLabel: String,
    totalLabel: String,
    summaryLabel: String,
    biggestDayLabel: String,
    modifier: Modifier = Modifier,
    merchants: List<SakuMerchantSpend> = emptyList(),
    slices: List<SakuChartSlice> = emptyList(),
    rhythm: List<SakuChartDatum> = emptyList(),
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SakuTitle(text = "Where you spend", level = TitleLevel.Large)
                SakuMono(
                    text = periodLabel,
                    level = MonoLevel.Small,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            SakuDisplay(text = totalLabel)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                SakuMono(
                    text = summaryLabel,
                    level = MonoLevel.Small,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                SakuMono(
                    text = biggestDayLabel,
                    level = MonoLevel.Small,
                    color = SakuTheme.semantic.positive,
                    maxLines = 1,
                )
            }
        }

        if (merchants.isNotEmpty()) {
            StatsSection(title = "Top merchants") {
                merchants.forEachIndexed { index, merchant ->
                    MerchantRow(rank = index + 1, merchant = merchant)
                }
            }
        }

        if (slices.isNotEmpty()) {
            StatsSection(title = "By pocket") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SakuDonutChart(
                        slices = slices,
                        diameter = 104.dp,
                        ringThickness = 15.dp,
                        contentDescription = slices.joinToString(prefix = "Spend by pocket: ") {
                            "${it.label} ${it.value.toInt()}%"
                        },
                    )
                    SakuChartLegend(
                        items = slices.map { slice ->
                            SakuChartLegendItem(
                                label = slice.label,
                                value = "${slice.value.toInt()}%",
                                color = slice.color,
                            )
                        },
                        labelColor = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (rhythm.isNotEmpty()) {
            StatsSection(title = "When") {
                SakuBarChart(data = rhythm, highlightIndex = rhythm.indices.maxByOrNull { rhythm[it].value })
            }
        }
    }
}

/** A titled block inside the stats sheet: uppercase mono caption, hairline, content. */
@Composable
private fun StatsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.outlineVariant),
        )
        SakuMono(
            text = title.uppercase(),
            level = MonoLevel.Small,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
        content()
    }
}

/** `1  Whole Foods        3×  $184.20` with a share rail under it. */
@Composable
private fun MerchantRow(rank: Int, merchant: SakuMerchantSpend) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = spacing.xs),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuMono(
                text = rank.toString(),
                level = MonoLevel.Small,
                color = colors.primary,
                maxLines = 1,
            )
            SakuLabel(
                text = merchant.name,
                level = LabelLevel.Large,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            SakuMono(
                text = merchant.countLabel,
                level = MonoLevel.Small,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
            SakuMono(
                text = merchant.amountLabel,
                level = MonoLevel.Small,
                color = colors.onSurface,
                maxLines = 1,
            )
        }
        SakuProgressBar(
            progress = merchant.share,
            height = 4.dp,
            trackColor = colors.surfaceContainerHighest,
        )
    }
}

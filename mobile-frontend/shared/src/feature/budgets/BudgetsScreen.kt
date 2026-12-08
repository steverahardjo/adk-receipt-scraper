package sjrah.saku.feature.budgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuDeltaBadge
import sjrah.saku.designsystem.components.SakuDisplay
import sjrah.saku.designsystem.components.SakuFloatingHeader
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuIconTile
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuProgressBar
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuThemeToggle
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.designsystem.components.charts.SakuBarChart
import sjrah.saku.designsystem.components.charts.SakuChartDatum
import sjrah.saku.designsystem.components.charts.SakuChartLegend
import sjrah.saku.designsystem.components.charts.SakuChartLegendItem
import sjrah.saku.designsystem.components.charts.SakuChartSlice
import sjrah.saku.designsystem.components.charts.SakuDonutChart
import sjrah.saku.designsystem.components.charts.SakuLineChart
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Budgets & spending analytics (design: `design/screens/budget_spending_analytics`).
 *
 * The story runs top to bottom: the month's spend against its cap, how that spend arrived
 * (daily velocity), how the year is trending, where the money went, then the per-pocket caps
 * themselves. *Edit caps* turns the pocket list into a stepper in place — the progress bars animate
 * to the new ratio on the design system's surface-enter curve, so a cap edit reads as a slide
 * rather than a jump.
 *
 * Figures are still sample data; the shape mirrors what the domain layer will hand over (a period
 * snapshot plus per-pocket caps).
 */
@Composable
fun BudgetsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing

    var period by remember { mutableStateOf(BudgetPeriod.December) }
    var editingCaps by remember { mutableStateOf(false) }
    // Cap edits are kept per period, so flipping back to November shows November's caps again.
    val capOverrides = remember { mutableStateMapOf<String, Int>() }

    val snapshot = remember(period) { snapshotFor(period) }
    val overallCap = capOverrides[capKey(period, OverallCapKey)] ?: snapshot.cap
    val remaining = overallCap - snapshot.spent
    val overallProgress = snapshot.spent.toFloat() / overallCap

    val slices = remember(snapshot, colors, semantic) {
        val palette = listOf(
            colors.primaryContainer,
            colors.primary,
            semantic.success,
            semantic.warning,
        )
        snapshot.categories.mapIndexed { index, category ->
            SakuChartSlice(
                label = category.label,
                value = category.percent,
                color = palette[index % palette.size],
            )
        }
    }
    val legend = remember(slices) {
        slices.map { slice ->
            SakuChartLegendItem(
                label = slice.label,
                value = "${slice.value.roundToInt()}%",
                color = slice.color,
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface),
    ) {
        SakuFloatingHeader(
            title = "Saku",
            subtitle = "Budget & spending",
            onBack = onBack,
            modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = spacing.sm),
            actions = {
                SakuThemeToggle()
                SakuIconButton(
                    icon = SakuIcons.Notifications,
                    contentDescription = "Open notifications",
                    onClick = {},
                )
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.pageMargin)
                .padding(top = spacing.lg, bottom = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.section),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                BudgetPeriod.entries.forEach { option ->
                    SakuChip(
                        text = option.label,
                        variant = SakuChipVariant.Filter,
                        selected = period == option,
                        onClick = { period = option },
                    )
                }
            }

            SakuCard(variant = SakuCardVariant.Action) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            SakuLabel(
                                text = "Spent in ${period.label}",
                                level = LabelLevel.Medium,
                                color = colors.onSurfaceVariant,
                            )
                            SakuDisplay(text = formatUsd(snapshot.spent))
                        }
                        SakuDeltaBadge(
                            text = snapshot.deltaLabel,
                            positive = snapshot.deltaPositive,
                            containerColor = colors.surfaceContainer,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SakuLabel(
                                text = "${(overallProgress * 100).roundToInt()}% of " +
                                    "${formatUsd(overallCap, compact = true)} cap",
                                level = LabelLevel.Medium,
                                numeric = true,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            SakuMono(
                                text = "${formatUsd(remaining)} left",
                                level = MonoLevel.Small,
                                color = if (remaining < 0) semantic.negative else colors.onSurface,
                                maxLines = 1,
                            )
                        }
                        SakuProgressBar(
                            progress = overallProgress,
                            color = if (overallProgress >= 1f) semantic.negative else colors.primaryContainer,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        Divider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SakuLabel(
                                text = "Daily spend velocity",
                                level = LabelLevel.Medium,
                                color = colors.onSurfaceVariant,
                            )
                            SakuMono(
                                text = "Avg \$${snapshot.averagePerDay}/day",
                                level = MonoLevel.Small,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        SakuBarChart(
                            data = snapshot.dailySpend,
                            highlightIndex = snapshot.dailySpend.lastIndex - 1,
                        )
                    }
                }
            }

            SakuCard(variant = SakuCardVariant.Action) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SakuTitle(
                            text = "6-month spend trend",
                            level = TitleLevel.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        SakuMono(
                            text = snapshot.trendLabel,
                            level = MonoLevel.Small,
                            color = if (snapshot.trendPositive) semantic.positive else semantic.negative,
                            maxLines = 1,
                        )
                    }
                    SakuLineChart(data = snapshot.trend)
                }
            }

            SakuCard(variant = SakuCardVariant.Action) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SakuTitle(text = "Category breakdown", level = TitleLevel.Medium)
                        SakuMono(
                            text = "${slices.size} pockets",
                            level = MonoLevel.Small,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SakuDonutChart(
                            slices = slices,
                            diameter = 120.dp,
                            ringThickness = 16.dp,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                SakuMono(text = snapshot.spentShort, level = MonoLevel.Medium)
                                SakuLabel(
                                    text = "Total",
                                    level = LabelLevel.Small,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                        SakuChartLegend(
                            items = legend,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                SakuSectionHeader(title = "Pocket budgets") {
                    SakuChip(
                        text = if (editingCaps) "Done" else "Edit caps",
                        variant = SakuChipVariant.Filter,
                        selected = editingCaps,
                        leadingIcon = if (editingCaps) SakuIcons.Check else SakuIcons.Tune,
                        onClick = { editingCaps = !editingCaps },
                    )
                }

                snapshot.pockets.forEach { pocket ->
                    val key = capKey(period, pocket.name)
                    val cap = capOverrides[key] ?: pocket.cap
                    val ratio = pocket.spent.toFloat() / cap
                    PocketBudgetCard(
                        pocket = pocket,
                        cap = cap,
                        ratio = ratio,
                        editing = editingCaps,
                        onCapChange = { cents ->
                            capOverrides[key] = (cap + cents).coerceAtLeast(MinimumCapCents)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PocketBudgetCard(
    pocket: PocketBudget,
    cap: Int,
    ratio: Float,
    editing: Boolean,
    onCapChange: (Int) -> Unit,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing

    // Emerald for headroom, amber once the pocket is nearly spent, coral when it is over.
    val nearCap = ratio >= NearCapThreshold
    val overCap = ratio >= 1f
    val accent = when {
        overCap -> semantic.negative
        nearCap -> semantic.warning
        else -> colors.primary
    }
    val fill = when {
        overCap || nearCap -> accent
        else -> colors.primaryContainer
    }
    val status = when {
        overCap -> "${formatUsd(pocket.spent - cap)} over cap"
        nearCap -> "${(ratio * 100).roundToInt()}% of monthly cap"
        else -> "${formatUsd(cap - pocket.spent)} left"
    }

    SakuCard(
        variant = SakuCardVariant.Action,
        contentPadding = PaddingValues(spacing.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SakuIconTile(
                    icon = pocket.icon,
                    contentDescription = null,
                    containerColor = colors.surfaceContainer,
                    contentColor = accent,
                    size = 36.dp,
                    iconSize = 18.dp,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    SakuTitle(text = pocket.name, level = TitleLevel.Medium, maxLines = 1)
                    SakuLabel(
                        text = status,
                        level = LabelLevel.Medium,
                        numeric = true,
                        color = if (overCap || nearCap) accent else colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                SakuMono(
                    text = "${formatUsd(pocket.spent, compact = true)} / " +
                        formatUsd(cap, compact = true),
                    level = MonoLevel.Medium,
                    maxLines = 1,
                )
            }

            SakuProgressBar(
                progress = ratio,
                color = fill,
                height = 6.dp,
            )

            if (editing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SakuLabel(
                        text = "Monthly cap",
                        level = LabelLevel.Medium,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.weight(1f))
                    SakuChip(
                        text = "-\$25",
                        onClick = { onCapChange(-CapStepCents) },
                    )
                    SakuChip(
                        text = "+\$25",
                        onClick = { onCapChange(CapStepCents) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Divider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(SakuTheme.colors.outlineVariant),
    )
}

/** The period chips: a single month, or the whole quarter. */
private enum class BudgetPeriod(val label: String) {
    December("December"),
    November("November"),
    Q4("Q4 2026"),
}

private data class CategoryShare(val label: String, val percent: Float)

private data class PocketBudget(
    val name: String,
    val icon: ImageVector,
    val spent: Int,
    val cap: Int,
)

private data class BudgetSnapshot(
    /** All amounts in cents. */
    val spent: Int,
    val cap: Int,
    val deltaLabel: String,
    val deltaPositive: Boolean,
    val averagePerDay: Int,
    val dailySpend: List<SakuChartDatum>,
    val trend: List<SakuChartDatum>,
    val trendLabel: String,
    val trendPositive: Boolean,
    val categories: List<CategoryShare>,
    val pockets: List<PocketBudget>,
) {
    /** Compact total for the donut hole: `$2.2k`, `$6.6k`. */
    val spentShort: String
        get() = if (spent >= 100_000) "\$${compactThousands(spent)}k" else formatUsd(spent, compact = true)
}

private const val OverallCapKey = "overall"
private const val NearCapThreshold = 0.9f
private const val CapStepCents = 2_500
private const val MinimumCapCents = 2_500

private fun capKey(period: BudgetPeriod, name: String) = "${period.name}:$name"

/**
 * Grouped `$2,210.00` formatting; cents in, presentation out.
 *
 * @param compact drops a zero cent part, so caps and `spent / cap` pairs stay on one line:
 *   `$412 / $500` instead of `$412.00 / $500.00`.
 */
private fun formatUsd(cents: Int, compact: Boolean = false): String {
    val sign = if (cents < 0) "-" else ""
    val absolute = abs(cents)
    val dollars = (absolute / 100).toString()
        .reversed()
        .chunked(3)
        .joinToString(",")
        .reversed()
    val remainder = absolute % 100
    if (compact && remainder == 0) return "$sign\$$dollars"
    return "$sign\$$dollars.${remainder.toString().padStart(2, '0')}"
}

/** `221000` → `2.2`: one decimal below 10k, whole thousands above, for chart centres. */
private fun compactThousands(cents: Int): String {
    val thousands = cents / 100_000f
    return if (thousands < 10f) {
        val rounded = (thousands * 10).roundToInt()
        if (rounded % 10 == 0) "${rounded / 10}" else "${rounded / 10}.${rounded % 10}"
    } else {
        thousands.roundToInt().toString()
    }
}

private fun snapshotFor(period: BudgetPeriod): BudgetSnapshot = when (period) {
    BudgetPeriod.December -> BudgetSnapshot(
        spent = 221_000,
        cap = 300_000,
        deltaLabel = "-14% vs avg",
        deltaPositive = true,
        averagePerDay = 73,
        dailySpend = listOf(
            SakuChartDatum("M", 40f),
            SakuChartDatum("T", 56f),
            SakuChartDatum("W", 32f),
            SakuChartDatum("T", 64f),
            SakuChartDatum("F", 48f),
            SakuChartDatum("S", 80f),
            SakuChartDatum("S", 24f),
        ),
        trend = listOf(
            SakuChartDatum("Jul", 2290f),
            SakuChartDatum("Aug", 2180f),
            SakuChartDatum("Sep", 2420f),
            SakuChartDatum("Oct", 2050f),
            SakuChartDatum("Nov", 2180f),
            SakuChartDatum("Dec", 2210f),
        ),
        trendLabel = "-8.2% Jul–Dec",
        trendPositive = true,
        categories = listOf(
            CategoryShare("Groceries", 42f),
            CategoryShare("Dining", 30f),
            CategoryShare("Transport", 18f),
            CategoryShare("Subs", 10f),
        ),
        pockets = listOf(
            PocketBudget("Dining & coffee", SakuIcons.Restaurant, spent = 41_250, cap = 50_000),
            PocketBudget("Groceries", SakuIcons.ShoppingBag, spent = 58_420, cap = 75_000),
            PocketBudget("Transport & fuel", SakuIcons.DirectionsCar, spent = 24_500, cap = 40_000),
            PocketBudget("Subscriptions", SakuIcons.Autorenew, spent = 14_800, cap = 15_000),
        ),
    )

    BudgetPeriod.November -> BudgetSnapshot(
        spent = 218_000,
        cap = 300_000,
        deltaLabel = "-3% vs avg",
        deltaPositive = true,
        averagePerDay = 73,
        dailySpend = listOf(
            SakuChartDatum("M", 72f),
            SakuChartDatum("T", 48f),
            SakuChartDatum("W", 88f),
            SakuChartDatum("T", 36f),
            SakuChartDatum("F", 64f),
            SakuChartDatum("S", 56f),
            SakuChartDatum("S", 40f),
        ),
        trend = listOf(
            SakuChartDatum("Jun", 2380f),
            SakuChartDatum("Jul", 2290f),
            SakuChartDatum("Aug", 2180f),
            SakuChartDatum("Sep", 2420f),
            SakuChartDatum("Oct", 2050f),
            SakuChartDatum("Nov", 2180f),
        ),
        trendLabel = "-8.4% Jun–Nov",
        trendPositive = true,
        categories = listOf(
            CategoryShare("Groceries", 38f),
            CategoryShare("Dining", 27f),
            CategoryShare("Transport", 21f),
            CategoryShare("Subs", 14f),
        ),
        pockets = listOf(
            PocketBudget("Dining & coffee", SakuIcons.Restaurant, spent = 46_300, cap = 50_000),
            PocketBudget("Groceries", SakuIcons.ShoppingBag, spent = 61_800, cap = 75_000),
            PocketBudget("Transport & fuel", SakuIcons.DirectionsCar, spent = 31_400, cap = 40_000),
            PocketBudget("Subscriptions", SakuIcons.Autorenew, spent = 14_200, cap = 15_000),
        ),
    )

    BudgetPeriod.Q4 -> BudgetSnapshot(
        spent = 660_000,
        cap = 900_000,
        deltaLabel = "+2.1% vs Q3",
        deltaPositive = false,
        averagePerDay = 72,
        dailySpend = listOf(
            SakuChartDatum("Oct 1", 64f),
            SakuChartDatum("Nov 1", 72f),
            SakuChartDatum("Dec 1", 58f),
            SakuChartDatum("Dec 8", 84f),
            SakuChartDatum("Dec 15", 66f),
            SakuChartDatum("Dec 22", 92f),
            SakuChartDatum("Dec 31", 48f),
        ),
        trend = listOf(
            SakuChartDatum("Q1", 6980f),
            SakuChartDatum("Q2", 6720f),
            SakuChartDatum("Q3", 6460f),
            SakuChartDatum("Q4", 6600f),
        ),
        trendLabel = "+2.1% Q3–Q4",
        trendPositive = false,
        categories = listOf(
            CategoryShare("Groceries", 40f),
            CategoryShare("Dining", 29f),
            CategoryShare("Transport", 19f),
            CategoryShare("Subs", 12f),
        ),
        pockets = listOf(
            PocketBudget("Dining & coffee", SakuIcons.Restaurant, spent = 133_200, cap = 150_000),
            PocketBudget("Groceries", SakuIcons.ShoppingBag, spent = 189_600, cap = 225_000),
            PocketBudget("Transport & fuel", SakuIcons.DirectionsCar, spent = 96_800, cap = 120_000),
            PocketBudget("Subscriptions", SakuIcons.Autorenew, spent = 44_100, cap = 45_000),
        ),
    )
}

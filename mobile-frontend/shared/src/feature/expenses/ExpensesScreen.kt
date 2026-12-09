package sjrah.saku.feature.expenses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuChromeEdge
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuTextField
import sjrah.saku.designsystem.components.SakuThemeToggle
import sjrah.saku.designsystem.components.SakuTopBar
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.rememberSakuChrome
import sjrah.saku.designsystem.components.sakuChrome
import sjrah.saku.designsystem.components.charts.SakuBarChart
import sjrah.saku.designsystem.components.charts.SakuChartDatum
import sjrah.saku.designsystem.components.charts.SakuChartLegend
import sjrah.saku.designsystem.components.charts.SakuChartLegendItem
import sjrah.saku.designsystem.components.charts.SakuChartSlice
import sjrah.saku.designsystem.components.charts.SakuDonutChart
import sjrah.saku.designsystem.components.charts.SakuLineChart

/**
 * Transaction history with search, type filters, the monthly inflow/outflow summary and the
 * spending-analytics charts.
 *
 * Source of truth: `design/screens/transaction_history_filter`, with the chart cards from
 * `design/screens/budget_spending_analytics` (bar, line, donut) recreated on Vico so the page reads
 * as one continuous story: what came in, what went out, how it is trending, where it went, then the
 * ledger itself.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpensesScreen(modifier: Modifier = Modifier) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing
    val chrome = rememberSakuChrome()
    val scrollState = rememberScrollState()
    SakuChromeScrollDriver(scrollState)

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(TxFilter.All) }
    val groups = remember(query, filter) { sampleGroups.forFilters(query, filter) }

    Column(modifier = modifier.fillMaxSize()) {
        SakuTopBar(
            title = "Saku",
            subtitle = "Transactions",
            modifier = Modifier
                .padding(horizontal = spacing.pageMargin, vertical = spacing.sm)
                .sakuChrome(chrome, SakuChromeEdge.Top),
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
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.pageMargin)
                .padding(top = spacing.lg, bottom = 72.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.section),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                SakuTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search merchant, pocket, or note...",
                    leadingIcon = SakuIcons.Search,
                    minHeight = 48.dp,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    TxFilter.entries.forEach { option ->
                        SakuChip(
                            text = option.label,
                            variant = SakuChipVariant.Filter,
                            selected = filter == option,
                            onClick = { filter = option },
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                CashflowCard(
                    label = "December inflow",
                    amount = "+\$5,400.00",
                    amountColor = semantic.positive,
                    modifier = Modifier.weight(1f),
                )
                CashflowCard(
                    label = "December outflow",
                    amount = "-\$2,210.00",
                    amountColor = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }

            SpendVelocityCard()

            SpendTrendCard()

            CategoryBreakdownCard()

            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                if (groups.isEmpty()) {
                    SakuCard(variant = SakuCardVariant.Action) {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                            SakuTitle(text = "Nothing matches yet", level = TitleLevel.Small)
                            SakuBody(
                                text = if (query.isBlank()) {
                                    "No ${filter.label.lowercase()} in this period."
                                } else {
                                    "No transactions match \"$query\"."
                                },
                                level = BodyLevel.Medium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    groups.forEach { group ->
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            SakuLabel(
                                text = group.heading,
                                level = LabelLevel.Medium,
                                color = colors.onSurfaceVariant,
                            )
                            SakuListCard {
                                group.rows.forEachIndexed { index, row ->
                                    TransactionRow(row = row, showDivider = index > 0)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CashflowCard(
    label: String,
    amount: String,
    amountColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    SakuCard(
        modifier = modifier,
        variant = SakuCardVariant.Action,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(SakuTheme.spacing.xs)) {
            SakuLabel(
                text = label,
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
            SakuTitle(
                text = amount,
                level = TitleLevel.Large,
                numeric = true,
                color = amountColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SpendVelocityCard() {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    SakuCard(variant = SakuCardVariant.Action) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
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
                    text = "Avg \$${dailySpend.averageSpend()}/day",
                    level = MonoLevel.Small,
                    color = colors.onSurfaceVariant,
                )
            }
            SakuBarChart(
                data = dailySpend,
                highlightIndex = dailySpend.lastIndex - 1,
            )
        }
    }
}

@Composable
private fun SpendTrendCard() {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    SakuCard(variant = SakuCardVariant.Action) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SakuTitle(text = "6-month spend trend", level = TitleLevel.Medium)
                SakuMono(
                    text = "-8.2% Jul–Dec",
                    level = MonoLevel.Small,
                    color = SakuTheme.semantic.positive,
                )
            }
            SakuLineChart(data = monthlySpend)
        }
    }
}

@Composable
private fun CategoryBreakdownCard() {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing

    val slices = remember(colors, semantic) {
        listOf(
            SakuChartSlice("Groceries", 42f, colors.primaryContainer),
            SakuChartSlice("Dining", 30f, colors.primary),
            SakuChartSlice("Transport", 18f, semantic.success),
            SakuChartSlice("Subscriptions", 10f, semantic.warning),
        )
    }
    val legend = remember(slices) {
        slices.map { slice ->
            SakuChartLegendItem(
                label = slice.label,
                value = "${slice.value.toInt()}%",
                color = slice.color,
            )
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
                        SakuMono(text = "\$2.2k", level = MonoLevel.Medium)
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
}

@Composable
private fun TransactionRow(
    row: TxRow,
    showDivider: Boolean,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val amountColor = when (row.type) {
        TxType.Expense -> colors.onSurface
        TxType.Income -> semantic.positive
        TxType.Transfer -> colors.primary
    }
    val iconColor = when (row.type) {
        TxType.Expense -> colors.onSurfaceVariant
        TxType.Income -> semantic.positive
        TxType.Transfer -> colors.primary
    }

    SakuListRow(
        title = row.title,
        subtitle = row.subtitle,
        icon = row.icon,
        showDivider = showDivider,
        iconContentColor = iconColor,
        trailing = {
            SakuMono(
                text = row.amount,
                level = MonoLevel.Medium,
                color = amountColor,
                maxLines = 1,
            )
        },
    )
}

private enum class TxFilter(val label: String) {
    All("All"),
    Expense("Expenses"),
    Income("Income"),
    Transfer("Transfers"),
}

private enum class TxType { Expense, Income, Transfer }

private data class TxRow(
    val title: String,
    val subtitle: String,
    val amount: String,
    val type: TxType,
    val icon: ImageVector,
)

private data class TxGroup(val heading: String, val rows: List<TxRow>)

private val sampleGroups = listOf(
    TxGroup(
        heading = "Today · Dec 7",
        rows = listOf(
            TxRow(
                title = "Blue Bottle Coffee",
                subtitle = "Daily spend · 08:15",
                amount = "-\$6.75",
                type = TxType.Expense,
                icon = SakuIcons.LocalCafe,
            ),
            TxRow(
                title = "S&P 500 Auto-Invest",
                subtitle = "Pocket transfer · 06:00",
                amount = "\$400.00",
                type = TxType.Transfer,
                icon = SakuIcons.SwapHoriz,
            ),
        ),
    ),
    TxGroup(
        heading = "Yesterday · Dec 6",
        rows = listOf(
            TxRow(
                title = "Whole Foods Market",
                subtitle = "Groceries · 18:40",
                amount = "-\$84.20",
                type = TxType.Expense,
                icon = SakuIcons.ShoppingBag,
            ),
            TxRow(
                title = "Stripe Payroll",
                subtitle = "Income · 09:00",
                amount = "+\$5,400.00",
                type = TxType.Income,
                icon = SakuIcons.SouthWest,
            ),
        ),
    ),
    TxGroup(
        heading = "Dec 5",
        rows = listOf(
            TxRow(
                title = "AI Research Pro",
                subtitle = "Subscriptions · 14:12",
                amount = "-\$20.00",
                type = TxType.Expense,
                icon = SakuIcons.SmartToy,
            ),
            TxRow(
                title = "Shell Station",
                subtitle = "Transport · 11:05",
                amount = "-\$46.10",
                type = TxType.Expense,
                icon = SakuIcons.LocalGasStation,
            ),
        ),
    ),
)

private fun List<TxGroup>.forFilters(query: String, filter: TxFilter): List<TxGroup> {
    val needle = query.trim()
    val matchesType = { row: TxRow ->
        when (filter) {
            TxFilter.All -> true
            TxFilter.Expense -> row.type == TxType.Expense
            TxFilter.Income -> row.type == TxType.Income
            TxFilter.Transfer -> row.type == TxType.Transfer
        }
    }
    val matchesQuery = { row: TxRow ->
        needle.isEmpty() ||
            row.title.contains(needle, ignoreCase = true) ||
            row.subtitle.contains(needle, ignoreCase = true)
    }
    return mapNotNull { group ->
        val rows = group.rows.filter { matchesType(it) && matchesQuery(it) }
        if (rows.isEmpty()) null else group.copy(rows = rows)
    }
}

private val dailySpend = listOf(
    SakuChartDatum("M", 40f),
    SakuChartDatum("T", 56f),
    SakuChartDatum("W", 32f),
    SakuChartDatum("T", 64f),
    SakuChartDatum("F", 48f),
    SakuChartDatum("S", 80f),
    SakuChartDatum("S", 24f),
)

private val monthlySpend = listOf(
    SakuChartDatum("Jul", 2290f),
    SakuChartDatum("Aug", 2180f),
    SakuChartDatum("Sep", 2420f),
    SakuChartDatum("Oct", 2050f),
    SakuChartDatum("Nov", 2180f),
    SakuChartDatum("Dec", 2210f),
)

private fun List<SakuChartDatum>.averageSpend(): Int =
    if (isEmpty()) 0 else (sumOf { it.value.toDouble() } / size).toInt()

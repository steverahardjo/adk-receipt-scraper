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
import sjrah.saku.designsystem.components.SakuChromeEdge
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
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
import sjrah.saku.designsystem.components.rememberSakuChromeState
import sjrah.saku.designsystem.components.sakuChrome
import sjrah.saku.designsystem.components.charts.SakuBarChart
import sjrah.saku.designsystem.components.charts.SakuChartDatum
import sjrah.saku.designsystem.components.charts.SakuChartLegend
import sjrah.saku.designsystem.components.charts.SakuChartLegendItem
import sjrah.saku.designsystem.components.charts.SakuChartSlice
import sjrah.saku.designsystem.components.charts.SakuDonutChart
import sjrah.saku.designsystem.components.charts.SakuLineChart
import sjrah.saku.domain.BudgetPeriod
import sjrah.saku.domain.BudgetSnapshot
import sjrah.saku.domain.CalendarMonth
import sjrah.saku.domain.CommitmentLedger
import sjrah.saku.domain.PocketBudget
import sjrah.saku.domain.formatUsd
import sjrah.saku.domain.sampleBudget
import sjrah.saku.domain.sampleCommitments
import sjrah.saku.domain.sampleLedger
import sjrah.saku.domain.sampleToday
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
    /** The schedule the shell owns; only what is still owed is counted on top of `spent`. */
    commitments: CommitmentLedger = sampleCommitments,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing

    var period by remember { mutableStateOf(BudgetPeriod.December) }
    var editingCaps by remember { mutableStateOf(false) }
    // This is a pushed route with no tab bar, so it owns its chrome rather than sharing the shell's.
    val chrome = rememberSakuChromeState()
    val scrollState = rememberScrollState()
    SakuChromeScrollDriver(scrollState, chrome)
    // Cap edits are kept per period, so flipping back to November shows November's caps again.
    val capOverrides = remember { mutableStateMapOf<String, Int>() }

    val snapshot = remember(period) { sampleBudget(period) }
    // Settle first, then roll: a subscription the ledger already paid is in `spent` and must not
    // also be counted as committed, or Budgets would count the same rupiah twice.
    val schedule = remember(commitments) {
        commitments.settle(sampleLedger, today = sampleToday).expanded(sampleToday)
    }
    val committedByLedgerPocket = remember(period, schedule) {
        val byPocket = mutableMapOf<String, Int>()
        period.months().forEach { month ->
            schedule.committedByPocket(month).forEach { (pocket, cents) ->
                byPocket[pocket] = (byPocket[pocket] ?: 0) + cents
            }
        }
        byPocket
    }
    val committedByPocket = remember(committedByLedgerPocket) {
        val byId = mutableMapOf<String, Int>()
        committedByLedgerPocket.forEach { (pocket, cents) ->
            val id = pocketIdForLedgerPocket(pocket) ?: return@forEach
            byId[id] = (byId[id] ?: 0) + cents
        }
        byId
    }
    val unbudgetedCommitted = remember(committedByLedgerPocket) {
        committedByLedgerPocket.filterKeys { pocketIdForLedgerPocket(it) == null }
    }
    val overallCommitted = committedByLedgerPocket.values.sum()
    val overallCap = capOverrides[capKey(period, OverallCapKey)] ?: snapshot.capCents
    val remaining = overallCap - snapshot.spentCents - overallCommitted
    val overallProgress = (snapshot.spentCents + overallCommitted).toFloat() / overallCap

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
    // The domain plots plain points; the design-system chart wants its own datum type.
    val dailySpend = remember(snapshot) {
        snapshot.dailySpend.map { SakuChartDatum(it.label, it.value) }
    }
    val trend = remember(snapshot) {
        snapshot.trend.map { SakuChartDatum(it.label, it.value) }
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
                            SakuDisplay(text = formatUsd(snapshot.spentCents))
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
                            progress = snapshot.spentCents.toFloat() / overallCap,
                            secondaryProgress = overallCommitted.toFloat() / overallCap,
                            color = if (overallProgress >= 1f) semantic.negative else colors.primaryContainer,
                            trackColor = colors.surfaceContainer,
                        )
                        SakuMono(
                            text = "${formatUsd(snapshot.spentCents)} spent · " +
                                "${formatUsd(overallCommitted)} committed · " +
                                "${formatUsd(overallCap)} cap",
                            level = MonoLevel.Caption,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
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
                                text = "Avg ${formatUsd(snapshot.averagePerDayCents, compact = true)}/day",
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
                    SakuLineChart(data = trend)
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
                    val cap = capOverrides[capKey(period, pocket.id)] ?: pocket.capCents
                    val committed = committedByPocket[pocket.id] ?: 0
                    PocketBudgetCard(
                        pocket = pocket,
                        cap = cap,
                        committed = committed,
                        editing = editingCaps,
                        onCapChange = { cents ->
                            capOverrides[capKey(period, pocket.id)] =
                                (cap + cents).coerceAtLeast(MinimumCapCents)
                        },
                    )
                }

                // Pockets the schedule files under but no cap covers yet are said out loud rather
                // than dropped: a total that includes money no card explains is a total you cannot
                // check.
                if (unbudgetedCommitted.isNotEmpty()) {
                    SakuCard(
                        variant = SakuCardVariant.Action,
                        contentPadding = PaddingValues(spacing.lg),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            SakuLabel(
                                text = "Committed outside a pocket cap",
                                level = LabelLevel.Medium,
                                color = colors.onSurfaceVariant,
                            )
                            unbudgetedCommitted.toSortedMap().forEach { (pocket, cents) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SakuLabel(
                                        text = pocket,
                                        level = LabelLevel.Medium,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                    )
                                    SakuMono(
                                        text = "${formatUsd(cents)} committed",
                                        level = MonoLevel.Small,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                    )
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
private fun PocketBudgetCard(
    pocket: PocketBudget,
    cap: Int,
    committed: Int,
    editing: Boolean,
    onCapChange: (Int) -> Unit,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing

    // Spent + committed is the claim on the cap; the two segments stay distinct on the rail.
    val spentRatio = pocket.spentCents.toFloat() / cap
    val committedRatio = committed.toFloat() / cap
    val ratio = spentRatio + committedRatio
    val claimed = pocket.spentCents + committed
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
        overCap -> "${formatUsd(claimed - cap)} over cap"
        nearCap -> "${(ratio * 100).roundToInt()}% of monthly cap"
        else -> "${formatUsd(cap - claimed)} left"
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
                    icon = pocketIcon(pocket.id),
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
            }

            SakuMono(
                text = "${formatUsd(pocket.spentCents)} spent · " +
                    "${formatUsd(committed)} committed · " +
                    "${formatUsd(cap)} cap",
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )

            SakuProgressBar(
                progress = spentRatio,
                secondaryProgress = committedRatio,
                color = fill,
                trackColor = colors.surfaceContainer,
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

/** A pocket that is this close to its cap switches to the warning tone. */
private const val NearCapThreshold = 0.9f

/** The overall cap is editable too, so it needs a key next to the per-pocket ones. */
private const val OverallCapKey = "overall"

/** One tap of the cap stepper, and the floor a cap can be stepped down to. */
private const val CapStepCents = 2_500
private const val MinimumCapCents = 2_500

/** Cap overrides are keyed by period and pocket, so each period keeps its own edits. */
private fun capKey(period: BudgetPeriod, id: String) = "${period.name}:$id"

/** The calendar months a period covers, so a quarter sums all three instead of only December. */
private fun BudgetPeriod.months(): List<CalendarMonth> = when (this) {
    BudgetPeriod.December -> listOf(CalendarMonth(2026, 12))
    BudgetPeriod.November -> listOf(CalendarMonth(2026, 11))
    BudgetPeriod.Q4 -> listOf(
        CalendarMonth(2026, 10),
        CalendarMonth(2026, 11),
        CalendarMonth(2026, 12),
    )
}

/**
 * The ledger's pocket word for a budget pocket id.
 *
 * `Subs` is what the ledger and the schedule call the pocket; `subscriptions` is the id the cap fixture
 * has always used. Anything with no cap yet (`Utilities`, `Travel`) returns null so the screen can say
 * so instead of silently dropping it.
 */
private fun pocketIdForLedgerPocket(pocket: String): String? = when (pocket) {
    "Subs" -> "subscriptions"
    "Dining" -> "dining"
    "Groceries" -> "groceries"
    "Transport" -> "transport"
    else -> null
}

/**
 * The domain models a pocket without an icon, so the mapping lives with the screen that draws it.
 * Unknown ids fall back to a generic tag rather than failing the composition.
 */
private fun pocketIcon(id: String): ImageVector = when (id) {
    "dining" -> SakuIcons.Restaurant
    "groceries" -> SakuIcons.ShoppingBag
    "transport" -> SakuIcons.DirectionsCar
    "subscriptions" -> SakuIcons.Autorenew
    else -> SakuIcons.ReceiptLong
}

package sjrah.saku.feature.funds

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.LocalSakuCurrency
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LocalSakuToast
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuChromeScaffold
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuDeltaBadge
import sjrah.saku.designsystem.components.SakuDisplay
import sjrah.saku.designsystem.components.SakuDropdown
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuTopBar
import sjrah.saku.designsystem.components.SakuTopBarActions
import sjrah.saku.designsystem.components.SakuToastData
import sjrah.saku.designsystem.components.SakuToastTone
import sjrah.saku.designsystem.components.rememberSakuChrome
import sjrah.saku.domain.AssetKind
import sjrah.saku.domain.CalendarMonth
import sjrah.saku.domain.Liquidity
import sjrah.saku.domain.NetWorthRange
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.formatMoney
import sjrah.saku.domain.sampleNetWorth
import sjrah.saku.domain.samplePortfolio
import sjrah.saku.domain.sampleToday
import sjrah.saku.feature.sources.SourceDetailOverlay
import sjrah.saku.feature.sources.liquidSources
import sjrah.saku.localization.*

/**
 * Funds: what you hold, split into what you could spend and what you could not.
 *
 * The page is a vault ledger rather than a wallet: hairline rows on the lowest surface, one figure at
 * the top, and a two-band rail that says how much of net worth is actually liquid. The only control is
 * the lane switch — dropdown and rail drive the same state — and switching crossfades the body, which
 * is the whole motion budget for a page about balances.
 *
 * @param initialLane the lane to open on — the screenshot harness starts on the illiquid one too.
 * @param initialFilter what Home asked to see, consumed once: it picks the lane and lifts the kind's
 *   group to the top, then reports back so the shell can forget it.
 * @param portfolio the vault to print; the shell owns it, so a holding added on another route shows up
 *   here without the page keeping a copy of its own.
 * @param today the month the goal pace is measured against, so a card can say `on pace` or `3 mo late`
 *   without inventing a clock.
 * @param onAddAsset opens the add form for a lane.
 * @param onLaneChange reports a lane switch upward, so coming back to the tab opens where you left it
 *   and a just-added holding's lane is the one that is waiting.
 * @param onAddGoal opens the new-goal form.
 */
@Composable
fun FundsScreen(
    modifier: Modifier = Modifier,
    initialLane: Liquidity = Liquidity.Liquid,
    initialFilter: FundsFilter? = null,
    onFilterConsumed: () -> Unit = {},
    portfolio: PortfolioSnapshot = samplePortfolio,
    today: CalendarMonth = CalendarMonth.of(sampleToday),
    onAddAsset: (Liquidity) -> Unit = {},
    onLaneChange: (Liquidity) -> Unit = {},
    onAddGoal: () -> Unit = {},
    /** Opens the first pocket's detail card on first composition — used by the screenshot harness. */
    openFirstDetail: Boolean = false,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing
    val motion = SakuTheme.motion
    val strings = SakuStrings.current
    val labels = strings.labels
    val copy = strings.funds
    val currency = LocalSakuCurrency.current
    val chrome = rememberSakuChrome()
    val scrollState = rememberScrollState()
    val toast = LocalSakuToast.current
    SakuChromeScrollDriver(scrollState)

    val sources = remember(portfolio, strings, currency) { portfolio.liquidSources(strings, currency) }
    val laneOptions = remember(portfolio, labels, copy, currency) {
        Liquidity.entries.map { it.option(portfolio, labels, copy, currency) }
    }
    var lane by remember { mutableStateOf(initialLane) }
    // The kind another screen pointed at; it leads the lane until the lane is switched by hand.
    var leadKind by remember { mutableStateOf<AssetKind?>(null) }
    var gridView by remember { mutableStateOf(false) }
    var detailSource by remember {
        mutableStateOf(if (openFirstDetail) sources.firstOrNull() else null)
    }

    LaunchedEffect(initialFilter) {
        val filter = initialFilter ?: return@LaunchedEffect
        lane = filter.liquidity
        leadKind = filter.kind
        onLaneChange(filter.liquidity)
        onFilterConsumed()
    }

    // One place that changes the lane, so the shell hears about every switch the same way.
    fun selectLane(next: Liquidity) {
        lane = next
        leadKind = null
        onLaneChange(next)
    }

    SakuChromeScaffold(
        modifier = modifier.fillMaxSize(),
        header = {
            SakuTopBar(
                title = SakuStrings.current.funds.title,
                modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = spacing.sm),
                chrome = chrome,
                actions = { SakuTopBarActions() },
            )
        },
    ) { topInset ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.pageMargin)
                .padding(top = topInset + spacing.lg, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            // The vault sheet: everything the page is about sits on the lowest surface, so the
            // hairlines between holdings are the only structure on offer.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceContainerLowest)
                    .padding(horizontal = spacing.md, vertical = spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.lg),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    SakuMono(
                        text = copy.totalHoldings,
                        level = MonoLevel.Caption,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.Top,
                    ) {
                        SakuDisplay(
                            text = formatMoney(portfolio.netWorthCents, currency),
                            modifier = Modifier.weight(1f),
                        )
                        SakuDeltaBadge(text = labels.netWorthPercentLabel(sampleNetWorth, NetWorthRange.Week))
                    }
                    // The two lanes in one mono line: the rail below shows the ratio, this states it.
                    SakuMono(
                        text = copy.lanesSummaryTemplate.fill(
                            labels.liquidity(Liquidity.Liquid),
                            formatMoney(portfolio.liquidCents, currency, compact = true),
                            labels.liquidity(Liquidity.Illiquid),
                            formatMoney(portfolio.illiquidCents, currency, compact = true),
                        ),
                        level = MonoLevel.Small,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    SakuDropdown(
                        options = laneOptions,
                        selectedIndex = Liquidity.entries.indexOf(lane),
                        onSelect = { index ->
                            selectLane(Liquidity.entries[index])
                        },
                        label = copy.holdingsLane,
                    )
                    LiquidityStrata(
                        portfolio = portfolio,
                        onSelectStratum = { selectLane(it) },
                    )
                }

                Crossfade(
                    targetState = lane,
                    animationSpec = tween(motion.surfaceEnterDurationMillis, easing = motion.surfaceEnterEasing),
                    label = "Lane",
                ) { current ->
                    when (current) {
                        Liquidity.Liquid -> LiquidLane(
                            portfolio = portfolio,
                            leadKind = leadKind,
                            sources = sources,
                            gridView = gridView,
                            onViewChange = { gridView = it },
                            onSourceLongPress = { detailSource = it },
                            onAddAsset = { onAddAsset(Liquidity.Liquid) },
                        )
                        Liquidity.Illiquid -> IlliquidLane(
                            portfolio = portfolio,
                            leadKind = leadKind,
                            today = today,
                            onAddAsset = { onAddAsset(Liquidity.Illiquid) },
                            onAddGoal = onAddGoal,
                            onFund = { goal ->
                                toast?.show(
                                    SakuToastData(
                                        title = copy.notWiredTitle,
                                        message = copy.fundingGoalMessageTemplate.fill(goal.title),
                                        tone = SakuToastTone.Neutral,
                                    ),
                                )
                            },
                        )
                    }
                }
            }
        }
    }

    detailSource?.let { source ->
        SourceDetailOverlay(
            source = source,
            onDismiss = { detailSource = null },
            // No "Set cap" here: a cap is a spending budget, and this is a holding. The overlay drops
            // the action rather than offering a button that would only dismiss itself.
        )
    }
}

package sjrah.saku.feature.funds

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LocalSakuToast
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuChromeEdge
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuDeltaBadge
import sjrah.saku.designsystem.components.SakuDisplay
import sjrah.saku.designsystem.components.SakuDropdown
import sjrah.saku.designsystem.components.SakuDropdownOption
import sjrah.saku.designsystem.components.SakuGoalCard
import sjrah.saku.designsystem.components.SakuGroupHeader
import sjrah.saku.designsystem.components.SakuHairline
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuStratifiedBar
import sjrah.saku.designsystem.components.SakuStratum
import sjrah.saku.designsystem.components.SakuThemeToggle
import sjrah.saku.designsystem.components.SakuTopBar
import sjrah.saku.designsystem.components.SakuVaultRow
import sjrah.saku.designsystem.components.SakuToastData
import sjrah.saku.designsystem.components.SakuToastTone
import sjrah.saku.designsystem.components.rememberSakuChrome
import sjrah.saku.designsystem.components.sakuChrome
import sjrah.saku.domain.Asset
import sjrah.saku.domain.AssetGroup
import sjrah.saku.domain.AssetKind
import sjrah.saku.domain.CalendarMonth
import sjrah.saku.domain.Goal
import sjrah.saku.domain.Liquidity
import sjrah.saku.domain.NetWorthRange
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.formatUsd
import sjrah.saku.domain.sampleNetWorth
import sjrah.saku.domain.samplePortfolio
import sjrah.saku.domain.sampleToday
import sjrah.saku.feature.sources.SourceDetailOverlay
import sjrah.saku.feature.sources.SourceGrid
import sjrah.saku.feature.sources.SourceRolodex
import sjrah.saku.feature.sources.SakuSource
import sjrah.saku.feature.sources.liquidSources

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
    val chrome = rememberSakuChrome()
    val scrollState = rememberScrollState()
    val toast = LocalSakuToast.current
    SakuChromeScrollDriver(scrollState)

    val sources = remember(portfolio) { portfolio.liquidSources() }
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

    Column(modifier = modifier.fillMaxSize()) {
        SakuTopBar(
            title = "Funds",
            subtitle = "Liquid & illiquid",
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
                        text = "TOTAL HOLDINGS",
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
                            text = formatUsd(portfolio.netWorthCents),
                            modifier = Modifier.weight(1f),
                        )
                        SakuDeltaBadge(text = weekDeltaLabel())
                    }
                    // The two lanes in one mono line: the rail below shows the ratio, this states it.
                    SakuMono(
                        text = "Liquid ${formatUsd(portfolio.liquidCents, compact = true)}" +
                            " \u00B7 Illiquid ${formatUsd(portfolio.illiquidCents, compact = true)}",
                        level = MonoLevel.Small,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    SakuDropdown(
                        options = Liquidity.entries.map { it.option(portfolio) },
                        selectedIndex = Liquidity.entries.indexOf(lane),
                        onSelect = { index ->
                            selectLane(Liquidity.entries[index])
                        },
                        label = "Holdings lane",
                    )
                    SakuStratifiedBar(
                        strata = Liquidity.entries.map { liquidity ->
                            SakuStratum(
                                label = liquidity.label,
                                amountLabel = formatUsd(portfolio.total(liquidity), compact = true),
                                fraction = portfolio.share(liquidity),
                                color = when (liquidity) {
                                    Liquidity.Liquid -> colors.primaryContainer
                                    Liquidity.Illiquid -> semantic.positive
                                },
                            )
                        },
                        onSelectStratum = { index ->
                            selectLane(Liquidity.entries[index])
                        },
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
                                        title = "Not wired yet",
                                        message = "Funding ${goal.title} needs the transfer rail.",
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

/** The liquid lane: bank accounts, the card that owes money, and the e-wallet balance. */
@Composable
private fun LiquidLane(
    portfolio: PortfolioSnapshot,
    leadKind: AssetKind?,
    sources: List<SakuSource>,
    gridView: Boolean,
    onViewChange: (Boolean) -> Unit,
    onSourceLongPress: (SakuSource) -> Unit,
    onAddAsset: () -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        // The deck leads the lane: the pockets you spend from, then the holdings that sit behind
        // them, because "what can I use today" is the first question a liquid lane is asked.
        if (sources.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                SakuSectionHeader(title = "Sources & pockets") {
                    SakuChip(
                        text = "Rolodex",
                        variant = SakuChipVariant.Filter,
                        selected = !gridView,
                        onClick = { onViewChange(false) },
                        leadingIcon = SakuIcons.Style,
                    )
                    SakuChip(
                        text = "Grid",
                        variant = SakuChipVariant.Filter,
                        selected = gridView,
                        onClick = { onViewChange(true) },
                        leadingIcon = SakuIcons.GridView,
                    )
                }
                if (gridView) {
                    SourceGrid(sources = sources, onSourceLongPress = onSourceLongPress)
                } else {
                    SourceRolodex(sources = sources, onSourceLongPress = onSourceLongPress)
                }
            }
        }

        portfolio.groups(Liquidity.Liquid).ledBy(leadKind).forEach { group ->
            HoldingGroup(
                kind = group.kind,
                assets = group.assets,
                subtotalCents = group.subtotalCents,
                highlighted = group.kind == leadKind,
            )
        }

        SakuButton(
            text = "Add asset",
            onClick = onAddAsset,
            variant = SakuButtonVariant.Tonal,
            icon = SakuIcons.Add,
            modifier = Modifier.fillMaxWidth(),
        )
        SakuMono(
            text = "Holdings sync from the pockets above · last sync 2m ago",
            level = MonoLevel.Small,
            color = colors.onSurfaceVariant,
            maxLines = 2,
        )
    }
}

/** The illiquid lane: what is held rather than spent, then the goals those holdings fund. */
@Composable
private fun IlliquidLane(
    portfolio: PortfolioSnapshot,
    leadKind: AssetKind?,
    today: CalendarMonth,
    onAddAsset: () -> Unit,
    onAddGoal: () -> Unit,
    onFund: (Goal) -> Unit,
) {
    val spacing = SakuTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        portfolio.groups(Liquidity.Illiquid).ledBy(leadKind).forEach { group ->
            HoldingGroup(
                kind = group.kind,
                assets = group.assets,
                subtotalCents = group.subtotalCents,
                highlighted = group.kind == leadKind,
            )
        }

        // The lane's own "add": a house or a gold bar is a holding the same way a bank account is,
        // and leaving it to be inferred from the goals below would be a vault that can be filled
        // only on one side.
        SakuButton(
            text = "Add asset",
            onClick = onAddAsset,
            variant = SakuButtonVariant.Tonal,
            icon = SakuIcons.Add,
            modifier = Modifier.fillMaxWidth(),
        )

        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            // The header carries the funded figure rather than a bare total: what a goal list is
            // asked is "how much of it is already put aside", not "how much is there".
            SakuGroupHeader(caption = "Goals", total = portfolio.goalsLabel)
            portfolio.goals.forEachIndexed { index, goal ->
                if (index > 0) SakuHairline()
                val matured = goal.isMatured(today)
                SakuGoalCard(
                    title = goal.title,
                    fundedLabel = formatUsd(goal.fundedCents, compact = true),
                    targetLabel = formatUsd(goal.targetCents, compact = true),
                    progress = goal.progress,
                    // The pause is the point of the caption: the date, what the plan does about it,
                    // and — once the date is gone — where the money is meant to go next.
                    caption = listOf(
                        goal.dueLabel,
                        if (matured) goal.release.label.lowercase() else goal.paceLabel(today),
                    ).joinToString(" \u00B7 "),
                    matured = matured,
                    onFund = { onFund(goal) },
                )
            }
            SakuButton(
                text = "Add goal",
                onClick = onAddGoal,
                variant = SakuButtonVariant.Tonal,
                icon = SakuIcons.Add,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** One kind of holding: a rule with the kind and its subtotal, then the rows themselves. */
@Composable
private fun HoldingGroup(
    kind: AssetKind,
    assets: List<Asset>,
    subtotalCents: Int,
    highlighted: Boolean = false,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        SakuGroupHeader(
            caption = kind.label,
            total = formatUsd(subtotalCents, compact = true),
            captionColor = if (highlighted) colors.primary else colors.onSurfaceVariant,
        )
        assets.forEachIndexed { index, asset ->
            if (index > 0) SakuHairline()
            SakuVaultRow(
                name = asset.name,
                meta = listOf(asset.institution, asset.mask).filter { it.isNotBlank() }.joinToString(" \u00B7 "),
                amount = asset.amountLabel,
                badge = asset.kind.icon(),
                badgeTint = if (asset.isOwed) semantic.negative else colors.onSurfaceVariant,
                amountColor = if (asset.isOwed) semantic.negative else colors.onSurface,
                deltaLabel = asset.deltaLabel,
                deltaColor = when {
                    !asset.deltaPositive -> semantic.negative
                    asset.kind.liquidity == Liquidity.Illiquid -> semantic.positive
                    else -> colors.onSurfaceVariant
                },
            )
        }
    }
}

/**
 * The lane's groups with [leadKind] first.
 *
 * A filter that hides the rest of a vault would be a lie about a balance sheet, so the ask is answered
 * by ordering: the group someone came for is at the top, the rest is still there underneath.
 */
private fun List<AssetGroup>.ledBy(leadKind: AssetKind?): List<AssetGroup> =
    if (leadKind == null) this else sortedBy { if (it.kind == leadKind) 0 else 1 }

/** Which glyph fronts a holding; the vault keys it off the kind, not the fixture's name. */
private fun AssetKind.icon(): ImageVector = when (this) {
    AssetKind.Debit -> SakuIcons.AccountBalance
    AssetKind.Credit -> SakuIcons.CreditCard
    AssetKind.EWallet -> SakuIcons.Wallet
    AssetKind.Property -> SakuIcons.Home
    AssetKind.Vehicle -> SakuIcons.DirectionsCar
    AssetKind.Metal -> SakuIcons.Diamond
    AssetKind.Equity -> SakuIcons.ShowChart
    AssetKind.Fund -> SakuIcons.Savings
}

/** `Liquid · $14,250 · 4` — the option line, so the menu states its own totals. */
private fun Liquidity.option(portfolio: PortfolioSnapshot): SakuDropdownOption = SakuDropdownOption(
    title = label,
    summary = "${formatUsd(portfolio.total(this), compact = true)} \u00B7 " +
        "${portfolio.count(this)} ${if (portfolio.count(this) == 1) "account" else "accounts"}",
)

/**
 * The hero's delta, measured on the week the net-worth history already tracks.
 *
 * Deliberately not a hardcoded `+3.4% 30d`: the label has to name the window it was computed over, or
 * the figure next to the total becomes decoration that cannot be wrong and cannot be right.
 */
private fun weekDeltaLabel(): String {
    val percent = sampleNetWorth.changePercent(NetWorthRange.Week)
    val tenths = (percent * 10).roundToInt()
    val sign = if (tenths >= 0) "+" else ""
    val whole = tenths / 10
    val fraction = kotlin.math.abs(tenths % 10)
    return "$sign$whole.$fraction% 7d"
}

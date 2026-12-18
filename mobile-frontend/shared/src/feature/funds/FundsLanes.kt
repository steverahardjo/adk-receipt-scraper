package sjrah.saku.feature.funds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import sjrah.saku.designsystem.LocalSakuCurrency
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuGoalCard
import sjrah.saku.designsystem.components.SakuGroupHeader
import sjrah.saku.designsystem.components.SakuHairline
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuVaultRow
import sjrah.saku.domain.Asset
import sjrah.saku.domain.AssetGroup
import sjrah.saku.domain.AssetKind
import sjrah.saku.domain.CalendarMonth
import sjrah.saku.domain.Goal
import sjrah.saku.domain.Liquidity
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.formatMoney
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.assetKind
import sjrah.saku.localization.goalDueLabel
import sjrah.saku.localization.goalPaceLabel
import sjrah.saku.localization.goalRelease
import sjrah.saku.localization.pocket
import sjrah.saku.feature.sources.SourceGrid
import sjrah.saku.feature.sources.SourceRolodex
import sjrah.saku.feature.sources.SakuSource

/** The liquid lane: bank accounts, the card that owes money, and the e-wallet balance. */
@Composable
internal fun LiquidLane(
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
    val copy = SakuStrings.current.funds

    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        // The deck leads the lane: the pockets you spend from, then the holdings that sit behind
        // them, because "what can I use today" is the first question a liquid lane is asked.
        if (sources.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                SakuSectionHeader(title = copy.sourcesPockets) {
                    SakuChip(
                        text = copy.rolodex,
                        variant = SakuChipVariant.Filter,
                        selected = !gridView,
                        onClick = { onViewChange(false) },
                        leadingIcon = SakuIcons.Style,
                    )
                    SakuChip(
                        text = copy.grid,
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
            text = copy.addAsset,
            onClick = onAddAsset,
            variant = SakuButtonVariant.Tonal,
            icon = SakuIcons.Add,
            modifier = Modifier.fillMaxWidth(),
        )
        SakuMono(
            text = copy.syncNote,
            level = MonoLevel.Small,
            color = colors.onSurfaceVariant,
            maxLines = 2,
        )
    }
}

/** The illiquid lane: what is held rather than spent, then the goals those holdings fund. */
@Composable
internal fun IlliquidLane(
    portfolio: PortfolioSnapshot,
    leadKind: AssetKind?,
    today: CalendarMonth,
    onAddAsset: () -> Unit,
    onAddGoal: () -> Unit,
    onFund: (Goal) -> Unit,
) {
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.funds
    val labels = strings.labels
    val currency = LocalSakuCurrency.current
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
            text = copy.addAsset,
            onClick = onAddAsset,
            variant = SakuButtonVariant.Tonal,
            icon = SakuIcons.Add,
            modifier = Modifier.fillMaxWidth(),
        )

        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            // The header carries the funded figure rather than a bare total: what a goal list is
            // asked is "how much of it is already put aside", not "how much is there".
            SakuGroupHeader(caption = copy.goals, total = portfolio.goalsLabel(currency))
            portfolio.goals.forEachIndexed { index, goal ->
                if (index > 0) SakuHairline()
                val matured = goal.isMatured(today)
                SakuGoalCard(
                    title = goal.title,
                    fundedLabel = formatMoney(goal.fundedCents, currency, compact = true),
                    targetLabel = formatMoney(goal.targetCents, currency, compact = true),
                    progress = goal.progress,
                    // The pause is the point of the caption: the date, what the plan does about it,
                    // and — once the date is gone — where the money is meant to go next.
                    caption = listOf(
                        labels.goalDueLabel(goal),
                        if (matured) labels.goalRelease(goal.release).lowercase() else labels.goalPaceLabel(goal, today),
                    ).joinToString(" \u00B7 "),
                    matured = matured,
                    onFund = { onFund(goal) },
                )
            }
            SakuButton(
                text = copy.addGoal,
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
    val labels = SakuStrings.current.labels
    val currency = LocalSakuCurrency.current

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        SakuGroupHeader(
            caption = labels.assetKind(kind),
            total = formatMoney(subtotalCents, currency, compact = true),
            captionColor = if (highlighted) colors.primary else colors.onSurfaceVariant,
        )
        assets.forEachIndexed { index, asset ->
            if (index > 0) SakuHairline()
            SakuVaultRow(
                name = asset.name,
                meta = asset.metaLabel,
                amount = asset.amountLabel(currency),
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

package sjrah.saku.feature.funds

import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.roundToInt
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.components.SakuDropdownOption
import sjrah.saku.domain.AssetKind
import sjrah.saku.domain.Liquidity
import sjrah.saku.domain.NetWorthRange
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.formatUsd
import sjrah.saku.domain.sampleNetWorth

/** Which glyph fronts a holding; the vault keys it off the kind, not the fixture's name. */
internal fun AssetKind.icon(): ImageVector = when (this) {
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
internal fun Liquidity.option(portfolio: PortfolioSnapshot): SakuDropdownOption = SakuDropdownOption(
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
internal fun weekDeltaLabel(): String {
    val percent = sampleNetWorth.changePercent(NetWorthRange.Week)
    val tenths = (percent * 10).roundToInt()
    val sign = if (tenths >= 0) "+" else ""
    val whole = tenths / 10
    val fraction = kotlin.math.abs(tenths % 10)
    return "$sign$whole.$fraction% 7d"
}

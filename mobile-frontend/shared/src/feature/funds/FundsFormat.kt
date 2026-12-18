package sjrah.saku.feature.funds

import androidx.compose.ui.graphics.vector.ImageVector
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.components.SakuDropdownOption
import sjrah.saku.domain.AssetKind
import sjrah.saku.domain.Liquidity
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.SakuCurrency
import sjrah.saku.domain.formatMoney
import sjrah.saku.localization.FundsStrings
import sjrah.saku.localization.LabelStrings
import sjrah.saku.localization.fill
import sjrah.saku.localization.liquidity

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
internal fun Liquidity.option(
    portfolio: PortfolioSnapshot,
    labels: LabelStrings,
    copy: FundsStrings,
    currency: SakuCurrency,
): SakuDropdownOption {
    val count = portfolio.count(this)
    val accounts = (if (count == 1) copy.accountCountOne else copy.accountCountMany).fill(count)
    return SakuDropdownOption(
        title = labels.liquidity(this),
        summary = "${formatMoney(portfolio.total(this), currency, compact = true)} \u00B7 $accounts",
    )
}


package sjrah.saku.feature.funds

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import sjrah.saku.designsystem.LocalSakuCurrency
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.SakuStratifiedBar
import sjrah.saku.designsystem.components.SakuStratum
import sjrah.saku.domain.Liquidity
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.formatMoney
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.liquidity

/**
 * The liquid/illiquid split of a portfolio as the one stratified rail both Home and Funds wear.
 *
 * Owns the labels, colour semantics and band order so the two screens cannot drift apart.
 *
 * @param onSelectStratum tapped band, reported as its [Liquidity] rather than the row index.
 */
@Composable
fun LiquidityStrata(
    portfolio: PortfolioSnapshot,
    modifier: Modifier = Modifier,
    onSelectStratum: ((Liquidity) -> Unit)? = null,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val labels = SakuStrings.current.labels
    val currency = LocalSakuCurrency.current
    val strata = remember(portfolio, colors, semantic, labels, currency) {
        Liquidity.entries.map { liquidity ->
            SakuStratum(
                label = labels.liquidity(liquidity),
                amountLabel = formatMoney(portfolio.total(liquidity), currency, compact = true),
                fraction = portfolio.share(liquidity),
                color = when (liquidity) {
                    Liquidity.Liquid -> colors.primaryContainer
                    Liquidity.Illiquid -> semantic.positive
                },
            )
        }
    }
    SakuStratifiedBar(
        strata = strata,
        modifier = modifier,
        onSelectStratum = onSelectStratum?.let { select ->
            { index -> select(Liquidity.entries[index]) }
        },
    )
}

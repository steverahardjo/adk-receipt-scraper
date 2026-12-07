package sjrah.saku.feature.funds

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import sjrah.saku.app.FeaturePlaceholder

/**
 * Funds & investment allocations.
 *
 * Source of truth: `design/screens/home_net_worth_overview` (invested funds, Vanguard card) and the
 * `#funds` destination in every mockup's bottom navigation.
 */
@Composable
fun FundsScreen(modifier: Modifier = Modifier) {
    FeaturePlaceholder(
        title = "Funds",
        subtitle = "Invested allocations",
        description = "Funds will show each investment allocation, its return against cost basis, and " +
            "the auto-invest rule that feeds it from your pockets.",
        designReference = "design/screens/home_net_worth_overview",
        modifier = modifier,
    )
}

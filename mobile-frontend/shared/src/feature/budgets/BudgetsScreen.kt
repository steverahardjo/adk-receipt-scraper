package sjrah.saku.feature.budgets

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import sjrah.saku.app.FeaturePlaceholder

/**
 * Budgets & spending analytics: spend velocity, six-month trend, category breakdown and per-pocket
 * caps.
 *
 * Source of truth: `design/screens/budget_spending_analytics`.
 */
@Composable
fun BudgetsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FeaturePlaceholder(
        title = "Budgets",
        subtitle = "Spending analytics",
        description = "Monthly cap progress, daily spend velocity, a six-month trend and per-pocket " +
            "budgets with editable caps.",
        designReference = "design/screens/budget_spending_analytics",
        modifier = modifier,
        onBack = onBack,
    )
}

package sjrah.saku.feature.expenses

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import sjrah.saku.app.FeaturePlaceholder

/**
 * Transaction history with search, type filters and the monthly inflow/outflow summary.
 *
 * Source of truth: `design/screens/transaction_history_filter`.
 */
@Composable
fun ExpensesScreen(modifier: Modifier = Modifier) {
    FeaturePlaceholder(
        title = "Transactions",
        subtitle = "History & filters",
        description = "Searchable transaction history grouped by day, with inflow/outflow totals for " +
            "the selected period and filters for expenses, income and transfers.",
        designReference = "design/screens/transaction_history_filter",
        modifier = modifier,
    )
}

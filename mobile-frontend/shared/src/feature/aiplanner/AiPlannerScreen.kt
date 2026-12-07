package sjrah.saku.feature.aiplanner

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import sjrah.saku.app.FeaturePlaceholder

/**
 * Saku AI — the conversational financial planner.
 *
 * Source of truth: `design/screens/ai_financial_planner_chat`.
 */
@Composable
fun AiPlannerScreen(modifier: Modifier = Modifier) {
    FeaturePlaceholder(
        title = "Saku AI",
        subtitle = "Planner & research",
        description = "The planner answers budget and allocation questions over your synced pockets " +
            "and funds, shows its reasoning, and can apply a split in one tap.",
        designReference = "design/screens/ai_financial_planner_chat",
        modifier = modifier,
    )
}

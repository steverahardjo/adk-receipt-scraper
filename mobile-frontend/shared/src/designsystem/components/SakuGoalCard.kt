package sjrah.saku.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuTheme
import kotlin.math.roundToInt

/**
 * One savings goal: what it is for, how far along it is, and the one thing you can do about it.
 *
 * The rail is the content — a goal is a ratio — and the `$12,000 of $40,000` pair under the title is
 * what the rail is drawing. [fundedLabel] and [targetLabel] stay separate arguments so the pair can
 * be set on one mono row with two weights, rather than as a string the caller had to format.
 *
 * @param caption `Jun 2027 · on pace` — the due date, then whatever the pace says. The card does not
 *   compute pace: it does not know today, and a goal that lies about being on track is worse than one
 *   that says nothing.
 * @param matured replaces the `Fund` action with a `MATURED` label: a goal past its month is no longer
 *   waiting for contributions, and offering the button would invite funding a deadline that is gone.
 * @param onFund the tonal `Fund` action; omit to make the card read-only.
 */
@Composable
fun SakuGoalCard(
    title: String,
    fundedLabel: String,
    targetLabel: String,
    progress: Float,
    caption: String,
    modifier: Modifier = Modifier,
    matured: Boolean = false,
    onFund: (() -> Unit)? = null,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing
    val clamped = progress.coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SakuTitle(
                    text = title,
                    level = TitleLevel.Small,
                    maxLines = 1,
                    )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SakuMono(
                        text = fundedLabel,
                        level = MonoLevel.Small,
                        color = semantic.positive,
                        maxLines = 1,
                    )
                    SakuMono(
                        text = "of $targetLabel",
                        level = MonoLevel.Small,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            when {
                matured -> SakuMono(
                    text = "MATURED",
                    level = MonoLevel.Caption,
                    color = semantic.positive,
                    maxLines = 1,
                )

                onFund != null -> SakuChip(
                    text = "Fund",
                    onClick = onFund,
                    containerColor = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                )
            }
        }

        SakuProgressBar(
            progress = clamped,
            color = semantic.positive,
            trackColor = colors.surfaceContainerHighest,
            height = 6.dp,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuMono(
                text = caption,
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            SakuMono(
                text = "${(clamped * 100).roundToInt()}%",
                level = MonoLevel.Caption,
                color = if (clamped >= 1f) semantic.positive else colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

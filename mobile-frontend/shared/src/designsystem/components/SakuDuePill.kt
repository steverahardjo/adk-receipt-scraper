package sjrah.saku.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuTheme

/**
 * How a due pill reads: the four words a scheduled row can end in, as colours.
 *
 * The design system does not know what a commitment is, so it is told the tone rather than the state.
 * `Overdue` is the only tone that means "do something"; the other three are all a settled answer or a
 * quiet one, which is why only one of them is allowed to shout.
 */
enum class SakuDueTone(val label: String) {
    Due("Due"),
    Overdue("Overdue"),
    Paid("Paid"),
    Cancelled("Cancelled"),
}

/**
 * The pill at the end of a scheduled row: `Due`, `Overdue`, `Paid`, `Cancelled`.
 *
 * Same geometry as [SakuTag] — 12dp corners, 2dp vertical padding — so a schedule's pills line up
 * with the ledger's tags when a transaction and a bill are read in the same column. Mono, because
 * every other status word in the app is mono and a status is a token, not a sentence.
 *
 * @param text the word to print; defaults to the tone's own label.
 * @param tone the state, which decides the colours:
 *   `Due` neutral, `Overdue` coral, `Paid` emerald, `Cancelled` muted.
 */
@Composable
fun SakuDuePill(
    tone: SakuDueTone,
    modifier: Modifier = Modifier,
    text: String = tone.label,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic

    val container = when (tone) {
        SakuDueTone.Due -> colors.surfaceContainerHigh
        // A tint rather than a fill: a 10% coral is a stamp, a solid one is a button.
        SakuDueTone.Overdue -> semantic.negative.copy(alpha = 0.14f)
        SakuDueTone.Paid -> semantic.positive.copy(alpha = 0.14f)
        SakuDueTone.Cancelled -> Color.Transparent
    }
    val content = when (tone) {
        SakuDueTone.Due -> colors.onSurfaceVariant
        SakuDueTone.Overdue -> semantic.negative
        SakuDueTone.Paid -> semantic.positive
        SakuDueTone.Cancelled -> colors.onSurfaceVariant.copy(alpha = 0.6f)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(container)
            .padding(horizontal = SakuTheme.spacing.xs, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SakuMono(
            text = text.uppercase(),
            level = MonoLevel.Caption,
            color = content,
            maxLines = 1,
        )
    }
}

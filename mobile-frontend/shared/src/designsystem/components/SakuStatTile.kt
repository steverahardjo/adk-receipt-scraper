package sjrah.saku.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme

/**
 * One figure in a grid of four: a micro-label, a number, and an optional caption.
 *
 * Extracted from Home's private stat cell, because the same shape is right on the Funds page: the
 * number is the content, the label is a caption in front of it, and anything else is a whisper. A
 * tile that can be tapped grows a chevron instead of turning into a button — the grid keeps its
 * rhythm, and the affordance still reads.
 *
 * @param valueColor `semantic.positive` / `semantic.negative` when the figure is a delta; a plain
 *   figure stays `onSurface`.
 * @param onClick makes the whole tile a target, which is how a stat becomes a way into its screen.
 */
@Composable
fun SakuStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    valueColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    // A rounded clip here would shave the corner of the label: the tile's content is flush to its
    // own bounds, and a 12dp corner arc eats the first glyph of the top-left line. The ripple is
    // allowed to be square; the text is not allowed to be cut.
    val clickModifier = if (onClick == null) {
        Modifier
    } else {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    }

    Column(
        modifier = modifier.then(clickModifier),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        SakuLabel(
            text = label,
            level = LabelLevel.Medium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuTitle(
                text = value,
                level = TitleLevel.Medium,
                numeric = true,
                color = if (valueColor == Color.Unspecified) colors.onSurface else valueColor,
                maxLines = 1,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (onClick != null) {
                Icon(
                    imageVector = SakuIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        if (caption != null) {
            SakuMono(
                text = caption,
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

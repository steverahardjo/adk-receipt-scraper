package sjrah.saku.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuTheme

/**
 * The uppercase mono rule that opens a read-only section: the title, a hairline filling the line,
 * and an optional trailing count or caveat.
 *
 * Shared by the detail sheets and the spend-stats blocks so a section heading looks the same
 * wherever a record is being read.
 */
@Composable
fun SakuRuleHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    titleColor: Color = Color.Unspecified,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SakuMono(
            text = title.uppercase(),
            level = MonoLevel.Caption,
            color = if (titleColor == Color.Unspecified) colors.onSurface else titleColor,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(colors.outlineVariant),
        )
        if (trailing != null) {
            SakuMono(
                text = trailing,
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

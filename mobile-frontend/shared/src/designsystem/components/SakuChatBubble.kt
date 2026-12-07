package sjrah.saku.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/** Who a message came from. Drives alignment, container and text colour. */
enum class SakuChatRole {
    /** Right-aligned, `primaryContainer` bubble, capped at 320dp. */
    User,

    /** Full-width `surfaceContainerLow` card: reasoning, rich body, figures and follow-ups. */
    Assistant,
}

/**
 * One message in a thread.
 *
 * The content slot receives the resolved `onPrimaryContainer`/`onSurface` as the ambient content
 * colour, so plain [SakuBody]s inside inherit the right colour; richer layouts (stat grids, action
 * rows) go in the slot as [ColumnScope] children.
 *
 * @param modifier applied to the outer alignment row, not the bubble.
 */
@Composable
fun SakuChatBubble(
    role: SakuChatRole,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    val contentColor = when (role) {
        SakuChatRole.User -> colors.onPrimaryContainer
        SakuChatRole.Assistant -> colors.onSurface
    }
    val container = when (role) {
        SakuChatRole.User -> colors.primaryContainer
        SakuChatRole.Assistant -> colors.surfaceContainerLow
    }
    val padding = when (role) {
        SakuChatRole.User -> spacing.md
        SakuChatRole.Assistant -> spacing.lg
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = when (role) {
            SakuChatRole.User -> Arrangement.End
            SakuChatRole.Assistant -> Arrangement.Start
        },
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Column(
                modifier = Modifier
                    .widthIn(max = if (role == SakuChatRole.User) 320.dp else 420.dp)
                    .clip(SakuShapes.lg)
                    .background(container)
                    .padding(padding),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
                content = content,
            )
        }
    }
}

/**
 * The "reasoned over …" line that opens an assistant answer: a primary glyph plus a mono caption, so
 * the numbers read as data rather than prose.
 */
@Composable
fun SakuChatReasoning(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = SakuIcons.Psychology,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(spacing.lg),
        )
        SakuMono(text = text, level = MonoLevel.Small, color = colors.primary, maxLines = 2)
    }
}

/** A single figure inside an assistant answer: caption above, value below. */
@Composable
fun SakuChatStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Color.Unspecified,
) {
    val colors = SakuTheme.colors

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(SakuTheme.spacing.xs),
    ) {
        SakuLabel(
            text = label,
            level = LabelLevel.Medium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
        SakuTitle(
            text = value,
            level = TitleLevel.Medium,
            numeric = true,
            color = if (valueColor == Color.Unspecified) colors.onSurface else valueColor,
            maxLines = 1,
        )
    }
}

/** Two-column container for [SakuChatStat]s, matching the mockup's `surfaceContainer` grid. */
@Composable
fun SakuChatStatGrid(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(SakuShapes.md)
            .background(SakuTheme.colors.surfaceContainer)
            .padding(SakuTheme.spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.md),
            content = content,
        )
    }
}

package sjrah.saku.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/**
 * A grouped list container (`rounded-lg bg-surface-container-low divide-y`) — the pattern the mockups
 * use for transaction history and pocket rows.
 *
 * Children are [SakuListRow]s; each row after the first draws its own hairline divider.
 */
@Composable
fun SakuListCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SakuTheme.colors.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(SakuShapes.lg)
            .background(containerColor),
        content = content,
    )
}

/**
 * One row of a [SakuListCard]: a 36dp icon tile, a title with a `label-md` subtitle, and optional
 * trailing content (usually a mono amount).
 *
 * @param showDivider draws the hairline above the row — pass `true` for every row but the first.
 * @param iconContainerColor icon-tile background; defaults to `surfaceContainer`.
 * @param iconContentColor glyph tint; defaults to `onSurfaceVariant`. Used by the expenses feed for
 *   positive (income) and primary (transfer) rows.
 */
@Composable
fun SakuListRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    showDivider: Boolean = false,
    onClick: (() -> Unit)? = null,
    iconContainerColor: Color = Color.Unspecified,
    iconContentColor: Color = Color.Unspecified,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val motion = SakuTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val rowColor by animateColorAsState(
        targetValue = if (hovered && onClick != null) colors.surfaceContainer else Color.Transparent,
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "SakuListRow hover",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.outlineVariant),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowColor)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true),
                            role = Role.Button,
                            onClick = onClick,
                        )
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuIconTile(
                icon = icon,
                contentDescription = null,
                size = 36.dp,
                iconSize = 16.dp,
                containerColor = if (iconContainerColor == Color.Unspecified) {
                    colors.surfaceContainer
                } else {
                    iconContainerColor
                },
                contentColor = if (iconContentColor == Color.Unspecified) {
                    colors.onSurfaceVariant
                } else {
                    iconContentColor
                },
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SakuBody(text = title, level = BodyLevel.Medium, maxLines = 1)
                SakuLabel(
                    text = subtitle,
                    level = LabelLevel.Medium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            trailing?.invoke()
        }
    }
}

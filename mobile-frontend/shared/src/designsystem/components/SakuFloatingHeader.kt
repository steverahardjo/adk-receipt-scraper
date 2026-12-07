package sjrah.saku.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/**
 * The task-flow header from the mockups: a floating pill with a circular back button, a two-line
 * title and up to a few round actions.
 *
 * Unlike [SakuTopBar] (which belongs to a tab root), this header travels with a sub-flow such as
 * *Add record* and stays pinned while the form scrolls underneath.
 *
 * @param leading replaces the back button; use it for a brand mark or avatar (see Saku AI).
 * @param actions trailing round actions, usually one or two [SakuHeaderAction]s.
 */
@Composable
fun SakuFloatingHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    leading: (@Composable RowScope.() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 12.dp, shape = SakuShapes.pill, clip = false)
            .clip(SakuShapes.pill)
            .background(colors.surfaceContainerHigh)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
        } else if (onBack != null) {
            SakuIconButton(
                icon = SakuIcons.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                containerColor = colors.surfaceContainer,
                hoverColor = colors.surfaceContainerHighest,
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SakuTitle(text = title, level = TitleLevel.Medium, maxLines = 1)
            if (subtitle != null) {
                SakuLabel(
                    text = subtitle,
                    level = LabelLevel.Medium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        actions()
    }
}

/**
 * One round action in a [SakuFloatingHeader].
 *
 * @param highlighted renders the `primaryContainer` treatment used for the flow's headline action.
 */
@Composable
fun SakuHeaderAction(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val colors = SakuTheme.colors

    SakuIconButton(
        icon = icon,
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        containerColor = if (highlighted) colors.primaryContainer else colors.surfaceContainer,
        contentColor = if (highlighted) colors.onPrimaryContainer else colors.onSurface,
        hoverColor = if (highlighted) colors.primary else colors.surfaceContainerHighest,
    )
}

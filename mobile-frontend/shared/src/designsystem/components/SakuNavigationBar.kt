package sjrah.saku.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/** One entry of the floating bottom navigation bar. */
@Immutable
data class SakuNavItem(
    val label: String,
    val icon: ImageVector,
)

/**
 * The floating pill navigation from the mockups: a `surfaceContainerHigh` capsule holding the four
 * primary destinations.
 *
 * The selected item sits in a `secondaryContainer` pill with its label raised to `onSurface`.
 */
@Composable
fun SakuNavigationBar(
    items: List<SakuNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SakuShapes.pill)
            .background(SakuTheme.colors.surfaceContainerHigh)
            .padding(horizontal = SakuTheme.spacing.sm, vertical = SakuTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, item ->
            SakuNavSlot(
                item = item,
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SakuNavSlot(
    item: SakuNavItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val motion = SakuTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()

    val pill by animateColorAsState(
        targetValue = when {
            selected -> colors.secondaryContainer
            hovered -> colors.surfaceContainerHighest
            else -> colors.surfaceContainerHigh
        },
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "SakuNavSlot pill",
    )
    val content by animateColorAsState(
        targetValue = when {
            selected -> colors.onSecondaryContainer
            hovered -> colors.onSurface
            else -> colors.onSurfaceVariant
        },
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "SakuNavSlot content",
    )

    Column(
        modifier = modifier
            .clip(SakuShapes.pill)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics { this.selected = selected }
            .padding(vertical = SakuTheme.spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SakuTheme.spacing.xs),
    ) {
        Row(
            modifier = Modifier
                .clip(SakuShapes.pill)
                .background(pill)
                .padding(horizontal = SakuTheme.spacing.md, vertical = SakuTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(18.dp),
            )
        }
        SakuLabel(
            text = item.label,
            level = LabelLevel.Medium,
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

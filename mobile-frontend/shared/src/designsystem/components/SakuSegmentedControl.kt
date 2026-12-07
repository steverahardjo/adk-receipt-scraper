package sjrah.saku.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/** One option in a [SakuSegmentedControl]. */
@Immutable
data class SakuSegment(
    val label: String,
    val icon: ImageVector? = null,
)

/**
 * Two-or-more-way mode switcher from the mockups (`role="tablist"`): a `surfaceContainerLow` pill
 * holding equal-width segments, the selected one filled with `secondaryContainer`.
 *
 * Used for the Add record "Type manually / Scan OCR" switch and other in-place mode changes where a
 * tab bar would be too heavy.
 */
@Composable
fun SakuSegmentedControl(
    segments: List<SakuSegment>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val motion = SakuTheme.motion

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SakuShapes.pill)
            .background(colors.surfaceContainerLow)
            .padding(spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        segments.forEachIndexed { index, segment ->
            val selected = index == selectedIndex
            val interactionSource = remember(index) { MutableInteractionSource() }
            val container by animateColorAsState(
                targetValue = if (selected) colors.secondaryContainer else colors.surfaceContainerLow,
                animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
                label = "SakuSegment container",
            )
            val content by animateColorAsState(
                targetValue = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
                label = "SakuSegment content",
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(SakuShapes.pill)
                    .background(container)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true),
                        role = Role.Tab,
                        onClick = { onSelect(index) },
                    )
                    .padding(horizontal = spacing.md, vertical = spacing.sm + 2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompositionLocalProvider(LocalContentColor provides content) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (segment.icon != null) {
                            Icon(
                                imageVector = segment.icon,
                                contentDescription = null,
                                tint = content,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        SakuLabel(
                            text = segment.label,
                            level = LabelLevel.Medium,
                            color = content,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

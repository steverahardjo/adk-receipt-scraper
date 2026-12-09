package sjrah.saku.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

private val TrackWidth = 44.dp
private val TrackHeight = 26.dp
private val ThumbSize = 20.dp
private val ThumbInset = 3.dp
private val ThumbTravel = TrackWidth - ThumbSize - ThumbInset * 2

/**
 * `switch` — the on/off control the settings screen needs; the sticker sheet has no toggle, so this
 * follows the same rules as the rest of the design system: a pill track, tonal fills rather than
 * borders, and the 120ms state-change curve.
 *
 * The whole track is the tap target and carries the [Role.Switch] semantics, so the label next to it
 * should be a plain `SakuLabel` rather than a second clickable.
 */
@Composable
fun SakuSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = SakuTheme.colors
    val motion = SakuTheme.motion
    val interactionSource = remember { MutableInteractionSource() }

    val track by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.surfaceContainerHighest,
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "SakuSwitch track",
    )
    val offset by animateFloatAsState(
        targetValue = if (checked) ThumbTravel.value else 0f,
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "SakuSwitch thumb",
    )

    Box(
        modifier = modifier
            .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
            .width(TrackWidth)
            .height(TrackHeight)
            .clip(SakuShapes.pill)
            .background(track)
            .toggleable(
                value = checked,
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = ThumbInset + offset.dp)
                .size(ThumbSize)
                .clip(SakuShapes.pill)
                // M3 pairs a filled track with `onPrimary` and an empty one with `outline`.
                .background(if (checked) colors.onPrimary else colors.outline),
        )
    }
}

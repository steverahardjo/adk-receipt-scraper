package sjrah.saku.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/**
 * The profile avatar that opens settings: a monogram in the same 40dp circle as the header's icon
 * buttons, so it sits in the actions row without looking like a third button.
 *
 * The avatar stays a monogram rather than an image on purpose — the app has no photo pipeline, and a
 * two-letter mark reads at 40dp where a cropped photo turns to mush.
 *
 * @param initials two letters, already uppercased by the caller.
 */
@Composable
fun SakuProfileButton(
    initials: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Open profile and settings",
    size: Dp = 40.dp,
) {
    val motion = SakuTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val container by animateColorAsState(
        targetValue = when {
            pressed -> lerp(SakuTheme.colors.primaryContainer, SakuTheme.colors.onPrimaryContainer, 0.12f)
            hovered -> lerp(SakuTheme.colors.primaryContainer, SakuTheme.colors.onPrimaryContainer, 0.06f)
            else -> SakuTheme.colors.primaryContainer
        },
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "SakuProfileButton container",
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(SakuShapes.pill)
            .background(container)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        SakuLabel(
            text = initials,
            level = LabelLevel.Medium,
            color = SakuTheme.colors.onPrimaryContainer,
            maxLines = 1,
        )
    }
}

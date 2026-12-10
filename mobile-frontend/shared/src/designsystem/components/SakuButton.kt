package sjrah.saku.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/** Variants from the sticker sheet: `button-primary`, `button-with-icon` and the quiet `ghost`. */
enum class SakuButtonVariant {
    /** Indigo-violet fill — one per screen, the primary commitment. */
    Primary,

    /** High surface fill — secondary actions that still need a container. */
    Tonal,

    /** No container until hovered — tertiary and inline actions. */
    Ghost,
}

enum class SakuButtonSize { Medium, Large }

@Immutable
private data class SakuButtonColors(
    val container: Color,
    val content: Color,
    val hoverContainer: Color,
    val pressedContainer: Color,
    val icon: Color,
)

/**
 * A disabled button keeps a container and a label; it just stops being the loudest thing on screen.
 *
 * Fading the whole row is the easy way to say "not now", but it fades the *label* too: white at 38%
 * over a 38% violet is a button you cannot read, in the one theme where the fill is already light. So
 * the fill steps down to a surface and the text steps down to `outline` — legible, and unmistakably
 * not pressable.
 */
@Composable
private fun sakuDisabledButtonColors(variant: SakuButtonVariant): SakuButtonColors {
    val colors = SakuTheme.colors
    val container = when (variant) {
        SakuButtonVariant.Primary -> colors.surfaceContainerHigh
        SakuButtonVariant.Tonal -> colors.surfaceContainer
        SakuButtonVariant.Ghost -> Color.Transparent
    }
    val content = colors.outline
    return SakuButtonColors(
        container = container,
        content = content,
        hoverContainer = container,
        pressedContainer = container,
        icon = content,
    )
}

@Composable
private fun sakuButtonColors(variant: SakuButtonVariant): SakuButtonColors {
    val colors = SakuTheme.colors
    return when (variant) {
        SakuButtonVariant.Primary -> SakuButtonColors(
            container = colors.primaryContainer,
            content = colors.onPrimaryContainer,
            hoverContainer = lerp(colors.primaryContainer, colors.onPrimaryContainer, 0.10f),
            pressedContainer = lerp(colors.primaryContainer, colors.onPrimaryContainer, 0.18f),
            icon = colors.onPrimaryContainer,
        )

        SakuButtonVariant.Tonal -> SakuButtonColors(
            container = colors.surfaceContainerHigh,
            content = colors.onSurface,
            hoverContainer = colors.surfaceContainerHighest,
            pressedContainer = lerp(colors.surfaceContainerHighest, colors.onSurface, 0.08f),
            icon = colors.primary,
        )

        SakuButtonVariant.Ghost -> SakuButtonColors(
            container = Color.Transparent,
            content = colors.onSurfaceVariant,
            hoverContainer = colors.surfaceContainerHigh,
            pressedContainer = colors.surfaceContainer,
            icon = colors.primary,
        )
    }
}

/**
 * The Saku button: fully rounded, label-sized text, optional leading icon.
 *
 * Visual height follows the sticker sheet (36dp), but the touch target is padded to at least 44dp so
 * it stays comfortable on phones.
 *
 * @param icon optional leading glyph, usually one of [sjrah.saku.designsystem.SakuIcons].
 * @param iconTint overrides the variant's default icon colour.
 */
@Composable
fun SakuButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: SakuButtonVariant = SakuButtonVariant.Primary,
    size: SakuButtonSize = SakuButtonSize.Medium,
    icon: ImageVector? = null,
    iconTint: Color = Color.Unspecified,
    enabled: Boolean = true,
    shape: RoundedCornerShape = SakuShapes.pill,
) {
    val colors = if (enabled) sakuButtonColors(variant) else sakuDisabledButtonColors(variant)
    val motion = SakuTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()

    val target = when {
        pressed -> colors.pressedContainer
        hovered -> colors.hoverContainer
        else -> colors.container
    }
    val container by animateColorAsState(
        targetValue = target,
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "SakuButton container",
    )

    val horizontal = if (size == SakuButtonSize.Large) SakuTheme.spacing.lg else SakuTheme.spacing.md
    val vertical = if (size == SakuButtonSize.Large) SakuTheme.spacing.md else SakuTheme.spacing.sm
    val iconSize = if (size == SakuButtonSize.Large) 18.dp else 16.dp

    Row(
        modifier = modifier
            .clip(shape)
            .background(container, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .defaultMinSize(minHeight = 44.dp)
            .padding(horizontal = horizontal, vertical = vertical),
        horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (iconTint == Color.Unspecified) colors.icon else iconTint,
                modifier = Modifier.size(iconSize),
            )
        }
        SakuLabel(
            text = text,
            level = LabelLevel.Large,
            color = colors.content,
            maxLines = 1,
        )
    }
}

/**
 * `button-icon`: a 40dp tonal circle holding a single glyph — notifications, a back arrow, a header
 * action.
 */
@Composable
fun SakuIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = SakuTheme.colors.surfaceContainer,
    contentColor: Color = SakuTheme.colors.onSurface,
    hoverColor: Color = SakuTheme.colors.surfaceContainerHighest,
    size: Dp = 40.dp,
    iconSize: Dp = 18.dp,
    enabled: Boolean = true,
) {
    val motion = SakuTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val container by animateColorAsState(
        targetValue = when {
            pressed -> lerp(hoverColor, contentColor, 0.08f)
            hovered -> hoverColor
            else -> containerColor
        },
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "SakuIconButton container",
    )

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.38f)
            .size(size)
            .clip(SakuShapes.pill)
            .background(container)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(iconSize),
        )
    }
}

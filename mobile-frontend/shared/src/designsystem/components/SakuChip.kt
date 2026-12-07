package sjrah.saku.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/** Chip variants from the sticker sheet: `chip-action`, `chip-input` and `chip-with-icon`. */
enum class SakuChipVariant {
    /** Neutral chip; brightens on hover. */
    Action,

    /** Selectable filter chip: `secondaryContainer` when [SakuChip] is selected. */
    Filter,
}

/**
 * A pill chip: category filters, rolodex/grid toggles, suggested AI prompts.
 *
 * @param selected only meaningful with [SakuChipVariant.Filter].
 */
@Composable
fun SakuChip(
    text: String,
    modifier: Modifier = Modifier,
    variant: SakuChipVariant = SakuChipVariant.Action,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    iconTint: Color = Color.Unspecified,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
) {
    val colors = SakuTheme.colors
    val motion = SakuTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()

    val isSelected = variant == SakuChipVariant.Filter && selected
    val base = when {
        containerColor != Color.Unspecified -> containerColor
        isSelected -> colors.secondaryContainer
        else -> colors.surfaceContainerHigh
    }
    val hover = when {
        isSelected -> colors.secondaryContainer
        else -> colors.surfaceContainerHighest
    }
    val animated by animateColorAsState(
        targetValue = if (hovered && onClick != null) hover else base,
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "SakuChip container",
    )

    val resolvedContent = when {
        contentColor != Color.Unspecified -> contentColor
        isSelected -> colors.onSecondaryContainer
        else -> colors.onSurfaceVariant
    }
    val resolvedIconTint = if (iconTint == Color.Unspecified) resolvedContent else iconTint

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .clip(SakuShapes.pill)
            .background(animated)
            .then(clickModifier)
            .padding(horizontal = SakuTheme.spacing.sm, vertical = SakuTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = resolvedIconTint,
                modifier = Modifier.size(14.dp),
            )
        }
        SakuLabel(
            text = text,
            level = LabelLevel.Medium,
            color = resolvedContent,
            maxLines = 1,
        )
        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = resolvedIconTint,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

/**
 * The mono delta pill used next to net worth figures: `+3.4% 30d`, `62% of $3k cap`.
 *
 * Colours follow financial semantics rather than the accent palette — emerald for growth, coral for
 * outflows.
 */
@Composable
fun SakuDeltaBadge(
    text: String,
    modifier: Modifier = Modifier,
    positive: Boolean = true,
    containerColor: Color = SakuTheme.colors.surfaceContainer,
) {
    val semantic = SakuTheme.semantic
    Row(
        modifier = modifier
            .clip(SakuShapes.pill)
            .background(containerColor)
            .padding(horizontal = SakuTheme.spacing.sm, vertical = SakuTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SakuMono(
            text = text,
            level = MonoLevel.Small,
            color = if (positive) semantic.positive else semantic.negative,
            maxLines = 1,
        )
    }
}

/** Small rounded label used for source types (`Bank`, `E-Wallet`, `Emergency`). */
@Composable
fun SakuTag(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = SakuTheme.colors.surfaceContainerHigh,
    contentColor: Color = SakuTheme.colors.onSurfaceVariant,
) {
    Row(
        modifier = modifier
            .clip(SakuShapes.sm)
            .background(containerColor)
            .padding(horizontal = SakuTheme.spacing.xs, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SakuLabel(
            text = text,
            level = LabelLevel.Small,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

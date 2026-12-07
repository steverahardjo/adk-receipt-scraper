package sjrah.saku.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/**
 * Card variants from the sticker sheet: `card-elevated`, `card-action` and `card-interactive`.
 *
 * Depth comes from surface steps, never borders or drop shadows — in dark mode cards climb from
 * `surfaceContainerLow` to `surfaceContainer` on hover.
 */
enum class SakuCardVariant {
    /** Step up from the page surface: `surfaceContainer`. */
    Elevated,

    /** Quiet container for grouped rows: `surfaceContainerLow`. */
    Action,

    /** Tappable card: `surfaceContainerLow`, brightening on hover/press. */
    Interactive,
}

/**
 * A Saku card. [onClick] is only honourable with [SakuCardVariant.Interactive]; the whole card then
 * becomes one tap target.
 */
@Composable
fun SakuCard(
    modifier: Modifier = Modifier,
    variant: SakuCardVariant = SakuCardVariant.Elevated,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(SakuTheme.spacing.lg),
    containerColor: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = SakuTheme.colors
    val motion = SakuTheme.motion
    val base = when (variant) {
        SakuCardVariant.Elevated -> colors.surfaceContainer
        SakuCardVariant.Action -> colors.surfaceContainerLow
        SakuCardVariant.Interactive -> colors.surfaceContainerLow
    }
    val hover = when (variant) {
        SakuCardVariant.Elevated -> colors.surfaceContainerHigh
        SakuCardVariant.Action -> colors.surfaceContainer
        SakuCardVariant.Interactive -> colors.surfaceContainer
    }

    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()

    val animated by animateColorAsState(
        targetValue = when {
            pressed -> lerp(hover, colors.onSurface, 0.05f)
            hovered -> hover
            else -> if (containerColor == Color.Unspecified) base else containerColor
        },
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "SakuCard container",
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true, color = colors.onSurface),
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .clip(SakuShapes.lg)
            .background(animated)
            .then(clickModifier)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * `card-action`: a leading icon tile, a title/subtitle stack and an optional trailing value — the
 * shape used by transaction rows and source pickers.
 */
@Composable
fun SakuActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    leadingContainerColor: Color = SakuTheme.colors.surfaceContainerHigh,
    leadingContentColor: Color = SakuTheme.colors.primary,
    onClick: (() -> Unit)? = null,
) {
    SakuCard(
        modifier = modifier.fillMaxWidth(),
        variant = if (onClick != null) SakuCardVariant.Interactive else SakuCardVariant.Action,
        onClick = onClick,
        contentPadding = PaddingValues(SakuTheme.spacing.lg),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.md),
        ) {
            SakuIconTile(
                icon = icon,
                contentDescription = null,
                containerColor = leadingContainerColor,
                contentColor = leadingContentColor,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(SakuTheme.spacing.xs),
            ) {
                SakuTitle(text = title, level = TitleLevel.Medium, maxLines = 1)
                SakuLabel(
                    text = subtitle,
                    level = LabelLevel.Medium,
                    color = SakuTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            trailing?.invoke()
        }
    }
}

/**
 * `card-interactive` inner building block: a rounded 16dp tinted tile holding a single 18dp glyph.
 */
@Composable
fun SakuIconTile(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    containerColor: Color = SakuTheme.colors.surfaceContainerHigh,
    contentColor: Color = SakuTheme.colors.onSurface,
    size: Dp = 40.dp,
    iconSize: Dp = 18.dp,
) {
    Column(
        modifier = modifier
            .size(size)
            .clip(SakuShapes.md)
            .background(containerColor),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(iconSize),
        )
    }
}

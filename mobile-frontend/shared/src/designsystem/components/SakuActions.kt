/**
 * Everything you press, and the shapes that decide how pressing looks.
 *
 * Merged from `SakuButton.kt`, `SakuChip.kt` and `SakuSegmentedControl.kt`:
 * one package, one register, and the seams between them are private helpers nobody imports.
 */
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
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
 * A labelled single-select row of filter chips that wraps onto another line when narrow.
 *
 * Callers keep their own option type and label; the picker owns only the heading, wrap spacing and
 * chip treatment so every form reads the same.
 *
 * @param heading label above the chips; omit for an unlabelled filter row.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> SakuChipPicker(
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    heading: String? = null,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        if (heading != null) {
            SakuLabel(text = heading, level = LabelLevel.Medium, color = colors.onSurfaceVariant)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            options.forEach { option ->
                SakuChip(
                    text = optionLabel(option),
                    variant = SakuChipVariant.Filter,
                    selected = option == selected,
                    onClick = { onSelect(option) },
                )
            }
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

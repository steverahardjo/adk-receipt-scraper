/**
 * The surfaces things sit on: a card, a list card, a sheet and a dropdown.
 *
 * Merged from `SakuCard.kt`, `SakuListCard.kt`, `SakuSheet.kt` and `SakuDropdown.kt`:
 * one package, one register, and the seams between them are private helpers nobody imports.
 */
package sjrah.saku.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.localization.SakuStrings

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

/**
 * A sheet that rises from the bottom edge, for read-only detail that should not cost a page.
 *
 * Follows the pocket overlay's pattern — a focusable `Popup`, a scrim that fades with the entry, back
 * and outside taps dismiss — but anchors to the bottom and takes a drag: pulling the handle down past
 * a fifth of the sheet closes it, which is the gesture people reach for before they look for a close
 * button.
 *
 * The sheet is as tall as its content, capped at 88% of the host, with the body scrolling inside that
 * cap. Content-sized beats a detent here: the stats it shows are three short sections, and a
 * half-empty detent would be a bigger lie than a short sheet.
 *
 * The cap covers the whole sheet — handle, body and the gap under it — so a tall body scrolls inside
 * the sheet rather than being cut off by the bottom edge of the host.
 */
@Composable
fun SakuSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val density = LocalDensity.current
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val progress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(SakuTheme.motion.surfaceEnterDurationMillis, easing = EaseOutCubic),
        label = "sheet",
    )
    var hostHeight by remember { mutableStateOf(0) }
    var sheetHeight by remember { mutableStateOf(0) }
    var dragOffset by remember { mutableStateOf(0f) }
    val scrimInteraction = remember { MutableInteractionSource() }
    val maxSheetHeight = with(density) { (hostHeight * MaxHeightFraction).toDp() }

    Popup(
        alignment = Alignment.BottomCenter,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, dismissOnClickOutside = true, dismissOnBackPress = true),
    ) {
        Box(
            // The popup's content is a full-size box, so the sheet has to be told to sit at the
            // bottom edge of it — a box aligns its children top-start by default.
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { hostHeight = it.height },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.scrim.copy(alpha = 0.6f * progress))
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null,
                        onClick = onDismiss,
                    ),
            )

            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = (1f - progress) * 240.dp.toPx() + dragOffset
                        alpha = progress
                    }
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(colors.surface)
                    .onSizeChanged { sheetHeight = it.height }
                    // The cap is measured before the padding, so the handle and the breathing room
                    // under the body are inside it. Capping the body alone let the last row hang off
                    // the host edge with no way to reach it.
                    .heightIn(max = maxSheetHeight)
                    .padding(top = spacing.sm, bottom = spacing.xl),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = spacing.sm)
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (sheetHeight > 0 && dragOffset > sheetHeight / 5f) {
                                        onDismiss()
                                    } else {
                                        dragOffset = 0f
                                    }
                                },
                                onDragCancel = { dragOffset = 0f },
                                onVerticalDrag = { change, delta ->
                                    change.consume()
                                    dragOffset = (dragOffset + delta).coerceAtLeast(0f)
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 40.dp, height = 4.dp)
                            .clip(SakuShapes.pill)
                            .background(colors.outlineVariant),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Takes what the cap leaves and no more: a short sheet still wraps its
                        // content, a tall one scrolls here instead of overflowing the sheet.
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = spacing.pageMargin),
                    verticalArrangement = Arrangement.spacedBy(spacing.lg),
                    content = content,
                )
            }
        }
    }
}

private const val MaxHeightFraction = 0.88f

/**
 * One choice in a [SakuDropdown]: what it is called, and the figure that makes picking it a decision.
 *
 * [summary] exists because a dropdown that only names its options makes the user remember two totals
 * while choosing between them — the numbers belong in the menu, next to the words.
 */
@Immutable
data class SakuDropdownOption(
    val title: String,
    val summary: String = "",
)

/**
 * A pill that opens a menu: the current choice, its summary, and a chevron.
 *
 * Deliberately not a Material exposed-dropdown — this opens a menu rather than a text field, which is
 * what the switch it drives actually is. The trigger carries the selection, so the menu's value is
 * always visible without opening it; the menu carries every option's summary, so choosing is informed.
 *
 * State lives with the caller ([selectedIndex] / [onSelect]); the open flag is local because nothing
 * outside a tap ever needs to know the menu is up.
 *
 * @param label spoken description of the control, e.g. `Holdings`; defaults to [summary]-less title.
 */
@Composable
fun SakuDropdown(
    options: List<SakuDropdownOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val resolvedLabel = label ?: SakuStrings.current.components.choose
    var expanded by remember { mutableStateOf(false) }
    val selected = options.getOrNull(selectedIndex) ?: options.firstOrNull() ?: return

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .clip(SakuShapes.pill)
                .background(colors.surfaceContainerHigh)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                ) { expanded = true }
                .semantics {
                    contentDescription = resolvedLabel
                    stateDescription = selected.title
                }
                .padding(
                    start = spacing.lg,
                    end = spacing.md,
                    top = spacing.sm,
                    bottom = spacing.sm,
                ),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuTitle(
                text = selected.title,
                level = TitleLevel.Small,
                color = colors.onSurface,
                maxLines = 1,
            )
            if (selected.summary.isNotBlank()) {
                SakuMono(
                    text = selected.summary,
                    level = MonoLevel.Small,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Icon(
                imageVector = SakuIcons.ChevronDown,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .clip(SakuShapes.md)
                .background(colors.surfaceContainerHigh),
        ) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onSelect(index)
                    },
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                SakuLabel(
                                    text = option.title,
                                    level = LabelLevel.Large,
                                    color = if (index == selectedIndex) {
                                        colors.primary
                                    } else {
                                        colors.onSurface
                                    },
                                    maxLines = 1,
                                )
                                if (option.summary.isNotBlank()) {
                                    SakuMono(
                                        text = option.summary,
                                        level = MonoLevel.Small,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                            if (index == selectedIndex) {
                                Icon(
                                    imageVector = SakuIcons.Check,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}

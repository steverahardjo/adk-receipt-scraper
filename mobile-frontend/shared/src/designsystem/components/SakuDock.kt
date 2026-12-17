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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import org.jetbrains.compose.resources.stringResource
import sjrah.saku.resources.*

/**
 * One destination in the dock: its word, its glyph and nothing else.
 */
@Immutable
data class SakuDockItem(
    val label: String,
    val icon: ImageVector,
)

/** How far the disc stands proud of the pill's top edge. */
private val DiscProtrusion = 14.dp

/** The disc itself: a thumb-sized target, not a tab slot's width. */
private val DiscSize = 52.dp

/**
 * The bottom dock: the four tab slots of the old navigation bar, plus one raised disc that opens the
 * "add something" chooser.
 *
 * A tab is a place you can stay in; the disc is a question you answer and leave. Keeping them apart —
 * four equal slots and a circle that sits *over* the seam, not in a fifth one — is what stops the bar
 * from turning into a menu of five things where one of them is not a place.
 *
 * The dock deliberately does not ride the shell's scroll chrome. For navigation the collapse is a gift
 * of a hundred dp; for a primary action it is a bug, because the moment somebody deep in a ledger
 * decides to add something is exactly the moment a hiding button would be gone.
 *
 * The dock reserves [DiscProtrusion] of clearance above the pill rather than offsetting the disc out
 * of its own bounds, so the disc is fully inside the parent's bounds and takes taps across its whole
 * face.
 *
 * @param items the tab slots, drawn in order at equal width.
 * @param selectedIndex the slot wearing the `secondaryContainer` pill.
 * @param onCreate opens whatever the app offers to create; the dock does not decide what that is.
 */
@Composable
fun SakuDock(
    items: List<SakuDockItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors

    Box(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(top = DiscProtrusion)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SakuShapes.pill)
                    .background(colors.surfaceContainerHigh)
                    .padding(horizontal = SakuTheme.spacing.sm, vertical = SakuTheme.spacing.xs),
                horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, item ->
                    SakuDockSlot(
                        item = item,
                        selected = index == selectedIndex,
                        onClick = { onSelect(index) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        SakuCreateDisc(
            onClick = onCreate,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun SakuDockSlot(
    item: SakuDockItem,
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
        label = "SakuDockSlot pill",
    )
    val content by animateColorAsState(
        targetValue = when {
            selected -> colors.onSecondaryContainer
            hovered -> colors.onSurface
            else -> colors.onSurfaceVariant
        },
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "SakuDockSlot content",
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

/**
 * The raised disc: `primary` on `surfaceContainerHigh`, with its own 8dp shadow so it reads as a
 * separate object sitting on the dock rather than a slot coloured differently.
 *
 * The one loudest thing in the chrome is on purpose — in light mode a `primary` disc over a
 * `surfaceContainerHigh` pill is the pair most likely to look disabled, so the fill stays flat and the
 * shadow does the lifting.
 */
@Composable
private fun SakuCreateDisc(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val motion = SakuTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val addSomething = stringResource(Res.string.add_something_action)

    val container by animateColorAsState(
        targetValue = when {
            pressed -> lerp(colors.primary, colors.onPrimary, 0.14f)
            hovered -> lerp(colors.primary, colors.onPrimary, 0.06f)
            else -> colors.primary
        },
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "SakuCreateDisc container",
    )

    Box(
        modifier = modifier
            .size(DiscSize)
            .shadow(elevation = 8.dp, shape = SakuShapes.pill, clip = false)
            .clip(SakuShapes.pill)
            .background(container)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClickLabel = addSomething,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = SakuIcons.Add,
            contentDescription = addSomething,
            tint = colors.onPrimary,
            modifier = Modifier.size(22.dp),
        )
    }
}

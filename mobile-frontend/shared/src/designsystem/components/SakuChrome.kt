/**
 * The frame a screen wears: top bar, floating header, nav bar, scroll chrome, profile button.
 *
 * Merged from `SakuTopBar.kt`, `SakuFloatingHeader.kt`, `SakuNavigationBar.kt`, `SakuScrollChrome.kt` and `SakuProfileButton.kt`:
 * one package, one register, and the seams between them are private helpers nobody imports.
 */
package sjrah.saku.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuLogoMark
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/**
 * The floating header pill from the mockups: brand mark, a title with a `label-md` subtitle, and
 * trailing icon actions.
 *
 * Sits above scrolling content, so callers usually pin it with `Modifier.padding(pageMargin)` at the
 * top of a screen column.
 */
@Composable
fun SakuTopBar(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = { SakuLogo(size = 36.dp) },
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = SakuTheme.colors
    // A 12dp halo reads as depth on obsidian; on porcelain it turns into a grey smudge.
    val elevation = if (colors.surface.luminance() > 0.5f) 4.dp else 12.dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = elevation, shape = SakuShapes.pill, clip = false)
            .clip(SakuShapes.pill)
            .background(colors.surfaceContainerHigh)
            .padding(horizontal = SakuTheme.spacing.lg, vertical = SakuTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            SakuTitle(text = title, level = TitleLevel.Medium, maxLines = 1)
            SakuLabel(
                text = subtitle,
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}

/** Compact title row above a section, with an optional trailing action (`See all`, view toggles). */
@Composable
fun SakuSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SakuTitle(text = title, level = TitleLevel.Large, modifier = Modifier.weight(1f))
        if (action != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                content = action,
            )
        }
    }
}

/**
 * The Saku brand mark — two interlocking squircle pockets — compiled from
 * `design/brand/saku-logo.svg` / `saku-logo-light.svg`.
 *
 * The porcelain pocket would vanish on a porcelain page, so the light variant carries an outline and
 * is picked automatically from the current surface.
 */
@Composable
fun SakuLogo(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val darkSurface = SakuTheme.colors.surface.luminance() <= 0.5f
    Image(
        painter = rememberVectorPainter(SakuLogoMark.forDarkSurface(darkSurface)),
        contentDescription = "Saku",
        modifier = modifier.size(size),
    )
}

/**
 * The task-flow header from the mockups: a floating pill with a circular back button, a two-line
 * title and up to a few round actions.
 *
 * Unlike [SakuTopBar] (which belongs to a tab root), this header travels with a sub-flow such as
 * *Add record* and stays pinned while the form scrolls underneath.
 *
 * @param leading replaces the back button; use it for a brand mark or avatar (see Saku AI).
 * @param actions trailing round actions, usually one or two [SakuHeaderAction]s.
 */
@Composable
fun SakuFloatingHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    leading: (@Composable RowScope.() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 12.dp, shape = SakuShapes.pill, clip = false)
            .clip(SakuShapes.pill)
            .background(colors.surfaceContainerHigh)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
        } else if (onBack != null) {
            SakuIconButton(
                icon = SakuIcons.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                containerColor = colors.surfaceContainer,
                hoverColor = colors.surfaceContainerHighest,
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SakuTitle(text = title, level = TitleLevel.Medium, maxLines = 1)
            if (subtitle != null) {
                SakuLabel(
                    text = subtitle,
                    level = LabelLevel.Medium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        actions()
    }
}

/**
 * One round action in a [SakuFloatingHeader].
 *
 * @param highlighted renders the `primaryContainer` treatment used for the flow's headline action.
 */
@Composable
fun SakuHeaderAction(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val colors = SakuTheme.colors

    SakuIconButton(
        icon = icon,
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        containerColor = if (highlighted) colors.primaryContainer else colors.surfaceContainer,
        contentColor = if (highlighted) colors.onPrimaryContainer else colors.onSurface,
        hoverColor = if (highlighted) colors.primary else colors.surfaceContainerHighest,
    )
}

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

/** Which window edge a piece of floating chrome slides out of. */
enum class SakuChromeEdge { Top, Bottom }

/**
 * Direction-aware collapse state for the floating chrome — the header pill and the bottom nav bar.
 *
 * Scrolling down (content moving up, positive deltas) collapses the chrome once the finger has
 * travelled [triggerPx]; scrolling back up expands it. The threshold, rather than a one-pixel
 * trigger, is what keeps a lingering finger or a fling's rubber-banding from flickering the header
 * in and out. A direction change discards the progress made the other way, so an overscroll and
 * rebound never counts as a deliberate gesture.
 *
 * Deliberately Compose-runtime only (no layout or drawing): the tab shell owns one of these and
 * hands it to every screen through [LocalSakuChrome], so the header a screen draws and the nav bar
 * the shell draws always agree.
 */
@Stable
class SakuChromeState(private val triggerPx: Float = DefaultTriggerPx) {

    /** True while the chrome is slid out of the way. */
    var collapsed by mutableStateOf(false)
        private set

    /** Signed distance travelled since the last state change; positive is scrolling down. */
    private var travelled = 0f

    /** Feeds one scroll delta in pixels; positive means the content moved up under the finger. */
    fun onScroll(deltaPx: Float) {
        if (deltaPx == 0f) return
        if (travelled != 0f && (deltaPx > 0f) != (travelled > 0f)) travelled = 0f
        travelled += deltaPx
        when {
            !collapsed && travelled >= triggerPx -> collapse()
            collapsed && travelled <= -triggerPx -> expand()
        }
    }

    fun collapse() {
        collapsed = true
        travelled = 0f
    }

    fun expand() {
        collapsed = false
        travelled = 0f
    }
}

/** About a thumb's worth of travel: small enough to feel immediate, large enough to ignore jitter. */
private const val DefaultTriggerPx = 72f

/** How far the content position must move back up before the chrome returns. */
private val ChromeTrigger = 24.dp

/** Travel of the collapse animation, comfortably more than the height of a floating pill. */
private val ChromeTravel = 96.dp

/**
 * The shell's chrome state, or `null` when the screen owns its own (a pushed route with no tab bar).
 */
val LocalSakuChrome = staticCompositionLocalOf<SakuChromeState?> { null }

/** A fresh chrome state sized to [trigger] on the current density. */
@Composable
fun rememberSakuChromeState(trigger: Dp = ChromeTrigger): SakuChromeState {
    val triggerPx = with(LocalDensity.current) { trigger.toPx() }
    return remember(triggerPx) { SakuChromeState(triggerPx) }
}

/** The ambient chrome state, or a screen-local one when nothing provides it. */
@Composable
fun rememberSakuChrome(): SakuChromeState {
    val ambient = LocalSakuChrome.current
    val local = rememberSakuChromeState()
    return ambient ?: local
}

/**
 * Drives [chrome] from a scrolling container. Place it anywhere in the composition that also
 * contains the scroll modifier — it only reads the position.
 */
@Composable
fun SakuChromeScrollDriver(scrollState: ScrollState, chrome: SakuChromeState = rememberSakuChrome()) {
    LaunchedEffect(scrollState, chrome) {
        var last = scrollState.value
        snapshotFlow { scrollState.value }.collect { value ->
            if (value == 0) {
                // Back at the top there is nothing to gain from a hidden header.
                chrome.expand()
            } else {
                chrome.onScroll((value - last).toFloat())
            }
            last = value
        }
    }
}

/** [SakuChromeScrollDriver] for a lazy feed; only deltas matter, so the position can be synthetic. */
@Composable
fun SakuChromeScrollDriver(listState: LazyListState, chrome: SakuChromeState = rememberSakuChrome()) {
    LaunchedEffect(listState, chrome) {
        var last = listState.position()
        snapshotFlow { listState.position() }.collect { position ->
            if (position == 0f) {
                chrome.expand()
            } else {
                chrome.onScroll(position - last)
            }
            last = position
        }
    }
}

/**
 * The body of the position function matters only through its deltas: the first item's index
 * dominates, and the intra-item offset refines it.
 */
private fun LazyListState.position(): Float =
    firstVisibleItemIndex * ItemWeight + firstVisibleItemScrollOffset

private const val ItemWeight = 10_000f

/**
 * Slides and fades this piece of chrome out of [edge] while [state] is collapsed.
 *
 * The chrome keeps its layout slot — the header sits above the scroll container, so removing it
 * would jump the page. Translated fully outside the window it is neither visible nor hittable.
 */
@Composable
fun Modifier.sakuChrome(
    state: SakuChromeState,
    edge: SakuChromeEdge,
    travel: Dp = ChromeTravel,
): Modifier {
    val motion = SakuTheme.motion
    val visible by animateFloatAsState(
        targetValue = if (state.collapsed) 0f else 1f,
        animationSpec = tween(
            durationMillis = if (state.collapsed) {
                motion.surfaceExitDurationMillis
            } else {
                motion.surfaceEnterDurationMillis
            },
            easing = if (state.collapsed) motion.surfaceExitEasing else motion.surfaceEnterEasing,
        ),
        label = "sakuChrome",
    )
    val travelPx = with(LocalDensity.current) { travel.toPx() }
    val direction = if (edge == SakuChromeEdge.Top) -1f else 1f
    return graphicsLayer {
        translationY = (1f - visible) * travelPx * direction
        alpha = visible
    }
}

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

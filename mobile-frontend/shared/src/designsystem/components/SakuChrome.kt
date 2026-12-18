/**
 * The frame a screen wears: top bar, floating header, nav bar, scroll chrome, profile button.
 *
 * Merged from `SakuTopBar.kt`, `SakuFloatingHeader.kt`, `SakuScrollChrome.kt` and `SakuProfileButton.kt`:
 * one package, one register, and the seams between them are private helpers nobody imports.
 *
 * The navigation bar that used to live here became [SakuDock], which is a different object with a
 * different job — it carries the app's one create action — and no longer rides the collapse below.
 */
package sjrah.saku.designsystem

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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import sjrah.saku.localization.SakuStrings

/**
 * The floating header pill from the mockups: the screen's own word on the left, icon actions on the
 * right.
 *
 * Deliberately carries no brand mark. The splash and the welcome pages introduce the app; a tab root
 * that repeated the mark and the word `Saku` was identity on the third screen somebody opened, where
 * the useful word — the one that says where they are — was a subtitle in the smallest type.
 *
 * [subtitle] is still there for a flow that has something to add under its title, but a tab root does
 * not: a single line is what makes the pill 44dp instead of 50dp.
 *
 * Sits in the overlay layer above scrolling content (see [SakuChromeScaffold]) so the content can
 * scroll beneath it. Its pill surface is solid while the page rests at the top and fades to
 * transparent as the content slides under it; the bar itself never moves or hides. The scaffold
 * draws a page-coloured scrim behind it so the fading header never sits directly on scrolling text.
 */
@Composable
fun SakuTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    chrome: SakuChromeState? = LocalSakuChrome.current,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = SakuTheme.colors
    val fade = headerFade(chrome)
    // A 12dp halo reads as depth on obsidian; on porcelain it turns into a grey smudge.
    val solidElevation = if (colors.surface.luminance() > 0.5f) 4.dp else 12.dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = solidElevation * (1f - fade), shape = SakuShapes.pill, clip = false)
            .clip(SakuShapes.pill)
            .background(colors.surfaceContainerHigh.copy(alpha = 1f - fade))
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
            if (subtitle != null) {
                SakuLabel(
                    text = subtitle,
                    level = LabelLevel.Medium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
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
        contentDescription = SakuStrings.current.app.name,
        modifier = modifier.size(size),
    )
}

/**
 * The task-flow header from the mockups: a floating pill with a circular back button, a two-line
 * title and up to a few round actions.
 *
 * Unlike [SakuTopBar] (which belongs to a tab root), this header travels with a sub-flow such as
 * *Add record* and stays pinned in the overlay layer while the form scrolls underneath.
 *
 * @param leading replaces the back button; use it for a brand mark or avatar (see Saku AI).
 * @param chrome drives the pill's fade as content scrolls under the header.
 * @param actions trailing round actions, usually one or two [SakuHeaderAction]s.
 */
@Composable
fun SakuFloatingHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    leading: (@Composable RowScope.() -> Unit)? = null,
    chrome: SakuChromeState? = LocalSakuChrome.current,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val fade = headerFade(chrome)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 12.dp * (1f - fade), shape = SakuShapes.pill, clip = false)
            .clip(SakuShapes.pill)
            .background(colors.surfaceContainerHigh.copy(alpha = 1f - fade))
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
        } else if (onBack != null) {
            SakuIconButton(
                icon = SakuIcons.ArrowBack,
                contentDescription = SakuStrings.current.app.back,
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

/**
 * The notifications action shared by every header.
 *
 * Notifications have no destination yet; owning the inert tap here keeps every screen's header
 * saying the same thing until there is a screen to open.
 */
@Composable
fun SakuNotificationsAction(modifier: Modifier = Modifier) {
    SakuIconButton(
        icon = SakuIcons.Notifications,
        contentDescription = SakuStrings.current.app.openNotifications,
        onClick = {},
        modifier = modifier,
    )
}

/** The standard tab-root header actions: appearance toggle and the notifications action. */
@Composable
fun SakuTopBarActions(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SakuThemeToggle()
        SakuNotificationsAction()
    }
}

/**
 * How far the content has scrolled under the header: `0` at the top, `1` once it is fully under.
 *
 * The header never retracts or hides. It sits in a fixed overlay above the page (see
 * [SakuChromeScaffold]) and fades its own pill surface away as content slides beneath it, the way
 * Gemini's top bar stays over its feed instead of sliding out of the viewport.
 *
 * Deliberately Compose-runtime only (no layout or drawing): the tab shell owns one of these and
 * hands it to every screen through [LocalSakuChrome], so the header a screen draws and the state it
 * rides always agree.
 *
 * The dock does not take one: a primary action that hides is a primary action that is not there.
 */
@Stable
class SakuChromeState(private val fadeDistancePx: Float = DefaultFadePx) {

    /** 0 at rest; 1 once the content has scrolled fully under the header. */
    var scrollFraction: Float by mutableStateOf(0f)
        private set

    /**
     * Feeds the current scroll offset in pixels; positive means the content moved up, so the header
     * surface is fading out. Clamped to `0..1` so overscroll and long scrolls are handled alike.
     */
    fun onScroll(offsetPx: Float) {
        scrollFraction = (offsetPx / fadeDistancePx).coerceIn(0f, 1f)
    }

    /** Back to rest — used when a tab switch mounts a fresh screen. */
    fun reset() {
        scrollFraction = 0f
    }
}

/** Fallback fade distance for a state built without density: about 24dp at 2x. */
private const val DefaultFadePx = 48f

/** How far the content travels under the header before its pill is fully transparent. */
private val ChromeFadeDistance = 24.dp

/**
 * The shell's chrome state, or `null` when the screen owns its own (a pushed route with no tab bar).
 */
val LocalSakuChrome = staticCompositionLocalOf<SakuChromeState?> { null }

/** A fresh chrome state whose fade completes after [fade] of scroll on the current density. */
@Composable
fun rememberSakuChromeState(fade: Dp = ChromeFadeDistance): SakuChromeState {
    val fadePx = with(LocalDensity.current) { fade.toPx() }
    return remember(fadePx) { SakuChromeState(fadePx) }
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
 * contains the scroll modifier — it only reads the scroll offset.
 */
@Composable
fun SakuChromeScrollDriver(scrollState: ScrollState, chrome: SakuChromeState = rememberSakuChrome()) {
    LaunchedEffect(scrollState, chrome) {
        snapshotFlow { scrollState.value }.collect { value ->
            chrome.onScroll(value.toFloat())
        }
    }
}

/** [SakuChromeScrollDriver] for a lazy feed; only the distance from the top matters. */
@Composable
fun SakuChromeScrollDriver(listState: LazyListState, chrome: SakuChromeState = rememberSakuChrome()) {
    LaunchedEffect(listState, chrome) {
        snapshotFlow { listState.position() }.collect { position ->
            chrome.onScroll(position)
        }
    }
}

/**
 * The body of the position function only needs to approximate the scrolled distance from the top:
 * the first item's index dominates, and the intra-item offset refines it.
 */
private fun LazyListState.position(): Float =
    firstVisibleItemIndex * ItemWeight + firstVisibleItemScrollOffset

private const val ItemWeight = 10_000f

/**
 * The animated transparency of a header pill driven by [chrome].
 *
 * Returns `0` when there is no chrome in scope (isolated previews, static headers) so the pill stays
 * solid; otherwise `0..1` where `1` is fully transparent.
 */
@Composable
private fun headerFade(chrome: SakuChromeState?): Float {
    val motion = SakuTheme.motion
    val fade by animateFloatAsState(
        targetValue = chrome?.scrollFraction ?: 0f,
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "sakuHeaderFade",
    )
    return fade
}

/**
 * The Gemini-style chrome frame: [header] floats as a fixed overlay above [content] instead of
 * occupying a layout slot above it.
 *
 * [content] is measured at full size and receives the header's height as [topInset], so a page can
 * keep the same resting top spacing it had when the header sat above it. As the page scrolls, its
 * content travels beneath the header, whose pill surface fades via [SakuChromeState]. A
 * [scrimColor]-coloured fade is drawn behind the header while it is faded so scrolling content is
 * masked under the title and actions instead of colliding with them.
 *
 * @param chrome drives the scrim's fade; pass the same state the header uses on pushed routes.
 * @param scrimColor the page's own background colour, so the scrim blends into the page.
 */
@Composable
fun SakuChromeScaffold(
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit,
    chrome: SakuChromeState? = LocalSakuChrome.current,
    scrimColor: Color = SakuTheme.colors.surface,
    content: @Composable (topInset: Dp) -> Unit,
) {
    SubcomposeLayout(modifier) { constraints ->
        val headerPlaceables = subcompose(HeaderSlot, header)
            .map { it.measure(Constraints(maxWidth = constraints.maxWidth)) }
        val headerHeight = headerPlaceables.maxOfOrNull { it.height } ?: 0
        val topInset = headerHeight.toDp()
        val contentPlaceables = subcompose(ContentSlot) { content(topInset) }
            .map { it.measure(constraints) }
        val width = maxOf(
            constraints.minWidth,
            headerPlaceables.maxOfOrNull { it.width } ?: 0,
            contentPlaceables.maxOfOrNull { it.width } ?: 0,
        )
        val height = maxOf(
            constraints.minHeight,
            headerPlaceables.maxOfOrNull { it.height } ?: 0,
            contentPlaceables.maxOfOrNull { it.height } ?: 0,
        )
        val scrimHeight = headerHeight + ChromeScrimFalloff.roundToPx()
        val scrimHold = if (scrimHeight > 0) headerHeight.toFloat() / scrimHeight else 0f
        val scrimPlaceables = if (chrome != null && scrimHeight > 0 && width > 0) {
            subcompose(ScrimSlot) {
                SakuChromeScrim(chrome = chrome, color = scrimColor, holdFraction = scrimHold)
            }.map { it.measure(Constraints.fixed(width, scrimHeight)) }
        } else {
            emptyList()
        }
        layout(width, height) {
            contentPlaceables.forEach { it.placeRelative(0, 0) }
            scrimPlaceables.forEach { it.placeRelative(0, 0) }
            headerPlaceables.forEach { it.placeRelative(0, 0) }
        }
    }
}

/** How far below the header the page-coloured scrim fades back out into the content. */
private val ChromeScrimFalloff = 24.dp

/**
 * The page-coloured mask behind a faded header: opaque over the header's own height, then fading to
 * transparent over [ChromeScrimFalloff] so scrolling content dissolves under the chrome.
 */
@Composable
private fun SakuChromeScrim(
    chrome: SakuChromeState,
    color: Color,
    holdFraction: Float,
) {
    val fade = headerFade(chrome)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to color.copy(alpha = fade),
                        holdFraction to color.copy(alpha = fade),
                        1f to color.copy(alpha = 0f),
                    ),
                ),
            ),
    )
}

private const val HeaderSlot = "sakuChromeHeader"
private const val ContentSlot = "sakuChromeContent"
private const val ScrimSlot = "sakuChromeScrim"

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
    contentDescription: String? = null,
    size: Dp = 40.dp,
) {
    val description = contentDescription ?: SakuStrings.current.app.openProfileSettings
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
                onClickLabel = description,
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

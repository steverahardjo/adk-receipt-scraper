package sjrah.saku.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuTheme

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

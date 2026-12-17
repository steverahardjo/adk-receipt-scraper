package sjrah.saku.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import kotlin.math.abs
import kotlin.math.min
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import org.jetbrains.compose.resources.stringResource
import sjrah.saku.resources.*

/** Semantic weight of a toast; picks the icon tile colour and the default icon. */
enum class SakuToastTone { Neutral, Success, Warning, Error }

/** How long a toast stays on screen. [Indefinite] toasts only leave on action, swipe or tap. */
enum class SakuToastDuration(val millis: Long) {
    Short(2_600),
    Long(4_200),
    Indefinite(kotlin.Long.MAX_VALUE),
}

/**
 * One queued toast. Prefer [SakuToastState.show] over building these by hand.
 *
 * @param actionLabel optional trailing action ("Undo", "View"); tapping it dismisses the toast and
 *   then calls [onAction].
 */
@Immutable
data class SakuToastData(
    val message: String,
    val title: String? = null,
    val tone: SakuToastTone = SakuToastTone.Neutral,
    val duration: SakuToastDuration = SakuToastDuration.Short,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val icon: ImageVector? = null,
) {
    internal val id: Long = nextToastId()

    companion object {
        private var counter = 0L

        private fun nextToastId(): Long {
            counter += 1
            return counter
        }
    }
}

/**
 * App-wide toast queue: one toast on screen at a time, later ones wait their turn.
 *
 * Obtain it with [rememberSakuToastState] (or read [LocalSakuToast]) and call [show] from any
 * screen — the host in the app shell renders it above the tab bar.
 */
class SakuToastState {
    private val queue = mutableStateListOf<SakuToastData>()

    /** The toast currently on screen, if any. */
    val current: SakuToastData?
        get() = queue.firstOrNull()

    internal val queuedCount: Int
        get() = queue.size

    /** Enqueues [toast]; the oldest pending toast is dropped once [MaxQueued] are waiting. */
    fun show(toast: SakuToastData) {
        if (queue.size >= MaxQueued) queue.removeAt(queue.lastIndex)
        queue.add(toast)
    }

    /** Convenience overload for the common case: a short, iconless message. */
    fun show(
        message: String,
        tone: SakuToastTone = SakuToastTone.Neutral,
        title: String? = null,
        duration: SakuToastDuration = SakuToastDuration.Short,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
    ) = show(
        SakuToastData(
            message = message,
            title = title,
            tone = tone,
            duration = duration,
            actionLabel = actionLabel,
            onAction = onAction,
        ),
    )

    /** Dismisses the visible toast, revealing the next one if anything is queued. */
    fun dismiss() {
        queue.removeFirstOrNull()
    }

    internal fun dismiss(id: Long) {
        queue.removeAll { it.id == id }
    }

    private companion object {
        const val MaxQueued = 3
    }
}

/** Remembers a [SakuToastState]. Hoist it to the shell so every screen shares one queue. */
@Composable
fun rememberSakuToastState(): SakuToastState = remember { SakuToastState() }

/**
 * Toast queue for the current window. Provided by the app shell, so feature code can just call
 * `LocalSakuToast.current.show("Saved")` without threading state through every screen.
 */
val LocalSakuToast = compositionLocalOf<SakuToastState?> { null }

/** Provides [state] to [content] so descendants can enqueue toasts. */
@Composable
fun SakuToastProvider(state: SakuToastState, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSakuToast provides state, content = content)
}

/**
 * Renders the queue as a floating card pinned to the bottom of its parent.
 *
 * Place it in the app shell *above* the tab bar and pass the bar's height as [bottomPadding] so the
 * card never covers navigation.
 */
@Composable
fun SakuToastHost(
    state: SakuToastState,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp,
    horizontalPadding: Dp = SakuTheme.spacing.pageMargin,
) {
    val motion = SakuTheme.motion
    val visible = state.current

    LaunchedEffect(visible?.id) {
        val toast = visible ?: return@LaunchedEffect
        if (toast.duration == SakuToastDuration.Indefinite) return@LaunchedEffect
        delay(toast.duration.millis)
        // Only clear the toast we waited on; a newer one may have taken its place.
        state.dismiss(toast.id)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = bottomPadding),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedContent(
            targetState = visible,
            contentKey = { it?.id },
            transitionSpec = {
                val enter = tween<Float>(motion.surfaceEnterDurationMillis, easing = motion.surfaceEnterEasing)
                val exit = tween<Float>(motion.surfaceExitDurationMillis, easing = motion.surfaceExitEasing)
                val enterSlide = tween<IntOffset>(
                    motion.surfaceEnterDurationMillis,
                    easing = motion.surfaceEnterEasing,
                )
                val exitSlide = tween<IntOffset>(
                    motion.surfaceExitDurationMillis,
                    easing = motion.surfaceExitEasing,
                )
                (
                    slideInVertically(enterSlide) { height -> height / 2 } +
                        fadeIn(enter) +
                        scaleIn(enter, initialScale = 0.96f)
                    ) togetherWith (
                    slideOutVertically(exitSlide) { height -> height / 2 } +
                        fadeOut(exit) +
                        scaleOut(exit, targetScale = 0.96f)
                    )
            },
            label = "SakuToast",
        ) { toast ->
            if (toast == null) {
                Box(Modifier.size(0.dp))
            } else {
                SwipeToDismiss(Modifier.fillMaxWidth(), onDismiss = { state.dismiss(toast.id) }) {
                    SakuToast(
                        toast = toast,
                        onDismissRequest = { state.dismiss(toast.id) },
                        modifier = Modifier.widthIn(max = 420.dp),
                    )
                }
            }
        }
    }
}

/**
 * A single toast card: tone icon tile, optional title, message, optional action and a dismiss glyph.
 *
 * Rendered by [SakuToastHost]; use [LocalSakuToast] to raise one instead of placing this directly.
 */
@Composable
fun SakuToast(
    toast: SakuToastData,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing

    // The toast is the only floating object in the system: it takes the lightest surface on
    // porcelain and the brightest container on obsidian so it always separates from the page.
    val darkSurface = colors.surface.luminance() <= 0.5f
    val container = if (darkSurface) colors.surfaceContainerHighest else colors.surfaceContainerLowest

    val accent = when (toast.tone) {
        SakuToastTone.Neutral -> colors.primary
        SakuToastTone.Success -> semantic.success
        SakuToastTone.Warning -> semantic.warning
        SakuToastTone.Error -> colors.error
    }
    val accentContainer = when (toast.tone) {
        SakuToastTone.Neutral -> colors.primaryContainer
        SakuToastTone.Success -> semantic.successContainer
        SakuToastTone.Warning -> semantic.warningContainer
        SakuToastTone.Error -> colors.errorContainer
    }
    val accentOnContainer = when (toast.tone) {
        SakuToastTone.Neutral -> colors.onPrimaryContainer
        SakuToastTone.Success -> semantic.onSuccessContainer
        SakuToastTone.Warning -> semantic.onWarningContainer
        SakuToastTone.Error -> colors.onErrorContainer
    }
    val icon = toast.icon ?: when (toast.tone) {
        SakuToastTone.Neutral -> SakuIcons.Info
        SakuToastTone.Success -> SakuIcons.CheckCircle
        SakuToastTone.Warning -> SakuIcons.Warning
        SakuToastTone.Error -> SakuIcons.Error
    }

    Row(
        modifier = modifier
            .shadow(
                elevation = if (darkSurface) 16.dp else 24.dp,
                shape = SakuShapes.md,
                clip = false,
                ambientColor = Color.Black,
                spotColor = Color.Black,
            )
            .clip(SakuShapes.md)
            .background(container)
            .border(1.dp, colors.outlineVariant, SakuShapes.md)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = spacing.lg, vertical = spacing.md),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(SakuShapes.sm)
                .background(accentContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentOnContainer,
                modifier = Modifier.size(18.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (toast.title != null) {
                SakuTitle(
                    text = toast.title,
                    level = TitleLevel.Small,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SakuBody(
                text = toast.message,
                level = BodyLevel.Small,
                color = if (toast.title == null) colors.onSurface else colors.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (toast.actionLabel != null) {
            SakuLabel(
                text = toast.actionLabel,
                level = LabelLevel.Medium,
                color = accent,
                maxLines = 1,
                modifier = Modifier
                    .clip(SakuShapes.pill)
                    .clickable(role = Role.Button) {
                        onDismissRequest()
                        toast.onAction?.invoke()
                    }
                    .padding(horizontal = spacing.sm, vertical = spacing.xs),
            )
        } else if (toast.duration == SakuToastDuration.Indefinite) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(SakuShapes.pill)
                    .clickable(role = Role.Button, onClick = onDismissRequest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = SakuIcons.Close,
                    contentDescription = stringResource(Res.string.dismiss),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * Lets a toast be flicked away vertically. The card tracks the finger, fades as it travels, and
 * springs back unless the drag passes [dismissThreshold].
 */
@Composable
private fun SwipeToDismiss(
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit,
    dismissThreshold: Dp = 36.dp,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val thresholdPx = with(LocalDensity.current) { dismissThreshold.toPx() }

    Box(
        modifier = modifier
            .graphicsLayer { translationY = offset.value }
            .alpha(1f - min(1f, abs(offset.value) / (thresholdPx * 2.5f)))
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragCancel = {
                        scope.launch { offset.animateTo(0f, spring(stiffness = Spring.StiffnessMedium)) }
                    },
                    onDragEnd = {
                        if (abs(offset.value) > thresholdPx) {
                            onDismiss()
                        } else {
                            scope.launch {
                                offset.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                            }
                        }
                    },
                ) { change, dragAmount ->
                    change.consume()
                    scope.launch { offset.snapTo(offset.value + dragAmount) }
                }
            },
    ) {
        content()
    }
}

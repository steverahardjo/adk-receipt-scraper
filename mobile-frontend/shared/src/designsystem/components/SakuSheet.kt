package sjrah.saku.designsystem.components

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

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

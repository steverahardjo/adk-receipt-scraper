package sjrah.saku.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/**
 * A capsule progress bar for budget caps and allocation shares.
 *
 * The fill animates on the 120ms state-change curve so a cap that moves after an edit slides rather
 * than jumps. Callers own the label row ("62% of $3k cap") — this is only the track.
 *
 * @param progress clamped to 0..1; values above 1 render full.
 * @param color the fill; pass [SakuTheme.semantic] warning/negative to signal an overrun.
 */
@Composable
fun SakuProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = SakuTheme.colors.primary,
    trackColor: Color = SakuTheme.colors.surfaceContainerHighest,
    height: Dp = 8.dp,
) {
    val motion = SakuTheme.motion
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(motion.surfaceEnterDurationMillis, easing = motion.surfaceEnterEasing),
        label = "SakuProgressBar",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(SakuShapes.pill)
            .background(trackColor)
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(animated, 0f..1f)
            },
    ) {
        if (animated > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .height(height)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(color),
            )
        }
    }
}

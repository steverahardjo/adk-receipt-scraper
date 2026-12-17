package sjrah.saku.feature.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuLogo
import sjrah.saku.designsystem.components.SakuTitle
import org.jetbrains.compose.resources.stringResource
import sjrah.saku.resources.*

/** Entrance: the mark settles in. */
private const val EntranceMillis = 820

/** How long the composed lockup holds before it rolls away. */
private const val HoldMillis = 520

/** The roll-out itself: the mark spins off the right edge. */
private const val RollMillis = 640

/** Rotation applied while leaving — enough to read as a rolling wheel, not a spin-in-place. */
private const val RollDegrees = 540f

/** Wall-clock budget for the whole page; the hand-off never waits on the animator. */
private const val SplashDurationMillis = 2_520L

/**
 * The starter page.
 *
 * The Saku mark — `design/brand/saku-logo.svg` — rolls in, settles, the wordmark rises under it, and
 * the mark then rolls out to the right off the screen and hands over to the welcome page.
 *
 * The scene animation runs on its own coroutine while the hand-off is driven by wall-clock time, so a
 * stalled frame clock (backgrounded window, disabled animator scale) can never strand the user here.
 *
 * @param onFinished called once, after the roll-out.
 */
@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val motion = SakuTheme.motion

    val entranceRotation = remember { Animatable(-160f) }
    val logoScale = remember { Animatable(0.5f) }
    val logoAlpha = remember { Animatable(0f) }
    val ringScale = remember { Animatable(0.25f) }
    val ringAlpha = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val wordmarkOffset = remember { Animatable(24f) }
    val rollRotation = remember { Animatable(0f) }
    val rollOffset = remember { Animatable(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surfaceContainerLowest),
    ) {
        val exitDistance = with(LocalDensity.current) { (maxWidth + 200.dp).toPx() }
        val rollSpec = tween<Float>(RollMillis, easing = CubicBezierEasing(0.45f, 0f, 1f, 1f))

        LaunchedEffect(Unit) {
            launch {
                coroutineScope {
                    launch { entranceRotation.animateTo(0f, tween(EntranceMillis, easing = motion.surfaceEnterEasing)) }
                    launch {
                        logoScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
                        )
                    }
                    launch { logoAlpha.animateTo(1f, tween(260)) }
                    launch { ringScale.animateTo(1f, tween(1_100, easing = LinearEasing)) }
                    launch { ringAlpha.animateTo(1f, tween(900, easing = LinearEasing)) }
                }
                coroutineScope {
                    launch { wordmarkAlpha.animateTo(1f, tween(360)) }
                    launch { wordmarkOffset.animateTo(0f, tween(480, easing = motion.surfaceEnterEasing)) }
                }
                delay(HoldMillis.toLong())
                coroutineScope {
                    launch { wordmarkAlpha.animateTo(0f, tween(180)) }
                    launch { rollRotation.animateTo(RollDegrees, rollSpec) }
                    rollOffset.animateTo(exitDistance, rollSpec)
                }
            }
            delay(SplashDurationMillis)
            onFinished()
        }

        // Indigo halo behind the mark: expands and fades as the logo lands.
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(180.dp)
                .graphicsLayer {
                    scaleX = ringScale.value
                    scaleY = ringScale.value
                    alpha = ringAlpha.value * 0.30f
                }
                .background(colors.primary.copy(alpha = 0.35f), CircleShape),
        )

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            SakuLogo(
                size = 96.dp,
                modifier = Modifier.graphicsLayer {
                    // Entrance settle plus the roll-out spin.
                    rotationZ = entranceRotation.value + rollRotation.value
                    translationX = rollOffset.value
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                    alpha = logoAlpha.value
                },
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = wordmarkAlpha.value
                    translationY = wordmarkOffset.value
                },
            ) {
                SakuTitle(text = "Saku", level = sjrah.saku.designsystem.components.TitleLevel.Large)
                SakuLabel(
                    text = stringResource(Res.string.splash_subtitle),
                    level = LabelLevel.Medium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

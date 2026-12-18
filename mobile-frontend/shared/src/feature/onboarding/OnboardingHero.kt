package sjrah.saku.feature.onboarding

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuLogoMark
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.SakuLogo
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.TitleLevel

/**
 * The page backdrop reused by step 1: seven bar-chart columns rising from the bottom edge behind
 * the content. Each column is a vertical indigo→emerald→transparent gradient breathing on a slow
 * wave with staggered phases, so the page never looks frozen.
 */
@Composable
internal fun OnboardingBackdrop(modifier: Modifier = Modifier) {
    val darkSurface = SakuTheme.colors.surface.luminance() <= 0.5f
    val transition = rememberInfiniteTransition(label = "onboarding-bars")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bar wave phase",
    )

    val primaryBrush = Brush.verticalGradient(
        0.0f to SakuTheme.colors.primaryContainer.copy(alpha = if (darkSurface) 0.48f else 0.26f),
        0.55f to SakuTheme.semantic.success.copy(alpha = if (darkSurface) 0.22f else 0.14f),
        1.0f to Color.Transparent,
    )
    val secondaryBrush = Brush.verticalGradient(
        0.0f to SakuTheme.colors.primary.copy(alpha = if (darkSurface) 0.34f else 0.55f),
        0.6f to SakuTheme.colors.primaryContainer.copy(alpha = if (darkSurface) 0.18f else 0.12f),
        1.0f to Color.Transparent,
    )

    BoxWithConstraints(modifier = modifier) {
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            BarHeights.forEachIndexed { index, heightFraction ->
                val wave = 0.5f + 0.5f * sin((phase + index * 0.14f) * 2f * PI.toFloat())
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(heightFraction)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 1f)
                            scaleY = 0.55f + 0.45f * wave
                            alpha = if (darkSurface) 0.35f + 0.37f * wave else 0.45f + 0.35f * wave
                        }
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(if (index % 2 == 0) primaryBrush else secondaryBrush),
                )
            }
        }

        // Oversized watermark cropped by the top-right edge, blocking the gradient like the mockup.
        Image(
            painter = rememberVectorPainter(SakuLogoMark.watermarkForDarkSurface(darkSurface)),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 32.dp, y = 96.dp)
                .size(256.dp),
        )
    }
}

private val BarHeights = listOf(0.66f, 0.80f, 0.50f, 0.83f, 0.75f, 0.66f, 0.80f)

/** The brand badge: the Saku mark inside a conic indigo→emerald ring, with a soft aura. */
@Composable
internal fun GradientLogoBadge(size: Dp = 48.dp) {
    val ringColors = listOf(
        SakuTheme.colors.primaryContainer,
        SakuTheme.colors.primary,
        SakuTheme.semantic.success,
        SakuTheme.colors.primaryContainer,
    )
    val ring = Brush.sweepGradient(ringColors)
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size * 1.3f)
                .graphicsLayer { alpha = 0.25f }
                .clip(CircleShape)
                .background(ring),
        )
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
                .background(ring)
                .padding(2.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(SakuTheme.colors.surfaceContainerLowest),
                contentAlignment = Alignment.Center,
            ) {
                SakuLogo(size = size * 0.6f)
            }
        }
    }
}

/**
 * A full-width sign-in button: circular provider mark, `title-md` label, trailing arrow.
 *
 * @param iconTint pass [Color.Unspecified] for multi-colour marks so their brand fills survive.
 */
@Composable
internal fun ProviderButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = Color.Unspecified,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SakuShapes.pill)
            .background(colors.surfaceContainerLow)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = spacing.lg, vertical = spacing.md),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        SakuTitle(
            text = label,
            level = TitleLevel.Medium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        Icon(
            imageVector = SakuIcons.ArrowForward,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(18.dp),
        )
    }
}

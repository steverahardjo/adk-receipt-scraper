package sjrah.saku.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

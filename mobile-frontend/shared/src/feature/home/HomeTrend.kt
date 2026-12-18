package sjrah.saku.feature.home

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuMotion
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.LocalSakuCurrency
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuDeltaBadge
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.designsystem.components.charts.SakuLineChart
import sjrah.saku.domain.ChartPoint
import sjrah.saku.domain.NetWorthRange
import sjrah.saku.domain.NetWorthTrend
import sjrah.saku.domain.formatMoney
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.fill
import sjrah.saku.localization.localizeDateText
import sjrah.saku.localization.netWorthRange

/**
 * What the Home hero shows: the stat grid, or one of the two net-worth windows.
 *
 * The figures above and the buttons below are not part of this: the figure is what the chart is
 * about, and logging an expense should never be a page away.
 */
internal enum class HeroPage(val range: NetWorthRange?) {
    Stats(null),
    Week(NetWorthRange.Week),
    SinceStart(NetWorthRange.SinceStart),
}

/**
 * One net-worth window: the range's move, a readout that follows the finger, and the line itself.
 *
 * The readout prints the latest reading until a scrub is in progress, so a still page always answers
 * "where am I now" and a touched page answers "what happened there".
 */
@Composable
internal fun NetWorthTrendPage(
    trend: NetWorthTrend,
    range: NetWorthRange,
    scrubIndex: Int?,
    onScrub: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val labels = strings.labels
    val currency = LocalSakuCurrency.current
    val points = remember(trend, range) { trend.series(range) }
    val chartData = remember(points, labels) {
        points.map { ChartPoint(labels.localizeDateText(it.label), it.cents / 100f) }
    }
    val index = (scrubIndex ?: points.lastIndex).coerceIn(points.indices)
    val point = points[index]
    val previous = points.getOrNull(index - 1)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuMono(
                text = strings.labels.netWorthRange(range).uppercase(),
                level = MonoLevel.Small,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
            SakuDeltaBadge(
                text = trend.changeLabel(range, currency),
                positive = trend.changeCents(range) >= 0,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                SakuMono(
                    text = labels.localizeDateText(point.caption),
                    level = MonoLevel.Small,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
                SakuTitle(
                    text = formatMoney(point.cents, currency),
                    level = TitleLevel.Medium,
                    numeric = true,
                    maxLines = 1,
                )
            }
            if (previous != null) {
                // The step into this reading: what the finger moved over, not the range total.
                val step = point.cents - previous.cents
                SakuMono(
                    text = if (step > 0) "+${formatMoney(step, currency)}" else formatMoney(step, currency),
                    level = MonoLevel.Small,
                    color = if (step >= 0) SakuTheme.semantic.positive else SakuTheme.semantic.negative,
                    maxLines = 1,
                )
            }
        }

        SakuLineChart(
            data = chartData,
            highlightIndex = index,
            onScrub = onScrub,
            height = 132.dp,
            // A balance never comes near zero, so the chart has to fill the plot with the week's
            // actual swing rather than a share of the total.
            tightRange = true,
            contentDescription = strings.home.netWorthContentDescription.fill(
                strings.labels.netWorthRange(range).lowercase(),
                trend.changeLabel(range, currency),
            ),
        )
    }
}

/**
 * The page dots under the hero: the active page is a wider pill, and each one is a way to jump
 * straight to its page — the only way back once the chart's scrub layer has the drag.
 */
@Composable
internal fun HeroPageDots(
    pages: List<HeroPage>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        pages.indices.forEach { index ->
            Box(
                modifier = Modifier
                    .clip(SakuShapes.pill)
                    .clickable(role = Role.Tab) { onSelect(index) }
                    .padding(horizontal = spacing.xs, vertical = spacing.xs),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = if (index == selectedIndex) 18.dp else 8.dp, height = 8.dp)
                        .clip(SakuShapes.pill)
                        .background(if (index == selectedIndex) colors.primary else colors.outlineVariant),
                )
            }
        }
    }
}

/**
 * Slide-and-fade between hero pages, in the direction the finger travelled.
 *
 * Same register as the pocket deck: the outgoing page leaves faster than the incoming one arrives,
 * and the container is not clipped while the two heights cross-fade.
 */
internal fun AnimatedContentTransitionScope<HeroPage>.heroPageTransition(motion: SakuMotion): ContentTransform {
    val forward = targetState.ordinal > initialState.ordinal
    val distance = { width: Int -> width / 5 }
    return (
        slideInHorizontally(
            animationSpec = tween(motion.surfaceEnterDurationMillis, easing = motion.surfaceEnterEasing),
            initialOffsetX = { width -> if (forward) distance(width) else -distance(width) },
        ) + fadeIn(tween(motion.stateChangeDurationMillis))
        ) togetherWith (
        slideOutHorizontally(
            animationSpec = tween(motion.surfaceExitDurationMillis, easing = motion.surfaceExitEasing),
            targetOffsetX = { width -> if (forward) -distance(width) else distance(width) },
        ) + fadeOut(tween(motion.stateChangeDurationMillis))
        ) using SizeTransform(clip = false)
}

/**
 * Figures that are read, not pressed: a stat, a bar, a rail of bands and a due pill.
 *
 * Merged from `SakuStatTile.kt`, `SakuProgressBar.kt`, `SakuStratifiedBar.kt` and `SakuDuePill.kt`:
 * one package, one register, and the seams between them are private helpers nobody imports.
 */
package sjrah.saku.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/**
 * One figure in a grid of four: a micro-label, a number, and an optional caption.
 *
 * Extracted from Home's private stat cell, because the same shape is right on the Funds page: the
 * number is the content, the label is a caption in front of it, and anything else is a whisper. A
 * tile that can be tapped grows a chevron instead of turning into a button — the grid keeps its
 * rhythm, and the affordance still reads.
 *
 * @param valueColor `semantic.positive` / `semantic.negative` when the figure is a delta; a plain
 *   figure stays `onSurface`.
 * @param onClick makes the whole tile a target, which is how a stat becomes a way into its screen.
 */
@Composable
fun SakuStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    valueColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    // A rounded clip here would shave the corner of the label: the tile's content is flush to its
    // own bounds, and a 12dp corner arc eats the first glyph of the top-left line. The ripple is
    // allowed to be square; the text is not allowed to be cut.
    val clickModifier = if (onClick == null) {
        Modifier
    } else {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    }

    Column(
        modifier = modifier.then(clickModifier),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        SakuLabel(
            text = label,
            level = LabelLevel.Medium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuTitle(
                text = value,
                level = TitleLevel.Medium,
                numeric = true,
                color = if (valueColor == Color.Unspecified) colors.onSurface else valueColor,
                maxLines = 1,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (onClick != null) {
                Icon(
                    imageVector = SakuIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        if (caption != null) {
            SakuMono(
                text = caption,
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/**
 * A capsule progress bar for budget caps and allocation shares.
 *
 * The fill animates on the 120ms state-change curve so a cap that moves after an edit slides rather
 * than jumps. Callers own the label row ("62% of $3k cap") — this is only the track.
 *
 * @param progress clamped to 0..1; values above 1 render full.
 * @param color the fill; pass [SakuTheme.semantic] warning/negative to signal an overrun.
 * @param secondaryProgress an uncommitted-but-known amount appended after the fill, clamped so the
 *   two segments together never exceed the track. Zero leaves the old single-fill bar.
 * @param secondaryColor the appended segment; the default is a quiet step above the surface.
 */
@Composable
fun SakuProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = SakuTheme.colors.primary,
    trackColor: Color = SakuTheme.colors.surfaceContainerHighest,
    height: Dp = 8.dp,
    secondaryProgress: Float = 0f,
    secondaryColor: Color = SakuTheme.colors.surfaceContainerHighest,
) {
    val motion = SakuTheme.motion
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(motion.surfaceEnterDurationMillis, easing = motion.surfaceEnterEasing),
        label = "SakuProgressBar",
    )
    val animatedSecondary by animateFloatAsState(
        targetValue = secondaryProgress.coerceAtLeast(0f),
        animationSpec = tween(motion.surfaceEnterDurationMillis, easing = motion.surfaceEnterEasing),
        label = "SakuProgressBar secondary",
    )
    val combined = (animated + animatedSecondary).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(SakuShapes.pill)
            .background(trackColor)
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(combined, 0f..1f)
            },
    ) {
        // Draw the combined extent in the secondary colour first, then lay the solid fill over it:
        // the visible remainder is exactly the committed segment appended to spent.
        if (combined > animated) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(combined)
                    .height(height)
                    .background(secondaryColor),
            )
        }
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

/**
 * One band of [SakuStratifiedBar]: what it is, what it holds, and how much of the whole it is.
 *
 * All labels are already formatted — the bar is composition, not arithmetic, so the caller decides
 * whether `$14,250` is printed compactly or in full.
 */
@Immutable
data class SakuStratum(
    val label: String,
    val amountLabel: String,
    /** 0f..1f of the rail; values are normalised against the sum, so they need not add up exactly. */
    val fraction: Float,
    val color: Color,
)

/**
 * The one gradient in the app: a stacked rail of where the money sits, with a legend under it.
 *
 * Liquid and illiquid are drawn as two bands of the same bar rather than two cards, because the
 * question they answer — "how much of my net worth is actually spendable" — is a ratio, and a ratio
 * wants one rail. The rail itself is a gradient from the first band's colour into the second's, so the
 * seam reads as a spectrum rather than as a border.
 *
 * The legend is not decoration either: a two-band bar carries two numbers, and the numbers are the
 * content. Each legend row can be a way into its band when the host supplies [onSelectStratum].
 *
 * @param onSelectStratum index of the band a legend row was tapped; omit for a read-only summary.
 */
@Composable
fun SakuStratifiedBar(
    strata: List<SakuStratum>,
    modifier: Modifier = Modifier,
    onSelectStratum: ((Int) -> Unit)? = null,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val total = strata.sumOf { it.fraction.toDouble() }.toFloat()
    // Widths are the stratum's share of the rail, with a floor so a 2% band is still a visible tick.
    val weights = strata.map { if (total <= 0f) 1f else (it.fraction / total).coerceAtLeast(0.04f) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(RailHeight)
                .clip(SakuShapes.pill)
                .background(colors.surfaceContainerHighest),
            horizontalArrangement = Arrangement.spacedBy(BandGap),
        ) {
            strata.forEachIndexed { index, stratum ->
                val next = strata.getOrNull(index + 1)
                val band = Modifier
                    .weight(weights[index])
                    .height(RailHeight)
                    .clip(SakuShapes.pill)
                // Each band fades towards the next, so the rail reads as one object; the last band
                // has nowhere to fade to and stays flat.
                Box(
                    modifier = if (next == null) {
                        band.background(stratum.color)
                    } else {
                        band.background(Brush.horizontalGradient(listOf(stratum.color, next.color)))
                    },
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            strata.forEachIndexed { index, stratum ->
                val rowModifier = if (onSelectStratum == null) {
                    Modifier
                } else {
                    Modifier
                        .clip(SakuShapes.sm)
                        .clickable(role = Role.Button) { onSelectStratum(index) }
                }
                Row(
                    modifier = rowModifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(SakuShapes.pill)
                            .background(stratum.color),
                    )
                    SakuLabel(
                        text = stratum.label,
                        level = LabelLevel.Medium,
                        color = colors.onSurface,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    SakuMono(
                        text = stratum.amountLabel,
                        level = MonoLevel.Small,
                        color = colors.onSurface,
                        maxLines = 1,
                    )
                    SakuMono(
                        text = "${(stratum.fraction * 100).roundToInt()}%",
                        level = MonoLevel.Caption,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(start = spacing.xs),
                    )
                }
            }
        }
    }
}

/** 10dp: thick enough to carry a gradient, thin enough to stay a rail rather than a chart. */
private val RailHeight = 10.dp

/** The seam between bands; a hairline gap so two colours never have to touch. */
private val BandGap = 4.dp

/**
 * How a due pill reads: the four words a scheduled row can end in, as colours.
 *
 * The design system does not know what a commitment is, so it is told the tone rather than the state.
 * `Overdue` is the only tone that means "do something"; the other three are all a settled answer or a
 * quiet one, which is why only one of them is allowed to shout.
 */
enum class SakuDueTone(val label: String) {
    Due("Due"),
    Overdue("Overdue"),
    Paid("Paid"),
    Cancelled("Cancelled"),
}

/**
 * The pill at the end of a scheduled row: `Due`, `Overdue`, `Paid`, `Cancelled`.
 *
 * Same geometry as [SakuTag] — 12dp corners, 2dp vertical padding — so a schedule's pills line up
 * with the ledger's tags when a transaction and a bill are read in the same column. Mono, because
 * every other status word in the app is mono and a status is a token, not a sentence.
 *
 * @param text the word to print; defaults to the tone's own label.
 * @param tone the state, which decides the colours:
 *   `Due` neutral, `Overdue` coral, `Paid` emerald, `Cancelled` muted.
 */
@Composable
fun SakuDuePill(
    tone: SakuDueTone,
    modifier: Modifier = Modifier,
    text: String = tone.label,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic

    val container = when (tone) {
        SakuDueTone.Due -> colors.surfaceContainerHigh
        // A tint rather than a fill: a 10% coral is a stamp, a solid one is a button.
        SakuDueTone.Overdue -> semantic.negative.copy(alpha = 0.14f)
        SakuDueTone.Paid -> semantic.positive.copy(alpha = 0.14f)
        SakuDueTone.Cancelled -> Color.Transparent
    }
    val content = when (tone) {
        SakuDueTone.Due -> colors.onSurfaceVariant
        SakuDueTone.Overdue -> semantic.negative
        SakuDueTone.Paid -> semantic.positive
        SakuDueTone.Cancelled -> colors.onSurfaceVariant.copy(alpha = 0.6f)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(container)
            .padding(horizontal = SakuTheme.spacing.xs, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SakuMono(
            text = text.uppercase(),
            level = MonoLevel.Caption,
            color = content,
            maxLines = 1,
        )
    }
}

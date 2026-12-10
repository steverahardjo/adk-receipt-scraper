package sjrah.saku.designsystem.components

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
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import kotlin.math.roundToInt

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

package sjrah.saku.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme

/**
 * One thing on a schedule: when, what, how much, and how it stands.
 *
 * The day cell is the leading element instead of an icon, because the date *is* the content of a
 * schedule — a bill's merchant glyph is decoration, and a row without it still reads. The cell shows
 * the day over the month so two rows for the same day look alike and a month boundary is visible
 * without reading the sentence.
 *
 * The register is spending's, not the vault's: Geist for the title, mono for the meta and the figure,
 * and a filled row inside a 24dp card. A commitment is a plan, which is spending — the vault's
 * hairlines are for what is already held.
 *
 * @param day `18` — the day of the month, printed in the cell.
 * @param month `DEC` — already shortened; the cell uppercases nothing on the caller's behalf.
 * @param amount `$180.00` or `Amount TBD`; the caller decides which, because only the domain knows
 *   whether a figure exists.
 * @param tone the pill's state, which also decides whether the row reads as done: `Paid` and
 *   `Cancelled` dim the title and the figure, so a settled row no longer competes with an open one.
 * @param showDivider draws the hairline above the row, matching [SakuListRow].
 * @param onClick opens the item's detail; omit to make the row read-only.
 */
@Composable
fun SakuCommitmentRow(
    day: String,
    month: String,
    title: String,
    meta: String,
    amount: String,
    tone: SakuDueTone,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val motion = SakuTheme.motion
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val settled = tone == SakuDueTone.Paid || tone == SakuDueTone.Cancelled

    val rowColor by animateColorAsState(
        targetValue = if (hovered && onClick != null) colors.surfaceContainer else Color.Transparent,
        animationSpec = tween(motion.stateChangeDurationMillis, easing = motion.stateChangeEasing),
        label = "SakuCommitmentRow hover",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.outlineVariant),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowColor)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interaction,
                            indication = ripple(bounded = true),
                            role = Role.Button,
                            onClick = onClick,
                        )
                    } else {
                        Modifier
                    },
                )
                .padding(vertical = spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuDayCell(day = day, month = month)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SakuBody(
                    text = title,
                    level = BodyLevel.Medium,
                    maxLines = 1,
                    color = if (settled) colors.onSurfaceVariant else Color.Unspecified,
                )
                SakuMono(
                    text = meta,
                    level = MonoLevel.Caption,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SakuMono(
                    text = amount,
                    level = MonoLevel.Small,
                    color = if (settled) colors.onSurfaceVariant else colors.onSurface,
                    maxLines = 1,
                )
                SakuDuePill(tone = tone)
            }
        }
    }
}

/**
 * `18` over `DEC` on a high surface: the date as a token, not a sentence.
 *
 * Shared by the schedule row and the detail sheet that opens from it, so the day a row advertises is
 * drawn the same way once the row is open — a sheet that restated the date in a third style would make
 * the reader re-find it.
 *
 * @param large the sheet's size: the same cell, 16sp taller, for the one place the date is the subject.
 */
@Composable
fun SakuDayCell(
    day: String,
    month: String,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(
        modifier = modifier
            .widthIn(min = if (large) 56.dp else 40.dp)
            .clip(SakuShapes.sm)
            .background(colors.surfaceContainerHigh)
            .padding(
                vertical = if (large) spacing.sm else spacing.xs,
                horizontal = spacing.xs,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (large) 2.dp else 1.dp),
    ) {
        SakuText(
            text = day,
            style = SakuTheme.type.titleMedium.copy(fontSize = if (large) 22.sp else 16.sp),
            color = colors.onSurface,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        SakuMono(
            text = month.uppercase(),
            level = MonoLevel.Caption,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

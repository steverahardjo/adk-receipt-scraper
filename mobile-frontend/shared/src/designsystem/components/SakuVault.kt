/**
 * The vault's register — hairlines, group headers, rows — and the goal card that reads like one.
 *
 * Merged from `SakuVault.kt` and `SakuGoalCard.kt`:
 * one package, one register, and the seams between them are private helpers nobody imports.
 */
package sjrah.saku.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.fill

/**
 * The vault's shape token: 12dp, not the 24dp of a spending card.
 *
 * Wealth in this app is drawn as a ledger — a sheet of hairline rows — rather than a stack of filled
 * pockets. The radius is the whole difference at a glance, so it is named here instead of being a
 * literal every row has to agree on.
 */
val SakuVaultShape: RoundedCornerShape = RoundedCornerShape(12.dp)

/** One hairline rule. `outlineVariant`, because `outline` disappears on porcelain in light mode. */
@Composable
fun SakuHairline(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(SakuTheme.colors.outlineVariant),
    )
}

/**
 * The `group-header` of the vault: an uppercase mono caption, a rule that fills the gap, and the
 * group's mono total.
 *
 * The rule is the point. A filled header tile would compete with the rows underneath it; a line says
 * "everything below belongs together" and then gets out of the way.
 *
 * @param caption the mono micro-label — already uppercase, or uppercased here if it is not.
 * @param total the group's figure, right-aligned; pass null for a header that has no subtotal.
 */
@Composable
fun SakuGroupHeader(
    caption: String,
    modifier: Modifier = Modifier,
    total: String? = null,
    /** Tint for the caption — `primary` when the group is the one the caller came for. */
    captionColor: Color = SakuTheme.colors.onSurfaceVariant,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SakuMono(
            text = caption.uppercase(),
            level = MonoLevel.Caption,
            color = captionColor,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(colors.outlineVariant),
        )
        if (total != null) {
            SakuMono(
                text = total,
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/**
 * One holding, as a row on the vault sheet: a badge, what it is, its masked metadata, its figure.
 *
 * Not a card. The whole register exists so a lane of eight holdings reads as a list you can scan down
 * the right edge, and eight filled 24dp cards is eight things to look at instead of one column of
 * numbers.
 *
 * @param amountColor pass `semantic.negative` for something owed — the figure carries the sign the
 *   amount already has, so an owed card reads as a liability rather than as a small asset.
 * @param deltaLabel `+8.6%` / `Owed` — the mono tail under the figure; omitted when blank.
 * @param badge the glyph drawn in the leading tile; the Funds page keys it off the kind.
 * @param onLongClick reserved for a holding's detail overlay, which does not exist yet.
 */
@Composable
fun SakuVaultRow(
    name: String,
    meta: String,
    amount: String,
    modifier: Modifier = Modifier,
    badge: ImageVector? = null,
    badgeTint: Color = SakuTheme.colors.onSurfaceVariant,
    amountColor: Color = SakuTheme.colors.onSurface,
    deltaLabel: String = "",
    deltaColor: Color = SakuTheme.colors.onSurfaceVariant,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SakuVaultShape)
            .then(
                when {
                    onLongClick != null -> Modifier.combinedClickable(
                        onClick = { onClick?.invoke() },
                        onLongClick = onLongClick,
                    )

                    onClick != null -> Modifier.clickable(role = Role.Button, onClick = onClick)

                    else -> Modifier
                },
            )
            .padding(horizontal = spacing.sm, vertical = spacing.md),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (badge != null) {
            Box(
                modifier = Modifier
                    .size(BadgeSize)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = badge,
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SakuBody(
                text = name,
                level = BodyLevel.Medium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            SakuMono(
                text = meta,
                level = MonoLevel.Small,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                // Truncation is fine here; a clipped mid-glyph is not. The row is a ledger line,
                // and the right edge is where the figure lives.
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SakuMono(
                text = amount,
                level = MonoLevel.Medium,
                color = amountColor,
                maxLines = 1,
            )
            if (deltaLabel.isNotBlank()) {
                SakuMono(
                    text = deltaLabel,
                    level = MonoLevel.Small,
                    color = deltaColor,
                    maxLines = 1,
                )
            }
        }
    }
}

/** The 32dp a vault badge takes, named so the rows and the goal cards keep the same left edge. */
internal val BadgeSize: Dp = 32.dp

/**
 * One savings goal: what it is for, how far along it is, and the one thing you can do about it.
 *
 * The rail is the content — a goal is a ratio — and the `$12,000 of $40,000` pair under the title is
 * what the rail is drawing. [fundedLabel] and [targetLabel] stay separate arguments so the pair can
 * be set on one mono row with two weights, rather than as a string the caller had to format.
 *
 * @param caption `Jun 2027 · on pace` — the due date, then whatever the pace says. The card does not
 *   compute pace: it does not know today, and a goal that lies about being on track is worse than one
 *   that says nothing.
 * @param matured replaces the `Fund` action with a `MATURED` label: a goal past its month is no longer
 *   waiting for contributions, and offering the button would invite funding a deadline that is gone.
 * @param onFund the tonal `Fund` action; omit to make the card read-only.
 */
@Composable
fun SakuGoalCard(
    title: String,
    fundedLabel: String,
    targetLabel: String,
    progress: Float,
    caption: String,
    modifier: Modifier = Modifier,
    matured: Boolean = false,
    onFund: (() -> Unit)? = null,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current.components
    val clamped = progress.coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SakuTitle(
                    text = title,
                    level = TitleLevel.Small,
                    maxLines = 1,
                    )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SakuMono(
                        text = fundedLabel,
                        level = MonoLevel.Small,
                        color = semantic.positive,
                        maxLines = 1,
                    )
                    SakuMono(
                        text = strings.ofTargetTemplate.fill(targetLabel),
                        level = MonoLevel.Small,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            when {
                matured -> SakuMono(
                    text = strings.matured,
                    level = MonoLevel.Caption,
                    color = semantic.positive,
                    maxLines = 1,
                )

                onFund != null -> SakuChip(
                    text = strings.fund,
                    onClick = onFund,
                    containerColor = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                )
            }
        }

        SakuProgressBar(
            progress = clamped,
            color = semantic.positive,
            trackColor = colors.surfaceContainerHighest,
            height = 6.dp,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuMono(
                text = caption,
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            SakuMono(
                text = "${(clamped * 100).roundToInt()}%",
                level = MonoLevel.Caption,
                color = if (clamped >= 1f) semantic.positive else colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

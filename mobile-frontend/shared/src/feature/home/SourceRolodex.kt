package sjrah.saku.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuHeadline
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuTag
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.designsystem.components.HeadlineLevel

/** One wallet, e-wallet or investment account in the Sources & pockets deck. */
@Immutable
data class SakuSource(
    val brand: String,
    val initials: String,
    val type: String,
    val account: String,
    val amount: String,
    val status: String,
    val statusIsPositive: Boolean = true,
)

internal val sampleSources = listOf(
    SakuSource(
        brand = "Bank Jago",
        initials = "JG",
        type = "Bank",
        account = "Daily spend · •••• 4821",
        amount = "$1,850.00",
        status = "62% of $3k cap",
    ),
    SakuSource(
        brand = "GoPay",
        initials = "GP",
        type = "E-Wallet",
        account = "Quick pay · •••• 9104",
        amount = "$420.50",
        status = "Synced 2m ago",
    ),
    SakuSource(
        brand = "BCA Savings",
        initials = "BC",
        type = "Emergency",
        account = "Runway · •••• 7732",
        amount = "$12,400.00",
        status = "+4.2%",
    ),
    SakuSource(
        brand = "Vanguard",
        initials = "VG",
        type = "S&P 500 Core",
        account = "Auto-invest · •••• 3019",
        amount = "$28,179.50",
        status = "+8.6%",
    ),
)

/**
 * The Bank Jago-inspired rolodex: one pocket card at a time with prev/next stepping and page dots.
 *
 * A second, slightly inset card face behind the active one supplies the stacked-deck depth cue the
 * mockup uses instead of a drop shadow.
 */
@Composable
fun SourceRolodex(
    sources: List<SakuSource>,
    modifier: Modifier = Modifier,
    initialIndex: Int = 0,
) {
    if (sources.isEmpty()) return
    val spacing = SakuTheme.spacing
    val colors = SakuTheme.colors
    var index by remember { mutableStateOf(initialIndex.coerceIn(0, sources.lastIndex)) }
    val motion = SakuTheme.motion

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        Column {
            // Stacked deck depth cue: a shorter card face peeking out above the active card.
            Box(
                modifier = Modifier
                    .padding(horizontal = spacing.lg)
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                    .background(colors.surfaceContainerHigh),
            )
            AnimatedContent(
                targetState = index,
                transitionSpec = {
                    fadeIn(tween(motion.stateChangeDurationMillis)) togetherWith
                        fadeOut(tween(motion.stateChangeDurationMillis))
                },
                label = "SourceCard",
            ) { current ->
                SourceCard(
                    source = sources[current],
                    position = current + 1,
                    total = sources.size,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuChip(
                text = "Prev source",
                onClick = { index = (index - 1 + sources.size) % sources.size },
                leadingIcon = SakuIcons.ChevronLeft,
                contentColor = colors.onSurface,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                sources.indices.forEach { dot ->
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(SakuShapes.pill)
                            .background(if (dot == index) colors.primary else colors.outlineVariant),
                    )
                }
            }

            SakuChip(
                text = "Next source",
                onClick = { index = (index + 1) % sources.size },
                trailingIcon = SakuIcons.ChevronRight,
                containerColor = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun SourceCard(
    source: SakuSource,
    position: Int,
    total: Int,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SakuShapes.lg)
            .background(colors.surfaceContainer)
            .padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandBadge(text = source.initials)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SakuTitle(text = source.brand, level = TitleLevel.Medium, maxLines = 1)
                    SakuTag(text = source.type)
                }
                SakuMono(
                    text = source.account,
                    level = sjrah.saku.designsystem.components.MonoLevel.Small,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            SakuMono(
                text = "$position / $total",
                level = sjrah.saku.designsystem.components.MonoLevel.Small,
                color = colors.primary,
                maxLines = 1,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.Bottom,
        ) {
            SakuHeadline(
                text = source.amount,
                level = HeadlineLevel.Large,
                numeric = true,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            SakuMono(
                text = source.status,
                level = sjrah.saku.designsystem.components.MonoLevel.Small,
                color = if (source.statusIsPositive) SakuTheme.semantic.positive else colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** Two-column grid of the same pockets, the alternate view behind the Rolodex/Grid toggle. */
@Composable
fun SourceGrid(
    sources: List<SakuSource>,
    modifier: Modifier = Modifier,
) {
    val spacing = SakuTheme.spacing
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        sources.chunked(2).forEach { rowSources ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                rowSources.forEach { source ->
                    SourceGridCard(source = source, modifier = Modifier.weight(1f))
                }
                if (rowSources.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SourceGridCard(
    source: SakuSource,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(
        modifier = modifier
            .clip(SakuShapes.lg)
            .background(colors.surfaceContainerLow)
            .padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuLabel(
                text = source.brand,
                level = LabelLevel.Large,
                color = colors.onSurface,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            SakuMono(
                text = source.account.takeLast(4),
                level = sjrah.saku.designsystem.components.MonoLevel.Small,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            SakuTitle(
                text = source.amount,
                level = TitleLevel.Large,
                numeric = true,
                maxLines = 1,
            )
            SakuLabel(
                text = source.type,
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BrandBadge(text: String) {
    val colors = SakuTheme.colors
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(SakuShapes.md)
            .background(colors.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        SakuLabel(
            text = text,
            level = LabelLevel.Medium,
            color = colors.onPrimaryContainer,
            maxLines = 1,
        )
    }
}

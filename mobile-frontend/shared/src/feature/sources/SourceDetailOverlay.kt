package sjrah.saku.feature.sources

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.localization.SakuStrings
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuDisplay
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuProgressBar
import sjrah.saku.designsystem.components.SakuTag
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.designsystem.SakuIcons

/**
 * The long-press detail card for a pocket: balance, cap usage, this month's figures, the last two
 * transactions and the actions the mockups leave implicit. *Set cap* hands off to the budget screen,
 * which owns the caps — and is omitted when the caller has no cap to offer, which is the case for a
 * vault holding reached from Funds. *Open pocket* only dismisses while there is no pocket-ledger
 * route yet.
 *
 * Rendered in its own [Popup] window so it floats above the tab bar and the scrolling page rather
 * than being clipped by the home layout.
 */
@Composable
fun SourceDetailOverlay(
    source: SakuSource,
    onDismiss: () -> Unit,
    /** Omitted when the caller has no cap to hand off to — a vault holding, not a spending pocket. */
    onSetCap: (() -> Unit)? = null,
) {
    val colors = SakuTheme.colors
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val progress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(SakuTheme.motion.surfaceEnterDurationMillis, easing = EaseOutCubic),
        label = "source detail",
    )
    val scrimInteraction = remember { MutableInteractionSource() }

    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, dismissOnClickOutside = true, dismissOnBackPress = true),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.scrim.copy(alpha = 0.6f * progress))
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null,
                        onClick = onDismiss,
                    ),
            )

            SourceDetailCard(
                source = source,
                onDismiss = onDismiss,
                onSetCap = onSetCap,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 20.dp)
                    .graphicsLayer {
                        alpha = progress
                        val scale = 0.94f + 0.06f * progress
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }
    }
}

/** The card face of [SourceDetailOverlay]; public so previews can render it without the popup. */
@Composable
fun SourceDetailCard(
    source: SakuSource,
    onDismiss: () -> Unit,
    onSetCap: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(
        modifier = modifier
            .widthIn(max = 420.dp)
            .heightIn(max = 620.dp)
            .shadow(
                elevation = 24.dp,
                shape = SakuShapes.xl,
                clip = false,
                ambientColor = Color.Black,
                spotColor = Color.Black,
            )
            .clip(SakuShapes.xl)
            .background(colors.surfaceContainerLow)
            .border(1.dp, colors.outlineVariant, SakuShapes.xl)
            .verticalScroll(rememberScrollState())
            .padding(bottom = spacing.lg),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.lg, end = spacing.sm, top = spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DetailBrandBadge(text = source.initials)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SakuTitle(text = source.brand, level = TitleLevel.Large, maxLines = 1)
                    SakuTag(text = source.type)
                }
                SakuMono(
                    text = source.account,
                    level = MonoLevel.Small,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            SakuIconButton(
                icon = SakuIcons.Close,
                contentDescription = SakuStrings.current.sources.closeDetails,
                onClick = onDismiss,
                containerColor = colors.surfaceContainer,
                size = 36.dp,
                iconSize = 16.dp,
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            SakuLabel(
                text = SakuStrings.current.sources.currentBalance,
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
            )
            SakuDisplay(text = source.amount, mobile = true, numeric = true)
        }

        Column(
            modifier = Modifier.padding(horizontal = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SakuLabel(
                    text = source.barLabel,
                    level = LabelLevel.Medium,
                    color = colors.onSurfaceVariant,
                )
                SakuMono(
                    text = source.barValue,
                    level = MonoLevel.Small,
                    color = if (source.capOverrun) colors.error else colors.primary,
                )
            }
            SakuProgressBar(
                progress = source.barFraction,
                color = if (source.capOverrun) colors.error else colors.primary,
                height = 10.dp,
            )
            SakuLabel(
                text = source.barCaption,
                level = LabelLevel.Small,
                color = colors.onSurfaceVariant,
            )
        }

        if (source.stats.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .padding(horizontal = spacing.lg)
                    .padding(top = spacing.lg)
                    .fillMaxWidth()
                    .clip(SakuShapes.md)
                    .background(colors.surfaceContainer)
                    .padding(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                source.stats.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                        row.forEach { stat ->
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                SakuLabel(
                                    text = stat.label,
                                    level = LabelLevel.Small,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                )
                                SakuTitle(
                                    text = stat.value,
                                    level = TitleLevel.Small,
                                    numeric = true,
                                    maxLines = 1,
                                )
                            }
                        }
                        if (row.size == 1) Box(Modifier.weight(1f))
                    }
                }
            }
        }

        if (source.activity.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .padding(horizontal = spacing.lg)
                    .padding(top = spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                SakuLabel(
                    text = SakuStrings.current.sources.recentActivity,
                    level = LabelLevel.Medium,
                    color = colors.onSurfaceVariant,
                )
                source.activity.forEach { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(SakuShapes.sm)
                                .background(colors.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = entry.icon,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                        ) {
                            SakuBody(
                                text = entry.title,
                                level = BodyLevel.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            SakuMono(
                                text = entry.subtitle,
                                level = MonoLevel.Small,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        SakuMono(
                            text = entry.amount,
                            level = MonoLevel.Small,
                            color = colors.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg)
                .padding(top = spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            SakuButton(
                text = SakuStrings.current.sources.openPocket,
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
            if (onSetCap != null) {
                SakuButton(
                    text = SakuStrings.current.sources.setCap,
                    onClick = onSetCap,
                    variant = SakuButtonVariant.Tonal,
                )
            }
        }
    }
}

@Composable
private fun DetailBrandBadge(text: String) {
    val colors = SakuTheme.colors
    Box(
        modifier = Modifier
            .size(44.dp)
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

package sjrah.saku.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuHeadline
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuCardFace
import sjrah.saku.designsystem.components.SakuCardFaces
import sjrah.saku.designsystem.components.SakuCardNetwork
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuPaymentCard
import sjrah.saku.designsystem.components.SakuTag
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.designsystem.components.HeadlineLevel

/** How far one card behind the active one peeks above it. */
private val DeckPeek = 8.dp

/** What the account's card is printed with — the deck draws it exactly like the plastic. */
@Immutable
data class SakuCardVisual(
    val product: String,
    val number: String,
    val expiry: String,
    val network: SakuCardNetwork?,
    val face: SakuCardFace,
    val holder: String = "SARA RAHMAWATI",
    val badge: String? = null,
)

/** One wallet, e-wallet or investment account in the Sources & pockets deck. */
@Immutable
data class SakuSource(
    val brand: String,
    val initials: String,
    val type: String,
    val card: SakuCardVisual,
    val account: String,
    val amount: String,
    val status: String,
    val statusIsPositive: Boolean = true,
    // Long-press detail card
    val barLabel: String = "Share of net worth",
    val barValue: String = "",
    val barFraction: Float = 0f,
    val barCaption: String = "",
    val capOverrun: Boolean = false,
    val stats: List<SourceStat> = emptyList(),
    val activity: List<SourceActivity> = emptyList(),
)

/** A label/value pair in the pocket detail card. */
@Immutable
data class SourceStat(val label: String, val value: String)

/** A recent transaction row in the pocket detail card. */
@Immutable
data class SourceActivity(
    val title: String,
    val subtitle: String,
    val amount: String,
    val icon: ImageVector,
)

internal val sampleSources = listOf(
    SakuSource(
        brand = "Bank Jago",
        initials = "JG",
        card = SakuCardVisual(
            product = "Everyday debit",
            number = "•••• •••• •••• 4821",
            expiry = "09/29",
            network = SakuCardNetwork.Visa,
            face = SakuCardFaces.Jago,
            badge = "Debit",
        ),
        type = "Bank",
        account = "Daily spend · •••• 4821",
        amount = "$1,850.00",
        status = "62% of $3k cap",
        barLabel = "Spent this month",
        barValue = "62%",
        barFraction = 0.62f,
        barCaption = "$1,150 of $3,000 · $1,850 left",
        stats = listOf(
            SourceStat("Daily avg", "$38.33"),
            SourceStat("Cap left", "$1,850.00"),
            SourceStat("This month", "$1,150.00"),
            SourceStat("Synced", "2m ago"),
        ),
        activity = listOf(
            SourceActivity("Blue Bottle Coffee", "Daily spend · 08:15", "-$6.75", SakuIcons.LocalCafe),
            SourceActivity("Whole Foods Market", "Daily spend · Yesterday", "-$84.20", SakuIcons.ShoppingBag),
        ),
    ),
    SakuSource(
        brand = "GoPay",
        initials = "GP",
        card = SakuCardVisual(
            product = "GoPay wallet",
            number = "•••• •••• •••• 9104",
            expiry = "12/28",
            network = SakuCardNetwork.Gpn,
            face = SakuCardFaces.GoPay,
            badge = "E-wallet",
        ),
        type = "E-Wallet",
        account = "Quick pay · •••• 9104",
        amount = "$420.50",
        status = "Synced 2m ago",
        barLabel = "Share of net worth",
        barValue = "1%",
        barFraction = 0.01f,
        barCaption = "No monthly cap · $420.50 available",
        stats = listOf(
            SourceStat("Top-ups", "$600.00"),
            SourceStat("Spent", "$420.50"),
            SourceStat("Fees", "$1.20"),
            SourceStat("Synced", "2m ago"),
        ),
        activity = listOf(
            SourceActivity("Gojek ride", "Transport · Today", "-$3.40", SakuIcons.DirectionsCar),
            SourceActivity("Top-up", "Transfer · Dec 3", "+$200.00", SakuIcons.SwapHoriz),
        ),
    ),
    SakuSource(
        brand = "BCA Savings",
        initials = "BC",
        card = SakuCardVisual(
            product = "Runway savings",
            number = "•••• •••• •••• 7732",
            expiry = "03/30",
            network = SakuCardNetwork.Mastercard,
            face = SakuCardFaces.Bca,
            badge = "Savings",
        ),
        type = "Emergency",
        account = "Runway · •••• 7732",
        amount = "$12,400.00",
        status = "+4.2%",
        barLabel = "Runway covered",
        barValue = "5.6 mos",
        barFraction = 0.7f,
        barCaption = "$2,210/mo burn · target 8 months",
        stats = listOf(
            SourceStat("APY", "4.2%"),
            SourceStat("Interest", "+$43.40"),
            SourceStat("Deposits", "$800.00"),
            SourceStat("Synced", "1h ago"),
        ),
        activity = listOf(
            SourceActivity("Monthly sweep", "Transfer · Dec 1", "+$300.00", SakuIcons.Autorenew),
            SourceActivity("Interest payment", "Bank · Nov 30", "+$43.40", SakuIcons.AccountBalance),
        ),
    ),
    SakuSource(
        brand = "Vanguard",
        initials = "VG",
        card = SakuCardVisual(
            product = "S&P 500 Core · 0.03% ER",
            number = "AUTO-INVEST · $590/MO",
            expiry = "",
            network = null,
            face = SakuCardFaces.Graphite,
            badge = "Invested",
        ),
        type = "S&P 500 Core",
        account = "Auto-invest · •••• 3019",
        amount = "$28,179.50",
        status = "+8.6%",
        barLabel = "Allocation",
        barValue = "66%",
        barFraction = 0.66f,
        barCaption = "0.03% ER · auto-invest $590/mo",
        stats = listOf(
            SourceStat("30d", "+8.6%"),
            SourceStat("Unrealised", "+$2,240.00"),
            SourceStat("Contributed", "$25,940.00"),
            SourceStat("Synced", "1h ago"),
        ),
        activity = listOf(
            SourceActivity("Auto-invest", "S&P 500 Core · Dec 1", "+$590.00", SakuIcons.TrendingUp),
            SourceActivity("Dividend", "Index · Nov 22", "+$18.20", SakuIcons.Payments),
        ),
    ),
)

/**
 * The Bank Jago-inspired rolodex: one pocket card at a time with prev/next stepping and page dots.
 *
 * A second, slightly inset card face behind the active one supplies the stacked-deck depth cue the
 * mockup uses instead of a drop shadow.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SourceRolodex(
    sources: List<SakuSource>,
    modifier: Modifier = Modifier,
    initialIndex: Int = 0,
    onSourceLongPress: (SakuSource) -> Unit = {},
) {
    if (sources.isEmpty()) return
    val spacing = SakuTheme.spacing
    val colors = SakuTheme.colors
    var index by remember { mutableStateOf(initialIndex.coerceIn(0, sources.lastIndex)) }
    val motion = SakuTheme.motion

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                // The cards behind the active one lift above the pocket; reserve that bleed so the
                // deck never collides with the section header sitting over it.
                .padding(top = DeckPeek * 2)
                // Swipe the deck like a stack of cards; the chips below stay for reachability.
                .pointerInput(sources.size) {
                    var travelled = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { travelled = 0f },
                        onHorizontalDrag = { _, delta -> travelled += delta },
                        onDragEnd = {
                            val threshold = 48.dp.toPx()
                            when {
                                travelled <= -threshold -> index = (index + 1) % sources.size
                                travelled >= threshold -> index = (index - 1 + sources.size) % sources.size
                            }
                        },
                    )
                },
        ) {
            // The two cards behind: each shows its own lit edge, so the deck reads as a stack of
            // differently branded cards instead of one outline.
            DeckEdge(source = sources[(index + 2) % sources.size], inset = spacing.xl, peek = DeckPeek * 2)
            DeckEdge(source = sources[(index + 1) % sources.size], inset = spacing.md, peek = DeckPeek)

            AnimatedContent(
                targetState = index,
                transitionSpec = {
                    val forward = targetState > initialState
                    val enterOffset: (Int) -> Int = if (forward) {
                        { width -> width / 5 }
                    } else {
                        { width -> -width / 5 }
                    }
                    val exitOffset: (Int) -> Int = if (forward) {
                        { width -> -width / 5 }
                    } else {
                        { width -> width / 5 }
                    }
                    (
                        slideInHorizontally(
                            animationSpec = tween(
                                motion.surfaceEnterDurationMillis,
                                easing = motion.surfaceEnterEasing,
                            ),
                            initialOffsetX = enterOffset,
                        ) + fadeIn(tween(motion.stateChangeDurationMillis))
                        ) togetherWith (
                        slideOutHorizontally(
                            animationSpec = tween(
                                motion.surfaceExitDurationMillis,
                                easing = motion.surfaceExitEasing,
                            ),
                            targetOffsetX = exitOffset,
                        ) + fadeOut(tween(motion.stateChangeDurationMillis))
                        ) using SizeTransform(clip = false)
                },
                label = "SourceCard",
            ) { current ->
                SourceCard(
                    source = sources[current],
                    position = current + 1,
                    total = sources.size,
                    onLongPress = { onSourceLongPress(sources[current]) },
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

/** One card behind the active one: only its lit top edge shows. */
@Composable
private fun DeckEdge(source: SakuSource, inset: Dp, peek: Dp) {
    val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    Box(
        modifier = Modifier
            .padding(horizontal = inset)
            .fillMaxWidth()
            .offset(y = -peek)
            .height(peek + 10.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(source.card.face.top, source.card.face.bottom.copy(alpha = 0.9f)),
                ),
            )
            .border(1.dp, source.card.face.edge.copy(alpha = 0.45f), shape),
    )
}

/**
 * One account in the deck: the card itself, printed with the brand's face, then its figure and
 * pocket metadata underneath.
 *
 * The container is the same `surfaceContainer` pocket as before; the card inside is the physical
 * object, so the hero is the plastic, not the text.
 */
@Composable
private fun SourceCard(
    source: SakuSource,
    position: Int,
    total: Int,
    onLongPress: () -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SakuShapes.lg)
            .background(colors.surfaceContainer)
            // Hold the card to open the pocket's detail overlay.
            .combinedClickable(onClick = {}, onLongClick = onLongPress)
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        SakuPaymentCard(
            issuer = source.brand,
            product = source.card.product,
            number = source.card.number,
            holder = source.card.holder,
            expiry = source.card.expiry,
            network = source.card.network,
            face = source.card.face,
            badge = source.card.badge,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xs),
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
                level = MonoLevel.Small,
                color = if (source.statusIsPositive) SakuTheme.semantic.positive else colors.onSurfaceVariant,
                maxLines = 1,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuTag(text = source.type)
            SakuMono(
                text = source.account,
                level = MonoLevel.Small,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            SakuMono(
                text = "$position / $total",
                level = MonoLevel.Small,
                color = source.card.face.edge,
                maxLines = 1,
            )
        }
    }
}

/** Two-column grid of the same pockets, the alternate view behind the Rolodex/Grid toggle. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SourceGrid(
    sources: List<SakuSource>,
    modifier: Modifier = Modifier,
    onSourceLongPress: (SakuSource) -> Unit = {},
) {
    val spacing = SakuTheme.spacing
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        sources.chunked(2).forEach { rowSources ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                rowSources.forEach { source ->
                    SourceGridCard(
                        source = source,
                        onLongPress = { onSourceLongPress(source) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowSources.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SourceGridCard(
    source: SakuSource,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(
        modifier = modifier
            .clip(SakuShapes.lg)
            .background(colors.surfaceContainerLow)
            .combinedClickable(onClick = {}, onLongClick = onLongPress)
            .padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandBadge(source = source)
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

/** A pocket's initials, printed on its card's face rather than on a generic tile. */
@Composable
private fun BrandBadge(source: SakuSource, size: Dp = 36.dp) {
    val face = source.card.face
    Box(
        modifier = Modifier
            .size(size)
            .clip(SakuShapes.sm)
            .background(Brush.linearGradient(listOf(face.top, face.bottom)))
            .border(1.dp, face.edge.copy(alpha = 0.55f), SakuShapes.sm),
        contentAlignment = Alignment.Center,
    ) {
        SakuLabel(
            text = source.initials,
            level = LabelLevel.Medium,
            color = face.ink,
            maxLines = 1,
        )
    }
}

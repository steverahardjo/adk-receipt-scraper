package sjrah.saku.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuBrandIcons
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuChromeEdge
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuDeltaBadge
import sjrah.saku.designsystem.components.SakuDisplay
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuProfileButton
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuProgressBar
import sjrah.saku.designsystem.components.SakuStatTile
import sjrah.saku.designsystem.components.SakuStratifiedBar
import sjrah.saku.designsystem.components.SakuStratum
import sjrah.saku.designsystem.components.SakuThemeToggle
import sjrah.saku.designsystem.components.SakuTopBar
import sjrah.saku.designsystem.components.rememberSakuChrome
import sjrah.saku.designsystem.components.sakuChrome
import sjrah.saku.domain.AssetKind
import sjrah.saku.domain.Liquidity
import sjrah.saku.domain.NetWorthRange
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.formatUsd
import sjrah.saku.feature.funds.FundsFilter
import sjrah.saku.domain.SampleUser
import sjrah.saku.domain.sampleNetWorth
import sjrah.saku.domain.samplePortfolio
import kotlin.math.roundToInt

/**
 * Home / net worth overview (design: `design/screens/home_net_worth_overview`).
 *
 * Header + hero sit on the darkest surface; everything below rides on an elevated sheet that overlaps
 * it, exactly like the mockup's "bottom 70%" overlay. The sheet holds where the money sits and the
 * recent expenses.
 *
 * Between the figure and the pages sits the stratified rail: the one number at the top broken into the
 * two lanes it is made of, each band a way into Funds. The Sources & pockets deck used to live here and
 * moved to the page that owns those holdings, so Home answers "how much" and "where" rather than
 * "which pocket" as well.
 *
 * The hero itself pages: the tier grid, then this week's net worth, then the run since tracking
 * started. The net worth figure and the two actions stay put across all three.
 */
@Composable
fun HomeScreen(
    onLogExpense: () -> Unit,
    onAskSakuAi: () -> Unit,
    onSeeAllExpenses: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFunds: (FundsFilter) -> Unit,
    modifier: Modifier = Modifier,
    /** The vault the tiers and shares are drawn from; the shell owns it so Funds and Home agree. */
    portfolio: PortfolioSnapshot = samplePortfolio,
    /** Hero page to start on, as an index into [HeroPage]; the screenshot harness opens the charts. */
    initialHeroPage: Int = 0,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing
    val motion = SakuTheme.motion
    val chrome = rememberSakuChrome()
    val scrollState = rememberScrollState()
    SakuChromeScrollDriver(scrollState)
    var heroPage by remember {
        mutableStateOf(HeroPage.entries[initialHeroPage.coerceIn(0, HeroPage.entries.lastIndex)])
    }
    // The point under the finger, or null while the chart is only being read.
    var scrubIndex by remember { mutableStateOf<Int?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surfaceContainerLowest),
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize(),
    ) {
        // Floating header rides the shell's chrome state: it slides away as the page scrolls down
        // and comes back on the way up, rather than covering the pockets it is summarising.
        SakuTopBar(
            title = "Saku",
            subtitle = "Net worth & pockets",
            modifier = Modifier
                .padding(horizontal = spacing.pageMargin, vertical = spacing.sm)
                .sakuChrome(chrome, SakuChromeEdge.Top),
            actions = {
                SakuThemeToggle()
                SakuIconButton(
                    icon = SakuIcons.Notifications,
                    contentDescription = "Open notifications",
                    onClick = {},
                )
                SakuProfileButton(
                    initials = SampleUser.initials,
                    onClick = onOpenSettings,
                )
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
        ) {
            Column(
                modifier = Modifier.padding(
                    start = spacing.pageMargin,
                    end = spacing.pageMargin,
                    bottom = spacing.lg,
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.lg),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        SakuLabel(
                            text = "Total net worth",
                            level = LabelLevel.Medium,
                            color = colors.onSurfaceVariant,
                        )
                        SakuDisplay(text = "$42,850.00")
                    }
                    SakuDeltaBadge(text = "+3.4% 30d")
                }

                Column(
                    modifier = Modifier.padding(top = spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.outlineVariant),
                    )

                    // The hero figure is a sum; this says what it is made of, and each band is a way
                    // into the lane that holds it.
                    SakuStratifiedBar(
                        strata = Liquidity.entries.map { liquidity ->
                            SakuStratum(
                                label = liquidity.label,
                                amountLabel = formatUsd(portfolio.total(liquidity), compact = true),
                                fraction = portfolio.share(liquidity),
                                color = when (liquidity) {
                                    Liquidity.Liquid -> colors.primaryContainer
                                    Liquidity.Illiquid -> semantic.positive
                                },
                            )
                        },
                        onSelectStratum = { index ->
                            onOpenFunds(FundsFilter(Liquidity.entries[index]))
                        },
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            // Swipe the hero the way the pocket deck swipes: stats, this week, since
                            // start. The chart's own scrub layer eats drags inside its plot, so the
                            // page dots below stay the honest way out of it.
                            .pointerInput(HeroPage.entries.size) {
                                var travelled = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { travelled = 0f },
                                    onHorizontalDrag = { _, delta -> travelled += delta },
                                    onDragEnd = {
                                        val threshold = 48.dp.toPx()
                                        val pageCount = HeroPage.entries.size
                                        val current = heroPage.ordinal
                                        when {
                                            travelled <= -threshold ->
                                                heroPage = HeroPage.entries[(current + 1) % pageCount]

                                            travelled >= threshold ->
                                                heroPage = HeroPage.entries[(current - 1 + pageCount) % pageCount]
                                        }
                                    },
                                )
                            },
                    ) {
                        AnimatedContent(
                            targetState = heroPage,
                            transitionSpec = { heroPageTransition(motion) },
                            label = "HeroPage",
                            modifier = Modifier.fillMaxWidth(),
                        ) { page ->
                            when (page) {
                                HeroPage.Stats -> HeroStats(
                                    portfolio = portfolio,
                                    onOpenFunds = onOpenFunds,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                else -> NetWorthTrendPage(
                                    trend = sampleNetWorth,
                                    range = page.range ?: NetWorthRange.Week,
                                    scrubIndex = scrubIndex,
                                    onScrub = { scrubIndex = it },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    HeroPageDots(
                        pages = HeroPage.entries,
                        selectedIndex = heroPage.ordinal,
                        onSelect = { index ->
                            scrubIndex = null
                            heroPage = HeroPage.entries[index]
                        },
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                    SakuButton(
                        text = "Log expense",
                        onClick = onLogExpense,
                        icon = SakuIcons.Add,
                        modifier = Modifier.weight(1f),
                    )
                    SakuButton(
                        text = "Ask Saku AI",
                        onClick = onAskSakuAi,
                        variant = SakuButtonVariant.Tonal,
                        icon = SakuBrandIcons.Gemini,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Elevated sheet: rounded top, overlapping the header backdrop by 12dp.
            Column(
                modifier = Modifier
                    .offset(y = (-12).dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(colors.surface)
                    .padding(
                        start = spacing.pageMargin,
                        end = spacing.pageMargin,
                        top = spacing.md,
                        // Clears the floating tab bar.
                        bottom = 72.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(spacing.section),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(SakuShapes.pill)
                        .background(colors.outlineVariant),
                )

                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    SakuSectionHeader(title = "Where it sits") {
                        SakuMono(
                            text = "SHARE OF NET WORTH",
                            level = MonoLevel.Caption,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        // Ranked, because the point of the list is which holding dominates the
                        // figure at the top of the page.
                        val kinds = AssetKind.entries
                            .map { kind -> kind to portfolio.share(kind) }
                            .filter { (_, share) -> share > 0f }
                            .sortedByDescending { (_, share) -> share }
                        kinds.forEach { (kind, share) ->
                            HoldingShareRow(
                                kind = kind,
                                share = share,
                                amount = formatUsd(portfolio.totalOf(kind), compact = true),
                                onClick = { onOpenFunds(FundsFilter(kind.liquidity, kind)) },
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    SakuSectionHeader(title = "Recent expenses") {
                        SakuLabel(
                            text = "Budgets",
                            level = LabelLevel.Medium,
                            color = colors.primary,
                            modifier = Modifier
                                .clip(SakuShapes.pill)
                                .clickable(onClick = onOpenBudgets)
                                .padding(horizontal = spacing.sm, vertical = spacing.xs),
                        )
                        SakuLabel(
                            text = "See all",
                            level = LabelLevel.Medium,
                            color = colors.primary,
                            modifier = Modifier
                                .clip(SakuShapes.pill)
                                .clickable(onClick = onSeeAllExpenses)
                                .padding(horizontal = spacing.sm, vertical = spacing.xs),
                        )
                    }

                    SakuListCard {
                        RecentExpenseRow(
                            title = "Blue Bottle Coffee",
                            subtitle = "Daily spend · 08:15",
                            amount = "-$6.75",
                            icon = SakuIcons.LocalCafe,
                        )
                        RecentExpenseRow(
                            title = "Whole Foods Market",
                            subtitle = "Daily spend · Yesterday",
                            amount = "-$84.20",
                            icon = SakuIcons.ShoppingBag,
                            showDivider = true,
                        )
                        RecentExpenseRow(
                            title = "AI Research Pro",
                            subtitle = "Subscriptions · Dec 5",
                            amount = "-$20.00",
                            icon = SakuIcons.SmartToy,
                            showDivider = true,
                        )
                    }
                }
            }
        }
    }

    }
}

@Composable
private fun HeroStats(
    portfolio: PortfolioSnapshot,
    onOpenFunds: (FundsFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = SakuTheme.spacing
    val semantic = SakuTheme.semantic
    val weekChange = sampleNetWorth.changeCents(NetWorthRange.Week)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
            SakuStatTile(
                label = "Liquid",
                value = formatUsd(portfolio.liquidCents, compact = true),
                caption = "${portfolio.count(Liquidity.Liquid)} accounts",
                modifier = Modifier.weight(1f),
                onClick = { onOpenFunds(FundsFilter(Liquidity.Liquid)) },
            )
            SakuStatTile(
                label = "Illiquid",
                value = formatUsd(portfolio.illiquidCents, compact = true),
                caption = "${portfolio.count(Liquidity.Illiquid)} holdings",
                modifier = Modifier.weight(1f),
                onClick = { onOpenFunds(FundsFilter(Liquidity.Illiquid)) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
            SakuStatTile(
                label = "Goals funded",
                value = formatUsd(portfolio.goalsFundedCents, compact = true),
                caption = "of ${formatUsd(portfolio.goalsTargetCents, compact = true)}",
                modifier = Modifier.weight(1f),
                onClick = { onOpenFunds(FundsFilter(Liquidity.Illiquid, AssetKind.Fund)) },
            )
            SakuStatTile(
                label = "7d change",
                value = sampleNetWorth.changeLabel(NetWorthRange.Week),
                caption = "this week",
                valueColor = if (weekChange >= 0) semantic.positive else semantic.negative,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * One kind's slice of net worth: what it is, how much of the whole it is, and the rail that says so.
 *
 * Tapping goes to Funds in that lane with the kind lifted to the top, which is the only way this row
 * can honestly answer "what is in there".
 */
@Composable
private fun HoldingShareRow(
    kind: AssetKind,
    share: Float,
    amount: String,
    onClick: () -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val tint = when (kind.liquidity) {
        Liquidity.Liquid -> colors.primary
        Liquidity.Illiquid -> SakuTheme.semantic.positive
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SakuShapes.sm)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = spacing.xs),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuMono(
                text = kind.label.uppercase(),
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            SakuMono(
                text = "${(share * 100).roundToInt()}%",
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
            SakuMono(
                text = amount,
                level = MonoLevel.Small,
                color = colors.onSurface,
                maxLines = 1,
            )
        }
        SakuProgressBar(
            progress = share,
            color = tint,
            trackColor = colors.surfaceContainerHighest,
            height = 3.dp,
        )
    }
}

@Composable
private fun RecentExpenseRow(
    title: String,
    subtitle: String,
    amount: String,
    icon: ImageVector,
    showDivider: Boolean = false,
) {
    SakuListRow(
        title = title,
        subtitle = subtitle,
        icon = icon,
        showDivider = showDivider,
        trailing = {
            SakuMono(
                text = amount,
                level = MonoLevel.Medium,
                color = SakuTheme.colors.onSurface,
                maxLines = 1,
            )
        },
    )
}


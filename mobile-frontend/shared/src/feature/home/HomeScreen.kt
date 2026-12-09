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
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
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
import sjrah.saku.designsystem.components.SakuThemeToggle
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.SakuTopBar
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.designsystem.components.rememberSakuChrome
import sjrah.saku.designsystem.components.sakuChrome
import sjrah.saku.domain.NetWorthRange
import sjrah.saku.domain.SampleUser
import sjrah.saku.domain.sampleNetWorth

/**
 * Home / net worth overview (design: `design/screens/home_net_worth_overview`).
 *
 * Header + hero sit on the darkest surface; everything below rides on an elevated sheet that overlaps
 * it, exactly like the mockup's "bottom 70%" overlay. The sheet holds the Sources & pockets
 * rolodex/grid and the recent expenses.
 *
 * The hero itself pages: the stat grid, then this week's net worth, then the run since tracking
 * started. The net worth figure and the two actions stay put across all three.
 */
@Composable
fun HomeScreen(
    onLogExpense: () -> Unit,
    onAskSakuAi: () -> Unit,
    onSeeAllExpenses: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    /** Opens the first pocket's detail card on first composition — used by the screenshot harness. */
    openFirstDetail: Boolean = false,
    /** Hero page to start on, as an index into [HeroPage]; the screenshot harness opens the charts. */
    initialHeroPage: Int = 0,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val motion = SakuTheme.motion
    val chrome = rememberSakuChrome()
    val scrollState = rememberScrollState()
    SakuChromeScrollDriver(scrollState)
    var gridView by remember { mutableStateOf(false) }
    var heroPage by remember {
        mutableStateOf(HeroPage.entries[initialHeroPage.coerceIn(0, HeroPage.entries.lastIndex)])
    }
    // The point under the finger, or null while the chart is only being read.
    var scrubIndex by remember { mutableStateOf<Int?>(null) }
    var detailSource by remember {
        mutableStateOf(if (openFirstDetail) sampleSources.first() else null)
    }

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
                                    onOpenBudgets = onOpenBudgets,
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
                    SakuSectionHeader(title = "Sources & pockets") {
                        SakuChip(
                            text = "Rolodex",
                            variant = SakuChipVariant.Filter,
                            selected = !gridView,
                            onClick = { gridView = false },
                            leadingIcon = SakuIcons.Style,
                        )
                        SakuChip(
                            text = "Grid",
                            variant = SakuChipVariant.Filter,
                            selected = gridView,
                            onClick = { gridView = true },
                            leadingIcon = SakuIcons.GridView,
                        )
                    }

                    if (gridView) {
                        SourceGrid(
                            sources = sampleSources,
                            onSourceLongPress = { detailSource = it },
                        )
                    } else {
                        // Wider than the grid gap: the deck lifts two card edges into this space.
                        SourceRolodex(
                            sources = sampleSources,
                            onSourceLongPress = { detailSource = it },
                            modifier = Modifier.padding(top = spacing.md),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    SakuSectionHeader(title = "Recent expenses") {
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

        detailSource?.let { source ->
            SourceDetailOverlay(
                source = source,
                onDismiss = { detailSource = null },
                onSetCap = {
                    detailSource = null
                    onOpenBudgets()
                },
            )
        }
    }
}

@Composable
private fun HeroStats(
    onOpenBudgets: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = SakuTheme.spacing
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
            HomeStat(
                label = "Total expenses",
                value = "$2,210.00",
                modifier = Modifier.weight(1f),
            )
            HomeStat(
                label = "Liquid pockets",
                value = "$14,250.00",
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
            HomeStat(
                label = "Invested funds",
                value = "$28,600.00",
                modifier = Modifier.weight(1f),
            )
            HomeStat(
                label = "December cap left",
                value = "$790.00",
                valueColor = SakuTheme.semantic.positive,
                modifier = Modifier.weight(1f),
                onClick = onOpenBudgets,
            )
        }
    }
}

@Composable
private fun HomeStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val clickModifier = if (onClick == null) {
        Modifier
    } else {
        Modifier
            .clip(SakuShapes.md)
            .clickable(role = Role.Button, onClick = onClick)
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
                // The cap stat doubles as the way into the budget & spending analytics screen.
                Icon(
                    imageVector = SakuIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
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

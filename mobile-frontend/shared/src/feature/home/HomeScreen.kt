package sjrah.saku.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuActionCard
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuDeltaBadge
import sjrah.saku.designsystem.components.SakuDisplay
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuThemeToggle
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.SakuTopBar
import sjrah.saku.designsystem.components.TitleLevel

/**
 * Home / net worth overview (design: `design/screens/home_net_worth_overview`).
 *
 * A hero net-worth figure, a four-up summary grid, the two primary actions and the most recent
 * expenses. The rolodex/grid source picker and the live data arrive with the domain layer.
 */
@Composable
fun HomeScreen(
    onLogExpense: () -> Unit,
    onAskSakuAi: () -> Unit,
    onSeeAllExpenses: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageMargin),
        verticalArrangement = Arrangement.spacedBy(spacing.section),
    ) {
        SakuTopBar(
            title = "Saku",
            subtitle = "Net worth & pockets",
            modifier = Modifier.padding(top = spacing.sm),
            actions = {
                SakuThemeToggle()
                SakuIconButton(
                    icon = SakuIcons.Notifications,
                    contentDescription = "Open notifications",
                    onClick = {},
                )
            },
        )

        Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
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

            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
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
                    )
                }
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
                    icon = SakuIcons.AutoAwesome,
                    modifier = Modifier.weight(1f),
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
            RecentExpense(
                title = "Blue Bottle Coffee",
                subtitle = "Daily spend · 08:15",
                amount = "-$6.75",
                icon = SakuIcons.LocalCafe,
            )
            RecentExpense(
                title = "Whole Foods Market",
                subtitle = "Daily spend · Yesterday",
                amount = "-$84.20",
                icon = SakuIcons.ShoppingBag,
            )
            RecentExpense(
                title = "AI Research Pro",
                subtitle = "Subscriptions · Dec 5",
                amount = "-$20.00",
                icon = SakuIcons.SmartToy,
            )
            SakuButton(
                text = "All transactions",
                onClick = onSeeAllExpenses,
                variant = SakuButtonVariant.Ghost,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(spacing.lg))
    }
}

@Composable
private fun HomeStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Color.Unspecified,
) {
    val colors = SakuTheme.colors
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(SakuTheme.spacing.xs),
    ) {
        SakuLabel(
            text = label,
            level = LabelLevel.Medium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
        SakuTitle(
            text = value,
            level = TitleLevel.Medium,
            numeric = true,
            color = if (valueColor == Color.Unspecified) colors.onSurface else valueColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun RecentExpense(
    title: String,
    subtitle: String,
    amount: String,
    icon: ImageVector,
) {
    SakuActionCard(
        title = title,
        subtitle = subtitle,
        icon = icon,
        trailing = {
            SakuMono(
                text = amount,
                numeric = true,
                color = SakuTheme.colors.onSurface,
                maxLines = 1,
            )
        },
    )
}

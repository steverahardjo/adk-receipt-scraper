package sjrah.saku.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import sjrah.saku.designsystem.LocalSakuCurrency
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.icon
import sjrah.saku.domain.BudgetPeriod
import sjrah.saku.domain.BudgetSnapshot
import sjrah.saku.domain.CalendarMonth
import sjrah.saku.domain.SakuPreferences
import sjrah.saku.domain.formatMoney
import sjrah.saku.domain.sampleBudget
import sjrah.saku.domain.sampleToday
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.*

/** Budgeting and the rates that convert money on the hub, with their deeper setup one tap away. */
@Composable
internal fun MoneySection(
    preferences: SakuPreferences,
    onOpenBudgets: () -> Unit,
    onOpenRates: () -> Unit,
    budget: BudgetSnapshot = sampleBudget(BudgetPeriod.December),
) {
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.settings
    val labels = strings.labels
    val currency = LocalSakuCurrency.current

    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        SakuSectionHeader(title = copy.moneyBudgets)

        SakuListCard {
            SakuListRow(
                title = copy.pocketCaps,
                subtitle = copy.pocketCapsSubtitle,
                icon = SakuIcons.Tune,
                trailing = { ChevronTrailing() },
                onClick = onOpenBudgets,
            )
            SwitchRow(
                title = copy.rollover,
                subtitle = copy.rolloverSubtitle,
                icon = SakuIcons.Savings,
                checked = preferences.rolloverUnusedCap,
                onCheckedChange = { preferences.rolloverUnusedCap = it },
                showDivider = true,
            )
            SakuListRow(
                title = copy.monthlyCap,
                subtitle = labels.monthLabel(CalendarMonth.of(sampleToday)),
                icon = SakuIcons.AccountBalance,
                showDivider = true,
                trailing = {
                    SakuMono(
                        text = formatMoney(budget.capCents, currency),
                        level = MonoLevel.Medium,
                        color = SakuTheme.colors.onSurface,
                    )
                },
            )
            SakuListRow(
                title = copy.foreignExchange,
                subtitle = "${labels.rateSource(preferences.rateSource)} \u00B7 " +
                    labels.rateSourceCadence(preferences.rateSource),
                icon = SakuIcons.Payments,
                showDivider = true,
                trailing = { ChevronTrailing() },
                onClick = onOpenRates,
            )
        }
    }
}

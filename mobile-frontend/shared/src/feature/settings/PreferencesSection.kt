package sjrah.saku.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.LocalSakuAppearance
import sjrah.saku.designsystem.SakuColorway
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.localizedLabel
import sjrah.saku.designsystem.localizedVibe
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.SakuThemeMode
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuText
import sjrah.saku.designsystem.icon
import sjrah.saku.domain.SakuLanguage
import sjrah.saku.domain.BudgetPeriod
import sjrah.saku.domain.BudgetSnapshot
import sjrah.saku.domain.CalendarMonth
import sjrah.saku.domain.SakuPreferences
import sjrah.saku.domain.formatUsd
import sjrah.saku.domain.sampleBudget
import sjrah.saku.domain.sampleToday
import sjrah.saku.localization.*
import sjrah.saku.designsystem.localizedLabel

@Composable
internal fun PreferencesSection(
    preferences: SakuPreferences,
    onOpenBudgets: () -> Unit,
    budget: BudgetSnapshot = sampleBudget(BudgetPeriod.December),
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val copy = SakuStrings.current.settings

    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            SakuSectionHeader(title = copy.preferences)
            SakuText(
                text = copy.preferencesBlurb,
                style = SakuTheme.type.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }

        SettingsBlock(title = copy.appearance) {
            AppearanceCard()
        }

        SettingsBlock(title = copy.languageRegion) {
            LanguageCard(preferences)
        }

        SettingsBlock(title = copy.foreignExchange) {
            ForeignExchangeCard(preferences)
        }

        SettingsBlock(title = copy.amounts) {
            SakuListCard {
                SwitchRow(
                    title = copy.obfuscate,
                    subtitle = copy.obfuscateSubtitle,
                    icon = SakuIcons.VisibilityOff,
                    checked = preferences.obfuscateNumbers,
                    onCheckedChange = { preferences.obfuscateNumbers = it },
                )
            }
        }

        SettingsBlock(title = copy.budgeting) {
            BudgetingCard(preferences, onOpenBudgets, budget)
        }
    }
}

@Composable
private fun AppearanceCard() {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val copy = SakuStrings.current.settings
    val appearance = LocalSakuAppearance.current
    val selected = appearance?.mode ?: SakuThemeMode.System
    val selectedColorway = appearance?.colorway ?: SakuColorway.Indigo

    SakuCard(variant = SakuCardVariant.Elevated) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            SakuText(
                text = copy.appearanceBlurb,
                style = SakuTheme.type.bodySmall,
                color = colors.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                SakuThemeMode.entries.forEach { option ->
                    SakuChip(
                        text = option.localizedLabel(),
                        variant = SakuChipVariant.Filter,
                        selected = selected == option,
                        onClick = { appearance?.selectMode(option) },
                        leadingIcon = option.icon,
                    )
                }
            }
            SakuLabel(
                text = copy.colorwayHeading,
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                SakuColorway.entries.forEach { option ->
                    SakuChip(
                        text = option.localizedLabel(),
                        variant = SakuChipVariant.Filter,
                        selected = selectedColorway == option,
                        onClick = { appearance?.selectColorway(option) },
                    )
                }
            }
            SakuText(
                text = selectedColorway.localizedVibe(),
                style = SakuTheme.type.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LanguageCard(preferences: SakuPreferences) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    SakuListCard {
        Column(
            modifier = Modifier.padding(
                start = spacing.lg,
                top = spacing.md,
                end = spacing.lg,
                bottom = spacing.sm,
            ),
        ) {
            SakuText(
                text = SakuStrings.current.app.languageHelp,
                style = SakuTheme.type.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        SakuLanguage.entries.forEachIndexed { index, language ->
            SakuListRow(
                title = language.label,
                subtitle = language.tag,
                icon = SakuIcons.Translate,
                showDivider = index > 0,
                trailing = {
                    if (preferences.language == language) {
                        Icon(
                            imageVector = SakuIcons.Check,
                            contentDescription = SakuStrings.current.app.selected,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                onClick = { preferences.language = language },
            )
        }
    }
}

@Composable
private fun ForeignExchangeCard(preferences: SakuPreferences) {
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.settings
    val labels = strings.labels

    SakuListCard {
        SakuListRow(
            title = copy.baseCurrency,
            subtitle = "USD \u00B7 $",
            icon = SakuIcons.Payments,
        )
        SakuListRow(
            title = copy.rateSource,
            subtitle = "${labels.rateSource(preferences.rateSource)} \u00B7 " +
                labels.rateSourceCadence(preferences.rateSource),
            icon = SakuIcons.CurrencyExchange,
            showDivider = true,
        )
        Column(
            modifier = Modifier.padding(
                start = spacing.lg,
                top = spacing.sm,
                end = spacing.lg,
                bottom = spacing.md,
            ),
        ) {
            SakuText(
                text = copy.fxBlurb,
                style = SakuTheme.type.bodySmall,
                color = SakuTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BudgetingCard(
    preferences: SakuPreferences,
    onOpenBudgets: () -> Unit,
    budget: BudgetSnapshot,
) {
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.settings
    val labels = strings.labels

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
                    text = formatUsd(budget.capCents),
                    level = MonoLevel.Medium,
                    color = SakuTheme.colors.onSurface,
                )
            },
        )
        Column(
            modifier = Modifier.padding(
                start = spacing.lg,
                top = spacing.sm,
                end = spacing.lg,
                bottom = spacing.md,
            ),
        ) {
            SakuLabel(
                text = copy.rolloverBlurb,
                level = LabelLevel.Small,
                color = SakuTheme.colors.onSurfaceVariant,
            )
        }
    }
}

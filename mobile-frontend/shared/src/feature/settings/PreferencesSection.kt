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
import sjrah.saku.designsystem.SakuIcons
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
import sjrah.saku.domain.SakuPreferences
import org.jetbrains.compose.resources.stringResource
import sjrah.saku.resources.*
import sjrah.saku.designsystem.localizedLabel

@Composable
internal fun PreferencesSection(
    preferences: SakuPreferences,
    onOpenBudgets: () -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            SakuSectionHeader(title = "Preferences")
            SakuText(
                text = "How Saku looks, reads and converts \u2014 on this device.",
                style = SakuTheme.type.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }

        SettingsBlock(title = "Appearance") {
            AppearanceCard()
        }

        SettingsBlock(title = "Language & region") {
            LanguageCard(preferences)
        }

        SettingsBlock(title = "Foreign exchange") {
            ForeignExchangeCard(preferences)
        }

        SettingsBlock(title = "Amounts") {
            SakuListCard {
                SwitchRow(
                    title = "Obfuscate numbers",
                    subtitle = "Mask every balance until you tap it",
                    icon = SakuIcons.VisibilityOff,
                    checked = preferences.obfuscateNumbers,
                    onCheckedChange = { preferences.obfuscateNumbers = it },
                )
            }
        }

        SettingsBlock(title = "Budgeting") {
            BudgetingCard(preferences, onOpenBudgets)
        }
    }
}

@Composable
private fun AppearanceCard() {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val appearance = LocalSakuAppearance.current
    val selected = appearance?.mode ?: SakuThemeMode.System

    SakuCard(variant = SakuCardVariant.Elevated) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            SakuText(
                text = "Dark is the designed default; every screen holds up in light.",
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
                text = stringResource(Res.string.language_help),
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
                            contentDescription = stringResource(Res.string.selected),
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

    SakuListCard {
        SakuListRow(
            title = "Base currency",
            subtitle = "USD \u00B7 $",
            icon = SakuIcons.Payments,
        )
        SakuListRow(
            title = "Rate source",
            subtitle = "${preferences.rateSource.label} \u00B7 ${preferences.rateSource.cadence}",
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
                text = "Foreign spending is converted at the rate of the day it was recorded.",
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
) {
    val spacing = SakuTheme.spacing

    SakuListCard {
        SakuListRow(
            title = "Pocket caps",
            subtitle = "Adjust this month's limits",
            icon = SakuIcons.Tune,
            trailing = { ChevronTrailing() },
            onClick = onOpenBudgets,
        )
        SwitchRow(
            title = "Roll over unused cap",
            subtitle = "Carry the remainder into January",
            icon = SakuIcons.Savings,
            checked = preferences.rolloverUnusedCap,
            onCheckedChange = { preferences.rolloverUnusedCap = it },
            showDivider = true,
        )
        SakuListRow(
            title = "Monthly cap",
            subtitle = "December 2026",
            icon = SakuIcons.AccountBalance,
            showDivider = true,
            trailing = {
                SakuMono(
                    text = "$3,000.00",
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
                text = "Unused cap rolls into January only when the switch is on.",
                level = LabelLevel.Small,
                color = SakuTheme.colors.onSurfaceVariant,
            )
        }
    }
}

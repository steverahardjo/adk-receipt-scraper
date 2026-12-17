package sjrah.saku.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import sjrah.saku.designsystem.LocalSakuAppearance
import sjrah.saku.designsystem.SakuColorway
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.SakuThemeMode
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuText
import sjrah.saku.designsystem.icon
import sjrah.saku.designsystem.localizedLabel
import sjrah.saku.designsystem.localizedVibe
import sjrah.saku.domain.SakuPreferences
import sjrah.saku.localization.SakuStrings

/**
 * Display and language on one hub section: theme and colorway are compact chips, the language and
 * number masking rows open or toggle directly.
 */
@Composable
internal fun AppearanceSection(
    preferences: SakuPreferences,
    onOpenLanguage: () -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val copy = SakuStrings.current.settings

    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        SakuSectionHeader(title = copy.appearance)

        AppearanceCard()

        SakuListCard {
            SakuListRow(
                title = copy.languageRegion,
                subtitle = preferences.language.label,
                icon = SakuIcons.Translate,
                trailing = { ChevronTrailing() },
                onClick = onOpenLanguage,
            )
            SwitchRow(
                title = copy.obfuscate,
                subtitle = copy.obfuscateSubtitle,
                icon = SakuIcons.VisibilityOff,
                checked = preferences.obfuscateNumbers,
                onCheckedChange = { preferences.obfuscateNumbers = it },
                showDivider = true,
            )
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

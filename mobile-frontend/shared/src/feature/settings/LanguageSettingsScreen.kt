package sjrah.saku.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.SakuChromeScaffold
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuFloatingHeader
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuText
import sjrah.saku.designsystem.components.SakuThemeToggle
import sjrah.saku.designsystem.components.rememberSakuChromeState
import sjrah.saku.designsystem.icon
import sjrah.saku.domain.SakuLanguage
import sjrah.saku.domain.SakuPreferences
import sjrah.saku.localization.SakuStrings

/** The app language picker, moved off the hub so the hub only names the current language. */
@Composable
fun LanguageSettingsScreen(
    preferences: SakuPreferences,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.settings
    val chrome = rememberSakuChromeState()
    val scrollState = rememberScrollState()
    SakuChromeScrollDriver(scrollState, chrome)

    SakuChromeScaffold(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface),
        header = {
            SakuFloatingHeader(
                title = strings.app.name,
                subtitle = copy.languageRegion,
                onBack = onBack,
                modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = spacing.sm),
                chrome = chrome,
                actions = { SakuThemeToggle() },
            )
        },
    ) { topInset ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.pageMargin)
                .padding(top = topInset + spacing.lg, bottom = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            LanguageCard(preferences)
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

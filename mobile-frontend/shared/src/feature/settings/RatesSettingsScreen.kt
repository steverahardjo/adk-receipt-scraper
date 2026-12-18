package sjrah.saku.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import sjrah.saku.designsystem.LocalSakuCurrency
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuChromeScaffold
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuFloatingHeader
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuText
import sjrah.saku.designsystem.components.SakuThemeToggle
import sjrah.saku.designsystem.components.rememberSakuChromeState
import sjrah.saku.domain.SakuPreferences
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.*

/**
 * Foreign exchange and automatic pricing: where converted figures get their rates, and whether Saku
 * refreshes those rates and the asset prices in the background.
 */
@Composable
fun RatesSettingsScreen(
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
                subtitle = copy.automaticPricing,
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
            SettingsBlock(title = copy.foreignExchange) {
                ForeignExchangeCard(preferences)
            }
            SettingsBlock(title = copy.automaticPricing) {
                AutomaticPricingCard(preferences)
            }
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
            subtitle = "${strings.currency.name(LocalSakuCurrency.current)} \u00B7 ${LocalSakuCurrency.current.symbol}",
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
private fun AutomaticPricingCard(preferences: SakuPreferences) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.settings
    val labels = strings.labels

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
                text = copy.automaticPricingBlurb,
                style = SakuTheme.type.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        SwitchRow(
            title = copy.autoFetchFx,
            subtitle = "${labels.rateSource(preferences.rateSource)} \u00B7 " +
                labels.rateSourceCadence(preferences.rateSource),
            icon = SakuIcons.CurrencyExchange,
            checked = preferences.autoFetchRates,
            onCheckedChange = { preferences.autoFetchRates = it },
            showDivider = true,
        )
        SwitchRow(
            title = copy.autoRefreshAssets,
            subtitle = copy.autoRefreshAssetsSubtitle,
            icon = SakuIcons.ShowChart,
            checked = preferences.autoRefreshAssets,
            onCheckedChange = { preferences.autoRefreshAssets = it },
            showDivider = true,
        )
    }
}

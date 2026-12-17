package sjrah.saku.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.icon
import sjrah.saku.domain.AiKeyStatus
import sjrah.saku.domain.SakuPreferences
import sjrah.saku.domain.daemonStatus
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.*
import sjrah.saku.localization.fill

/**
 * The automation hub: four rows, each naming the tool and its current state, and each opening the
 * page that owns its setup.
 */
@Composable
internal fun AutomationSection(
    preferences: SakuPreferences,
    onOpenInbox: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenRates: () -> Unit,
    onOpenDaemonApps: () -> Unit,
) {
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.settings
    val labels = strings.labels
    val ai = preferences.ai
    val daemon = daemonStatus(
        preferences.notificationDaemon,
        preferences.notificationAccessGranted,
        preferences.watchedApps,
    )

    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        SakuSectionHeader(title = copy.automation)

        SakuListCard {
            SakuListRow(
                title = copy.statementParser,
                subtitle = "${copy.active} \u00B7 " +
                    copy.documentsReadTemplate.fill(preferences.inbox.storedCount),
                icon = SakuIcons.Mail,
                trailing = { ChevronTrailing() },
                onClick = onOpenInbox,
            )
            SakuListRow(
                title = copy.mobileDaemon,
                subtitle = daemonStatusLabel(daemon, preferences.watchedApps),
                icon = SakuIcons.FilterList,
                showDivider = true,
                trailing = { ChevronTrailing() },
                onClick = onOpenDaemonApps,
            )
            SakuListRow(
                title = copy.sakuAi,
                subtitle = if (ai.status == AiKeyStatus.Connected) {
                    copy.connectedTemplate.fill(ai.provider.label)
                } else {
                    copy.bundledModel
                },
                icon = SakuIcons.SmartToy,
                showDivider = true,
                trailing = { ChevronTrailing() },
                onClick = onOpenAi,
            )
            SakuListRow(
                title = copy.automaticPricing,
                subtitle = "${labels.rateSource(preferences.rateSource)} \u00B7 " +
                    labels.rateSourceCadence(preferences.rateSource),
                icon = SakuIcons.CurrencyExchange,
                showDivider = true,
                trailing = { ChevronTrailing() },
                onClick = onOpenRates,
            )
        }
    }
}

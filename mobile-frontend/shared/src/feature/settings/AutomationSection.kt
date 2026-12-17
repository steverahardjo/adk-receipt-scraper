package sjrah.saku.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuBrandIcons
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuText
import sjrah.saku.designsystem.components.SakuTextField
import sjrah.saku.designsystem.icon
import sjrah.saku.domain.AiKeyStatus
import sjrah.saku.domain.AiProvider
import sjrah.saku.domain.MinApiKeyLength
import sjrah.saku.domain.SakuPreferences
import sjrah.saku.domain.daemonStatus
import sjrah.saku.domain.sampleWatchedApps
import sjrah.saku.domain.watchSummary
import sjrah.saku.localization.*

@Composable
internal fun AutomationSection(
    preferences: SakuPreferences,
    onOpenInbox: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenRates: () -> Unit,
    onOpenDaemonApps: () -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.settings
    val labels = strings.labels

    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {

        SettingsBlock(title = copy.statementParser) {
            SakuListCard {
                SakuListRow(
                    title = copy.statementParser,
                    subtitle = "${copy.active} \u00B7 " +
                        copy.documentsReadTemplate.fill(preferences.inbox.storedCount),
                    icon = SakuIcons.Mail,
                    trailing = { ChevronTrailing() },
                    onClick = onOpenInbox,
                )
            }
        }

        SettingsBlock(title = copy.mobileDaemon) {
            val status = daemonStatus(
                preferences.notificationDaemon,
                preferences.notificationAccessGranted,
                preferences.watchedApps,
            )
            SakuListCard {
                SakuListRow(
                    title = copy.mobileDaemon,
                    subtitle = daemonStatusLabel(status, preferences.watchedApps),
                    icon = SakuIcons.FilterList,
                    trailing = { ChevronTrailing() },
                    onClick = onOpenDaemonApps,
                )
            }
        }

        SettingsBlock(title = copy.sakuAi) {
            val ai = preferences.ai
            SakuListCard {
                SakuListRow(
                    title = copy.sakuAi,
                    subtitle = if (ai.status == AiKeyStatus.Connected) {
                        copy.connectedTemplate.fill(ai.provider.label)
                    } else {
                        copy.bundledModel
                    },
                    icon = SakuIcons.SmartToy,
                    trailing = { ChevronTrailing() },
                    onClick = onOpenAi,
                )
            }
        }

        SettingsBlock(title = copy.automaticPricing) {
            SakuListCard {
                SakuListRow(
                    title = copy.automaticPricing,
                    subtitle = "${labels.rateSource(preferences.rateSource)} \u00B7 " +
                        labels.rateSourceCadence(preferences.rateSource),
                    icon = SakuIcons.CurrencyExchange,
                    trailing = { ChevronTrailing() },
                    onClick = onOpenRates,
                )
            }
        }
    }
}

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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import sjrah.saku.copyPlainText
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
    onOpenDaemonApps: () -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.settings
    val labels = strings.labels

    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            SakuSectionHeader(title = copy.automation)
            SakuText(
                text = copy.automationBlurb,
                style = SakuTheme.type.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }

        SettingsBlock(title = copy.statementParser) {
            StatementParserCard(preferences)
        }

        SettingsBlock(title = copy.mobileDaemon) {
            NotificationDaemonCard(preferences, onOpenDaemonApps)
        }

        SettingsBlock(title = copy.sakuAi) {
            AiCard(preferences)
        }

        SettingsBlock(title = copy.automaticPricing) {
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
    }
}

@Composable
private fun StatementParserCard(preferences: SakuPreferences) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val copy = SakuStrings.current.settings
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val inbox = preferences.inbox

    SakuCard(variant = SakuCardVariant.Elevated) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(SakuShapes.pill)
                        .background(SakuTheme.semantic.success),
                )
                SakuLabel(
                    text = copy.active,
                    level = LabelLevel.Medium,
                    color = SakuTheme.semantic.success,
                )
            }
            SakuText(
                text = copy.inboxBlurb,
                style = SakuTheme.type.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SakuShapes.md)
                    .background(colors.surfaceContainer)
                    .padding(horizontal = spacing.md, vertical = spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SakuMono(
                    text = inbox.address,
                    level = MonoLevel.Small,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                SakuIconButton(
                    icon = SakuIcons.ContentCopy,
                    contentDescription = copy.copyInboxAddress,
                    onClick = { scope.launch { clipboard.copyPlainText(inbox.address) } },
                )
            }
            SakuLabel(
                text = copy.documentsReadTemplate.fill(inbox.storedCount),
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
            )
            InlineSwitch(
                title = copy.fileDocumentsAuto,
                subtitle = copy.fileDocumentsAutoSubtitle,
                checked = preferences.autoFileStatements,
                onCheckedChange = { preferences.autoFileStatements = it },
            )
            SakuButton(
                text = copy.generateNewAddress,
                onClick = { preferences.regenerateInbox() },
                variant = SakuButtonVariant.Tonal,
                icon = SakuIcons.Autorenew,
                modifier = Modifier.fillMaxWidth(),
            )
            SakuText(
                text = copy.generateNewAddressBlurb,
                style = SakuTheme.type.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

/**
 * The mobile daemon: reads the payment notifications the banking apps post, so a spend is filed the
 * moment it lands instead of waiting for a statement.
 *
 * The card only carries the switch and the current state. Choosing which apps may be read is a
 * decision worth its own page, so switching the daemon on (or tapping the row afterwards) opens
 * [DaemonAppsScreen] — that is the one moment the user has to answer "which apps".
 */
@Composable
private fun NotificationDaemonCard(
    preferences: SakuPreferences,
    onOpenDaemonApps: () -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val copy = SakuStrings.current.settings
    val daemonOn = preferences.notificationDaemon
    val access = preferences.notificationAccessGranted
    val watched = preferences.watchedApps

    SakuCard(variant = SakuCardVariant.Elevated) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            DaemonStatusRow(
                status = daemonStatus(daemonOn, access, watched),
                watched = watched,
            )

            SakuText(
                text = copy.daemonBlurb,
                style = SakuTheme.type.bodyMedium,
                color = colors.onSurfaceVariant,
            )

            InlineSwitch(
                title = copy.readBankingNotifications,
                subtitle = copy.readBankingNotificationsSubtitle,
                checked = daemonOn,
                onCheckedChange = { enabled ->
                    preferences.notificationDaemon = enabled
                    // Switching it on is the consent moment: choose the apps straight away.
                    if (enabled) onOpenDaemonApps()
                },
            )

            if (daemonOn) {
                SakuListRow(
                    title = copy.daemonAppsTitle,
                    subtitle = if (access) {
                        copy.daemonAppsSubtitleOn
                    } else {
                        copy.daemonAppsSubtitleOff
                    },
                    icon = SakuIcons.FilterList,
                    onClick = onOpenDaemonApps,
                    trailing = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SakuMono(
                                text = copy.watchSummary(
                                    sampleWatchedApps.count { it.id in watched },
                                    sampleWatchedApps.size,
                                ),
                                level = MonoLevel.Small,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                            Icon(
                                imageVector = SakuIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                )
            } else {
                SakuText(
                    text = copy.daemonOffBlurb,
                    style = SakuTheme.type.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AiCard(preferences: SakuPreferences) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val copy = SakuStrings.current.settings
    val ai = preferences.ai
    var keyInput by remember { mutableStateOf("") }
    var keyVisible by remember { mutableStateOf(false) }
    val connected = ai.status == AiKeyStatus.Connected

    SakuCard(variant = SakuCardVariant.Elevated) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(SakuShapes.pill)
                        .background(colors.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = SakuBrandIcons.Gemini,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(SakuShapes.pill)
                        .background(
                            if (connected) SakuTheme.semantic.success
                            else colors.onSurfaceVariant,
                        ),
                )
                SakuLabel(
                    text = if (connected) {
                        copy.connectedTemplate.fill(ai.provider.label)
                    } else {
                        copy.bundledModel
                    },
                    level = LabelLevel.Medium,
                    color = if (connected) SakuTheme.semantic.success
                    else colors.onSurfaceVariant,
                )
            }
            SakuText(
                text = copy.aiBlurb,
                style = SakuTheme.type.bodyMedium,
                color = colors.onSurfaceVariant,
            )

            SakuLabel(
                text = copy.provider,
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                AiProvider.entries.forEach { option ->
                    SakuChip(
                        text = option.label,
                        variant = SakuChipVariant.Filter,
                        selected = ai.provider == option,
                        onClick = { ai.selectProvider(option) },
                    )
                }
            }

            if (connected) {
                SakuText(
                    text = copy.keyStoredConnected,
                    style = SakuTheme.type.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                SakuButton(
                    text = copy.disconnectKey,
                    onClick = {
                        ai.forget()
                        keyInput = ""
                    },
                    variant = SakuButtonVariant.Tonal,
                    icon = SakuIcons.Close,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                SakuTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    placeholder = ai.provider.keyPlaceholder,
                    label = copy.apiKey,
                    leadingIcon = SakuIcons.Key,
                    visualTransformation = if (keyVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingContent = {
                        SakuIconButton(
                            icon = if (keyVisible) SakuIcons.VisibilityOff else SakuIcons.Visibility,
                            contentDescription = if (keyVisible) copy.hideApiKey else copy.showApiKey,
                            onClick = { keyVisible = !keyVisible },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                SakuButton(
                    text = copy.connectKey,
                    onClick = {
                        if (ai.submitKey(keyInput)) keyInput = ""
                    },
                    icon = SakuIcons.Link,
                    enabled = keyInput.trim().length >= MinApiKeyLength,
                    modifier = Modifier.fillMaxWidth(),
                )
                SakuText(
                    text = copy.keyStoredBlurb,
                    style = SakuTheme.type.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

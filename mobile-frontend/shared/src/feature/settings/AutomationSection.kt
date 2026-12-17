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

@Composable
internal fun AutomationSection(
    preferences: SakuPreferences,
    onOpenDaemonApps: () -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            SakuSectionHeader(title = "Automation")
            SakuText(
                text = "The work Saku does without being asked: file what arrives, read it, and " +
                    "keep the numbers it converts with current.",
                style = SakuTheme.type.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }

        SettingsBlock(title = "Statement parser") {
            StatementParserCard(preferences)
        }

        SettingsBlock(title = "Mobile daemon") {
            NotificationDaemonCard(preferences, onOpenDaemonApps)
        }

        SettingsBlock(title = "Saku AI") {
            AiCard(preferences)
        }

        SettingsBlock(title = "Automatic pricing") {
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
                        text = "Stale rates move every converted figure on the home page. Saku " +
                            "refreshes the ones it uses in the background.",
                        style = SakuTheme.type.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                SwitchRow(
                    title = "Auto-fetch FX rates",
                    subtitle = "${preferences.rateSource.label} \u00B7 " +
                        preferences.rateSource.cadence,
                    icon = SakuIcons.CurrencyExchange,
                    checked = preferences.autoFetchRates,
                    onCheckedChange = { preferences.autoFetchRates = it },
                    showDivider = true,
                )
                SwitchRow(
                    title = "Auto-refresh asset prices",
                    subtitle = "Quotes for the shares and funds you track",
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
                    text = "Active",
                    level = LabelLevel.Medium,
                    color = SakuTheme.semantic.success,
                )
            }
            SakuText(
                text = "Point another app at this address. Statements, invoices and receipts " +
                    "that arrive here are parsed into transactions and filed into your pockets " +
                    "\u2014 no integration, no password to hand over.",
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
                    contentDescription = "Copy inbox address",
                    onClick = { scope.launch { clipboard.copyPlainText(inbox.address) } },
                )
            }
            SakuLabel(
                text = "${inbox.storedCount} documents read so far",
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
            )
            InlineSwitch(
                title = "File documents automatically",
                subtitle = "Skip the review step for documents Saku is sure about",
                checked = preferences.autoFileStatements,
                onCheckedChange = { preferences.autoFileStatements = it },
            )
            SakuButton(
                text = "Generate new address",
                onClick = { preferences.regenerateInbox() },
                variant = SakuButtonVariant.Tonal,
                icon = SakuIcons.Autorenew,
                modifier = Modifier.fillMaxWidth(),
            )
            SakuText(
                text = "Generating a new address retires the current one immediately. Anything " +
                    "sent to the old address is dropped.",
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
                text = "Android hands Saku the alerts your banking apps post, so a payment is " +
                    "filed the moment it lands. The text is read here on this device: nothing " +
                    "you were notified about leaves it.",
                style = SakuTheme.type.bodyMedium,
                color = colors.onSurfaceVariant,
            )

            InlineSwitch(
                title = "Read banking notifications",
                subtitle = "Only the apps you allow, and only payment alerts",
                checked = daemonOn,
                onCheckedChange = { enabled ->
                    preferences.notificationDaemon = enabled
                    // Switching it on is the consent moment: choose the apps straight away.
                    if (enabled) onOpenDaemonApps()
                },
            )

            if (daemonOn) {
                SakuListRow(
                    title = "Apps the daemon may read",
                    subtitle = if (access) {
                        "Tap to change which apps hand Saku their alerts"
                    } else {
                        "Notification access is still off"
                    },
                    icon = SakuIcons.FilterList,
                    onClick = onOpenDaemonApps,
                    trailing = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SakuMono(
                                text = watchSummary(sampleWatchedApps, watched),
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
                    text = "Off, and reading nothing. Turn it on to choose which apps it may read.",
                    style = SakuTheme.type.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AiCard(preferences: SakuPreferences) {    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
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
                        "Connected \u00B7 ${ai.provider.label}"
                    } else {
                        "Bundled model"
                    },
                    level = LabelLevel.Medium,
                    color = if (connected) SakuTheme.semantic.success
                    else colors.onSurfaceVariant,
                )
            }
            SakuText(
                text = "Run the planner on your own model. Add an API key and every prompt Saku " +
                    "AI sends is billed to your provider account, not to a Saku plan.",
                style = SakuTheme.type.bodyMedium,
                color = colors.onSurfaceVariant,
            )

            SakuLabel(
                text = "Provider",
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
                    text = "Your key is stored on this device only and is never shown again. " +
                        "Disconnect to remove it.",
                    style = SakuTheme.type.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                SakuButton(
                    text = "Disconnect key",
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
                    label = "API key",
                    leadingIcon = SakuIcons.Key,
                    visualTransformation = if (keyVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingContent = {
                        SakuIconButton(
                            icon = if (keyVisible) SakuIcons.VisibilityOff else SakuIcons.Visibility,
                            contentDescription = if (keyVisible) "Hide API key" else "Show API key",
                            onClick = { keyVisible = !keyVisible },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                SakuButton(
                    text = "Connect key",
                    onClick = {
                        if (ai.submitKey(keyInput)) keyInput = ""
                    },
                    icon = SakuIcons.Link,
                    enabled = keyInput.trim().length >= MinApiKeyLength,
                    modifier = Modifier.fillMaxWidth(),
                )
                SakuText(
                    text = "The key is stored on this device only and never leaves it except in " +
                        "calls to your provider. Saku AI keeps working with bundled models when " +
                        "no key is set.",
                    style = SakuTheme.type.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

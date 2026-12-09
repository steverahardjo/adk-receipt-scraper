package sjrah.saku.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.LocalSakuAppearance
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.SakuThemeMode
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuChromeEdge
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuFloatingHeader
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuSwitch
import sjrah.saku.designsystem.components.SakuText
import sjrah.saku.designsystem.components.SakuTextField
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.designsystem.components.rememberSakuChromeState
import sjrah.saku.designsystem.components.sakuChrome
import sjrah.saku.designsystem.icon
import sjrah.saku.domain.AiKeyStatus
import sjrah.saku.domain.AiProvider
import sjrah.saku.domain.MinApiKeyLength
import sjrah.saku.domain.SakuLanguage
import sjrah.saku.domain.SakuPreferences
import sjrah.saku.domain.SakuUser
import sjrah.saku.domain.SampleUser

/**
 * Profile & settings (design: `design/screens/settings_profile`).
 *
 * Everything here writes into the shell-owned [SakuPreferences] (and the ambient appearance state
 * for the theme), so flipping a switch or connecting a key takes effect immediately and survives
 * navigating away and back. The page is a pushed route with no tab bar, so it owns its chrome
 * state like Budgets does.
 */
@Composable
fun SettingsScreen(
    preferences: SakuPreferences,
    onBack: () -> Unit,
    onOpenBudgets: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    user: SakuUser = SampleUser,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val chrome = rememberSakuChromeState()
    val scrollState = rememberScrollState()
    SakuChromeScrollDriver(scrollState, chrome)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface),
    ) {
        SakuFloatingHeader(
            title = "Saku",
            subtitle = "Profile & settings",
            onBack = onBack,
            modifier = Modifier
                .padding(horizontal = spacing.pageMargin, vertical = spacing.sm)
                .sakuChrome(chrome, SakuChromeEdge.Top),
            actions = {
                SakuIconButton(
                    icon = SakuIcons.Notifications,
                    contentDescription = "Open notifications",
                    onClick = {},
                )
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.pageMargin)
                .padding(top = spacing.lg, bottom = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.section),
        ) {
            ProfileCard(user)

            AppearanceSection()

            LanguageSection(preferences)

            InboxSection(preferences)

            AiSection(preferences)

            BudgetsSection(onOpenBudgets)

            NotificationsSection(preferences)

            PrivacySection(preferences)

            AboutSection()

            SakuButton(
                text = "Sign out",
                onClick = onSignOut,
                variant = SakuButtonVariant.Tonal,
                icon = SakuIcons.Logout,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ProfileCard(user: SakuUser) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    SakuCard(variant = SakuCardVariant.Elevated) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Big version of the header monogram; non-interactive here, the card is the
                // identity summary rather than another way into this page.
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(SakuShapes.pill)
                        .background(colors.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    SakuTitle(
                        text = user.initials,
                        level = TitleLevel.Large,
                        color = colors.onPrimaryContainer,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    SakuTitle(text = user.name, level = TitleLevel.Large, maxLines = 1)
                    SakuLabel(
                        text = user.email,
                        level = LabelLevel.Medium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    SakuLabel(
                        text = user.plan,
                        level = LabelLevel.Medium,
                        color = colors.onSurfaceVariant,
                    )
                    SakuLabel(
                        text = "Member since ${user.memberSince}",
                        level = LabelLevel.Medium,
                        color = colors.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    SakuTitle(text = "$42,850.00", level = TitleLevel.Large, numeric = true)
                    SakuLabel(
                        text = "net worth",
                        level = LabelLevel.Medium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceSection() {
    val spacing = SakuTheme.spacing
    val appearance = LocalSakuAppearance.current
    val selected = appearance?.mode ?: SakuThemeMode.System

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        SakuSectionHeader(title = "Appearance")
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            SakuThemeMode.entries.forEach { option ->
                SakuChip(
                    text = option.label,
                    variant = SakuChipVariant.Filter,
                    selected = selected == option,
                    onClick = { appearance?.selectMode(option) },
                    leadingIcon = option.icon,
                )
            }
        }
    }
}

@Composable
private fun LanguageSection(preferences: SakuPreferences) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        SakuSectionHeader(title = "Language & region")
        SakuText(
            text = "App language. Also sets date and number formats.",
            style = SakuTheme.type.bodyMedium,
            color = colors.onSurfaceVariant,
        )
        SakuListCard {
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
                                contentDescription = "Selected",
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    onClick = { preferences.language = language },
                )
            }
            SakuListRow(
                title = "Base currency",
                subtitle = "USD \u00B7 $",
                icon = SakuIcons.Payments,
                showDivider = true,
            )
        }
    }
}

@Composable
private fun InboxSection(preferences: SakuPreferences) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val clipboard = LocalClipboardManager.current
    val inbox = preferences.inbox

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        SakuSectionHeader(title = "Saku inbox")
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
                        "that arrive here are filed into your pockets automatically \u2014 no " +
                        "integration, no password to hand over.",
                    style = SakuTheme.type.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                        onClick = { clipboard.setText(AnnotatedString(inbox.address)) },
                    )
                }
                SakuLabel(
                    text = "${inbox.storedCount} items stored so far",
                    level = LabelLevel.Medium,
                    color = colors.onSurfaceVariant,
                )
                SakuButton(
                    text = "Generate new address",
                    onClick = { preferences.regenerateInbox() },
                    variant = SakuButtonVariant.Tonal,
                    icon = SakuIcons.Autorenew,
                    modifier = Modifier.fillMaxWidth(),
                )
                SakuText(
                    text = "Generating a new address retires the current one immediately. " +
                        "Anything sent to the old address is dropped.",
                    style = SakuTheme.type.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AiSection(preferences: SakuPreferences) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val ai = preferences.ai
    var keyInput by remember { mutableStateOf("") }
    var keyVisible by remember { mutableStateOf(false) }
    val connected = ai.status == AiKeyStatus.Connected

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        SakuSectionHeader(title = "Saku AI")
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
                            .background(
                                if (connected) SakuTheme.semantic.success
                                else colors.onSurfaceVariant,
                            ),
                    )
                    SakuLabel(
                        text = if (connected) "Connected \u00B7 ${ai.provider.label}" else "Not connected",
                        level = LabelLevel.Medium,
                        color = if (connected) SakuTheme.semantic.success
                        else colors.onSurfaceVariant,
                    )
                }
                SakuText(
                    text = "Run the planner on your own model. Add an API key and every prompt " +
                        "Saku AI sends is billed to your provider account, not to a Saku plan.",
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
                        text = "The key is stored on this device only and never leaves it except " +
                            "in calls to your provider. Saku AI keeps working with bundled models " +
                            "when no key is set.",
                        style = SakuTheme.type.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetsSection(onOpenBudgets: () -> Unit) {
    val spacing = SakuTheme.spacing
    // No domain field for rollover yet; it lives here until SakuPreferences gains one.
    var rollover by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        SakuSectionHeader(title = "Budgets")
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
                checked = rollover,
                onCheckedChange = { rollover = it },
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
        }
    }
}

@Composable
private fun NotificationsSection(preferences: SakuPreferences) {
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        SakuSectionHeader(title = "Notifications")
        SakuListCard {
            SwitchRow(
                title = "Cap alerts",
                subtitle = "When a pocket passes 90%",
                icon = SakuIcons.Warning,
                checked = preferences.capAlerts,
                onCheckedChange = { preferences.capAlerts = it },
            )
            SwitchRow(
                title = "Weekly digest",
                subtitle = "Sunday recap of the week's spend",
                icon = SakuIcons.Mail,
                checked = preferences.weeklyDigest,
                onCheckedChange = { preferences.weeklyDigest = it },
                showDivider = true,
            )
            SwitchRow(
                title = "Bill reminders",
                subtitle = "Three days before a recurring charge",
                icon = SakuIcons.CalendarMonth,
                checked = preferences.billReminders,
                onCheckedChange = { preferences.billReminders = it },
                showDivider = true,
            )
        }
    }
}

@Composable
private fun PrivacySection(preferences: SakuPreferences) {
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        SakuSectionHeader(title = "Privacy & security")
        SakuListCard {
            SwitchRow(
                title = "Hide balances",
                subtitle = "Mask figures until you tap them",
                icon = SakuIcons.VisibilityOff,
                checked = preferences.hideBalances,
                onCheckedChange = { preferences.hideBalances = it },
            )
            SwitchRow(
                title = "Biometric unlock",
                subtitle = "Face or fingerprint on open",
                icon = SakuIcons.Fingerprint,
                checked = preferences.biometricUnlock,
                onCheckedChange = { preferences.biometricUnlock = it },
                showDivider = true,
            )
        }
    }
}

@Composable
private fun AboutSection() {
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        SakuSectionHeader(title = "About")
        SakuListCard {
            SakuListRow(
                title = "Version",
                subtitle = "1.4.0 \u00B7 build 212",
                icon = SakuIcons.Info,
            )
            SakuListRow(
                title = "Design references",
                subtitle = "The Stitch screens this build follows",
                icon = SakuIcons.Description,
                showDivider = true,
                trailing = { ChevronTrailing() },
            )
            SakuListRow(
                title = "Licences",
                subtitle = "Open-source notices",
                icon = SakuIcons.Description,
                showDivider = true,
                trailing = { ChevronTrailing() },
            )
        }
    }
}

/** A settings row whose trailing control is a [SakuSwitch] bound to a preference. */
@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    showDivider: Boolean = false,
) {
    SakuListRow(
        title = title,
        subtitle = subtitle,
        icon = icon,
        showDivider = showDivider,
        trailing = {
            SakuSwitch(checked = checked, onCheckedChange = onCheckedChange)
        },
    )
}

@Composable
private fun ChevronTrailing() {
    Icon(
        imageVector = SakuIcons.ChevronRight,
        contentDescription = null,
        tint = SakuTheme.colors.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
    )
}

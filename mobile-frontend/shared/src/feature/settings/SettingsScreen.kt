package sjrah.saku.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.LocalSakuAppearance
import sjrah.saku.designsystem.SakuBrandIcons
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
import sjrah.saku.domain.AppPin
import sjrah.saku.domain.AppPinLength
import sjrah.saku.domain.MinApiKeyLength
import sjrah.saku.domain.SakuLanguage
import sjrah.saku.domain.SakuPreferences
import sjrah.saku.domain.SakuUser
import sjrah.saku.domain.SampleUser
import sjrah.saku.domain.WatchedApp
import sjrah.saku.domain.sampleWatchedApps
import sjrah.saku.domain.watchSummary

/**
 * Profile & settings (design: `design/screens/settings_profile`).
 *
 * One scrolling page under four section headers, so a switch sits next to the switches it belongs
 * with instead of in one undifferentiated list:
 *
 *  - **Account & security** — who is signed in, the app PIN, biometrics, sign-out.
 *  - **Automation** — the statement parser, Saku AI, and the automatic pricing it reads from.
 *  - **Preferences** — appearance, language, foreign exchange, obfuscated amounts, budgeting.
 *  - **Notifications** — the four things Saku is allowed to interrupt you about.
 *
 * Everything here writes into the shell-owned [SakuPreferences] (and the ambient appearance state
 * for the theme), so flipping a switch or connecting a key takes effect immediately and survives
 * navigating away and back. The page is a pushed route with no tab bar, so it owns its chrome state
 * like Budgets does.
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

            AccountSecuritySection(preferences, user, onSignOut)

            AutomationSection(preferences)

            PreferencesSection(preferences, onOpenBudgets)

            NotificationsSection(preferences)

            AboutSection()
        }
    }
}

// region Account & security

/** The PIN prompt currently open under the security card. */
private enum class PinPrompt {
    /** No code yet — set the first one. */
    Enable,

    /** A code is set — replace it. */
    Change,

    /** A code is set — remove it, which needs the code itself. */
    Disable,
}

@Composable
private fun AccountSecuritySection(
    preferences: SakuPreferences,
    user: SakuUser,
    onSignOut: () -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val pin = preferences.pin

    // The card's last unhandled choice: `null` while no PIN editor is open.
    var prompt by remember { mutableStateOf<PinPrompt?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        SakuSectionHeader(title = "Account & security")
        SakuText(
            text = "Who is signed in, and what Saku asks for before it shows your balances.",
            style = SakuTheme.type.bodyMedium,
            color = colors.onSurfaceVariant,
        )

        SakuListCard {
            SakuListRow(
                title = "Signed in as",
                subtitle = user.email,
                icon = SakuIcons.Mail,
            )
            SwitchRow(
                title = "App PIN",
                subtitle = if (pin.isEnabled) {
                    "$AppPinLength digits, asked for on open"
                } else {
                    "Ask for a code when Saku opens"
                },
                icon = SakuIcons.Lock,
                checked = pin.isEnabled,
                // The switch only moves once the code is saved or confirmed, so it opens the
                // editor rather than flipping straight away.
                onCheckedChange = { enabling ->
                    prompt = if (enabling) PinPrompt.Enable else PinPrompt.Disable
                },
                showDivider = true,
            )
            if (pin.isEnabled) {
                SakuListRow(
                    title = "Change PIN",
                    subtitle = "Pick a different code",
                    icon = SakuIcons.Dialpad,
                    showDivider = true,
                    trailing = { ChevronTrailing() },
                    onClick = { prompt = PinPrompt.Change },
                )
            }
            SwitchRow(
                title = "Biometric unlock",
                subtitle = if (pin.isEnabled) {
                    "Face or fingerprint instead of the code"
                } else {
                    "Face or fingerprint on open"
                },
                icon = SakuIcons.Fingerprint,
                checked = preferences.biometricUnlock,
                onCheckedChange = { preferences.biometricUnlock = it },
                showDivider = true,
            )
        }

        if (prompt != null) {
            PinCard(
                mode = prompt!!,
                pin = pin,
                onDismiss = { prompt = null },
                onDone = { prompt = null },
            )
        }

        SakuButton(
            text = "Sign out",
            onClick = {
                pin.forget()
                onSignOut()
            },
            variant = SakuButtonVariant.Tonal,
            icon = SakuIcons.Logout,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * The inline editor for the app PIN: two fields when setting a code (choose, then confirm) and one
 * when turning the lock off, which also has to match.
 */
@Composable
private fun PinCard(
    mode: PinPrompt,
    pin: AppPin,
    onDismiss: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val locking = mode != PinPrompt.Disable

    // Keyed on the mode so switching from "enable" to "change" starts from empty fields.
    var first by remember(mode) { mutableStateOf("") }
    var second by remember(mode) { mutableStateOf("") }
    var error by remember(mode) { mutableStateOf<String?>(null) }

    val title = when (mode) {
        PinPrompt.Enable -> "Set an app PIN"
        PinPrompt.Change -> "Change your PIN"
        PinPrompt.Disable -> "Turn off the app PIN"
    }
    val blurb = when (mode) {
        PinPrompt.Disable ->
            "Enter your current $AppPinLength-digit code to remove it. Saku will open without " +
                "asking, so keep the phone's own lock screen on."

        else ->
            "Choose $AppPinLength digits. Saku asks for them when it opens, and again after a " +
                "minute in the background."
    }

    SakuCard(variant = SakuCardVariant.Elevated) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            SakuTitle(text = title, level = TitleLevel.Small)
            SakuText(
                text = blurb,
                style = SakuTheme.type.bodySmall,
                color = colors.onSurfaceVariant,
            )

            PinField(
                label = if (locking) "New PIN" else "Current PIN",
                value = first,
                onValueChange = {
                    first = it
                    error = null
                },
            )
            if (locking) {
                PinField(
                    label = "Confirm PIN",
                    value = second,
                    onValueChange = {
                        second = it
                        error = null
                    },
                )
            }

            error?.let { message ->
                SakuLabel(text = message, level = LabelLevel.Medium, color = colors.error)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                SakuButton(
                    text = if (locking) "Save PIN" else "Turn off PIN",
                    onClick = {
                        val done = if (locking) {
                            when {
                                !pin.isWellFormed(first) -> {
                                    error = "Use exactly $AppPinLength digits."
                                    false
                                }

                                first != second -> {
                                    error = "The two codes don't match."
                                    false
                                }

                                else -> pin.enable(first)
                            }
                        } else {
                            if (pin.disable(first)) {
                                true
                            } else {
                                error = "That code doesn't match."
                                false
                            }
                        }
                        if (done) onDone()
                    },
                    enabled = first.length == AppPinLength && (!locking || second.isNotEmpty()),
                    modifier = Modifier.weight(1f),
                )
                SakuButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    variant = SakuButtonVariant.Ghost,
                )
            }
        }
    }
}

/** A masked, digit-only [SakuTextField] that can never hold more (or other) than a PIN. */
@Composable
private fun PinField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
) {
    SakuTextField(
        value = value,
        onValueChange = { raw ->
            onValueChange(raw.filter { it in '0'..'9' }.take(AppPinLength))
        },
        placeholder = "\u2022".repeat(AppPinLength),
        label = label,
        leadingIcon = SakuIcons.Dialpad,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Next,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

// endregion

// region Automation

@Composable
private fun AutomationSection(preferences: SakuPreferences) {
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
            NotificationDaemonCard(preferences)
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
    val clipboard = LocalClipboardManager.current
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
                    onClick = { clipboard.setText(AnnotatedString(inbox.address)) },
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
 * The app list is consent, not configuration, so it opens itself the moment the daemon is switched
 * on — that is the one moment the user has to answer "which apps". The row keeps it reachable
 * afterwards, and the list collapses with the daemon.
 */
@Composable
private fun NotificationDaemonCard(preferences: SakuPreferences) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val semantic = SakuTheme.semantic
    val daemonOn = preferences.notificationDaemon
    val access = preferences.notificationAccessGranted
    var appsOpen by rememberSaveable { mutableStateOf(false) }
    val watched = preferences.watchedApps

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
                            when {
                                !daemonOn -> colors.outlineVariant
                                !access -> semantic.warning
                                else -> semantic.success
                            },
                        ),
                )
                SakuLabel(
                    text = when {
                        !daemonOn -> "Off"
                        !access -> "Waiting for notification access"
                        watched.isEmpty() -> "No apps allowed"
                        else -> "Listening to ${watchSummary(sampleWatchedApps, watched)}"
                    },
                    level = LabelLevel.Medium,
                    color = when {
                        !daemonOn -> colors.onSurfaceVariant
                        !access -> semantic.warning
                        else -> semantic.success
                    },
                )
            }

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
                    // First run: the app list is the point of switching this on.
                    appsOpen = enabled
                },
            )

            if (daemonOn) {
                if (!access) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SakuShapes.md)
                            .background(colors.surfaceContainer)
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            SakuLabel(text = "Notification access", level = LabelLevel.Medium)
                            SakuLabel(
                                text = "Android has to hand Saku the alerts before the daemon " +
                                    "can read them.",
                                level = LabelLevel.Small,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        SakuButton(
                            text = "Allow",
                            onClick = { preferences.notificationAccessGranted = true },
                            variant = SakuButtonVariant.Tonal,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SakuShapes.md)
                        .clickable(role = Role.Button) { appsOpen = !appsOpen }
                        .padding(vertical = spacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SakuLabel(
                        text = "Apps the daemon may read",
                        level = LabelLevel.Large,
                        modifier = Modifier.weight(1f),
                    )
                    SakuMono(
                        text = watchSummary(sampleWatchedApps, watched),
                        level = MonoLevel.Small,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = SakuIcons.ChevronDown,
                        contentDescription = if (appsOpen) "Hide apps" else "Show apps",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(if (appsOpen) 180f else 0f),
                    )
                }

                AnimatedVisibility(visible = appsOpen) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        SakuListCard {
                            sampleWatchedApps.forEachIndexed { index, app ->
                                WatchedAppRow(
                                    app = app,
                                    watched = app.id in watched,
                                    onWatchedChange = { preferences.setWatchedApp(app.id, it) },
                                    showDivider = index < sampleWatchedApps.lastIndex,
                                )
                            }
                        }
                        SakuText(
                            text = "Switching an app off stops the daemon reading it, and " +
                                "Android can revoke access at any time in system settings.",
                            style = SakuTheme.type.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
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

/** One app in the watch list: what it is, the package it filters on, and its own switch. */
@Composable
private fun WatchedAppRow(
    app: WatchedApp,
    watched: Boolean,
    onWatchedChange: (Boolean) -> Unit,
    showDivider: Boolean,
) {
    SakuListRow(
        title = app.name,
        subtitle = "${app.kind} \u00B7 ${app.packageName}",
        icon = if (app.kind == "Bank") SakuIcons.AccountBalance else SakuIcons.Wallet,
        showDivider = showDivider,
        trailing = {
            SakuSwitch(checked = watched, onCheckedChange = onWatchedChange)
        },
    )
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

// endregion

// region Preferences

@Composable
private fun PreferencesSection(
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
                text = "The app language also sets how dates and numbers are formatted.",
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
                            contentDescription = "Selected",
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

// endregion

// region Notifications

@Composable
private fun NotificationsSection(preferences: SakuPreferences) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            SakuSectionHeader(title = "Notifications")
            SakuText(
                text = "The only four reasons Saku will interrupt you. Anything else stays in " +
                    "the app.",
                style = SakuTheme.type.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }

        SakuListCard {
            SwitchRow(
                title = "Bill dates",
                subtitle = "Three days before a recurring charge",
                icon = SakuIcons.CalendarMonth,
                checked = preferences.billDateAlerts,
                onCheckedChange = { preferences.billDateAlerts = it },
            )
            SwitchRow(
                title = "Budget & limit",
                subtitle = "When a pocket passes 90% of its cap",
                icon = SakuIcons.Warning,
                checked = preferences.budgetAlerts,
                onCheckedChange = { preferences.budgetAlerts = it },
                showDivider = true,
            )
            SwitchRow(
                title = "Daily reminder",
                subtitle = "An evening nudge to log the day's spending",
                icon = SakuIcons.Schedule,
                checked = preferences.dailyReminder,
                onCheckedChange = { preferences.dailyReminder = it },
                showDivider = true,
            )
            SwitchRow(
                title = "Weekly check",
                subtitle = "Sunday recap of the week's spend",
                icon = SakuIcons.Mail,
                checked = preferences.weeklyCheck,
                onCheckedChange = { preferences.weeklyCheck = it },
                showDivider = true,
            )
        }
    }
}

// endregion

// region Shared pieces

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

/** A titled sub-group inside a section, so each header can carry more than one card. */
@Composable
private fun SettingsBlock(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = SakuTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        SakuTitle(text = title, level = TitleLevel.Small)
        content()
    }
}

/** A settings row whose trailing control is a [SakuSwitch] bound to a preference. */
@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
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

/** The same switch pairing as [SwitchRow], for cards that hold prose rather than a list. */
@Composable
private fun InlineSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            SakuLabel(text = title, level = LabelLevel.Large)
            SakuLabel(
                text = subtitle,
                level = LabelLevel.Small,
                color = colors.onSurfaceVariant,
            )
        }
        SakuSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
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

// endregion

package sjrah.saku.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuText
import sjrah.saku.designsystem.components.SakuTextField
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.designsystem.icon
import sjrah.saku.domain.AppPin
import sjrah.saku.domain.AppPinLength
import sjrah.saku.domain.SakuPreferences
import sjrah.saku.domain.SakuUser
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.fill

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
internal fun AccountSecuritySection(
    preferences: SakuPreferences,
    user: SakuUser,
    onSignOut: () -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val copy = SakuStrings.current.settings
    val pin = preferences.pin

    // The card's last unhandled choice: `null` while no PIN editor is open.
    var prompt by remember { mutableStateOf<PinPrompt?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        SakuSectionHeader(title = copy.accountSecurity)
        SakuText(
            text = copy.accountSecurityBlurb,
            style = SakuTheme.type.bodyMedium,
            color = colors.onSurfaceVariant,
        )

        SakuListCard {
            SakuListRow(
                title = copy.signedInAs,
                subtitle = user.email,
                icon = SakuIcons.Mail,
            )
            SwitchRow(
                title = copy.appPin,
                subtitle = if (pin.isEnabled) {
                    copy.appPinEnabledTemplate.fill(AppPinLength)
                } else {
                    copy.appPinDisabled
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
                    title = copy.changePin,
                    subtitle = copy.changePinSubtitle,
                    icon = SakuIcons.Dialpad,
                    showDivider = true,
                    trailing = { ChevronTrailing() },
                    onClick = { prompt = PinPrompt.Change },
                )
            }
            SwitchRow(
                title = copy.biometric,
                subtitle = if (pin.isEnabled) {
                    copy.biometricEnabled
                } else {
                    copy.biometricDisabled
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
            text = copy.signOut,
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
    val copy = SakuStrings.current.settings
    val locking = mode != PinPrompt.Disable

    // Keyed on the mode so switching from "enable" to "change" starts from empty fields.
    var first by remember(mode) { mutableStateOf("") }
    var second by remember(mode) { mutableStateOf("") }
    var error by remember(mode) { mutableStateOf<String?>(null) }

    val title = when (mode) {
        PinPrompt.Enable -> copy.pinEnableTitle
        PinPrompt.Change -> copy.pinChangeTitle
        PinPrompt.Disable -> copy.pinDisableTitle
    }
    val blurb = when (mode) {
        PinPrompt.Disable -> copy.pinDisableBlurbTemplate.fill(AppPinLength)
        else -> copy.pinEnableBlurbTemplate.fill(AppPinLength)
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
                label = if (locking) copy.newPin else copy.currentPin,
                value = first,
                onValueChange = {
                    first = it
                    error = null
                },
            )
            if (locking) {
                PinField(
                    label = copy.confirmPin,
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
                    text = if (locking) copy.savePin else copy.turnOffPin,
                    onClick = {
                        val done = if (locking) {
                            when {
                                !pin.isWellFormed(first) -> {
                                    error = copy.pinErrorLengthTemplate.fill(AppPinLength)
                                    false
                                }

                                first != second -> {
                                    error = copy.pinErrorMismatch
                                    false
                                }

                                else -> pin.enable(first)
                            }
                        } else {
                            if (pin.disable(first)) {
                                true
                            } else {
                                error = copy.pinErrorWrong
                                false
                            }
                        }
                        if (done) onDone()
                    },
                    enabled = first.length == AppPinLength && (!locking || second.isNotEmpty()),
                    modifier = Modifier.weight(1f),
                )
                SakuButton(
                    text = copy.cancel,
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

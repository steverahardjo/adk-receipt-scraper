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

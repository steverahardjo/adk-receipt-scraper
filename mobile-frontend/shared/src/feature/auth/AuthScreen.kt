package sjrah.saku.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.*
import sjrah.saku.feature.onboarding.GradientLogoBadge
import sjrah.saku.feature.onboarding.OnboardingBackdrop
import sjrah.saku.feature.onboarding.ProviderButton
import sjrah.saku.feature.onboarding.SignInProvider
import sjrah.saku.localization.SakuStrings

/**
 * The register/login page shown after the splash screen.
 *
 * One page carries both halves of the gate: the segmented control flips between logging back in and
 * creating an account, so the user never has to hunt for the other form. The form is a stub — it
 * validates shape and hands a [sjrah.saku.domain.SakuUser] upward; there is no account store yet.
 *
 * @param onSubmit called when the primary action is pressed; the shell decides whether a login opens
 *   the returning-user welcome page or a registration enters onboarding.
 * @param onProvider called for the GitHub/Google tap-through stubs.
 */
@Composable
fun AuthScreen(
    draft: AuthDraft,
    onDraftChange: (AuthDraft) -> Unit,
    onSubmit: () -> Unit,
    onProvider: (SignInProvider) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.auth
    var passwordVisible by remember { mutableStateOf(false) }
    val isRegister = draft.mode == AuthMode.Register

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surfaceContainerLowest),
    ) {
        OnboardingBackdrop(modifier = Modifier.matchParentSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.pageMargin, vertical = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.section),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GradientLogoBadge(size = 44.dp)
                SakuTitle(
                    text = strings.app.name,
                    level = TitleLevel.Medium,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                SakuThemeToggle()
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                SakuLabel(
                    text = if (isRegister) copy.registerEyebrow else copy.loginEyebrow,
                    level = LabelLevel.Medium,
                    color = colors.primary,
                )
                SakuDisplay(
                    text = if (isRegister) copy.registerHeading else copy.loginHeading,
                    mobile = false,
                    numeric = false,
                    maxLines = 2,
                    textAlign = TextAlign.End,
                )
                SakuBody(
                    text = if (isRegister) copy.registerBlurb else copy.loginBlurb,
                    level = BodyLevel.Large,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.End,
                )
            }

            SakuSegmentedControl(
                segments = listOf(SakuSegment(copy.loginTab), SakuSegment(copy.registerTab)),
                selectedIndex = draft.mode.ordinal,
                onSelect = { index ->
                    onDraftChange(draft.copy(mode = AuthMode.entries[index]))
                },
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                if (isRegister) {
                    SakuTextField(
                        value = draft.name,
                        onValueChange = { onDraftChange(draft.copy(name = it)) },
                        label = copy.nameLabel,
                        placeholder = copy.namePlaceholder,
                    )
                }
                SakuTextField(
                    value = draft.email,
                    onValueChange = { onDraftChange(draft.copy(email = it)) },
                    label = copy.emailLabel,
                    placeholder = copy.emailPlaceholder,
                    leadingIcon = SakuIcons.Mail,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
                SakuTextField(
                    value = draft.password,
                    onValueChange = { onDraftChange(draft.copy(password = it)) },
                    label = copy.passwordLabel,
                    placeholder = copy.passwordPlaceholder,
                    leadingIcon = SakuIcons.Lock,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingContent = {
                        SakuIconButton(
                            icon = if (passwordVisible) SakuIcons.VisibilityOff else SakuIcons.Visibility,
                            contentDescription = copy.passwordLabel,
                            onClick = { passwordVisible = !passwordVisible },
                            containerColor = Color.Transparent,
                            hoverColor = colors.surfaceContainerHigh,
                            size = 32.dp,
                            iconSize = 18.dp,
                        )
                    },
                )
                SakuButton(
                    text = if (isRegister) copy.registerAction else copy.loginAction,
                    onClick = onSubmit,
                    enabled = draft.canSubmit,
                    icon = SakuIcons.ArrowForward,
                    size = SakuButtonSize.Large,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(colors.outlineVariant),
                )
                SakuLabel(
                    text = copy.divider,
                    level = LabelLevel.Small,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(colors.outlineVariant),
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                ProviderButton(
                    label = copy.continueGithub,
                    icon = SakuBrandIcons.GitHub,
                    iconTint = colors.onSurface,
                    onClick = { onProvider(SignInProvider.GitHub) },
                )
                ProviderButton(
                    label = copy.continueGoogle,
                    icon = SakuBrandIcons.Google,
                    iconTint = Color.Unspecified,
                    onClick = { onProvider(SignInProvider.Google) },
                )
            }

            Spacer(Modifier.height(spacing.sm))
        }
    }
}

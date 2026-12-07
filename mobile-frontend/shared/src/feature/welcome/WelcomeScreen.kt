package sjrah.saku.feature.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuBrandIcons
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.HeadlineLevel
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuHeadline
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuLogo
import sjrah.saku.designsystem.components.SakuThemeToggle

/**
 * Welcome / sign-in (design: `design/screens/onboarding_welcome_mode_choice`), step 1 of 2.
 *
 * The provider buttons are the only interactive elements; authenticating is a domain concern, so they
 * simply advance the flow for now.
 */
@Composable
fun WelcomeScreen(
    onSignIn: () -> Unit,
    onReplayIntro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageMargin, vertical = spacing.section),
        verticalArrangement = Arrangement.spacedBy(spacing.section),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuLogo(size = 44.dp)
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SakuThemeToggle()
                SakuChip(
                    text = "Step 1 of 2",
                    onClick = onReplayIntro,
                    leadingIcon = SakuIcons.Replay,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            SakuLabel(
                text = "Get started",
                level = LabelLevel.Medium,
                color = colors.primary,
            )
            SakuHeadline(text = "Welcome to Saku", level = HeadlineLevel.Large)
            SakuBody(
                text = "Pick an account below to sign in and continue. Your pockets, funds and net " +
                    "worth stay in one place.",
                level = BodyLevel.Large,
                color = colors.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            SakuButton(
                text = "Continue with GitHub",
                onClick = onSignIn,
                icon = SakuBrandIcons.GitHub,
                iconTint = colors.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth(),
            )
            SakuButton(
                text = "Continue with Google",
                onClick = onSignIn,
                variant = SakuButtonVariant.Tonal,
                icon = SakuBrandIcons.Google,
                iconTint = colors.onSurface,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            SakuBody(
                text = "Saku never stores your banking credentials and only reads balances you approve.",
                level = BodyLevel.Small,
                color = colors.onSurfaceVariant,
            )
            SakuButton(
                text = "Replay intro",
                onClick = onReplayIntro,
                variant = SakuButtonVariant.Ghost,
                icon = SakuIcons.Replay,
            )
        }
    }
}

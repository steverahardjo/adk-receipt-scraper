package sjrah.saku.feature.auth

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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.*
import sjrah.saku.domain.SakuUser
import sjrah.saku.feature.onboarding.GradientLogoBadge
import sjrah.saku.feature.onboarding.OnboardingBackdrop
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.fill

/**
 * The returning-user landing page: somebody who is already signed in is met by name and one action
 * back to the dashboard, rather than being dropped straight into Home or asked to log in again.
 *
 * @param onContinue takes the user to Home.
 * @param onSwitchAccount returns to the auth screen so another identity can sign in.
 */
@Composable
fun WelcomeBackScreen(
    user: SakuUser,
    onContinue: () -> Unit,
    onSwitchAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.welcomeBack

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
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                SakuLabel(
                    text = copy.eyebrow,
                    level = LabelLevel.Medium,
                    color = colors.primary,
                )
                SakuDisplay(
                    text = copy.heading,
                    mobile = false,
                    numeric = false,
                    textAlign = TextAlign.Center,
                )
                SakuDisplay(
                    text = user.name,
                    mobile = false,
                    numeric = false,
                    color = colors.primary,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                )
                SakuBody(
                    text = copy.blurb,
                    level = BodyLevel.Large,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            SakuCard(variant = SakuCardVariant.Elevated) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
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
                            text = copy.signedInAsTemplate.fill(user.email),
                            level = LabelLevel.Medium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                SakuButton(
                    text = copy.continueAction,
                    onClick = onContinue,
                    icon = SakuIcons.ArrowForward,
                    size = SakuButtonSize.Large,
                    modifier = Modifier.fillMaxWidth(),
                )
                SakuButton(
                    text = copy.switchAccount,
                    onClick = onSwitchAccount,
                    variant = SakuButtonVariant.Ghost,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

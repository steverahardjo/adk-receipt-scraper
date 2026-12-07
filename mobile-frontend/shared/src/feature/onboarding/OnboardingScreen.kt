package sjrah.saku.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.HeadlineLevel
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuHeadline
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuIconTile
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuLogo
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.TitleLevel

/**
 * Two-step onboarding from the design: sign in (step 1), then choose a setup mode (step 2).
 *
 * @param onFinish receives `true` when the user picked the agentic (chat-led) setup, `false` for the
 * direct workspace.
 */
@Composable
fun OnboardingScreen(
    onFinish: (agenticSetup: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var step by remember { mutableStateOf(0) }

    when (step) {
        0 -> WelcomeStep(
            modifier = modifier,
            onContinue = { step = 1 },
        )

        else -> ModeChoiceStep(
            modifier = modifier,
            onBack = { step = 0 },
            onFinish = onFinish,
        )
    }
}

@Composable
private fun WelcomeStep(
    onContinue: () -> Unit,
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
            SakuLabel(
                text = "Step 1 of 2",
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            SakuHeadline(text = "Welcome to Saku", level = HeadlineLevel.Large)
            SakuBody(
                text = "Your AI-assisted net worth tracker. Connect an account to map your pockets, " +
                    "funds and monthly budget in minutes.",
                level = BodyLevel.Large,
                color = colors.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            SakuButton(
                text = "Continue with GitHub",
                onClick = onContinue,
                icon = SakuIcons.Check,
                modifier = Modifier.fillMaxWidth(),
            )
            SakuButton(
                text = "Continue with Google",
                onClick = onContinue,
                variant = SakuButtonVariant.Tonal,
                icon = SakuIcons.ArrowForward,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SakuLabel(
            text = "Saku never stores your banking credentials.",
            level = LabelLevel.Small,
            color = colors.outline,
        )
    }
}

@Composable
private fun ModeChoiceStep(
    onBack: () -> Unit,
    onFinish: (agenticSetup: Boolean) -> Unit,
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
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuIconButton(
                icon = SakuIcons.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
            )
            SakuLabel(
                text = "Setup mode · Step 2 of 2",
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            SakuHeadline(text = "Personalize your start", level = HeadlineLevel.Large)
            SakuBody(
                text = "Pick an AI-guided setup in chat, or jump straight into your workspace.",
                level = BodyLevel.Large,
                color = colors.onSurfaceVariant,
            )
        }

        SetupModeCard(
            title = "Agentic onboarding",
            description = "Map your pockets, budget and linked accounts conversationally with Saku AI.",
            iconBadge = "AI",
            onClick = { onFinish(true) },
        )
        SetupModeCard(
            title = "Normal onboarding",
            description = "Skip the chat and organise wallets and expenses yourself in the overview.",
            iconBadge = "DIY",
            onClick = { onFinish(false) },
        )

        SakuChip(
            text = "Agentic setup is recommended for new accounts",
            leadingIcon = SakuIcons.AutoAwesome,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SetupModeCard(
    title: String,
    description: String,
    iconBadge: String,
    onClick: () -> Unit,
) {
    val spacing = SakuTheme.spacing
    SakuCard(
        variant = SakuCardVariant.Interactive,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.Top,
        ) {
            SakuIconTile(
                icon = SakuIcons.AutoAwesome,
                contentDescription = null,
                containerColor = SakuTheme.colors.primaryContainer,
                contentColor = SakuTheme.colors.onPrimaryContainer,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SakuTitle(text = title, level = TitleLevel.Medium)
                    SakuLabel(
                        text = iconBadge,
                        level = LabelLevel.Small,
                        color = SakuTheme.colors.onSurfaceVariant,
                    )
                }
                SakuBody(
                    text = description,
                    color = SakuTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}

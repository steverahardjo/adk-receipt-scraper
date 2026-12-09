package sjrah.saku.feature.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuBrandIcons
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.HeadlineLevel
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuHeadline
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuIconTile
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.SakuThemeToggle
import sjrah.saku.designsystem.components.TitleLevel

/**
 * Setup mode choice (design: `design/screens/onboarding_step_2_mode_choice`), step 2 of 2.
 *
 * The agentic path drops the user into Saku AI to map pockets conversationally; the direct path opens
 * the workspace.
 *
 * @param onFinish `true` for the AI-led setup, `false` for the direct workspace.
 */
@Composable
fun OnboardingScreen(
    onBack: () -> Unit,
    onFinish: (agenticSetup: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    var agenticSelected by remember { mutableStateOf(true) }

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
                contentDescription = "Back to sign in",
                onClick = onBack,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                SakuLabel(
                    text = "Setup mode",
                    level = LabelLevel.Medium,
                    color = colors.onSurfaceVariant,
                )
                StepProgress(step = 2, total = 2)
            }
            SakuThemeToggle()
        }

        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            SakuHeadline(text = "Personalize your start", level = HeadlineLevel.Large)
            SakuBody(
                text = "Choose an AI-guided setup in chat, or jump straight into your workspace.",
                level = BodyLevel.Large,
                color = colors.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            SetupModeCard(
                title = "Agentic onboarding",
                badge = "AI chat",
                description = "Start in Saku AI to map your pockets, monthly budget and linked " +
                    "accounts conversationally.",
                icon = SakuBrandIcons.Gemini,
                selected = agenticSelected,
                onClick = { agenticSelected = true },
            )
            SetupModeCard(
                title = "Normal onboarding",
                badge = "Direct",
                description = "Skip the chat and go straight to your home overview to organise " +
                    "wallets and expenses yourself.",
                icon = SakuIcons.Tune,
                selected = !agenticSelected,
                onClick = { agenticSelected = false },
            )
        }

        SakuButton(
            text = if (agenticSelected) "Continue to Saku AI chat" else "Go to my workspace",
            onClick = { onFinish(agenticSelected) },
            icon = if (agenticSelected) SakuBrandIcons.Gemini else SakuIcons.ArrowForward,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Two-segment step indicator: the completed step is indigo, the pending one is a muted rail. */
@Composable
private fun StepProgress(step: Int, total: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.xs),
    ) {
        repeat(total) { index ->
            val done = index < step
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(SakuShapes.pill)
                    .background(
                        if (done) SakuTheme.colors.primary else SakuTheme.colors.surfaceContainerHigh,
                    ),
            )
        }
    }
}

@Composable
private fun SetupModeCard(
    title: String,
    badge: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val container by animateColorAsState(
        targetValue = if (selected) colors.surfaceContainer else colors.surfaceContainerLow,
        animationSpec = tween(SakuTheme.motion.stateChangeDurationMillis),
        label = "SetupModeCard container",
    )

    SakuCard(
        variant = SakuCardVariant.Action,
        onClick = onClick,
        containerColor = container,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.Top,
        ) {
            SakuIconTile(
                icon = icon,
                contentDescription = null,
                containerColor = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                contentColor = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SakuTitle(text = title, level = TitleLevel.Medium, maxLines = 1)
                    SakuLabel(
                        text = badge,
                        level = LabelLevel.Small,
                        color = colors.onSurfaceVariant,
                    )
                }
                SakuBody(
                    text = description,
                    level = BodyLevel.Small,
                    color = colors.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .padding(top = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (selected) SakuIcons.CheckCircle else SakuIcons.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (selected) colors.primary else colors.outline,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

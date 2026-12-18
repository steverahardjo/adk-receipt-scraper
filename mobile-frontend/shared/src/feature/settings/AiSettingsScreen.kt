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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuBrandIcons
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuChromeScaffold
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuFloatingHeader
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuText
import sjrah.saku.designsystem.components.SakuTextField
import sjrah.saku.designsystem.components.SakuThemeToggle
import sjrah.saku.designsystem.components.rememberSakuChromeState
import sjrah.saku.designsystem.icon
import sjrah.saku.domain.AiKeyStatus
import sjrah.saku.domain.AiProvider
import sjrah.saku.domain.MinApiKeyLength
import sjrah.saku.domain.SakuPreferences
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.fill

/**
 * The Saku AI provider and key settings, moved off the hub. Connecting a key is a multi-field task
 * with its own consent copy, so it gets the room to explain itself.
 */
@Composable
fun AiSettingsScreen(
    preferences: SakuPreferences,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.settings
    val chrome = rememberSakuChromeState()
    val scrollState = rememberScrollState()
    SakuChromeScrollDriver(scrollState, chrome)

    SakuChromeScaffold(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface),
        header = {
            SakuFloatingHeader(
                title = strings.app.name,
                subtitle = copy.sakuAi,
                onBack = onBack,
                modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = spacing.sm),
                chrome = chrome,
                actions = { SakuThemeToggle() },
            )
        },
    ) { topInset ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.pageMargin)
                .padding(top = topInset + spacing.lg, bottom = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            AiCard(preferences)
        }
    }
}

@Composable
private fun AiCard(preferences: SakuPreferences) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val copy = SakuStrings.current.settings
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
                        copy.connectedTemplate.fill(ai.provider.label)
                    } else {
                        copy.bundledModel
                    },
                    level = LabelLevel.Medium,
                    color = if (connected) SakuTheme.semantic.success
                    else colors.onSurfaceVariant,
                )
            }
            SakuText(
                text = copy.aiBlurb,
                style = SakuTheme.type.bodyMedium,
                color = colors.onSurfaceVariant,
            )

            SakuLabel(
                text = copy.provider,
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
                    text = copy.keyStoredConnected,
                    style = SakuTheme.type.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                SakuButton(
                    text = copy.disconnectKey,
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
                    label = copy.apiKey,
                    leadingIcon = SakuIcons.Key,
                    visualTransformation = if (keyVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingContent = {
                        SakuIconButton(
                            icon = if (keyVisible) SakuIcons.VisibilityOff else SakuIcons.Visibility,
                            contentDescription = if (keyVisible) copy.hideApiKey else copy.showApiKey,
                            onClick = { keyVisible = !keyVisible },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                SakuButton(
                    text = copy.connectKey,
                    onClick = {
                        if (ai.submitKey(keyInput)) keyInput = ""
                    },
                    icon = SakuIcons.Link,
                    enabled = keyInput.trim().length >= MinApiKeyLength,
                    modifier = Modifier.fillMaxWidth(),
                )
                SakuText(
                    text = copy.keyStoredBlurb,
                    style = SakuTheme.type.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

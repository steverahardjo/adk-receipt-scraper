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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import sjrah.saku.copyPlainText
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuChromeScaffold
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuFloatingHeader
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuText
import sjrah.saku.designsystem.components.SakuThemeToggle
import sjrah.saku.designsystem.components.rememberSakuChromeState
import sjrah.saku.designsystem.icon
import sjrah.saku.domain.SakuPreferences
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.fill

/**
 * The Saku inbox setup: the address documents are sent to, how many have arrived, and whether they
 * are filed without review. It lives on its own page because the address and its replacement are a
 * consent decision, not an everyday switch.
 */
@Composable
fun InboxSettingsScreen(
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
                subtitle = copy.statementParser,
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
            StatementParserCard(preferences)
        }
    }
}

@Composable
private fun StatementParserCard(preferences: SakuPreferences) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val copy = SakuStrings.current.settings
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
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
                    text = copy.active,
                    level = LabelLevel.Medium,
                    color = SakuTheme.semantic.success,
                )
            }
            SakuText(
                text = copy.inboxBlurb,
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
                    contentDescription = copy.copyInboxAddress,
                    onClick = { scope.launch { clipboard.copyPlainText(inbox.address) } },
                )
            }
            SakuLabel(
                text = copy.documentsReadTemplate.fill(inbox.storedCount),
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
            )
            InlineSwitch(
                title = copy.fileDocumentsAuto,
                subtitle = copy.fileDocumentsAutoSubtitle,
                checked = preferences.autoFileStatements,
                onCheckedChange = { preferences.autoFileStatements = it },
            )
            SakuButton(
                text = copy.generateNewAddress,
                onClick = { preferences.regenerateInbox() },
                variant = SakuButtonVariant.Tonal,
                icon = SakuIcons.Autorenew,
                modifier = Modifier.fillMaxWidth(),
            )
            SakuText(
                text = copy.generateNewAddressBlurb,
                style = SakuTheme.type.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

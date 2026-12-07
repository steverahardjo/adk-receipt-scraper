package sjrah.saku.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuThemeToggle
import sjrah.saku.designsystem.components.SakuTopBar

/**
 * A scaffold for destinations that only exist as design references so far.
 *
 * It keeps the shell walkable — the header, spacing and card treatment are the real thing — while the
 * body names the mockup the screen will be built from.
 */
@Composable
fun FeaturePlaceholder(
    title: String,
    subtitle: String,
    description: String,
    designReference: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageMargin)
            .padding(bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.section),
    ) {
        SakuTopBar(
            title = title,
            subtitle = subtitle,
            modifier = Modifier.padding(top = spacing.sm),
            leading = if (onBack == null) {
                null
            } else {
                {
                    SakuIconButton(
                        icon = SakuIcons.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                    )
                }
            },
            actions = {
                SakuThemeToggle()
            },
        )

        SakuCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                SakuLabel(
                    text = "Coming next",
                    level = LabelLevel.Medium,
                    color = colors.primary,
                )
                SakuBody(
                    text = description,
                    level = BodyLevel.Medium,
                    color = colors.onSurfaceVariant,
                )
                SakuMono(
                    text = designReference,
                    level = sjrah.saku.designsystem.components.MonoLevel.Small,
                    color = colors.outline,
                )
            }
        }
    }
}

package sjrah.saku.feature.expenses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.TitleLevel

@Composable
internal fun CashflowCard(
    label: String,
    amount: String,
    amountColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    SakuCard(
        modifier = modifier,
        variant = SakuCardVariant.Action,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(SakuTheme.spacing.xs)) {
            SakuLabel(
                text = label,
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
                maxLines = 2,
            )
            SakuTitle(
                text = amount,
                level = TitleLevel.Large,
                numeric = true,
                color = amountColor,
                maxLines = 1,
            )
        }
    }
}

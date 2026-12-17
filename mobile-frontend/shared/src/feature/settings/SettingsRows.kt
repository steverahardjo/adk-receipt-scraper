package sjrah.saku.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuSwitch
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.designsystem.icon

/** A titled sub-group inside a section, so each header can carry more than one card. */
@Composable
internal fun SettingsBlock(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = SakuTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        SakuTitle(text = title, level = TitleLevel.Small)
        content()
    }
}

/** A settings row whose trailing control is a [SakuSwitch] bound to a preference. */
@Composable
internal fun SwitchRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    showDivider: Boolean = false,
) {
    SakuListRow(
        title = title,
        subtitle = subtitle,
        icon = icon,
        showDivider = showDivider,
        trailing = {
            SakuSwitch(checked = checked, onCheckedChange = onCheckedChange)
        },
    )
}

@Composable
internal fun ChevronTrailing() {
    Icon(
        imageVector = SakuIcons.ChevronRight,
        contentDescription = null,
        tint = SakuTheme.colors.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
    )
}

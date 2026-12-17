package sjrah.saku.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuText
import sjrah.saku.designsystem.icon
import sjrah.saku.domain.SakuPreferences

@Composable
internal fun NotificationsSection(preferences: SakuPreferences) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            SakuSectionHeader(title = "Notifications")
            SakuText(
                text = "The only four reasons Saku will interrupt you. Anything else stays in " +
                    "the app.",
                style = SakuTheme.type.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }

        SakuListCard {
            SwitchRow(
                title = "Bill dates",
                subtitle = "Three days before a recurring charge",
                icon = SakuIcons.CalendarMonth,
                checked = preferences.billDateAlerts,
                onCheckedChange = { preferences.billDateAlerts = it },
            )
            SwitchRow(
                title = "Budget & limit",
                subtitle = "When a pocket passes 90% of its cap",
                icon = SakuIcons.Warning,
                checked = preferences.budgetAlerts,
                onCheckedChange = { preferences.budgetAlerts = it },
                showDivider = true,
            )
            SwitchRow(
                title = "Daily reminder",
                subtitle = "An evening nudge to log the day's spending",
                icon = SakuIcons.Schedule,
                checked = preferences.dailyReminder,
                onCheckedChange = { preferences.dailyReminder = it },
                showDivider = true,
            )
            SwitchRow(
                title = "Weekly check",
                subtitle = "Sunday recap of the week's spend",
                icon = SakuIcons.Mail,
                checked = preferences.weeklyCheck,
                onCheckedChange = { preferences.weeklyCheck = it },
                showDivider = true,
            )
        }
    }
}

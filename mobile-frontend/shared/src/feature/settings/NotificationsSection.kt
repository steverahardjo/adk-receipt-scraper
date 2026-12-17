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
import sjrah.saku.localization.SakuStrings

@Composable
internal fun NotificationsSection(preferences: SakuPreferences) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val copy = SakuStrings.current.settings

    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            SakuSectionHeader(title = copy.notifications)
            SakuText(
                text = copy.notificationsBlurb,
                style = SakuTheme.type.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }

        SakuListCard {
            SwitchRow(
                title = copy.billDates,
                subtitle = copy.billDatesSubtitle,
                icon = SakuIcons.CalendarMonth,
                checked = preferences.billDateAlerts,
                onCheckedChange = { preferences.billDateAlerts = it },
            )
            SwitchRow(
                title = copy.budgetLimit,
                subtitle = copy.budgetLimitSubtitle,
                icon = SakuIcons.Warning,
                checked = preferences.budgetAlerts,
                onCheckedChange = { preferences.budgetAlerts = it },
                showDivider = true,
            )
            SwitchRow(
                title = copy.dailyReminder,
                subtitle = copy.dailyReminderSubtitle,
                icon = SakuIcons.Schedule,
                checked = preferences.dailyReminder,
                onCheckedChange = { preferences.dailyReminder = it },
                showDivider = true,
            )
            SwitchRow(
                title = copy.weeklyCheck,
                subtitle = copy.weeklyCheckSubtitle,
                icon = SakuIcons.Mail,
                checked = preferences.weeklyCheck,
                onCheckedChange = { preferences.weeklyCheck = it },
                showDivider = true,
            )
        }
    }
}

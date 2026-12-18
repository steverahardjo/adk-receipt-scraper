package sjrah.saku.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.icon
import sjrah.saku.designsystem.components.SakuChromeScaffold
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuFloatingHeader
import sjrah.saku.designsystem.components.SakuNotificationsAction
import sjrah.saku.designsystem.components.rememberSakuChromeState
import sjrah.saku.domain.SakuPreferences
import sjrah.saku.domain.SakuUser
import sjrah.saku.domain.SampleUser
import sjrah.saku.localization.SakuStrings
import sjrah.saku.domain.BudgetPeriod
import sjrah.saku.domain.BudgetSnapshot
import sjrah.saku.domain.sampleBudget

/**
 * Profile & settings (design: `design/screens/settings_profile`).
 *
 * One scrolling page under four section headers, so a switch sits next to the switches it belongs
 * with instead of in one undifferentiated list:
 *
 *  - **Account & security** — who is signed in, the app PIN, biometrics, sign-out.
 *  - **Automation** — the statement parser, Saku AI, and the automatic pricing it reads from.
 *  - **Preferences** — appearance, language, foreign exchange, obfuscated amounts, budgeting.
 *  - **Notifications** — the four things Saku is allowed to interrupt you about.
 *
 * Everything here writes into the shell-owned [SakuPreferences] (and the ambient appearance state
 * for the theme), so flipping a switch or connecting a key takes effect immediately and survives
 * navigating away and back. The page is a pushed route with no tab bar, so it owns its chrome state
 * like Budgets does.
 */
@Composable
fun SettingsScreen(
    preferences: SakuPreferences,
    onBack: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenRates: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenDaemonApps: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    user: SakuUser = SampleUser,
    budget: BudgetSnapshot = sampleBudget(BudgetPeriod.December),
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val chrome = rememberSakuChromeState()
    val scrollState = rememberScrollState()
    SakuChromeScrollDriver(scrollState, chrome)

    SakuChromeScaffold(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface),
        header = {
            SakuFloatingHeader(
                title = SakuStrings.current.settings.title,
                subtitle = SakuStrings.current.settings.subtitle,
                onBack = onBack,
                modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = spacing.sm),
                chrome = chrome,
                actions = { SakuNotificationsAction() },
            )
        },
    ) { topInset ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.pageMargin)
                .padding(top = topInset + spacing.lg, bottom = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.section),
        ) {
            ProfileCard(user)

            AccountSecuritySection(preferences)

            AppearanceSection(preferences, onOpenLanguage)

            NotificationsSection(preferences)

            AutomationSection(preferences, onOpenInbox, onOpenAi, onOpenRates, onOpenDaemonApps)

            MoneySection(preferences, onOpenBudgets, onOpenRates, budget)

            AboutSection()

            SakuButton(
                text = SakuStrings.current.settings.signOut,
                onClick = {
                    preferences.pin.forget()
                    onSignOut()
                },
                variant = SakuButtonVariant.Tonal,
                icon = SakuIcons.Logout,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

package sjrah.saku.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.ImageVector
import sjrah.saku.designsystem.*
import sjrah.saku.domain.*

/** The four primary destinations of the bottom navigation bar. */
@Immutable
enum class SakuTab(val label: String, val icon: ImageVector) {
    Home("Home", SakuIcons.Home),
    Funds("Funds", SakuIcons.Wallet),
    Expenses("Expenses", SakuIcons.ReceiptLong),
    AiPlanner("AI Plan", SakuBrandIcons.Gemini),
}

/** Everything the app can show. Tabs are siblings on one back-stack level. */
sealed interface SakuRoute {
    /** Animated starter page: the Saku mark rolls in and hands over to [Onboarding]. */
    data object Splash : SakuRoute

    /** Register/login gate shown after [Splash]; registration enters onboarding, login lands on [WelcomeBack]. */
    data object Auth : SakuRoute

    /** Returning-user landing for somebody who is already signed in. */
    data object WelcomeBack : SakuRoute

    /** First-run wizard: identity, language, currency, cap, first account, first goal and bill. */
    data object Onboarding : SakuRoute

    /** One of the four tabbed workspaces. */
    data class Tab(val tab: SakuTab) : SakuRoute

    /** OCR / manual record entry, opened over the current tab. */
    data object AddRecord : SakuRoute

    /**
     * A new bill or a booking, opened over the tab stack.
     *
     * The kind travels with the route because it is the one question the chooser already answered:
     * a bill and a booking are the same form, but the button that saves, the fields that matter and
     * the stored kind all follow from it. The third kind — a subscription — is never chosen here; it
     * is what a bill becomes once it repeats.
     */
    data class AddCommitment(val kind: CommitmentKind) : SakuRoute

    /**
     * A new holding, typed or read off a tag, opened over the tab stack.
     *
     * The lane travels with the route because it is what the form is *for*: a liquid form offers
     * debit, credit and e-wallet, an illiquid one offers property, vehicles, metal and funds, and the
     * saved row has to land in the lane somebody started from.
     */
    data class AddAsset(val liquidity: Liquidity) : SakuRoute

    /**
     * A new savings goal, opened over the tab stack.
     *
     * No parameters: a goal is not filed into a lane the way a holding is. It always lands in the
     * illiquid lane's goal list, and the form asks its own questions (target, month, interval).
     */
    data object AddGoal : SakuRoute

    /** Budgets & spending analytics. */
    data object Budgets : SakuRoute

    /** The mobile daemon's consent list: which apps may hand Saku their notifications. */
    data object DaemonApps : SakuRoute

    /** Profile & settings, opened from the avatar in the home header. */
    data object Settings : SakuRoute

    /** Saku inbox setup: the forwarding address and its filing rules. */
    data object SettingsInbox : SakuRoute

    /** Saku AI provider and API key settings. */
    data object SettingsAi : SakuRoute

    /** Foreign exchange and automatic pricing settings. */
    data object SettingsRates : SakuRoute

    /** The app language picker. */
    data object SettingsLanguage : SakuRoute
}

/**
 * A deliberately small back-stack holder: a list of [SakuRoute]s plus tab switching.
 *
 * Screens don't get a `NavController` yet — the app is a single-activity shell with a handful of
 * destinations, so a plain state holder keeps it dependency-free and hot-reload friendly. Swapping in
 * `navigation-compose` later only touches this file and [SakuRoute].
 */
@Stable
class SakuNavigator(start: SakuRoute = SakuRoute.Splash) {
    private val backStack = mutableStateListOf(start)

    val current: SakuRoute get() = backStack.last()

    val canGoBack: Boolean get() = backStack.size > 1

    /** Pushes [route]; re-selecting the current destination is a no-op. */
    fun navigateTo(route: SakuRoute) {
        if (route != current) backStack.add(route)
    }

    /** Switches tabs without growing the back stack. */
    fun selectTab(tab: SakuTab) {
        val route = SakuRoute.Tab(tab)
        if (route == current) return
        if (current is SakuRoute.Tab) {
            backStack[backStack.lastIndex] = route
        } else {
            backStack.add(route)
        }
    }

    /** Returns false when there is nowhere left to go (platform back should then exit). */
    fun back(): Boolean {
        if (!canGoBack) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }

    /** Drops the whole stack, e.g. after finishing onboarding. */
    fun resetTo(route: SakuRoute) {
        backStack.clear()
        backStack.add(route)
    }
}

@Composable
fun rememberSakuNavigator(start: SakuRoute = SakuRoute.Splash): SakuNavigator =
    remember { SakuNavigator(start) }

package sjrah.saku.domain

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

/**
 * Where the automatic FX rates come from, and how often they land.
 *
 * Saku converts foreign-currency spending into the base currency; those rates can be fetched on a
 * schedule or pinned by hand. The source is a preference because a bank-grade rate and a free
 * reference rate differ enough to move a budget.
 */
enum class FxRateSource(val label: String, val cadence: String) {
    Ecb("European Central Bank", "Daily · 16:00 CET"),
    OpenExchangeRates("Open Exchange Rates", "Hourly"),
}

/**
 * The preferences the settings screen owns, in the four groups the page presents them under.
 *
 * In memory for now: the app has no persistence layer yet, so these hold for the session and are the
 * seam where a real store plugs in. Appearance is deliberately *not* here — it already lives in
 * `SakuAppearanceState`, and having two owners would let the header toggle and the settings control
 * disagree.
 */
@Stable
class SakuPreferences(
    inbox: SakuInbox = newInbox(),
    // Account & security
    biometricUnlock: Boolean = false,
    // Automation
    autoFileStatements: Boolean = true,
    autoFetchRates: Boolean = true,
    autoRefreshAssets: Boolean = true,
    rateSource: FxRateSource = FxRateSource.Ecb,
    notificationDaemon: Boolean = false,
    notificationAccessGranted: Boolean = false,
    watchedApps: Set<String> = defaultWatchedAppIds,
    // Preferences
    language: SakuLanguage = SakuLanguage.English,
    currency: SakuCurrency = SakuCurrency.Usd,
    obfuscateNumbers: Boolean = false,
    rolloverUnusedCap: Boolean = false,
    // Notifications
    billDateAlerts: Boolean = false,
    budgetAlerts: Boolean = true,
    dailyReminder: Boolean = false,
    weeklyCheck: Boolean = true,
) {
    /** The user's own provider key, if they have added one. */
    val ai = AiKeyState()

    /** The lock code; empty until the user turns the PIN on. */
    val pin = AppPin()

    // Account & security

    var biometricUnlock by mutableStateOf(biometricUnlock)

    // Automation

    var inbox by mutableStateOf(inbox)
        private set

    /** Whether documents forwarded to the inbox are filed into pockets without asking. */
    var autoFileStatements by mutableStateOf(autoFileStatements)

    var autoFetchRates by mutableStateOf(autoFetchRates)
    var autoRefreshAssets by mutableStateOf(autoRefreshAssets)
    var rateSource by mutableStateOf(rateSource)

    /**
     * Whether the mobile daemon reads the payment notifications the listed apps post.
     *
     * Off until asked for: it is the one automation that looks at another app's screens.
     */
    var notificationDaemon by mutableStateOf(notificationDaemon)

    /**
     * Whether Android has been told to hand Saku the notifications. The daemon reads nothing without
     * it, so the card offers it as the first step rather than a footnote.
     */
    var notificationAccessGranted by mutableStateOf(notificationAccessGranted)

    /** The ids of the apps the daemon may read; see [sampleWatchedApps]. */
    var watchedApps by mutableStateOf(watchedApps)
        private set

    /**
     * Turns one app on or off in the watch list. Switching the last app off leaves the list empty
     * rather than resetting it: the user emptied it on purpose.
     */
    fun setWatchedApp(id: String, watched: Boolean) {
        watchedApps = if (watched) watchedApps + id else watchedApps - id
    }

    // Preferences

    var language by mutableStateOf(language)

    /** The currency every amount is shown and typed in; amounts stay stored in its hundredths. */
    var currency by mutableStateOf(currency)

    /** Masks balances behind dots until the figure is tapped — for over-the-shoulder moments. */
    var obfuscateNumbers by mutableStateOf(obfuscateNumbers)

    /** Whether a month that ends under its cap should roll the remainder into the next one. */
    var rolloverUnusedCap by mutableStateOf(rolloverUnusedCap)

    // Notifications

    var billDateAlerts by mutableStateOf(billDateAlerts)
    var budgetAlerts by mutableStateOf(budgetAlerts)
    var dailyReminder by mutableStateOf(dailyReminder)
    var weeklyCheck by mutableStateOf(weeklyCheck)

    /**
     * Replaces the forwarding address. The previous one is dropped rather than kept as an alias: a
     * leaked address is the usual reason to regenerate, so it has to stop routing.
     */
    fun regenerateInbox(random: Random = Random.Default) {
        inbox = newInbox(random)
    }
}

/** The signed-in identity: what the avatar's monogram and the settings card are built from. */
data class SakuUser(
    val name: String = "Sara Rahmawati",
    val email: String = "sara.rahmawati@gmail.com",
    val plan: String = "Personal",
    val memberSince: String = "Mar 2024",
) {
    /** Up to two initials: first and last word, so "Sara Rahmawati" reads `SR`. */
    val initials: String
        get() {
            val words = name.trim().split(' ').filter { it.isNotBlank() }
            return when {
                words.isEmpty() -> "?"
                words.size == 1 -> words.first().take(2).uppercase()
                else -> "${words.first().first()}${words.last().first()}".uppercase()
            }
        }
}

/** The single identity the profile and settings screens show until accounts are real. */
val SampleUser = SakuUser()

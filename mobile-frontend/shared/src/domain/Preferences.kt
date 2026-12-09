package sjrah.saku.domain

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

/**
 * The preferences the settings screen owns.
 *
 * In memory for now: the app has no persistence layer yet, so these hold for the session and are the
 * seam where a real store plugs in. Appearance is deliberately *not* here — it already lives in
 * `SakuAppearanceState`, and having two owners would let the header toggle and the settings control
 * disagree.
 */
@Stable
class SakuPreferences(
    inbox: SakuInbox = newInbox(),
    language: SakuLanguage = SakuLanguage.English,
    capAlerts: Boolean = true,
    weeklyDigest: Boolean = true,
    billReminders: Boolean = false,
    hideBalances: Boolean = false,
    biometricUnlock: Boolean = false,
) {
    /** The user's own provider key, if they have added one. */
    val ai = AiKeyState()

    var language by mutableStateOf(language)

    var inbox by mutableStateOf(inbox)
        private set

    var capAlerts by mutableStateOf(capAlerts)
    var weeklyDigest by mutableStateOf(weeklyDigest)
    var billReminders by mutableStateOf(billReminders)
    var hideBalances by mutableStateOf(hideBalances)
    var biometricUnlock by mutableStateOf(biometricUnlock)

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

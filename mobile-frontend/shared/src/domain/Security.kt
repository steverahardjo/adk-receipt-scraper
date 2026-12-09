package sjrah.saku.domain

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Digits in the app PIN: four is as long as a one-thumb code can get without a keypad crutch. */
const val AppPinLength = 4

/**
 * The lock screen's code, when the user turns one on.
 *
 * Held in memory like the rest of the preferences — a real build stores a salted hash in the
 * platform keystore and this class becomes its client. Nothing here ever renders the code back out:
 * [digits] is private to the state, the UI only asks [matches] and draws dots.
 *
 * Turning the lock *off* also needs the code ([disable]), so a borrowed phone can't be unlocked by
 * flipping the switch.
 */
@Stable
class AppPin {
    var digits by mutableStateOf<String?>(null)
        private set

    /** Whether a code is set, i.e. the app should ask for it on open. */
    val isEnabled: Boolean get() = digits != null

    /** @return true when [raw] was digit-only and the right length, and became the code. */
    fun enable(raw: String): Boolean {
        val candidate = raw.trim()
        if (!isWellFormed(candidate)) return false
        digits = candidate
        return true
    }

    /** @return whether [raw] is the code; false while no code is set. */
    fun matches(raw: String): Boolean {
        val code = digits ?: return false
        return code == raw.trim()
    }

    /** @return true when [raw] matched and the code was removed. */
    fun disable(raw: String): Boolean {
        if (!matches(raw)) return false
        digits = null
        return true
    }

    /** Drops the code without asking — only for sign-out, which already destroyed the session. */
    fun forget() {
        digits = null
    }

    /** Whether [raw] could be a code at all; shared with the entry field so it can filter input. */
    fun isWellFormed(raw: String): Boolean =
        raw.length == AppPinLength && raw.all { it in '0'..'9' }
}

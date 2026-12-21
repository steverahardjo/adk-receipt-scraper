package sjrah.saku.feature.auth

import sjrah.saku.domain.*

/** The two halves of the auth screen: signing back in, or making a new account. */
enum class AuthMode { Login, Register }

/**
 * The stub login/register form.
 *
 * There is no account store or provider yet, so this validates the shape of the entry and builds a
 * [SakuUser] from it. Login treats the email as an existing identity; registration keeps the name the
 * user typed and hands it to the onboarding wizard.
 */
data class AuthDraft(
    val mode: AuthMode = AuthMode.Login,
    val name: String = "",
    val email: String = "",
    val password: String = "",
) {
    val isEmailValid: Boolean get() = EmailPattern.matches(email.trim())

    val isPasswordValid: Boolean get() = password.length >= MinPasswordLength

    val canSubmit: Boolean get() = when (mode) {
        AuthMode.Login -> isEmailValid && isPasswordValid
        AuthMode.Register -> name.isNotBlank() && isEmailValid && isPasswordValid
    }

    /** The name a login derives from the email; registration keeps the typed name. */
    fun resolvedName(): String = when (mode) {
        AuthMode.Register -> name.trim()
        AuthMode.Login -> nameFromEmail(email)
    }

    /**
     * The profile this form signs in as, or null while the entry is not valid.
     *
     * `memberSince` stays on the fixture month so previews and tests do not drift with the clock.
     */
    fun toUser(): SakuUser? {
        if (!canSubmit) return null
        return SakuUser(
            name = resolvedName(),
            email = email.trim(),
            plan = "Personal",
            memberSince = sampleMonth.shortLabel,
        )
    }

    companion object {
        const val MinPasswordLength: Int = 6

        private val EmailPattern = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    }
}

/** `sara.rahmawati@gmail.com` → `Sara Rahmawati`; empty or somehow missing, `Saku User`. */
fun nameFromEmail(email: String): String = email
    .substringBefore('@')
    .split('.', '_', '-', '+')
    .map { part -> part.filter(Char::isLetterOrDigit) }
    .filter { it.isNotEmpty() }
    .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
    .ifBlank { "Saku User" }

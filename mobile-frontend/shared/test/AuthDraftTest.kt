package sjrah.saku.feature.auth

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import sjrah.saku.domain.sampleMonth

class AuthDraftTest {

    @Test
    fun `login needs a valid email and a six character password`() {
        assertFalse(AuthDraft(email = "", password = "secret").canSubmit)
        assertFalse(AuthDraft(email = "sara", password = "secret").canSubmit)
        assertFalse(AuthDraft(email = "sara@gmail.com", password = "short").canSubmit)
        assertTrue(AuthDraft(email = "sara@gmail.com", password = "secret").canSubmit)
    }

    @Test
    fun `registration also needs a non blank name`() {
        val base = AuthDraft(mode = AuthMode.Register, email = "sara@gmail.com", password = "secret")
        assertFalse(base.canSubmit)
        assertFalse(base.copy(name = "   ").canSubmit)
        assertTrue(base.copy(name = "Sara Rahmawati").canSubmit)
    }

    @Test
    fun `login derives the display name from the email and keeps its identity`() {
        val user = AuthDraft(email = " sara.rahmawati@example.com ", password = "secret").toUser()!!
        assertEquals("Sara Rahmawati", user.name)
        assertEquals("sara.rahmawati@example.com", user.email)
        assertEquals("Personal", user.plan)
        assertEquals(sampleMonth.shortLabel, user.memberSince)
    }

    @Test
    fun `registration keeps the typed display name`() {
        val user = AuthDraft(
            mode = AuthMode.Register,
            name = "  Alex Chen ",
            email = "alex@example.com",
            password = "secret",
        ).toUser()!!
        assertEquals("Alex Chen", user.name)
        assertEquals("alex@example.com", user.email)
    }

    @Test
    fun `an invalid form builds no profile`() {
        assertNull(AuthDraft(email = "sara@gmail.com", password = "123").toUser())
    }

    @Test
    fun `email local parts turn into words without punctuation`() {
        assertEquals("Sara Rahmawati", nameFromEmail("sara.rahmawati@gmail.com"))
        assertEquals("Alex Chen", nameFromEmail("alex_chen@example.com"))
        assertEquals("Saku User", nameFromEmail("...@example.com"))
    }

    @Test
    fun `onboarding prefers an explicit email over the provider stub`() {
        val draft = sjrah.saku.feature.onboarding.OnboardingDraft(
            provider = sjrah.saku.feature.onboarding.SignInProvider.Google,
            name = "Sara Rahmawati",
            email = "sara@example.com",
        )
        assertEquals("sara@example.com", draft.toUser().email)
    }
}

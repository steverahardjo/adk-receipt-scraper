package sjrah.saku.domain

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InboxTest {

    @Test
    fun `generated address uses the saku inbox domain`() {
        val address = generateInboxAddress(Random(1))
        assertTrue(address.endsWith("@in.saku.app"), address)
        assertTrue(address.startsWith("saku-"), address)
    }

    @Test
    fun `suffix is eight hex characters`() {
        val suffix = generateInboxAddress(Random(7)).removePrefix("saku-").substringBefore('@')
        assertEquals(8, suffix.length)
        assertTrue(suffix.all { it in "0123456789abcdef" }, suffix)
    }

    @Test
    fun `same seed mints the same address and different seeds do not`() {
        assertEquals(generateInboxAddress(Random(42)), generateInboxAddress(Random(42)))
        assertNotEquals(generateInboxAddress(Random(1)), generateInboxAddress(Random(2)))
    }

    @Test
    fun `a run of addresses does not repeat`() {
        val random = Random(9)
        val minted = List(500) { generateInboxAddress(random) }
        assertEquals(minted.size, minted.toSet().size)
    }

    @Test
    fun `local part drops the domain`() {
        val inbox = newInbox(Random(3))
        assertEquals(inbox.address.substringBefore('@'), inbox.localPart)
        assertTrue(inbox.localPart.startsWith("saku-"))
    }

    @Test
    fun `regenerating replaces the address and resets stored count`() {
        val preferences = SakuPreferences(inbox = SakuInbox("saku-aaaaaaaa@in.saku.app", storedCount = 4))
        preferences.regenerateInbox(Random(5))

        assertNotEquals("saku-aaaaaaaa@in.saku.app", preferences.inbox.address)
        assertEquals(0, preferences.inbox.storedCount)
    }
}

class SakuUserTest {

    @Test
    fun `initials come from the first and last name`() {
        assertEquals("SR", SakuUser(name = "Sara Rahmawati").initials)
    }

    @Test
    fun `a single name yields two letters and an empty name a placeholder`() {
        assertEquals("SA", SakuUser(name = "Saku").initials)
        assertEquals("?", SakuUser(name = "   ").initials)
    }
}

class AiKeyStateTest {

    @Test
    fun `a short string is not accepted as a key`() {
        val state = AiKeyState()
        assertFalse(state.submitKey("sk-123"))
        assertEquals(AiKeyStatus.NotConnected, state.status)
        assertNull(state.apiKey)
    }

    @Test
    fun `whitespace around a key is trimmed and the key is stored`() {
        val state = AiKeyState()
        assertTrue(state.submitKey("  sk-abcdefgh1234  "))
        assertEquals(AiKeyStatus.Connected, state.status)
        assertEquals("sk-abcdefgh1234", state.apiKey)
    }

    @Test
    fun `switching provider drops the previous key`() {
        val state = AiKeyState().apply { submitKey("sk-abcdefgh1234") }
        state.selectProvider(AiProvider.Anthropic)

        assertEquals(AiProvider.Anthropic, state.provider)
        assertEquals(AiKeyStatus.NotConnected, state.status)
        assertNull(state.apiKey)
    }

    @Test
    fun `re-selecting the same provider keeps the key`() {
        val state = AiKeyState().apply { submitKey("sk-abcdefgh1234") }
        state.selectProvider(AiProvider.OpenAi)
        assertEquals(AiKeyStatus.Connected, state.status)
    }

    @Test
    fun `forget clears the key`() {
        val state = AiKeyState().apply { submitKey("sk-abcdefgh1234") }
        state.forget()
        assertNull(state.apiKey)
        assertEquals(AiKeyStatus.NotConnected, state.status)
    }

    @Test
    fun `every provider advertises a model and a key shape`() {
        AiProvider.entries.forEach { provider ->
            assertTrue(provider.model.isNotBlank(), provider.name)
            assertTrue(provider.keyPlaceholder.isNotBlank(), provider.name)
        }
    }
}

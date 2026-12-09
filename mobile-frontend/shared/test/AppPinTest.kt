package sjrah.saku.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppPinTest {

    @Test
    fun `the lock starts off`() {
        val pin = AppPin()
        assertFalse(pin.isEnabled)
        assertNull(pin.digits)
    }

    @Test
    fun `a four digit code enables the lock`() {
        val pin = AppPin()
        assertTrue(pin.enable(" 4821 "))
        assertTrue(pin.isEnabled)
        assertEquals("4821", pin.digits)
    }

    @Test
    fun `codes of the wrong length or shape are rejected`() {
        val pin = AppPin()
        assertFalse(pin.enable("482"))
        assertFalse(pin.enable("48211"))
        assertFalse(pin.enable("48a1"))
        assertFalse(pin.isEnabled)
    }

    @Test
    fun `only the stored code matches`() {
        val pin = AppPin()
        pin.enable("4821")
        assertTrue(pin.matches("4821"))
        assertTrue(pin.matches(" 4821 "))
        assertFalse(pin.matches("4822"))
        assertFalse(pin.matches(""))
    }

    @Test
    fun `nothing matches while the lock is off`() {
        assertFalse(AppPin().matches(""))
    }

    @Test
    fun `turning the lock off needs the code`() {
        val pin = AppPin()
        pin.enable("4821")

        assertFalse(pin.disable("1111"))
        assertTrue(pin.isEnabled)

        assertTrue(pin.disable("4821"))
        assertFalse(pin.isEnabled)
    }

    @Test
    fun `forget drops the code without asking`() {
        val pin = AppPin()
        pin.enable("4821")
        pin.forget()
        assertFalse(pin.isEnabled)
    }

    @Test
    fun `preferences own a lock that survives other edits`() {
        val preferences = SakuPreferences()
        preferences.pin.enable("4821")
        preferences.obfuscateNumbers = true
        assertTrue(preferences.pin.matches("4821"))
    }
}

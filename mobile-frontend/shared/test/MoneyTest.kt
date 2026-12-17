package sjrah.saku.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MoneyTest {

    @Test
    fun `typing a figure survives the furniture of a figure`() {
        assertEquals(124_050, parseUsdToCents("$1,240.50"))
        assertEquals(124_050, parseUsdToCents("1240.50"))
        assertEquals(124_000, parseUsdToCents("1,240"))
        assertEquals(124_050, parseUsdToCents("1240.5"))
        assertEquals(50, parseUsdToCents(".50"))
    }

    @Test
    fun `nothing typed is not zero typed`() {
        // The difference is the whole point: 0 is a balance somebody claims, null is one nobody knows.
        assertNull(parseUsdToCents(""))
        assertNull(parseUsdToCents("   "))
        assertNull(parseUsdToCents("."))
        assertNull(parseUsdToCents("abc"))
    }

    @Test
    fun `extra decimals are truncated, not rounded`() {
        assertEquals(1_299, parseUsdToCents("12.999"))
    }

    @Test
    fun `a figure too large for cents is refused`() {
        assertNull(parseUsdToCents("9999999999"))
    }

    @Test
    fun `plain and field figures share one decimal writer`() {
        assertEquals("84.20", decimalCents(8_420))
        assertEquals("-84.20", decimalCents(-8_420))
        assertEquals("4700", amountInputText(470_000))
        assertEquals("4700.5", amountInputText(470_050))
        assertEquals("512", formatOneDecimal(512.0f))
        assertEquals("1.2", formatOneDecimal(1.2f))
    }
}

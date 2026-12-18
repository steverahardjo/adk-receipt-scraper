package sjrah.saku.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MoneyTest {

    @Test
    fun `typing a figure survives the furniture of a figure`() {
        assertEquals(124_050, parseMoneyToCents("$1,240.50", SakuCurrency.Usd))
        assertEquals(124_050, parseMoneyToCents("1240.50", SakuCurrency.Usd))
        assertEquals(124_000, parseMoneyToCents("1,240", SakuCurrency.Usd))
        assertEquals(124_050, parseMoneyToCents("1240.5", SakuCurrency.Usd))
        assertEquals(50, parseMoneyToCents(".50", SakuCurrency.Usd))
    }

    @Test
    fun `nothing typed is not zero typed`() {
        // The difference is the whole point: 0 is a balance somebody claims, null is one nobody knows.
        assertNull(parseMoneyToCents("", SakuCurrency.Usd))
        assertNull(parseMoneyToCents("   ", SakuCurrency.Usd))
        assertNull(parseMoneyToCents(".", SakuCurrency.Usd))
        assertNull(parseMoneyToCents("abc", SakuCurrency.Usd))
    }

    @Test
    fun `extra decimals are truncated, not rounded`() {
        assertEquals(1_299, parseMoneyToCents("12.999", SakuCurrency.Usd))
    }

    @Test
    fun `a figure too large for cents is refused`() {
        assertNull(parseMoneyToCents("9999999999", SakuCurrency.Usd))
    }

    @Test
    fun `plain and field figures share one decimal writer`() {
        assertEquals("84.20", decimalCents(8_420))
        assertEquals("-84.20", decimalCents(-8_420))
        assertEquals("4700", amountInputText(470_000))
        assertEquals("4700.5", amountInputText(470_050))
        assertEquals("4700", amountInputText(470_000, SakuCurrency.Idr))
        assertEquals("470050", amountInputText(47_005_000, SakuCurrency.Idr))
        assertEquals("512", formatOneDecimal(512.0f))
        assertEquals("1.2", formatOneDecimal(1.2f))
    }

    @Test
    fun `plain decimal figures follow the currency's decimals`() {
        assertEquals("-84.20", decimalMoney(-8_420, SakuCurrency.Usd))
        assertEquals("-84", decimalMoney(-8_420, SakuCurrency.Idr))
        assertEquals("1250", decimalMoney(125_000, SakuCurrency.Idr))
        assertEquals("1250", decimalMoney(124_950, SakuCurrency.Idr))
    }

    @Test
    fun `each currency formats with its own symbol, grouping and decimals`() {
        assertEquals("$1,250.00", formatMoney(125_000, SakuCurrency.Usd))
        assertEquals("Rp 1,250", formatMoney(125_000, SakuCurrency.Idr))
        assertEquals("€1,250.00", formatMoney(125_000, SakuCurrency.Eur))
        assertEquals("-$8.05", formatMoney(-805, SakuCurrency.Usd))
        assertEquals("-Rp 8", formatMoney(-805, SakuCurrency.Idr))
    }

    @Test
    fun `zero-decimal currency rounds to the nearest whole unit for display`() {
        assertEquals("Rp 1,250", formatMoney(124_950, SakuCurrency.Idr))
        assertEquals("Rp 1,251", formatMoney(125_050, SakuCurrency.Idr))
    }

    @Test
    fun `compact drops only a zero fraction`() {
        assertEquals("$412", formatMoney(41_200, SakuCurrency.Usd, compact = true))
        assertEquals("$412.50", formatMoney(41_250, SakuCurrency.Usd, compact = true))
        assertEquals("Rp 412", formatMoney(41_200, SakuCurrency.Idr, compact = true))
    }

    @Test
    fun `a zero-decimal currency ignores any typed fraction`() {
        assertEquals(125_000, parseMoneyToCents("1,250", SakuCurrency.Idr))
        assertEquals(125_000, parseMoneyToCents("1250.75", SakuCurrency.Idr))
        assertNull(parseMoneyToCents("", SakuCurrency.Idr))
        assertEquals(124_050, parseMoneyToCents("1,240.50", SakuCurrency.Eur))
    }

    @Test
    fun `sanitizing follows the currency's decimals`() {
        assertEquals("1250", sanitizeMoneyInput("1250.75", SakuCurrency.Idr))
        assertEquals("1250", sanitizeMoneyInput("Rp 1250.75", SakuCurrency.Idr))
        assertEquals("12", sanitizeMoneyInput("12.50.50", SakuCurrency.Idr))
        assertEquals("1234.56", sanitizeMoneyInput("1,234.567", SakuCurrency.Eur))
        assertEquals("12.50", sanitizeMoneyInput("12.50.50", SakuCurrency.Usd))
    }
}

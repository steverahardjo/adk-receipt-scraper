package sjrah.saku.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HoldingTagTest {

    @Test
    fun `a saku query names the holding`() {
        val tag = HoldingTag.parse(
            "saku:holding?name=Bank+Mandiri&kind=debit&institution=Everyday+debit&mask=5502",
        )
        assertEquals("Bank Mandiri", tag?.name)
        assertEquals(AssetKind.Debit, tag?.kind)
        assertEquals("Everyday debit", tag?.institution)
        assertEquals("\u2022\u2022\u2022\u20225502", tag?.mask)
    }

    @Test
    fun `percent escapes and plus signs both decode`() {
        val tag = HoldingTag.parse("name=S%26P%20500%20Core&kind=index")
        assertEquals("S&P 500 Core", tag?.name)
        assertEquals(AssetKind.Fund, tag?.kind)
    }

    @Test
    fun `keys work without a scheme, one per line`() {
        val tag = HoldingTag.parse("name: Antam gold\nkind: metal\ninstitution: 12 g · certified")
        assertEquals("Antam gold", tag?.name)
        assertEquals(AssetKind.Metal, tag?.kind)
        // The separator is the first one only: a value may carry a colon of its own.
        assertEquals("12 g · certified", tag?.institution)
    }

    @Test
    fun `kind matches by label as well as by name`() {
        assertEquals(AssetKind.Metal, HoldingTag.parse("name=Gold bar&kind=gold")?.kind)
        assertEquals(AssetKind.EWallet, HoldingTag.parse("name=GoPay&kind=e-wallet")?.kind)
        assertEquals(AssetKind.Credit, HoldingTag.parse("name=Visa&kind=CREDIT")?.kind)
    }

    @Test
    fun `a bare label is a holding name`() {
        assertEquals(HoldingTag(name = "Bank Jago"), HoldingTag.parse("  Bank Jago \n"))
    }

    @Test
    fun `a url is not a holding name`() {
        assertNull(HoldingTag.parse("https://saku.app/promo?ref=42"))
        assertNull(HoldingTag.parse("https://example.com"))
    }

    @Test
    fun `a payload with no name is not about a holding`() {
        // Nothing structured and nothing readable: a blank card, a membership sticker.
        assertNull(HoldingTag.parse(""))
        assertNull(HoldingTag.parse("   "))
        assertNull(HoldingTag.parse("saku:holding?kind=debit"))
        assertNull(HoldingTag.parse("kind=debit"))
    }

    @Test
    fun `a mask is digits only, last four`() {
        assertEquals("\u2022\u2022\u2022\u20224821", formatMask("4821"))
        assertEquals("\u2022\u2022\u2022\u20224821", formatMask("**** 4821"))
        assertEquals("\u2022\u2022\u2022\u20223019", formatMask("12343019"))
        assertEquals("", formatMask("no digits"))
        assertEquals("\u2022\u2022\u2022\u20225502", HoldingTag.parse("name=X&mask=5502")?.mask)
    }
}

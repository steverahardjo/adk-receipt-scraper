package sjrah.saku.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProofTest {

    @Test
    fun `the fixture ledger carries one photo and one invoice`() {
        val proofs = sampleLedger.transactions.flatMap { it.proofs }
        assertEquals(2, proofs.size)
        assertEquals(listOf(ProofKind.Image, ProofKind.Pdf), proofs.map { it.kind }.sortedBy { it.ordinal })
        assertTrue(proofs.all { it.name.isNotBlank() && it.sizeLabel.isNotBlank() })
    }

    @Test
    fun `a row with proofs is the row the detail sheet opens on`() {
        val coffee = sampleLedger.transactions.first { it.id == "t30" }
        assertEquals("Blue Bottle Coffee", coffee.merchant)
        assertEquals(listOf(sampleReceiptProof), coffee.proofs)
    }

    @Test
    fun `rows without evidence carry no proofs`() {
        val plain = sampleLedger.transactions.first { it.id == "t31" }
        assertTrue(plain.proofs.isEmpty())
    }

    @Test
    fun `an image proof has no page counter and a pdf does`() {
        assertNull(sampleReceiptProof.pageLabel)
        assertEquals("Page 1 of 1", sampleInvoiceProof.pageLabel)
        assertEquals("Photo · 1.2 MB", sampleReceiptProof.caption)
        assertEquals("PDF · 480 KB", sampleInvoiceProof.caption)
    }

    @Test
    fun `a multi-page pdf says how many pages it has`() {
        val twoPages = sampleInvoiceProof.copy(pages = 2)
        assertEquals("PDF · 2 pages · 480 KB", twoPages.caption)
        assertEquals("Page 1 of 2", twoPages.pageLabel)
    }

    @Test
    fun `rows are in the base currency unless they say otherwise`() {
        assertEquals("USD", sampleLedger.transactions.first().currency)
        assertEquals("USD", sampleLedger.transactions.first { it.id == "t01" }.currency)
    }

    @Test
    fun `the csv prints the export currency and its decimals`() {
        val rows = listOf(
            Transaction(
                id = "x1",
                date = CalendarDay(2026, 12, 7),
                time = "18:40",
                merchant = "Warung Padang",
                pocket = "Dining",
                kind = TransactionKind.Expense,
                amountCents = -8_420,
            ),
        )
        val cells = transactionsToCsv(rows, SakuCurrency.Idr).lines()[1].split(",")
        assertEquals("IDR", cells[6])
        assertEquals("-84", cells[5])
    }

    @Test
    fun `a full date is what the detail sheet prints`() {
        assertEquals("Sun 13 Dec 2026", CalendarDay(2026, 12, 13).longLabel)
    }
}

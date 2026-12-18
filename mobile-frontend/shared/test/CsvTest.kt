package sjrah.saku.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CsvTest {

    private val rows = listOf(
        Transaction(
            id = "a",
            date = CalendarDay(2026, 12, 7),
            time = "18:40",
            merchant = "Whole Foods Market",
            pocket = "Groceries",
            kind = TransactionKind.Expense,
            amountCents = -8_420,
        ),
        Transaction(
            id = "b",
            date = CalendarDay(2026, 12, 6),
            time = "09:00",
            merchant = "Stripe Payroll",
            pocket = "Income",
            kind = TransactionKind.Income,
            amountCents = 540_000,
        ),
    )

    @Test
    fun `the header names every column`() {
        val header = transactionsToCsv(emptyList(), SakuCurrency.Usd).trim()
        assertEquals("date,time,merchant,pocket,type,amount,currency,note", header)
    }

    @Test
    fun `rows are written oldest first with ISO dates and signed decimals`() {
        val lines = transactionsToCsv(rows, SakuCurrency.Usd).trim().split("\r\n")
        assertEquals(3, lines.size)
        assertEquals("2026-12-06,09:00,Stripe Payroll,Income,income,5400.00,USD,", lines[1])
        assertEquals("2026-12-07,18:40,Whole Foods Market,Groceries,expense,-84.20,USD,", lines[2])
    }

    @Test
    fun `a zero-decimal currency exports whole units and its own code`() {
        val lines = transactionsToCsv(rows, SakuCurrency.Idr).trim().split("\r\n")
        assertEquals("2026-12-06,09:00,Stripe Payroll,Income,income,5400,IDR,", lines[1])
        assertEquals("2026-12-07,18:40,Whole Foods Market,Groceries,expense,-84,IDR,", lines[2])
    }

    @Test
    fun `a field with a comma, a quote or a newline is quoted and its quotes doubled`() {
        val awkward = rows.first().copy(
            merchant = "Warung, \"Bu Tini\"",
            note = "line one\nline two",
        )
        val csv = transactionsToCsv(listOf(awkward), SakuCurrency.Usd)
        assertTrue(csv.contains("\"Warung, \"\"Bu Tini\"\"\""), csv)
        assertTrue(csv.contains("\"line one\nline two\""), csv)
    }

    @Test
    fun `line endings are CRLF, including the last one`() {
        val csv = transactionsToCsv(rows, SakuCurrency.Usd)
        assertEquals(3, csv.count { it == '\n' })
        assertTrue(csv.endsWith("\r\n"), "a missing final newline makes some tools drop the last row")
        assertTrue(!csv.replace("\r\n", "").contains('\n'), "every newline must be CRLF")
    }

    @Test
    fun `an export of nothing is still a valid file`() {
        assertEquals(1, transactionsToCsv(emptyList(), SakuCurrency.Usd).trim().split("\r\n").size)
    }

    @Test
    fun `the file name carries the period it exported`() {
        assertEquals(
            "saku-expenses-2026-12-13.csv",
            csvFileName(PeriodSelection.Day(CalendarDay(2026, 12, 13))),
        )
        assertEquals(
            "saku-expenses-2026-12.csv",
            csvFileName(PeriodSelection.Month(CalendarMonth(2026, 12))),
        )
        assertEquals(
            "saku-expenses-2026-12-07_2026-12-12.csv",
            csvFileName(
                PeriodSelection.Range.of(CalendarDay(2026, 12, 7), CalendarDay(2026, 12, 12)),
            ),
        )
    }

    @Test
    fun `the fixture exports every row it is given, in order`() {
        val range = PeriodSelection.Range.of(CalendarDay(2026, 12, 7), CalendarDay(2026, 12, 12))
        val visible = sampleLedger.inPeriod(range)
        val lines = transactionsToCsv(visible, SakuCurrency.Usd).trim().split("\r\n")
        assertEquals(visible.size + 1, lines.size)
        assertTrue(lines.first().startsWith("date,time,merchant"))
    }
}

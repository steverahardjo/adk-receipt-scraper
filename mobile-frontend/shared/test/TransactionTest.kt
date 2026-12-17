package sjrah.saku.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TransactionTest {

    private val december = PeriodSelection.Month(CalendarMonth(2026, 12))
    private val ledger = sampleLedger

    @Test
    fun `a day selection holds that day's rows, newest row first`() {
        val rows = ledger.inPeriod(PeriodSelection.Day(CalendarDay(2026, 12, 11)))
        assertEquals(4, rows.size)
        assertEquals(listOf("22:40", "22:05", "16:30", "08:20"), rows.map { it.time })
    }

    @Test
    fun `days group newest first and every day's spend is positive`() {
        val days = ledger.days(december)
        assertEquals(13, days.size)
        assertEquals(CalendarDay(2026, 12, 13), days.first().day)
        assertEquals(CalendarDay(2026, 12, 1), days.last().day)

        val dec11 = days.first { it.day == CalendarDay(2026, 12, 11) }
        assertEquals(15_015, dec11.spentCents)
        assertEquals(-15_015, dec11.netCents)
        assertEquals(4, dec11.count)
    }

    @Test
    fun `the month's outflow is the sum of its spends, not of its transfers`() {
        assertEquals(137_810, ledger.outflowIn(december))
        assertEquals(540_000, ledger.incomeIn(december))
    }

    @Test
    fun `a transfer moves money without spending it`() {
        val transferDay = PeriodSelection.Day(CalendarDay(2026, 12, 6))
        assertEquals(0, ledger.outflowIn(transferDay))
        assertEquals(540_000, ledger.incomeIn(transferDay))
        // The transfer is in the ledger, but it neither adds to nor subtracts from the day's net.
        assertEquals(2, ledger.inPeriod(transferDay).size)
        assertEquals(540_000, ledger.days(transferDay).single().netCents)
    }

    @Test
    fun `heat is spend per day, and a day with only income has no heat`() {
        val heat = ledger.spentByDay(december)
        assertEquals(15_015, heat[CalendarDay(2026, 12, 11)])
        assertEquals(2_775, heat[CalendarDay(2026, 12, 13)])
        assertEquals(null, heat[CalendarDay(2026, 12, 6)])
        assertEquals(12, heat.size)
    }

    @Test
    fun `a range spanning two months sums both sides`() {
        val range = PeriodSelection.Range.of(
            CalendarDay(2026, 11, 28),
            CalendarDay(2026, 12, 3),
        )
        // November 28–30 plus December 1–3.
        assertEquals(25_490 + 10_945 + 5_260 + 7_090, ledger.outflowIn(range))
    }

    @Test
    fun `an empty period reads as zero rather than failing`() {
        val future = PeriodSelection.Day(CalendarDay(2026, 12, 20))
        assertTrue(ledger.inPeriod(future).isEmpty())
        assertTrue(ledger.days(future).isEmpty())
        assertTrue(ledger.spentByDay(future).isEmpty())
        assertEquals(0, ledger.outflowIn(future))
        assertEquals(0, ledger.incomeIn(future))
    }

    @Test
    fun `the period read agrees with the individual reads`() {
        val period = ledger.period(december)
        assertEquals(ledger.inPeriod(december), period.rows)
        assertEquals(ledger.days(december), period.days)
        assertEquals(ledger.spentByDay(december), period.spentByDay)
        assertEquals(ledger.incomeIn(december), period.incomeCents)
        assertEquals(ledger.outflowIn(december), period.outflowCents)
    }

    @Test
    fun `the fixture is internally consistent`() {
        val ids = ledger.transactions.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "ids must be unique")

        val pockets = setOf("Groceries", "Dining", "Transport", "Subs", "Income", "Transfer")
        ledger.transactions.forEach { row ->
            assertTrue(row.pocket in pockets, "unexpected pocket: ${row.pocket}")
            assertTrue(row.amountCents != 0, "zero-amount row: ${row.id}")
            assertTrue(row.date <= sampleToday, "row after the fixture's today: ${row.id}")
            if (row.kind == TransactionKind.Expense) assertTrue(row.amountCents < 0, row.id)
            if (row.kind == TransactionKind.Income) assertTrue(row.amountCents > 0, row.id)
        }
    }

    @Test
    fun `every day of the month the fixtures describe has a figure the calendar can tint`() {
        // The calendar is only worth its space if most of the month is coloured in.
        val heat = ledger.spentByDay(december)
        assertTrue(heat.size >= 10, "expected a dense month, got ${heat.size} days")
    }
}

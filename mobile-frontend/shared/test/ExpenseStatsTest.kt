package sjrah.saku.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExpenseStatsTest {

    private val december = PeriodSelection.Month(CalendarMonth(2026, 12))
    private val stats = sampleLedger.expenseStats(december)

    @Test
    fun `the period's total is spend only`() {
        assertEquals(137_810, stats.totalCents)
        // The $400 transfer and the $5,400 salary are neither spending nor averaged into it.
        assertEquals(12, stats.dayCount)
        assertEquals(137_810 / 12, stats.averagePerDayCents)
    }

    @Test
    fun `pockets rank by amount and their shares add up`() {
        assertEquals(listOf("Dining", "Groceries", "Transport", "Subs"), stats.categories.map { it.pocket })
        assertEquals(52_910, stats.categories.first().cents)
        assertEquals(6_950, stats.categories.last().cents)
        assertEquals(1f, stats.categories.sumOf { it.share.toDouble() }.toFloat(), 0.001f)
    }

    @Test
    fun `merchants rank by amount, then frequency, then name`() {
        assertEquals(
            listOf("Superindo", "Sushi Tei", "GoFood", "Whole Foods Market"),
            stats.merchants.take(4).map { it.merchant },
        )
        assertEquals(28_200, stats.merchants.first().cents)
        assertEquals(3, stats.merchants.first().count)
        assertEquals(1f, stats.merchants.sumOf { it.share.toDouble() }.toFloat(), 0.001f)
    }

    @Test
    fun `the biggest day is the one that took the most, earliest on a tie`() {
        val biggest = stats.biggestDay
        assertEquals(CalendarDay(2026, 12, 10), biggest?.day)
        assertEquals(28_050, biggest?.spentCents)

        val tie = ledgerOf(
            spend(2026, 12, 9, "A", 5_000),
            spend(2026, 12, 10, "B", 5_000),
        ).expenseStats(december)
        assertEquals(CalendarDay(2026, 12, 9), tie.biggestDay?.day)
    }

    @Test
    fun `weekday buckets cover the whole week and sum back to the total`() {
        assertEquals(listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"), stats.byWeekday.map { it.label })
        // Weekday buckets are plotted in whole currency units, not cents.
        assertEquals(351.40f, stats.byWeekday.first { it.label == "Thu" }.value, 0.01f)
        assertEquals(stats.totalCents / 100f, stats.byWeekday.sumOf { it.value.toDouble() }.toFloat(), 0.01f)
    }

    @Test
    fun `a period with no spending reports zeros rather than dividing by nothing`() {
        val empty = sampleLedger.expenseStats(PeriodSelection.Day(CalendarDay(2026, 12, 20)))
        assertEquals(0, empty.totalCents)
        assertEquals(0, empty.dayCount)
        assertEquals(0, empty.averagePerDayCents)
        assertNull(empty.biggestDay)
        assertTrue(empty.categories.isEmpty())
        assertTrue(empty.merchants.isEmpty())
        assertTrue(empty.byWeekday.isEmpty())
    }

    @Test
    fun `a merchant filed under two pockets reports the pocket it spent the most in`() {
        val ledger = TransactionLedger(
            listOf(
                spend(2026, 12, 7, "Gojek", 2_000, pocket = "Transport"),
                spend(2026, 12, 8, "Gojek", 3_000, pocket = "Transport"),
                spend(2026, 12, 9, "Gojek", 1_000, pocket = "Dining"),
            ),
        )
        val merchant = ledger.expenseStats(december).merchants.single()
        assertEquals("Gojek", merchant.merchant)
        assertEquals("Transport", merchant.pocket)
        assertEquals(3, merchant.count)
        assertEquals(6_000, merchant.cents)
    }

    @Test
    fun `a range spanning two months buckets by weekday, not by month`() {
        val range = PeriodSelection.Range.of(CalendarDay(2026, 11, 28), CalendarDay(2026, 12, 3))
        val rangeStats = sampleLedger.expenseStats(range)
        // 28 Nov (Sat), 29 Nov (Sun), 30 Nov (Mon), 1 Dec (Tue), 2 Dec (Wed), 3 Dec (Thu).
        assertEquals(7, rangeStats.byWeekday.size)
        assertEquals(6, rangeStats.dayCount)
        assertEquals(
            rangeStats.totalCents / 100f,
            rangeStats.byWeekday.sumOf { it.value.toDouble() }.toFloat(),
            0.01f,
        )
    }

    @Test
    fun `day count ignores days that only saw income or a transfer`() {
        // 6 December holds the salary and the transfer, and no spending at all.
        val dec6 = sampleLedger.expenseStats(PeriodSelection.Range.of(CalendarDay(2026, 12, 5), CalendarDay(2026, 12, 7)))
        // 5th, 7th — the 6th contributes nothing.
        assertEquals(2, dec6.dayCount)
        assertEquals(15_030 + 15_775, dec6.totalCents)
    }

    private fun spend(
        year: Int,
        month: Int,
        day: Int,
        merchant: String,
        cents: Int,
        pocket: String = "Dining",
    ) = Transaction(
        id = "test-$year$month$day-$merchant-$cents",
        date = CalendarDay(year, month, day),
        time = "12:00",
        merchant = merchant,
        pocket = pocket,
        kind = TransactionKind.Expense,
        amountCents = -cents,
    )

    private fun ledgerOf(vararg rows: Transaction) = TransactionLedger(rows.toList())
}

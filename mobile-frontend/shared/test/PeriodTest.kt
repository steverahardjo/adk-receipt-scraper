package sjrah.saku.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PeriodTest {

    @Test
    fun `december 2026 starts on a tuesday, so the grid leaves one blank`() {
        val december = CalendarMonth(2026, 12)
        assertEquals(1, december.leadingBlanks)
        assertEquals(31, december.daysInMonth)
        assertEquals(CalendarDay(2026, 12, 1), december.days().first())
        assertEquals(CalendarDay(2026, 12, 31), december.days().last())
    }

    @Test
    fun `a month starting on sunday leaves six blanks`() {
        // November 2026 opens on a Sunday: the last column of the first row.
        assertEquals(6, CalendarMonth(2026, 11).leadingBlanks)
    }

    @Test
    fun `february knows about leap years`() {
        assertEquals(28, daysInMonth(2026, 2))
        assertEquals(29, daysInMonth(2028, 2))
        assertEquals(28, daysInMonth(1900, 2))
        assertEquals(29, daysInMonth(2000, 2))
        assertEquals(30, daysInMonth(2026, 4))
        assertEquals(31, daysInMonth(2026, 12))
    }

    @Test
    fun `months step across the year boundary in both directions`() {
        assertEquals(CalendarMonth(2027, 1), CalendarMonth(2026, 12).next())
        assertEquals(CalendarMonth(2025, 12), CalendarMonth(2026, 1).previous())
        assertEquals("January 2027", CalendarMonth(2026, 12).next().label)
    }

    @Test
    fun `days sort by year, then month, then day`() {
        val days = listOf(
            CalendarDay(2026, 12, 7),
            CalendarDay(2025, 12, 31),
            CalendarDay(2026, 1, 1),
            CalendarDay(2026, 12, 6),
        ).sorted()
        assertEquals(
            listOf(
                CalendarDay(2025, 12, 31),
                CalendarDay(2026, 1, 1),
                CalendarDay(2026, 12, 6),
                CalendarDay(2026, 12, 7),
            ),
            days,
        )
    }

    @Test
    fun `a day knows its weekday and prints as a period label`() {
        assertEquals(6, CalendarDay(2026, 12, 13).weekdayIndex)
        assertEquals("Sun 13 Dec", sampleToday.label)
        assertEquals("Mon 7 Dec", CalendarDay(2026, 12, 7).label)
    }

    @Test
    fun `impossible days are rejected rather than silently kept`() {
        assertFailsWith<IllegalArgumentException> { CalendarDay(2026, 2, 29) }
        assertFailsWith<IllegalArgumentException> { CalendarDay(2026, 13, 1) }
        assertFailsWith<IllegalArgumentException> { CalendarDay(2026, 4, 31) }
    }

    @Test
    fun `a range dragged backwards is the same range`() {
        val forward = PeriodSelection.Range.of(CalendarDay(2026, 12, 7), CalendarDay(2026, 12, 12))
        val backward = PeriodSelection.Range.of(CalendarDay(2026, 12, 12), CalendarDay(2026, 12, 7))
        assertEquals(forward, backward)
        assertEquals(CalendarDay(2026, 12, 7), backward.start)
        assertEquals(CalendarDay(2026, 12, 12), backward.end)
    }

    @Test
    fun `a range contains its own ends and nothing outside them`() {
        val range = PeriodSelection.Range.of(CalendarDay(2026, 12, 7), CalendarDay(2026, 12, 12))
        assertTrue(CalendarDay(2026, 12, 7) in range)
        assertTrue(CalendarDay(2026, 12, 12) in range)
        assertTrue(CalendarDay(2026, 12, 9) in range)
        assertFalse(CalendarDay(2026, 12, 6) in range)
        assertFalse(CalendarDay(2026, 12, 13) in range)
    }

    @Test
    fun `periods label themselves the way the caption reads them`() {
        assertEquals("Mon 7 Dec", PeriodSelection.Day(CalendarDay(2026, 12, 7)).label)
        assertEquals(
            "Dec 7 – 12",
            PeriodSelection.Range.of(CalendarDay(2026, 12, 7), CalendarDay(2026, 12, 12)).label,
        )
        assertEquals(
            "28 Nov – 3 Dec",
            PeriodSelection.Range.of(CalendarDay(2026, 11, 28), CalendarDay(2026, 12, 3)).label,
        )
        assertEquals(
            "Mon 7 Dec",
            PeriodSelection.Range.of(CalendarDay(2026, 12, 7), CalendarDay(2026, 12, 7)).label,
        )
        assertEquals("December 2026", PeriodSelection.Month(CalendarMonth(2026, 12)).label)
    }

    @Test
    fun `a month period covers exactly its own days`() {
        val december = PeriodSelection.Month(CalendarMonth(2026, 12))
        assertEquals(CalendarDay(2026, 12, 1), december.first)
        assertEquals(CalendarDay(2026, 12, 31), december.last)
        assertTrue(CalendarDay(2026, 12, 31) in december)
        assertFalse(CalendarDay(2027, 1, 1) in december)
    }

    @Test
    fun `the fixture today sits inside the fixture month`() {
        assertTrue(sampleToday in CalendarMonth(2026, 12))
        assertEquals(CalendarMonth(2026, 12), CalendarMonth.of(sampleToday))
        assertEquals(sampleMonth, CalendarMonth.of(sampleToday))
        assertTrue(PeriodSelection.Day(sampleToday).contains(sampleToday))
    }

    @Test
    fun `months step forward and backward across the year boundary`() {
        assertEquals(CalendarMonth(2027, 6), sampleMonth.plusMonths(6))
        assertEquals(CalendarMonth(2026, 7), sampleMonth.plusMonths(-5))
        assertEquals(CalendarMonth(2028, 12), sampleMonth.plusMonths(24))
        assertEquals(CalendarMonth(2024, 12), sampleMonth.plusMonths(-24))
    }

    @Test
    fun `months until counts whole months and goes negative backwards`() {
        assertEquals(6, sampleMonth.monthsUntil(CalendarMonth(2027, 6)))
        assertEquals(0, sampleMonth.monthsUntil(CalendarMonth(2026, 12)))
        assertEquals(-3, sampleMonth.monthsUntil(CalendarMonth(2026, 9)))
        assertEquals(1, sampleMonth.monthsUntil(CalendarMonth(2027, 1)))
    }
}

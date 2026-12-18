package sjrah.saku.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NetWorthTest {

    @Test
    fun `both windows end on the same reading`() {
        assertEquals(sampleNetWorth.week.last().cents, sampleNetWorth.sinceStart.last().cents)
        assertEquals(sampleNetWorth.currentCents, sampleNetWorth.week.last().cents)
    }

    @Test
    fun `week holds seven daily readings`() {
        assertEquals(7, sampleNetWorth.week.size)
        assertEquals(listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"), sampleNetWorth.week.map { it.label })
    }

    @Test
    fun `since start holds one reading per month, in order`() {
        val months = sampleNetWorth.sinceStart.map { it.label }
        assertEquals(12, months.size)
        assertEquals("Jan", months.first())
        assertEquals("Dec", months.last())
        assertEquals(months.size, months.toSet().size)
    }

    @Test
    fun `change is the move from the first reading to the last`() {
        assertEquals(41_000, sampleNetWorth.changeCents(NetWorthRange.Week))
        assertEquals(1_234_000, sampleNetWorth.changeCents(NetWorthRange.SinceStart))
        assertEquals("+$410.00", sampleNetWorth.changeLabel(NetWorthRange.Week, SakuCurrency.Usd))
        assertEquals("+$12,340.00", sampleNetWorth.changeLabel(NetWorthRange.SinceStart, SakuCurrency.Usd))
        assertEquals("+Rp 410", sampleNetWorth.changeLabel(NetWorthRange.Week, SakuCurrency.Idr))
    }

    @Test
    fun `change percent is measured against the start of the range`() {
        val percent = sampleNetWorth.changePercent(NetWorthRange.Week)
        assertEquals(41_000f * 100f / 4_244_000f, percent, 0.0001f)
    }

    @Test
    fun `the percent label states the move and its window`() {
        assertEquals("+1.0% 7d", sampleNetWorth.changePercentLabel(NetWorthRange.Week))
        val falling = NetWorthTrend(
            week = listOf(
                NetWorthPoint("Mon", "Mon 7 Dec", 500_000),
                NetWorthPoint("Tue", "Tue 8 Dec", 403_600),
            ),
            sinceStart = emptyList(),
        )
        assertEquals("-19.3% 7d", falling.changePercentLabel(NetWorthRange.Week))
    }

    @Test
    fun `low and high bracket every reading in the range`() {
        assertEquals(4_244_000, sampleNetWorth.lowCents(NetWorthRange.Week))
        assertEquals(4_302_400, sampleNetWorth.highCents(NetWorthRange.Week))
        assertEquals(3_051_000, sampleNetWorth.lowCents(NetWorthRange.SinceStart))
        assertEquals(4_285_000, sampleNetWorth.highCents(NetWorthRange.SinceStart))
    }

    @Test
    fun `a single reading has no move and a flat range is neutral`() {
        val flat = NetWorthTrend(
            week = listOf(NetWorthPoint("Mon", "Mon 7 Dec", 500_000)),
            sinceStart = listOf(NetWorthPoint("Jan", "January 2026", 500_000)),
        )
        assertEquals(0, flat.changeCents(NetWorthRange.Week))
        assertEquals(0f, flat.changePercent(NetWorthRange.Week))
        assertEquals("$0.00", flat.changeLabel(NetWorthRange.Week, SakuCurrency.Usd))
    }

    @Test
    fun `a fall is signed and formatted without a double minus`() {
        val falling = NetWorthTrend(
            week = listOf(
                NetWorthPoint("Mon", "Mon 7 Dec", 500_000),
                NetWorthPoint("Tue", "Tue 8 Dec", 403_600),
            ),
            sinceStart = emptyList(),
        )
        assertEquals(-96_400, falling.changeCents(NetWorthRange.Week))
        assertEquals("-$964.00", falling.changeLabel(NetWorthRange.Week, SakuCurrency.Usd))
        assertTrue(falling.changePercent(NetWorthRange.Week) < 0f)
    }

    @Test
    fun `captions are unique per range so a scrub readout is never ambiguous`() {
        NetWorthRange.entries.forEach { range ->
            val captions = sampleNetWorth.series(range).map { it.caption }
            assertEquals(captions.size, captions.toSet().size, range.label)
        }
    }
}

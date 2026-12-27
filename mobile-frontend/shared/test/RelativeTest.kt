package sjrah.saku.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class RelativeTest {

    @Test
    fun `today, tomorrow and yesterday have their own words at every range`() {
        listOf(false, true).forEach { rounded ->
            assertEquals(RelativeDay.Today, relativeDay(0, rounded))
            assertEquals(RelativeDay.Tomorrow, relativeDay(1, rounded))
            assertEquals(RelativeDay.Yesterday, relativeDay(-1, rounded))
        }
    }

    @Test
    fun `an unrounded distance keeps its precise days`() {
        assertEquals(RelativeDay.In(13, RelativeUnit.Day), relativeDay(13))
        assertEquals(RelativeDay.In(63, RelativeUnit.Day), relativeDay(63))
        assertEquals(RelativeDay.Ago(9, RelativeUnit.Day), relativeDay(-9))
    }

    @Test
    fun `a rounded sentence reads days this fortnight, weeks this quarter, months beyond`() {
        assertEquals(RelativeDay.In(13, RelativeUnit.Day), relativeDay(13, rounded = true))
        assertEquals(RelativeDay.In(2, RelativeUnit.Week), relativeDay(14, rounded = true))
        assertEquals(RelativeDay.In(3, RelativeUnit.Week), relativeDay(21, rounded = true))
        assertEquals(RelativeDay.In(8, RelativeUnit.Week), relativeDay(59, rounded = true))
        assertEquals(RelativeDay.In(2, RelativeUnit.Month), relativeDay(60, rounded = true))
        assertEquals(RelativeDay.In(2, RelativeUnit.Month), relativeDay(63, rounded = true))
        assertEquals(RelativeDay.Ago(9, RelativeUnit.Day), relativeDay(-9, rounded = true))
    }

    @Test
    fun `unit words are singular at one and plural elsewhere`() {
        assertEquals("day", RelativeUnit.Day.word(1))
        assertEquals("days", RelativeUnit.Day.word(2))
        assertEquals("week", RelativeUnit.Week.word(1))
        assertEquals("weeks", RelativeUnit.Week.word(8))
        assertEquals("month", RelativeUnit.Month.word(1))
        assertEquals("months", RelativeUnit.Month.word(2))
    }
}

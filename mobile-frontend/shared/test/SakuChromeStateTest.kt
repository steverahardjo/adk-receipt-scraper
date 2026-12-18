package sjrah.saku.designsystem.components

import kotlin.test.Test
import kotlin.test.assertEquals

class SakuChromeStateTest {

    private val fade = 48f

    @Test
    fun `starts solid at the top`() {
        assertEquals(0f, SakuChromeState(fade).scrollFraction)
    }

    @Test
    fun `tracks scroll distance proportionally to the fade distance`() {
        val state = SakuChromeState(fade)
        state.onScroll(fade / 2f)
        assertEquals(0.5f, state.scrollFraction, 0.0001f)
        state.onScroll(fade)
        assertEquals(1f, state.scrollFraction)
    }

    @Test
    fun `clamps overscroll and long scrolls`() {
        val state = SakuChromeState(fade)
        state.onScroll(-20f)
        assertEquals(0f, state.scrollFraction)
        state.onScroll(10_000f)
        assertEquals(1f, state.scrollFraction)
    }

    @Test
    fun `returning to the top makes the header solid again`() {
        val state = SakuChromeState(fade).apply { onScroll(fade) }
        state.onScroll(0f)
        assertEquals(0f, state.scrollFraction)
    }

    @Test
    fun `reset clears the scroll progress`() {
        val state = SakuChromeState(fade).apply { onScroll(fade / 2f) }
        state.reset()
        assertEquals(0f, state.scrollFraction)
        state.reset()
        assertEquals(0f, state.scrollFraction)
    }
}

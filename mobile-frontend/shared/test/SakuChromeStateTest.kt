package sjrah.saku.designsystem.components

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SakuChromeStateTest {

    private val trigger = 72f

    @Test
    fun `starts expanded`() {
        assertFalse(SakuChromeState(trigger).collapsed)
    }

    @Test
    fun `collapses once the finger travels past the trigger`() {
        val state = SakuChromeState(trigger)
        state.onScroll(40f)
        assertFalse(state.collapsed, "halfway there should not collapse")
        state.onScroll(40f)
        assertTrue(state.collapsed)
    }

    @Test
    fun `jitter under the trigger leaves the chrome alone`() {
        val state = SakuChromeState(trigger)
        repeat(10) { state.onScroll(5f) }
        assertFalse(state.collapsed)
    }

    @Test
    fun `expands again on an up scroll`() {
        val state = SakuChromeState(trigger).apply { onScroll(trigger) }
        assertTrue(state.collapsed)
        state.onScroll(-trigger)
        assertFalse(state.collapsed)
    }

    @Test
    fun `a direction change discards the progress made the other way`() {
        val state = SakuChromeState(trigger)
        // 50 down then 50 up: an overscroll and rebound, not a collapse.
        state.onScroll(50f)
        state.onScroll(-30f)
        state.onScroll(30f)
        assertFalse(state.collapsed)
    }

    @Test
    fun `expand is idempotent`() {
        val state = SakuChromeState(trigger)
        state.expand()
        state.expand()
        assertFalse(state.collapsed)
    }
}

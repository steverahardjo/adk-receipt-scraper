package sjrah.saku.designsystem.colorway

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ColorwayMathTest {

    @Test
    fun `parses short, long and alpha hex with or without the hash`() {
        assertEquals(Color(0xFF3ECF8E), ColorwayMath.parseHex("#3ECF8E"))
        assertEquals(Color(0xFF3ECF8E), ColorwayMath.parseHex("3ecf8e"))
        assertEquals(Color(0xFF0B0D0F), ColorwayMath.parseHex("#0b0d0f"))
        assertEquals(Color(0xFFAA33CC), ColorwayMath.parseHex("#A3C"))
        assertEquals(0x80, ColorwayMath.parseHex("#3ECF8E80").alpha.let { (it * 255f + 0.5f).toInt() })
    }

    @Test
    fun `rejects malformed hex`() {
        assertFailsWith<IllegalArgumentException> { ColorwayMath.parseHex("#12") }
        assertFailsWith<IllegalArgumentException> { ColorwayMath.parseHex("#GGGGGG") }
        assertFailsWith<IllegalArgumentException> { ColorwayMath.parseHex("rgb(1,2,3)") }
        assertFailsWith<IllegalArgumentException> { ColorwayMath.parseHex("") }
    }

    @Test
    fun `mix blends channels and clamps`() {
        assertEquals(Color.White, ColorwayMath.mix(Color.Black, Color.White, 1f))
        assertEquals(Color.Black, ColorwayMath.mix(Color.Black, Color.White, 0f))
        val mid = ColorwayMath.mix(Color.Black, Color.White, 0.5f)
        assertTrue(mid.red in 0.49f..0.51f)
        assertEquals(Color.White, ColorwayMath.mix(Color.Black, Color.White, 2f))
    }

    @Test
    fun `onColor picks ink on light surfaces and white on dark ones`() {
        assertEquals(ColorwayMath.Ink, ColorwayMath.onColor(Color(0xFF3ECF8E)))
        assertEquals(ColorwayMath.Ink, ColorwayMath.onColor(Color(0xFFE2B714)))
        assertEquals(Color.White, ColorwayMath.onColor(Color(0xFF14805A)))
        assertEquals(Color.White, ColorwayMath.onColor(ColorwayMath.Ink))
    }

    @Test
    fun `contrast ratio matches the WCAG anchors`() {
        assertEquals(21f, ColorwayMath.contrastRatio(Color.Black, Color.White), 0.01f)
        assertEquals(1f, ColorwayMath.contrastRatio(Color.Red, Color.Red), 0.01f)
        assertTrue(
            ColorwayMath.contrastRatio(
                ColorwayMath.parseHex("#14805A"),
                ColorwayMath.parseHex("#F4F6F8"),
            ) >= 4.5f,
        )
    }

    @Test
    fun `hex round trips an opaque colour`() {
        assertEquals("#3ecf8eff", ColorwayMath.toHex(ColorwayMath.parseHex("#3ECF8E")))
    }
}

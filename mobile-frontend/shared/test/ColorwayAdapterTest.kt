package sjrah.saku.designsystem.colorway

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ColorwayAdapterTest {

    private val emerald = """
        {
          "id": "emerald",
          "title": "Emerald",
          "vibe": "Muted emerald on obsidian",
          "dark": {
            "background": "#0B0D0F",
            "surface": "#13161A",
            "border": "#22272E",
            "text": "#ECEFF4",
            "mutedText": "#8A94A6",
            "accent": "#3ECF8E",
            "positive": "#3ECF8E",
            "negative": "#E56B6F",
            "pending": "#E2B714"
          },
          "light": {
            "background": "#F4F6F8",
            "surface": "#FFFFFF",
            "border": "#DCE1E7",
            "text": "#0B0D0F",
            "mutedText": "#5A6577",
            "accent": "#14805A",
            "positive": "#14805A",
            "negative": "#BE3E43",
            "pending": "#7E6200"
          }
        }
    """.trimIndent()

    private fun hex(color: Color): String = ColorwayMath.toHex(color)

    @Test
    fun `parses identity and both mode blocks`() {
        val document = ColorwayAdapter.parseDocument(emerald, "emerald.json")
        assertEquals("emerald", document.id)
        assertEquals("Emerald", document.title)
        assertEquals("Muted emerald on obsidian", document.vibe)
        assertEquals("#0b0d0fff", hex(document.dark!!.background))
        assertEquals("#f4f6f8ff", hex(document.light!!.background))
    }

    @Test
    fun `falls back to the file name when id is absent`() {
        val minimal = """
            {"title": "Only Dark", "dark": {
              "background": "#000000", "surface": "#101010", "border": "#202020",
              "text": "#FFFFFF", "mutedText": "#AAAAAA", "accent": "#00AA88",
              "positive": "#00AA88", "negative": "#CC4444", "pending": "#BBAA00"
            }}
        """.trimIndent()
        val document = ColorwayAdapter.parseDocument(minimal, "only-dark")
        assertEquals("only-dark", document.id)
        assertEquals("", document.vibe)
    }

    @Test
    fun `expands emerald tokens onto the theme slots`() {
        val palette = ColorwayAdapter.toPalette(ColorwayAdapter.parseDocument(emerald, "emerald"))
        with(palette) {
            assertEquals("#3ecf8eff", hex(dark.primary))
            assertEquals("#0b0d0fff", hex(dark.background))
            assertEquals("#13161aff", hex(dark.surface))
            assertEquals("#22272eff", hex(dark.outlineVariant))
            assertEquals("#eceff4ff", hex(dark.onSurface))
            assertEquals("#8a94a6ff", hex(dark.onSurfaceVariant))
            assertEquals("#3ecf8eff", hex(darkSemantic.positive))
            assertEquals("#3ecf8eff", hex(darkSemantic.success))
            assertEquals("#e56b6fff", hex(darkSemantic.negative))
            assertEquals("#e2b714ff", hex(darkSemantic.pending))
            assertEquals("#e2b714ff", hex(darkSemantic.warning))

            assertEquals("#14805aff", hex(light.primary))
            assertEquals("#f4f6f8ff", hex(light.background))
            assertEquals("#ffffffff", hex(light.surface))
            assertEquals("#0b0d0fff", hex(light.onSurface))
            assertEquals("#5a6577ff", hex(light.onSurfaceVariant))
            assertEquals("#14805aff", hex(lightSemantic.positive))
            assertEquals("#be3e43ff", hex(lightSemantic.negative))
            assertEquals("#7e6200ff", hex(lightSemantic.pending))
        }
    }

    @Test
    fun `derives a readable light mode when the file ships dark only`() {
        val document = ColorwayAdapter.parseDocument(
            """
            {"title": "Derived Light", "dark": {
              "background": "#0B0D0F", "surface": "#13161A", "border": "#22272E",
              "text": "#ECEFF4", "mutedText": "#8A94A6", "accent": "#3ECF8E",
              "positive": "#3ECF8E", "negative": "#E56B6F", "pending": "#E2B714"
            }}
            """.trimIndent(),
            "derived-light",
        )
        val palette = ColorwayAdapter.toPalette(document)
        val light = palette.light
        assertEquals("#ffffffff", hex(light.surface))
        assertTrue(ColorwayMath.contrastRatio(light.onSurface, light.background) >= 4.5f)
        assertTrue(ColorwayMath.contrastRatio(light.primary, light.surface) >= 4.5f)
        assertTrue(ColorwayMath.contrastRatio(light.onSurfaceVariant, light.background) >= 4.5f)
        assertTrue(ColorwayMath.contrastRatio(palette.lightSemantic.negative, light.surface) >= 4.5f)
        assertTrue(ColorwayMath.contrastRatio(palette.lightSemantic.pending, light.surface) >= 4.5f)
    }

    @Test
    fun `derives a readable dark mode when the file ships light only`() {
        val document = ColorwayAdapter.parseDocument(
            """
            {"title": "Derived Dark", "light": {
              "background": "#F4F6F8", "surface": "#FFFFFF", "border": "#DCE1E7",
              "text": "#0B0D0F", "mutedText": "#5A6577", "accent": "#14805A",
              "positive": "#14805A", "negative": "#BE3E43", "pending": "#7E6200"
            }}
            """.trimIndent(),
            "derived-dark",
        )
        val palette = ColorwayAdapter.toPalette(document)
        val dark = palette.dark
        assertTrue(ColorwayMath.relativeLuminance(dark.background) < 0.1)
        assertTrue(ColorwayMath.contrastRatio(dark.onSurface, dark.background) >= 4.5f)
        assertTrue(ColorwayMath.contrastRatio(dark.primary, dark.surface) >= 4.5f)
    }

    @Test
    fun `overrides pin exact slots after expansion`() {
        val pinned = """
            {"title": "Pinned", "dark": {
              "background": "#0B0D0F", "surface": "#13161A", "border": "#22272E",
              "text": "#ECEFF4", "mutedText": "#8A94A6", "accent": "#3ECF8E",
              "positive": "#3ECF8E", "negative": "#E56B6F", "pending": "#E2B714",
              "overrides": { "primary": "#FF0000", "surfaceContainerHighest": "#010203", "pending": "#00FF00" }
            }}
        """.trimIndent()
        val palette = ColorwayAdapter.toPalette(ColorwayAdapter.parseDocument(pinned, "pinned"))
        assertEquals("#ff0000ff", hex(palette.dark.primary))
        assertEquals("#3ecf8eff", hex(palette.dark.primaryContainer))
        assertEquals("#010203ff", hex(palette.dark.surfaceContainerHighest))
        assertEquals("#00ff00ff", hex(palette.darkSemantic.pending))
    }

    @Test
    fun `rejects bad documents`() {
        assertFailsWith<IllegalArgumentException> { ColorwayAdapter.parseDocument("[]", "x") }
        assertFailsWith<IllegalArgumentException> {
            ColorwayAdapter.parseDocument("""{"dark": {"background": "#000000"}}""", "x")
        }
        assertFailsWith<IllegalArgumentException> {
            ColorwayAdapter.parseDocument("""{"title": "No Modes"}""", "x")
        }
        assertFailsWith<IllegalArgumentException> {
            ColorwayAdapter.parseDocument(
                """{"title": "T", "dark": {
                    "background": "#000000", "surface": "#101010", "border": "#202020",
                    "text": "#FFFFFF", "mutedText": "#AAAAAA", "accent": "#00AA88",
                    "positive": "#00AA88", "negative": "#CC4444"
                }}""",
                "x",
            )
        }
        val badHex = """
            {"title": "T", "dark": {
              "background": "not-a-colour", "surface": "#101010", "border": "#202020",
              "text": "#FFFFFF", "mutedText": "#AAAAAA", "accent": "#00AA88",
              "positive": "#00AA88", "negative": "#CC4444", "pending": "#BBAA00"
            }}
        """.trimIndent()
        val error = assertFailsWith<IllegalArgumentException> {
            ColorwayAdapter.parseDocument(badHex, "x")
        }
        assertTrue(error.message?.contains("background") == true, error.message)
    }

    @Test
    fun `unknown override key fails expansion`() {
        val document = ColorwayAdapter.parseDocument(
            """
            {"title": "T", "dark": {
              "background": "#000000", "surface": "#101010", "border": "#202020",
              "text": "#FFFFFF", "mutedText": "#AAAAAA", "accent": "#00AA88",
              "positive": "#00AA88", "negative": "#CC4444", "pending": "#BBAA00",
              "overrides": { "notASlot": "#FFFFFF" }
            }}
            """.trimIndent(),
            "x",
        )
        val error = assertFailsWith<IllegalArgumentException> { ColorwayAdapter.toPalette(document) }
        assertTrue(error.message?.contains("notASlot") == true, error.message)
    }
}

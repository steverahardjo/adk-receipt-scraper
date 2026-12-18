package sjrah.saku.designsystem.colorway

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ColorwayJsonTest {

    @Test
    fun `parses the emerald shape`() {
        val json = ColorwayJson.parse(
            """
            {
              "id": "emerald",
              "title": "Emerald",
              "vibe": "Muted emerald on obsidian",
              "dark": {
                "background": "#0B0D0F",
                "positive": "#3ECF8E"
              },
              "light": null
            }
            """.trimIndent(),
        )
        val root = json as JsonValue.Obj
        assertEquals("emerald", (root.fields["id"] as JsonValue.Text).value)
        val dark = root.fields["dark"] as JsonValue.Obj
        assertEquals("#0B0D0F", (dark.fields["background"] as JsonValue.Text).value)
        assertEquals(JsonValue.Null, root.fields["light"])
    }

    @Test
    fun `parses arrays, numbers, booleans and escapes`() {
        val root = ColorwayJson.parse(
            """{"ids":["indigo","vampire"],"ratio":4.5,"ok":true,"n":-2,"quote":"a\"b\\c\u0041"}""",
        ) as JsonValue.Obj
        val ids = (root.fields["ids"] as JsonValue.Arr).items.map { (it as JsonValue.Text).value }
        assertEquals(listOf("indigo", "vampire"), ids)
        assertEquals(4.5, (root.fields["ratio"] as JsonValue.Num).value)
        assertEquals(true, (root.fields["ok"] as JsonValue.Bool).value)
        assertEquals(-2.0, (root.fields["n"] as JsonValue.Num).value)
        assertEquals("a\"b\\cA", (root.fields["quote"] as JsonValue.Text).value)
    }

    @Test
    fun `parses empty containers and whitespace`() {
        assertEquals(JsonValue.Obj(emptyMap()), ColorwayJson.parse(" { } "))
        assertEquals(JsonValue.Arr(emptyList()), ColorwayJson.parse("[ ]"))
        assertTrue(ColorwayJson.parse("\n\t{\n \"a\" : \"b\" \n}\n") is JsonValue.Obj)
    }

    @Test
    fun `rejects malformed documents with an offset`() {
        listOf(
            "",
            "{",
            "{\"a\": }",
            "{\"a\": \"b\"} trailing",
            "{\"a\": \"b\"",
            "{\"a\": 'b'}",
            "{\"a\": 01..}",
            "[1,]",
            "nope",
        ).forEach { bad ->
            val error = assertFailsWith<IllegalArgumentException>("should reject: $bad") {
                ColorwayJson.parse(bad)
            }
            assertTrue(error.message?.contains("Invalid JSON") == true, error.message)
        }
    }
}

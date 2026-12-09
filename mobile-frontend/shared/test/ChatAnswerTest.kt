package sjrah.saku.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChatAnswerTest {

    private val split = ChatBlock.Question(
        prompt = "Where should the $790 go?",
        options = listOf(
            ChatOption("emergency", "BCA Emergency", "Locks in the runway"),
            ChatOption("vanguard", "Vanguard S&P 500", "0.03% ER"),
            ChatOption("split", "Split both", "$200 / $590"),
        ),
    )

    private val multi = split.copy(multiSelect = true)

    @Test
    fun `a single choice replaces the last one`() {
        var selection = emptySet<String>()
        selection = split.selectionAfter(selection, "emergency")
        assertEquals(setOf("emergency"), selection)
        selection = split.selectionAfter(selection, "vanguard")
        assertEquals(setOf("vanguard"), selection)
    }

    @Test
    fun `tapping the current single choice clears it`() {
        assertEquals(emptySet(), split.selectionAfter(setOf("split"), "split"))
    }

    @Test
    fun `a multi-select question toggles each option`() {
        var selection = emptySet<String>()
        selection = multi.selectionAfter(selection, "emergency")
        selection = multi.selectionAfter(selection, "vanguard")
        assertEquals(setOf("emergency", "vanguard"), selection)
        selection = multi.selectionAfter(selection, "emergency")
        assertEquals(setOf("vanguard"), selection)
    }

    @Test
    fun `an option the question does not offer is ignored`() {
        assertEquals(setOf("split"), split.selectionAfter(setOf("split"), "crypto"))
        assertEquals(emptySet(), multi.selectionAfter(emptySet(), "crypto"))
    }

    @Test
    fun `file sizes read as one row of metadata`() {
        assertEquals("512 B", formatFileSize(512))
        assertEquals("1 KB", formatFileSize(1024))
        assertEquals("482 KB", formatFileSize(493_568))
        assertEquals("1.2 MB", formatFileSize(1_258_291))
        assertEquals("12 MB", formatFileSize(12_582_912))
    }

    @Test
    fun `a file block formats its own size`() {
        val file = ChatBlock.File(
            name = "q4-statement.pdf",
            detail = "Statement · December",
            bytes = 493_568,
            kind = ChatFileKind.Pdf,
        )
        assertEquals("482 KB", file.sizeLabel)
        assertEquals("PDF", file.kind.label)
    }

    @Test
    fun `rich content is only claimed when there is something to draw`() {
        assertFalse(ChatAnswer(body = "Just prose.").hasRichContent)
        assertTrue(ChatAnswer(body = "With a chart.", blocks = listOf(chart())).hasRichContent)
        assertTrue(
            ChatAnswer(
                body = "Backed by an alert.",
                sources = listOf(ChatSource("alert-jago", "Bank Jago", "08:15", ChatSourceKind.Alert)),
            ).hasRichContent,
        )
    }

    @Test
    fun `every chart kind labels the block it renders`() {
        assertEquals(
            listOf("Trend", "Bars", "Share"),
            ChatChartKind.entries.map { it.label },
        )
    }

    private fun chart() = ChatBlock.Chart(
        kind = ChatChartKind.Line,
        title = "Runway",
        points = listOf(ChartPoint("Jul", 5.8f), ChartPoint("Dec", 6.4f)),
    )
}

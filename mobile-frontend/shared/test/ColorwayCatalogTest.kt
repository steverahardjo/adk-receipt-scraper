package sjrah.saku.designsystem.colorway

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import sjrah.saku.designsystem.SakuColorway

class ColorwayCatalogTest {

    private class FakeSource(private val files: List<ColorwayFile>) : ColorwaySource {
        override suspend fun load(): List<ColorwayFile> = files
    }

    private val emerald = """
        {"id":"emerald","title":"Emerald","vibe":"Muted emerald on obsidian",
         "dark":{"background":"#0B0D0F","surface":"#13161A","border":"#22272E","text":"#ECEFF4",
                 "mutedText":"#8A94A6","accent":"#3ECF8E","positive":"#3ECF8E",
                 "negative":"#E56B6F","pending":"#E2B714"}}
    """.trimIndent()

    private val darkOnly = """
        {"title":"Night","dark":{"background":"#000000","surface":"#101010","border":"#202020",
         "text":"#FFFFFF","mutedText":"#AAAAAA","accent":"#00AA88","positive":"#00AA88",
         "negative":"#CC4444","pending":"#BBAA00"}}
    """.trimIndent()

    private val broken = """{"id":"broken","title":"Broken","dark":{"background":"nope"}}"""

    @Test
    fun `loads valid files and skips rejected ones`() = runBlocking {
        val catalog = ColorwayCatalog()
        catalog.load(
            FakeSource(
                listOf(
                    ColorwayFile("emerald", emerald),
                    ColorwayFile("broken", broken),
                    ColorwayFile("night", darkOnly),
                ),
            ),
        )
        assertTrue(catalog.loaded)
        assertEquals(listOf("emerald", "night"), catalog.colorways.map { it.id })
        assertEquals("Night", catalog.byId("night")?.title)
        assertNotNull(catalog.byId("emerald")?.palette?.light)
        assertNull(catalog.byId("broken"))
        assertEquals(1, catalog.failures.size)
        assertTrue(catalog.failures.single().startsWith("broken:"), catalog.failures.single())
    }

    @Test
    fun `keeps index order and falls back to the file name for blank ids`() = runBlocking {
        val catalog = ColorwayCatalog()
        catalog.load(
            FakeSource(
                listOf(
                    ColorwayFile("night", darkOnly),
                    ColorwayFile("emerald", emerald),
                ),
            ),
        )
        assertEquals(listOf("night", "emerald"), catalog.colorways.map { it.id })
        assertTrue(catalog.byId("emerald") is SakuColorway)
    }

    @Test
    fun `marks itself loaded even when the source is empty`() = runBlocking {
        val catalog = ColorwayCatalog()
        catalog.load(FakeSource(emptyList()))
        assertTrue(catalog.loaded)
        assertTrue(catalog.colorways.isEmpty())
        assertTrue(catalog.failures.isEmpty())
    }
}

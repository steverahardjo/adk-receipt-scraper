package sjrah.saku.designsystem.colorway

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.coroutines.cancellation.CancellationException
import sjrah.saku.designsystem.SakuColorway
import sjrah.saku.resources.Res

/** One colorway document as the source found it, before parsing. */
@Immutable
data class ColorwayFile(val id: String, val json: String)

/**
 * Where the app's colorway documents come from.
 *
 * The bundled implementation reads the files shipped in `composeResources/files/colorways`; a future
 * user-import source implements the same interface and drops straight into [ColorwayCatalog].
 */
interface ColorwaySource {
    suspend fun load(): List<ColorwayFile>
}

/** Reads the colorway files shipped in `composeResources/files/colorways`. */
internal class BundledColorwaySource : ColorwaySource {
    override suspend fun load(): List<ColorwayFile> {
        val index = read("index.json") ?: return emptyList()
        val ids = try {
            val root = ColorwayJson.parse(index) as? JsonValue.Obj
            val list = root?.fields?.get("colorways") as? JsonValue.Arr
            list?.items?.mapNotNull { (it as? JsonValue.Text)?.value }.orEmpty()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
        return ids.mapNotNull { id -> read("$id.json")?.let { ColorwayFile(id, it) } }
    }

    private suspend fun read(name: String): String? = try {
        Res.readBytes("files/colorways/$name").decodeToString()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        // A missing or unreadable file is skipped; the catalog keeps the rest.
        null
    }
}

/**
 * The loaded colorways, in index order, and the failures of any files the adapter rejected.
 */
@Stable
class ColorwayCatalog internal constructor() {
    /** Loaded colorways; empty until [load] finishes. */
    var colorways: List<SakuColorway> by mutableStateOf(emptyList())
        private set

    /** True once [load] has run, whether or not any file parsed. */
    var loaded: Boolean by mutableStateOf(false)
        private set

    /** One line per rejected file, in load order. */
    var failures: List<String> by mutableStateOf(emptyList())
        private set

    fun byId(id: String): SakuColorway? = colorways.firstOrNull { it.id == id }

    internal suspend fun load(source: ColorwaySource) {
        val parsed = mutableListOf<SakuColorway>()
        val errors = mutableListOf<String>()
        for (file in source.load()) {
            try {
                val document = ColorwayAdapter.parseDocument(file.json, file.id)
                parsed += SakuColorway(
                    id = document.id,
                    title = document.title,
                    vibe = document.vibe,
                    palette = ColorwayAdapter.toPalette(document),
                )
            } catch (error: IllegalArgumentException) {
                errors += "${file.id}: ${error.message}"
            }
        }
        colorways = parsed
        failures = errors
        loaded = true
    }
}

/** Loads the bundled colorway files once per composition and exposes their state. */
@Composable
fun rememberColorwayCatalog(
    source: ColorwaySource = remember { BundledColorwaySource() },
): ColorwayCatalog {
    val catalog = remember(source) { ColorwayCatalog() }
    LaunchedEffect(catalog, source) { catalog.load(source) }
    return catalog
}

package sjrah.saku

import java.io.File

/**
 * Desktop writes into the user's downloads folder, under a `saku` subdirectory so an export never
 * lands loose among everything else.
 */
actual fun saveExport(fileName: String, contents: String): Boolean = runCatching {
    val downloads = File(System.getProperty("user.home"), "Downloads/saku").apply { mkdirs() }
    val target = File(downloads, fileName)
    target.writeText(contents)
    println("wrote ${target.path} (${target.length()} bytes)")
    true
}.getOrDefault(false)

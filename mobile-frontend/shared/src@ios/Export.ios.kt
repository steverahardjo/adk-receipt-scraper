package sjrah.saku

/**
 * iOS writes through a `UIActivityViewController` presented from the current view controller, which
 * the shell does not expose yet. Until it does, the save reports failure rather than claiming one.
 */
actual fun saveExport(fileName: String, contents: String): Boolean = false

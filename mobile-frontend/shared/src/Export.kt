package sjrah.saku

/**
 * Writes an export next to the user's other downloads.
 *
 * Returns `false` rather than throwing when the platform cannot write without a user gesture or a
 * context it does not have yet — the screen surfaces that honestly instead of claiming a save.
 */
expect fun saveExport(fileName: String, contents: String): Boolean

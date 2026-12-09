package sjrah.saku

/**
 * Android needs an Activity to launch `ACTION_CREATE_DOCUMENT`, and the shell does not hand one to
 * the shared layer yet. Until it does, the save reports failure and the screen says so instead of
 * pretending a file exists.
 */
actual fun saveExport(fileName: String, contents: String): Boolean = false

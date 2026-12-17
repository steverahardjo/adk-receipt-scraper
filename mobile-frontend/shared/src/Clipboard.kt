package sjrah.saku

import androidx.compose.ui.platform.Clipboard

/**
 * Replaces the clipboard's contents with [text].
 *
 * Compose's own `Clipboard.setClipEntry` takes a platform `ClipEntry` that common code cannot build,
 * so each target platform builds it (or writes the pasteboard directly) and callers keep one call.
 */
expect suspend fun Clipboard.copyPlainText(text: String)

package sjrah.saku

import androidx.compose.ui.platform.Clipboard
import platform.UIKit.UIPasteboard

actual suspend fun Clipboard.copyPlainText(text: String) {
    UIPasteboard.generalPasteboard.string = text
}

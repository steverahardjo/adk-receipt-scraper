package sjrah.saku.feature.aiplanner

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

/** Turns `**bold**` spans into semibold runs; the mockup bolds the numbers it wants you to read. */
internal fun annotated(text: String): AnnotatedString = buildAnnotatedString {
    var index = 0
    while (index < text.length) {
        val start = text.indexOf("**", index)
        if (start < 0) {
            append(text.substring(index))
            break
        }
        append(text.substring(index, start))
        val end = text.indexOf("**", start + 2)
        if (end < 0) {
            append(text.substring(start))
            break
        }
        pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
        append(text.substring(start + 2, end))
        pop()
        index = end + 2
    }
}

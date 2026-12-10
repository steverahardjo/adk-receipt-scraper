package sjrah.saku.nfc

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.NfcManager
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * The real reader.
 *
 * Reader mode rather than an intent filter: the add-holding form is in the foreground and owns the
 * radio for exactly as long as it is waiting for a tag, so a tag tapped anywhere else in the app is
 * none of this screen's business and does not need a manifest entry per activity.
 */
private const val READER_FLAGS =
    NfcAdapter.FLAG_READER_NFC_A or
        NfcAdapter.FLAG_READER_NFC_B or
        NfcAdapter.FLAG_READER_NFC_F or
        NfcAdapter.FLAG_READER_NFC_V

@Composable
actual fun rememberNfcScanner(): NfcScanner {
    val context = LocalContext.current
    return remember(context) {
        AndroidNfcScanner(
            adapter = (context.getSystemService(Context.NFC_SERVICE) as? NfcManager)?.defaultAdapter,
            activity = context.findActivity(),
        )
    }
}

/** The reader needs an `Activity` to hold reader mode; a `ComposeView`'s context is not one. */
private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private class AndroidNfcScanner(
    private val adapter: NfcAdapter?,
    private val activity: Activity?,
) : NfcScanner {

    override val status: NfcStatus
        get() = when {
            adapter == null || activity == null -> NfcStatus.Unsupported
            !adapter.isEnabled -> NfcStatus.Disabled
            else -> NfcStatus.Ready
        }

    override suspend fun scan(): NfcScan? {
        val adapter = adapter?.takeIf { it.isEnabled } ?: return null
        val activity = activity ?: return null

        return withTimeoutOrNull(NFC_SCAN_WINDOW_MILLIS) {
            suspendCancellableCoroutine { continuation ->
                val callback = object : NfcAdapter.ReaderCallback {
                    override fun onTagDiscovered(tag: Tag) {
                        if (!continuation.isActive) return
                        val scan = readTag(tag)
                        // Reader mode is bound to the calling thread's activity lifecycle; leaving it
                        // on after one tag turns the phone into a scanner nobody asked for.
                        activity.runOnUiThread {
                            adapter.disableReaderMode(activity)
                            if (continuation.isActive) continuation.resume(scan)
                        }
                    }
                }
                continuation.invokeOnCancellation {
                    activity.runOnUiThread { adapter.disableReaderMode(activity) }
                }
                adapter.enableReaderMode(
                    activity,
                    callback,
                    READER_FLAGS,
                    Bundle().apply {
                        putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, 250)
                    },
                )
            }
        }
    }

    override fun stop() {
        val activity = activity ?: return
        activity.runOnUiThread { adapter?.disableReaderMode(activity) }
    }
}

/** Everything a tag is willing to say, in the order the reader prefers it. */
private fun readTag(tag: Tag): NfcScan = NfcScan(
    payload = runCatching { tag.ndefText() }.getOrNull().orEmpty(),
    tagId = tag.id?.joinToString(separator = "") { byte ->
        (byte.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0')
    }.orEmpty(),
    tech = tag.techList.firstOrNull()?.substringAfterLast('.') ?: "NFC",
)

private fun Tag.ndefText(): String? {
    val record = Ndef.get(this)?.cachedNdefMessage?.records?.firstOrNull() ?: return null
    val payload = record.payload ?: return null
    if (payload.isEmpty()) return null

    return when {
        record.tnf == NdefRecord.TNF_WELL_KNOWN && record.type.contentEquals(NdefRecord.RTD_TEXT) -> {
            // Byte 0 is the status byte: bit 7 is the encoding, the low six bits the language length.
            val languageLength = payload[0].toInt() and 0x3F
            val start = (1 + languageLength).coerceAtMost(payload.size)
            payload.copyOfRange(start, payload.size).decodeToString()
        }

        record.tnf == NdefRecord.TNF_WELL_KNOWN && record.type.contentEquals(NdefRecord.RTD_URI) -> {
            val prefix = URI_PREFIXES.getOrNull(payload[0].toInt() and 0xFF).orEmpty()
            prefix + payload.copyOfRange(1, payload.size).decodeToString()
        }

        else -> payload.decodeToString()
    }
}

/** The short half of the NFC URI prefix table — enough to keep a `saku:` or an `http` tag whole. */
private val URI_PREFIXES = listOf(
    "",
    "http://www.",
    "https://www.",
    "http://",
    "https://",
    "tel:",
    "mailto:",
)

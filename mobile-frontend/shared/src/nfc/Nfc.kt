package sjrah.saku.nfc

import androidx.compose.runtime.Composable
import kotlinx.coroutines.delay

/**
 * What a tag handed back, before anybody decided what it means.
 *
 * [payload] is the text the tag carries — the NDEF text or URI record, whatever it was written with.
 * It is validated by [sjrah.saku.domain.HoldingTag.parse], not here: the reader reads, the domain
 * decides. [tagId] is the serial number, the only thing a blank card or a payment card gives up.
 */
data class NfcScan(
    val payload: String,
    val tagId: String = "",
    val tech: String = "",
)

/** Whether this build can read a tag at all, and if not, why. */
enum class NfcStatus {
    /** A reader is present and switched on. */
    Ready,

    /** The device has NFC hardware but the radio is off. */
    Disabled,

    /** No NFC reader: a desktop, or a phone without the hardware. */
    Unsupported,

    /** This build answers with a scripted tag instead of a reader, and says so in the UI. */
    Simulated,
    ;

    /** True when a scan can only ever produce the demo tag. */
    val isSimulated: Boolean get() = this == Simulated
}

/**
 * A tag reader held for as long as a screen wants one.
 *
 * [scan] suspends until a tag arrives or its window closes, and returns null when nothing did: a
 * reader that waits forever is a spinner nobody can cancel.
 */
interface NfcScanner {
    val status: NfcStatus

    suspend fun scan(): NfcScan?

    /** Stops waiting for a tag; safe to call when nothing is scanning. */
    fun stop()
}

/**
 * The platform reader: a real NFC radio on Android, a scripted tag everywhere the app is built
 * headless — see `Nfc.jvm.kt`, `Nfc.ios.kt` and `Nfc.android.kt`.
 */
@Composable
expect fun rememberNfcScanner(): NfcScanner

/**
 * The demo tag, used by every target that has no radio to turn on.
 *
 * It is deliberately a holding the fixture does not already have, so a simulated scan visibly adds
 * something instead of duplicating a row that was already in the vault.
 */
const val DEMO_HOLDING_PAYLOAD: String =
    "saku:holding?name=Bank+Mandiri&kind=debit&institution=Everyday+debit&mask=5502"

/** How long a scan waits for a tag before giving up. */
const val NFC_SCAN_WINDOW_MILLIS: Long = 20_000

/** How long the demo reader takes to "find" its tag, so the waiting state is visible. */
private const val DEMO_SCAN_DELAY_MILLIS: Long = 1_400

/**
 * A reader that returns [payload] after a short pause — the headless stand-in for the radio.
 *
 * @param payload what the fake tag carries.
 */
class SimulatedNfcScanner(
    private val payload: String = DEMO_HOLDING_PAYLOAD,
) : NfcScanner {
    override val status: NfcStatus = NfcStatus.Simulated

    override suspend fun scan(): NfcScan {
        delay(DEMO_SCAN_DELAY_MILLIS)
        return NfcScan(payload = payload, tagId = "04A2C3D1", tech = "Simulated")
    }

    override fun stop() = Unit
}

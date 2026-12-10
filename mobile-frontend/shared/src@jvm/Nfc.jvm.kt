package sjrah.saku.nfc

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * Desktop target: there is no NFC radio on a JVM desktop, so the harness and the demo window get the
 * simulated tag. Keeping the seam real here is what makes the Android reader the only thing that
 * differs between the two builds.
 */
@Composable
actual fun rememberNfcScanner(): NfcScanner = remember { SimulatedNfcScanner() }

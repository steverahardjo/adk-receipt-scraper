package sjrah.saku.nfc

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * iOS target: CoreNFC needs an entitlement and a reader-session delegate, neither of which this build
 * ships, so the screen gets the simulated tag rather than a reader that cannot be trusted. The status
 * it reports says `Simulated`, and the scan panel prints that, so nobody mistakes it for hardware.
 */
@Composable
actual fun rememberNfcScanner(): NfcScanner = remember { SimulatedNfcScanner() }

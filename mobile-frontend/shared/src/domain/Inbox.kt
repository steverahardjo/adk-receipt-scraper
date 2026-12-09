package sjrah.saku.domain

import kotlin.random.Random

/**
 * The address other apps can be pointed at so what they send lands in Saku.
 *
 * The idea is a private, per-user inbox: instead of an integration per bank or store, the user tells
 * the other app "send statements and receipts here" and Saku files whatever arrives. The address is
 * disposable — [SakuInbox] can mint a new one and the old one stops routing, which is the whole reason
 * it is generated rather than a fixed account identifier.
 */
data class SakuInbox(
    /** The forwarding address, e.g. `saku-8f42c1@in.saku.app`. */
    val address: String,
    /** How many items this address has already delivered, for the "Stored so far" line. */
    val storedCount: Int = 0,
) {
    /** The local part, shown on its own when the space is tight. */
    val localPart: String get() = address.substringBefore('@')
}

/** Domain the generated addresses live on; a real backend would own this. */
const val SakuInboxDomain = "in.saku.app"

/**
 * Mints an address that is unique by construction rather than by asking a server: eight hex
 * characters carry 32 bits, which is far more than the handful of addresses one user will ever
 * generate, and keeps the address short enough to read out loud.
 *
 * @param random injectable so a test can pin the output.
 */
fun generateInboxAddress(random: Random = Random.Default): String {
    val suffix = buildString(InboxSuffixLength) {
        repeat(InboxSuffixLength) { append(HexDigits[random.nextInt(HexDigits.length)]) }
    }
    return "saku-$suffix@$SakuInboxDomain"
}

/** A fresh inbox with a newly minted address and no deliveries yet. */
fun newInbox(random: Random = Random.Default): SakuInbox =
    SakuInbox(address = generateInboxAddress(random))

private const val InboxSuffixLength = 8
private const val HexDigits = "0123456789abcdef"

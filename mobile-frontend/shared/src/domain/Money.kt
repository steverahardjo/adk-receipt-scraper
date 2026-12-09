package sjrah.saku.domain

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Grouped `$2,210.00` formatting; cents in, presentation out.
 *
 * Amounts live as whole cents everywhere in the app so the figures the screens show can be summed
 * and compared without a floating-point detour.
 *
 * @param compact drops a zero cent part, so caps and `spent / cap` pairs stay on one line:
 *   `$412 / $500` instead of `$412.00 / $500.00`.
 */
fun formatUsd(cents: Int, compact: Boolean = false): String {
    val sign = if (cents < 0) "-" else ""
    val absolute = abs(cents)
    val dollars = (absolute / 100).toString()
        .reversed()
        .chunked(3)
        .joinToString(",")
        .reversed()
    val remainder = absolute % 100
    if (compact && remainder == 0) return "$sign\$$dollars"
    return "$sign\$$dollars.${remainder.toString().padStart(2, '0')}"
}

/** `221000` → `2.2`: one decimal below 10k, whole thousands above, for chart centres. */
fun formatThousandsCompact(cents: Int): String {
    val thousands = cents / 100_000f
    return if (thousands < 10f) {
        val rounded = (thousands * 10).roundToInt()
        if (rounded % 10 == 0) "${rounded / 10}" else "${rounded / 10}.${rounded % 10}"
    } else {
        thousands.roundToInt().toString()
    }
}

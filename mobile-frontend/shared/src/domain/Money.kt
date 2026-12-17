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

/**
 * `$1,240.50` / `1240.5` / `1240` → cents; null when there is no figure in the input at all.
 *
 * Typing is not accounting: the same field has to survive a currency mark, a grouped thousands
 * separator and a missing cent part, and it must not invent a 0 out of an empty string — `null` means
 * "not known", which is a different answer from "nothing".
 */
fun parseUsdToCents(input: String): Int? {
    val digits = input.filter { it.isDigit() || it == '.' }
    if (digits.none { it.isDigit() }) return null

    val firstDot = digits.indexOf('.')
    val wholePart = (if (firstDot < 0) digits else digits.substring(0, firstDot)).take(MAX_WHOLE_DIGITS)
    val centPart = if (firstDot < 0) {
        ""
    } else {
        digits.substring(firstDot + 1).filter { it.isDigit() }.take(2)
    }

    val whole = wholePart.ifEmpty { "0" }.toLongOrNull() ?: return null
    val cents = whole * 100 + centPart.padEnd(2, '0').toInt()
    return cents.takeIf { it <= Int.MAX_VALUE }?.toInt()
}

/** Guards the parse against figures no `Int` of cents can hold. */
private const val MAX_WHOLE_DIGITS = 9

/**
 * Keeps a money field to `digits[.digits]` with at most two decimals and nine whole digits.
 *
 * Runs on every keystroke, so it only removes what the field cannot hold — it never reformats the
 * rest, because rewriting a figure under someone's caret is how a form loses the number they typed.
 */
fun sanitizeUsdInput(input: String): String {
    val filtered = input.filter { it.isDigit() || it == '.' }
    val firstDot = filtered.indexOf('.')
    if (firstDot < 0) return filtered.take(MAX_WHOLE_DIGITS)

    val whole = filtered.substring(0, firstDot).take(MAX_WHOLE_DIGITS)
    val decimals = filtered.substring(firstDot + 1).filter { it.isDigit() }.take(2)
    return "$whole.$decimals"
}

/** `221000` → `2.2`: one decimal below 10k, whole thousands above, for chart centres. */
fun formatThousandsCompact(cents: Int): String {
    val thousands = cents / 100_000f
    return if (thousands < 10f) formatOneDecimal(thousands) else thousands.roundToInt().toString()
}

/** `-84.20` — plain decimal cents with no currency or grouping, for CSV and amount fields. */
internal fun decimalCents(cents: Int): String {
    val sign = if (cents < 0) "-" else ""
    val absolute = abs(cents)
    return "$sign${absolute / 100}.${(absolute % 100).toString().padStart(2, '0')}"
}

/** `470000` → `4700`, `470050` → `4700.5` — the bare figure an amount field is prefilled with. */
internal fun amountInputText(cents: Int): String = decimalCents(cents).trimEnd('0').trimEnd('.')

/** `512.0` → `512`, `1.2` → `1.2` — one decimal, dropped when it is zero. */
internal fun formatOneDecimal(value: Float): String {
    val tenths = (value * 10f).roundToInt()
    return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
}

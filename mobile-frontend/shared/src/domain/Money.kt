package sjrah.saku.domain

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The currencies the app can hold its figures in.
 *
 * Amounts stay whole hundredths of the active currency whichever it is, so sums and comparisons never
 * take a floating-point detour; [decimals] only decides how many of those hundredths the user sees and
 * can type.
 */
enum class SakuCurrency(val code: String, val symbol: String, val decimals: Int) {
    Usd("USD", "$", 2),
    Idr("IDR", "Rp", 0),
    Eur("EUR", "€", 2),
    ;

    /** `$` and `€` sit against the figure; `Rp` stands apart from it: `Rp 1,250`. */
    val prefix: String get() = if (symbol.all { it.isLetter() }) "$symbol " else symbol
}

/**
 * Grouped `$2,210.00` / `Rp 2,210` / `€2,210.00` formatting; cents in, presentation out.
 *
 * Amounts live as whole cents everywhere in the app so the figures the screens show can be summed
 * and compared without a floating-point detour. A zero-decimal currency ([SakuCurrency.Idr]) shows
 * whole units, rounded to the nearest one on the way out; storage stays in hundredths.
 *
 * @param compact drops a zero fraction, so caps and `spent / cap` pairs stay on one line:
 *   `$412 / $500` instead of `$412.00 / $500.00`.
 */
fun formatMoney(cents: Int, currency: SakuCurrency, compact: Boolean = false): String {
    val sign = if (cents < 0) "-" else ""
    val absolute = abs(cents.toLong())
    val whole = when (currency.decimals) {
        0 -> (absolute + 50) / 100
        else -> absolute / 100
    }
    val grouped = whole.toString()
        .reversed()
        .chunked(3)
        .joinToString(",")
        .reversed()

    if (currency.decimals == 0) return "$sign${currency.prefix}$grouped"
    val remainder = (absolute % 100).toInt()
    if (compact && remainder == 0) return "$sign${currency.prefix}$grouped"
    return "$sign${currency.prefix}$grouped.${remainder.toString().padStart(2, '0')}"
}

/**
 * `$1,240.50` / `1240.5` / `1240` → cents; null when there is no figure in the input at all.
 *
 * Typing is not accounting: the same field has to survive a currency mark, a grouped thousands
 * separator and a missing cent part, and it must not invent a 0 out of an empty string — `null` means
 * "not known", which is a different answer from "nothing". A zero-decimal currency ignores any
 * fraction typed after the point and stores whole units as hundredths (`Rp 1,250` → `125_000`).
 */
fun parseMoneyToCents(input: String, currency: SakuCurrency): Int? {
    val digits = input.filter { it.isDigit() || it == '.' }
    if (digits.none { it.isDigit() }) return null

    val firstDot = digits.indexOf('.')
    val wholePart = (if (firstDot < 0) digits else digits.substring(0, firstDot)).take(MAX_WHOLE_DIGITS)
    val whole = wholePart.ifEmpty { "0" }.toLongOrNull() ?: return null

    val fraction = if (currency.decimals == 0 || firstDot < 0) {
        ""
    } else {
        digits.substring(firstDot + 1).filter { it.isDigit() }.take(currency.decimals)
    }
    val cents = whole * 100 + fraction.padEnd(2, '0').toInt()
    return cents.takeIf { it <= Int.MAX_VALUE }?.toInt()
}

/** Guards the parse against figures no `Int` of cents can hold. */
private const val MAX_WHOLE_DIGITS = 9

/**
 * Keeps a money field to `digits[.digits]` with at most [SakuCurrency.decimals] decimals and nine
 * whole digits.
 *
 * Runs on every keystroke, so it only removes what the field cannot hold — it never reformats the
 * rest, because rewriting a figure under someone's caret is how a form loses the number they typed.
 * A zero-decimal currency refuses the point outright.
 */
fun sanitizeMoneyInput(input: String, currency: SakuCurrency): String {
    val filtered = input.filter { it.isDigit() || it == '.' }
    val firstDot = filtered.indexOf('.')
    if (currency.decimals == 0) {
        val whole = if (firstDot < 0) filtered else filtered.substring(0, firstDot)
        return whole.take(MAX_WHOLE_DIGITS)
    }
    if (firstDot < 0) return filtered.take(MAX_WHOLE_DIGITS)

    val whole = filtered.substring(0, firstDot).take(MAX_WHOLE_DIGITS)
    val decimals = filtered.substring(firstDot + 1).filter { it.isDigit() }.take(currency.decimals)
    return "$whole.$decimals"
}

/** USD shorthand kept while call sites move to [formatMoney]. */
fun formatUsd(cents: Int, compact: Boolean = false): String =
    formatMoney(cents, SakuCurrency.Usd, compact)

/** USD shorthand kept while call sites move to [parseMoneyToCents]. */
fun parseUsdToCents(input: String): Int? = parseMoneyToCents(input, SakuCurrency.Usd)

/** USD shorthand kept while call sites move to [sanitizeMoneyInput]. */
fun sanitizeUsdInput(input: String): String = sanitizeMoneyInput(input, SakuCurrency.Usd)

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

/**
 * A bare figure for a spreadsheet or an amount field: two decimals for a two-decimal currency, whole
 * units for a zero-decimal one (`84.20` / `-84.20` / `8420`).
 */
internal fun decimalMoney(cents: Int, currency: SakuCurrency): String {
    if (currency.decimals > 0) return decimalCents(cents)
    val sign = if (cents < 0) "-" else ""
    val absolute = abs(cents.toLong())
    return "$sign${(absolute + 50) / 100}"
}

/** `470000` → `4700`, `470050` → `4700.5` — the bare figure an amount field is prefilled with. */
internal fun amountInputText(cents: Int, currency: SakuCurrency = SakuCurrency.Usd): String =
    if (currency.decimals == 0) {
        decimalMoney(cents, currency)
    } else {
        decimalCents(cents).trimEnd('0').trimEnd('.')
    }

/** `512.0` → `512`, `1.2` → `1.2` — one decimal, dropped when it is zero. */
internal fun formatOneDecimal(value: Float): String {
    val tenths = (value * 10f).roundToInt()
    return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
}

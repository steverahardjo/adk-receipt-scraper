package sjrah.saku.domain

import kotlin.math.abs

/**
 * How far a due day is: one of the three days that have their own name, or a quantity in the unit
 * that reads at that range.
 *
 * The shape is the shared half of a relative label. Every reader decides *which* of the five cases
 * it is — the English fallback in [Commitment] and the localized copy in the strings layer alike —
 * so the rounding rules live once here instead of being written twice and drifting apart.
 */
sealed interface RelativeDay {
    data object Today : RelativeDay

    data object Tomorrow : RelativeDay

    data object Yesterday : RelativeDay

    /** [count] units still to go: `in 2 weeks`. */
    data class In(val count: Int, val unit: RelativeUnit) : RelativeDay

    /** [count] units since: `9 days ago`. */
    data class Ago(val count: Int, val unit: RelativeUnit) : RelativeDay
}

/** The unit a distance is counted in once days stop reading: weeks this quarter, months beyond. */
enum class RelativeUnit(val label: String) {
    Day("day"),
    Week("week"),
    Month("month"),
    ;

    /** `week` → `weeks`, `day` → `day` — the English plural, singular at one. */
    fun word(count: Int): String = if (count == 1) label else "${label}s"
}

/**
 * [days] from today resolved to a [RelativeDay], counted in the unit that reads at that range.
 *
 * A row that already prints the date keeps the precise distance in days ([rounded] is false): what
 * the sentence adds is how long there is left to act. A sentence with room rounds instead —
 * `in 63 days` is true and tells nobody anything, a flight is thought about in weeks and a goal in
 * months — days this fortnight, weeks this quarter, months beyond it.
 */
fun relativeDay(days: Int, rounded: Boolean = false): RelativeDay {
    if (days == 0) return RelativeDay.Today
    if (days == 1) return RelativeDay.Tomorrow
    if (days == -1) return RelativeDay.Yesterday
    val magnitude = abs(days)
    val (count, unit) = when {
        !rounded || magnitude < 14 -> magnitude to RelativeUnit.Day
        magnitude < 60 -> ((magnitude + 3) / 7) to RelativeUnit.Week
        else -> ((magnitude + 15) / 30) to RelativeUnit.Month
    }
    return if (days > 0) RelativeDay.In(count, unit) else RelativeDay.Ago(count, unit)
}

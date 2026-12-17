package sjrah.saku.domain

/**
 * A civil date, with no time and no zone.
 *
 * The app has no clock: every screen is written against the December 2026 fixtures, so a date here is
 * a value the fixtures can state outright ([sampleToday]) rather than something read from the device.
 * When a real session arrives, the parser that produces these is the only thing that changes.
 */
data class CalendarDay(val year: Int, val month: Int, val day: Int) : Comparable<CalendarDay> {
    init {
        require(month in 1..12) { "month out of range: $month" }
        require(day in 1..daysInMonth(year, month)) { "day out of range: $year-$month-$day" }
    }

    /** Monday = 0 … Sunday = 6, matching the calendar's week header. */
    val weekdayIndex: Int
        get() = ((daysFromCivil(year, month, day) + 3) % 7 + 7) % 7

    /** `Sun` — the readout label for a selected day. */
    val weekdayShort: String get() = WeekdayShort[weekdayIndex]

    /** `Sun 13 Dec` — one day, as a period prints it. */
    val label: String get() = "$weekdayShort $day ${monthShort(month)}"

    /** `Dec` — the month on its own, for a day cell that stacks the number over it. */
    val monthLabel: String get() = monthShort(month)

    /** `Sun 13 Dec 2026` — one day in full, for a record that outlives its period. */
    val longLabel: String get() = "$label $year"

    /**
     * This date moved [days] forward, or back when negative.
     *
     * A schedule asks "is this due within a week" and a settlement asks "was it paid within two
     * days of the date", so day arithmetic belongs with the date rather than in either caller.
     */
    fun plusDays(days: Int): CalendarDay {
        val (year, month, day) = civilFromDays(daysFromCivil(year, month, day) + days)
        return CalendarDay(year, month, day)
    }

    /** Whole days from this one to [other]: `5` for Dec 13 → Dec 18, negative the other way. */
    fun daysUntil(other: CalendarDay): Int =
        daysFromCivil(other.year, other.month, other.day) - daysFromCivil(year, month, day)

    /**
     * This day-of-month moved [months] forward, clamped onto the target month when it is short.
     *
     * The clamp is per step and never carries forward: a bill due on the 31st lands on Feb 28 and
     * then on Mar 31 again, rather than drifting to the 28th for the rest of the year.
     */
    fun plusMonths(months: Int): CalendarDay {
        val target = CalendarMonth(year, month).plusMonths(months)
        return CalendarDay(target.year, target.month, day.coerceAtMost(target.daysInMonth))
    }

    override fun compareTo(other: CalendarDay): Int = compareValuesBy(
        this,
        other,
        { it.year },
        { it.month },
        { it.day },
    )
}

/** A month on the calendar: what the grid draws and what the month header steps through. */
data class CalendarMonth(val year: Int, val month: Int) : Comparable<CalendarMonth> {
    init {
        require(month in 1..12) { "month out of range: $month" }
    }

    val daysInMonth: Int get() = daysInMonth(year, month)

    /** Cells before the 1st, so the grid starts on a Monday. */
    val leadingBlanks: Int get() = CalendarDay(year, month, 1).weekdayIndex

    /** Every day of the month, in order. */
    fun days(): List<CalendarDay> = (1..daysInMonth).map { CalendarDay(year, month, it) }

    /** `December 2026` — the header. */
    val label: String get() = "${MonthNames[month - 1]} $year"

    /** `Dec 2026` — the same month inline, where the full name would push a caption onto two lines. */
    val shortLabel: String get() = "${monthShort(month)} $year"

    fun previous(): CalendarMonth =
        if (month == 1) CalendarMonth(year - 1, 12) else CalendarMonth(year, month - 1)

    fun next(): CalendarMonth =
        if (month == 12) CalendarMonth(year + 1, 1) else CalendarMonth(year, month + 1)

    /**
     * This month moved [months] forward, or back when negative.
     *
     * Goals and plans are written as "N months from now", so the arithmetic belongs here rather than
     * in whichever screen happens to need it.
     */
    fun plusMonths(months: Int): CalendarMonth {
        val index = year * 12 + (month - 1) + months
        return CalendarMonth(index / 12, index % 12 + 1)
    }

    /**
     * Whole months from this one to [other]: `6` for Dec 2026 → Jun 2027, negative when [other] is
     * earlier. Same month is 0, which is what "due this month" should compute as.
     */
    fun monthsUntil(other: CalendarMonth): Int =
        (other.year * 12 + other.month) - (year * 12 + month)

    operator fun contains(day: CalendarDay): Boolean = day.year == year && day.month == month

    override fun compareTo(other: CalendarMonth): Int = compareValuesBy(this, other, { it.year }, { it.month })

    companion object {
        /** The month a day falls in. */
        fun of(day: CalendarDay): CalendarMonth = CalendarMonth(day.year, day.month)
    }
}

/**
 * What the calendar has selected — the one piece of state the ledger, the totals and an export share.
 *
 * Normalised on construction: a range dragged backwards is the same range.
 */
sealed interface PeriodSelection {
    /** `Sun 7 Dec` — what the period is called wherever it is printed. */
    val label: String

    operator fun contains(day: CalendarDay): Boolean

    /** The first and last day the selection covers, inclusive. */
    val first: CalendarDay
    val last: CalendarDay

    /** One day, as a tap on the calendar produces. */
    data class Day(val day: CalendarDay) : PeriodSelection {
        override val label: String get() = day.label
        override fun contains(day: CalendarDay): Boolean = day == this.day
        override val first: CalendarDay get() = day
        override val last: CalendarDay get() = day
    }

    /** A dragged span, normalised so `start` is never after `end`. */
    data class Range(val start: CalendarDay, val end: CalendarDay) : PeriodSelection {
        init {
            require(start <= end) { "range start $start is after $end" }
        }

        override val label: String
            get() = when {
                start == end -> start.label
                start.month == end.month && start.year == end.year ->
                    "${monthShort(start.month)} ${start.day} – ${end.day}"

                else -> "${start.day} ${monthShort(start.month)} – ${end.day} ${monthShort(end.month)}"
            }

        override fun contains(day: CalendarDay): Boolean = day >= start && day <= end
        override val first: CalendarDay get() = start
        override val last: CalendarDay get() = end

        companion object {
            /** Builds a range from the two days a drag started and ended on, in either order. */
            fun of(a: CalendarDay, b: CalendarDay): Range = if (a <= b) Range(a, b) else Range(b, a)
        }
    }

    /** A whole month, for a header caption or a month-scoped export. */
    data class Month(val month: CalendarMonth) : PeriodSelection {
        override val label: String get() = month.label
        override fun contains(day: CalendarDay): Boolean = day in month
        override val first: CalendarDay get() = CalendarDay(month.year, month.month, 1)
        override val last: CalendarDay get() = CalendarDay(month.year, month.month, month.daysInMonth)
    }
}

/** The date the fixtures are written against: Sunday 13 December 2026. */
val sampleToday = CalendarDay(2026, 12, 13)

/** The month the fixtures are written against — what a plan counts months forward from. */
val sampleMonth: CalendarMonth = CalendarMonth.of(sampleToday)

// region date math

private val MonthNames = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)

private val WeekdayShort = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

/** `Mon` … `Sun` for a weekday index, shared by date labels and weekday spend buckets. */
internal fun weekdayLabel(index: Int): String = WeekdayShort[index]

/** `December 2026` → `December`; index by month number, guarded for out-of-range arithmetic. */
internal fun monthName(month: Int): String = MonthNames[(month - 1).coerceIn(0, 11)]

/** `Dec` — for a period label that has to fit on one line. */
internal fun monthShort(month: Int): String = monthName(month).take(3)

internal fun isLeapYear(year: Int): Boolean = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)

internal fun daysInMonth(year: Int, month: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if (isLeapYear(year)) 29 else 28
    else -> error("month out of range: $month")
}

/**
 * Days since 1970-01-01 (Howard Hinnant's `days_from_civil`), so weekday arithmetic needs no library.
 *
 * 1970-01-01 was a Thursday, which is why [CalendarDay.weekdayIndex] adds three before taking the
 * remainder: Monday is the first day of the week here, not Sunday.
 */
private fun daysFromCivil(year: Int, month: Int, day: Int): Int {
    val y = if (month <= 2) year - 1 else year
    val era = (if (y >= 0) y else y - 399) / 400
    val yearOfEra = y - era * 400
    val dayOfYear = (153 * (month + (if (month > 2) -3 else 9)) + 2) / 5 + day - 1
    val dayOfEra = yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfYear
    return era * 146_097 + dayOfEra - 719_468
}

/** The inverse of [daysFromCivil] (`civil_from_days`), so [CalendarDay.plusDays] needs no library. */
private fun civilFromDays(days: Int): Triple<Int, Int, Int> {
    val z = days + 719_468
    val era = (if (z >= 0) z else z - 146_096) / 146_097
    val dayOfEra = z - era * 146_097
    val yearOfEra = (dayOfEra - dayOfEra / 1_460 + dayOfEra / 36_524 - dayOfEra / 146_096) / 365
    val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
    val monthIndex = (5 * dayOfYear + 2) / 153
    val day = dayOfYear - (153 * monthIndex + 2) / 5 + 1
    val month = if (monthIndex < 10) monthIndex + 3 else monthIndex - 9
    return Triple(if (month <= 2) yearOfEra + era * 400 + 1 else yearOfEra + era * 400, month, day)
}

// endregion

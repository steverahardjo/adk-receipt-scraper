package sjrah.saku.domain

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * One reading in the net-worth history.
 *
 * [label] is the axis tick — short enough to sit under a chart point (`Mon`, `Mar`); [caption] is what
 * the scrub readout prints instead (`Mon 7 Dec`, `Mar 2026`). Keeping both here means the chart and
 * its readout never format dates from scratch.
 */
data class NetWorthPoint(
    val label: String,
    val caption: String,
    val cents: Int,
)

/** The windows the Home hero pages through: the current week, and everything tracked since then. */
enum class NetWorthRange(val label: String) {
    Week("This week"),
    SinceStart("Since start"),
}

/**
 * The net-worth history Home charts behind its stat grid. All money is in whole cents.
 *
 * Both windows end on the same reading, so the hero figure and the last point of either chart agree
 * by construction rather than by fixture discipline.
 */
data class NetWorthTrend(
    val week: List<NetWorthPoint>,
    val sinceStart: List<NetWorthPoint>,
) {
    /** The series one range plots, left to right. */
    fun series(range: NetWorthRange): List<NetWorthPoint> = when (range) {
        NetWorthRange.Week -> week
        NetWorthRange.SinceStart -> sinceStart
    }

    /** The latest reading — the figure the hero prints, whichever range is charted. */
    val currentCents: Int
        get() = week.lastOrNull()?.cents ?: 0

    /** How much net worth moved across the range: last reading minus first. */
    fun changeCents(range: NetWorthRange): Int {
        val points = series(range)
        if (points.size < 2) return 0
        return points.last().cents - points.first().cents
    }

    /** The same move as a percentage of where the range started. */
    fun changePercent(range: NetWorthRange): Float {
        val points = series(range)
        val start = points.firstOrNull()?.cents ?: return 0f
        if (start == 0 || points.size < 2) return 0f
        return (points.last().cents - start) * 100f / start
    }

    fun lowCents(range: NetWorthRange): Int = series(range).minOfOrNull { it.cents } ?: 0

    fun highCents(range: NetWorthRange): Int = series(range).maxOfOrNull { it.cents } ?: 0

    /** `+$410.00` / `-$96.40` — the range's move, signed, ready for a mono label. */
    fun changeLabel(range: NetWorthRange, currency: SakuCurrency): String {
        val change = changeCents(range)
        return if (change > 0) {
            "+${formatMoney(change, currency)}"
        } else {
            formatMoney(change, currency)
        }
    }

    /** `+1.0% 7d` / `-19.3% 7d` — the range's move as a percentage, with its window spelled out. */
    fun changePercentLabel(range: NetWorthRange): String {
        val tenths = (changePercent(range) * 10).roundToInt()
        val sign = if (tenths >= 0) "+" else ""
        val window = when (range) {
            NetWorthRange.Week -> "7d"
            NetWorthRange.SinceStart -> "since start"
        }
        return "$sign${tenths / 10}.${abs(tenths % 10)}% $window"
    }
}

/**
 * Fixture history for the Home hero: the current week and the year so far.
 *
 * Sample data: this is where a real net-worth repository will plug in, so the screen maps these
 * points rather than carrying its own figures.
 */
val sampleNetWorth = NetWorthTrend(
    week = listOf(
        NetWorthPoint("Mon", "Mon 7 Dec", 4_244_000),
        NetWorthPoint("Tue", "Tue 8 Dec", 4_268_500),
        NetWorthPoint("Wed", "Wed 9 Dec", 4_251_200),
        NetWorthPoint("Thu", "Thu 10 Dec", 4_290_000),
        NetWorthPoint("Fri", "Fri 11 Dec", 4_302_400),
        NetWorthPoint("Sat", "Sat 12 Dec", 4_267_000),
        NetWorthPoint("Sun", "Sun 13 Dec", 4_285_000),
    ),
    sinceStart = listOf(
        NetWorthPoint("Jan", "January 2026", 3_051_000),
        NetWorthPoint("Feb", "February 2026", 3_142_000),
        NetWorthPoint("Mar", "March 2026", 3_298_500),
        NetWorthPoint("Apr", "April 2026", 3_264_000),
        NetWorthPoint("May", "May 2026", 3_410_000),
        NetWorthPoint("Jun", "June 2026", 3_586_400),
        NetWorthPoint("Jul", "July 2026", 3_540_200),
        NetWorthPoint("Aug", "August 2026", 3_731_000),
        NetWorthPoint("Sep", "September 2026", 3_902_600),
        NetWorthPoint("Oct", "October 2026", 3_968_000),
        NetWorthPoint("Nov", "November 2026", 4_126_400),
        NetWorthPoint("Dec", "December 2026", 4_285_000),
    ),
)

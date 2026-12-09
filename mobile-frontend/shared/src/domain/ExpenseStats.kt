package sjrah.saku.domain

/** One merchant's slice of a period's spend. */
data class MerchantSpend(
    val merchant: String,
    /** The pocket most of this merchant's money went to; a merchant can be filed under two. */
    val pocket: String,
    val count: Int,
    val cents: Int,
    val share: Float,
)

/** One pocket's slice of a period's spend. */
data class CategorySpend(
    val pocket: String,
    val cents: Int,
    val share: Float,
)

/**
 * What "where did the money go" means for one period: totals, the days they happened on, and the two
 * rankings the stats sheet prints.
 *
 * Spend only. Income and transfers are in the ledger but not in here — a month's stats describe what
 * left, and a transfer between your own pockets never left.
 */
data class ExpenseStats(
    val selection: PeriodSelection,
    /** Spend over the selection, positive cents. */
    val totalCents: Int,
    /** Days in the selection that had at least one spend; a day with no row is not a zero day. */
    val dayCount: Int,
    val averagePerDayCents: Int,
    /** The day that took the most, or `null` for a period with no spending. */
    val biggestDay: DaySpend?,
    /** Pockets, biggest first. */
    val categories: List<CategorySpend>,
    /** Merchants, biggest first. */
    val merchants: List<MerchantSpend>,
    /** Spend per weekday, `Mon`…, or empty when the period has no spending to bucket. */
    val byWeekday: List<ChartPoint>,
)

/**
 * Ranks a period's spending for the stats sheet.
 *
 * Ordering rules are the whole point of this function, so they are stated once here:
 * merchants and pockets sort by amount, then by how often, then by name, so two equal totals never
 * arrive in an arbitrary order; the biggest day breaks ties towards the earlier date.
 */
fun TransactionLedger.expenseStats(selection: PeriodSelection): ExpenseStats {
    val spends = inPeriod(selection).filter { it.isSpend }
    val total = -spends.sumOf { it.amountCents }
    if (spends.isEmpty()) {
        return ExpenseStats(
            selection = selection,
            totalCents = 0,
            dayCount = 0,
            averagePerDayCents = 0,
            biggestDay = null,
            categories = emptyList(),
            merchants = emptyList(),
            byWeekday = emptyList(),
        )
    }

    val spendDays = days(selection).filter { it.spentCents > 0 }
    val biggestDay = spendDays.minWithOrNull(
        compareByDescending<DaySpend> { it.spentCents }.thenBy { it.day },
    )

    val categories = spends
        .groupBy { it.pocket }
        .map { (pocket, rows) ->
            val cents = -rows.sumOf { it.amountCents }
            CategorySpend(pocket = pocket, cents = cents, share = cents.toFloat() / total)
        }
        .sortedWith(compareByDescending<CategorySpend> { it.cents }.thenBy { it.pocket })

    val merchants = spends
        .groupBy { it.merchant }
        .map { (merchant, rows) ->
            val cents = -rows.sumOf { it.amountCents }
            val pocket = rows
                .groupBy { it.pocket }
                .maxWithOrNull(compareBy<Map.Entry<String, List<Transaction>>> { entry ->
                    -entry.value.sumOf { it.amountCents }
                }.thenBy { it.key })
                ?.key
                .orEmpty()
            MerchantSpend(
                merchant = merchant,
                pocket = pocket,
                count = rows.size,
                cents = cents,
                share = cents.toFloat() / total,
            )
        }
        .sortedWith(
            compareByDescending<MerchantSpend> { it.cents }
                .thenByDescending { it.count }
                .thenBy { it.merchant },
        )

    val weekdaySpend = IntArray(7)
    spends.forEach { row ->
        weekdaySpend[row.date.weekdayIndex] += -row.amountCents
    }
    val byWeekday = WeekdayLabels.mapIndexed { index, label ->
        ChartPoint(label, weekdaySpend[index] / 100f)
    }

    return ExpenseStats(
        selection = selection,
        totalCents = total,
        dayCount = spendDays.size,
        averagePerDayCents = total / spendDays.size,
        biggestDay = biggestDay,
        categories = categories,
        merchants = merchants,
        byWeekday = byWeekday,
    )
}

private val WeekdayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

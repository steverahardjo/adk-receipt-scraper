package sjrah.saku.domain

/** The period chips: a single month, or the whole quarter. */
enum class BudgetPeriod(val label: String) {
    December("December"),
    November("November"),
    Q4("Q4 2026"),
}

/** A category's share of the period's spend, as a percentage that sums to 100. */
data class CategoryShare(val label: String, val percent: Float)

/**
 * One pocket's cap for a period.
 *
 * [id] rather than [name] keys user edits: the display name is presentation, and a rename must not
 * silently drop a cap the user set.
 */
data class PocketBudget(
    val id: String,
    val name: String,
    val spentCents: Int,
    val capCents: Int,
)

/** One labelled point on a chart series; `value` is in whatever unit the chart plots. */
data class ChartPoint(val label: String, val value: Float)

/**
 * Everything one period of the budget screen shows. All money is in whole cents.
 *
 * The shape is what the domain layer will hand over once a real backend exists: a period snapshot
 * (spend, cap, velocity, trend, category shares) plus the per-pocket caps the user can edit.
 */
data class BudgetSnapshot(
    val period: BudgetPeriod,
    val spentCents: Int,
    val capCents: Int,
    val deltaLabel: String,
    val deltaPositive: Boolean,
    val averagePerDayCents: Int,
    val dailySpend: List<ChartPoint>,
    val trend: List<ChartPoint>,
    val trendLabel: String,
    val trendPositive: Boolean,
    val categories: List<CategoryShare>,
    val pockets: List<PocketBudget>,
) {
    /** Compact total for the donut hole: `$2.2k`, `$6.6k`. */
    fun spentShort(currency: SakuCurrency): String =
        if (spentCents >= 100_000 && currency.decimals > 0) {
            "${currency.prefix}${formatThousandsCompact(spentCents)}k"
        } else {
            formatMoney(spentCents, currency, compact = true)
        }
}

/**
 * Fixture figures for the budget screen, keyed by period.
 *
 * Sample data: this is where the domain layer will plug in, so nothing else in the UI should carry
 * its own copy of these numbers.
 */
fun sampleBudget(period: BudgetPeriod): BudgetSnapshot = when (period) {
    BudgetPeriod.December -> BudgetSnapshot(
        period = period,
        spentCents = 221_000,
        capCents = 300_000,
        deltaLabel = "-14% vs avg",
        deltaPositive = true,
        averagePerDayCents = 7_300,
        dailySpend = listOf(
            ChartPoint("M", 40f),
            ChartPoint("T", 56f),
            ChartPoint("W", 32f),
            ChartPoint("T", 64f),
            ChartPoint("F", 48f),
            ChartPoint("S", 80f),
            ChartPoint("S", 24f),
        ),
        trend = listOf(
            ChartPoint("Jul", 2290f),
            ChartPoint("Aug", 2180f),
            ChartPoint("Sep", 2420f),
            ChartPoint("Oct", 2050f),
            ChartPoint("Nov", 2180f),
            ChartPoint("Dec", 2210f),
        ),
        trendLabel = "-8.2% Jul–Dec",
        trendPositive = true,
        categories = listOf(
            CategoryShare("Groceries", 42f),
            CategoryShare("Dining", 30f),
            CategoryShare("Transport", 18f),
            CategoryShare("Subs", 10f),
        ),
        pockets = listOf(
            PocketBudget("dining", "Dining & coffee", spentCents = 41_250, capCents = 50_000),
            PocketBudget("groceries", "Groceries", spentCents = 58_420, capCents = 75_000),
            PocketBudget("transport", "Transport & fuel", spentCents = 24_500, capCents = 40_000),
            PocketBudget("subscriptions", "Subscriptions", spentCents = 14_800, capCents = 15_000),
        ),
    )

    BudgetPeriod.November -> BudgetSnapshot(
        period = period,
        spentCents = 218_000,
        capCents = 300_000,
        deltaLabel = "-3% vs avg",
        deltaPositive = true,
        averagePerDayCents = 7_300,
        dailySpend = listOf(
            ChartPoint("M", 72f),
            ChartPoint("T", 48f),
            ChartPoint("W", 88f),
            ChartPoint("T", 36f),
            ChartPoint("F", 64f),
            ChartPoint("S", 56f),
            ChartPoint("S", 40f),
        ),
        trend = listOf(
            ChartPoint("Jun", 2380f),
            ChartPoint("Jul", 2290f),
            ChartPoint("Aug", 2180f),
            ChartPoint("Sep", 2420f),
            ChartPoint("Oct", 2050f),
            ChartPoint("Nov", 2180f),
        ),
        trendLabel = "-8.4% Jun–Nov",
        trendPositive = true,
        categories = listOf(
            CategoryShare("Groceries", 38f),
            CategoryShare("Dining", 27f),
            CategoryShare("Transport", 21f),
            CategoryShare("Subs", 14f),
        ),
        pockets = listOf(
            PocketBudget("dining", "Dining & coffee", spentCents = 46_300, capCents = 50_000),
            PocketBudget("groceries", "Groceries", spentCents = 61_800, capCents = 75_000),
            PocketBudget("transport", "Transport & fuel", spentCents = 31_400, capCents = 40_000),
            PocketBudget("subscriptions", "Subscriptions", spentCents = 14_200, capCents = 15_000),
        ),
    )

    BudgetPeriod.Q4 -> BudgetSnapshot(
        period = period,
        spentCents = 660_000,
        capCents = 900_000,
        deltaLabel = "+2.1% vs Q3",
        deltaPositive = false,
        averagePerDayCents = 7_200,
        dailySpend = listOf(
            ChartPoint("Oct 1", 64f),
            ChartPoint("Nov 1", 72f),
            ChartPoint("Dec 1", 58f),
            ChartPoint("Dec 8", 84f),
            ChartPoint("Dec 15", 66f),
            ChartPoint("Dec 22", 92f),
            ChartPoint("Dec 31", 48f),
        ),
        trend = listOf(
            ChartPoint("Q1", 6980f),
            ChartPoint("Q2", 6720f),
            ChartPoint("Q3", 6460f),
            ChartPoint("Q4", 6600f),
        ),
        trendLabel = "+2.1% Q3–Q4",
        trendPositive = false,
        categories = listOf(
            CategoryShare("Groceries", 40f),
            CategoryShare("Dining", 29f),
            CategoryShare("Transport", 19f),
            CategoryShare("Subs", 12f),
        ),
        pockets = listOf(
            PocketBudget("dining", "Dining & coffee", spentCents = 133_200, capCents = 150_000),
            PocketBudget("groceries", "Groceries", spentCents = 189_600, capCents = 225_000),
            PocketBudget("transport", "Transport & fuel", spentCents = 96_800, capCents = 120_000),
            PocketBudget("subscriptions", "Subscriptions", spentCents = 44_100, capCents = 45_000),
        ),
    )
}

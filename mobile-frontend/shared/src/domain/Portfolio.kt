package sjrah.saku.domain

/**
 * Which side of the vault a holding sits on.
 *
 * The Funds switch is this enum and nothing else: two entries, each carrying its own total, and the
 * kinds that belong to it rendered as groups inside the selected lane.
 */
enum class Liquidity(val label: String) {
    Liquid("Liquid"),
    Illiquid("Illiquid"),
}

/**
 * One kind of holding. Declaration order is presentation order inside a lane, so the vault prints
 * the same way every time rather than in whatever order a repository returned.
 */
enum class AssetKind(val label: String, val liquidity: Liquidity) {
    Debit("Debit", Liquidity.Liquid),
    Credit("Credit", Liquidity.Liquid),
    EWallet("E-wallet", Liquidity.Liquid),
    Property("Property", Liquidity.Illiquid),
    Vehicle("Vehicle", Liquidity.Illiquid),
    Metal("Gold", Liquidity.Illiquid),
    Equity("Stock", Liquidity.Illiquid),
    Fund("Index", Liquidity.Illiquid),
}

/**
 * One holding. All money is in whole cents.
 *
 * [amountCents] is signed: a credit card carries what is owed as a negative figure, so liquid totals
 * are net of card debt and the hero number never overstates the position.
 */
data class Asset(
    val id: String,
    val kind: AssetKind,
    val name: String,
    val institution: String,
    /** Masked account tail — `••••4821`. Empty for holdings that have no account number. */
    val mask: String,
    val amountCents: Int,
    /** `+8.6%` / `Owed` — the mono caption under or beside the figure. */
    val deltaLabel: String = "",
    val deltaPositive: Boolean = true,
) {
    /** A holding the user owes rather than holds. */
    val isOwed: Boolean get() = amountCents < 0

    /** What the vault row prints: signed, so an owed card never reads as an asset. */
    fun amountLabel(currency: SakuCurrency): String = formatMoney(amountCents, currency)

    /** `Everyday debit · ••••4821` — the holding's meta line, blank parts left out. */
    val metaLabel: String
        get() = listOf(institution, mask).filter { it.isNotBlank() }.joinToString(" \u00B7 ")
}

/**
 * Where a goal's money comes from: an earmarked holding, or a monthly sweep with no holding behind
 * it ([assetId] is null).
 */
data class GoalFunding(
    val assetId: String?,
    val label: String,
    val amountCents: Int,
)

/**
 * How often money is put aside for a goal.
 *
 * [perMonth] is the only number the pace arithmetic needs: it turns a month budget into ticks, so a
 * weekly goal on 12 months knows it has 52 taps at it rather than pretending a month is a month.
 */
enum class GoalCadence(val label: String, val unit: String, val perYear: Int, val perMonth: Float) {
    Weekly("Every week", "wk", 52, 52f / 12f),
    Biweekly("Every 2 weeks", "2wk", 26, 26f / 12f),
    Monthly("Every month", "mo", 12, 1f),
    Once("One time", "once", 1, 1f),
}

/**
 * What the money is for once the goal matures: kept as a holding, moved into a pocket, or paid out.
 *
 * Stored rather than asked at maturity: a goal is a promise about a future balance, and the promise
 * includes where the balance ends up.
 */
enum class GoalRelease(val label: String) {
    Keep("Keep as holding"),
    Pocket("Move to pocket"),
    Payout("Pay out"),
}

/**
 * A savings target the portfolio is funding.
 *
 * Funded money is the sum of [funding] rows, not a running balance the UI keeps: a goal cannot claim
 * more than the rows that fund it, and an unfunded goal reads as 0% rather than as an empty promise.
 * [contributionCents] is the *plan* and never a balance — a goal with a perfect plan can still be at
 * 0% funded, and the two are printed apart so neither can stand in for the other.
 */
data class Goal(
    val id: String,
    val title: String,
    val targetCents: Int,
    /** The month it matures in; `null` is an open-ended target with no deadline to miss. */
    val due: CalendarMonth? = null,
    val cadence: GoalCadence = GoalCadence.Monthly,
    /** What is put aside each [cadence] tick. 0 means "no plan yet", not "free". */
    val contributionCents: Int = 0,
    val release: GoalRelease = GoalRelease.Keep,
    val funding: List<GoalFunding> = emptyList(),
) {
    val fundedCents: Int get() = funding.sumOf { it.amountCents }

    val remainingCents: Int get() = (targetCents - fundedCents).coerceAtLeast(0)

    /** 0f..1f, clamped: an over-funded goal renders full, never past the end of the track. */
    val progress: Float
        get() = if (targetCents <= 0) 0f else (fundedCents.toFloat() / targetCents).coerceIn(0f, 1f)

    /** `$12,000.00 of $40,000.00` — the pair the goal card and the lane header print. */
    fun fundingLabel(currency: SakuCurrency): String =
        "${formatMoney(fundedCents, currency, compact = true)} of " +
            "${formatMoney(targetCents, currency, compact = true)}"

    /** `Jun 2027`, or `No date` for a goal that is about the amount rather than the deadline. */
    val dueLabel: String get() = due?.shortLabel ?: "No date"

    /** True once the due month is behind [today]; a goal can mature without being funded. */
    fun isMatured(today: CalendarMonth): Boolean = due != null && today > due

    /**
     * How many taps at the target are left from [today] to [due].
     *
     * At least one: a goal due this month, or one whose month has already passed, needs the whole
     * remainder at the next tick rather than an infinite number of them.
     */
    fun ticksLeft(today: CalendarMonth): Int {
        val months = due?.let { today.monthsUntil(it) } ?: return 1
        if (months <= 0) return 1
        return (months * cadence.perMonth).toInt().coerceAtLeast(1)
    }

    /**
     * What each tick has to carry to land on the due month, rounded up so the plan never undershoots.
     *
     * A goal with no deadline has no answer — null, not zero: "unset" and "nothing needed" are
     * different statements and the readout must be able to tell them apart.
     */
    fun requiredPerTickCents(today: CalendarMonth): Int? {
        val deadline = due ?: return null
        if (remainingCents == 0) return 0
        if (deadline <= today && remainingCents > 0) return remainingCents
        val ticks = ticksLeft(today)
        return (remainingCents + ticks - 1) / ticks
    }

    /**
     * The month this plan actually lands in, or null when there is no plan (contribution 0).
     *
     * A fully funded goal lands today: there is nothing left to wait for, whatever the cadence says.
     */
    fun projectedMonth(today: CalendarMonth): CalendarMonth? {
        if (remainingCents == 0) return today
        if (contributionCents <= 0) return null
        val ticks = (remainingCents + contributionCents - 1) / contributionCents
        val months = kotlin.math.ceil(ticks / cadence.perMonth).toInt().coerceAtLeast(1)
        return today.plusMonths(months)
    }

    /**
     * The card's verdict: `on pace`, `3 mo late`, `no plan`, `funded`, `no date`.
     *
     * `on pace` is the only phrase that may be read as good news, so it is only said when a plan
     * exists and its projection lands on or before the deadline.
     */
    fun paceLabel(today: CalendarMonth): String {
        if (targetCents <= 0) return "unset"
        if (remainingCents == 0) return "funded"
        val deadline = due ?: return "no date"
        val projected = projectedMonth(today) ?: return "no plan"
        val late = deadline.monthsUntil(projected)
        return if (late > 0) "$late mo late" else "on pace"
    }

    /** `$4,700/mo` — the plan in the card's own mono register; empty when there is no plan. */
    fun planLabel(currency: SakuCurrency): String =
        if (contributionCents <= 0) {
            ""
        } else {
            "${formatMoney(contributionCents, currency, compact = true)}/${cadence.unit}"
        }
}

/**
 * The masked tail a holding row prints: `4821` and `••••4821` both become `••••4821`.
 *
 * Digits only, last four — a user typing `**** 4821` or pasting `••••4821` is describing the same
 * account, and a mask that keeps whatever it was handed prints three different ways for one card.
 * An input with no digits at all is no mask, not a row of bullets with nothing behind it.
 */
fun formatMask(raw: String): String {
    val digits = raw.filter { it.isDigit() }.takeLast(4)
    return if (digits.isEmpty()) "" else "\u2022\u2022\u2022\u2022$digits"
}

/** One kind and everything held under it, subtotalled once so a header never sums on its own. */
data class AssetGroup(
    val kind: AssetKind,
    val subtotalCents: Int,
    val assets: List<Asset>,
)

/**
 * The vault: every holding plus the goals fed from them.
 *
 * The shape is what a real portfolio repository will hand over once one exists — a snapshot, not a
 * mutable account — so the Funds and Home screens map it instead of carrying figures of their own.
 */
data class PortfolioSnapshot(
    val assets: List<Asset>,
    val goals: List<Goal> = emptyList(),
) {
    /** Everything held on one side, net of anything owed on it. */
    fun total(liquidity: Liquidity): Int =
        assets.filter { it.kind.liquidity == liquidity }.sumOf { it.amountCents }

    /** How many holdings the lane's dropdown summary counts. */
    fun count(liquidity: Liquidity): Int = assets.count { it.kind.liquidity == liquidity }

    /**
     * The lane's holdings grouped by kind, in declaration order, with empty kinds left out — a lane
     * with no gold does not print a Gold heading.
     */
    fun groups(liquidity: Liquidity): List<AssetGroup> =
        AssetKind.entries
            .filter { it.liquidity == liquidity }
            .mapNotNull { kind ->
                val held = assets.filter { it.kind == kind }
                if (held.isEmpty()) {
                    null
                } else {
                    AssetGroup(kind = kind, subtotalCents = held.sumOf { it.amountCents }, assets = held)
                }
            }

    val liquidCents: Int get() = total(Liquidity.Liquid)

    val illiquidCents: Int get() = total(Liquidity.Illiquid)

    val netWorthCents: Int get() = liquidCents + illiquidCents

    /** How much of net worth sits on one side, 0f..1f — the stratified bar's shares. */
    fun share(liquidity: Liquidity): Float {
        val worth = netWorthCents
        return if (worth == 0) 0f else total(liquidity).toFloat() / worth
    }

    /** How much of net worth one kind accounts for, 0f..1f — the "Where it sits" rails. */
    fun share(kind: AssetKind): Float {
        val worth = netWorthCents
        return if (worth == 0) 0f else totalOf(kind).toFloat() / worth
    }

    fun totalOf(kind: AssetKind): Int = assets.filter { it.kind == kind }.sumOf { it.amountCents }

    val goalsFundedCents: Int get() = goals.sumOf { it.fundedCents }

    val goalsTargetCents: Int get() = goals.sumOf { it.targetCents }

    /** Progress across every goal, 0f..1f; goals share one track on the illiquid lane header. */
    val goalsProgress: Float
        get() = if (goalsTargetCents == 0) 0f else goalsFundedCents.toFloat() / goalsTargetCents

    /** `$18,400 of $60,000` — the goals group header. */
    fun goalsLabel(currency: SakuCurrency): String =
        "${formatMoney(goalsFundedCents, currency, compact = true)} of " +
            "${formatMoney(goalsTargetCents, currency, compact = true)} funded"

    fun asset(id: String): Asset? = assets.firstOrNull { it.id == id }

    /**
     * A free id for a holding called [name]: `gold`, then `gold-2`, `gold-3`.
     *
     * Ids are the only stable handle the vault has on a holding, so two "Gold" rows must not collide
     * into one — a list that quietly merges is worse than one that shows a suffix.
     */
    fun nextId(name: String): String = freeId(name, assets.map { it.id }, fallback = "holding")

    /**
     * A free id for a goal called [title].
     *
     * Goals and holdings keep separate id spaces: a goal called "Car" and a car holding are two
     * different things, and one must not push the other's suffix along.
     */
    fun nextGoalId(title: String): String = freeId(title, goals.map { it.id }, fallback = "goal")

    /** The funding rows behind one goal, resolved to the holdings they earmark. */
    fun fundingAssets(goal: Goal): List<Asset> =
        goal.funding.mapNotNull { row -> row.assetId?.let(::asset) }
}

/**
 * The vault with [asset] added — or replacing the holding that already carries its id.
 *
 * One operator for both because the vault is a snapshot: an edit is "add the same id again", and a
 * second meaning for the same operation would need a second list to keep in step.
 */
operator fun PortfolioSnapshot.plus(asset: Asset): PortfolioSnapshot = copy(
    assets = assets.upsertById(asset) { it.id },
)

/**
 * The vault with [goal] added — or replacing the goal that already carries its id.
 *
 * Same operator shape as a holding, for the same reason: the form is done with a snapshot, and
 * "save" is handing the snapshot back with the goal in it.
 */
operator fun PortfolioSnapshot.plus(goal: Goal): PortfolioSnapshot = copy(
    goals = goals.upsertById(goal) { it.id },
)

/** [item] replaces the row with the same id, or joins the end when no row has it yet. */
internal fun <T> List<T>.upsertById(item: T, id: (T) -> String): List<T> {
    val key = id(item)
    return if (any { id(it) == key }) {
        map { if (id(it) == key) item else it }
    } else {
        this + item
    }
}

/** [item] replaces the row with the same id; a missing id is a no-op rather than an insert. */
internal fun <T> List<T>.replaceById(item: T, id: (T) -> String): List<T> {
    val key = id(item)
    return map { if (id(it) == key) item else it }
}

/** `gold` from "Gold", then `gold-2`, `gold-3` — the suffix is the only thing that keeps ids unique. */
internal fun freeId(name: String, taken: List<String>, fallback: String): String {
    val base = name.lowercase().filter { it.isLetterOrDigit() }.ifEmpty { fallback }
    if (base !in taken) return base
    var suffix = 2
    while ("$base-$suffix" in taken) suffix++
    return "$base-$suffix"
}

/**
 * Fixture vault for the Funds page and the Home tiers.
 *
 * The totals are chosen, not observed: liquid is $14,250.00 net of the card, and illiquid lands on
 * $28,600.00 so net worth is $42,850.00 — the last reading in [sampleNetWorth]. The hero figure and
 * the trend chart therefore agree by construction, which `PortfolioTest` holds in place.
 */
val samplePortfolio = PortfolioSnapshot(
    assets = listOf(
        Asset(
            id = "jago",
            kind = AssetKind.Debit,
            name = "Bank Jago",
            institution = "Everyday debit",
            mask = "••••4821",
            amountCents = 185_000,
            deltaLabel = "+2.1% 30d",
        ),
        Asset(
            id = "bca",
            kind = AssetKind.Debit,
            name = "BCA Savings",
            institution = "Runway savings",
            mask = "••••7732",
            amountCents = 1_240_000,
            deltaLabel = "+4.2% APY",
        ),
        Asset(
            id = "visa",
            kind = AssetKind.Credit,
            name = "Visa Platinum",
            institution = "Statement · Dec 20",
            mask = "••••6640",
            amountCents = -42_050,
            deltaLabel = "Owed",
            deltaPositive = false,
        ),
        Asset(
            id = "gopay",
            kind = AssetKind.EWallet,
            name = "GoPay",
            institution = "Quick pay",
            mask = "••••9104",
            amountCents = 42_050,
            deltaLabel = "+$120 in",
        ),
        Asset(
            id = "house",
            kind = AssetKind.Property,
            name = "House equity",
            institution = "Down payment so far",
            mask = "",
            amountCents = 1_200_000,
            deltaLabel = "+1.8% 90d",
        ),
        Asset(
            id = "car",
            kind = AssetKind.Vehicle,
            name = "Toyota Yaris",
            institution = "2021 · 38,400 km",
            mask = "",
            amountCents = 480_000,
            deltaLabel = "-1.2% 90d",
            deltaPositive = false,
        ),
        Asset(
            id = "gold",
            kind = AssetKind.Metal,
            name = "Antam gold",
            institution = "12 g · certified",
            mask = "",
            amountCents = 120_000,
            deltaLabel = "+5.4% 90d",
        ),
        Asset(
            id = "stocks",
            kind = AssetKind.Equity,
            name = "IDX blue chips",
            institution = "BBCA · TLKM · ASII",
            mask = "",
            amountCents = 240_000,
            deltaLabel = "+6.1% 30d",
        ),
        Asset(
            id = "index",
            kind = AssetKind.Fund,
            name = "S&P 500 Core",
            institution = "0.03% ER · auto-invest",
            mask = "••••3019",
            amountCents = 820_000,
            deltaLabel = "+8.6% 30d",
        ),
    ),
    goals = listOf(
        Goal(
            id = "goal-house",
            title = "House down payment",
            targetCents = 4_000_000,
            due = CalendarMonth(2027, 6),
            cadence = GoalCadence.Monthly,
            // $2,800 short over six months is $4,667 a month; $4,700 rounds it to on pace.
            contributionCents = 470_000,
            release = GoalRelease.Keep,
            funding = listOf(
                GoalFunding(assetId = "index", label = "Index fund sweep", amountCents = 820_000),
                GoalFunding(assetId = null, label = "Swept since Mar 2026", amountCents = 380_000),
            ),
        ),
        Goal(
            id = "goal-car",
            title = "New car",
            targetCents = 2_000_000,
            due = CalendarMonth(2027, 3),
            cadence = GoalCadence.Monthly,
            // $1,360 short over three months; $400/mo lands it a month late, which the card says.
            contributionCents = 400_000,
            release = GoalRelease.Pocket,
            funding = listOf(
                GoalFunding(assetId = "gold", label = "Antam gold", amountCents = 120_000),
                GoalFunding(assetId = "stocks", label = "IDX blue chips", amountCents = 240_000),
                GoalFunding(assetId = null, label = "Swept since Jan 2026", amountCents = 280_000),
            ),
        ),
    ),
)

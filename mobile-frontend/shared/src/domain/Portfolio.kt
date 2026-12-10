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
    val amountLabel: String get() = formatUsd(amountCents)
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
 * A savings target the portfolio is funding.
 *
 * Funded money is the sum of [funding] rows, not a running balance the UI keeps: a goal cannot claim
 * more than the rows that fund it, and an unfunded goal reads as 0% rather than as an empty promise.
 */
data class Goal(
    val id: String,
    val title: String,
    val targetCents: Int,
    /** `Jun 2027` — free text, because the due date is a plan rather than a deadline to compute on. */
    val dueLabel: String,
    val funding: List<GoalFunding> = emptyList(),
) {
    val fundedCents: Int get() = funding.sumOf { it.amountCents }

    val remainingCents: Int get() = (targetCents - fundedCents).coerceAtLeast(0)

    /** 0f..1f, clamped: an over-funded goal renders full, never past the end of the track. */
    val progress: Float
        get() = if (targetCents <= 0) 0f else (fundedCents.toFloat() / targetCents).coerceIn(0f, 1f)

    /** `$12,000.00 of $40,000.00` — the pair the goal card and the lane header print. */
    val fundingLabel: String
        get() = "${formatUsd(fundedCents, compact = true)} of ${formatUsd(targetCents, compact = true)}"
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
    val goalsLabel: String
        get() = "${formatUsd(goalsFundedCents, compact = true)} of " +
            "${formatUsd(goalsTargetCents, compact = true)} funded"

    fun asset(id: String): Asset? = assets.firstOrNull { it.id == id }

    /**
     * A free id for a holding called [name]: `gold`, then `gold-2`, `gold-3`.
     *
     * Ids are the only stable handle the vault has on a holding, so two "Gold" rows must not collide
     * into one — a list that quietly merges is worse than one that shows a suffix.
     */
    fun nextId(name: String): String {
        val base = name.lowercase().filter { it.isLetterOrDigit() }.ifEmpty { "holding" }
        if (assets.none { it.id == base }) return base
        var suffix = 2
        while (assets.any { it.id == "$base-$suffix" }) suffix++
        return "$base-$suffix"
    }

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
    assets = if (assets.any { it.id == asset.id }) {
        assets.map { if (it.id == asset.id) asset else it }
    } else {
        assets + asset
    },
)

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
            dueLabel = "Jun 2027",
            funding = listOf(
                GoalFunding(assetId = "index", label = "Index fund sweep", amountCents = 820_000),
                GoalFunding(assetId = null, label = "Monthly sweep $400", amountCents = 380_000),
            ),
        ),
        Goal(
            id = "goal-car",
            title = "New car",
            targetCents = 2_000_000,
            dueLabel = "Mar 2027",
            funding = listOf(
                GoalFunding(assetId = "gold", label = "Antam gold", amountCents = 120_000),
                GoalFunding(assetId = "stocks", label = "IDX blue chips", amountCents = 240_000),
                GoalFunding(assetId = null, label = "Monthly sweep $280", amountCents = 280_000),
            ),
        ),
    ),
)

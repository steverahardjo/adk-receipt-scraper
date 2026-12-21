package sjrah.saku.domain

import kotlin.math.abs

/**
 * What a commitment is: a bill to pay, a subscription that keeps coming back, or something to attend.
 *
 * The split is not a filter: a booking is the only kind that can legitimately have no figure, and a
 * subscription is the only one that repeats by nature rather than by choice.
 */
enum class CommitmentKind(val label: String) {
    Bill("Bill"),
    Subscription("Subscription"),
    Booking("Booking"),
}

/** How a commitment comes back. [Once] is the default, so a one-off never pretends to be a series. */
enum class Repeat(val label: String) {
    Once("Once"),
    Monthly("Monthly"),
    Yearly("Yearly"),
}

/**
 * What is known about a commitment's money.
 *
 * Only what somebody *asserted* is stored — nothing here, the row that settled it, or dropped. Whether
 * an open item is merely due or already late is a question about today, so it is answered by
 * [Commitment.stateOn] rather than frozen into a fixture that would go stale at midnight.
 */
sealed interface CommitmentStatus {
    /** Nothing has settled it yet. */
    data object Open : CommitmentStatus

    /**
     * Settled — by [transactionId] when the ledger proves it, or by `null` when the user asserted it.
     * A settlement is never invented out of a matching figure; it names the row that paid it or it
     * admits it has no row.
     */
    data class Paid(val transactionId: String?) : CommitmentStatus

    /** Dropped: the flight was cancelled, the bill was waived. It is not owed and never was. */
    data object Cancelled : CommitmentStatus
}

/** What a row and its pill print, once [Commitment.stateOn] has asked today's date. */
enum class CommitmentState(val label: String) {
    Due("Due"),
    Overdue("Overdue"),
    Paid("Paid"),
    Cancelled("Cancelled"),
}

/**
 * One thing with a date: money to pay, or something to attend.
 *
 * [amountCents] is null for a booking whose price is not known yet — never 0, because 0 is a figure
 * and "not known" is not, and a total that counts an unknown price as nothing is a total that lies.
 * [proofs] reuses [Proof], so a confirmation PDF or a photographed invoice rides with the item the
 * same way a receipt rides with a transaction.
 */
data class Commitment(
    val id: String,
    val title: String,
    val kind: CommitmentKind,
    val dueDay: CalendarDay,
    /** The figure, in positive cents; `null` is "not known", which prints [amountLabel] as TBD. */
    val amountCents: Int?,
    val pocket: String,
    val repeat: Repeat = Repeat.Once,
    val status: CommitmentStatus = CommitmentStatus.Open,
    val note: String = "",
    val proofs: List<Proof> = emptyList(),
) {
    val hasAmount: Boolean get() = amountCents != null

    /** `$180.00` / `Amount TBD` — the figure the row, the sheet and the totals all print. */
    fun amountLabel(currency: SakuCurrency): String =
        amountCents?.let { formatMoney(it, currency) } ?: "Amount TBD"

    /** Still owed: due, or late. A paid or cancelled item is neither. */
    val isOpen: Boolean get() = status == CommitmentStatus.Open

    /** The pill's word on [today]: an unpaid item due before today is late, not merely due. */
    fun stateOn(today: CalendarDay): CommitmentState = when (status) {
        is CommitmentStatus.Paid -> CommitmentState.Paid
        CommitmentStatus.Cancelled -> CommitmentState.Cancelled
        CommitmentStatus.Open -> if (dueDay < today) CommitmentState.Overdue else CommitmentState.Due
    }

    /**
     * `in 5 days` / `tomorrow` / `today` / `3 days ago` — the future tense the schedule is read in.
     *
     * Days rather than a date, because the row already prints the date in its day cell; what the
     * sentence adds is how long there is left to act.
     */
    fun dueLabel(today: CalendarDay): String {
        val days = today.daysUntil(dueDay)
        return relativeDayLabel(days, abs(days), "day")
    }

    /** `Subscription · in 5 days` — the mono meta line under the title. */
    fun metaLabel(today: CalendarDay): String = "${kind.label} \u00B7 ${dueLabel(today)}"

    /**
     * The same distance, in the unit that reads at that range: days this fortnight, weeks this quarter,
     * months beyond it.
     *
     * `in 63 days` is true and tells nobody anything — a flight is thought about in weeks and a goal in
     * months. The row keeps the precise count; the sheet, which has room for a sentence, rounds.
     */
    fun dueSentence(today: CalendarDay): String {
        val days = today.daysUntil(dueDay)
        val magnitude = abs(days)
        val (count, unit) = when {
            magnitude < 14 -> magnitude to "day"
            magnitude < 60 -> ((magnitude + 3) / 7) to "week"
            else -> ((magnitude + 15) / 30) to "month"
        }
        return relativeDayLabel(days, count, unit)
    }
}

/** `today` / `tomorrow` / `yesterday` / `in N units` / `N units ago` for one signed distance. */
private fun relativeDayLabel(days: Int, count: Int, unit: String): String {
    val quantity = "$count $unit${if (count == 1) "" else "s"}"
    return when {
        days == 0 -> "today"
        days == 1 -> "tomorrow"
        days == -1 -> "yesterday"
        days > 0 -> "in $quantity"
        else -> "$quantity ago"
    }
}

/**
 * Every commitment the app knows about, with the reads a schedule needs.
 *
 * Like [PortfolioSnapshot] and [BudgetSnapshot], this is what a repository will hand over: a snapshot
 * the screens map and filter, not a mutable account. Two reads run on the way in — [settle] then
 * [expanded] — so the fixture can be written as it was entered rather than as it looks today.
 */
data class CommitmentLedger(val commitments: List<Commitment> = emptyList()) {

    /** Soonest first, then by id so two items on one day do not swap places between reads. */
    private val order = compareBy<Commitment>({ it.dueDay }, { it.id })

    /** Everything still owed on [today], whatever its date. */
    fun open(): List<Commitment> = commitments.filter { it.isOpen }.sortedWith(order)

    /**
     * What is owed from here to [days] ahead, soonest first.
     *
     * Overdue items are in it: a window that starts today would silently drop the bill that is
     * already late, which is the one row a schedule exists to show.
     */
    fun upcoming(today: CalendarDay, days: Int = 30): List<Commitment> {
        val horizon = today.plusDays(days)
        return commitments.filter { it.isDueBy(horizon) }.sortedWith(order)
    }

    private fun Commitment.isDueBy(horizon: CalendarDay): Boolean =
        isOpen && dueDay <= horizon

    /** Still owed and already past, oldest first — the most late is the most urgent. */
    fun overdue(today: CalendarDay): List<Commitment> =
        commitments.filter { it.isOpen && it.dueDay < today }.sortedWith(order)

    /**
     * What is scheduled on [day], settled rows included.
     *
     * A day's detail is a record of the day, not a to-do list: a bill paid this morning still belongs
     * to it, and the row says so through its pill.
     */
    fun on(day: CalendarDay): List<Commitment> = commitments.filter { it.dueDay == day }.sortedWith(order)

    /**
     * The days in [month] that carry something still owed — the calendar's markers.
     *
     * Open only: a paid bill inside the month is history, and a dot on it would invite a tap onto
     * nothing.
     */
    fun daysWithCommitments(month: CalendarMonth): Set<CalendarDay> =
        commitments.filter { it.isOpen && it.dueDay in month }.map { it.dueDay }.toSet()

    /** What the window costs. An unknown amount contributes nothing — it is not a $0.00 bill. */
    fun dueCents(today: CalendarDay, days: Int = 30): Int {
        val horizon = today.plusDays(days)
        var total = 0
        for (commitment in commitments) {
            if (commitment.isDueBy(horizon)) total += commitment.amountCents ?: 0
        }
        return total
    }

    /** Still owed in [month] — what Budgets adds to `spent` and what a dashboard counts. */
    fun owedIn(month: CalendarMonth): List<Commitment> =
        commitments.filter { it.isOpen && it.dueDay in month }.sortedWith(order)

    /**
     * What each pocket still owes inside [month].
     *
     * Paid and cancelled rows are left out, which is what keeps Budgets' `spent + committed` from
     * counting the same rupiah twice: a settled commitment is already in `spent`.
     */
    fun committedByPocket(month: CalendarMonth): Map<String, Int> =
        owedIn(month)
            .mapNotNull { commitment -> commitment.amountCents?.let { commitment.pocket to it } }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, amounts) -> amounts.sum() }

    /**
     * The same ledger with every repeating item rolled to the occurrence that is next due.
     *
     * A rule is stored and expanded on read: the fixture says "Netflix, every month, from Dec 4" and
     * the schedule needs the January one, because December's has been paid. Rolling is monthly on the
     * *original* day-of-month, so a 31st clamps to Feb 28 and is back on the 31st in March.
     *
     * Paid items are not rolled. December's Netflix being settled says nothing about January's — but
     * a settled row is a record of what happened, and a record that moves is not a record.
     */
    fun expanded(today: CalendarDay): CommitmentLedger = CommitmentLedger(
        commitments.map { commitment ->
            if (!commitment.isOpen || commitment.repeat == Repeat.Once || commitment.dueDay >= today) {
                commitment
            } else {
                commitment.copy(dueDay = commitment.nextOccurrence(after = today))
            }
        },
    )

    /**
     * Match open items against the ledger and hand both sides back settled.
     *
     * The rule is narrow on purpose — equal amount, same pocket, within [SETTLE_TOLERANCE_DAYS] of the
     * due day — because a settlement is a claim that this row paid this bill. One transaction pays one
     * commitment and one commitment takes one transaction, oldest due date first, so a duplicate
     * figure cannot be spent twice.
     */
    fun settle(ledger: TransactionLedger, today: CalendarDay): CommitmentLedger {
        val claimed = mutableSetOf<String>()
        val settled = mutableMapOf<String, CommitmentStatus>()
        for (commitment in commitments.filter { it.isOpen }.sortedWith(order)) {
            val match = commitment.matchIn(ledger, claimed, today) ?: continue
            claimed += match.id
            settled[commitment.id] = CommitmentStatus.Paid(match.id)
        }
        return CommitmentLedger(
            commitments.map { commitment ->
                settled[commitment.id]?.let { commitment.copy(status = it) } ?: commitment
            },
        )
    }

    /**
     * The ledger as the schedule screens read it: settled against [ledger] first, then every open
     * repeating item rolled to its next occurrence after [today].
     */
    fun settledAndExpanded(ledger: TransactionLedger, today: CalendarDay): CommitmentLedger =
        settle(ledger, today).expanded(today)

    fun commitment(id: String): Commitment? = commitments.firstOrNull { it.id == id }

    /**
     * The ledger with one commitment replaced, matched by id.
     *
     * A member rather than the `plus` operator: a sheet hands back a new status, and the screen writing
     * it down should not have to import an operator to do it.
     */
    fun updating(replacement: Commitment): CommitmentLedger = CommitmentLedger(
        commitments.replaceById(replacement) { it.id },
    )
    /**
     * A free id for a commitment called [title]: `netflix`, then `netflix-2`.
     *
     * Same shape as the vault's: an id is the only stable handle a row has, so two "Electricity"
     * bills in one year must not collide into one.
     */
    fun nextId(title: String): String =
        freeId(title, commitments.map { it.id }, fallback = "commitment")
}

/** How late a payment may be recorded and still count as having paid the bill. */
const val SETTLE_TOLERANCE_DAYS = 2

/**
 * The ledger with [commitment] added — or replacing the one that already carries its id.
 *
 * Same operator shape as the vault's, for the same reason: the form is done with a snapshot, and
 * "save" is handing the snapshot back with the item in it.
 */
operator fun CommitmentLedger.plus(commitment: Commitment): CommitmentLedger = copy(
    commitments = commitments.upsertById(commitment) { it.id },
)

/** The nearest row that could have paid [this], or null when the ledger holds no such charge. */
private fun Commitment.matchIn(
    ledger: TransactionLedger,
    claimed: Set<String>,
    today: CalendarDay,
): Transaction? {
    val amount = amountCents ?: return null
    var best: Transaction? = null
    var bestDistance = SETTLE_TOLERANCE_DAYS + 1
    for (row in ledger.transactions) {
        if (!row.isSpend || row.id in claimed || row.date > today) continue
        if (abs(row.amountCents) != amount || row.pocket != pocket) continue
        val distance = abs(dueDay.daysUntil(row.date))
        if (distance < bestDistance) {
            best = row
            bestDistance = distance
        }
    }
    return best
}

/**
 * The next occurrence strictly after [after], counted in whole periods from the original day.
 *
 * Counted from the original rather than from the previous occurrence, so a 31st clamps once and comes
 * back: Jan 31 → Feb 28 → Mar 31, not Jan 31 → Feb 28 → Mar 28.
 */
private fun Commitment.nextOccurrence(after: CalendarDay): CalendarDay {
    val step = if (repeat == Repeat.Yearly) 12 else 1
    val gap = CalendarMonth.of(dueDay).monthsUntil(CalendarMonth.of(after)).coerceAtLeast(0)
    var periods = gap / step
    var candidate = dueDay.plusMonths(periods * step)
    while (candidate <= after) {
        periods++
        candidate = dueDay.plusMonths(periods * step)
    }
    return candidate
}

/**
 * Fixture schedule for the Expenses calendar and Home's "Coming up".
 *
 * The figures are chosen so the feature can be argued with rather than admired: two subscriptions
 * that the ledger really contains (`t09`, `t11`), so [CommitmentLedger.settle] has something true to
 * find; one bill due inside the week that no row matches, which is the row a schedule exists for; one
 * booking whose price is not known and never will be until the ticket is bought; and one booking
 * already marked paid by hand, which is what a settlement without a ledger row looks like.
 */
val sampleCommitments = CommitmentLedger(
    listOf(
        Commitment(
            id = "netflix",
            title = "Netflix",
            kind = CommitmentKind.Subscription,
            dueDay = CalendarDay(2026, 12, 4),
            amountCents = 1_860,
            pocket = "Subs",
            repeat = Repeat.Monthly,
            note = "Standard · ended the ads tier",
        ),
        Commitment(
            id = "ai-research",
            title = "AI Research Pro",
            kind = CommitmentKind.Subscription,
            dueDay = CalendarDay(2026, 12, 5),
            amountCents = 2_000,
            pocket = "Subs",
            repeat = Repeat.Monthly,
            note = "Annual plan, billed monthly",
        ),
        Commitment(
            id = "electricity",
            title = "Electricity",
            kind = CommitmentKind.Bill,
            dueDay = CalendarDay(2026, 12, 18),
            amountCents = 18_000,
            pocket = "Utilities",
            note = "PLN token · 1,300 VA",
        ),
        Commitment(
            id = "flight-sin",
            title = "Flight to Singapore",
            kind = CommitmentKind.Booking,
            dueDay = CalendarDay(2027, 2, 14),
            amountCents = null,
            pocket = "Travel",
            note = "SIN \u00B7 2 pax \u00B7 09:40 departure",
            proofs = listOf(sampleBookingProof),
        ),
        Commitment(
            id = "hotel-deposit",
            title = "Hotel deposit",
            kind = CommitmentKind.Booking,
            dueDay = CalendarDay(2027, 1, 3),
            amountCents = 12_000,
            pocket = "Travel",
            // Paid by hand: the transfer left the bank and no ledger row here says so yet.
            status = CommitmentStatus.Paid(transactionId = null),
            note = "Refundable until 24h before",
        ),
    ),
)

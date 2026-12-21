package sjrah.saku.domain

/** What a row did to the balance. A transfer moves money without changing what was spent. */
enum class TransactionKind(val label: String) {
    Expense("Expense"),
    Income("Income"),
    Transfer("Transfer"),
}

/**
 * One row of the ledger.
 *
 * [date] is the reason this type exists: the calendar tints days by it, the stats rank by it, a CSV
 * starts every line with it. [amountCents] is signed — money out is negative — so a row can be summed
 * without asking which way it went.
 */
data class Transaction(
    val id: String,
    val date: CalendarDay,
    val time: String,
    val merchant: String,
    val pocket: String,
    val kind: TransactionKind,
    val amountCents: Int,
    val note: String = "",
    /** ISO 4217 code of the row's own amount. Every row today is in the base currency. */
    val currency: String = "USD",
    /** The receipts and invoices kept for this row; empty when nothing was attached. */
    val proofs: List<Proof> = emptyList(),
) {
    /** Whether this row is spending; a refund with the same sign would be income, not a spend. */
    val isSpend: Boolean get() = kind == TransactionKind.Expense && amountCents < 0

    /** `-$6.75` / `+$540.00` — the figure the row, its detail and its proof all print. */
    fun amountLabel(currency: SakuCurrency): String =
        if (amountCents > 0) {
            "+${formatMoney(amountCents, currency)}"
        } else {
            "-${formatMoney(-amountCents, currency)}"
        }
}

/**
 * One day's worth of rows, for a ledger grouped by day.
 *
 * [spentCents] is positive (`$84.20` out reads as `84.20`), because it is a magnitude the UI prints
 * with its own sign; [netCents] keeps the sign and ignores transfers, which move money without
 * spending it.
 */
data class DaySpend(val day: CalendarDay, val transactions: List<Transaction>) {
    /** Summed once when the day is built; callers read it repeatedly. */
    val spentCents: Int = -transactions.filter { it.isSpend }.sumOf { it.amountCents }

    val netCents: Int = transactions
        .filter { it.kind != TransactionKind.Transfer }
        .sumOf { it.amountCents }

    val count: Int get() = transactions.size
}

/**
 * The ledger, with the reads the Expenses page needs: what happened in a period, day by day, and the
 * two totals the cashflow cards print.
 */
data class TransactionLedger(val transactions: List<Transaction>) {

    /** Rows inside [selection], newest first. */
    fun inPeriod(selection: PeriodSelection): List<Transaction> =
        transactions
            .filter { it.date in selection }
            .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.time })

    /**
     * The selection's rows read once, with every day group and total derived from them.
     *
     * A screen showing a period asks for several of these at the same time; calling each getter
     * separately would filter and sort the same ledger once per figure.
     */
    fun period(selection: PeriodSelection): TransactionPeriod =
        TransactionPeriod(selection, inPeriod(selection))

    /** Rows grouped into days, newest day first; days with nothing in the selection are omitted. */
    fun days(selection: PeriodSelection): List<DaySpend> = inPeriod(selection).daySpends()

    /** Spend per day inside the selection, positive cents — the calendar's heat. */
    fun spentByDay(selection: PeriodSelection): Map<CalendarDay, Int> =
        inPeriod(selection).spentDayTotals()

    /** Money in over the selection. Transfers are neither income nor spending. */
    fun incomeIn(selection: PeriodSelection): Int =
        inPeriod(selection).filter { it.kind == TransactionKind.Income }.sumOf { it.amountCents }

    /** Money out over the selection, positive cents. */
    fun outflowIn(selection: PeriodSelection): Int =
        -inPeriod(selection).filter { it.isSpend }.sumOf { it.amountCents }
}

/** One period's sorted rows plus the groups and totals the screens derive from them. */
class TransactionPeriod internal constructor(
    val selection: PeriodSelection,
    val rows: List<Transaction>,
) {
    val spends: List<Transaction> = rows.filter { it.isSpend }

    /** Rows grouped into days, newest day first. */
    val days: List<DaySpend> = rows.daySpends()

    /** Spend per day, positive cents — the calendar's heat. Lazy: most period reads never need it. */
    val spentByDay: Map<CalendarDay, Int> by lazy { rows.spentDayTotals() }

    /** Money in over the period. Transfers are neither income nor spending. */
    val incomeCents: Int = rows.filter { it.kind == TransactionKind.Income }.sumOf { it.amountCents }

    /** Money out over the period, positive cents. */
    val outflowCents: Int = -spends.sumOf { it.amountCents }
}

private fun List<Transaction>.daySpends(): List<DaySpend> =
    groupBy { it.date }.map { (day, rows) -> DaySpend(day, rows) }

private fun List<Transaction>.spentDayTotals(): Map<CalendarDay, Int> =
    filter { it.isSpend }
        .groupBy { it.date }
        .mapValues { (_, rows) -> -rows.sumOf { it.amountCents } }

/**
 * Fixture ledger for the expenses page: December so far (up to [sampleToday]) plus enough of November
 * to make a month-to-month drag worth doing.
 *
 * Sample data: the domain layer will hand over a real ledger here, so the screen derives every figure
 * from these rows instead of carrying its own totals. Pockets are the four the budgets page budgets
 * for, so a category share in the stats sheet lines up with a cap in Budgets.
 */
val sampleLedger = TransactionLedger(
    listOf(
        // December — week of the 1st
        spend("t01", 2026, 12, 1, "08:15", "Blue Bottle Coffee", "Dining", 675),
        spend("t02", 2026, 12, 1, "12:40", "Gojek", "Transport", 1_850),
        spend(
            "t03", 2026, 12, 1, "19:20", "Whole Foods Market", "Groceries", 8_420,
            proofs = listOf(sampleInvoiceProof),
        ),
        spend("t04", 2026, 12, 2, "09:05", "Indomaret", "Groceries", 3_260),
        spend("t05", 2026, 12, 2, "13:10", "AI Research Pro", "Subs", 2_000, note = "Monthly"),
        spend("t06", 2026, 12, 3, "07:50", "Kopi Kenangan", "Dining", 2_480),
        spend("t07", 2026, 12, 3, "18:30", "Shell Station", "Transport", 4_610),
        spend("t08", 2026, 12, 4, "10:00", "Superindo", "Groceries", 12_750),
        spend("t09", 2026, 12, 4, "20:45", "Netflix", "Subs", 1_860),
        spend("t10", 2026, 12, 5, "11:05", "Shell Station", "Transport", 4_610),
        spend("t11", 2026, 12, 5, "14:12", "AI Research Pro", "Subs", 2_000),
        spend("t12", 2026, 12, 5, "18:40", "Whole Foods Market", "Groceries", 8_420),
        Transaction(
            id = "t13",
            date = CalendarDay(2026, 12, 6),
            time = "09:00",
            merchant = "Stripe Payroll",
            pocket = "Income",
            kind = TransactionKind.Income,
            amountCents = 540_000,
        ),
        Transaction(
            id = "t14",
            date = CalendarDay(2026, 12, 6),
            time = "12:00",
            merchant = "Transfer to BCA Savings",
            pocket = "Transfer",
            kind = TransactionKind.Transfer,
            amountCents = -40_000,
        ),
        // December — the week the fixture calls "today"
        spend("t15", 2026, 12, 7, "08:15", "Blue Bottle Coffee", "Dining", 675),
        spend("t16", 2026, 12, 7, "13:25", "Gojek", "Transport", 2_350),
        spend("t17", 2026, 12, 7, "21:10", "GoFood", "Dining", 12_750),
        spend("t18", 2026, 12, 8, "09:30", "Indomaret", "Groceries", 2_180),
        spend("t19", 2026, 12, 8, "19:05", "Bakmi GM", "Dining", 6_400),
        spend("t20", 2026, 12, 9, "08:00", "Kopi Kenangan", "Dining", 2_480),
        spend("t21", 2026, 12, 9, "17:40", "Gojek", "Transport", 3_200),
        spend("t22", 2026, 12, 10, "12:15", "Sushi Tei", "Dining", 18_400),
        spend("t23", 2026, 12, 10, "19:00", "Superindo", "Groceries", 9_650),
        spend("t24", 2026, 12, 11, "08:20", "Blue Bottle Coffee", "Dining", 675),
        spend("t25", 2026, 12, 11, "16:30", "Spotify", "Subs", 1_090),
        spend("t26", 2026, 12, 11, "22:05", "Grab", "Transport", 8_750),
        spend("t27", 2026, 12, 11, "22:40", "GoFood", "Dining", 4_500),
        spend("t28", 2026, 12, 12, "11:30", "Bakmi GM", "Dining", 3_200),
        spend("t29", 2026, 12, 12, "16:45", "Superindo", "Groceries", 5_800),
        spend(
            "t30", 2026, 12, 13, "10:10", "Blue Bottle Coffee", "Dining", 675,
            proofs = listOf(sampleReceiptProof),
        ),
        spend("t31", 2026, 12, 13, "15:20", "Gojek", "Transport", 2_100),

        // November — a previous month the calendar can reach back to
        spend("t32", 2026, 11, 28, "09:15", "Superindo", "Groceries", 7_400),
        spend("t33", 2026, 11, 28, "19:30", "GoFood", "Dining", 5_600),
        spend("t34", 2026, 11, 29, "12:00", "Shell Station", "Transport", 6_200),
        spend("t35", 2026, 11, 29, "20:10", "Netflix", "Subs", 1_860),
        spend("t36", 2026, 11, 30, "08:40", "Kopi Kenangan", "Dining", 2_480),
        spend("t37", 2026, 11, 30, "18:00", "Indomaret", "Groceries", 1_950),
    ),
)

private fun spend(
    id: String,
    year: Int,
    month: Int,
    day: Int,
    time: String,
    merchant: String,
    pocket: String,
    cents: Int,
    note: String = "",
    proofs: List<Proof> = emptyList(),
): Transaction = Transaction(
    id = id,
    date = CalendarDay(year, month, day),
    time = time,
    merchant = merchant,
    pocket = pocket,
    kind = TransactionKind.Expense,
    amountCents = -cents,
    note = note,
    proofs = proofs,
)

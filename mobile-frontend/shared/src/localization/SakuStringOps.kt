package sjrah.saku.localization

import kotlin.math.abs
import kotlin.math.roundToInt
import sjrah.saku.domain.*

/** Fills positional `%1$s` / `%1$d` placeholders in a resource template in one pass. */
fun String.fill(vararg args: Any): String {
    if (args.isEmpty() || '%' !in this) return this
    val template = this
    return buildString(template.length) {
        var index = 0
        while (index < template.length) {
            val char = template[index]
            if (char == '%' && index + 3 < template.length) {
                var cursor = index + 1
                var position = 0
                var digits = 0
                while (cursor < template.length && template[cursor] in '0'..'9') {
                    position = position * 10 + (template[cursor] - '0')
                    digits++
                    cursor++
                }
                if (digits > 0 && cursor + 1 < template.length && template[cursor] == '$' &&
                    (template[cursor + 1] == 's' || template[cursor + 1] == 'd') &&
                    position in 1..args.size
                ) {
                    append(args[position - 1].toString())
                    index = cursor + 2
                    continue
                }
            }
            append(char)
            index++
        }
    }
}

fun AppStrings.appearanceToggle(theme: String): String = appearanceToggleTemplate.fill(theme)

fun LabelStrings.liquidity(value: Liquidity): String = when (value) {
    Liquidity.Liquid -> liquidityLiquid
    Liquidity.Illiquid -> liquidityIlliquid
}

fun LabelStrings.assetKind(value: AssetKind): String = when (value) {
    AssetKind.Debit -> assetDebit
    AssetKind.Credit -> assetCredit
    AssetKind.EWallet -> assetEWallet
    AssetKind.Property -> assetProperty
    AssetKind.Vehicle -> assetVehicle
    AssetKind.Metal -> assetMetal
    AssetKind.Equity -> assetEquity
    AssetKind.Fund -> assetFund
}

fun LabelStrings.commitmentKind(value: CommitmentKind): String = when (value) {
    CommitmentKind.Bill -> commitmentBill
    CommitmentKind.Subscription -> commitmentSubscription
    CommitmentKind.Booking -> commitmentBooking
}

fun LabelStrings.repeat(value: Repeat): String = when (value) {
    Repeat.Once -> repeatOnce
    Repeat.Monthly -> repeatMonthly
    Repeat.Yearly -> repeatYearly
}

fun LabelStrings.commitmentState(value: CommitmentState): String = when (value) {
    CommitmentState.Due -> stateDue
    CommitmentState.Overdue -> stateOverdue
    CommitmentState.Paid -> statePaid
    CommitmentState.Cancelled -> stateCancelled
}

fun LabelStrings.goalCadence(value: GoalCadence): String = when (value) {
    GoalCadence.Weekly -> cadenceWeekly
    GoalCadence.Biweekly -> cadenceBiweekly
    GoalCadence.Monthly -> cadenceMonthly
    GoalCadence.Once -> cadenceOnce
}

fun LabelStrings.goalCadenceUnit(value: GoalCadence): String = when (value) {
    GoalCadence.Weekly -> unitWeekly
    GoalCadence.Biweekly -> unitBiweekly
    GoalCadence.Monthly -> unitMonthly
    GoalCadence.Once -> unitOnce
}

fun LabelStrings.goalRelease(value: GoalRelease): String = when (value) {
    GoalRelease.Keep -> releaseKeep
    GoalRelease.Pocket -> releasePocket
    GoalRelease.Payout -> releasePayout
}

fun LabelStrings.budgetPeriod(value: BudgetPeriod): String = when (value) {
    BudgetPeriod.December -> periodDecember
    BudgetPeriod.November -> periodNovember
    BudgetPeriod.Q4 -> periodQ4
}

fun LabelStrings.transactionKind(value: TransactionKind): String = when (value) {
    TransactionKind.Expense -> kindExpense
    TransactionKind.Income -> kindIncome
    TransactionKind.Transfer -> kindTransfer
}

fun LabelStrings.netWorthRange(value: NetWorthRange): String = when (value) {
    NetWorthRange.Week -> rangeWeek
    NetWorthRange.SinceStart -> rangeSinceStart
}

fun LabelStrings.rateSource(value: FxRateSource): String = when (value) {
    FxRateSource.Ecb -> rateSourceEcb
    FxRateSource.OpenExchangeRates -> rateSourceOxr
}

fun LabelStrings.rateSourceCadence(value: FxRateSource): String = when (value) {
    FxRateSource.Ecb -> rateSourceEcbCadence
    FxRateSource.OpenExchangeRates -> rateSourceOxrCadence
}

/** The currency's own name in the active language: `US Dollar`, `Rupiah Indonesia`, `Euro`. */
fun CurrencyStrings.name(currency: SakuCurrency): String = when (currency) {
    SakuCurrency.Usd -> usd
    SakuCurrency.Idr -> idr
    SakuCurrency.Eur -> eur
}

/** One formatted figure in the currency, so its grouping and decimals are visible before picking it. */
fun CurrencyStrings.example(currency: SakuCurrency): String = when (currency) {
    SakuCurrency.Usd -> usdExample
    SakuCurrency.Idr -> idrExample
    SakuCurrency.Eur -> eurExample
}

/** A realistic placeholder for the monthly cap field in the currency. */
fun CurrencyStrings.capHint(currency: SakuCurrency): String = when (currency) {
    SakuCurrency.Usd -> usdCapHint
    SakuCurrency.Idr -> idrCapHint
    SakuCurrency.Eur -> eurCapHint
}

/** Maps the fixture's pocket keys to the vocabulary the reader sees; unknown pockets pass through. */
fun LabelStrings.pocket(name: String): String = when (name.trim().lowercase()) {
    "dining" -> pocketDining
    "dining & coffee" -> pocketDiningFull
    "transport & fuel" -> pocketTransportFull
    "groceries" -> pocketGroceries
    "transport" -> pocketTransport
    "subs" -> pocketSubs
    "subscriptions" -> pocketSubscriptions
    "utilities" -> pocketUtilities
    "travel" -> pocketTravel
    "income" -> pocketIncome
    "transfer" -> pocketTransfer
    else -> name
}

fun LabelStrings.monthName(month: Int): String = monthsLong[(month - 1).coerceIn(0, 11)]

fun LabelStrings.monthShort(month: Int): String = monthsShort[(month - 1).coerceIn(0, 11)]

fun LabelStrings.weekdayShort(index: Int): String = weekdaysShort[index.coerceIn(0, 6)]

/** `Sun 13 Dec` in the active language. */
fun LabelStrings.dayLabel(day: CalendarDay): String =
    "${weekdayShort(day.weekdayIndex)} ${day.day} ${monthShort(day.month)}"

fun LabelStrings.dayMonthLabel(day: CalendarDay): String = monthShort(day.month)

fun LabelStrings.dayLongLabel(day: CalendarDay): String = "${dayLabel(day)} ${day.year}"

/** `December 2026` in the active language. */
fun LabelStrings.monthLabel(month: CalendarMonth): String = "${monthName(month.month)} ${month.year}"

fun LabelStrings.monthShortLabel(month: CalendarMonth): String = "${monthShort(month.month)} ${month.year}"

fun LabelStrings.periodLabel(selection: PeriodSelection): String = when (selection) {
    is PeriodSelection.Day -> dayLabel(selection.day)
    is PeriodSelection.Range -> when {
        selection.start == selection.end -> dayLabel(selection.start)
        selection.start.month == selection.end.month && selection.start.year == selection.end.year ->
            "${monthShort(selection.start.month)} ${selection.start.day} – ${selection.end.day}"

        else ->
            "${selection.start.day} ${monthShort(selection.start.month)} – " +
                "${selection.end.day} ${monthShort(selection.end.month)}"
    }

    is PeriodSelection.Month -> monthLabel(selection.month)
}

fun LabelStrings.commitmentDueLabel(commitment: Commitment, today: CalendarDay): String =
    relativeLabel(relativeDay(today.daysUntil(commitment.dueDay)))

/** The sentence rounds through [relativeDay] exactly as the English fallback does. */
fun LabelStrings.commitmentDueSentence(commitment: Commitment, today: CalendarDay): String =
    relativeLabel(relativeDay(today.daysUntil(commitment.dueDay), rounded = true))

private fun LabelStrings.relativeLabel(day: RelativeDay): String = when (day) {
    RelativeDay.Today -> relativeToday
    RelativeDay.Tomorrow -> relativeTomorrow
    RelativeDay.Yesterday -> relativeYesterday
    is RelativeDay.In -> relativeInTemplate.fill(quantity(day.count, day.unit))
    is RelativeDay.Ago -> relativeAgoTemplate.fill(quantity(day.count, day.unit))
}

/** `2 weeks` / `9 days` in the active language — the count with its unit read from the labels. */
private fun LabelStrings.quantity(count: Int, unit: RelativeUnit): String {
    val word = when (unit) {
        RelativeUnit.Day -> if (count == 1) unitDayOne else unitDayMany
        RelativeUnit.Week -> if (count == 1) unitWeekOne else unitWeekMany
        RelativeUnit.Month -> if (count == 1) unitMonthOne else unitMonthMany
    }
    return "$count $word"
}

fun LabelStrings.commitmentMetaLabel(commitment: Commitment, today: CalendarDay): String =
    "${commitmentKind(commitment.kind)} \u00B7 ${commitmentDueLabel(commitment, today)}"

fun LabelStrings.commitmentAmountLabel(commitment: Commitment, currency: SakuCurrency): String =
    commitment.amountCents?.let { formatMoney(it, currency) } ?: commitmentAmountTbd

fun LabelStrings.goalDueLabel(goal: Goal): String =
    goal.due?.let { monthShortLabel(it) } ?: goalNoDate

fun LabelStrings.goalFundingLabel(goal: Goal, currency: SakuCurrency): String = goalFundingTemplate.fill(
    formatMoney(goal.fundedCents, currency, compact = true),
    formatMoney(goal.targetCents, currency, compact = true),
)

fun LabelStrings.goalPlanLabel(goal: Goal, currency: SakuCurrency): String =
    if (goal.contributionCents <= 0) {
        ""
    } else {
        "${formatMoney(goal.contributionCents, currency, compact = true)}/${goalCadenceUnit(goal.cadence)}"
    }

fun LabelStrings.goalPaceLabel(goal: Goal, today: CalendarMonth): String {
    if (goal.targetCents <= 0) return paceUnset
    if (goal.remainingCents == 0) return paceFunded
    val deadline = goal.due ?: return paceNoDate
    val projected = goal.projectedMonth(today) ?: return paceNoPlan
    val late = deadline.monthsUntil(projected)
    return if (late > 0) paceLateTemplate.fill(late) else paceOnPace
}

/** `+1.0% 7d` — the range's percentage move with its window named in the active language. */
fun LabelStrings.netWorthPercentLabel(trend: NetWorthTrend, range: NetWorthRange): String {
    val tenths = (trend.changePercent(range) * 10).roundToInt()
    val sign = if (tenths >= 0) "+" else ""
    val window = when (range) {
        NetWorthRange.Week -> percentWindowWeek
        NetWorthRange.SinceStart -> percentWindowSinceStart
    }
    return "$sign${tenths / 10}.${abs(tenths % 10)}% $window"
}

fun ComponentStrings.proofCaption(proof: Proof): String = when {
    proof.kind == ProofKind.Pdf && proof.pages > 1 ->
        "${pdfKind} \u00B7 ${proof.pages} $pages \u00B7 ${proof.sizeLabel}"

    proof.kind == ProofKind.Pdf -> "${pdfKind} \u00B7 ${proof.sizeLabel}"
    else -> "${photoKind} \u00B7 ${proof.sizeLabel}"
}

fun ComponentStrings.proofPageLabel(proof: Proof): String? =
    if (proof.kind == ProofKind.Pdf) pageOfTemplate.fill(proof.pages) else null

private const val WeekdayTokenBase = 100

/** The fixture's English tokens, read off the domain's own month and weekday labels. */
private val EnglishDateTokenIndex: Map<String, Int> = buildMap {
    (1..12).forEach { month -> put(monthShort(month), month - 1) }
    (0..6).forEach { index -> put(weekdayLabel(index), WeekdayTokenBase + index) }
}

private val EnglishDatePattern = Regex(
    EnglishDateTokenIndex.keys.joinToString("|") { Regex.escape(it) },
)

/** Rewrites the fixture's English month/weekday abbreviations into the active language. */
fun LabelStrings.localizeDateText(text: String): String =
    EnglishDatePattern.replace(text) { match ->
        val slot = EnglishDateTokenIndex.getValue(match.value)
        if (slot < WeekdayTokenBase) monthShort(slot + 1) else weekdayShort(slot - WeekdayTokenBase)
    }

fun BudgetsStrings.deltaLabel(raw: String): String =
    raw.replace("vs avg", vsAvg).replace("vs Q3", vsQ3)

fun SettingsStrings.watchSummary(count: Int, total: Int): String = watchSummaryTemplate.fill(count, total)

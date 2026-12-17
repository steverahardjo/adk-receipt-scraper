package sjrah.saku.feature.expenses

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import sjrah.saku.designsystem.components.SakuCalendarIntensity
import sjrah.saku.domain.DaySpend
import sjrah.saku.domain.Transaction
import sjrah.saku.domain.TransactionKind

/** Four buckets is as much shape as a 34dp cell can carry. */
internal fun intensity(spend: Int, hottest: Int): SakuCalendarIntensity = when {
    spend <= 0 || hottest <= 0 -> SakuCalendarIntensity.None
    spend <= hottest / 3 -> SakuCalendarIntensity.Low
    spend <= hottest * 2 / 3 -> SakuCalendarIntensity.Medium
    else -> SakuCalendarIntensity.High
}

internal enum class TxFilter(val label: String) {
    All("All"),
    Expense("Expenses"),
    Income("Income"),
    Transfer("Transfers"),
}

/** The visible rows: the calendar's period, narrowed by the chips and the search field. */
internal fun List<DaySpend>.filtered(query: String, filter: TxFilter): List<DaySpend> {
    val needle = query.trim()
    val matchesType = { row: Transaction ->
        when (filter) {
            TxFilter.All -> true
            TxFilter.Expense -> row.kind == TransactionKind.Expense
            TxFilter.Income -> row.kind == TransactionKind.Income
            TxFilter.Transfer -> row.kind == TransactionKind.Transfer
        }
    }
    val matchesQuery = { row: Transaction ->
        needle.isEmpty() ||
            row.merchant.contains(needle, ignoreCase = true) ||
            row.pocket.contains(needle, ignoreCase = true) ||
            row.note.contains(needle, ignoreCase = true)
    }
    return mapNotNull { day ->
        val rows = day.transactions.filter { matchesType(it) && matchesQuery(it) }
        if (rows.isEmpty()) null else day.copy(transactions = rows)
    }
}

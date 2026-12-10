package sjrah.saku.domain

/**
 * One ledger as CSV: what an accountant, a spreadsheet, or a future importer expects.
 *
 * Rules, stated once because a wrong cell is silent:
 * - ISO dates (`2026-12-07`) and 24-hour times (`18:40`), so a spreadsheet sorts them without help.
 * - Amounts signed and decimal (`-84.20`), never split into in/out columns, so the file round-trips.
 * - RFC 4180 quoting: a field containing a comma, a quote or a newline is wrapped, and inner quotes
 *   are doubled.
 * - `\r\n` line endings with a trailing one — Excel on Windows folds a `\n`-only file into a single
 *   row, which is the most common way an export is ruined.
 */
fun transactionsToCsv(rows: List<Transaction>): String {
    val header = listOf("date", "time", "merchant", "pocket", "type", "amount", "currency", "note")
    // Separators are written explicitly rather than by rewriting newlines afterwards: a note can
    // contain a line break of its own, and that break is data, not a row boundary.
    val csv = StringBuilder()
    csv.append(header.joinToString(",")).append(RowSeparator)
    rows.sortedWith(compareBy<Transaction> { it.date }.thenBy { it.time }).forEach { row ->
        csv.append(
            listOf(
                isoDate(row.date),
                row.time,
                row.merchant,
                row.pocket,
                row.kind.name.lowercase(),
                decimalAmount(row.amountCents),
                row.currency,
                row.note,
            ).joinToString(",") { it.csvField() },
        ).append(RowSeparator)
    }
    return csv.toString()
}

private const val RowSeparator = "\r\n"

/**
 * `saku-expenses-2026-12-07_2026-12-12.csv` — the period is in the name so two exports of two
 * selections never overwrite each other in a downloads folder.
 */
fun csvFileName(selection: PeriodSelection): String {
    val suffix = when (selection) {
        is PeriodSelection.Day -> isoDate(selection.day)
        is PeriodSelection.Month -> "${selection.month.year}-${selection.month.month.padded()}"
        is PeriodSelection.Range -> "${isoDate(selection.start)}_${isoDate(selection.end)}"
    }
    return "saku-expenses-$suffix.csv"
}

private fun isoDate(day: CalendarDay): String = "${day.year}-${day.month.padded()}-${day.day.padded()}"

private fun Int.padded(): String = toString().padStart(2, '0')

private fun decimalAmount(cents: Int): String {
    val sign = if (cents < 0) "-" else ""
    val absolute = kotlin.math.abs(cents)
    return "$sign${absolute / 100}.${(absolute % 100).toString().padStart(2, '0')}"
}

private fun String.csvField(): String =
    if (any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
        "\"" + replace("\"", "\"\"") + "\""
    } else {
        this
    }

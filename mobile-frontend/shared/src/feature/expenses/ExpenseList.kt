package sjrah.saku.feature.expenses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import sjrah.saku.designsystem.LocalSakuCurrency
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.domain.DaySpend
import sjrah.saku.domain.Transaction
import sjrah.saku.domain.TransactionKind
import sjrah.saku.domain.formatMoney
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.dayLabel
import sjrah.saku.localization.pocket

/**
 * The ledger as the app draws it: a day, what it took, and the rows themselves.
 *
 * Expenses and Home both show charges, and they show the *same* charge — same icon, same pocket, same
 * amount, same sheet behind the tap. Keeping the list in one place is what stops Home's three-row
 * strip from drifting into a lookalike of the ledger it is summarising.
 *
 * @param onOpenRow what a tap does; both screens open the row's detail sheet.
 */
@Composable
fun ExpenseList(
    days: List<DaySpend>,
    onOpenRow: (Transaction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = SakuTheme.spacing

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.section),
    ) {
        days.forEach { day ->
            DaySection(day = day, onOpenRow = onOpenRow)
        }
    }
}

/**
 * The same rows in one card, newest first, without the day headers.
 *
 * Home's recent strip is three charges, not a period read: the day a charge happened is already in
 * the row's subtitle, and a header per day would be more interval than list.
 */
@Composable
fun ExpenseRows(
    transactions: List<Transaction>,
    onOpenRow: (Transaction) -> Unit,
    modifier: Modifier = Modifier,
) {
    SakuListCard(modifier = modifier) {
        transactions.forEachIndexed { index, row ->
            TransactionRow(
                row = row,
                showDivider = index > 0,
                onClick = { onOpenRow(row) },
            )
        }
    }
}

/** One day's rows: the day and what it took, then the rows themselves. */
@Composable
internal fun DaySection(day: DaySpend, onOpenRow: (Transaction) -> Unit) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val labels = SakuStrings.current.labels
    val currency = LocalSakuCurrency.current

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuLabel(
                text = labels.dayLabel(day.day),
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
            )
            SakuMono(
                text = if (day.spentCents > 0) "-${formatMoney(day.spentCents, currency)}" else "",
                level = MonoLevel.Small,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        SakuListCard {
            day.transactions.forEachIndexed { index, row ->
                TransactionRow(
                    row = row,
                    showDivider = index > 0,
                    onClick = { onOpenRow(row) },
                )
            }
        }
    }
}

/** One charge: who took it, under which pocket and when, and the signed figure. */
@Composable
internal fun TransactionRow(
    row: Transaction,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val labels = SakuStrings.current.labels
    val currency = LocalSakuCurrency.current
    val amountColor = when (row.kind) {
        TransactionKind.Expense -> colors.onSurface
        TransactionKind.Income -> semantic.positive
        TransactionKind.Transfer -> colors.primary
    }
    val iconColor = when (row.kind) {
        TransactionKind.Expense -> colors.onSurfaceVariant
        TransactionKind.Income -> semantic.positive
        TransactionKind.Transfer -> colors.primary
    }

    SakuListRow(
        title = row.merchant,
        subtitle = "${labels.pocket(row.pocket)} · ${row.time}",
        icon = row.pocket.icon(),
        showDivider = showDivider,
        iconContentColor = iconColor,
        onClick = onClick,
        trailing = {
            SakuMono(
                text = row.amountLabel(currency),
                level = MonoLevel.Medium,
                color = amountColor,
                maxLines = 1,
            )
        },
    )
}

/** The glyph a pocket is filed under, so the same pocket looks the same on every page. */
internal fun String.icon(): ImageVector = when (this) {
    "Groceries" -> SakuIcons.ShoppingBag
    "Dining" -> SakuIcons.Restaurant
    "Transport" -> SakuIcons.LocalGasStation
    "Subs" -> SakuIcons.SmartToy
    "Income" -> SakuIcons.SouthWest
    else -> SakuIcons.SwapHoriz
}

package sjrah.saku.feature.expenses

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import sjrah.saku.designsystem.LocalSakuCurrency
import sjrah.saku.designsystem.components.SakuCommitmentRow
import sjrah.saku.designsystem.components.SakuDueTone
import sjrah.saku.domain.CalendarDay
import sjrah.saku.domain.Commitment
import sjrah.saku.domain.CommitmentState
import sjrah.saku.localization.*

/**
 * How a commitment's state reads in the design system's colours.
 *
 * The design system is handed a tone rather than a state because it does not know what a commitment
 * is; this is the one place the two vocabularies meet, so Expenses and Home cannot disagree about what
 * is late.
 */
internal fun CommitmentState.dueTone(): SakuDueTone = when (this) {
    CommitmentState.Due -> SakuDueTone.Due
    CommitmentState.Overdue -> SakuDueTone.Overdue
    CommitmentState.Paid -> SakuDueTone.Paid
    CommitmentState.Cancelled -> SakuDueTone.Cancelled
}

/**
 * One commitment, drawn as the schedule draws it: `18 / DEC`, what it is, how long there is left, its
 * figure, and its pill.
 *
 * [today] is the only thing the row needs beyond the record itself: the due sentence and the pill are
 * both statements about now, and a row that took a pre-rendered string would have to be handed one per
 * caller and could be handed a stale one.
 */
@Composable
fun CommitmentRow(
    commitment: Commitment,
    today: CalendarDay,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val labels = SakuStrings.current.labels
    val currency = LocalSakuCurrency.current
    SakuCommitmentRow(
        day = commitment.dueDay.day.toString(),
        month = labels.dayMonthLabel(commitment.dueDay),
        title = commitment.title,
        meta = labels.commitmentMetaLabel(commitment, today),
        amount = labels.commitmentAmountLabel(commitment, currency),
        tone = commitment.stateOn(today).dueTone(),
        modifier = modifier,
        showDivider = showDivider,
        onClick = onClick,
    )
}

package sjrah.saku.feature.expenses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.LocalSakuCurrency
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.LocalSakuToast
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuDayCell
import sjrah.saku.designsystem.components.SakuDuePill
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuProofContent
import sjrah.saku.designsystem.components.SakuProofRow
import sjrah.saku.designsystem.components.SakuProofViewer
import sjrah.saku.designsystem.components.SakuSheet
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.domain.CalendarDay
import sjrah.saku.domain.Commitment
import sjrah.saku.domain.CommitmentKind
import sjrah.saku.domain.CommitmentState
import sjrah.saku.domain.CommitmentStatus
import sjrah.saku.domain.Repeat
import sjrah.saku.domain.sampleToday
import sjrah.saku.localization.*

/**
 * Opening a bill or a booking: the date as the subject, the money as an answer, and the paper that came
 * with it.
 *
 * The register is one type but not one question. A bill is opened to check what it costs and whether it
 * has been paid; a booking is opened to find out when it is and to have the confirmation where you can
 * reach it. So the sheet leads differently by kind — a bill with its figure and its `Mark as paid`
 * action, a booking with its day and its document — while sharing every other section, because both
 * are the same record underneath.
 *
 * Nothing here is editable: changing a bill's amount or a flight's date is the add form's job, and a
 * sheet people open to *check* something must not become a form by accident.
 */
@Composable
internal fun CommitmentDetailSheet(
    commitment: Commitment,
    today: CalendarDay,
    onDismiss: () -> Unit,
    onSettle: (CommitmentStatus) -> Unit,
    onAddProof: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.commitment
    val expensesCopy = strings.expenses
    val labels = strings.labels
    val currency = LocalSakuCurrency.current
    val state = commitment.stateOn(today)
    val isBooking = commitment.kind == CommitmentKind.Booking

    val proofs = commitment.proofs.map { it.toContent() }
    var openProof by remember(commitment) { mutableStateOf<SakuProofContent?>(null) }

    SakuSheet(onDismiss = onDismiss, modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                SakuMono(
                    text = "${labels.commitmentKind(commitment.kind).uppercase()} \u00B7 " +
                        labels.pocket(commitment.pocket).uppercase(),
                    level = MonoLevel.Caption,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
                SakuTitle(
                    text = commitment.title,
                    level = TitleLevel.Large,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SakuIconButton(
                icon = SakuIcons.Close,
                contentDescription = expensesCopy.close,
                onClick = onDismiss,
            )
        }

        // The date is the subject here, so it is drawn at the size the ledger draws an amount: a day
        // cell, the day in full beside it, and the distance in the words a person would use.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuDayCell(
                day = commitment.dueDay.day.toString(),
                month = labels.dayMonthLabel(commitment.dueDay),
                large = true,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SakuLabel(
                    text = labels.dayLongLabel(commitment.dueDay),
                    level = LabelLevel.Large,
                    maxLines = 1,
                )
                SakuMono(
                    text = labels.commitmentDueSentence(commitment, today),
                    level = MonoLevel.Small,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            SakuDuePill(tone = state.dueTone(), text = labels.commitmentState(state))
        }

        // The figure: a bill leads with it, a booking states what is not known yet without pretending
        // the sheet is incomplete — `Amount TBD` is the honest answer, not a blank.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.Bottom,
        ) {
            SakuMono(
                text = labels.commitmentAmountLabel(commitment, currency),
                level = MonoLevel.Medium,
                color = if (commitment.hasAmount) colors.onSurface else colors.onSurfaceVariant,
                maxLines = 1,
            )
            SakuMono(
                text = if (commitment.repeat == Repeat.Once) copy.oneOff else labels.repeat(commitment.repeat).lowercase(),
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }

        commitment.note.takeIf { it.isNotBlank() }?.let { note ->
            SakuBody(
                text = note,
                level = BodyLevel.Medium,
                color = colors.onSurfaceVariant,
            )
        }

        ProofsSection(
            proofs = proofs,
            label = if (isBooking) copy.confirmation else expensesCopy.proofs,
            emptyMessage = if (isBooking) copy.noConfirmation else copy.noReceipt,
            onOpen = { openProof = it },
            onAddProof = onAddProof,
        )

        if (commitment.isOpen) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                SakuButton(
                    // A booking has no figure to settle, so its primary action is the paper it
                    // arrived with; a bill's is the settlement.
                    text = if (isBooking) copy.addConfirmation else copy.markPaid,
                    onClick = {
                        if (isBooking) {
                            onAddProof()
                        } else {
                            onSettle(CommitmentStatus.Paid(transactionId = null))
                        }
                    },
                    variant = SakuButtonVariant.Tonal,
                    icon = SakuIcons.Check,
                    modifier = Modifier.weight(1f),
                )
                SakuButton(
                    text = copy.cancel,
                    onClick = { onSettle(CommitmentStatus.Cancelled) },
                    variant = SakuButtonVariant.Ghost,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    openProof?.let { proof ->
        SakuProofViewer(proof = proof, onDismiss = { openProof = null })
    }
}

/**
 * Which commitment's detail is open, if any — the schedule's counterpart to
 * [rememberTransactionDetailState].
 *
 * Handed to the rows and to [CommitmentDetailHost]; the screen that draws a commitment does not have to
 * know a sheet exists, which is what lets Home's "Coming up" and Expenses' schedule open the same one.
 */
@Stable
class CommitmentDetailState internal constructor(initial: Commitment?) {
    var commitment: Commitment? by mutableStateOf(initial)
        private set

    fun open(commitment: Commitment) {
        this.commitment = commitment
    }

    fun close() {
        commitment = null
    }
}

/** The detail state a page keeps for as long as it is on screen. */
@Composable
fun rememberCommitmentDetailState(initial: Commitment? = null): CommitmentDetailState =
    remember { CommitmentDetailState(initial) }

/**
 * Draws whatever [state] has open, and reports the two things a sheet may do to it.
 *
 * Settling is not stored by the sheet: it hands the new status back to whoever owns the ledger, so the
 * `Paid` a user asserts is written where the fixture lives rather than into a sheet's own copy of it.
 *
 * @param onSettle the ledger owner's replacement for one commitment; called with the commitment and its
 *   new status, so the caller can write it back without the sheet knowing how a ledger is stored.
 */
@Composable
fun CommitmentDetailHost(
    state: CommitmentDetailState,
    today: CalendarDay = sampleToday,
    onSettle: (Commitment, CommitmentStatus) -> Unit = { _, _ -> },
) {
    val toast = LocalSakuToast.current
    val strings = SakuStrings.current
    val copy = strings.expenses
    val commitment = state.commitment ?: return

    CommitmentDetailSheet(
        commitment = commitment,
        today = today,
        onDismiss = state::close,
        onSettle = { status ->
            onSettle(commitment, status)
            state.close()
        },
        onAddProof = {
            // Same seam the receipt sheet names: the picker is a platform pass, not a missing button.
            toast?.show(pendingDocumentPickerToast(copy, copy.pendingConfirmationDocument))
        },
    )
}

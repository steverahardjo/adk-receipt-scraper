package sjrah.saku.feature.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.SakuActionCard
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuSheet

/**
 * Whether the create chooser is up.
 *
 * The dock only knows it has a create action; what that action offers is this sheet's business, and
 * the state lives in the shell beside the navigator so a card can close the sheet and push a route in
 * the same gesture.
 */
@Stable
class CreateSheetState internal constructor(initialOpen: Boolean) {
    var open by mutableStateOf(initialOpen)
        private set

    fun show() {
        open = true
    }

    fun dismiss() {
        open = false
    }
}

/** The chooser state a shell keeps for as long as it is on screen. */
@Composable
fun rememberCreateSheetState(initialOpen: Boolean = false): CreateSheetState =
    remember { CreateSheetState(initialOpen) }

/**
 * Ask what is being added, before a form exists to ask it in.
 *
 * Three cards, in the words a person uses rather than the words the schema uses: an expense is what
 * you paid, a bill is what repeats, a booking is what's coming. That order is also cheapest-first —
 * the thing done daily is at the top, the two things that need a date below it.
 *
 * Deliberately not a fifth dock slot: a tab is a place you can stay in, and a question answered in
 * four seconds is not a place. Put behind a tab, `+` would compete with `Expenses` and lose — and the
 * bar would finally be a menu of five things where one of them is not a destination.
 *
 * A subscription gets no card on purpose: it is what a bill becomes once it repeats, so the form
 * derives it rather than asking a question with only one right answer.
 *
 * @param onDismiss closes the sheet; a card calls it too, so the sheet is never left behind a route.
 * @param onExpense what you paid — lands on the existing record form.
 * @param onBill what repeats — the form opens as a bill.
 * @param onBooking what's coming — the form opens as a booking, where the amount may be unknown.
 */
@Composable
fun CreateSheet(
    onDismiss: () -> Unit,
    onExpense: () -> Unit,
    onBill: () -> Unit,
    onBooking: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // A card both closes the sheet and navigates: the order matters, or the sheet would sit over the
    // form it just opened.
    fun pick(action: () -> Unit) {
        onDismiss()
        action()
    }

    SakuSheet(onDismiss = onDismiss, modifier = modifier) {
        SakuSectionHeader(title = "Add something")

        Column(verticalArrangement = Arrangement.spacedBy(SakuTheme.spacing.sm)) {
            CreateCard(
                title = "Expense",
                line = "What you paid",
                icon = SakuIcons.Payments,
                onClick = { pick(onExpense) },
            )
            CreateCard(
                title = "Bill",
                line = "What repeats",
                icon = SakuIcons.Receipt,
                onClick = { pick(onBill) },
            )
            CreateCard(
                title = "Booking",
                line = "What's coming",
                icon = SakuIcons.Event,
                onClick = { pick(onBooking) },
            )
        }

        SakuLabel(
            text = "A bill that repeats becomes a subscription on its own.",
            level = LabelLevel.Medium,
            color = SakuTheme.colors.onSurfaceVariant,
        )
    }
}

/** One card of the chooser: icon tile, what it is, what it is for, and the way in. */
@Composable
private fun CreateCard(
    title: String,
    line: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    SakuActionCard(
        title = title,
        subtitle = line,
        icon = icon,
        trailing = {
            Icon(
                imageVector = SakuIcons.ChevronRight,
                contentDescription = null,
                tint = SakuTheme.colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        },
        onClick = onClick,
    )
}

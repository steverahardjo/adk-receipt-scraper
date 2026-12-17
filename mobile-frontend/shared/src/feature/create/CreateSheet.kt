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
import sjrah.saku.localization.CreateStrings
import sjrah.saku.localization.SakuStrings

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
 * One thing the dock's disc can add. The shell decides which of these belong to the page the reader
 * is on; the sheet only draws the choices and hands the selected one back.
 *
 * The order is the order they are offered in: the daily act first, then the dated ones, then the
 * portfolio ones when the page is about holdings.
 */
enum class CreateAction(val icon: ImageVector) {
    Expense(SakuIcons.Payments),
    Bill(SakuIcons.Receipt),
    Booking(SakuIcons.Event),
    Holding(SakuIcons.AccountBalance),
    Goal(SakuIcons.Savings),
}

private fun CreateStrings.titleOf(action: CreateAction): String = when (action) {
    CreateAction.Expense -> expense
    CreateAction.Bill -> bill
    CreateAction.Booking -> booking
    CreateAction.Holding -> holding
    CreateAction.Goal -> goal
}

private fun CreateStrings.lineOf(action: CreateAction): String = when (action) {
    CreateAction.Expense -> expenseLine
    CreateAction.Bill -> billLine
    CreateAction.Booking -> bookingLine
    CreateAction.Holding -> holdingLine
    CreateAction.Goal -> goalLine
}

/**
 * Ask what is being added, before a form exists to ask it in.
 *
 * The choices follow the page: spending pages offer an expense, a bill and a booking; Funds offers a
 * holding and a goal. The sheet itself stays blind to routes and domains — the shell passes the
 * actions that belong to the current page and receives the selected [CreateAction].
 *
 * Deliberately not a fifth dock slot: a tab is a place you can stay in, and a question answered in
 * four seconds is not a place. Put behind a tab, `+` would compete with `Expenses` and lose — and the
 * bar would finally be a menu of five things where one of them is not a destination.
 *
 * A subscription gets no card on purpose: it is what a bill becomes once it repeats, so the form
 * derives it rather than asking a question with only one right answer.
 *
 * @param actions the choices the current page's domain owns, in display order.
 * @param onDismiss closes the sheet; a card calls it too, so the sheet is never left behind a route.
 * @param onSelect the chosen action; the shell navigates after [onDismiss] has closed the sheet.
 */
@Composable
fun CreateSheet(
    actions: List<CreateAction>,
    onDismiss: () -> Unit,
    onSelect: (CreateAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    // A card both closes the sheet and navigates: the order matters, or the sheet would sit over the
    // form it just opened.
    fun pick(action: CreateAction) {
        onDismiss()
        onSelect(action)
    }

    val strings = SakuStrings.current.create
    SakuSheet(onDismiss = onDismiss, modifier = modifier) {
        SakuSectionHeader(title = strings.addSomething)

        Column(verticalArrangement = Arrangement.spacedBy(SakuTheme.spacing.sm)) {
            actions.forEach { action ->
                CreateCard(
                    title = strings.titleOf(action),
                    line = strings.lineOf(action),
                    icon = action.icon,
                    onClick = { pick(action) },
                )
            }
        }

        if (CreateAction.Bill in actions) {
            SakuLabel(
                text = strings.subscriptionNote,
                level = LabelLevel.Medium,
                color = SakuTheme.colors.onSurfaceVariant,
            )
        }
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

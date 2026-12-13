package sjrah.saku.feature.commitment

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuFloatingHeader
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuSegment
import sjrah.saku.designsystem.components.SakuSegmentedControl
import sjrah.saku.designsystem.components.SakuTextField
import sjrah.saku.domain.CalendarDay
import sjrah.saku.domain.Commitment
import sjrah.saku.domain.CommitmentKind
import sjrah.saku.domain.CommitmentLedger
import sjrah.saku.domain.Repeat
import sjrah.saku.domain.parseUsdToCents
import sjrah.saku.domain.sampleToday
import sjrah.saku.domain.sanitizeUsdInput

/**
 * Add a bill or a booking (design: the `add_record` task flow, answering a different question).
 *
 * One form for both because they differ in whether the figure is known, not in how they are filed: a
 * bill is paid on a day, a booking happens on a day, and both are one row in the schedule. The
 * chooser already asked the question a person answers in words ("what repeats?", "what's coming?"), so
 * this screen opens with the answer already chosen and never asks it again.
 *
 * The third kind — [CommitmentKind.Subscription] — is not on offer. It is derived: anything that
 * repeats is a subscription, anything else that was filed as a bill is a bill. Filing is a fact about
 * the item, so it is computed from what was entered rather than picked from a menu.
 *
 * @param kind what the chooser said this is; pre-selects the segment and words the save action.
 * @param ledger the schedule as it stands. Read, never written: the screen needs a free id and nothing
 *   else, and hands the built [Commitment] back to whoever owns the ledger.
 * @param today the day the form opens on and the floor for back-stepping — a commitment cannot be
 *   born already late, so the stepper stops here.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCommitmentScreen(
    kind: CommitmentKind,
    ledger: CommitmentLedger,
    onBack: () -> Unit,
    onSave: (Commitment) -> Unit,
    modifier: Modifier = Modifier,
    today: CalendarDay = sampleToday,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    var title by remember { mutableStateOf("") }
    var dueDay by remember { mutableStateOf(today.plusDays(DefaultLeadDays)) }
    var chosenKind by remember { mutableStateOf(kind) }
    var repeat by remember { mutableStateOf(Repeat.Once) }
    // A booking is usually priced later; a bill is a figure somebody already knows. Both start from
    // the truth, and the chip is how a bill joins the other side.
    var amount by remember { mutableStateOf("") }
    var amountTbd by remember { mutableStateOf(kind == CommitmentKind.Booking) }
    var pocket by remember {
        mutableStateOf(if (kind == CommitmentKind.Booking) "Travel" else "Utilities")
    }
    var note by remember { mutableStateOf("") }

    // A booking happens once, so its repeat is not a question. Anything that does repeat becomes a
    // subscription on the way to the ledger, whatever its kind was filed as.
    val repeats = if (chosenKind == CommitmentKind.Booking) listOf(Repeat.Once) else Repeat.entries
    val storedKind = when {
        chosenKind == CommitmentKind.Booking -> CommitmentKind.Booking
        repeat != Repeat.Once -> CommitmentKind.Subscription
        else -> CommitmentKind.Bill
    }
    val canSave = title.isNotBlank()

    fun save() {
        if (!canSave) return
        onSave(
            Commitment(
                id = ledger.nextId(title.trim()),
                title = title.trim(),
                kind = storedKind,
                dueDay = dueDay,
                // An empty figure stores null, never 0: "not known" is not a price, and a total that
                // counts it as nothing is a total that lies.
                amountCents = if (amountTbd) null else parseUsdToCents(amount),
                pocket = pocket,
                repeat = repeat,
                note = note.trim(),
            ),
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface),
    ) {
        SakuFloatingHeader(
            title = if (chosenKind == CommitmentKind.Booking) "New booking" else "New bill",
            subtitle = if (chosenKind == CommitmentKind.Booking) "Something with a date" else "Money to pay",
            onBack = onBack,
            modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = spacing.sm),
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.pageMargin)
                .padding(top = spacing.lg, bottom = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            SakuTextField(
                value = title,
                onValueChange = { title = it },
                label = "What",
                placeholder = if (chosenKind == CommitmentKind.Booking) {
                    "Flight to Singapore"
                } else {
                    "Electricity"
                },
            )

            WhenPicker(
                today = today,
                dueDay = dueDay,
                onStep = { days -> dueDay = dueDay.plusDays(days) },
                onSet = { day -> dueDay = day },
            )

            KindPicker(
                selected = chosenKind,
                onSelect = { choice ->
                    chosenKind = choice
                    if (choice == CommitmentKind.Booking) repeat = Repeat.Once
                },
            )

            RepeatPicker(
                options = repeats,
                selected = repeat,
                onSelect = { repeat = it },
            )

            SakuTextField(
                value = amount,
                onValueChange = { amount = sanitizeUsdInput(it) },
                label = "How much",
                placeholder = if (amountTbd) "Not known yet" else "0.00",
                prefix = "$",
                enabled = !amountTbd,
                trailingContent = {
                    SakuChip(
                        text = "Amount TBD",
                        variant = SakuChipVariant.Filter,
                        selected = amountTbd,
                        onClick = {
                            amountTbd = !amountTbd
                            if (amountTbd) amount = ""
                        },
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )

            PocketPicker(selected = pocket, onSelect = { pocket = it })

            SakuTextField(
                value = note,
                onValueChange = { note = it },
                label = "Note",
                placeholder = "Optional",
                singleLine = false,
                minHeight = 88.dp,
            )

            SakuButton(
                text = if (chosenKind == CommitmentKind.Booking) "Add booking" else "Add bill",
                onClick = ::save,
                enabled = canSave,
                icon = SakuIcons.Add,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** A week ahead: far enough to be a real date, near enough to still be the one being thought about. */
private const val DefaultLeadDays = 7

/** The pockets a bill or a booking is actually filed into, in the words the ledger already uses. */
private val CommitmentPockets = listOf("Subs", "Utilities", "Travel")

/**
 * The day it lands on: a stepper for the nearby case and three jumps for the real ones.
 *
 * A date picker is a later pass. Until then the stepper is bounded at [today] — a commitment cannot be
 * born already overdue — and the jumps cover how people actually think about a bill (a week) and a
 * booking (a month).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WhenPicker(
    today: CalendarDay,
    dueDay: CalendarDay,
    onStep: (Int) -> Unit,
    onSet: (CalendarDay) -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        SakuLabel(text = "When", level = LabelLevel.Medium, color = colors.onSurfaceVariant)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuIconButton(
                icon = SakuIcons.ChevronLeft,
                contentDescription = "One day earlier",
                onClick = { onStep(-1) },
                enabled = dueDay > today,
            )
            SakuMono(
                text = dueDay.longLabel,
                level = MonoLevel.Medium,
                color = colors.onSurface,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            SakuIconButton(
                icon = SakuIcons.ChevronRight,
                contentDescription = "One day later",
                onClick = { onStep(1) },
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            JumpChip("+1 day", onJump = { onStep(1) })
            JumpChip("+1 week", onJump = { onSet(dueDay.plusDays(7)) })
            JumpChip("+1 month", onJump = { onSet(dueDay.plusMonths(1)) })
        }
    }
}

/** One forward jump; it is only an action, so it never reads as a selected option. */
@Composable
private fun JumpChip(label: String, onJump: () -> Unit) {
    SakuChip(
        text = label,
        variant = SakuChipVariant.Action,
        onClick = onJump,
    )
}

/** Bill or booking: the one question the chooser answers, kept here so a wrong pick costs one tap. */
@Composable
private fun KindPicker(selected: CommitmentKind, onSelect: (CommitmentKind) -> Unit) {
    val options = listOf(CommitmentKind.Bill, CommitmentKind.Booking)
    SakuSegmentedControl(
        segments = options.map { SakuSegment(label = it.label) },
        selectedIndex = options.indexOf(selected).coerceAtLeast(0),
        onSelect = { index -> onSelect(options[index]) },
    )
}

/** How it comes back. A booking gets one option; the other kinds get the whole scale. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RepeatPicker(
    options: List<Repeat>,
    selected: Repeat,
    onSelect: (Repeat) -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        SakuLabel(text = "Repeats", level = LabelLevel.Medium, color = colors.onSurfaceVariant)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            options.forEach { option ->
                SakuChip(
                    text = option.label,
                    variant = SakuChipVariant.Filter,
                    selected = option == selected,
                    onClick = { onSelect(option) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PocketPicker(selected: String, onSelect: (String) -> Unit) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        SakuLabel(text = "Pocket", level = LabelLevel.Medium, color = colors.onSurfaceVariant)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            CommitmentPockets.forEach { pocket ->
                SakuChip(
                    text = pocket,
                    variant = SakuChipVariant.Filter,
                    selected = pocket == selected,
                    onClick = { onSelect(pocket) },
                )
            }
        }
    }
}

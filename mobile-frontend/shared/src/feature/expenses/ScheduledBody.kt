package sjrah.saku.feature.expenses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.LocalSakuCurrency
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.domain.CalendarDay
import sjrah.saku.domain.Commitment
import sjrah.saku.domain.formatMoney
import sjrah.saku.localization.ExpensesStrings
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.fill
import sjrah.saku.localization.pocket

/** The schedule window: a month forward is far enough to plan, short enough to stay a list. */
internal const val ScheduleWindowDays = 30

/**
 * The schedule half of the page: what is coming in the next thirty days, grouped by how soon.
 *
 * A forward schedule is read in the future tense, so the groups are weeks rather than days — a day
 * heading over one row is three lines of chrome for one line of content. Overdue items sort first
 * and are counted on their own line in coral; a `null` amount prints `Amount TBD` and is excluded
 * from the total by the domain, never rendered as zero.
 */
@Composable
internal fun ScheduledBody(
    upcoming: List<Commitment>,
    dueCents: Int,
    today: CalendarDay,
    onOpen: (Commitment) -> Unit,
    onNew: () -> Unit,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing
    val copy = SakuStrings.current.expenses
    val currency = LocalSakuCurrency.current
    val overdueCount = upcoming.count { it.dueDay < today }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.section)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SakuMono(
                    text = copy.scheduledSummaryTemplate.fill(ScheduleWindowDays, formatMoney(dueCents, currency)),
                    level = MonoLevel.Small,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
                if (overdueCount > 0) {
                    SakuMono(
                        text = copy.overdueCountTemplate.fill(overdueCount),
                        level = MonoLevel.Caption,
                        color = semantic.negative,
                        maxLines = 1,
                    )
                }
            }
            if (upcoming.isNotEmpty()) {
                SakuChip(
                    text = copy.newAction,
                    variant = SakuChipVariant.Action,
                    onClick = onNew,
                    leadingIcon = SakuIcons.Add,
                )
            }
        }

        if (upcoming.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SakuBody(
                    text = copy.nothingScheduledNextTemplate.fill(ScheduleWindowDays),
                    level = BodyLevel.Medium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                SakuChip(
                    text = copy.newAction,
                    variant = SakuChipVariant.Action,
                    onClick = onNew,
                    leadingIcon = SakuIcons.Add,
                )
            }
        } else {
            scheduleGroups(upcoming, today, copy).forEach { group ->
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SakuMono(
                        text = "${group.label} · ${group.items.size}",
                        level = MonoLevel.Caption,
                        color = if (group.urgent) semantic.negative else colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                    SakuListCard {
                        group.items.forEachIndexed { index, commitment ->
                            CommitmentRow(
                                commitment = commitment,
                                today = today,
                                showDivider = index > 0,
                                onClick = { onOpen(commitment) },
                                modifier = Modifier.padding(horizontal = spacing.lg),
                            )
                        }
                    }
                }
            }
        }
    }
}


/** A day the calendar opened because the schedule is there: what is on that day, not an empty ledger. */
@Composable
internal fun SelectedSchedule(
    label: String,
    commitments: List<Commitment>,
    today: CalendarDay,
    onOpen: (Commitment) -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val copy = SakuStrings.current.expenses

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        SakuMono(
            text = copy.selectedScheduledTemplate.fill(label),
            level = MonoLevel.Caption,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
        SakuListCard {
            commitments.forEachIndexed { index, commitment ->
                CommitmentRow(
                    commitment = commitment,
                    today = today,
                    showDivider = index > 0,
                    onClick = { onOpen(commitment) },
                    modifier = Modifier.padding(horizontal = spacing.lg),
                )
            }
        }
    }
}

private data class CommitmentGroup(
    val label: String,
    val items: List<Commitment>,
    val urgent: Boolean = false,
)

/** The forward window split into the three weeks a reader plans in, plus what is already late. */
private fun scheduleGroups(
    upcoming: List<Commitment>,
    today: CalendarDay,
    strings: ExpensesStrings,
): List<CommitmentGroup> {
    val overdue = upcoming.filter { it.dueDay < today }
    val ahead = upcoming.filter { it.dueDay >= today }
    val thisWeek = ahead.filter { today.daysUntil(it.dueDay) in 0..6 }
    val nextWeek = ahead.filter { today.daysUntil(it.dueDay) in 7..13 }
    val later = ahead.filter { today.daysUntil(it.dueDay) >= 14 }
    return listOf(
        CommitmentGroup(strings.groupOverdue, overdue, urgent = true),
        CommitmentGroup(strings.groupThisWeek, thisWeek),
        CommitmentGroup(strings.groupNextWeek, nextWeek),
        CommitmentGroup(strings.groupLater, later),
    ).filter { it.items.isNotEmpty() }
}

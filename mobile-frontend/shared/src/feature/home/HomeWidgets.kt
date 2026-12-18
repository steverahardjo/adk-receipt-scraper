package sjrah.saku.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.LocalSakuCurrency
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuProgressBar
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.formatMoney
import sjrah.saku.domain.BudgetSnapshot
import sjrah.saku.domain.CommitmentLedger
import sjrah.saku.domain.Goal
import sjrah.saku.domain.sampleToday
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.domain.Commitment
import sjrah.saku.feature.expenses.CommitmentRow
import sjrah.saku.domain.sampleMonth
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.fill
import sjrah.saku.localization.goalDueLabel
import sjrah.saku.localization.goalFundingLabel
import sjrah.saku.localization.goalPaceLabel
import kotlin.math.roundToInt

/**
 * One dashboard widget: the question it answers, its single figure, and the way into the page that
 * owns the answer.
 *
 * The header is the tap target, not the whole card: the body holds rails and rows that are readings in
 * their own right, and a card that opened a page every time somebody tried to read it would be a trap.
 *
 * A widget that has nothing to say is not drawn at all — an empty card is a promise of content that is
 * not there, and Home's job is the figure at the top, not a checklist of sections.
 */
@Composable
private fun HomeWidget(
    title: String,
    figure: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    figureColor: Color = Color.Unspecified,
    /** A verb that belongs to the widget rather than to the page it opens. */
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    SakuCard(
        modifier = modifier.fillMaxWidth(),
        variant = SakuCardVariant.Action,
        contentPadding = PaddingValues(spacing.md),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SakuShapes.sm)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuLabel(
                text = title,
                level = LabelLevel.Large,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            action?.invoke()
            SakuMono(
                text = figure,
                level = MonoLevel.Small,
                color = figureColor,
                maxLines = 1,
            )
            Icon(
                imageVector = SakuIcons.ChevronRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
        content()
    }
}

/**
 * What the month has cost against its cap, and what is still owed in it.
 *
 * Spent and committed are printed apart because they are different questions — the rail draws what has
 * happened, the sentence says what has not yet — and Budgets owns both figures' detail.
 */
@Composable
internal fun ThisMonthWidget(
    budget: BudgetSnapshot,
    schedule: CommitmentLedger,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current.home
    val currency = LocalSakuCurrency.current
    val remaining = budget.capCents - budget.spentCents
    val owed = schedule.owedIn(sampleMonth)
    val progress = if (budget.capCents <= 0) 0f else budget.spentCents.toFloat() / budget.capCents

    HomeWidget(
        title = strings.thisMonth,
        figure = strings.ofCapTemplate.fill(
            formatMoney(budget.spentCents, currency, compact = true),
            formatMoney(budget.capCents, currency, compact = true),
        ),
        onClick = onOpen,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(top = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            SakuProgressBar(
                progress = progress.coerceIn(0f, 1f),
                color = if (remaining < 0) semantic.negative else colors.primary,
                trackColor = colors.surfaceContainerHighest,
                height = 6.dp,
            )
            SakuMono(
                text = buildString {
                    append(
                        if (remaining < 0) {
                            strings.overCapTemplate.fill(formatMoney(-remaining, currency, compact = true))
                        } else {
                            strings.remainingTemplate.fill(formatMoney(remaining, currency, compact = true))
                        },
                    )
                    append(" \u00B7 ")
                    append(
                        when (owed.size) {
                            0 -> strings.nothingDue
                            1 -> strings.stillDueOne
                            else -> strings.stillDueMany.fill(owed.size)
                        },
                    )
                },
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/**
 * The next few things with a date, overdue first, and what they add up to.
 *
 * A window of seven days rather than thirty: what Home promises is "this week", and a month-long list
 * on a dashboard is a page that has lost its opinion. `See all` on Expenses is the way to the schedule.
 */
@Composable
internal fun ComingUpWidget(
    schedule: CommitmentLedger,
    onOpen: () -> Unit,
    onOpenCommitment: (Commitment) -> Unit,
    onCreateCommitment: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current.home
    val currency = LocalSakuCurrency.current
    val upcoming = schedule.upcoming(sampleToday, days = ComingUpDays).take(ComingUpCount)

    HomeWidget(
        title = strings.comingUp,
        // An empty week is not a zero: nothing is due because nothing is scheduled, and the widget
        // says which of the two it is.
        figure = if (upcoming.isEmpty()) {
            strings.nothingDueValue
        } else {
            strings.dueAmountTemplate.fill(formatMoney(schedule.dueCents(sampleToday, days = ComingUpDays), currency))
        },
        onClick = onOpen,
        modifier = modifier,
        action = {
            // The schedule is the page this action most obviously belongs to, and the page has no
            // way to add to it — so the way in lives here, where the empty week is felt.
            SakuChip(
                text = strings.plan,
                variant = SakuChipVariant.Action,
                onClick = onCreateCommitment,
            )
        },
    ) {
        if (upcoming.isEmpty()) {
            SakuBody(
                text = strings.nothingScheduled,
                level = BodyLevel.Medium,
                color = colors.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = spacing.xs)
                    .clip(SakuShapes.sm)
                    .clickable(role = Role.Button, onClick = onCreateCommitment)
                    .padding(vertical = spacing.xs),
            )
        } else {
            Column(modifier = Modifier.padding(top = spacing.xs)) {
                upcoming.forEachIndexed { index, commitment ->
                    CommitmentRow(
                        commitment = commitment,
                        today = sampleToday,
                        showDivider = index > 0,
                        onClick = { onOpenCommitment(commitment) },
                    )
                }
            }
        }
    }
}

/**
 * How far each goal has got, one rail apiece, with the pair and the month it is heading for.
 *
 * The pace verdict is printed because it is the goal's own answer to "is this going to happen" — the
 * card in Funds prints the same words, so the two screens cannot disagree.
 */
@Composable
internal fun GoalsWidget(
    portfolio: PortfolioSnapshot,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (portfolio.goals.isEmpty()) return
    val strings = SakuStrings.current

    HomeWidget(
        title = strings.home.goals,
        figure = strings.home.fundedPercentTemplate.fill((portfolio.goalsProgress * 100).roundToInt()),
        onClick = onOpen,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(top = SakuTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(SakuTheme.spacing.md),
        ) {
            portfolio.goals.forEach { goal -> GoalRail(goal = goal, onClick = onOpen) }
        }
    }
}

/** One goal's rail: what it is for, how much of it is funded, and when it is meant to land. */
@Composable
private fun GoalRail(goal: Goal, onClick: () -> Unit) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing
    val labels = SakuStrings.current.labels
    val currency = LocalSakuCurrency.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SakuShapes.sm)
            .clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuBody(
                text = goal.title,
                level = BodyLevel.Medium,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            SakuMono(
                text = "${(goal.progress * 100).roundToInt()}%",
                level = MonoLevel.Caption,
                color = if (goal.progress >= 1f) semantic.positive else colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        SakuProgressBar(
            progress = goal.progress,
            color = semantic.positive,
            trackColor = colors.surfaceContainerHighest,
            height = 4.dp,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuMono(
                text = labels.goalFundingLabel(goal, currency),
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            SakuMono(
                text = "${labels.goalDueLabel(goal)} \u00B7 ${labels.goalPaceLabel(goal, sampleMonth)}",
                level = MonoLevel.Caption,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** What "coming up" means on Home: this week, not the whole schedule. */
private const val ComingUpDays = 7

/** Three rows is a glance; the fourth is a list nobody finishes on a dashboard. */
private const val ComingUpCount = 3

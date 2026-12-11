package sjrah.saku.feature.funds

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuDropdown
import sjrah.saku.designsystem.components.SakuDropdownOption
import sjrah.saku.designsystem.components.SakuFloatingHeader
import sjrah.saku.designsystem.components.SakuHairline
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuTextField
import sjrah.saku.domain.Asset
import sjrah.saku.domain.CalendarMonth
import sjrah.saku.domain.Goal
import sjrah.saku.domain.GoalCadence
import sjrah.saku.domain.GoalFunding
import sjrah.saku.domain.GoalRelease
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.formatUsd
import sjrah.saku.domain.parseUsdToCents
import sjrah.saku.domain.sampleToday
import sjrah.saku.domain.sanitizeUsdInput

/**
 * Add one savings goal: what it is for, how much, by when, and the plan that decides whether the date
 * is still reachable.
 *
 * The form is written as four questions in the order a goal is actually thought about, and the
 * arithmetic sits under them as a readout rather than around them as validation. Whatever the plan
 * cannot do — a contribution that misses the month, a target with no deadline — is said in a sentence
 * in the pace block, not raised as an error the moment a field is touched: a goal being ambitious is
 * not a mistake, it is a trade-off, and the form's job is to name it.
 *
 * @param portfolio the vault as it stands: a free id for the goal, and the holdings it can be
 *   earmarked from.
 * @param today the month the plan is measured from — the fixtures' December 2026, so a capture and a
 *   unit test agree on what "6 months left" means.
 * @param initialTargetCents a target to start with, for a capture or a "save the rest of this" flow.
 */
@Composable
fun AddGoalScreen(
    portfolio: PortfolioSnapshot,
    onBack: () -> Unit,
    onSave: (Goal) -> Unit,
    modifier: Modifier = Modifier,
    today: CalendarMonth = CalendarMonth.of(sampleToday),
    initialTargetCents: Int? = null,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    var title by remember { mutableStateOf("") }
    var target by remember {
        mutableStateOf(initialTargetCents?.let { plainAmount(it) }.orEmpty())
    }
    var hasDue by remember { mutableStateOf(true) }
    var due by remember { mutableStateOf(today.plusMonths(12)) }
    var cadence by remember { mutableStateOf(GoalCadence.Monthly) }
    var cadenceTouched by remember { mutableStateOf(false) }
    var contribution by remember { mutableStateOf("") }
    var release by remember { mutableStateOf(GoalRelease.Keep) }
    var sourceId by remember { mutableStateOf<String?>(null) }

    val targetCents = parseUsdToCents(target) ?: 0
    val contributionCents = parseUsdToCents(contribution) ?: 0
    val earmark = remember(sourceId, portfolio) { sourceId?.let(portfolio::asset) }
    val draft = Goal(
        id = "draft",
        title = title,
        targetCents = targetCents,
        due = if (hasDue) due else null,
        cadence = cadence,
        contributionCents = contributionCents,
        release = release,
        funding = listOfNotNull(earmark?.toEarmark()),
    )
    val canSave = title.isNotBlank() && targetCents > 0

    fun applyTemplate(template: GoalTemplate) {
        // A template fills what is empty and nothing else: somebody halfway through typing their own
        // goal must not have it replaced by a chip they tapped to see what it said.
        if (title.isBlank()) title = template.title
        if (target.isBlank()) target = plainAmount(template.targetCents)
        if (!cadenceTouched) cadence = template.cadence
    }

    fun save() {
        if (!canSave) return
        onSave(
            draft.copy(id = portfolio.nextGoalId(title.trim()), title = title.trim()),
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface),
    ) {
        SakuFloatingHeader(
            title = "New goal",
            subtitle = "Target · pace · maturity",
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
            Templates(onSelect = ::applyTemplate)

            SakuTextField(
                value = title,
                onValueChange = { title = it },
                label = "What for",
                placeholder = "House down payment",
            )

            SakuTextField(
                value = target,
                onValueChange = { target = sanitizeUsdInput(it) },
                label = "How much",
                placeholder = "0.00",
                prefix = "$",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )

            DuePicker(
                today = today,
                due = due,
                enabled = hasDue,
                onStep = { months -> due = due.plusMonths(months) },
                onToggleDue = { hasDue = it; if (it) due = maxOf(due, today) },
            )

            CadencePicker(
                selected = cadence,
                onSelect = { cadence = it; cadenceTouched = true },
            )

            SakuTextField(
                value = contribution,
                onValueChange = { contribution = sanitizeUsdInput(it) },
                label = "Put aside",
                placeholder = draft.requiredPerTickCents(today)
                    ?.takeIf { it > 0 }
                    ?.let { plainAmount(it) }
                    .orEmpty(),
                prefix = "$",
                trailingContent = {
                    SakuMono(
                        text = cadence.unit,
                        level = MonoLevel.Small,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )

            PaceReadout(goal = draft, today = today, hasTarget = targetCents > 0)

            FundingSource(
                assets = portfolio.assets,
                selectedId = sourceId,
                onSelect = { sourceId = it },
            )

            ReleasePicker(selected = release, onSelect = { release = it })

            SakuButton(
                text = "Add goal",
                onClick = ::save,
                enabled = canSave,
                icon = SakuIcons.Add,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** The four starts almost every goal is a variation of; a tap fills the blanks, never the answers. */
private data class GoalTemplate(
    val title: String,
    val targetCents: Int,
    val cadence: GoalCadence,
)

private val GoalTemplates = listOf(
    GoalTemplate("Emergency fund", 1_000_000, GoalCadence.Monthly),
    GoalTemplate("House down payment", 4_000_000, GoalCadence.Monthly),
    GoalTemplate("New car", 2_000_000, GoalCadence.Monthly),
    GoalTemplate("Travel", 300_000, GoalCadence.Weekly),
    GoalTemplate("New gear", 150_000, GoalCadence.Weekly),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Templates(onSelect: (GoalTemplate) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(SakuTheme.spacing.sm),
    ) {
        GoalTemplates.forEach { template ->
            SakuChip(
                text = template.title,
                variant = SakuChipVariant.Action,
                onClick = { onSelect(template) },
            )
        }
    }
}

/**
 * The month a goal matures in, stepped one month at a time.
 *
 * A month, not a day: a savings target is a monthly plan, and a day would promise precision the
 * contribution cannot honour. Back-stepping stops at [today] — a goal cannot be born already late,
 * and a stepper that can reach the past is a validation message waiting to happen.
 */
@Composable
private fun DuePicker(
    today: CalendarMonth,
    due: CalendarMonth,
    enabled: Boolean,
    onStep: (Int) -> Unit,
    onToggleDue: (Boolean) -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuLabel(
                text = "By when",
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            SakuChip(
                text = "No date",
                variant = SakuChipVariant.Filter,
                selected = !enabled,
                onClick = { onToggleDue(!enabled) },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuIconButton(
                icon = SakuIcons.ChevronLeft,
                contentDescription = "One month earlier",
                onClick = { onStep(-1) },
                enabled = enabled && due > today,
            )
            SakuMono(
                text = if (enabled) due.label else "No deadline",
                level = MonoLevel.Medium,
                color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            SakuIconButton(
                icon = SakuIcons.ChevronRight,
                contentDescription = "One month later",
                onClick = { onStep(1) },
                enabled = enabled,
            )
        }
    }
}

/** How often money is put aside; the chips are the cadence enum, never a free-form interval field. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CadencePicker(selected: GoalCadence, onSelect: (GoalCadence) -> Unit) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        SakuLabel(text = "Interval", level = LabelLevel.Medium, color = colors.onSurfaceVariant)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            GoalCadence.entries.forEach { option ->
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

/**
 * The plan, read back in one block: what is left, what each tick has to carry, and whether the
 * contribution actually gets there.
 *
 * Three lines and no dialogs. The verdict is where the form is allowed to disagree with the user,
 * so it is also the only line that changes tone — a late goal is stated in the warning colour rather
 * than hidden behind a disabled button.
 */
@Composable
private fun PaceReadout(goal: Goal, today: CalendarMonth, hasTarget: Boolean) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing

    val required = goal.requiredPerTickCents(today)
    val verdict = paceVerdict(goal, today)
    val tone = when {
        !hasTarget -> colors.onSurfaceVariant
        goal.remainingCents == 0 -> semantic.positive
        verdict.tone == PaceTone.Late -> semantic.warning
        verdict.tone == PaceTone.NoPlan -> colors.onSurfaceVariant
        else -> semantic.positive
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceContainerLowest)
            .padding(horizontal = spacing.md, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        SakuMono(
            text = "PACE",
            level = MonoLevel.Caption,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
        SakuMono(
            text = if (hasTarget) {
                "${formatUsd(goal.remainingCents, compact = true)} left \u00B7 " +
                    (goal.due?.shortLabel ?: "no deadline")
            } else {
                "Type a target and the plan follows"
            },
            level = MonoLevel.Small,
            color = colors.onSurface,
            maxLines = 2,
        )
        if (hasTarget) {
            SakuMono(
                text = when {
                    required == null -> "No deadline \u00B7 any pace works"
                    required == 0 -> "Nothing left to save \u00B7 release to ${goal.release.label.lowercase()}"
                    else -> "${formatUsd(required, compact = true)}/${goal.cadence.unit} for " +
                        "${goal.ticksLeft(today)} \u00D7 ${goal.cadence.unit}"
                },
                level = MonoLevel.Small,
                color = colors.onSurfaceVariant,
                maxLines = 2,
            )
            SakuMono(
                text = verdict.text,
                level = MonoLevel.Small,
                color = tone,
                maxLines = 2,
            )
        }
    }
}

/** `on pace` is real news and a missed month is a warning; everything else is a statement. */
private enum class PaceTone { OnPace, Late, NoPlan }

private data class PaceVerdict(val text: String, val tone: PaceTone)

private fun paceVerdict(goal: Goal, today: CalendarMonth): PaceVerdict {
    if (goal.remainingCents == 0) {
        return PaceVerdict("Target already covered", PaceTone.OnPace)
    }
    if (goal.contributionCents <= 0) {
        return PaceVerdict("No plan yet \u00B7 this goal will not fill itself", PaceTone.NoPlan)
    }
    val projected = goal.projectedMonth(today)
        ?: return PaceVerdict("No plan yet \u00B7 this goal will not fill itself", PaceTone.NoPlan)
    val plan = goal.planLabel
    val lands = "At $plan you land in ${projected.shortLabel}"
    val deadline = goal.due ?: return PaceVerdict("$lands \u00B7 no deadline", PaceTone.NoPlan)
    val late = deadline.monthsUntil(projected)
    return if (late > 0) {
        PaceVerdict(
            "$lands \u00B7 ${monthWord(late)} late",
            PaceTone.Late,
        )
    } else {
        PaceVerdict("$lands \u00B7 on pace", PaceTone.OnPace)
    }
}

/** `1 month late` / `4 months late` — the difference between a rounding mood and a reproach. */
private fun monthWord(months: Int): String = if (months == 1) "1 month" else "$months months"

/**
 * Where the money is earmarked from: a holding already in the vault, or nothing yet.
 *
 * Earmarking a holding marks the whole balance as funding the goal, which is what the vault's own
 * fixture does — the goal's progress and the holding's value are the same money seen twice, and the
 * goal header says so by counting funded rows rather than re-summing net worth.
 */
@Composable
private fun FundingSource(
    assets: List<Asset>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val options = remember(assets) {
        listOf(SakuDropdownOption(title = "Nothing yet", summary = "A target with no earmark")) +
            assets.map { asset ->
                SakuDropdownOption(
                    title = asset.name,
                    summary = "${asset.kind.label} \u00B7 ${asset.amountLabel}",
                )
            }
    }
    val index = assets.indexOfFirst { it.id == selectedId } + 1

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        SakuLabel(
            text = "Funded from",
            level = LabelLevel.Medium,
            color = colors.onSurfaceVariant,
        )
        SakuDropdown(
            options = options,
            selectedIndex = index,
            onSelect = { picked -> onSelect(assets.getOrNull(picked - 1)?.id) },
            label = "Funding source",
        )
    }
}

/** What the balance becomes once the deadline passes; the promise includes the destination. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReleasePicker(selected: GoalRelease, onSelect: (GoalRelease) -> Unit) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        SakuLabel(text = "On maturity", level = LabelLevel.Medium, color = colors.onSurfaceVariant)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            GoalRelease.entries.forEach { option ->
                SakuChip(
                    text = option.label,
                    variant = SakuChipVariant.Filter,
                    selected = option == selected,
                    onClick = { onSelect(option) },
                )
            }
        }
        SakuHairline()
    }
}

/** `4_000_000` → `40000` — a prefilled field should read like something a person typed. */
private fun plainAmount(cents: Int): String =
    if (cents % 100 == 0) (cents / 100).toString() else (cents / 100.0).toString()

/** One holding, as the funding row it becomes; the whole balance is earmarked. */
private fun Asset.toEarmark(): GoalFunding = GoalFunding(
    assetId = id,
    label = "Earmarked \u00B7 $name",
    amountCents = amountCents,
)

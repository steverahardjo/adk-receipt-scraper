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
import sjrah.saku.designsystem.LocalSakuCurrency
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuChromeScaffold
import sjrah.saku.designsystem.components.SakuChromeScrollDriver
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipPicker
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuDropdown
import sjrah.saku.designsystem.components.SakuDropdownOption
import sjrah.saku.designsystem.components.SakuFloatingHeader
import sjrah.saku.designsystem.components.SakuHairline
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuTextField
import sjrah.saku.designsystem.components.rememberSakuChromeState
import sjrah.saku.domain.Asset
import sjrah.saku.domain.CalendarMonth
import sjrah.saku.domain.Goal
import sjrah.saku.domain.amountInputText
import sjrah.saku.domain.GoalCadence
import sjrah.saku.domain.GoalFunding
import sjrah.saku.domain.GoalRelease
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.SakuCurrency
import sjrah.saku.domain.formatMoney
import sjrah.saku.domain.parseMoneyToCents
import sjrah.saku.domain.sampleToday
import sjrah.saku.domain.sanitizeMoneyInput
import sjrah.saku.localization.*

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
    val strings = SakuStrings.current
    val copy = strings.funds
    val labels = strings.labels
    val currency = LocalSakuCurrency.current

    var title by remember { mutableStateOf("") }
    var target by remember {
        mutableStateOf(initialTargetCents?.let { amountInputText(it, currency) }.orEmpty())
    }
    var hasDue by remember { mutableStateOf(true) }
    var due by remember { mutableStateOf(today.plusMonths(12)) }
    var cadence by remember { mutableStateOf(GoalCadence.Monthly) }
    var cadenceTouched by remember { mutableStateOf(false) }
    var contribution by remember { mutableStateOf("") }
    var release by remember { mutableStateOf(GoalRelease.Keep) }
    var sourceId by remember { mutableStateOf<String?>(null) }

    val targetCents = parseMoneyToCents(target, currency) ?: 0
    val contributionCents = parseMoneyToCents(contribution, currency) ?: 0
    val earmark = remember(sourceId, portfolio) { sourceId?.let(portfolio::asset) }
    val draft = Goal(
        id = "draft",
        title = title,
        targetCents = targetCents,
        due = if (hasDue) due else null,
        cadence = cadence,
        contributionCents = contributionCents,
        release = release,
        funding = listOfNotNull(earmark?.toEarmark(copy)),
    )
    val canSave = title.isNotBlank() && targetCents > 0

    fun applyTemplate(template: GoalTemplate) {
        // A template fills what is empty and nothing else: somebody halfway through typing their own
        // goal must not have it replaced by a chip they tapped to see what it said.
        if (title.isBlank()) title = template.title
        if (target.isBlank()) target = amountInputText(template.targetCents, currency)
        if (!cadenceTouched) cadence = template.cadence
    }

    fun save() {
        if (!canSave) return
        onSave(
            draft.copy(id = portfolio.nextGoalId(title.trim()), title = title.trim()),
        )
    }

    val chrome = rememberSakuChromeState()
    val scrollState = rememberScrollState()
    SakuChromeScrollDriver(scrollState, chrome)

    SakuChromeScaffold(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface),
        header = {
            SakuFloatingHeader(
                title = copy.newGoal,
                subtitle = copy.goalSubtitle,
                onBack = onBack,
                modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = spacing.sm),
                chrome = chrome,
            )
        },
    ) { topInset ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.pageMargin)
                .padding(top = topInset + spacing.lg, bottom = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            Templates(onSelect = ::applyTemplate)

            SakuTextField(
                value = title,
                onValueChange = { title = it },
                label = copy.whatFor,
                placeholder = copy.templateHouse,
            )

            SakuTextField(
                value = target,
                onValueChange = { target = sanitizeMoneyInput(it, currency) },
                label = copy.howMuch,
                placeholder = if (currency.decimals == 0) "0" else "0.00",
                prefix = currency.symbol,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )

            DuePicker(
                today = today,
                due = due,
                enabled = hasDue,
                onStep = { months -> due = due.plusMonths(months) },
                onToggleDue = { hasDue = it; if (it) due = maxOf(due, today) },
            )

            SakuChipPicker(
                options = GoalCadence.entries,
                selected = cadence,
                optionLabel = { labels.goalCadence(it) },
                onSelect = { cadence = it; cadenceTouched = true },
                heading = copy.interval,
            )

            SakuTextField(
                value = contribution,
                onValueChange = { contribution = sanitizeMoneyInput(it, currency) },
                label = copy.putAside,
                placeholder = draft.requiredPerTickCents(today)
                    ?.takeIf { it > 0 }
                    ?.let { amountInputText(it, currency) }
                    .orEmpty(),
                prefix = currency.symbol,
                trailingContent = {
                    SakuMono(
                        text = labels.goalCadenceUnit(cadence),
                        level = MonoLevel.Small,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )

            PaceReadout(goal = draft, today = today, hasTarget = targetCents > 0, currency = currency)

            FundingSource(
                assets = portfolio.assets,
                selectedId = sourceId,
                onSelect = { sourceId = it },
                currency = currency,
            )

            ReleasePicker(selected = release, onSelect = { release = it })

            SakuButton(
                text = copy.addGoal,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Templates(onSelect: (GoalTemplate) -> Unit) {
    val copy = SakuStrings.current.funds
    val templates = listOf(
        GoalTemplate(copy.templateEmergency, 1_000_000, GoalCadence.Monthly),
        GoalTemplate(copy.templateHouse, 4_000_000, GoalCadence.Monthly),
        GoalTemplate(copy.templateCar, 2_000_000, GoalCadence.Monthly),
        GoalTemplate(copy.templateTravel, 300_000, GoalCadence.Weekly),
        GoalTemplate(copy.templateGear, 150_000, GoalCadence.Weekly),
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(SakuTheme.spacing.sm),
    ) {
        templates.forEach { template ->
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
    val copy = SakuStrings.current.funds
    val labels = SakuStrings.current.labels

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SakuLabel(
                text = copy.byWhen,
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            SakuChip(
                text = labels.goalNoDate,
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
                contentDescription = copy.monthEarlier,
                onClick = { onStep(-1) },
                enabled = enabled && due > today,
            )
            SakuMono(
                text = if (enabled) labels.monthLabel(due) else copy.noDeadline,
                level = MonoLevel.Medium,
                color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            SakuIconButton(
                icon = SakuIcons.ChevronRight,
                contentDescription = copy.monthLater,
                onClick = { onStep(1) },
                enabled = enabled,
            )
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
private fun PaceReadout(
    goal: Goal,
    today: CalendarMonth,
    hasTarget: Boolean,
    currency: SakuCurrency,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.funds
    val labels = strings.labels

    val required = goal.requiredPerTickCents(today)
    val verdict = paceVerdict(goal, today, copy, labels, currency)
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
            text = copy.pace,
            level = MonoLevel.Caption,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
        SakuMono(
            text = if (hasTarget) {
                copy.paceRemainingTemplate.fill(
                    formatMoney(goal.remainingCents, currency, compact = true),
                    goal.due?.let { labels.monthShortLabel(it) } ?: copy.noDeadline,
                )
            } else {
                copy.typeTarget
            },
            level = MonoLevel.Small,
            color = colors.onSurface,
            maxLines = 2,
        )
        if (hasTarget) {
            SakuMono(
                text = when {
                    required == null -> copy.anyPace
                    required == 0 -> copy.nothingLeftTemplate.fill(labels.goalRelease(goal.release).lowercase())
                    else -> copy.perTickTemplate.fill(
                        formatMoney(required, currency, compact = true),
                        labels.goalCadenceUnit(goal.cadence),
                        goal.ticksLeft(today),
                        labels.goalCadenceUnit(goal.cadence),
                    )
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

private fun paceVerdict(
    goal: Goal,
    today: CalendarMonth,
    copy: FundsStrings,
    labels: LabelStrings,
    currency: SakuCurrency,
): PaceVerdict {
    if (goal.remainingCents == 0) {
        return PaceVerdict(copy.verdictCovered, PaceTone.OnPace)
    }
    if (goal.contributionCents <= 0) {
        return PaceVerdict(copy.verdictNoPlan, PaceTone.NoPlan)
    }
    val projected = goal.projectedMonth(today)
        ?: return PaceVerdict(copy.verdictNoPlan, PaceTone.NoPlan)
    val plan = labels.goalPlanLabel(goal, currency)
    val lands = copy.verdictLandsTemplate.fill(plan, labels.monthShortLabel(projected))
    val deadline = goal.due ?: return PaceVerdict(lands + copy.verdictNoDeadlineSuffix, PaceTone.NoPlan)
    val late = deadline.monthsUntil(projected)
    return if (late > 0) {
        val lateText = (if (late == 1) copy.lateOneTemplate else copy.lateManyTemplate).fill(late)
        PaceVerdict("$lands \u00B7 $lateText", PaceTone.Late)
    } else {
        PaceVerdict("$lands \u00B7 ${labels.paceOnPace}", PaceTone.OnPace)
    }
}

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
    currency: SakuCurrency,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.funds
    val labels = strings.labels
    val options = remember(assets, labels, copy, currency) {
        listOf(SakuDropdownOption(title = copy.nothingYet, summary = copy.noEarmark)) +
            assets.map { asset ->
                SakuDropdownOption(
                    title = asset.name,
                    summary = "${labels.assetKind(asset.kind)} \u00B7 ${asset.amountLabel(currency)}",
                )
            }
    }
    val index = assets.indexOfFirst { it.id == selectedId } + 1

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        SakuLabel(
            text = copy.fundedFrom,
            level = LabelLevel.Medium,
            color = colors.onSurfaceVariant,
        )
        SakuDropdown(
            options = options,
            selectedIndex = index,
            onSelect = { picked -> onSelect(assets.getOrNull(picked - 1)?.id) },
            label = copy.fundingSource,
        )
    }
}

/** What the balance becomes once the deadline passes; the promise includes the destination. */
@Composable
private fun ReleasePicker(selected: GoalRelease, onSelect: (GoalRelease) -> Unit) {
    val strings = SakuStrings.current
    val copy = strings.funds
    val labels = strings.labels
    Column(verticalArrangement = Arrangement.spacedBy(SakuTheme.spacing.sm)) {
        SakuChipPicker(
            options = GoalRelease.entries,
            selected = selected,
            optionLabel = { labels.goalRelease(it) },
            onSelect = onSelect,
            heading = copy.onMaturity,
        )
        SakuHairline()
    }
}

/** One holding, as the funding row it becomes; the whole balance is earmarked. */
private fun Asset.toEarmark(copy: FundsStrings): GoalFunding = GoalFunding(
    assetId = id,
    label = copy.earmarkedTemplate.fill(name),
    amountCents = amountCents,
)

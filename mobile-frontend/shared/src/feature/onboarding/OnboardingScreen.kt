package sjrah.saku.feature.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import sjrah.saku.designsystem.LocalSakuCurrency
import sjrah.saku.designsystem.SakuBrandIcons
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.HeadlineLevel
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuButtonVariant
import sjrah.saku.designsystem.components.SakuCard
import sjrah.saku.designsystem.components.SakuCardVariant
import sjrah.saku.designsystem.components.SakuChipPicker
import sjrah.saku.designsystem.components.SakuDisplay
import sjrah.saku.designsystem.components.SakuHeadline
import sjrah.saku.designsystem.components.SakuIconButton
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuListCard
import sjrah.saku.designsystem.components.SakuListRow
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuSectionHeader
import sjrah.saku.designsystem.components.SakuSwitch
import sjrah.saku.designsystem.components.SakuTextField
import sjrah.saku.designsystem.components.SakuText
import sjrah.saku.designsystem.components.SakuThemeToggle
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.domain.AssetKind
import sjrah.saku.domain.CalendarMonth
import sjrah.saku.domain.GoalCadence
import sjrah.saku.domain.Repeat
import sjrah.saku.domain.SakuCurrency
import sjrah.saku.domain.SakuLanguage
import sjrah.saku.domain.sampleToday
import sjrah.saku.domain.sanitizeMoneyInput
import sjrah.saku.localization.OnboardingStrings
import sjrah.saku.localization.SakuStrings
import sjrah.saku.localization.assetKind
import sjrah.saku.localization.capHint
import sjrah.saku.localization.dayLongLabel
import sjrah.saku.localization.example
import sjrah.saku.localization.fill
import sjrah.saku.localization.goalCadence
import sjrah.saku.localization.monthLabel
import sjrah.saku.localization.name
import sjrah.saku.localization.repeat

/**
 * The first-run wizard: seven questions, one per step, optional financial steps skippable.
 *
 * Step state lives here; the answers live in an [OnboardingDraft] the shell owns, so going back a
 * step never loses anything and finishing hands the shell one coherent draft to apply atomically.
 * Optional steps are skipped by clearing their answer, which is how "Skip for now" leaves the shell's
 * fixtures and preference switches untouched.
 *
 * @param initialStep opens the wizard on a later question — the screenshot harness uses it.
 * @param onDraftChange reports every edit upward so the shell can preview language and currency.
 * @param onFinish called with the finished draft; the shell applies it and opens Home.
 */
@Composable
fun OnboardingScreen(
    draft: OnboardingDraft,
    onDraftChange: (OnboardingDraft) -> Unit,
    onFinish: (OnboardingDraft) -> Unit,
    modifier: Modifier = Modifier,
    initialStep: OnboardingStep = OnboardingStep.SignIn,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.onboarding
    var step by remember { mutableStateOf(initialStep) }

    fun previousStep() {
        if (step == OnboardingStep.SignIn) {
            if (draft.provider != null) onDraftChange(draft.copy(provider = null))
        } else {
            step.previous()?.let { step = it }
        }
    }

    fun nextStep() {
        step.next()?.let { step = it }
    }

    fun skipStep() {
        val cleared = when (step) {
            OnboardingStep.SpendCap -> draft.copy(capInput = "")
            OnboardingStep.FirstAccount -> draft.copy(account = null)
            OnboardingStep.FirstGoal -> draft.copy(goal = null)
            OnboardingStep.ComingUp -> draft.copy(bill = null, reminders = null)
            else -> draft
        }
        onDraftChange(cleared)
        if (step == OnboardingStep.ComingUp) onFinish(cleared) else nextStep()
    }

    fun proceed() {
        if (!draft.canContinue(step)) return
        if (step == OnboardingStep.ComingUp) {
            onFinish(draft.copy(reminders = draft.reminders ?: ReminderPrefs()))
        } else {
            nextStep()
        }
    }

    when (step) {
        OnboardingStep.SignIn -> SignInStep(
            draft = draft,
            onDraftChange = onDraftChange,
            onBack = ::previousStep,
            onContinue = ::nextStep,
            modifier = modifier,
        )

        else -> Column(
            modifier = modifier
                .fillMaxSize()
                .background(colors.surface),
        ) {
            WizardHeader(
                step = step,
                showBack = true,
                onBack = ::previousStep,
                modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = spacing.sm),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.pageMargin)
                    .padding(top = spacing.lg, bottom = spacing.xl),
                verticalArrangement = Arrangement.spacedBy(spacing.section),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SakuHeadline(text = copy.titleFor(step), level = HeadlineLevel.Large)
                    SakuBody(
                        text = copy.blurbFor(step),
                        level = BodyLevel.Large,
                        color = colors.onSurfaceVariant,
                    )
                }
                when (step) {
                    OnboardingStep.Language -> LanguageStep(draft, onDraftChange)
                    OnboardingStep.Currency -> CurrencyStep(draft, onDraftChange)
                    OnboardingStep.SpendCap -> SpendCapStep(draft, onDraftChange)
                    OnboardingStep.FirstAccount -> FirstAccountStep(draft, onDraftChange)
                    OnboardingStep.FirstGoal -> FirstGoalStep(draft, onDraftChange)
                    OnboardingStep.ComingUp -> ComingUpStep(draft, onDraftChange)
                    OnboardingStep.SignIn -> Unit
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                SakuButton(
                    text = if (step == OnboardingStep.ComingUp) copy.finish else copy.continueLabel,
                    onClick = ::proceed,
                    enabled = draft.canContinue(step),
                    icon = if (step == OnboardingStep.ComingUp) SakuIcons.Check else SakuIcons.ArrowForward,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (step.canSkip) {
                    SakuButton(
                        text = copy.skip,
                        onClick = ::skipStep,
                        variant = SakuButtonVariant.Tonal,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private fun OnboardingStrings.titleFor(step: OnboardingStep): String = when (step) {
    OnboardingStep.SignIn -> namePrompt
    OnboardingStep.Language -> languageTitle
    OnboardingStep.Currency -> currencyTitle
    OnboardingStep.SpendCap -> capTitle
    OnboardingStep.FirstAccount -> accountTitle
    OnboardingStep.FirstGoal -> goalTitle
    OnboardingStep.ComingUp -> comingUpTitle
}

private fun OnboardingStrings.blurbFor(step: OnboardingStep): String = when (step) {
    OnboardingStep.SignIn -> nameBlurb
    OnboardingStep.Language -> languageBlurb
    OnboardingStep.Currency -> currencyBlurb
    OnboardingStep.SpendCap -> capBlurb
    OnboardingStep.FirstAccount -> accountBlurb
    OnboardingStep.FirstGoal -> goalBlurb
    OnboardingStep.ComingUp -> comingUpBlurb
}

/** Step counter and seven-segment progress rail, with back on every step after step 1. */
@Composable
private fun WizardHeader(
    step: OnboardingStep,
    showBack: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showBack) {
            SakuIconButton(
                icon = SakuIcons.ArrowBack,
                contentDescription = strings.app.back,
                onClick = onBack,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            SakuLabel(
                text = strings.onboarding.stepTemplate.fill(step.number, OnboardingStep.total),
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
            )
            WizardProgress(step = step.number, total = OnboardingStep.total)
        }
        SakuThemeToggle()
    }
}

@Composable
private fun WizardProgress(step: Int, total: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(SakuTheme.spacing.xs),
    ) {
        repeat(total) { index ->
            val done = index < step
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(SakuShapes.pill)
                    .background(
                        if (done) SakuTheme.colors.primary else SakuTheme.colors.surfaceContainerHigh,
                    ),
            )
        }
    }
}

/** Step 1: the Welcome hero with the provider stack, swapping to the name field on a provider tap. */
@Composable
private fun SignInStep(
    draft: OnboardingDraft,
    onDraftChange: (OnboardingDraft) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val copy = strings.onboarding
    val welcome = strings.welcome
    val provider = draft.provider

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surfaceContainerLowest),
    ) {
        OnboardingBackdrop(modifier = Modifier.matchParentSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = spacing.pageMargin, vertical = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.section),
        ) {
            WizardHeader(
                step = OnboardingStep.SignIn,
                showBack = provider != null,
                onBack = onBack,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GradientLogoBadge()
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SakuTitle(text = strings.app.name, level = TitleLevel.Medium, maxLines = 1)
                    if (provider != null) {
                        SakuLabel(
                            text = copy.signedInWithTemplate.fill(provider.name),
                            level = LabelLevel.Small,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                SakuLabel(
                    text = welcome.getStarted,
                    level = LabelLevel.Medium,
                    color = colors.primary,
                )
                SakuDisplay(
                    text = welcome.heading,
                    mobile = false,
                    numeric = false,
                    textAlign = TextAlign.End,
                )
                SakuDisplay(
                    text = welcome.placeholder,
                    mobile = false,
                    numeric = false,
                    color = colors.primary,
                    textAlign = TextAlign.End,
                )
                SakuBody(
                    text = if (provider == null) welcome.pickAccount else copy.nameBlurb,
                    level = BodyLevel.Large,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.End,
                )
            }

            if (provider == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    ProviderButton(
                        label = welcome.continueGithub,
                        icon = SakuBrandIcons.GitHub,
                        iconTint = colors.onSurface,
                        onClick = { onDraftChange(draft.copy(provider = SignInProvider.GitHub)) },
                    )
                    ProviderButton(
                        label = welcome.continueGoogle,
                        icon = SakuBrandIcons.Google,
                        iconTint = Color.Unspecified,
                        onClick = { onDraftChange(draft.copy(provider = SignInProvider.Google)) },
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    SakuLabel(
                        text = copy.namePrompt,
                        level = LabelLevel.Medium,
                        color = colors.onSurface,
                    )
                    SakuTextField(
                        value = draft.name,
                        onValueChange = { onDraftChange(draft.copy(name = it)) },
                        label = copy.nameLabel,
                        placeholder = copy.namePlaceholder,
                    )
                    SakuButton(
                        text = copy.continueLabel,
                        onClick = onContinue,
                        enabled = draft.canContinue(OnboardingStep.SignIn),
                        icon = SakuIcons.ArrowForward,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** Step 2: the same language rows the settings picker uses. */
@Composable
private fun LanguageStep(
    draft: OnboardingDraft,
    onDraftChange: (OnboardingDraft) -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current

    SakuListCard {
        Column(
            modifier = Modifier.padding(
                start = spacing.lg,
                top = spacing.md,
                end = spacing.lg,
                bottom = spacing.sm,
            ),
        ) {
            SakuText(
                text = strings.app.languageHelp,
                style = SakuTheme.type.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        SakuLanguage.entries.forEachIndexed { index, language ->
            SakuListRow(
                title = language.label,
                subtitle = language.tag,
                icon = SakuIcons.Translate,
                showDivider = index > 0,
                trailing = {
                    if (draft.language == language) {
                        Icon(
                            imageVector = SakuIcons.Check,
                            contentDescription = strings.app.selected,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                onClick = { onDraftChange(draft.copy(language = language)) },
            )
        }
    }
}

/** Step 3: three currency cards, each showing a figure in its own grouping and decimals. */
@Composable
private fun CurrencyStep(
    draft: OnboardingDraft,
    onDraftChange: (OnboardingDraft) -> Unit,
) {
    val strings = SakuStrings.current
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        SakuCurrency.entries.forEach { currency ->
            OptionCard(
                title = strings.onboarding.currencyOptionTemplate.fill(
                    currency.code,
                    strings.currency.name(currency),
                    currency.symbol,
                ),
                subtitle = strings.currency.example(currency),
                selected = draft.currency == currency,
                onClick = { onDraftChange(draft.copy(currency = currency)) },
            )
        }
    }
}

/** Step 4: one cap field in the chosen currency; Continue needs a positive figure, Skip clears it. */
@Composable
private fun SpendCapStep(
    draft: OnboardingDraft,
    onDraftChange: (OnboardingDraft) -> Unit,
) {
    val currency = LocalSakuCurrency.current
    val strings = SakuStrings.current

    SakuTextField(
        value = draft.capInput,
        onValueChange = { onDraftChange(draft.copy(capInput = sanitizeMoneyInput(it, currency))) },
        label = strings.budgets.monthlyCap,
        placeholder = strings.currency.capHint(currency),
        prefix = currency.symbol,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

/** Step 5: the first liquid account — kind, name, institution, figure, and owed direction for Credit. */
@Composable
private fun FirstAccountStep(
    draft: OnboardingDraft,
    onDraftChange: (OnboardingDraft) -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val currency = LocalSakuCurrency.current
    val account = draft.account ?: AccountDraft()
    val update: (AccountDraft) -> Unit = { onDraftChange(draft.copy(account = it)) }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        SakuChipPicker(
            options = OnboardingAccountKinds,
            selected = account.kind,
            optionLabel = { strings.labels.assetKind(it) },
            onSelect = { picked ->
                update(account.copy(kind = picked, owed = picked == AssetKind.Credit))
            },
            heading = strings.funds.kind,
        )
        SakuTextField(
            value = account.name,
            onValueChange = { update(account.copy(name = it)) },
            label = strings.funds.nameLabel,
            placeholder = strings.onboarding.accountNamePlaceholder,
        )
        SakuTextField(
            value = account.institution,
            onValueChange = { update(account.copy(institution = it)) },
            label = strings.funds.institutionDetail,
            placeholder = strings.onboarding.accountInstitutionPlaceholder,
        )
        SakuTextField(
            value = account.amountInput,
            onValueChange = { update(account.copy(amountInput = sanitizeMoneyInput(it, currency))) },
            label = if (account.kind == AssetKind.Credit) {
                strings.funds.statementBalance
            } else {
                strings.funds.currentValue
            },
            placeholder = if (currency.decimals == 0) "0" else "0.00",
            prefix = currency.symbol,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        if (account.kind == AssetKind.Credit) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    SakuLabel(
                        text = strings.funds.iOwe,
                        level = LabelLevel.Medium,
                        color = colors.onSurface,
                    )
                    SakuMono(
                        text = strings.funds.iOweHelp,
                        level = MonoLevel.Small,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
                SakuSwitch(
                    checked = account.owed,
                    onCheckedChange = { update(account.copy(owed = it)) },
                )
            }
        }
    }
}

/** Step 6: the first goal — title, target, month, cadence and contribution per tick. */
@Composable
private fun FirstGoalStep(
    draft: OnboardingDraft,
    onDraftChange: (OnboardingDraft) -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val currency = LocalSakuCurrency.current
    val goal = draft.goal ?: GoalDraft()
    val update: (GoalDraft) -> Unit = { onDraftChange(draft.copy(goal = it)) }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        SakuTextField(
            value = goal.title,
            onValueChange = { update(goal.copy(title = it)) },
            label = strings.funds.whatFor,
            placeholder = strings.funds.templateEmergency,
        )
        SakuTextField(
            value = goal.targetInput,
            onValueChange = { update(goal.copy(targetInput = sanitizeMoneyInput(it, currency))) },
            label = strings.funds.howMuch,
            placeholder = if (currency.decimals == 0) "0" else "0.00",
            prefix = currency.symbol,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            SakuLabel(
                text = strings.funds.byWhen,
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SakuIconButton(
                    icon = SakuIcons.ChevronLeft,
                    contentDescription = strings.funds.monthEarlier,
                    onClick = { update(goal.copy(due = goal.due.previous())) },
                    enabled = goal.due > CalendarMonth.of(sampleToday),
                )
                SakuMono(
                    text = strings.labels.monthLabel(goal.due),
                    level = MonoLevel.Medium,
                    color = colors.onSurface,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                SakuIconButton(
                    icon = SakuIcons.ChevronRight,
                    contentDescription = strings.funds.monthLater,
                    onClick = { update(goal.copy(due = goal.due.next())) },
                )
            }
        }
        SakuChipPicker(
            options = GoalCadence.entries,
            selected = goal.cadence,
            optionLabel = { strings.labels.goalCadence(it) },
            onSelect = { update(goal.copy(cadence = it)) },
            heading = strings.funds.interval,
        )
        SakuTextField(
            value = goal.contributionInput,
            onValueChange = { update(goal.copy(contributionInput = sanitizeMoneyInput(it, currency))) },
            label = strings.funds.putAside,
            placeholder = if (currency.decimals == 0) "0" else "0.00",
            prefix = currency.symbol,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
    }
}

/** Step 7: the first bill and the two reminder switches. */
@Composable
private fun ComingUpStep(
    draft: OnboardingDraft,
    onDraftChange: (OnboardingDraft) -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val strings = SakuStrings.current
    val currency = LocalSakuCurrency.current
    val bill = draft.bill ?: BillDraft()
    val reminders = draft.reminders ?: ReminderPrefs()
    val update: (BillDraft) -> Unit = { onDraftChange(draft.copy(bill = it)) }
    val updateReminders: (ReminderPrefs) -> Unit = { onDraftChange(draft.copy(reminders = it)) }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        SakuTextField(
            value = bill.title,
            onValueChange = { update(bill.copy(title = it)) },
            label = strings.commitment.what,
            placeholder = strings.commitment.placeholderElectricity,
        )
        SakuTextField(
            value = bill.amountInput,
            onValueChange = { update(bill.copy(amountInput = sanitizeMoneyInput(it, currency))) },
            label = strings.commitment.howMuch,
            placeholder = if (currency.decimals == 0) "0" else "0.00",
            prefix = currency.symbol,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            SakuLabel(
                text = strings.commitment.whenLabel,
                level = LabelLevel.Medium,
                color = colors.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SakuIconButton(
                    icon = SakuIcons.ChevronLeft,
                    contentDescription = strings.commitment.previousDay,
                    onClick = { update(bill.copy(dueDay = bill.dueDay.plusDays(-1))) },
                    enabled = bill.dueDay > sampleToday,
                )
                SakuMono(
                    text = strings.labels.dayLongLabel(bill.dueDay),
                    level = MonoLevel.Medium,
                    color = colors.onSurface,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                SakuIconButton(
                    icon = SakuIcons.ChevronRight,
                    contentDescription = strings.commitment.nextDay,
                    onClick = { update(bill.copy(dueDay = bill.dueDay.plusDays(1))) },
                )
            }
        }
        SakuChipPicker(
            options = Repeat.entries,
            selected = bill.repeat,
            optionLabel = { strings.labels.repeat(it) },
            onSelect = { update(bill.copy(repeat = it)) },
            heading = strings.commitment.repeats,
        )
        SakuSectionHeader(title = strings.onboarding.remindersHeading)
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            ReminderRow(
                title = strings.settings.billDates,
                subtitle = strings.settings.billDatesSubtitle,
                checked = reminders.billDateAlerts,
                onCheckedChange = { updateReminders(reminders.copy(billDateAlerts = it)) },
            )
            ReminderRow(
                title = strings.settings.budgetLimit,
                subtitle = strings.settings.budgetLimitSubtitle,
                checked = reminders.budgetAlerts,
                onCheckedChange = { updateReminders(reminders.copy(budgetAlerts = it)) },
            )
        }
    }
}

@Composable
private fun ReminderRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            SakuLabel(text = title, level = LabelLevel.Medium, color = colors.onSurface)
            SakuMono(
                text = subtitle,
                level = MonoLevel.Small,
                color = colors.onSurfaceVariant,
                maxLines = 2,
            )
        }
        SakuSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun OptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val container by animateColorAsState(
        targetValue = if (selected) colors.surfaceContainer else colors.surfaceContainerLow,
        animationSpec = tween(SakuTheme.motion.stateChangeDurationMillis),
        label = "OnboardingOption container",
    )

    SakuCard(
        variant = SakuCardVariant.Action,
        onClick = onClick,
        containerColor = container,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                SakuTitle(text = title, level = TitleLevel.Medium, maxLines = 1)
                SakuMono(
                    text = subtitle,
                    level = MonoLevel.Small,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Icon(
                imageVector = if (selected) SakuIcons.CheckCircle else SakuIcons.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) colors.primary else colors.outline,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

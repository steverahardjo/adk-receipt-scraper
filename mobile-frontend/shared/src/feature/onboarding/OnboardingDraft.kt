package sjrah.saku.feature.onboarding

import sjrah.saku.domain.Asset
import sjrah.saku.domain.AssetKind
import sjrah.saku.domain.CalendarDay
import sjrah.saku.domain.CalendarMonth
import sjrah.saku.domain.Commitment
import sjrah.saku.domain.CommitmentKind
import sjrah.saku.domain.CommitmentLedger
import sjrah.saku.domain.Goal
import sjrah.saku.domain.GoalCadence
import sjrah.saku.domain.GoalRelease
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.Repeat
import sjrah.saku.domain.SakuCurrency
import sjrah.saku.domain.SakuLanguage
import sjrah.saku.domain.SakuUser
import sjrah.saku.domain.parseMoneyToCents
import sjrah.saku.domain.sampleMonth
import sjrah.saku.domain.sampleToday

/** The seven setup questions, in the order the wizard asks them. */
enum class OnboardingStep(val number: Int) {
    SignIn(1),
    Language(2),
    Currency(3),
    SpendCap(4),
    FirstAccount(5),
    FirstGoal(6),
    ComingUp(7),
    ;

    /** Steps 4–7 are optional: skipping one leaves the shell's defaults untouched. */
    val canSkip: Boolean get() = number >= SpendCap.number

    fun next(): OnboardingStep? = entries.getOrNull(ordinal + 1)

    fun previous(): OnboardingStep? = entries.getOrNull(ordinal - 1)

    companion object {
        val total: Int get() = entries.size
    }
}

/**
 * The provider buttons are tap-through stubs; the choice only shapes the placeholder email the
 * profile card shows until real authentication exists.
 */
enum class SignInProvider(val domain: String) {
    GitHub("users.noreply.github.com"),
    Google("gmail.com"),
    ;

    /** `sara.rahmawati@users.noreply.github.com` / `sara.rahmawati@gmail.com`. */
    fun stubEmail(name: String): String = "${name.slug()}@$domain"
}

/** Lowercase dot-joined words: `Sara Rahmawati` → `sara.rahmawati`; empty names fall back to `user`. */
fun String.slug(): String = trim()
    .lowercase()
    .split(Regex("\\s+"))
    .map { word -> word.filter(Char::isLetterOrDigit) }
    .filter { it.isNotEmpty() }
    .joinToString(".")
    .ifEmpty { "user" }

/** The liquid kinds the first-account step offers; illiquid holdings are not asked at setup. */
val OnboardingAccountKinds: List<AssetKind> = listOf(
    AssetKind.Debit,
    AssetKind.Credit,
    AssetKind.EWallet,
)

/** Step 5's answer: one account to add to the vault, typed as the amount field shows it. */
data class AccountDraft(
    val kind: AssetKind = AssetKind.Debit,
    val name: String = "",
    val institution: String = "",
    val amountInput: String = "",
    /** Credit only: whether the figure is what is owed rather than the statement balance. */
    val owed: Boolean = false,
) {
    fun amountCents(currency: SakuCurrency): Int? = parseMoneyToCents(amountInput, currency)

    fun isValid(currency: SakuCurrency): Boolean {
        val cents = amountCents(currency) ?: return false
        return kind in OnboardingAccountKinds && name.isNotBlank() && cents > 0
    }

    /**
     * The holding this answer adds; null when the draft is not valid yet.
     *
     * A credit card that is owed stores a negative figure, the same shape
     * [sjrah.saku.feature.funds.AddAssetScreen] writes, so liquid totals stay net of card debt.
     */
    fun toAsset(
        portfolio: PortfolioSnapshot,
        currency: SakuCurrency,
        owedLabel: String = "Owed",
    ): Asset? {
        if (!isValid(currency)) return null
        val magnitude = amountCents(currency) ?: return null
        val signed = if (kind == AssetKind.Credit && owed) -magnitude else magnitude
        return Asset(
            id = portfolio.nextId(name.trim()),
            kind = kind,
            name = name.trim(),
            institution = institution.trim(),
            mask = "",
            amountCents = signed,
            deltaLabel = if (signed < 0) owedLabel else "",
            deltaPositive = signed >= 0,
        )
    }
}

/** Step 6's answer: the first savings goal, unfunded and kept on maturity. */
data class GoalDraft(
    val title: String = "",
    val targetInput: String = "",
    val due: CalendarMonth = sampleMonth.plusMonths(12),
    val cadence: GoalCadence = GoalCadence.Monthly,
    val contributionInput: String = "",
) {
    fun targetCents(currency: SakuCurrency): Int = parseMoneyToCents(targetInput, currency) ?: 0

    fun contributionCents(currency: SakuCurrency): Int =
        parseMoneyToCents(contributionInput, currency) ?: 0

    fun isValid(currency: SakuCurrency): Boolean =
        title.isNotBlank() && targetCents(currency) > 0

    fun toGoal(portfolio: PortfolioSnapshot, currency: SakuCurrency): Goal? {
        if (!isValid(currency)) return null
        return Goal(
            id = portfolio.nextGoalId(title.trim()),
            title = title.trim(),
            targetCents = targetCents(currency),
            due = due,
            cadence = cadence,
            contributionCents = contributionCents(currency),
            release = GoalRelease.Keep,
            funding = emptyList(),
        )
    }
}

/** Step 7's answer: the first thing coming up. */
data class BillDraft(
    val title: String = "",
    val amountInput: String = "",
    val dueDay: CalendarDay = sampleToday.plusDays(7),
    val repeat: Repeat = Repeat.Once,
) {
    fun amountCents(currency: SakuCurrency): Int? = parseMoneyToCents(amountInput, currency)

    fun isValid(currency: SakuCurrency): Boolean {
        val cents = amountCents(currency) ?: return false
        return title.isNotBlank() && cents > 0
    }

    /**
     * The commitment this answer appends; null when the draft is not valid yet.
     *
     * Anything that repeats is filed as a subscription and anything one-off as a bill, matching
     * [sjrah.saku.feature.commitment.AddCommitmentScreen]. Pocket defaults to Utilities.
     */
    fun toCommitment(ledger: CommitmentLedger, currency: SakuCurrency): Commitment? {
        if (!isValid(currency)) return null
        return Commitment(
            id = ledger.nextId(title.trim()),
            title = title.trim(),
            kind = if (repeat == Repeat.Once) CommitmentKind.Bill else CommitmentKind.Subscription,
            dueDay = dueDay,
            amountCents = amountCents(currency),
            pocket = "Utilities",
            repeat = repeat,
        )
    }
}

/** The two reminder switches step 7 can set; absent when the step is skipped. */
data class ReminderPrefs(
    val billDateAlerts: Boolean = false,
    val budgetAlerts: Boolean = true,
)

/**
 * Everything the wizard has collected so far.
 *
 * Kept as one value so going back a step never loses an answer and finishing applies one coherent
 * result. Optional steps are nullable: a skipped step is absent (null) and leaves the shell's
 * fixtures and preference switches exactly as they were.
 */
data class OnboardingDraft(
    val provider: SignInProvider? = null,
    val name: String = "",
    val language: SakuLanguage = SakuLanguage.English,
    val currency: SakuCurrency = SakuCurrency.Usd,
    val capInput: String = "",
    val account: AccountDraft? = null,
    val goal: GoalDraft? = null,
    val bill: BillDraft? = null,
    val reminders: ReminderPrefs? = null,
) {
    fun capCents(currency: SakuCurrency = this.currency): Int? = parseMoneyToCents(capInput, currency)

    /** Whether Continue is allowed on [step]; skipping is governed by [OnboardingStep.canSkip]. */
    fun canContinue(step: OnboardingStep): Boolean = when (step) {
        OnboardingStep.SignIn -> provider != null && name.isNotBlank()
        OnboardingStep.Language -> true
        OnboardingStep.Currency -> true
        OnboardingStep.SpendCap -> (capCents() ?: 0) > 0
        OnboardingStep.FirstAccount -> account?.isValid(currency) == true
        OnboardingStep.FirstGoal -> goal?.isValid(currency) == true
        OnboardingStep.ComingUp -> bill?.isValid(currency) == true
    }

    /** The profile this wizard signs in as; placeholder email until provider auth is real. */
    fun toUser(): SakuUser = SakuUser(
        name = name.trim(),
        email = provider?.stubEmail(name).orEmpty(),
        plan = "Personal",
        memberSince = sampleMonth.shortLabel,
    )
}

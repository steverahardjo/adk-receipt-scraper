package sjrah.saku.feature.onboarding

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import sjrah.saku.domain.AssetKind
import sjrah.saku.domain.CalendarDay
import sjrah.saku.domain.CalendarMonth
import sjrah.saku.domain.CommitmentKind
import sjrah.saku.domain.GoalCadence
import sjrah.saku.domain.GoalRelease
import sjrah.saku.domain.Repeat
import sjrah.saku.domain.SakuCurrency
import sjrah.saku.domain.SakuLanguage
import sjrah.saku.domain.plus
import sjrah.saku.domain.sampleCommitments
import sjrah.saku.domain.samplePortfolio

class OnboardingDraftTest {

    @Test
    fun `seven steps clamp back and skip only the optional four`() {
        assertEquals(7, OnboardingStep.total)
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7), OnboardingStep.entries.map { it.number })
        assertEquals(OnboardingStep.Language, OnboardingStep.SignIn.next())
        assertNull(OnboardingStep.ComingUp.next())
        assertNull(OnboardingStep.SignIn.previous())
        assertEquals(OnboardingStep.SignIn, OnboardingStep.Language.previous())

        assertEquals(
            listOf(false, false, false, true, true, true, true),
            OnboardingStep.entries.map { it.canSkip },
        )
    }

    @Test
    fun `sign in needs a provider and a non-blank name`() {
        assertFalse(OnboardingDraft(provider = SignInProvider.GitHub, name = "  ").canContinue(OnboardingStep.SignIn))
        assertFalse(OnboardingDraft(provider = null, name = "Sara").canContinue(OnboardingStep.SignIn))
        assertTrue(
            OnboardingDraft(provider = SignInProvider.GitHub, name = "Sara").canContinue(OnboardingStep.SignIn),
        )
    }

    @Test
    fun `the placeholder email is the name slug at the provider's domain`() {
        assertEquals(
            "sara.rahmawati@users.noreply.github.com",
            SignInProvider.GitHub.stubEmail("Sara Rahmawati"),
        )
        assertEquals("sara.rahmawati@gmail.com", SignInProvider.Google.stubEmail("  Sara   Rahmawati "))
        assertEquals("sara@users.noreply.github.com", SignInProvider.GitHub.stubEmail("Sara"))
        assertEquals("user@gmail.com", SignInProvider.Google.stubEmail("!!!"))
        assertEquals("user@gmail.com", SignInProvider.Google.stubEmail(""))
    }

    @Test
    fun `the signed-in profile is built from the wizard's name and provider`() {
        val user = OnboardingDraft(
            provider = SignInProvider.Google,
            name = "  Sara Rahmawati  ",
            language = SakuLanguage.Indonesian,
        ).toUser()
        assertEquals("Sara Rahmawati", user.name)
        assertEquals("sara.rahmawati@gmail.com", user.email)
        assertEquals("Personal", user.plan)
        assertEquals("Dec 2026", user.memberSince)
    }

    @Test
    fun `language and currency steps always continue`() {
        val draft = OnboardingDraft()
        assertTrue(draft.canContinue(OnboardingStep.Language))
        assertTrue(draft.canContinue(OnboardingStep.Currency))
    }

    @Test
    fun `the cap must parse to a positive figure in the chosen currency`() {
        assertFalse(OnboardingDraft(capInput = "").canContinue(OnboardingStep.SpendCap))
        assertFalse(OnboardingDraft(capInput = "0").canContinue(OnboardingStep.SpendCap))
        assertFalse(OnboardingDraft(capInput = "abc").canContinue(OnboardingStep.SpendCap))
        assertTrue(OnboardingDraft(capInput = "3,000").canContinue(OnboardingStep.SpendCap))

        val rupiah = OnboardingDraft(currency = SakuCurrency.Idr, capInput = "5,000,000")
        assertEquals(500_000_000, rupiah.capCents())
        assertEquals(5_000_000, rupiah.capCents(SakuCurrency.Idr)?.div(100))
        assertTrue(rupiah.canContinue(OnboardingStep.SpendCap))

        val euro = OnboardingDraft(currency = SakuCurrency.Eur, capInput = "2500.50")
        assertEquals(250_050, euro.capCents())
    }

    @Test
    fun `the first account builds a debit, an e-wallet or an owed card`() {
        val debit = AccountDraft(
            kind = AssetKind.Debit,
            name = "  Wallet  ",
            institution = "  Bank  ",
            amountInput = "1,250.50",
        )
        assertTrue(debit.isValid(SakuCurrency.Usd))
        val built = assertNotNull(debit.toAsset(samplePortfolio, SakuCurrency.Usd))
        assertEquals("wallet", built.id)
        assertEquals("Wallet", built.name)
        assertEquals("Bank", built.institution)
        assertEquals("", built.mask)
        assertEquals(125_050, built.amountCents)
        assertEquals("", built.deltaLabel)

        val card = AccountDraft(
            kind = AssetKind.Credit,
            name = "Visa",
            amountInput = "420.50",
            owed = true,
        )
        val owed = assertNotNull(card.toAsset(samplePortfolio, SakuCurrency.Usd, owedLabel = "Owed"))
        assertEquals(-42_050, owed.amountCents)
        assertEquals("Owed", owed.deltaLabel)
        assertFalse(owed.deltaPositive)

        val cardNotOwed = card.copy(owed = false)
        val positive = assertNotNull(cardNotOwed.toAsset(samplePortfolio, SakuCurrency.Usd))
        assertEquals(42_050, positive.amountCents)
        assertTrue(positive.deltaPositive)

        val rupiah = AccountDraft(
            kind = AssetKind.EWallet,
            name = "GoPay",
            amountInput = "250000",
        )
        assertEquals(
            25_000_000,
            rupiah.toAsset(samplePortfolio, SakuCurrency.Idr)?.amountCents,
        )
    }

    @Test
    fun `the first account rejects blank names, missing figures and illiquid kinds`() {
        assertFalse(AccountDraft(name = "", amountInput = "100").isValid(SakuCurrency.Usd))
        assertFalse(AccountDraft(name = "Bank", amountInput = "").isValid(SakuCurrency.Usd))
        assertFalse(AccountDraft(name = "Bank", amountInput = "0").isValid(SakuCurrency.Usd))
        assertFalse(
            AccountDraft(kind = AssetKind.Property, name = "House", amountInput = "100")
                .isValid(SakuCurrency.Usd),
        )
        assertFalse(OnboardingDraft().canContinue(OnboardingStep.FirstAccount))
        assertNull(
            AccountDraft(name = "Bank", amountInput = "").toAsset(samplePortfolio, SakuCurrency.Usd),
        )
    }

    @Test
    fun `an added account id gets a suffix when a holding already has that name`() {
        val first = AccountDraft(name = "Wallet", amountInput = "100")
            .toAsset(samplePortfolio, SakuCurrency.Usd)!!
        val second = AccountDraft(name = "Wallet", amountInput = "200")
            .toAsset(samplePortfolio + first, SakuCurrency.Usd)!!
        assertEquals("wallet", first.id)
        assertEquals("wallet-2", second.id)
    }

    @Test
    fun `the first goal is unfunded, kept on maturity and defaults to twelve months out`() {
        val draft = GoalDraft(title = "Emergency", targetInput = "10,000", contributionInput = "200")
        assertTrue(draft.isValid(SakuCurrency.Usd))
        val goal = assertNotNull(draft.toGoal(samplePortfolio, SakuCurrency.Usd))
        assertEquals("emergency", goal.id)
        assertEquals("Emergency", goal.title)
        assertEquals(1_000_000, goal.targetCents)
        assertEquals(CalendarMonth(2027, 12), goal.due)
        assertEquals(GoalCadence.Monthly, goal.cadence)
        assertEquals(20_000, goal.contributionCents)
        assertEquals(GoalRelease.Keep, goal.release)
        assertTrue(goal.funding.isEmpty())
        assertEquals(0, goal.fundedCents)
        assertFalse(OnboardingDraft().canContinue(OnboardingStep.FirstGoal))
    }

    @Test
    fun `a goal can be saved with no contribution plan yet`() {
        val draft = GoalDraft(title = "Trip", targetInput = "300", contributionInput = "")
        val goal = assertNotNull(draft.toGoal(samplePortfolio, SakuCurrency.Usd))
        assertEquals(0, goal.contributionCents)
        assertNull(goal.projectedMonth(CalendarMonth(2026, 12)))
    }

    @Test
    fun `a goal needs a title and a positive target`() {
        assertFalse(GoalDraft(title = "", targetInput = "100").isValid(SakuCurrency.Usd))
        assertFalse(GoalDraft(title = "Trip", targetInput = "").isValid(SakuCurrency.Usd))
        assertFalse(GoalDraft(title = "Trip", targetInput = "0").isValid(SakuCurrency.Usd))
    }

    @Test
    fun `the first bill files a one-off as a bill and a repeating one as a subscription`() {
        val once = BillDraft(title = "Water bill", amountInput = "45.00", repeat = Repeat.Once)
        assertTrue(once.isValid(SakuCurrency.Usd))
        val bill = assertNotNull(once.toCommitment(sampleCommitments, SakuCurrency.Usd))
        assertEquals("waterbill", bill.id)
        assertEquals(CommitmentKind.Bill, bill.kind)
        assertEquals(4_500, bill.amountCents)
        assertEquals("Utilities", bill.pocket)
        assertEquals(Repeat.Once, bill.repeat)
        assertEquals(CalendarDay(2026, 12, 20), bill.dueDay)

        val monthly = once.copy(repeat = Repeat.Monthly)
        assertEquals(
            CommitmentKind.Subscription,
            monthly.toCommitment(sampleCommitments, SakuCurrency.Usd)!!.kind,
        )
        val yearly = once.copy(repeat = Repeat.Yearly)
        assertEquals(
            CommitmentKind.Subscription,
            yearly.toCommitment(sampleCommitments, SakuCurrency.Usd)!!.kind,
        )
    }

    @Test
    fun `a bill needs a title and a positive figure`() {
        assertFalse(BillDraft(title = "", amountInput = "10").isValid(SakuCurrency.Usd))
        assertFalse(BillDraft(title = "Water", amountInput = "").isValid(SakuCurrency.Usd))
        assertFalse(BillDraft(title = "Water", amountInput = "0").isValid(SakuCurrency.Usd))
        assertFalse(OnboardingDraft().canContinue(OnboardingStep.ComingUp))
        assertEquals(
            1_500_000,
            BillDraft(title = "Water", amountInput = "15000")
                .toCommitment(sampleCommitments, SakuCurrency.Idr)!!.amountCents,
        )
    }

    @Test
    fun `a bill id is allocated against the shell's ledger`() {
        val draft = BillDraft(title = "Water bill", amountInput = "45")
        val first = draft.toCommitment(sampleCommitments, SakuCurrency.Usd)!!
        val second = draft.toCommitment(sampleCommitments + first, SakuCurrency.Usd)!!
        assertEquals("waterbill", first.id)
        assertEquals("waterbill-2", second.id)
    }

    @Test
    fun `reminder switches default to bill alerts off and budget alerts on`() {
        val prefs = ReminderPrefs()
        assertFalse(prefs.billDateAlerts)
        assertTrue(prefs.budgetAlerts)
        assertNull(OnboardingDraft().reminders)
    }
}

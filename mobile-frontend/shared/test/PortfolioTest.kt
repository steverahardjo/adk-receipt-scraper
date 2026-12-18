package sjrah.saku.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PortfolioTest {

    @Test
    fun `liquid total is net of card debt`() {
        assertEquals(1_425_000, samplePortfolio.liquidCents)
        assertEquals(185_000 + 1_240_000 + 42_050 - 42_050, samplePortfolio.liquidCents)
    }

    @Test
    fun `net worth is the two lanes added up`() {
        assertEquals(2_860_000, samplePortfolio.illiquidCents)
        assertEquals(
            samplePortfolio.liquidCents + samplePortfolio.illiquidCents,
            samplePortfolio.netWorthCents,
        )
    }

    @Test
    fun `net worth agrees with the last net-worth reading`() {
        // The Home hero prints this figure over a chart whose last point is sampleNetWorth's; if the
        // fixture drifts, the scariest possible bug is a hero that disagrees with its own graph.
        assertEquals(sampleNetWorth.currentCents, samplePortfolio.netWorthCents)
    }

    @Test
    fun `groups follow declaration order and omit empty kinds`() {
        assertEquals(
            listOf(AssetKind.Debit, AssetKind.Credit, AssetKind.EWallet),
            samplePortfolio.groups(Liquidity.Liquid).map { it.kind },
        )
        assertEquals(
            listOf(
                AssetKind.Property,
                AssetKind.Vehicle,
                AssetKind.Metal,
                AssetKind.Equity,
                AssetKind.Fund,
            ),
            samplePortfolio.groups(Liquidity.Illiquid).map { it.kind },
        )
        assertEquals(AssetKind.entries.size, samplePortfolio.groups(Liquidity.Liquid).size +
            samplePortfolio.groups(Liquidity.Illiquid).size)
    }

    @Test
    fun `a group subtotal is the sum of its holdings`() {
        val credit = samplePortfolio.groups(Liquidity.Liquid).first { it.kind == AssetKind.Credit }
        assertEquals(-42_050, credit.subtotalCents)
        assertEquals(credit.subtotalCents, credit.assets.sumOf { it.amountCents })
    }

    @Test
    fun `counts match the holdings in each lane`() {
        assertEquals(4, samplePortfolio.count(Liquidity.Liquid))
        assertEquals(5, samplePortfolio.count(Liquidity.Illiquid))
        assertEquals(samplePortfolio.assets.size, samplePortfolio.count(Liquidity.Liquid) +
            samplePortfolio.count(Liquidity.Illiquid))
    }

    @Test
    fun `lane shares add up to one`() {
        val shares = Liquidity.entries.map { samplePortfolio.share(it) }
        assertEquals(1f, shares.sum(), 0.0001f)
        assertTrue(samplePortfolio.share(Liquidity.Illiquid) > samplePortfolio.share(Liquidity.Liquid))
    }

    @Test
    fun `an empty portfolio has no shares rather than dividing by zero`() {
        val empty = PortfolioSnapshot(assets = emptyList())
        assertEquals(0f, empty.share(Liquidity.Liquid))
        assertEquals(0f, empty.share(AssetKind.Debit))
        assertEquals(0, empty.netWorthCents)
        assertEquals(0f, empty.goalsProgress)
    }

    @Test
    fun `goal progress clamps and never goes negative`() {
        val over = Goal(
            id = "a",
            title = "Over",
            targetCents = 100_000,
            due = CalendarMonth(2027, 6),
            funding = listOf(GoalFunding(assetId = null, label = "Sweep", amountCents = 140_000)),
        )
        assertEquals(1f, over.progress)
        assertEquals(0, over.remainingCents)

        val nothing = Goal("b", "Nothing yet", targetCents = 100_000, due = CalendarMonth(2027, 6))
        assertEquals(0f, nothing.progress)
        assertEquals(100_000, nothing.remainingCents)
        assertEquals(0, nothing.fundedCents)
    }

    @Test
    fun `a goal with a zero target is not complete, it is unset`() {
        val unset = Goal("c", "Unset", targetCents = 0)
        assertEquals(0f, unset.progress)
        assertEquals("unset", unset.paceLabel(sampleMonth))
    }

    @Test
    fun `goal totals only count funding rows`() {
        assertEquals(1_200_000, samplePortfolio.goals.first().fundedCents)
        assertEquals(1_840_000, samplePortfolio.goalsFundedCents)
        assertEquals(6_000_000, samplePortfolio.goalsTargetCents)
        assertEquals("$18,400 of $60,000 funded", samplePortfolio.goalsLabel(SakuCurrency.Usd))
        assertEquals("Rp 18,400 of Rp 60,000 funded", samplePortfolio.goalsLabel(SakuCurrency.Idr))
    }

    @Test
    fun `goal funding resolves the holdings it earmarks`() {
        val car = samplePortfolio.goals.last()
        assertEquals(listOf("gold", "stocks"), samplePortfolio.fundingAssets(car).map { it.id })
        assertEquals(
            360_000,
            samplePortfolio.fundingAssets(car).sumOf { it.amountCents },
        )
    }

    @Test
    fun `the required tick rounds up so a plan never undershoots`() {
        // $1,000 over three months is $333.33 and change; a plan built from a floor would land short.
        val gear = Goal("g", "Gear", targetCents = 100_000, due = sampleMonth.plusMonths(3))
        assertEquals(33_334, gear.requiredPerTickCents(sampleMonth))
        assertEquals(3, gear.ticksLeft(sampleMonth))
    }

    @Test
    fun `an open-ended goal has no required tick at all`() {
        val open = Goal("g", "Open", targetCents = 100_000, due = null)
        assertNull(open.requiredPerTickCents(sampleMonth))
        assertEquals("No date", open.dueLabel)
        assertEquals("no date", open.paceLabel(sampleMonth))
    }

    @Test
    fun `a goal due this month needs the whole remainder at the next tick`() {
        val now = Goal("g", "Now", targetCents = 100_000, due = sampleMonth)
        assertEquals(1, now.ticksLeft(sampleMonth))
        assertEquals(100_000, now.requiredPerTickCents(sampleMonth))
    }

    @Test
    fun `a plan that lands after the month is late by the difference`() {
        val car = Goal(
            id = "g",
            title = "Car",
            targetCents = 100_000,
            due = sampleMonth.plusMonths(3),
            contributionCents = 20_000,
        )
        // Five taps of $200 from December: May 2027, two months after March.
        assertEquals(CalendarMonth(2027, 5), car.projectedMonth(sampleMonth))
        assertEquals("2 mo late", car.paceLabel(sampleMonth))
        assertEquals("$200/mo", car.planLabel(SakuCurrency.Usd))
    }

    @Test
    fun `a plan that lands on the month is on pace`() {
        val gear = Goal(
            id = "g",
            title = "Gear",
            targetCents = 100_000,
            due = sampleMonth.plusMonths(4),
            contributionCents = 25_000,
        )
        assertEquals(CalendarMonth(2027, 4), gear.projectedMonth(sampleMonth))
        assertEquals("on pace", gear.paceLabel(sampleMonth))
    }

    @Test
    fun `a weekly plan counts its ticks in weeks, not months`() {
        val weekly = Goal(
            id = "g",
            title = "Weekly",
            targetCents = 260_000,
            due = sampleMonth.plusMonths(6),
            cadence = GoalCadence.Weekly,
        )
        assertEquals(26, weekly.ticksLeft(sampleMonth))
        assertEquals(10_000, weekly.requiredPerTickCents(sampleMonth))
    }

    @Test
    fun `a goal past its month is matured and owes the rest at once`() {
        val late = Goal("g", "Late", targetCents = 100_000, due = CalendarMonth(2026, 10))
        assertTrue(late.isMatured(sampleMonth))
        assertFalse(late.isMatured(CalendarMonth(2026, 10)))
        assertEquals(100_000, late.requiredPerTickCents(sampleMonth))
        assertEquals(1, late.ticksLeft(sampleMonth))
    }

    @Test
    fun `a funded goal is funded whatever its plan says`() {
        val done = Goal(
            id = "g",
            title = "Done",
            targetCents = 100_000,
            due = CalendarMonth(2027, 6),
            contributionCents = 10_000,
            funding = listOf(GoalFunding(assetId = null, label = "Sweep", amountCents = 100_000)),
        )
        assertEquals("funded", done.paceLabel(sampleMonth))
        assertEquals(sampleMonth, done.projectedMonth(sampleMonth))
        assertEquals(0, done.requiredPerTickCents(sampleMonth))
    }

    @Test
    fun `a goal with a target but no contribution says so instead of faking a pace`() {
        val planless = Goal("g", "Planless", targetCents = 100_000, due = sampleMonth.plusMonths(6))
        assertNull(planless.projectedMonth(sampleMonth))
        assertEquals("no plan", planless.paceLabel(sampleMonth))
        assertEquals("", planless.planLabel(SakuCurrency.Usd))
    }

    @Test
    fun `the fixture goals show both verdicts`() {
        val house = samplePortfolio.goals.first()
        val car = samplePortfolio.goals.last()
        assertEquals("Jun 2027", house.dueLabel)
        assertEquals("on pace", house.paceLabel(sampleMonth))
        assertEquals("Mar 2027", car.dueLabel)
        assertEquals("1 mo late", car.paceLabel(sampleMonth))
    }

    @Test
    fun `an added goal joins the list and the goals subtotal`() {
        val goal = Goal(
            id = samplePortfolio.nextGoalId("New car"),
            title = "New car",
            targetCents = 500_000,
            due = CalendarMonth(2027, 6),
        )
        val grown = samplePortfolio + goal

        assertEquals(goal, grown.goals.last())
        assertEquals(samplePortfolio.goalsTargetCents + 500_000, grown.goalsTargetCents)
        // A goal is not a holding: the vault's totals must not notice it at all.
        assertEquals(samplePortfolio.netWorthCents, grown.netWorthCents)
    }

    @Test
    fun `goal ids stay free when titles collide, and never borrow a holding id`() {
        assertEquals("newcar", samplePortfolio.nextGoalId("New car"))
        val withOne = samplePortfolio + Goal("newcar", "New car", targetCents = 100_000)
        assertEquals("newcar-2", withOne.nextGoalId("New car"))
        // "Gold" is a holding, so its id space is a different one: no suffix is taken from it.
        assertEquals("gold", samplePortfolio.nextGoalId("Gold"))
    }

    @Test
    fun `the card is owed, not held`() {
        val card = samplePortfolio.asset("visa")!!
        assertTrue(card.isOwed)
        assertEquals("-$420.50", card.amountLabel(SakuCurrency.Usd))
        assertEquals("-Rp 421", card.amountLabel(SakuCurrency.Idr))
        assertFalse(samplePortfolio.asset("bca")!!.isOwed)
        assertNull(samplePortfolio.asset("nope"))
    }

    @Test
    fun `an added holding lands in its lane and its total`() {
        val gold = Asset(
            id = samplePortfolio.nextId("Gold bar"),
            kind = AssetKind.Metal,
            name = "Gold bar",
            institution = "5 g",
            mask = "",
            amountCents = 50_000,
        )
        val grown = samplePortfolio + gold

        assertEquals(gold, grown.asset(gold.id))
        assertEquals(samplePortfolio.illiquidCents + 50_000, grown.illiquidCents)
        assertEquals(samplePortfolio.liquidCents, grown.liquidCents)
        assertEquals(samplePortfolio.netWorthCents + 50_000, grown.netWorthCents)
        assertEquals(
            listOf("gold", gold.id),
            grown.groups(Liquidity.Illiquid).first { it.kind == AssetKind.Metal }.assets.map { it.id },
        )
    }

    @Test
    fun `adding a credit card removes it from the liquid total`() {
        val card = Asset(
            id = "new-card",
            kind = AssetKind.Credit,
            name = "New card",
            institution = "",
            mask = "\u2022\u2022\u2022\u20220001",
            amountCents = -100_000,
        )
        val grown = samplePortfolio + card

        assertEquals(samplePortfolio.liquidCents - 100_000, grown.liquidCents)
        assertEquals(samplePortfolio.count(Liquidity.Liquid) + 1, grown.count(Liquidity.Liquid))
    }

    @Test
    fun `adding the same id twice replaces the holding instead of doubling it`() {
        val raised = samplePortfolio.asset("bca")!!.copy(amountCents = 1_500_000)
        val grown = samplePortfolio + raised

        assertEquals(samplePortfolio.assets.size, grown.assets.size)
        assertEquals(1_500_000, grown.asset("bca")!!.amountCents)
    }

    @Test
    fun `ids stay free when names collide`() {
        // `gold` is Antam gold's id in the fixture, so a holding called Gold has to take the suffix.
        assertEquals("gold-2", samplePortfolio.nextId("Gold"))
        assertEquals("housebar", samplePortfolio.nextId("House bar"))
        val withSecondGold = samplePortfolio + Asset(
            id = "gold-2",
            kind = AssetKind.Metal,
            name = "Gold",
            institution = "",
            mask = "",
            amountCents = 10_000,
        )
        assertEquals("gold-3", withSecondGold.nextId("Gold"))
    }

    @Test
    fun `a nameless holding still gets an id`() {
        assertEquals("holding", samplePortfolio.nextId("   "))
    }

    @Test
    fun `a holding meta line keeps only the parts that exist`() {
        val jago = samplePortfolio.asset("jago")!!
        assertEquals("Everyday debit \u00B7 \u2022\u2022\u2022\u20224821", jago.metaLabel)
        val bare = Asset(
            id = "housebar",
            kind = AssetKind.Metal,
            name = "Gold bar",
            institution = "",
            mask = "",
            amountCents = 10_000,
        )
        assertEquals("", bare.metaLabel)
    }
}

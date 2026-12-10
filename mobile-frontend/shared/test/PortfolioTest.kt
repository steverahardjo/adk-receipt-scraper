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
        val over = Goal("a", "Over", targetCents = 100_000, dueLabel = "2027", funding = listOf(
            GoalFunding(assetId = null, label = "Sweep", amountCents = 140_000),
        ))
        assertEquals(1f, over.progress)
        assertEquals(0, over.remainingCents)

        val nothing = Goal("b", "Nothing yet", targetCents = 100_000, dueLabel = "2027")
        assertEquals(0f, nothing.progress)
        assertEquals(100_000, nothing.remainingCents)
        assertEquals(0, nothing.fundedCents)
    }

    @Test
    fun `a goal with a zero target is not complete, it is unset`() {
        val unset = Goal("c", "Unset", targetCents = 0, dueLabel = "—")
        assertEquals(0f, unset.progress)
    }

    @Test
    fun `goal totals only count funding rows`() {
        assertEquals(1_200_000, samplePortfolio.goals.first().fundedCents)
        assertEquals(1_840_000, samplePortfolio.goalsFundedCents)
        assertEquals(6_000_000, samplePortfolio.goalsTargetCents)
        assertEquals("$18,400 of $60,000 funded", samplePortfolio.goalsLabel)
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
    fun `the card is owed, not held`() {
        val card = samplePortfolio.asset("visa")!!
        assertTrue(card.isOwed)
        assertEquals("-$420.50", card.amountLabel)
        assertFalse(samplePortfolio.asset("bca")!!.isOwed)
        assertNull(samplePortfolio.asset("nope"))
    }
}

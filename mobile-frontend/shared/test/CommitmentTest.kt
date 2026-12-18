package sjrah.saku.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommitmentTest {

    private val today = sampleToday

    private fun commitment(
        id: String,
        day: CalendarDay,
        amountCents: Int?,
        pocket: String = "Subs",
        repeat: Repeat = Repeat.Once,
        status: CommitmentStatus = CommitmentStatus.Open,
        kind: CommitmentKind = CommitmentKind.Bill,
    ) = Commitment(
        id = id,
        title = id,
        kind = kind,
        dueDay = day,
        amountCents = amountCents,
        pocket = pocket,
        repeat = repeat,
        status = status,
    )

    @Test
    fun `the fixture is due the way the calendar says it is`() {
        val electricity = sampleCommitments.commitment("electricity")!!
        assertEquals("in 5 days", electricity.dueLabel(today))
        assertEquals(
            "Subscription \u00B7 9 days ago",
            sampleCommitments.commitment("netflix")!!.metaLabel(today),
        )
        assertEquals("Bill \u00B7 in 5 days", electricity.metaLabel(today))
        assertEquals(CommitmentState.Due, electricity.stateOn(today))
        // The 18th is ahead of today, the 4th is behind it: same fixture, two different words.
        assertEquals(CommitmentState.Overdue, sampleCommitments.commitment("netflix")!!.stateOn(today))
    }

    @Test
    fun `today, tomorrow and yesterday are said in words`() {
        assertEquals("today", commitment("a", today, 100).dueLabel(today))
        assertEquals("tomorrow", commitment("b", today.plusDays(1), 100).dueLabel(today))
        assertEquals("yesterday", commitment("c", today.plusDays(-1), 100).dueLabel(today))
        assertEquals("in 30 days", commitment("d", today.plusDays(30), 100).dueLabel(today))
    }

    @Test
    fun `the sheet rounds a distance into the unit that reads`() {
        // Days for the fortnight ahead, weeks for the quarter, months beyond it.
        assertEquals("in 5 days", sampleCommitments.commitment("electricity")!!.dueSentence(today))
        assertEquals("in 13 days", commitment("w", today.plusDays(13), 100).dueSentence(today))
        assertEquals("in 2 weeks", commitment("w", today.plusDays(14), 100).dueSentence(today))
        assertEquals("in 3 weeks", commitment("w", today.plusDays(21), 100).dueSentence(today))
        // The flight is 63 days out: a booking is thought about in months, not in days.
        assertEquals("in 2 months", sampleCommitments.commitment("flight-sin")!!.dueSentence(today))
        assertEquals("9 days ago", sampleCommitments.commitment("netflix")!!.dueSentence(today))
        assertEquals("yesterday", commitment("y", today.plusDays(-1), 100).dueSentence(today))
        assertEquals("today", commitment("t", today, 100).dueSentence(today))
    }

    @Test
    fun `an unknown amount prints as unknown, not as zero`() {
        val flight = sampleCommitments.commitment("flight-sin")!!
        assertFalse(flight.hasAmount)
        assertEquals("Amount TBD", flight.amountLabel(SakuCurrency.Usd))
        assertNull(flight.amountCents)
        assertEquals("\$180.00", sampleCommitments.commitment("electricity")!!.amountLabel(SakuCurrency.Usd))
        assertEquals("Rp 180", sampleCommitments.commitment("electricity")!!.amountLabel(SakuCurrency.Idr))
    }

    @Test
    fun `upcoming puts what is late first and leaves what is settled out`() {
        // Raw fixture: two December subscriptions are already behind today, the 18th is not.
        assertEquals(
            listOf("netflix", "ai-research", "electricity"),
            sampleCommitments.upcoming(today).map { it.id },
        )
        val settled = sampleCommitments.settle(sampleLedger, today)
        assertEquals(listOf("electricity"), settled.upcoming(today).map { it.id })
        assertTrue(settled.commitments.none { it.id == "netflix" && it.isOpen })
    }

    @Test
    fun `a window reaches thirty days ahead and no further`() {
        // The flight is February and the hotel deposit is paid: neither belongs in a 30-day window.
        val ids = sampleCommitments.upcoming(today).map { it.id }
        assertFalse(ids.contains("flight-sin"))
        assertFalse(ids.contains("hotel-deposit"))
        assertEquals(ids, sampleCommitments.upcoming(today, days = 30).map { it.id })
        // A year is enough to see the flight, and only now does it appear.
        assertTrue(sampleCommitments.upcoming(today, days = 365).map { it.id }.contains("flight-sin"))
    }

    @Test
    fun `overdue items are the open ones behind today`() {
        assertEquals(listOf("netflix", "ai-research"), sampleCommitments.overdue(today).map { it.id })
        assertEquals(emptyList(), calendarLedger().overdue(today).map { it.id })
    }

    @Test
    fun `a day keeps the record of what was paid on it`() {
        // The hotel deposit is settled, so it is not upcoming — but the schedule for Jan 3 still has
        // to be able to say what happened that day.
        assertEquals(
            listOf("hotel-deposit"),
            sampleCommitments.on(CalendarDay(2027, 1, 3)).map { it.id },
        )
    }

    @Test
    fun `only open items inside the month mark the calendar`() {
        assertEquals(
            setOf(CalendarDay(2026, 12, 4), CalendarDay(2026, 12, 5), CalendarDay(2026, 12, 18)),
            sampleCommitments.daysWithCommitments(CalendarMonth(2026, 12)),
        )
        // January's only item is paid, so the month is empty rather than dotted with history.
        assertEquals(emptySet(), sampleCommitments.daysWithCommitments(CalendarMonth(2027, 1)))
        // A day outside the month asked for is not reported, whatever the ledger holds.
        assertEquals(emptySet(), sampleCommitments.daysWithCommitments(CalendarMonth(2026, 11)))
    }

    @Test
    fun `an unknown amount contributes nothing to what is due`() {
        // $18.60 + $20.00 + $180.00; the flight has no figure to add, and it is out of the window.
        assertEquals(21_860, sampleCommitments.dueCents(today))
        assertEquals(
            0,
            CommitmentLedger(listOf(commitment("flight", CalendarDay(2027, 2, 14), null)))
                .dueCents(today, days = 365),
        )
    }

    @Test
    fun `spent and committed stay disjoint by settling first`() {
        assertEquals(
            mapOf("Subs" to 3_860, "Utilities" to 18_000),
            sampleCommitments.committedByPocket(CalendarMonth(2026, 12)),
        )
        // After settlement the two subscriptions are in the ledger, so Budgets must not count them
        // as committed as well — the whole point of the guard.
        assertEquals(
            mapOf("Utilities" to 18_000),
            sampleCommitments.settle(sampleLedger, today).committedByPocket(CalendarMonth(2026, 12)),
        )
    }

    @Test
    fun `a cancelled commitment is owed by nobody`() {
        val ledger = CommitmentLedger(
            listOf(
                commitment("dropped", CalendarDay(2026, 12, 16), 5_000, status = CommitmentStatus.Cancelled),
                commitment("due", CalendarDay(2026, 12, 16), 7_500),
            ),
        )
        assertEquals(listOf("due"), ledger.upcoming(today).map { it.id })
        assertEquals(7_500, ledger.dueCents(today))
        assertEquals(mapOf("Subs" to 7_500), ledger.committedByPocket(CalendarMonth(2026, 12)))
        assertEquals(CommitmentState.Cancelled, ledger.commitment("dropped")!!.stateOn(today))
    }

    @Test
    fun `settle finds the charge that paid the subscription`() {
        val settled = sampleCommitments.settle(sampleLedger, today)
        assertEquals(CommitmentStatus.Paid("t09"), settled.commitment("netflix")!!.status)
        assertEquals(CommitmentStatus.Paid("t11"), settled.commitment("ai-research")!!.status)
        // Nothing in December paid the electricity bill, so it stays owed.
        assertEquals(CommitmentStatus.Open, settled.commitment("electricity")!!.status)
        // A settlement somebody asserted by hand survives a pass over the ledger.
        assertEquals(CommitmentStatus.Paid(null), settled.commitment("hotel-deposit")!!.status)
    }

    @Test
    fun `settle only takes rows it is allowed to take`() {
        val day = CalendarDay(2026, 12, 10)
        val charge = Transaction(
            id = "c1",
            date = day.plusDays(1),
            time = "09:00",
            merchant = "Netflix",
            pocket = "Subs",
            kind = TransactionKind.Expense,
            amountCents = -1_860,
        )
        val oneCommitment = CommitmentLedger(listOf(commitment("netflix", day, 1_860, repeat = Repeat.Monthly)))

        assertEquals(
            CommitmentStatus.Paid("c1"),
            oneCommitment.settle(TransactionLedger(listOf(charge)), today).commitment("netflix")!!.status,
        )

        // Three days late is outside the tolerance, an amount that differs is another bill, and a
        // pocket that differs is another budget.
        val tooLate = charge.copy(id = "c2", date = day.plusDays(3))
        val wrongAmount = charge.copy(id = "c3", amountCents = -1_861)
        val wrongPocket = charge.copy(id = "c4", pocket = "Dining")
        for (unmatched in listOf(tooLate, wrongAmount, wrongPocket)) {
            assertEquals(
                CommitmentStatus.Open,
                oneCommitment.settle(TransactionLedger(listOf(unmatched)), today)
                    .commitment("netflix")!!.status,
            )
        }

        // A row dated after today has not happened, so it cannot have paid anything yet.
        val future = charge.copy(id = "c5", date = today.plusDays(1))
        assertEquals(
            CommitmentStatus.Open,
            oneCommitment.settle(TransactionLedger(listOf(future)), today).commitment("netflix")!!.status,
        )
    }

    @Test
    fun `one charge pays one commitment, oldest due first`() {
        val day = CalendarDay(2026, 12, 10)
        val charge = Transaction(
            id = "c1",
            date = day,
            time = "09:00",
            merchant = "Netflix",
            pocket = "Subs",
            kind = TransactionKind.Expense,
            amountCents = -1_860,
        )
        val twins = CommitmentLedger(
            listOf(
                commitment("later", day.plusDays(1), 1_860),
                commitment("earlier", day, 1_860),
            ),
        ).settle(TransactionLedger(listOf(charge)), today)

        // The twin declared second is the one due first, so it is the one the charge settled.
        assertEquals(CommitmentStatus.Paid("c1"), twins.commitment("earlier")!!.status)
        assertEquals(CommitmentStatus.Open, twins.commitment("later")!!.status)
    }

    @Test
    fun `a spent row is not a settlement candidate`() {
        val day = CalendarDay(2026, 12, 10)
        val income = Transaction(
            id = "i1",
            date = day,
            time = "09:00",
            merchant = "Refund",
            pocket = "Subs",
            kind = TransactionKind.Income,
            amountCents = -1_860,
        )
        assertEquals(
            CommitmentStatus.Open,
            CommitmentLedger(listOf(commitment("netflix", day, 1_860)))
                .settle(TransactionLedger(listOf(income)), today)
                .commitment("netflix")!!.status,
        )
    }

    @Test
    fun `a monthly item rolls to the next month that has not passed`() {
        val rolled = sampleCommitments.expanded(today)
        assertEquals(CalendarDay(2027, 1, 4), rolled.commitment("netflix")!!.dueDay)
        assertEquals(CalendarDay(2027, 1, 5), rolled.commitment("ai-research")!!.dueDay)
        // One-offs and settled rows are records: they stay on the day they happened.
        assertEquals(CalendarDay(2026, 12, 18), rolled.commitment("electricity")!!.dueDay)
        assertEquals(CalendarDay(2027, 1, 3), rolled.commitment("hotel-deposit")!!.dueDay)
    }

    @Test
    fun `a 31st clamps onto a short month and comes back`() {
        val lastOfJanuary = CalendarDay(2027, 1, 31)
        val monthly = CommitmentLedger(
            listOf(commitment("rent", lastOfJanuary, 100_000, repeat = Repeat.Monthly)),
        )
        assertEquals(CalendarDay(2027, 2, 28), monthly.expanded(CalendarDay(2027, 2, 13))
            .commitment("rent")!!.dueDay)
        // The clamp is per occurrence, not a drift: March has a 31st again.
        assertEquals(CalendarDay(2027, 3, 31), monthly.expanded(CalendarDay(2027, 3, 5))
            .commitment("rent")!!.dueDay)
    }

    @Test
    fun `a yearly item on a leap day clamps too`() {
        val leapDay = CommitmentLedger(
            listOf(commitment("domain", CalendarDay(2024, 2, 29), 2_000, repeat = Repeat.Yearly)),
        )
        assertEquals(CalendarDay(2027, 2, 28), leapDay.expanded(CalendarDay(2026, 3, 1))
            .commitment("domain")!!.dueDay)
    }

    @Test
    fun `a settled item is not rolled, because its date is what happened`() {
        val ledger = CommitmentLedger(
            listOf(
                commitment(
                    "netflix",
                    CalendarDay(2026, 12, 4),
                    1_860,
                    repeat = Repeat.Monthly,
                    status = CommitmentStatus.Paid("t09"),
                ),
            ),
        )
        assertEquals(CalendarDay(2026, 12, 4), ledger.expanded(today).commitment("netflix")!!.dueDay)
    }

    @Test
    fun `ids do not collide, and saving replaces`() {
        assertEquals("netflix-2", sampleCommitments.nextId("Netflix"))
        assertEquals("electricity-2", sampleCommitments.nextId("Electricity"))

        val added = sampleCommitments + commitment("water", CalendarDay(2026, 12, 20), 9_000)
        assertEquals(sampleCommitments.commitments.size + 1, added.commitments.size)

        val edited = added + commitment("water", CalendarDay(2026, 12, 21), 9_500)
        assertEquals(sampleCommitments.commitments.size + 1, edited.commitments.size)
        assertEquals(9_500, edited.commitment("water")!!.amountCents)
        assertEquals(CalendarDay(2026, 12, 21), edited.commitment("water")!!.dueDay)
    }

    @Test
    fun `the schedule pipeline settles before rolling repeats`() {
        val schedule = sampleCommitments.settledAndExpanded(sampleLedger, today)
        // A paid subscription keeps the date that was paid; an open repeat rolls forward.
        assertEquals(CommitmentStatus.Paid("t09"), schedule.commitment("netflix")!!.status)
        assertEquals(CalendarDay(2026, 12, 4), schedule.commitment("netflix")!!.dueDay)
        val rent = CommitmentLedger(
            listOf(commitment("rent", CalendarDay(2026, 12, 4), 10_000, repeat = Repeat.Monthly)),
        ).settledAndExpanded(sampleLedger, today)
        assertEquals(CalendarDay(2027, 1, 4), rent.commitment("rent")!!.dueDay)
    }

    @Test
    fun `an empty schedule asks nothing of the screen`() {
        val empty = CommitmentLedger()
        assertEquals(emptyList(), empty.upcoming(today))
        assertEquals(0, empty.dueCents(today))
        assertEquals(emptyMap(), empty.committedByPocket(CalendarMonth(2026, 12)))
        assertEquals(emptySet(), empty.daysWithCommitments(CalendarMonth(2026, 12)))
        assertEquals("commitment", empty.nextId(""))
    }

    /** The fixture after a read pass, which is what the screens actually see. */
    private fun calendarLedger(): CommitmentLedger =
        sampleCommitments.settledAndExpanded(sampleLedger, today)
}

import { CalendarDay, CalendarMonth, day, sampleToday } from './date'
import { formatMoney, type Currency } from './money'
import { relativeLabel } from './relative'

export type CommitmentKind = 'bill' | 'subscription' | 'booking'
export type Repeat = 'once' | 'monthly' | 'yearly'
export type CommitmentStatus =
  | { kind: 'open' }
  | { kind: 'paid'; transactionId: string | null }
  | { kind: 'cancelled' }

export interface Commitment {
  id: string
  title: string
  kind: CommitmentKind
  dueDay: CalendarDay
  /** Positive cents; null means amount not known yet (never 0). */
  amountCents: number | null
  pocket: string
  repeat: Repeat
  status: CommitmentStatus
  note?: string
  proofs?: string[]
}

export type CommitmentStateLabel = 'Due' | 'Overdue' | 'Paid' | 'Cancelled'

export const commitmentKindLabel: Record<CommitmentKind, string> = {
  bill: 'Bill',
  subscription: 'Subscription',
  booking: 'Booking',
}

export const repeatLabel: Record<Repeat, string> = {
  once: 'Once',
  monthly: 'Monthly',
  yearly: 'Yearly',
}

export function commitmentState(commitment: Commitment, today: CalendarDay = sampleToday): CommitmentStateLabel {
  if (commitment.status.kind === 'paid') return 'Paid'
  if (commitment.status.kind === 'cancelled') return 'Cancelled'
  return commitment.dueDay.compareTo(today) < 0 ? 'Overdue' : 'Due'
}

export function commitmentIsOpen(commitment: Commitment): boolean {
  return commitment.status.kind === 'open'
}

export function commitmentAmountLabel(commitment: Commitment, currency?: Currency): string {
  return commitment.amountCents === null ? 'Amount TBD' : formatMoney(commitment.amountCents, currency)
}

/** `in 5 days` / `tomorrow` / `today` / `3 days ago` — precise, unrounded count. */
export function commitmentDueLabel(commitment: Commitment, today: CalendarDay = sampleToday): string {
  return relativeLabel(today.daysUntil(commitment.dueDay), false)
}

export function commitmentDueSentence(commitment: Commitment, today: CalendarDay = sampleToday): string {
  return relativeLabel(today.daysUntil(commitment.dueDay), true)
}

export function commitmentMetaLabel(commitment: Commitment, today: CalendarDay = sampleToday): string {
  return `${commitmentKindLabel[commitment.kind]} · ${commitmentDueLabel(commitment, today)}`
}

function sorted(list: Commitment[]): Commitment[] {
  return [...list].sort((a, b) => a.dueDay.compareTo(b.dueDay) || a.id.localeCompare(b.id))
}

export class CommitmentLedger {
  readonly commitments: Commitment[]

  constructor(commitments: Commitment[]) {
    this.commitments = commitments
  }

  open(): Commitment[] {
    return sorted(this.commitments.filter(commitmentIsOpen))
  }

  upcoming(today: CalendarDay = sampleToday, days = 30): Commitment[] {
    const horizon = today.plusDays(days)
    return sorted(
      this.commitments.filter(
        (item) => commitmentIsOpen(item) && item.dueDay.compareTo(horizon) <= 0,
      ),
    )
  }

  overdue(today: CalendarDay = sampleToday): Commitment[] {
    return sorted(
      this.commitments.filter((item) => commitmentIsOpen(item) && item.dueDay.compareTo(today) < 0),
    )
  }

  on(dayValue: CalendarDay): Commitment[] {
    return sorted(this.commitments.filter((item) => item.dueDay.equals(dayValue)))
  }

  daysWithCommitments(month: CalendarMonth): Set<string> {
    return new Set(
      this.commitments
        .filter((item) => commitmentIsOpen(item) && month.contains(item.dueDay))
        .map((item) => item.dueDay.key),
    )
  }

  dueCents(today: CalendarDay = sampleToday, days = 30): number {
    const horizon = today.plusDays(days)
    return this.commitments
      .filter((item) => commitmentIsOpen(item) && item.dueDay.compareTo(horizon) <= 0)
      .reduce((sum, item) => sum + (item.amountCents ?? 0), 0)
  }

  owedIn(month: CalendarMonth): Commitment[] {
    return sorted(
      this.commitments.filter((item) => commitmentIsOpen(item) && month.contains(item.dueDay)),
    )
  }

  committedByPocket(month: CalendarMonth): Map<string, number> {
    const totals = new Map<string, number>()
    for (const item of this.owedIn(month)) {
      if (item.amountCents === null) continue
      totals.set(item.pocket, (totals.get(item.pocket) ?? 0) + item.amountCents)
    }
    return totals
  }

  find(id: string): Commitment | undefined {
    return this.commitments.find((item) => item.id === id)
  }

  settle(id: string, transactionId: string | null = null): CommitmentLedger {
    return new CommitmentLedger(
      this.commitments.map((item) =>
        item.id === id && item.status.kind === 'open'
          ? { ...item, status: { kind: 'paid', transactionId } }
          : item,
      ),
    )
  }

  cancel(id: string): CommitmentLedger {
    return new CommitmentLedger(
      this.commitments.map((item) =>
        item.id === id && item.status.kind === 'open' ? { ...item, status: { kind: 'cancelled' } } : item,
      ),
    )
  }
}

export const sampleCommitments = new CommitmentLedger([
  {
    id: 'c1', title: 'Apartment rent', kind: 'bill', dueDay: day(2026, 12, 15),
    amountCents: 120_000, pocket: 'Housing', repeat: 'monthly', status: { kind: 'open' },
    note: 'Due on the 15th every month',
  },
  {
    id: 'c2', title: 'Home internet', kind: 'bill', dueDay: day(2026, 12, 20),
    amountCents: 4_500, pocket: 'Utilities', repeat: 'monthly', status: { kind: 'open' },
  },
  {
    id: 'c3', title: 'Netflix', kind: 'subscription', dueDay: day(2026, 12, 14),
    amountCents: 1_549, pocket: 'Subs', repeat: 'monthly', status: { kind: 'open' },
    note: 'Standard plan',
  },
  {
    id: 'c4', title: 'Spotify Duo', kind: 'subscription', dueDay: day(2026, 12, 11),
    amountCents: 1_090, pocket: 'Subs', repeat: 'monthly', status: { kind: 'open' },
  },
  {
    id: 'c5', title: 'Electricity bill', kind: 'bill', dueDay: day(2026, 12, 10),
    amountCents: 8_640, pocket: 'Utilities', repeat: 'monthly', status: { kind: 'open' },
  },
  {
    id: 'c6', title: 'Flight to Tokyo', kind: 'booking', dueDay: day(2026, 12, 24),
    amountCents: null, pocket: 'Travel', repeat: 'once', status: { kind: 'open' },
    note: 'Price confirmation pending from the airline',
  },
  {
    id: 'c7', title: 'Hotel Kyoto', kind: 'booking', dueDay: day(2027, 1, 5),
    amountCents: 32_000, pocket: 'Travel', repeat: 'once', status: { kind: 'open' },
  },
  {
    id: 'c8', title: 'Domain renewal', kind: 'bill', dueDay: day(2027, 1, 18),
    amountCents: 1_499, pocket: 'Subs', repeat: 'yearly', status: { kind: 'open' },
  },
  {
    id: 'c9', title: 'Gym membership', kind: 'subscription', dueDay: day(2026, 12, 1),
    amountCents: 5_000, pocket: 'Health', repeat: 'monthly', status: { kind: 'paid', transactionId: null },
  },
  {
    id: 'c10', title: 'Concert tickets', kind: 'booking', dueDay: day(2026, 12, 6),
    amountCents: 14_500, pocket: 'Fun', repeat: 'once', status: { kind: 'paid', transactionId: 't05' },
  },
])

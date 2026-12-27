import { CalendarDay, day, monthShort, periodContains, weekdayLabel, type PeriodSelection } from './date'
import { formatMoney, type Currency } from './money'

export type TransactionKind = 'expense' | 'income' | 'transfer'

export interface Transaction {
  id: string
  date: CalendarDay
  time: string
  merchant: string
  pocket: string
  kind: TransactionKind
  /** Signed cents: money out is negative. */
  amountCents: number
  note?: string
  currency?: string
  proofs?: string[]
}

export function isSpend(row: Transaction): boolean {
  return row.kind === 'expense' && row.amountCents < 0
}

export function transactionAmountLabel(row: Transaction, currency?: Currency): string {
  return row.amountCents > 0
    ? `+${formatMoney(row.amountCents, currency)}`
    : `-${formatMoney(-row.amountCents, currency)}`
}

export interface DaySpend {
  day: CalendarDay
  transactions: Transaction[]
  spentCents: number
  netCents: number
}

export function buildDaySpend(dayValue: CalendarDay, transactions: Transaction[]): DaySpend {
  const spentCents = -transactions.filter(isSpend).reduce((sum, row) => sum + row.amountCents, 0)
  const netCents = transactions
    .filter((row) => row.kind !== 'transfer')
    .reduce((sum, row) => sum + row.amountCents, 0)
  return { day: dayValue, transactions, spentCents, netCents }
}

export interface TransactionPeriod {
  selection: PeriodSelection
  rows: Transaction[]
  spends: Transaction[]
  days: DaySpend[]
  spentByDay: Map<string, number>
  incomeCents: number
  outflowCents: number
}

function sortRows(rows: Transaction[]): Transaction[] {
  return [...rows].sort((a, b) => {
    const dateDelta = b.date.epochDays - a.date.epochDays
    if (dateDelta !== 0) return dateDelta
    return b.time.localeCompare(a.time)
  })
}

export class TransactionLedger {
  readonly transactions: Transaction[]

  constructor(transactions: Transaction[]) {
    this.transactions = transactions
  }

  inPeriod(selection: PeriodSelection): Transaction[] {
    return sortRows(this.transactions.filter((row) => periodContains(selection, row.date)))
  }

  period(selection: PeriodSelection): TransactionPeriod {
    const rows = this.inPeriod(selection)
    const spends = rows.filter(isSpend)
    const groups = new Map<string, Transaction[]>()
    for (const row of rows) {
      const list = groups.get(row.date.key) ?? []
      list.push(row)
      groups.set(row.date.key, list)
    }
    const days = [...groups.entries()].map(([, list]) => buildDaySpend(list[0].date, list))
    const dayTotals = new Map<string, number>()
    for (const spend of spends) {
      dayTotals.set(spend.date.key, (dayTotals.get(spend.date.key) ?? 0) - spend.amountCents)
    }
    return {
      selection,
      rows,
      spends,
      days,
      spentByDay: dayTotals,
      incomeCents: rows.filter((row) => row.kind === 'income').reduce((sum, row) => sum + row.amountCents, 0),
      outflowCents: -spends.reduce((sum, row) => sum + row.amountCents, 0),
    }
  }

  days(selection: PeriodSelection): DaySpend[] {
    return this.period(selection).days
  }

  spentByDay(selection: PeriodSelection): Map<string, number> {
    return this.period(selection).spentByDay
  }

  incomeIn(selection: PeriodSelection): number {
    return this.period(selection).incomeCents
  }

  outflowIn(selection: PeriodSelection): number {
    return this.period(selection).outflowCents
  }
}

export interface CategorySpend {
  pocket: string
  cents: number
  share: number
}

export interface MerchantSpend {
  merchant: string
  pocket: string
  count: number
  cents: number
  share: number
}

export interface ExpenseStats {
  selection: PeriodSelection
  totalCents: number
  dayCount: number
  averagePerDayCents: number
  biggestDay: DaySpend | null
  categories: CategorySpend[]
  merchants: MerchantSpend[]
  byWeekday: { label: string; value: number }[]
}

export function expenseStats(period: TransactionPeriod): ExpenseStats {
  const total = -period.spends.reduce((sum, row) => sum + row.amountCents, 0)
  if (period.spends.length === 0) {
    return {
      selection: period.selection,
      totalCents: 0,
      dayCount: 0,
      averagePerDayCents: 0,
      biggestDay: null,
      categories: [],
      merchants: [],
      byWeekday: [],
    }
  }
  const spendDays = period.days.filter((value) => value.spentCents > 0)
  const biggestDay = [...spendDays].sort(
    (a, b) => b.spentCents - a.spentCents || a.day.compareTo(b.day),
  )[0] ?? null

  const byPocket = new Map<string, Transaction[]>()
  for (const row of period.spends) {
    const list = byPocket.get(row.pocket) ?? []
    list.push(row)
    byPocket.set(row.pocket, list)
  }
  const categories = [...byPocket.entries()]
    .map(([pocket, rows]) => {
      const cents = -rows.reduce((sum, row) => sum + row.amountCents, 0)
      return { pocket, cents, share: cents / total }
    })
    .sort((a, b) => b.cents - a.cents || a.pocket.localeCompare(b.pocket))

  const byMerchant = new Map<string, Transaction[]>()
  for (const row of period.spends) {
    const list = byMerchant.get(row.merchant) ?? []
    list.push(row)
    byMerchant.set(row.merchant, list)
  }
  const merchants = [...byMerchant.entries()]
    .map(([merchant, rows]) => {
      const cents = -rows.reduce((sum, row) => sum + row.amountCents, 0)
      const pocketTotals = new Map<string, number>()
      for (const row of rows) pocketTotals.set(row.pocket, (pocketTotals.get(row.pocket) ?? 0) - row.amountCents)
      const pocket = [...pocketTotals.entries()].sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0]))[0]?.[0] ?? ''
      return { merchant, pocket, count: rows.length, cents, share: cents / total }
    })
    .sort((a, b) => b.cents - a.cents || b.count - a.count || a.merchant.localeCompare(b.merchant))

  const weekdaySpend = Array.from({ length: 7 }, () => 0)
  for (const row of period.spends) weekdaySpend[row.date.weekdayIndex] += -row.amountCents
  const byWeekday = weekdaySpend.map((cents, index) => ({
    label: weekdayLabel(index),
    value: cents / 100,
  }))

  return {
    selection: period.selection,
    totalCents: total,
    dayCount: spendDays.length,
    averagePerDayCents: Math.trunc(total / spendDays.length),
    biggestDay,
    categories,
    merchants,
    byWeekday,
  }
}

export function expenseStatsFor(ledger: TransactionLedger, selection: PeriodSelection): ExpenseStats {
  return expenseStats(ledger.period(selection))
}

function spend(
  id: string,
  month: number,
  dayOfMonth: number,
  time: string,
  merchant: string,
  pocket: string,
  cents: number,
  note?: string,
  proofs?: string[],
): Transaction {
  return {
    id,
    date: day(2026, month, dayOfMonth),
    time,
    merchant,
    pocket,
    kind: 'expense',
    amountCents: -cents,
    note,
    proofs,
  }
}

export const sampleLedger = new TransactionLedger([
  spend('t01', 12, 1, '08:15', 'Blue Bottle Coffee', 'Dining', 675),
  spend('t02', 12, 1, '12:40', 'Gojek', 'Transport', 1850),
  spend('t03', 12, 1, '19:20', 'Whole Foods Market', 'Groceries', 8420, '', ['invoice']),
  spend('t04', 12, 2, '09:05', 'Indomaret', 'Groceries', 3260),
  spend('t05', 12, 2, '13:10', 'AI Research Pro', 'Subs', 2000, 'Monthly'),
  spend('t06', 12, 3, '07:50', 'Kopi Kenangan', 'Dining', 2480),
  spend('t07', 12, 3, '18:30', 'Shell Station', 'Transport', 4610),
  spend('t08', 12, 4, '10:00', 'Superindo', 'Groceries', 12750),
  spend('t09', 12, 4, '20:45', 'Netflix', 'Subs', 1860),
  spend('t10', 12, 5, '11:05', 'Shell Station', 'Transport', 4610),
  spend('t11', 12, 5, '14:12', 'AI Research Pro', 'Subs', 2000),
  spend('t12', 12, 5, '18:40', 'Whole Foods Market', 'Groceries', 8420),
  {
    id: 't13',
    date: day(2026, 12, 6),
    time: '09:00',
    merchant: 'Stripe Payroll',
    pocket: 'Income',
    kind: 'income',
    amountCents: 540_000,
  },
  {
    id: 't14',
    date: day(2026, 12, 6),
    time: '12:00',
    merchant: 'Transfer to BCA Savings',
    pocket: 'Transfer',
    kind: 'transfer',
    amountCents: -40_000,
  },
  spend('t15', 12, 7, '08:15', 'Blue Bottle Coffee', 'Dining', 675),
  spend('t16', 12, 7, '13:25', 'Gojek', 'Transport', 2350),
  spend('t17', 12, 7, '21:10', 'GoFood', 'Dining', 12750),
  spend('t18', 12, 8, '09:30', 'Indomaret', 'Groceries', 2180),
  spend('t19', 12, 8, '19:05', 'Bakmi GM', 'Dining', 6400),
  spend('t20', 12, 9, '08:00', 'Kopi Kenangan', 'Dining', 2480),
  spend('t21', 12, 9, '17:40', 'Gojek', 'Transport', 3200),
  spend('t22', 12, 10, '12:15', 'Sushi Tei', 'Dining', 18400),
  spend('t23', 12, 10, '19:00', 'Superindo', 'Groceries', 9650),
  spend('t24', 12, 11, '08:20', 'Blue Bottle Coffee', 'Dining', 675),
  spend('t25', 12, 11, '16:30', 'Spotify', 'Subs', 1090),
  spend('t26', 12, 11, '22:05', 'Grab', 'Transport', 8750),
  spend('t27', 12, 11, '22:40', 'GoFood', 'Dining', 4500),
  spend('t28', 12, 12, '11:30', 'Bakmi GM', 'Dining', 3200),
  spend('t29', 12, 12, '16:45', 'Superindo', 'Groceries', 5800),
  spend('t30', 12, 13, '10:10', 'Blue Bottle Coffee', 'Dining', 675, '', ['receipt']),
  spend('t31', 12, 13, '15:20', 'Gojek', 'Transport', 2100),
  spend('t32', 11, 28, '09:15', 'Superindo', 'Groceries', 7400),
  spend('t33', 11, 28, '19:30', 'GoFood', 'Dining', 5600),
  spend('t34', 11, 29, '12:00', 'Shell Station', 'Transport', 6200),
  spend('t35', 11, 29, '20:10', 'Netflix', 'Subs', 1860),
  spend('t36', 11, 30, '08:40', 'Kopi Kenangan', 'Dining', 2480),
  spend('t37', 11, 30, '18:00', 'Indomaret', 'Groceries', 1950),
])

export function monthDayLabel(value: CalendarDay): string {
  return `${value.day} ${monthShort(value.month)}`
}

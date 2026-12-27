import { describe, expect, it } from 'vitest'
import { CalendarMonth, day, monthPeriod } from './date'
import { expenseStatsFor, isSpend, sampleLedger, transactionAmountLabel } from './transaction'

describe('ledger', () => {
  const december = monthPeriod(new CalendarMonth(2026, 12))

  it('sorts a period newest first and groups it into days', () => {
    const period = sampleLedger.period(december)
    expect(period.rows.length).toBeGreaterThan(20)
    expect(period.rows[0].date.label).toBe('Sun 13 Dec')
    expect(period.days[0].day.label).toBe('Sun 13 Dec')
    expect(period.incomeCents).toBe(540_000)
  })

  it('counts income and transfers without treating transfers as spend', () => {
    const transfer = sampleLedger.transactions.find((row) => row.kind === 'transfer')!
    expect(isSpend(transfer)).toBe(false)
    expect(periodDaySpend()).toBeGreaterThan(0)
  })

  it('ranks merchants and pockets by spend', () => {
    const stats = expenseStatsFor(sampleLedger, december)
    expect(stats.totalCents).toBeGreaterThan(0)
    expect(stats.categories[0].cents).toBeGreaterThanOrEqual(stats.categories[1].cents)
    expect(stats.categories.reduce((sum, item) => sum + item.cents, 0)).toBe(stats.totalCents)
    expect(stats.merchants[0].cents).toBeGreaterThanOrEqual(stats.merchants[1].cents)
    expect(stats.byWeekday).toHaveLength(7)
  })

  it('formats signed transaction amounts', () => {
    expect(transactionAmountLabel(sampleLedger.transactions[0])).toBe('-$6.75')
    expect(transactionAmountLabel(sampleLedger.transactions.find((row) => row.kind === 'income')!)).toBe('+$5,400.00')
  })
})

function periodDaySpend(): number {
  const period = sampleLedger.period({ kind: 'day', day: day(2026, 12, 13) })
  return period.outflowCents
}

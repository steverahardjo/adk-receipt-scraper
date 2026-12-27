import { describe, expect, it } from 'vitest'
import { CalendarMonth } from './date'
import {
  goalPaceLabel,
  goalPlanLabel,
  goalProgress,
  goalRequiredPerTickCents,
  portfolioCount,
  portfolioGroups,
  portfolioNetWorthCents,
  portfolioTotal,
  samplePortfolio,
} from './portfolio'

describe('portfolio', () => {
  it('nets credit debt into the liquid lane', () => {
    expect(portfolioTotal(samplePortfolio, 'liquid')).toBe(1_958_000)
    expect(portfolioTotal(samplePortfolio, 'illiquid')).toBe(2_327_000)
    expect(portfolioNetWorthCents(samplePortfolio)).toBe(4_285_000)
    expect(portfolioCount(samplePortfolio, 'liquid')).toBe(4)
    expect(portfolioGroups(samplePortfolio, 'liquid').map((group) => group.kind)).toEqual([
      'debit', 'credit', 'ewallet',
    ])
  })

  it('derives goal progress, pace and plan', () => {
    const today = new CalendarMonth(2026, 12)
    const japan = samplePortfolio.goals[1]
    expect(goalProgress(japan)).toBeCloseTo(165_000 / 450_000)
    expect(goalPaceLabel(japan, today)).toBe('on pace')
    expect(goalPlanLabel(japan)).toBe('$500/mo')
    expect(goalRequiredPerTickCents(japan, today)).toBe(Math.ceil(285_000 / 9))
    expect(goalRequiredPerTickCents(samplePortfolio.goals[2], today)).toBeNull()
  })
})

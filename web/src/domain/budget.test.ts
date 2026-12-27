import { describe, expect, it } from 'vitest'
import { budgetRemainingCents, pocketProgress, sampleBudget, spentShort } from './budget'
import {
  netWorthChangeLabel,
  netWorthChangePercent,
  netWorthCurrentCents,
  netWorthPercentLabel,
  sampleNetWorth,
} from './networth'

describe('budgets', () => {
  it('keeps period snapshots consistent', () => {
    const december = sampleBudget('december')
    expect(december.pockets.every((p) => p.spentCents <= p.capCents)).toBe(true)
    expect(spentShort(december)).toBe('$2.2k')
    expect(budgetRemainingCents(december)).toBe(79_000)
    expect(pocketProgress(december.pockets[0])).toBeCloseTo(0.825)
  })
})

describe('net worth', () => {
  it('derives the hero figure and range deltas', () => {
    expect(netWorthCurrentCents(sampleNetWorth)).toBe(4_285_000)
    expect(netWorthChangePercent(sampleNetWorth, 'week')).toBeCloseTo(0.966, 2)
    expect(netWorthPercentLabel(sampleNetWorth, 'week')).toBe('+1.0% 7d')
    expect(netWorthChangeLabel(sampleNetWorth, 'week')).toBe('+$410.00')
  })
})

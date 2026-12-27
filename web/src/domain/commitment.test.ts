import { describe, expect, it } from 'vitest'
import { CalendarMonth, day, sampleToday } from './date'
import {
  commitmentDueLabel,
  commitmentDueSentence,
  commitmentMetaLabel,
  commitmentState,
  sampleCommitments,
} from './commitment'

describe('commitments', () => {
  it('derives due state against the fixture today', () => {
    const rent = sampleCommitments.find('c1')!
    expect(commitmentState(rent)).toBe('Due')
    expect(commitmentDueLabel(rent)).toBe('in 2 days')
    expect(commitmentMetaLabel(rent)).toBe('Bill · in 2 days')
    const electricity = sampleCommitments.find('c5')!
    expect(commitmentState(electricity)).toBe('Overdue')
    expect(commitmentDueLabel(electricity)).toBe('3 days ago')
  })

  it('rounds long-dated sentences in weeks and months', () => {
    const domain = sampleCommitments.find('c8')!
    expect(commitmentDueLabel(domain)).toBe('in 36 days')
    expect(commitmentDueSentence(domain)).toBe('in 5 weeks')
    const flight = sampleCommitments.find('c6')!
    expect(commitmentDueSentence(flight)).toBe('in 11 days')
  })

  it('lists upcoming, overdue and monthly committed amounts', () => {
    expect(sampleCommitments.upcoming(sampleToday, 30).map((item) => item.id)).toEqual([
      'c5', 'c4', 'c3', 'c1', 'c2', 'c6', 'c7',
    ])
    expect(sampleCommitments.overdue(sampleToday).map((item) => item.id)).toEqual(['c5', 'c4'])
    expect(sampleCommitments.dueCents(sampleToday, 30)).toBe(167_779)
    expect(sampleCommitments.committedByPocket(new CalendarMonth(2026, 12)).get('Subs')).toBe(2_639)
    expect(sampleCommitments.on(day(2026, 12, 13))).toHaveLength(0)
  })

  it('settles open commitments without touching paid ones', () => {
    const settled = sampleCommitments.settle('c1', 't99')
    expect(commitmentState(settled.find('c1')!)).toBe('Paid')
    expect(settled.find('c9')!.status).toEqual({ kind: 'paid', transactionId: null })
  })
})

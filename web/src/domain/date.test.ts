import { describe, expect, it } from 'vitest'
import {
  CalendarDay,
  CalendarMonth,
  dayPeriod,
  monthPeriod,
  periodContains,
  periodLabel,
  rangePeriod,
  sampleToday,
} from './date'
import { relativeDay, relativeLabel, unitWord } from './relative'

describe('date', () => {
  it('labels and moves civil dates', () => {
    expect(sampleToday.label).toBe('Sun 13 Dec')
    expect(sampleToday.longLabel).toBe('Sun 13 Dec 2026')
    expect(sampleToday.plusDays(5).label).toBe('Fri 18 Dec')
    expect(sampleToday.daysUntil(new CalendarDay(2026, 12, 18))).toBe(5)
    expect(new CalendarDay(2026, 1, 31).plusMonths(1).label).toBe('Sat 28 Feb')
    expect(new CalendarMonth(2026, 12).plusMonths(6).shortLabel).toBe('Jun 2027')
  })

  it('normalises and labels period selections', () => {
    const range = rangePeriod(new CalendarDay(2026, 12, 9), new CalendarDay(2026, 12, 7))
    expect(periodLabel(range)).toBe('Dec 7 – 9')
    expect(periodContains(range, new CalendarDay(2026, 12, 8))).toBe(true)
    expect(periodContains(range, new CalendarDay(2026, 12, 10))).toBe(false)
    expect(periodLabel(dayPeriod(sampleToday))).toBe('Sun 13 Dec')
    expect(periodLabel(monthPeriod(new CalendarMonth(2026, 12)))).toBe('December 2026')
  })
})

describe('relative day', () => {
  it('names today, tomorrow and yesterday at every range', () => {
    expect(relativeDay(0, true).kind).toBe('today')
    expect(relativeLabel(1)).toBe('tomorrow')
    expect(relativeLabel(-1, true)).toBe('yesterday')
  })

  it('rounds to weeks and months when asked', () => {
    expect(relativeLabel(13, true)).toBe('in 13 days')
    expect(relativeLabel(14, true)).toBe('in 2 weeks')
    expect(relativeLabel(59, true)).toBe('in 8 weeks')
    expect(relativeLabel(63, true)).toBe('in 2 months')
    expect(relativeLabel(-9)).toBe('9 days ago')
    expect(unitWord('week', 1)).toBe('week')
    expect(unitWord('week', 8)).toBe('weeks')
  })
})

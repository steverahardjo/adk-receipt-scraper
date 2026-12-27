import { describe, expect, it } from 'vitest'
import {
  CURRENCIES,
  amountInputText,
  formatMoney,
  formatPercent,
  formatThousandsCompact,
  parseMoneyToCents,
  sanitizeMoneyInput,
} from './money'

describe('money', () => {
  it('formats grouped currency in every currency', () => {
    expect(formatMoney(221_000)).toBe('$2,210.00')
    expect(formatMoney(-675)).toBe('-$6.75')
    expect(formatMoney(221_000, CURRENCIES.IDR)).toBe('Rp 2,210')
    expect(formatMoney(221_000, CURRENCIES.EUR)).toBe('€2,210.00')
    expect(formatMoney(41_200, CURRENCIES.USD, true)).toBe('$412')
  })

  it('parses typed figures and ignores marks', () => {
    expect(parseMoneyToCents('$1,240.50')).toBe(124_050)
    expect(parseMoneyToCents('1240.5')).toBe(124_050)
    expect(parseMoneyToCents('')).toBeNull()
    expect(parseMoneyToCents('Rp 1,250', CURRENCIES.IDR)).toBe(125_000)
  })

  it('sanitises keystrokes without reformatting', () => {
    expect(sanitizeMoneyInput('12a3.456', CURRENCIES.USD)).toBe('123.45')
    expect(sanitizeMoneyInput('12.3', CURRENCIES.IDR)).toBe('12')
  })

  it('formats chart and input figures', () => {
    expect(formatThousandsCompact(221_000)).toBe('2.2')
    expect(formatThousandsCompact(660_000)).toBe('6.6')
    expect(amountInputText(470_050)).toBe('4700.5')
    expect(formatPercent(4.2)).toBe('+4.2%')
    expect(formatPercent(-14, 0)).toBe('-14%')
  })
})

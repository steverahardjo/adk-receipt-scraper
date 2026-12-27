export type CurrencyCode = 'USD' | 'IDR' | 'EUR'

export interface Currency {
  code: CurrencyCode
  symbol: string
  decimals: 0 | 2
  prefix: string
}

export const CURRENCIES: Record<CurrencyCode, Currency> = {
  USD: { code: 'USD', symbol: '$', decimals: 2, prefix: '$' },
  IDR: { code: 'IDR', symbol: 'Rp', decimals: 0, prefix: 'Rp ' },
  EUR: { code: 'EUR', symbol: '€', decimals: 2, prefix: '€' },
}

export const DEFAULT_CURRENCY: Currency = CURRENCIES.USD

function groupThousands(value: number): string {
  const digits = Math.trunc(value).toString()
  if (digits.length <= 3) return digits
  const first = digits.length % 3
  const head = first > 0 ? `${digits.slice(0, first)},` : ''
  const rest = digits.slice(first).replace(/(\d{3})(?=\d)/g, '$1,')
  return head + rest
}

/** Format whole cents as grouped currency, e.g. `$2,210.00`, `Rp 2,210`. */
export function formatMoney(
  cents: number,
  currency: Currency | CurrencyCode = DEFAULT_CURRENCY,
  compact = false,
): string {
  const resolved = typeof currency === 'string' ? CURRENCIES[currency] : currency
  const sign = cents < 0 ? '-' : ''
  const absolute = Math.abs(Math.trunc(cents))
  if (resolved.decimals === 0) {
    const whole = Math.round((absolute + 0.5) / 100)
    return `${sign}${resolved.prefix}${groupThousands(whole)}`
  }
  const whole = Math.floor(absolute / 100)
  const remainder = absolute % 100
  if (compact && remainder === 0) return `${sign}${resolved.prefix}${groupThousands(whole)}`
  return `${sign}${resolved.prefix}${groupThousands(whole)}.${remainder.toString().padStart(2, '0')}`
}

/** Parse user text into cents; `null` when no digit is present. */
export function parseMoneyToCents(input: string, currency: Currency = DEFAULT_CURRENCY): number | null {
  const filtered = [...input].filter((ch) => /\d|\./.test(ch)).join('')
  if (!/\d/.test(filtered)) return null
  const firstDot = filtered.indexOf('.')
  const wholeText = (firstDot < 0 ? filtered : filtered.slice(0, firstDot)).slice(0, 9)
  const whole = Number.parseInt(wholeText || '0', 10)
  if (Number.isNaN(whole)) return null
  let fraction = ''
  if (currency.decimals > 0 && firstDot >= 0) {
    fraction = filtered
      .slice(firstDot + 1)
      .replace(/\D/g, '')
      .slice(0, currency.decimals)
  }
  const cents = whole * 100 + Number.parseInt(fraction.padEnd(2, '0') || '0', 10)
  return cents <= 2_147_483_647 ? cents : null
}

/** Keep a money input to `digits[.digits]` without reformatting under the caret. */
export function sanitizeMoneyInput(input: string, currency: Currency = DEFAULT_CURRENCY): string {
  const filtered = [...input].filter((ch) => /\d|\./.test(ch)).join('')
  const firstDot = filtered.indexOf('.')
  if (currency.decimals === 0) {
    return (firstDot < 0 ? filtered : filtered.slice(0, firstDot)).slice(0, 9)
  }
  if (firstDot < 0) return filtered.slice(0, 9)
  const whole = filtered.slice(0, firstDot).slice(0, 9)
  const fraction = filtered
    .slice(firstDot + 1)
    .replace(/\D/g, '')
    .slice(0, currency.decimals)
  return `${whole}.${fraction}`
}

/** `221000` cents → `2.2` (one decimal under 10k, whole thousands above). */
export function formatThousandsCompact(cents: number): string {
  const thousands = cents / 100_000
  if (thousands < 10) {
    const tenths = Math.round(thousands * 10)
    return tenths % 10 === 0 ? `${Math.trunc(tenths / 10)}` : `${Math.trunc(tenths / 10)}.${Math.abs(tenths % 10)}`
  }
  return Math.round(thousands).toString()
}

/** Bare decimal string for an amount input, e.g. `4700.5` / `8420`. */
export function amountInputText(cents: number, currency: Currency = DEFAULT_CURRENCY): string {
  if (currency.decimals === 0) return String(Math.round((Math.abs(cents) + 0.5) / 100))
  const sign = cents < 0 ? '-' : ''
  const absolute = Math.abs(cents)
  return `${sign}${Math.floor(absolute / 100)}.${(absolute % 100).toString().padStart(2, '0')}`
    .replace(/\.?0+$/, '')
}

/** `512.0` → `512`, `1.2` → `1.2`. */
export function formatOneDecimal(value: number): string {
  const tenths = Math.round(value * 10)
  return tenths % 10 === 0 ? `${Math.trunc(tenths / 10)}` : `${Math.trunc(tenths / 10)}.${Math.abs(tenths % 10)}`
}

/** Signed delta label: `+4.2%`, `-14%`, `0%`. */
export function formatPercent(value: number, digits = 1): string {
  const factor = 10 ** digits
  const rounded = Math.round(value * factor) / factor
  const sign = rounded > 0 ? '+' : ''
  return `${sign}${rounded.toFixed(digits).replace(/\.0+$/, '')}%`
}

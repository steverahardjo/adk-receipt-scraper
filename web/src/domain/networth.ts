import { formatMoney, type Currency } from './money'

export type NetWorthRange = 'week' | 'month' | 'quarter' | 'year'

export interface NetWorthPoint {
  label: string
  caption: string
  cents: number
}

export interface NetWorthTrend {
  week: NetWorthPoint[]
  month: NetWorthPoint[]
  quarter: NetWorthPoint[]
  year: NetWorthPoint[]
}

export const NET_WORTH_RANGES: { id: NetWorthRange; label: string; window: string }[] = [
  { id: 'week', label: '1W', window: '7d' },
  { id: 'month', label: '1M', window: '30d' },
  { id: 'quarter', label: '3M', window: '90d' },
  { id: 'year', label: '1Y', window: 'since start' },
]

export function netWorthSeries(trend: NetWorthTrend, range: NetWorthRange): NetWorthPoint[] {
  return trend[range]
}

export function netWorthCurrentCents(trend: NetWorthTrend): number {
  return trend.week.at(-1)?.cents ?? 0
}

export function netWorthChangeCents(trend: NetWorthTrend, range: NetWorthRange): number {
  const points = netWorthSeries(trend, range)
  if (points.length < 2) return 0
  return points[points.length - 1].cents - points[0].cents
}

export function netWorthChangePercent(trend: NetWorthTrend, range: NetWorthRange): number {
  const points = netWorthSeries(trend, range)
  const start = points[0]?.cents ?? 0
  if (start === 0 || points.length < 2) return 0
  return ((points[points.length - 1].cents - start) * 100) / start
}

export function netWorthChangeLabel(trend: NetWorthTrend, range: NetWorthRange, currency?: Currency): string {
  const change = netWorthChangeCents(trend, range)
  return change > 0 ? `+${formatMoney(change, currency)}` : formatMoney(change, currency)
}

export function netWorthPercentLabel(trend: NetWorthTrend, range: NetWorthRange): string {
  const tenths = Math.round(netWorthChangePercent(trend, range) * 10)
  const sign = tenths >= 0 ? '+' : ''
  const window = NET_WORTH_RANGES.find((item) => item.id === range)?.window ?? ''
  return `${sign}${Math.trunc(tenths / 10)}.${Math.abs(tenths % 10)}% ${window}`
}

export const sampleNetWorth: NetWorthTrend = {
  week: [
    { label: 'Mon', caption: 'Mon 7 Dec', cents: 4_244_000 },
    { label: 'Tue', caption: 'Tue 8 Dec', cents: 4_268_500 },
    { label: 'Wed', caption: 'Wed 9 Dec', cents: 4_251_200 },
    { label: 'Thu', caption: 'Thu 10 Dec', cents: 4_290_000 },
    { label: 'Fri', caption: 'Fri 11 Dec', cents: 4_302_400 },
    { label: 'Sat', caption: 'Sat 12 Dec', cents: 4_267_000 },
    { label: 'Sun', caption: 'Sun 13 Dec', cents: 4_285_000 },
  ],
  month: [
    { label: 'W1', caption: 'Week 1', cents: 4_102_000 },
    { label: 'W2', caption: 'Week 2', cents: 4_196_500 },
    { label: 'W3', caption: 'Week 3', cents: 4_244_000 },
    { label: 'W4', caption: 'Week 4', cents: 4_285_000 },
  ],
  quarter: [
    { label: 'Sep', caption: 'September 2026', cents: 3_902_600 },
    { label: 'Oct', caption: 'October 2026', cents: 3_968_000 },
    { label: 'Nov', caption: 'November 2026', cents: 4_126_400 },
    { label: 'Dec', caption: 'December 2026', cents: 4_285_000 },
  ],
  year: [
    { label: 'Jan', caption: 'January 2026', cents: 3_051_000 },
    { label: 'Feb', caption: 'February 2026', cents: 3_142_000 },
    { label: 'Mar', caption: 'March 2026', cents: 3_298_500 },
    { label: 'Apr', caption: 'April 2026', cents: 3_264_000 },
    { label: 'May', caption: 'May 2026', cents: 3_410_000 },
    { label: 'Jun', caption: 'June 2026', cents: 3_586_400 },
    { label: 'Jul', caption: 'July 2026', cents: 3_540_200 },
    { label: 'Aug', caption: 'August 2026', cents: 3_731_000 },
    { label: 'Sep', caption: 'September 2026', cents: 3_902_600 },
    { label: 'Oct', caption: 'October 2026', cents: 3_968_000 },
    { label: 'Nov', caption: 'November 2026', cents: 4_126_400 },
    { label: 'Dec', caption: 'December 2026', cents: 4_285_000 },
  ],
}

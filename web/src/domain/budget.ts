import { formatMoney, formatThousandsCompact, type Currency } from './money'

export type BudgetPeriodId = 'december' | 'november' | 'q4'

export interface BudgetPeriod {
  id: BudgetPeriodId
  label: string
}

export const BUDGET_PERIODS: BudgetPeriod[] = [
  { id: 'december', label: 'December' },
  { id: 'november', label: 'November' },
  { id: 'q4', label: 'Q4 2026' },
]

export interface ChartPoint {
  label: string
  value: number
}

export interface CategoryShare {
  label: string
  percent: number
}

export interface PocketBudget {
  id: string
  name: string
  spentCents: number
  capCents: number
}

export interface BudgetSnapshot {
  period: BudgetPeriod
  spentCents: number
  capCents: number
  deltaLabel: string
  deltaPositive: boolean
  averagePerDayCents: number
  dailySpend: ChartPoint[]
  trend: ChartPoint[]
  trendLabel: string
  trendPositive: boolean
  categories: CategoryShare[]
  pockets: PocketBudget[]
}

export function spentShort(snapshot: BudgetSnapshot, currency?: Currency): string {
  if (snapshot.spentCents >= 100_000 && (currency?.decimals ?? 2) > 0) {
    return `${currency?.prefix ?? '$'}${formatThousandsCompact(snapshot.spentCents)}k`
  }
  return formatMoney(snapshot.spentCents, currency, true)
}

export function pocketProgress(pocket: PocketBudget): number {
  if (pocket.capCents <= 0) return 0
  return Math.min(1, Math.max(0, pocket.spentCents / pocket.capCents))
}

export function budgetRemainingCents(snapshot: BudgetSnapshot): number {
  return Math.max(0, snapshot.capCents - snapshot.spentCents)
}

export function sampleBudget(periodId: BudgetPeriodId): BudgetSnapshot {
  const period = BUDGET_PERIODS.find((item) => item.id === periodId) ?? BUDGET_PERIODS[0]
  if (periodId === 'november') {
    return {
      period,
      spentCents: 218_000,
      capCents: 300_000,
      deltaLabel: '-3% vs avg',
      deltaPositive: true,
      averagePerDayCents: 7_300,
      dailySpend: [
        { label: 'M', value: 72 }, { label: 'T', value: 48 }, { label: 'W', value: 88 },
        { label: 'T', value: 36 }, { label: 'F', value: 64 }, { label: 'S', value: 56 },
        { label: 'S', value: 40 },
      ],
      trend: [
        { label: 'Jun', value: 2380 }, { label: 'Jul', value: 2290 }, { label: 'Aug', value: 2180 },
        { label: 'Sep', value: 2420 }, { label: 'Oct', value: 2050 }, { label: 'Nov', value: 2180 },
      ],
      trendLabel: '-8.4% Jun–Nov',
      trendPositive: true,
      categories: [
        { label: 'Groceries', percent: 38 }, { label: 'Dining', percent: 27 },
        { label: 'Transport', percent: 21 }, { label: 'Subs', percent: 14 },
      ],
      pockets: [
        { id: 'dining', name: 'Dining & coffee', spentCents: 46_300, capCents: 50_000 },
        { id: 'groceries', name: 'Groceries', spentCents: 61_800, capCents: 75_000 },
        { id: 'transport', name: 'Transport & fuel', spentCents: 31_400, capCents: 40_000 },
        { id: 'subscriptions', name: 'Subscriptions', spentCents: 14_200, capCents: 15_000 },
      ],
    }
  }
  if (periodId === 'q4') {
    return {
      period,
      spentCents: 660_000,
      capCents: 900_000,
      deltaLabel: '+2.1% vs Q3',
      deltaPositive: false,
      averagePerDayCents: 7_200,
      dailySpend: [
        { label: 'Oct 1', value: 64 }, { label: 'Nov 1', value: 72 }, { label: 'Dec 1', value: 58 },
        { label: 'Dec 8', value: 84 }, { label: 'Dec 15', value: 66 }, { label: 'Dec 22', value: 92 },
        { label: 'Dec 31', value: 48 },
      ],
      trend: [
        { label: 'Q1', value: 6980 }, { label: 'Q2', value: 6720 },
        { label: 'Q3', value: 6460 }, { label: 'Q4', value: 6600 },
      ],
      trendLabel: '+2.1% Q3–Q4',
      trendPositive: false,
      categories: [
        { label: 'Groceries', percent: 40 }, { label: 'Dining', percent: 29 },
        { label: 'Transport', percent: 19 }, { label: 'Subs', percent: 12 },
      ],
      pockets: [
        { id: 'dining', name: 'Dining & coffee', spentCents: 133_200, capCents: 150_000 },
        { id: 'groceries', name: 'Groceries', spentCents: 189_600, capCents: 225_000 },
        { id: 'transport', name: 'Transport & fuel', spentCents: 96_800, capCents: 120_000 },
        { id: 'subscriptions', name: 'Subscriptions', spentCents: 44_100, capCents: 45_000 },
      ],
    }
  }
  return {
    period,
    spentCents: 221_000,
    capCents: 300_000,
    deltaLabel: '-14% vs avg',
    deltaPositive: true,
    averagePerDayCents: 7_300,
    dailySpend: [
      { label: 'M', value: 40 }, { label: 'T', value: 56 }, { label: 'W', value: 32 },
      { label: 'T', value: 64 }, { label: 'F', value: 48 }, { label: 'S', value: 80 },
      { label: 'S', value: 24 },
    ],
    trend: [
      { label: 'Jul', value: 2290 }, { label: 'Aug', value: 2180 }, { label: 'Sep', value: 2420 },
      { label: 'Oct', value: 2050 }, { label: 'Nov', value: 2180 }, { label: 'Dec', value: 2210 },
    ],
    trendLabel: '-8.2% Jul–Dec',
    trendPositive: true,
    categories: [
      { label: 'Groceries', percent: 42 }, { label: 'Dining', percent: 30 },
      { label: 'Transport', percent: 18 }, { label: 'Subs', percent: 10 },
    ],
    pockets: [
      { id: 'dining', name: 'Dining & coffee', spentCents: 41_250, capCents: 50_000 },
      { id: 'groceries', name: 'Groceries', spentCents: 58_420, capCents: 75_000 },
      { id: 'transport', name: 'Transport & fuel', spentCents: 24_500, capCents: 40_000 },
      { id: 'subscriptions', name: 'Subscriptions', spentCents: 14_800, capCents: 15_000 },
    ],
  }
}

export const budgetColorClasses = [
  'bg-primary',
  'bg-[color:var(--chart-2)]',
  'bg-[color:var(--chart-3)]',
  'bg-[color:var(--chart-5)]',
]

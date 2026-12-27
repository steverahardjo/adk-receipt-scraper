import { CalendarMonth, type CalendarDay } from './date'
import { formatMoney, type Currency } from './money'

export type Liquidity = 'liquid' | 'illiquid'

export type AssetKind = 'debit' | 'credit' | 'ewallet' | 'property' | 'vehicle' | 'metal' | 'equity' | 'fund'

export interface AssetKindMeta {
  id: AssetKind
  label: string
  liquidity: Liquidity
}

export const ASSET_KINDS: AssetKindMeta[] = [
  { id: 'debit', label: 'Debit', liquidity: 'liquid' },
  { id: 'credit', label: 'Credit', liquidity: 'liquid' },
  { id: 'ewallet', label: 'E-wallet', liquidity: 'liquid' },
  { id: 'property', label: 'Property', liquidity: 'illiquid' },
  { id: 'vehicle', label: 'Vehicle', liquidity: 'illiquid' },
  { id: 'metal', label: 'Gold', liquidity: 'illiquid' },
  { id: 'equity', label: 'Stock', liquidity: 'illiquid' },
  { id: 'fund', label: 'Index', liquidity: 'illiquid' },
]

export function assetKindLabel(kind: AssetKind): string {
  return ASSET_KINDS.find((item) => item.id === kind)?.label ?? kind
}

export function assetKindLiquidity(kind: AssetKind): Liquidity {
  return ASSET_KINDS.find((item) => item.id === kind)?.liquidity ?? 'liquid'
}

export interface Asset {
  id: string
  kind: AssetKind
  name: string
  institution: string
  mask: string
  /** Signed cents; a credit card carries what is owed as a negative figure. */
  amountCents: number
  deltaLabel: string
  deltaPositive: boolean
}

export function assetMetaLabel(asset: Asset): string {
  return [asset.institution, asset.mask].filter(Boolean).join(' · ')
}

export function assetAmountLabel(asset: Asset, currency?: Currency): string {
  return formatMoney(asset.amountCents, currency)
}

export type GoalCadence = 'weekly' | 'biweekly' | 'monthly' | 'once'
export type GoalRelease = 'keep' | 'pocket' | 'payout'

export interface GoalCadenceMeta {
  id: GoalCadence
  label: string
  unit: string
  perMonth: number
  perYear: number
}

export const GOAL_CADENCES: GoalCadenceMeta[] = [
  { id: 'weekly', label: 'Every week', unit: 'wk', perMonth: 52 / 12, perYear: 52 },
  { id: 'biweekly', label: 'Every 2 weeks', unit: '2wk', perMonth: 26 / 12, perYear: 26 },
  { id: 'monthly', label: 'Every month', unit: 'mo', perMonth: 1, perYear: 12 },
  { id: 'once', label: 'One time', unit: 'once', perMonth: 1, perYear: 1 },
]

export const GOAL_RELEASES: { id: GoalRelease; label: string }[] = [
  { id: 'keep', label: 'Keep as holding' },
  { id: 'pocket', label: 'Move to pocket' },
  { id: 'payout', label: 'Pay out' },
]

export interface GoalFunding {
  assetId: string | null
  label: string
  amountCents: number
}

export interface Goal {
  id: string
  title: string
  targetCents: number
  due: CalendarMonth | null
  cadence: GoalCadence
  contributionCents: number
  release: GoalRelease
  funding: GoalFunding[]
}

export function goalFundedCents(goal: Goal): number {
  return goal.funding.reduce((sum, item) => sum + item.amountCents, 0)
}

export function goalRemainingCents(goal: Goal): number {
  return Math.max(0, goal.targetCents - goalFundedCents(goal))
}

export function goalProgress(goal: Goal): number {
  if (goal.targetCents <= 0) return 0
  return Math.min(1, Math.max(0, goalFundedCents(goal) / goal.targetCents))
}

export function goalDueLabel(goal: Goal): string {
  return goal.due?.shortLabel ?? 'No date'
}

export function goalIsMatured(goal: Goal, today: CalendarMonth): boolean {
  return goal.due !== null && today.compareTo(goal.due) > 0
}

export function goalTicksLeft(goal: Goal, today: CalendarMonth): number {
  if (!goal.due) return 1
  const months = today.monthsUntil(goal.due)
  if (months <= 0) return 1
  const cadence = GOAL_CADENCES.find((item) => item.id === goal.cadence) ?? GOAL_CADENCES[2]
  return Math.max(1, Math.trunc(months * cadence.perMonth))
}

export function goalRequiredPerTickCents(goal: Goal, today: CalendarMonth): number | null {
  if (!goal.due) return null
  const remaining = goalRemainingCents(goal)
  if (remaining === 0) return 0
  if (today.compareTo(goal.due) >= 0) return remaining
  const ticks = goalTicksLeft(goal, today)
  return Math.ceil(remaining / ticks)
}

export function goalProjectedMonth(goal: Goal, today: CalendarMonth): CalendarMonth | null {
  if (goalRemainingCents(goal) === 0) return today
  if (goal.contributionCents <= 0) return null
  const ticks = Math.ceil(goalRemainingCents(goal) / goal.contributionCents)
  const cadence = GOAL_CADENCES.find((item) => item.id === goal.cadence) ?? GOAL_CADENCES[2]
  const months = Math.max(1, Math.ceil(ticks / cadence.perMonth))
  return today.plusMonths(months)
}

export function goalPaceLabel(goal: Goal, today: CalendarMonth): string {
  if (goal.targetCents <= 0) return 'unset'
  if (goalRemainingCents(goal) === 0) return 'funded'
  if (!goal.due) return 'no date'
  const projected = goalProjectedMonth(goal, today)
  if (!projected) return 'no plan'
  const late = goal.due.monthsUntil(projected)
  return late > 0 ? `${late} mo late` : 'on pace'
}

export function goalPlanLabel(goal: Goal): string {
  if (goal.contributionCents <= 0) return ''
  const cadence = GOAL_CADENCES.find((item) => item.id === goal.cadence) ?? GOAL_CADENCES[2]
  return `${formatMoney(goal.contributionCents, undefined, true)}/${cadence.unit}`
}

export interface AssetGroup {
  kind: AssetKind
  subtotalCents: number
  assets: Asset[]
}

export interface PortfolioSnapshot {
  assets: Asset[]
  goals: Goal[]
}

export function portfolioTotal(portfolio: PortfolioSnapshot, liquidity: Liquidity): number {
  return portfolio.assets
    .filter((asset) => assetKindLiquidity(asset.kind) === liquidity)
    .reduce((sum, asset) => sum + asset.amountCents, 0)
}

export function portfolioCount(portfolio: PortfolioSnapshot, liquidity: Liquidity): number {
  return portfolio.assets.filter((asset) => assetKindLiquidity(asset.kind) === liquidity).length
}

export function portfolioGroups(portfolio: PortfolioSnapshot, liquidity: Liquidity): AssetGroup[] {
  return ASSET_KINDS.filter((kind) => kind.liquidity === liquidity)
    .map((kind) => {
      const assets = portfolio.assets.filter((asset) => asset.kind === kind.id)
      if (assets.length === 0) return null
      return {
        kind: kind.id,
        subtotalCents: assets.reduce((sum, asset) => sum + asset.amountCents, 0),
        assets,
      }
    })
    .filter((group): group is AssetGroup => group !== null)
}

export function portfolioNetWorthCents(portfolio: PortfolioSnapshot): number {
  return portfolioTotal(portfolio, 'liquid') + portfolioTotal(portfolio, 'illiquid')
}

export function netWorthChangeSinceLastWeek(points: { cents: number }[], today?: CalendarDay): number {
  void today
  if (points.length < 2) return 0
  return points[points.length - 1].cents - points[0].cents
}

export const samplePortfolio: PortfolioSnapshot = {
  assets: [
    {
      id: 'a1', kind: 'debit', name: 'BCA Checking', institution: 'BCA', mask: '••••4821',
      amountCents: 1_240_050, deltaLabel: '+2.1%', deltaPositive: true,
    },
    {
      id: 'a2', kind: 'debit', name: 'Mandiri Savings', institution: 'Mandiri', mask: '••••1190',
      amountCents: 860_000, deltaLabel: '+1.4%', deltaPositive: true,
    },
    {
      id: 'a3', kind: 'ewallet', name: 'GoPay', institution: 'Gojek', mask: '',
      amountCents: 42_025, deltaLabel: '-3.2%', deltaPositive: false,
    },
    {
      id: 'a4', kind: 'credit', name: 'Visa Platinum', institution: 'CIMB', mask: '••••7734',
      amountCents: -184_075, deltaLabel: 'Owed', deltaPositive: false,
    },
    {
      id: 'a5', kind: 'equity', name: 'S&P 500 ETF', institution: 'Interactive Brokers', mask: '',
      amountCents: 1_200_000, deltaLabel: '+8.6%', deltaPositive: true,
    },
    {
      id: 'a6', kind: 'fund', name: 'Vanguard Total World', institution: 'Ajaib', mask: '',
      amountCents: 642_000, deltaLabel: '+5.2%', deltaPositive: true,
    },
    {
      id: 'a7', kind: 'metal', name: 'Antam Gold 10g', institution: 'Pegadaian', mask: '',
      amountCents: 230_000, deltaLabel: '+1.9%', deltaPositive: true,
    },
    {
      id: 'a8', kind: 'vehicle', name: 'Honda CB500X', institution: '', mask: '',
      amountCents: 255_000, deltaLabel: '-4.0%', deltaPositive: false,
    },
  ],
  goals: [
    {
      id: 'g1', title: 'Emergency fund', targetCents: 900_000, due: new CalendarMonth(2027, 6),
      cadence: 'monthly', contributionCents: 100_000, release: 'pocket',
      funding: [{ assetId: 'a2', label: 'Mandiri Savings', amountCents: 510_000 }],
    },
    {
      id: 'g2', title: 'Japan trip', targetCents: 450_000, due: new CalendarMonth(2027, 9),
      cadence: 'monthly', contributionCents: 50_000, release: 'payout',
      funding: [{ assetId: null, label: 'Monthly sweep', amountCents: 165_000 }],
    },
    {
      id: 'g3', title: 'New MacBook', targetCents: 320_000, due: null,
      cadence: 'biweekly', contributionCents: 25_000, release: 'payout',
      funding: [{ assetId: null, label: 'Monthly sweep', amountCents: 96_000 }],
    },
    {
      id: 'g4', title: 'Home down payment', targetCents: 3_000_000, due: new CalendarMonth(2028, 12),
      cadence: 'monthly', contributionCents: 250_000, release: 'keep',
      funding: [{ assetId: 'a6', label: 'Vanguard Total World', amountCents: 642_000 }],
    },
  ],
}

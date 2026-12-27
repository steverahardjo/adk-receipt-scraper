import * as React from 'react'
import { Link, createFileRoute } from '@tanstack/react-router'
import {
  ArrowRight,
  ArrowUpRight,
  CalendarDays,
  Inbox,
  Landmark,
  PiggyBank,
  Plus,
  Sparkles,
  TrendingUp,
} from 'lucide-react'
import { useSaku } from '@/components/providers/saku-data-provider'
import { usePreferences } from '@/components/theme-provider'
import { Delta, Money } from '@/components/saku/money'
import { NetWorthChart } from '@/components/saku/net-worth-chart'
import { PageHeader } from '@/components/saku/page-header'
import { SectionCard } from '@/components/saku/section-card'
import { StatCard } from '@/components/saku/stat-card'
import { StatusPill } from '@/components/saku/status-pill'
import { Button } from '@/components/ui/button'
import { Progress } from '@/components/ui/progress'
import { ToggleGroup, ToggleGroupItem } from '@/components/ui/toggle-group'
import { sampleMonth, sampleToday } from '@/domain/date'
import { pendingInboxCount } from '@/domain/inbox'
import { CURRENCIES, formatMoney } from '@/domain/money'
import {
  NET_WORTH_RANGES,
  netWorthChangeCents,
  netWorthCurrentCents,
  netWorthPercentLabel,
  netWorthSeries,
  sampleNetWorth,
  type NetWorthRange,
} from '@/domain/networth'
import {
  goalPaceLabel,
  goalProgress,
  portfolioGroups,
  portfolioTotal,
} from '@/domain/portfolio'
import { sampleBudget } from '@/domain/budget'
import { relativeLabel } from '@/domain/relative'

export const Route = createFileRoute('/_app/home')({ component: HomePage })

function HomePage() {
  const { ledger, commitments, portfolio, inbox, openInspector } = useSaku()
  const { preferences } = usePreferences()
  const currencyCode = preferences.currency
  const currency = CURRENCIES[currencyCode]
  const [range, setRange] = React.useState<NetWorthRange>('month')

  const netWorth = netWorthCurrentCents(sampleNetWorth)
  const change = netWorthChangeCents(sampleNetWorth, range)
  const percentLabel = netWorthPercentLabel(sampleNetWorth, range)
  const liquid = portfolioTotal(portfolio, 'liquid')
  const illiquid = portfolioTotal(portfolio, 'illiquid')
  const total = liquid + illiquid
  const liquidShare = total === 0 ? 0 : Math.round((liquid / total) * 100)

  const budget = sampleBudget('december')
  const thisMonth = ledger.period({ kind: 'month', month: sampleMonth })
  const upcoming = commitments.upcoming(sampleToday, 30).slice(0, 5)
  const recent = ledger.transactions.slice(0, 6)
  const goals = [...portfolio.goals]
    .sort((a, b) => goalProgress(b) - goalProgress(a))
    .slice(0, 3)

  return (
    <div className="mx-auto max-w-[1440px] space-y-gutter">
      <PageHeader
        eyebrow={sampleToday.longLabel}
        title="Good morning, Arka"
        description={`Net worth is ${formatMoney(netWorth, currency)}. ${upcoming.length} upcoming commitments and ${pendingInboxCount(inbox)} inbox items need a look.`}
        actions={
          <>
            <Button asChild variant="secondary" className="rounded-full">
              <Link to="/inbox">
                <Inbox className="size-4" aria-hidden="true" /> Review inbox
              </Link>
            </Button>
            <Button asChild className="rounded-full">
              <Link to="/add/expense">
                <Plus className="size-4" aria-hidden="true" /> Add expense
              </Link>
            </Button>
          </>
        }
      />

      <div className="grid gap-gutter xl:grid-cols-12">
        <SectionCard
          title="Net worth"
          description="Liquid and illiquid holdings, net of card debt"
          className="xl:col-span-8"
          action={
            <ToggleGroup
              type="single"
              value={range}
              onValueChange={(value) => value && setRange(value as NetWorthRange)}
              aria-label="Net worth range"
              className="rounded-full bg-surface-container p-1"
            >
              {NET_WORTH_RANGES.map((item) => (
                <ToggleGroupItem
                  key={item.id}
                  value={item.id}
                  aria-label={`Show ${item.window}`}
                  className="h-7 rounded-full px-2.5 font-mono text-[11px]"
                >
                  {item.label}
                </ToggleGroupItem>
              ))}
            </ToggleGroup>
          }
        >
          <div className="flex flex-wrap items-end justify-between gap-3 pb-4">
            <div className="space-y-1">
              <p className="font-display text-[34px] leading-10 font-semibold tracking-tight tabular">
                <Money cents={netWorth} currency={currencyCode} />
              </p>
              <div className="flex items-center gap-2 text-xs text-muted-foreground">
                <Delta label={percentLabel} positive={change >= 0} />
                <span>
                  <Money cents={Math.abs(change)} currency={currencyCode} signed={false} /> over {range === 'week' ? '7 days' : range === 'month' ? '30 days' : range === 'quarter' ? '90 days' : 'the year'}
                </span>
              </div>
            </div>
            <div className="text-right text-xs text-muted-foreground">
              <p className="inline-flex items-center gap-1 text-positive">
                <TrendingUp className="size-3.5" aria-hidden="true" /> +1.0% this week
              </p>
              <p className="mt-1">Last synced just now</p>
            </div>
          </div>
          <NetWorthChart points={netWorthSeries(sampleNetWorth, range)} currency={currency} height={220} />

          <div className="mt-5 grid gap-4 border-t border-border/60 pt-4 sm:grid-cols-2">
            <div className="space-y-2">
              <div className="flex items-center justify-between text-xs">
                <span className="inline-flex items-center gap-1.5 font-medium">
                  <Landmark className="size-3.5 text-primary" aria-hidden="true" /> Liquid
                </span>
                <span className="font-mono tabular">
                  <Money cents={liquid} currency={currencyCode} /> · {liquidShare}%
                </span>
              </div>
              <Progress value={liquidShare} className="h-2 rounded-full" aria-label="Liquid share of net worth" />
              <p className="text-[11px] text-muted-foreground">
                {portfolioGroups(portfolio, 'liquid').reduce((sum, group) => sum + group.assets.length, 0)} accounts, cards and wallets
              </p>
            </div>
            <div className="space-y-2">
              <div className="flex items-center justify-between text-xs">
                <span className="inline-flex items-center gap-1.5 font-medium">
                  <PiggyBank className="size-3.5 text-[color:var(--chart-2)]" aria-hidden="true" /> Illiquid
                </span>
                <span className="font-mono tabular">
                  <Money cents={illiquid} currency={currencyCode} /> · {100 - liquidShare}%
                </span>
              </div>
              <Progress value={100 - liquidShare} className="h-2 rounded-full" aria-label="Illiquid share of net worth" />
              <p className="text-[11px] text-muted-foreground">
                {portfolioGroups(portfolio, 'illiquid').reduce((sum, group) => sum + group.assets.length, 0)} investments, property and vehicles
              </p>
            </div>
          </div>
        </SectionCard>

        <div className="grid content-start gap-gutter xl:col-span-4">
          <SectionCard
            title="This month"
            description="December 2026 · 18 days left"
            action={
              <Button asChild variant="ghost" size="sm" className="rounded-full">
                <Link to="/budgets">
                  Budgets <ArrowRight className="size-3.5" aria-hidden="true" />
                </Link>
              </Button>
            }
          >
            <div className="space-y-4">
              <div className="flex items-end justify-between gap-3">
                <div>
                  <p className="font-display text-3xl font-semibold tracking-tight tabular">
                    <Money cents={thisMonth.outflowCents} currency={currencyCode} />
                  </p>
                  <p className="text-xs text-muted-foreground">spent of <Money cents={budget.capCents} currency={currencyCode} compact /> cap</p>
                </div>
                <Delta label={budget.deltaLabel} positive={budget.deltaPositive} />
              </div>
              <Progress
                value={Math.min(100, Math.round((thisMonth.outflowCents / budget.capCents) * 100))}
                className="h-2.5 rounded-full"
                aria-label="Monthly spending against cap"
              />
              <dl className="grid grid-cols-3 gap-2 text-center">
                <div className="rounded-2xl bg-surface-container px-2 py-2.5">
                  <dt className="text-[10px] tracking-wide text-muted-foreground uppercase">Income</dt>
                  <dd className="mt-1 font-mono text-xs font-medium text-positive tabular">
                    <Money cents={thisMonth.incomeCents} currency={currencyCode} compact />
                  </dd>
                </div>
                <div className="rounded-2xl bg-surface-container px-2 py-2.5">
                  <dt className="text-[10px] tracking-wide text-muted-foreground uppercase">Daily avg</dt>
                  <dd className="mt-1 font-mono text-xs font-medium tabular">
                    <Money cents={budget.averagePerDayCents} currency={currencyCode} compact />
                  </dd>
                </div>
                <div className="rounded-2xl bg-surface-container px-2 py-2.5">
                  <dt className="text-[10px] tracking-wide text-muted-foreground uppercase">Left</dt>
                  <dd className="mt-1 font-mono text-xs font-medium tabular">
                    <Money cents={Math.max(0, budget.capCents - thisMonth.outflowCents)} currency={currencyCode} compact />
                  </dd>
                </div>
              </dl>
            </div>
          </SectionCard>

          <SectionCard
            title="Saku AI"
            description="Ask about anything in your ledger"
            action={<StatusPill label="Ready" tone="positive" />}
          >
            <div className="space-y-3">
              <p className="flex items-start gap-2.5 text-sm text-muted-foreground">
                <Sparkles className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
                Dining is 30% of spending this month and still under cap. Ask how to move $150/month into your Emergency fund.
              </p>
              <Button asChild size="sm" variant="secondary" className="rounded-full">
                <Link to="/ai">
                  Open AI Plan <ArrowUpRight className="size-3.5" aria-hidden="true" />
                </Link>
              </Button>
            </div>
          </SectionCard>
        </div>
      </div>

      <div className="grid gap-gutter md:grid-cols-2 xl:grid-cols-4">
        <StatCard
          label="Liquid available"
          value={<Money cents={liquid} currency={currencyCode} compact />}
          hint="4 accounts including card debt"
          delta={<Delta label="+1.6%" positive />}
          icon={Landmark}
          tone="positive"
        />
        <StatCard
          label="Due in 30 days"
          value={<Money cents={commitments.dueCents(sampleToday, 30)} currency={currencyCode} compact />}
          hint={`${upcoming.length} open commitments`}
          delta={<StatusPill label={`${commitments.overdue(sampleToday).length} overdue`} tone="negative" />}
          icon={CalendarDays}
          tone="pending"
        />
        <StatCard
          label="Goals funded"
          value={<Money cents={portfolio.goals.reduce((sum, goal) => sum + goal.targetCents * goalProgress(goal), 0)} currency={currencyCode} compact />}
          hint={`${goals.length} active goals in view`}
          icon={PiggyBank}
          tone="accent"
        />
        <StatCard
          label="Inbox to review"
          value={pendingInboxCount(inbox)}
          hint="Receipts and bookings awaiting approval"
          icon={Inbox}
          tone="neutral"
        />
      </div>

      <div className="grid gap-gutter xl:grid-cols-12">
        <SectionCard
          title="Upcoming"
          description="Open commitments due in the next 30 days"
          className="xl:col-span-5"
          action={
            <Button asChild variant="ghost" size="sm" className="rounded-full">
              <Link to="/expenses/scheduled">
                All scheduled <ArrowRight className="size-3.5" aria-hidden="true" />
              </Link>
            </Button>
          }
          contentClassName="px-2"
        >
          <ul className="divide-y divide-border/50">
            {upcoming.map((item) => {
              const days = relativeLabel(sampleToday.daysUntil(item.dueDay), false)
              return (
                <li key={item.id}>
                  <button
                    type="button"
                    onClick={() => openInspector({ kind: 'commitment', id: item.id })}
                    className="flex w-full items-center gap-3 rounded-xl px-3 py-2.5 text-left transition-colors hover:bg-surface-container"
                  >
                    <span className="flex size-9 shrink-0 flex-col items-center justify-center rounded-xl bg-surface-container font-mono text-[10px] leading-tight">
                      <span className="text-muted-foreground">{item.dueDay.monthLabel}</span>
                      <span className="text-xs font-medium">{item.dueDay.day}</span>
                    </span>
                    <span className="min-w-0 flex-1">
                      <span className="block truncate text-sm font-medium">{item.title}</span>
                      <span className="block text-xs text-muted-foreground">
                        {item.pocket} · {days}
                      </span>
                    </span>
                    <span className="font-mono text-sm tabular">
                      {item.amountCents === null ? (
                        <span className="text-xs text-muted-foreground">TBD</span>
                      ) : (
                        <Money cents={item.amountCents} currency={currencyCode} />
                      )}
                    </span>
                  </button>
                </li>
              )
            })}
          </ul>
        </SectionCard>

        <SectionCard
          title="Goals"
          description="Funding progress across your plan"
          className="xl:col-span-4"
          action={
            <Button asChild variant="ghost" size="sm" className="rounded-full">
              <Link to="/funds">
                Funds <ArrowRight className="size-3.5" aria-hidden="true" />
              </Link>
            </Button>
          }
        >
          <ul className="space-y-3">
            {goals.map((goal) => {
              const percent = Math.round(goalProgress(goal) * 100)
              const pace = goalPaceLabel(goal, sampleMonth)
              return (
                <li key={goal.id}>
                  <button
                    type="button"
                    onClick={() => openInspector({ kind: 'goal', id: goal.id })}
                    className="w-full space-y-2 rounded-2xl bg-surface-container px-4 py-3 text-left transition-colors hover:bg-surface-high"
                  >
                    <span className="flex items-center justify-between gap-2">
                      <span className="truncate text-sm font-medium">{goal.title}</span>
                      <span className="font-mono text-xs tabular">{percent}%</span>
                    </span>
                    <Progress value={percent} className="h-1.5 rounded-full" aria-label={`${goal.title} progress`} />
                    <span className="flex items-center justify-between text-[11px] text-muted-foreground">
                      <span>{goal.due?.shortLabel ?? 'No date'}</span>
                      <span className={pace === 'on pace' || pace === 'funded' ? 'text-positive' : 'text-pending'}>{pace}</span>
                    </span>
                  </button>
                </li>
              )
            })}
          </ul>
        </SectionCard>

        <SectionCard
          title="Recent ledger"
          description="Latest transactions across all pockets"
          className="xl:col-span-3"
          action={
            <Button asChild variant="ghost" size="sm" className="rounded-full">
              <Link to="/expenses">
                All <ArrowRight className="size-3.5" aria-hidden="true" />
              </Link>
            </Button>
          }
          contentClassName="px-2"
        >
          <ul className="divide-y divide-border/50">
            {recent.map((row) => (
              <li key={row.id}>
                <button
                  type="button"
                  onClick={() => openInspector({ kind: 'transaction', id: row.id })}
                  className="flex w-full items-center gap-2.5 rounded-xl px-2 py-2 text-left transition-colors hover:bg-surface-container"
                >
                  <span className="flex size-8 shrink-0 items-center justify-center rounded-xl bg-surface-container text-xs font-medium">
                    {row.merchant.slice(0, 1)}
                  </span>
                  <span className="min-w-0 flex-1">
                    <span className="block truncate text-xs font-medium">{row.merchant}</span>
                    <span className="block truncate text-[11px] text-muted-foreground">
                      {row.pocket} · {row.date.label}
                    </span>
                  </span>
                  <Money
                    cents={row.amountCents}
                    currency={currencyCode}
                    signed
                    className="text-[11px]"
                  />
                </button>
              </li>
            ))}
          </ul>
        </SectionCard>
      </div>
    </div>
  )
}

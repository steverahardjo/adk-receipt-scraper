import * as React from 'react'
import { Link, createFileRoute } from '@tanstack/react-router'
import { CalendarClock, Check, Pencil, Plus, Target, TrendingDown, Wallet } from 'lucide-react'
import { toast } from 'sonner'
import { useSaku } from '@/components/providers/saku-data-provider'
import { usePreferences } from '@/components/theme-provider'
import { SakuBarChart } from '@/components/saku/bar-chart'
import { CategoryDonut } from '@/components/saku/category-donut'
import { Delta, Money } from '@/components/saku/money'
import { PageHeader } from '@/components/saku/page-header'
import { SectionCard } from '@/components/saku/section-card'
import { StatCard } from '@/components/saku/stat-card'
import { StatusPill } from '@/components/saku/status-pill'
import { TrendChart } from '@/components/saku/trend-chart'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Progress } from '@/components/ui/progress'
import { ToggleGroup, ToggleGroupItem } from '@/components/ui/toggle-group'
import {
  BUDGET_PERIODS,
  budgetRemainingCents,
  pocketProgress,
  spentShort,
  type BudgetPeriodId,
  type PocketBudget,
} from '@/domain/budget'
import { sampleMonth } from '@/domain/date'
import { CURRENCIES, amountInputText, parseMoneyToCents } from '@/domain/money'

export const Route = createFileRoute('/_app/budgets')({ component: BudgetsPage })

function PocketRow({
  pocket,
  currencyCode,
  onSave,
}: {
  pocket: PocketBudget
  currencyCode: 'USD' | 'IDR' | 'EUR'
  onSave: (cents: number) => void
}) {
  const currency = CURRENCIES[currencyCode]
  const [editing, setEditing] = React.useState(false)
  const [draft, setDraft] = React.useState(amountInputText(pocket.capCents, currency))
  const percent = Math.round(pocketProgress(pocket) * 100)
  const over = pocket.spentCents > pocket.capCents

  const commit = () => {
    const cents = parseMoneyToCents(draft, currency)
    if (cents === null || cents <= 0) {
      toast.error('Enter a cap greater than zero')
      return
    }
    onSave(cents)
    setEditing(false)
  }

  return (
    <li className="space-y-2.5 rounded-2xl bg-surface-container px-4 py-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="min-w-0">
          <p className="flex items-center gap-2 text-sm font-medium">
            {pocket.name}
            {percent >= 90 ? (
              <StatusPill label={over ? 'Over cap' : 'Near cap'} tone={over ? 'negative' : 'pending'} />
            ) : null}
          </p>
          <p className="text-[11px] text-muted-foreground">
            <Money cents={pocket.spentCents} currency={currencyCode} /> of{' '}
            <Money cents={pocket.capCents} currency={currencyCode} /> · {percent}%
          </p>
        </div>
        {editing ? (
          <div className="flex items-center gap-1.5">
            <Input
              autoFocus
              value={draft}
              onChange={(event) => setDraft(event.target.value)}
              onKeyDown={(event) => {
                if (event.key === 'Enter') commit()
                if (event.key === 'Escape') setEditing(false)
              }}
              aria-label={`${pocket.name} monthly cap`}
              className="h-8 w-28 rounded-full bg-surface-low text-right font-mono text-xs"
            />
            <Button size="icon" className="size-8 rounded-full" onClick={commit} aria-label="Save cap">
              <Check className="size-3.5" aria-hidden="true" />
            </Button>
          </div>
        ) : (
          <Button
            variant="ghost"
            size="sm"
            className="h-7 rounded-full text-xs"
            onClick={() => {
              setDraft(amountInputText(pocket.capCents, currency))
              setEditing(true)
            }}
          >
            <Pencil className="size-3" aria-hidden="true" /> Edit cap
          </Button>
        )}
      </div>
      <Progress
        value={percent}
        className="h-2 rounded-full"
        aria-label={`${pocket.name} budget used`}
      />
      <div className="flex items-center justify-between text-[11px] text-muted-foreground">
        <span>
          {over ? (
            <span className="text-negative">
              <Money cents={pocket.spentCents - pocket.capCents} currency={currencyCode} /> over
            </span>
          ) : (
            <>
              <Money cents={Math.max(0, pocket.capCents - pocket.spentCents)} currency={currencyCode} /> left
            </>
          )}
        </span>
        <span className="font-mono tabular">
          {pocket.capCents > 0 ? `${Math.round((pocket.spentCents / pocket.capCents) * 100)}% of cap` : 'No cap set'}
        </span>
      </div>
    </li>
  )
}

function BudgetsPage() {
  const { budgets, updatePocketCap, commitments, openInspector } = useSaku()
  const { preferences } = usePreferences()
  const currency = preferences.currency
  const [periodId, setPeriodId] = React.useState<BudgetPeriodId>('december')
  const snapshot = budgets[periodId]
  const remaining = budgetRemainingCents(snapshot)
  const percent = snapshot.capCents > 0 ? Math.round((snapshot.spentCents / snapshot.capCents) * 100) : 0
  const daysLeft = periodId === 'december' ? 18 : periodId === 'november' ? 0 : 18

  const committed = commitments.committedByPocket(sampleMonth)
  const committedTotal = [...committed.values()].reduce((sum, cents) => sum + cents, 0)
  const pocketList = snapshot.pockets

  return (
    <div className="mx-auto max-w-[1440px] space-y-gutter">
      <PageHeader
        eyebrow="Planning"
        title="Budgets"
        description="Monthly caps, daily pace and what is still committed outside your pockets."
        actions={
          <>
            <Button asChild variant="secondary" className="rounded-full">
              <Link to="/expenses/scheduled">
                <CalendarClock className="size-4" aria-hidden="true" /> Scheduled
              </Link>
            </Button>
            <Button asChild className="rounded-full">
              <Link to="/add/expense">
                <Plus className="size-4" aria-hidden="true" /> Log spend
              </Link>
            </Button>
          </>
        }
      />

      <div className="flex flex-wrap items-center justify-between gap-3">
        <ToggleGroup
          type="single"
          value={periodId}
          onValueChange={(value) => value && setPeriodId(value as BudgetPeriodId)}
          aria-label="Budget period"
          className="rounded-full bg-surface-container p-1"
        >
          {BUDGET_PERIODS.map((period) => (
            <ToggleGroupItem key={period.id} value={period.id} className="h-8 rounded-full px-4 text-xs">
              {period.label}
            </ToggleGroupItem>
          ))}
        </ToggleGroup>
        <p className="font-mono text-xs text-muted-foreground">
          {snapshot.period.label} · {daysLeft > 0 ? `${daysLeft} days left` : 'Closed'}
        </p>
      </div>

      <div className="grid gap-gutter md:grid-cols-2 xl:grid-cols-4">
        <StatCard
          label={`${snapshot.period.label} spent`}
          value={<Money cents={snapshot.spentCents} currency={currency} />}
          hint={`${percent}% of monthly cap`}
          delta={<Delta label={snapshot.deltaLabel} positive={snapshot.deltaPositive} />}
          icon={Wallet}
          tone="accent"
        />
        <StatCard
          label="Remaining"
          value={<Money cents={remaining} currency={currency} />}
          hint={`of ${(snapshot.capCents / 100).toLocaleString('en-US', { style: 'currency', currency: 'USD', maximumFractionDigits: 0 })} cap`}
          delta={<StatusPill label={remaining > 0 ? 'On track' : 'Cap reached'} tone={remaining > 0 ? 'positive' : 'negative'} />}
          icon={Target}
          tone={remaining > 0 ? 'positive' : 'negative'}
        />
        <StatCard
          label="Average per day"
          value={<Money cents={snapshot.averagePerDayCents} currency={currency} />}
          hint="Across spending days in the period"
          icon={TrendingDown}
          tone="neutral"
        />
        <StatCard
          label="Committed outside pockets"
          value={<Money cents={committedTotal} currency={currency} />}
          hint={`${committed.size} pockets with upcoming bills`}
          delta={<Link to="/expenses/scheduled" className="text-primary hover:underline">Review schedule</Link>}
          icon={CalendarClock}
          tone="pending"
        />
      </div>

      <div className="grid gap-gutter xl:grid-cols-12">
        <SectionCard
          title="Spending pace"
          description={`${snapshot.period.label} · spent against cap`}
          className="xl:col-span-7"
          action={
            <span className="font-mono text-sm font-medium tabular">{percent}%</span>
          }
        >
          <div className="space-y-4">
            <div className="flex flex-wrap items-end justify-between gap-3">
              <div>
                <p className="font-display text-3xl font-semibold tracking-tight tabular">
                  {spentShort(snapshot, CURRENCIES[currency])}
                </p>
                <p className="text-xs text-muted-foreground">
                  of <Money cents={snapshot.capCents} currency={currency} /> ·{' '}
                  <Money cents={remaining} currency={currency} compact /> left
                </p>
              </div>
              <Delta label={snapshot.deltaLabel} positive={snapshot.deltaPositive} />
            </div>
            <Progress value={percent} className="h-3 rounded-full" aria-label={`${snapshot.period.label} budget used`} />
            <div className="grid gap-4 border-t border-border/60 pt-4 lg:grid-cols-2">
              <div>
                <p className="mb-2 text-xs font-medium text-muted-foreground">Daily velocity</p>
                <SakuBarChart
                  label="Daily spending velocity"
                  data={snapshot.dailySpend}
                  height={170}
                  unit="USD"
                  color="var(--chart-1)"
                />
              </div>
              <div>
                <p className="mb-2 flex items-center justify-between text-xs font-medium text-muted-foreground">
                  <span>{snapshot.trendLabel}</span>
                  <StatusPill
                    label={snapshot.trendPositive ? 'Improving' : 'Rising'}
                    tone={snapshot.trendPositive ? 'positive' : 'negative'}
                  />
                </p>
                <TrendChart
                  label="Monthly spend trend"
                  data={snapshot.trend}
                  height={170}
                  color={snapshot.trendPositive ? 'var(--saku-positive)' : 'var(--saku-negative)'}
                />
              </div>
            </div>
          </div>
        </SectionCard>

        <SectionCard
          title="Where it went"
          description="Share of spend by category"
          className="xl:col-span-5"
          contentClassName="flex items-center"
        >
          <CategoryDonut
            segments={snapshot.categories}
            centerTitle={spentShort(snapshot, CURRENCIES[currency])}
            centerSubtitle={snapshot.period.label.toLowerCase()}
            className="w-full"
          />
        </SectionCard>
      </div>

      <div className="grid gap-gutter xl:grid-cols-12">
        <SectionCard
          title="Pocket caps"
          description="Edit a cap to rebalance the month"
          className="xl:col-span-7"
          contentClassName="px-4"
        >
          <ul className="space-y-2.5">
            {pocketList.map((pocket) => (
              <PocketRow
                key={pocket.id}
                pocket={pocket}
                currencyCode={currency}
                onSave={(cents) => {
                  updatePocketCap(periodId, pocket.id, cents)
                  toast.success('Cap updated', {
                    description: `${pocket.name} cap is now ${(cents / 100).toLocaleString('en-US', { style: 'currency', currency: 'USD' })}.`,
                  })
                }}
              />
            ))}
          </ul>
        </SectionCard>

        <div className="space-y-gutter xl:col-span-5">
          <SectionCard
            title="Committed outside budgets"
            description="Open scheduled items this month"
            action={
              <Button asChild variant="ghost" size="sm" className="rounded-full">
                <Link to="/expenses/scheduled">View all</Link>
              </Button>
            }
            contentClassName="space-y-2"
          >
            {[...committed.entries()].length === 0 ? (
              <p className="py-4 text-sm text-muted-foreground">No open commitments this month.</p>
            ) : (
              [...committed.entries()].map(([pocket, cents]) => (
                <div key={pocket} className="flex items-center justify-between gap-3 rounded-2xl bg-surface-container px-4 py-2.5 text-sm">
                  <span className="flex items-center gap-2">
                    <span className="size-2 rounded-full bg-pending" aria-hidden="true" />
                    {pocket}
                  </span>
                  <Money cents={cents} currency={currency} className="text-xs" />
                </div>
              ))
            )}
            <p className="pt-1 text-[11px] text-muted-foreground">
              These bills are not counted in the cap above until they settle into the ledger.
            </p>
          </SectionCard>

          <SectionCard
            title="Stats at a glance"
            description="Tap to inspect period stats"
            contentClassName="grid grid-cols-2 gap-2"
          >
            <button
              type="button"
              onClick={() => openInspector({ kind: 'stats' })}
              className="rounded-2xl bg-surface-container px-4 py-3 text-left transition-colors hover:bg-surface-high"
            >
              <p className="text-[10px] tracking-wide text-muted-foreground uppercase">Spend days</p>
              <p className="mt-1 font-display text-xl font-semibold tabular">
                {Math.max(1, Math.round(snapshot.spentCents / Math.max(1, snapshot.averagePerDayCents)))}
              </p>
            </button>
            <button
              type="button"
              onClick={() => openInspector({ kind: 'stats' })}
              className="rounded-2xl bg-surface-container px-4 py-3 text-left transition-colors hover:bg-surface-high"
            >
              <p className="text-[10px] tracking-wide text-muted-foreground uppercase">Cap headroom</p>
              <p className="mt-1 font-display text-xl font-semibold tabular">
                <Money cents={remaining} currency={currency} compact />
              </p>
            </button>
          </SectionCard>
        </div>
      </div>
    </div>
  )
}

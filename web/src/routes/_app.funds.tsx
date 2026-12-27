import * as React from 'react'
import { Link, createFileRoute } from '@tanstack/react-router'
import { ArrowUpRight, Landmark, PiggyBank, Plus, Search } from 'lucide-react'
import { useSaku } from '@/components/providers/saku-data-provider'
import { usePreferences } from '@/components/theme-provider'
import { Delta, Money } from '@/components/saku/money'
import { PageHeader } from '@/components/saku/page-header'
import { SectionCard } from '@/components/saku/section-card'
import { StatCard } from '@/components/saku/stat-card'
import { StatusPill } from '@/components/saku/status-pill'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Progress } from '@/components/ui/progress'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { ToggleGroup, ToggleGroupItem } from '@/components/ui/toggle-group'
import { sampleMonth } from '@/domain/date'
import {
  assetKindLabel,
  goalDueLabel,
  goalFundedCents,
  goalPaceLabel,
  goalPlanLabel,
  goalProgress,
  portfolioCount,
  portfolioGroups,
  portfolioNetWorthCents,
  portfolioTotal,
  type Liquidity,
} from '@/domain/portfolio'

export const Route = createFileRoute('/_app/funds')({ component: FundsPage })

type Lane = 'all' | Liquidity

function FundsPage() {
  const { portfolio, openInspector } = useSaku()
  const { preferences } = usePreferences()
  const currency = preferences.currency
  const [lane, setLane] = React.useState<Lane>('all')
  const [query, setQuery] = React.useState('')

  const netWorth = portfolioNetWorthCents(portfolio)
  const liquid = portfolioTotal(portfolio, 'liquid')
  const illiquid = portfolioTotal(portfolio, 'illiquid')
  const totalTargets = portfolio.goals.reduce((sum, goal) => sum + goal.targetCents, 0)
  const totalFunded = portfolio.goals.reduce((sum, goal) => sum + goalFundedCents(goal), 0)

  const groups = (['liquid', 'illiquid'] as const)
    .filter((value) => lane === 'all' || lane === value)
    .flatMap((value) => portfolioGroups(portfolio, value).map((group) => ({ ...group, liquidity: value })))
    .map((group) => ({
      ...group,
      assets: group.assets.filter((asset) => {
        const needle = query.trim().toLowerCase()
        if (!needle) return true
        return [asset.name, asset.institution, asset.mask, assetKindLabel(asset.kind)]
          .join(' ')
          .toLowerCase()
          .includes(needle)
      }),
    }))
    .filter((group) => group.assets.length > 0)

  const goalRows = [...portfolio.goals].sort(
    (a, b) => goalProgress(b) - goalProgress(a) || a.title.localeCompare(b.title),
  )

  return (
    <div className="mx-auto max-w-[1440px] space-y-gutter">
      <PageHeader
        eyebrow="Portfolio"
        title="Funds"
        description="Accounts, investments, vehicles and the goals they fund."
        actions={
          <>
            <Button asChild variant="secondary" className="rounded-full">
              <Link to="/add/holding">
                <Landmark className="size-4" aria-hidden="true" /> Add holding
              </Link>
            </Button>
            <Button asChild className="rounded-full">
              <Link to="/add/goal">
                <Plus className="size-4" aria-hidden="true" /> Add goal
              </Link>
            </Button>
          </>
        }
      />

      <div className="grid gap-gutter md:grid-cols-2 xl:grid-cols-4">
        <StatCard
          label="Net worth"
          value={<Money cents={netWorth} currency={currency} />}
          hint="Liquid plus illiquid, net of card debt"
          delta={<Delta label="+1.0%" positive />}
          icon={PiggyBank}
          tone="accent"
        />
        <StatCard
          label="Liquid"
          value={<Money cents={liquid} currency={currency} />}
          hint={`${portfolioCount(portfolio, 'liquid')} accounts, cards and wallets`}
          icon={Landmark}
          tone="positive"
        />
        <StatCard
          label="Illiquid"
          value={<Money cents={illiquid} currency={currency} />}
          hint={`${portfolioCount(portfolio, 'illiquid')} investments and assets`}
          icon={Landmark}
          tone="neutral"
        />
        <StatCard
          label="Goal funding"
          value={<Money cents={totalFunded} currency={currency} compact />}
          hint={`of ${(totalTargets / 100).toLocaleString('en-US', { style: 'currency', currency: 'USD', maximumFractionDigits: 0 })} in targets`}
          delta={<StatusPill label={`${goalRows.length} goals`} tone="accent" />}
          tone="neutral"
        />
      </div>

      <Tabs defaultValue="holdings" className="space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <TabsList className="rounded-full bg-surface-container p-1">
            <TabsTrigger value="holdings" className="rounded-full px-4">
              Holdings <span className="ml-1.5 font-mono text-[11px] text-muted-foreground">{portfolio.assets.length}</span>
            </TabsTrigger>
            <TabsTrigger value="goals" className="rounded-full px-4">
              Goals <span className="ml-1.5 font-mono text-[11px] text-muted-foreground">{portfolio.goals.length}</span>
            </TabsTrigger>
          </TabsList>
        </div>

        <TabsContent value="holdings" className="space-y-5">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <ToggleGroup
              type="single"
              value={lane}
              onValueChange={(value) => value && setLane(value as Lane)}
              aria-label="Filter holdings by liquidity"
              className="rounded-full bg-surface-container p-1"
            >
              <ToggleGroupItem value="all" className="h-8 rounded-full px-4 text-xs">
                All <span className="ml-1.5 font-mono text-[10px] text-muted-foreground">{portfolio.assets.length}</span>
              </ToggleGroupItem>
              <ToggleGroupItem value="liquid" className="h-8 rounded-full px-4 text-xs">
                Liquid <span className="ml-1.5 font-mono text-[10px] text-muted-foreground">{portfolioCount(portfolio, 'liquid')}</span>
              </ToggleGroupItem>
              <ToggleGroupItem value="illiquid" className="h-8 rounded-full px-4 text-xs">
                Illiquid <span className="ml-1.5 font-mono text-[10px] text-muted-foreground">{portfolioCount(portfolio, 'illiquid')}</span>
              </ToggleGroupItem>
            </ToggleGroup>
            <div className="relative w-72">
              <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <Input
                data-page-search
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Search holdings…"
                aria-label="Search holdings"
                className="h-9 rounded-full bg-surface-low pl-9"
              />
            </div>
          </div>

          {groups.length === 0 ? (
            <div className="rounded-3xl bg-surface-low px-6 py-12 text-center text-sm text-muted-foreground">
              No holdings match “{query}”.
            </div>
          ) : (
            groups.map((group) => (
              <SectionCard
                key={`${group.liquidity}-${group.kind}`}
                title={assetKindLabel(group.kind)}
                description={group.liquidity === 'liquid' ? 'Liquid · available for spending or owed' : 'Illiquid · held long term'}
                action={
                  <div className="text-right">
                    <p className="font-mono text-sm font-medium tabular">
                      <Money cents={group.subtotalCents} currency={currency} />
                    </p>
                    <p className="text-[11px] text-muted-foreground">
                      {Math.round((Math.abs(group.subtotalCents) / Math.max(1, Math.abs(netWorth))) * 100)}% of net worth
                    </p>
                  </div>
                }
                contentClassName="px-2 pb-1"
              >
                <Table>
                  <TableHeader>
                    <TableRow className="border-border/60 hover:bg-transparent">
                      <TableHead className="pl-3 text-xs font-medium text-muted-foreground">Holding</TableHead>
                      <TableHead className="text-xs font-medium text-muted-foreground">Institution</TableHead>
                      <TableHead className="text-xs font-medium text-muted-foreground">Account</TableHead>
                      <TableHead className="text-right text-xs font-medium text-muted-foreground">Change</TableHead>
                      <TableHead className="pr-3 text-right text-xs font-medium text-muted-foreground">Amount</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {group.assets.map((asset) => (
                      <TableRow
                        key={asset.id}
                        tabIndex={0}
                        role="button"
                        onClick={() => openInspector({ kind: 'source', id: asset.id })}
                        onKeyDown={(event) => {
                          if (event.key === 'Enter' || event.key === ' ') {
                            event.preventDefault()
                            openInspector({ kind: 'source', id: asset.id })
                          }
                        }}
                        className="cursor-pointer border-border/40"
                      >
                        <TableCell className="pl-3 font-medium">
                          <span className="flex items-center gap-2">
                            {asset.name}
                            <ArrowUpRight className="size-3.5 text-muted-foreground opacity-0 transition-opacity group-hover:opacity-100" aria-hidden="true" />
                          </span>
                        </TableCell>
                        <TableCell className="text-muted-foreground">{asset.institution || '—'}</TableCell>
                        <TableCell className="font-mono text-xs text-muted-foreground">{asset.mask || 'Not linked'}</TableCell>
                        <TableCell className="text-right">
                          <span className="inline-flex justify-end">
                            <Delta label={asset.deltaLabel} positive={asset.deltaPositive} />
                          </span>
                        </TableCell>
                        <TableCell className="pr-3 text-right font-mono tabular">
                          <span className={asset.amountCents < 0 ? 'text-negative' : ''}>
                            <Money cents={asset.amountCents} currency={currency} />
                          </span>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </SectionCard>
            ))
          )}
        </TabsContent>

        <TabsContent value="goals" className="space-y-5">
          <div className="grid gap-gutter md:grid-cols-2 xl:grid-cols-3">
            {goalRows.map((goal) => {
              const percent = Math.round(goalProgress(goal) * 100)
              const pace = goalPaceLabel(goal, sampleMonth)
              const good = pace === 'on pace' || pace === 'funded'
              return (
                <button
                  key={goal.id}
                  type="button"
                  onClick={() => openInspector({ kind: 'goal', id: goal.id })}
                  className="flex flex-col gap-4 rounded-3xl bg-surface-low p-5 text-left transition-colors hover:bg-surface-container focus-visible:ring-2 focus-visible:ring-ring"
                >
                  <div className="flex items-start justify-between gap-3">
                    <div className="min-w-0">
                      <h3 className="truncate font-display text-base font-semibold tracking-tight">{goal.title}</h3>
                      <p className="mt-0.5 text-xs text-muted-foreground">
                        {goalDueLabel(goal)} · {goalPlanLabel(goal) || 'No monthly plan'}
                      </p>
                    </div>
                    <StatusPill label={pace} tone={good ? 'positive' : pace === 'no plan' ? 'pending' : 'accent'} />
                  </div>
                  <div className="space-y-2">
                    <div className="flex items-end justify-between gap-2">
                      <Money cents={goalFundedCents(goal)} currency={currency} className="font-display text-2xl font-semibold" />
                      <span className="text-xs text-muted-foreground">
                        of <Money cents={goal.targetCents} currency={currency} compact />
                      </span>
                    </div>
                    <Progress value={percent} className="h-2 rounded-full" aria-label={`${goal.title} progress`} />
                    <div className="flex items-center justify-between text-[11px] text-muted-foreground">
                      <span>{percent}% funded</span>
                      <span>
                        {goal.funding.length} funding source{goal.funding.length === 1 ? '' : 's'}
                      </span>
                    </div>
                  </div>
                </button>
              )
            })}
            <Link
              to="/add/goal"
              className="flex min-h-44 flex-col items-center justify-center gap-2 rounded-3xl border border-dashed border-border bg-transparent p-5 text-sm text-muted-foreground transition-colors hover:border-primary/50 hover:text-foreground"
            >
              <Plus className="size-5" aria-hidden="true" />
              Add a goal
            </Link>
          </div>
        </TabsContent>
      </Tabs>
    </div>
  )
}

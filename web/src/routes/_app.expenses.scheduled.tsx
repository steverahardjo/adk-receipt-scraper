import * as React from 'react'
import { Link, createFileRoute } from '@tanstack/react-router'
import { CalendarClock, CircleDollarSign, CreditCard, Plus, Search } from 'lucide-react'
import { useSaku } from '@/components/providers/saku-data-provider'
import { usePreferences } from '@/components/theme-provider'
import { Money } from '@/components/saku/money'
import { PageHeader } from '@/components/saku/page-header'
import { SectionCard } from '@/components/saku/section-card'
import { StatCard } from '@/components/saku/stat-card'
import { StatusPill } from '@/components/saku/status-pill'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs'
import {
  commitmentDueLabel,
  commitmentKindLabel,
  commitmentState,
  repeatLabel,
  type CommitmentStateLabel,
} from '@/domain/commitment'
import { sampleMonth, sampleToday } from '@/domain/date'
import { relativeLabel } from '@/domain/relative'

export const Route = createFileRoute('/_app/expenses/scheduled')({ component: ScheduledPage })

type Filter = 'all' | 'open' | 'overdue' | 'paid'

const STATE_TONE: Record<CommitmentStateLabel, 'pending' | 'negative' | 'positive' | 'neutral'> = {
  Due: 'pending',
  Overdue: 'negative',
  Paid: 'positive',
  Cancelled: 'neutral',
}

function ScheduledPage() {
  const { commitments, openInspector } = useSaku()
  const { preferences } = usePreferences()
  const currency = preferences.currency
  const [filter, setFilter] = React.useState<Filter>('all')
  const [query, setQuery] = React.useState('')

  const all = commitments.commitments
  const filtered = React.useMemo(() => {
    const needle = query.trim().toLowerCase()
    const list = all.filter((item) => {
      const state = commitmentState(item, sampleToday)
      if (filter === 'overdue' && state !== 'Overdue') return false
      if (filter === 'open' && (state === 'Paid' || state === 'Cancelled')) return false
      if (filter === 'paid' && state !== 'Paid') return false
      if (needle && !`${item.title} ${item.pocket} ${commitmentKindLabel[item.kind]}`.toLowerCase().includes(needle)) {
        return false
      }
      return true
    })
    return [...list].sort((a, b) => a.dueDay.compareTo(b.dueDay) || a.id.localeCompare(b.id))
  }, [all, filter, query])

  const upcoming = commitments.upcoming(sampleToday, 30)
  const overdue = commitments.overdue(sampleToday)
  const monthOwed = commitments.owedIn(sampleMonth)
  const monthTotal = monthOwed.reduce((sum, item) => sum + (item.amountCents ?? 0), 0)
  const pocketTotals = [...commitments.committedByPocket(sampleMonth).entries()].sort((a, b) => b[1] - a[1])
  const maxPocket = Math.max(1, ...pocketTotals.map(([, cents]) => cents))

  const filters: { id: Filter; label: string; count: number }[] = [
    { id: 'all', label: 'All', count: all.length },
    { id: 'open', label: 'Open', count: all.filter((item) => commitmentState(item, sampleToday) === 'Due' || commitmentState(item, sampleToday) === 'Overdue').length },
    { id: 'overdue', label: 'Overdue', count: overdue.length },
    { id: 'paid', label: 'Paid', count: all.filter((item) => commitmentState(item, sampleToday) === 'Paid').length },
  ]

  return (
    <div className="mx-auto max-w-[1440px] space-y-gutter">
      <PageHeader
        eyebrow="Expenses · Scheduled"
        title="Bills, subscriptions and bookings"
        description="Everything that will leave your pockets on a known date. Open any row to settle, cancel or reschedule it."
        actions={
          <>
            <Button asChild variant="secondary" className="rounded-full">
              <Link to="/add/booking">
                <CreditCard className="size-4" aria-hidden="true" /> Add booking
              </Link>
            </Button>
            <Button asChild className="rounded-full">
              <Link to="/add/bill">
                <Plus className="size-4" aria-hidden="true" /> Add bill
              </Link>
            </Button>
          </>
        }
      />

      <div className="grid gap-gutter md:grid-cols-2 xl:grid-cols-4">
        <StatCard
          label="Due in 30 days"
          value={<Money cents={commitments.dueCents(sampleToday, 30)} currency={currency} />}
          hint={`${upcoming.length} open items`}
          delta={<StatusPill label="Next 30 days" tone="pending" />}
          icon={CalendarClock}
          tone="pending"
        />
        <StatCard
          label="Overdue"
          value={<Money cents={overdue.reduce((sum, item) => sum + (item.amountCents ?? 0), 0)} currency={currency} />}
          hint={`${overdue.length} items past their due date`}
          delta={<StatusPill label={overdue.length > 0 ? 'Needs attention' : 'All clear'} tone={overdue.length > 0 ? 'negative' : 'positive'} />}
          icon={CircleDollarSign}
          tone={overdue.length > 0 ? 'negative' : 'positive'}
        />
        <StatCard
          label="Committed in December"
          value={<Money cents={monthTotal} currency={currency} />}
          hint={`${monthOwed.length} open items this month`}
          icon={CalendarClock}
          tone="accent"
        />
        <StatCard
          label="Largest pocket"
          value={pocketTotals[0]?.[0] ?? '—'}
          hint={
            pocketTotals[0]
              ? `${(pocketTotals[0][1] / 100).toLocaleString('en-US', { style: 'currency', currency: 'USD' })} committed`
              : 'Nothing committed yet'
          }
          icon={CircleDollarSign}
          tone="neutral"
        />
      </div>

      <div className="grid gap-gutter xl:grid-cols-[minmax(0,1fr)_320px]">
        <SectionCard
          title="Schedule"
          description="Sorted by due date, soonest first"
          action={
            <div className="relative w-64">
              <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <Input
                data-page-search
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Search commitments…"
                aria-label="Search commitments"
                className="h-8 rounded-full bg-surface-container pl-9 text-xs"
              />
            </div>
          }
          contentClassName="space-y-4"
        >
          <Tabs value={filter} onValueChange={(value) => setFilter(value as Filter)}>
            <TabsList className="h-9 rounded-full bg-surface-container p-1">
              {filters.map((item) => (
                <TabsTrigger key={item.id} value={item.id} className="rounded-full px-3 text-xs">
                  {item.label}
                  <span className="ml-1.5 font-mono text-[10px] text-muted-foreground">{item.count}</span>
                </TabsTrigger>
              ))}
            </TabsList>
          </Tabs>

          <div className="overflow-hidden rounded-2xl border border-border/50">
            <Table>
              <TableHeader>
                <TableRow className="border-border/60 bg-surface-container/60 hover:bg-transparent">
                  <TableHead className="pl-4 text-xs font-medium text-muted-foreground">Commitment</TableHead>
                  <TableHead className="text-xs font-medium text-muted-foreground">Type</TableHead>
                  <TableHead className="text-xs font-medium text-muted-foreground">Due</TableHead>
                  <TableHead className="text-xs font-medium text-muted-foreground">Pocket</TableHead>
                  <TableHead className="text-xs font-medium text-muted-foreground">Repeats</TableHead>
                  <TableHead className="text-right text-xs font-medium text-muted-foreground">Amount</TableHead>
                  <TableHead className="pr-4 text-right text-xs font-medium text-muted-foreground">State</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {filtered.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={7} className="py-12 text-center text-sm text-muted-foreground">
                      No commitments match this view.
                    </TableCell>
                  </TableRow>
                ) : (
                  filtered.map((item) => {
                    const state = commitmentState(item, sampleToday)
                    const days = sampleToday.daysUntil(item.dueDay)
                    return (
                      <TableRow
                        key={item.id}
                        tabIndex={0}
                        role="button"
                        onClick={() => openInspector({ kind: 'commitment', id: item.id })}
                        onKeyDown={(event) => {
                          if (event.key === 'Enter' || event.key === ' ') {
                            event.preventDefault()
                            openInspector({ kind: 'commitment', id: item.id })
                          }
                        }}
                        className="cursor-pointer border-border/40"
                      >
                        <TableCell className="pl-4 font-medium">{item.title}</TableCell>
                        <TableCell className="text-xs text-muted-foreground">{commitmentKindLabel[item.kind]}</TableCell>
                        <TableCell>
                          <div className="flex flex-col">
                            <span className="text-xs">{item.dueDay.longLabel}</span>
                            <span className="text-[11px] text-muted-foreground">
                              {state === 'Paid' || state === 'Cancelled' ? '—' : relativeLabel(days, true)}
                            </span>
                          </div>
                        </TableCell>
                        <TableCell className="text-xs text-muted-foreground">{item.pocket}</TableCell>
                        <TableCell className="text-xs text-muted-foreground">{repeatLabel[item.repeat]}</TableCell>
                        <TableCell className="text-right font-mono text-xs tabular">
                          {item.amountCents === null ? (
                            <span className="text-[11px] text-muted-foreground">TBD</span>
                          ) : (
                            <Money cents={item.amountCents} currency={currency} />
                          )}
                        </TableCell>
                        <TableCell className="pr-4 text-right">
                          <StatusPill label={state} tone={STATE_TONE[state]} />
                        </TableCell>
                      </TableRow>
                    )
                  })
                )}
              </TableBody>
            </Table>
          </div>
          <p className="text-[11px] text-muted-foreground">
            Click a row or press Enter to open the commitment inspector.
          </p>
        </SectionCard>

        <aside className="space-y-gutter">
          <SectionCard title="Open by pocket" description="December 2026 commitments">
            {pocketTotals.length === 0 ? (
              <p className="py-4 text-sm text-muted-foreground">Nothing committed this month.</p>
            ) : (
              <ul className="space-y-3">
                {pocketTotals.map(([pocket, cents]) => (
                  <li key={pocket} className="space-y-1.5">
                    <div className="flex items-center justify-between text-xs">
                      <span className="font-medium">{pocket}</span>
                      <span className="font-mono tabular">
                        <Money cents={cents} currency={currency} />
                      </span>
                    </div>
                    <div className="h-1.5 overflow-hidden rounded-full bg-surface-container">
                      <div
                        className="h-full rounded-full bg-saku-accent"
                        style={{ width: `${Math.max(4, Math.round((cents / maxPocket) * 100))}%` }}
                      />
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </SectionCard>

          <SectionCard title="Next up" description="The five closest open items" contentClassName="space-y-2">
            {upcoming.slice(0, 5).map((item) => (
              <button
                key={item.id}
                type="button"
                onClick={() => openInspector({ kind: 'commitment', id: item.id })}
                className="flex w-full items-center justify-between gap-3 rounded-2xl bg-surface-container px-3 py-2.5 text-left transition-colors hover:bg-surface-high"
              >
                <span className="min-w-0">
                  <span className="block truncate text-xs font-medium">{item.title}</span>
                  <span className="block text-[11px] text-muted-foreground">{commitmentDueLabel(item, sampleToday)}</span>
                </span>
                <span className="shrink-0 font-mono text-xs tabular">
                  {item.amountCents === null ? 'TBD' : <Money cents={item.amountCents} currency={currency} />}
                </span>
              </button>
            ))}
          </SectionCard>
        </aside>
      </div>
    </div>
  )
}

import * as React from 'react'
import { Link, createFileRoute } from '@tanstack/react-router'
import {
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  Download,
  Plus,
  Search,
  X,
} from 'lucide-react'
import { useSaku } from '@/components/providers/saku-data-provider'
import { usePreferences } from '@/components/theme-provider'
import { CategoryDonut } from '@/components/saku/category-donut'
import { Money } from '@/components/saku/money'
import { PageHeader } from '@/components/saku/page-header'
import { SectionCard } from '@/components/saku/section-card'
import { SakuBarChart } from '@/components/saku/bar-chart'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Separator } from '@/components/ui/separator'
import { cn } from '@/lib/utils'
import {
  CalendarMonth,
  dayPeriod,
  monthPeriod,
  periodLabel,
  sampleMonth,
  sampleToday,
  weekdayLabel,
  type CalendarDay,
  type PeriodSelection,
} from '@/domain/date'
import { expenseStats } from '@/domain/transaction'

interface ExpensesSearch {
  pocket?: string
}

export const Route = createFileRoute('/_app/expenses/')({
  validateSearch: (search: Record<string, unknown>): ExpensesSearch =>
    typeof search.pocket === 'string' && search.pocket ? { pocket: search.pocket } : {},
  component: ExpensesPage,
})

const HEAT = [
  'bg-surface-container',
  'bg-saku-accent/10',
  'bg-saku-accent/20',
  'bg-saku-accent/30',
  'bg-saku-accent/45',
]

function heatClass(cents: number, max: number): string {
  if (cents <= 0) return HEAT[0]
  const bucket = Math.min(HEAT.length - 1, Math.ceil((cents / max) * (HEAT.length - 1)))
  return HEAT[bucket]
}

function ExpensesPage() {
  const { ledger, commitments, openInspector } = useSaku()
  const { preferences } = usePreferences()
  const search = Route.useSearch()
  const navigate = Route.useNavigate()
  const currency = preferences.currency

  const [month, setMonth] = React.useState<CalendarMonth>(sampleMonth)
  const [selectedDay, setSelectedDay] = React.useState<CalendarDay | null>(null)
  const [query, setQuery] = React.useState('')
  const [kind, setKind] = React.useState<'all' | 'expense' | 'income' | 'transfer'>('all')
  const [focusedIndex, setFocusedIndex] = React.useState(0)

  const pocketFilter = search.pocket
  const pockets = React.useMemo(
    () => [...new Set(ledger.transactions.map((row) => row.pocket))].sort(),
    [ledger],
  )

  React.useEffect(() => {
    const onPeriodStep = (event: Event) => {
      const step = (event as CustomEvent<number>).detail
      setSelectedDay(null)
      setMonth((current) => (step < 0 ? current.previous() : current.next()))
    }
    window.addEventListener('saku:period-step', onPeriodStep)
    return () => window.removeEventListener('saku:period-step', onPeriodStep)
  }, [])

  const selection: PeriodSelection = selectedDay
    ? dayPeriod(selectedDay)
    : monthPeriod(month)

  const monthSpendByDay = React.useMemo(() => ledger.spentByDay(monthPeriod(month)), [ledger, month])
  const maxDaySpend = Math.max(1, ...monthSpendByDay.values())
  const commitmentDays = React.useMemo(
    () => commitments.daysWithCommitments(month),
    [commitments, month],
  )

  const rows = React.useMemo(() => {
    const base = ledger.inPeriod(selection)
    const needle = query.trim().toLowerCase()
    return base.filter((row) => {
      if (pocketFilter && row.pocket !== pocketFilter) return false
      if (kind !== 'all' && row.kind !== kind) return false
      if (!needle) return true
      return `${row.merchant} ${row.pocket} ${row.note ?? ''}`.toLowerCase().includes(needle)
    })
  }, [ledger, selection, pocketFilter, kind, query])

  const grouped = React.useMemo(() => {
    const map = new Map<string, typeof rows>()
    for (const row of rows) {
      const list = map.get(row.date.key) ?? []
      list.push(row)
      map.set(row.date.key, list)
    }
    return [...map.entries()].map(([key, list]) => ({
      key,
      date: list[0].date,
      rows: list,
      netCents: list
        .filter((row) => row.kind !== 'transfer')
        .reduce((sum, row) => sum + row.amountCents, 0),
    }))
  }, [rows])

  React.useEffect(() => {
    setFocusedIndex(0)
  }, [selection, pocketFilter, kind, query])

  React.useEffect(() => {
    const onNav = (event: Event) => {
      const step = (event as CustomEvent<number>).detail
      setFocusedIndex((current) => {
        if (rows.length === 0) return 0
        return Math.min(rows.length - 1, Math.max(0, current + step))
      })
    }
    const onOpen = () => {
      const row = rows[focusedIndex] ?? rows[0]
      if (row) openInspector({ kind: 'transaction', id: row.id })
    }
    window.addEventListener('saku:row-nav', onNav)
    window.addEventListener('saku:row-open', onOpen)
    return () => {
      window.removeEventListener('saku:row-nav', onNav)
      window.removeEventListener('saku:row-open', onOpen)
    }
  }, [rows, focusedIndex, openInspector])

  const stats = expenseStats(ledger.period(selection))
  const selectedPocket = pocketFilter

  const days = month.days()
  const blanks = month.leadingBlanks

  const setMonthTo = (next: CalendarMonth) => {
    setSelectedDay(null)
    setMonth(next)
  }

  return (
    <div className="mx-auto max-w-[1440px] space-y-gutter">
      <PageHeader
        eyebrow="Ledger"
        title="Expenses"
        description="Review spending by day, month or pocket. Every row opens in the inspector."
        actions={
          <>
            <Button asChild variant="secondary" className="rounded-full">
              <Link to="/expenses/scheduled">
                <CalendarDays className="size-4" aria-hidden="true" /> Scheduled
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

      <div className="grid gap-gutter xl:grid-cols-[280px_minmax(0,1fr)_320px]">
        <aside className="space-y-gutter">
          <SectionCard
            title={month.label}
            description="Spend intensity and due dates"
            action={
              <div className="flex items-center gap-1">
                <Button
                  variant="ghost"
                  size="icon"
                  className="size-7 rounded-full"
                  aria-label="Previous month"
                  onClick={() => setMonthTo(month.previous())}
                >
                  <ChevronLeft className="size-4" aria-hidden="true" />
                </Button>
                <Button
                  variant="ghost"
                  size="icon"
                  className="size-7 rounded-full"
                  aria-label="Next month"
                  onClick={() => setMonthTo(month.next())}
                >
                  <ChevronRight className="size-4" aria-hidden="true" />
                </Button>
              </div>
            }
            contentClassName="px-4 pb-2"
          >
            <div className="grid grid-cols-7 gap-1 text-center text-[10px] text-muted-foreground">
              {Array.from({ length: 7 }, (_, index) => (
                <span key={index} className="py-1">
                  {weekdayLabel(index)}
                </span>
              ))}
            </div>
            <div className="mt-1 grid grid-cols-7 gap-1">
              {Array.from({ length: blanks }, (_, index) => (
                <span key={`blank-${index}`} />
              ))}
              {days.map((value) => {
                const spent = monthSpendByDay.get(value.key) ?? 0
                const selected = selectedDay?.equals(value) ?? false
                const isToday = value.equals(sampleToday)
                const hasCommitment = commitmentDays.has(value.key)
                return (
                  <button
                    key={value.key}
                    type="button"
                    aria-label={`${value.longLabel}${spent > 0 ? `, spent ${(spent / 100).toFixed(2)}` : ''}`}
                    aria-pressed={selected}
                    onClick={() => setSelectedDay(selected ? null : value)}
                    className={cn(
                      'relative flex aspect-square flex-col items-center justify-center rounded-lg text-xs transition-colors hover:ring-1 hover:ring-primary/50',
                      heatClass(spent, maxDaySpend),
                      selected && 'ring-2 ring-primary',
                      isToday && !selected && 'ring-1 ring-primary/60',
                    )}
                  >
                    {value.day}
                    {hasCommitment ? (
                      <span className="absolute bottom-1 size-1 rounded-full bg-pending" aria-hidden="true" />
                    ) : null}
                  </button>
                )
              })}
            </div>
            <Separator className="my-4" />
            <div className="space-y-2 text-xs text-muted-foreground">
              <div className="flex items-center justify-between">
                <span>{selection.kind === 'day' ? selection.day.longLabel : month.label}</span>
                {selectedDay ? (
                  <button
                    type="button"
                    onClick={() => setSelectedDay(null)}
                    className="inline-flex items-center gap-1 text-primary hover:underline"
                  >
                    Back to month <X className="size-3" aria-hidden="true" />
                  </button>
                ) : null}
              </div>
              <div className="flex items-center gap-2">
                <span className="flex items-center gap-1">
                  <span className="size-2 rounded-full bg-pending" aria-hidden="true" /> Commitment due
                </span>
              </div>
              <p className="text-[11px]">Press [ or ] to step between months.</p>
            </div>
          </SectionCard>

          <SectionCard title="Filters" description="Narrow the ledger" contentClassName="space-y-3">
            <div className="relative">
              <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <Input
                data-page-search
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Search merchant or note…"
                aria-label="Search transactions"
                className="h-9 rounded-full bg-surface-container pl-9"
              />
            </div>
            <Select value={kind} onValueChange={(value) => setKind(value as typeof kind)}>
              <SelectTrigger className="h-9 w-full rounded-full bg-surface-container" aria-label="Transaction kind">
                <SelectValue />
              </SelectTrigger>
              <SelectContent className="rounded-2xl">
                <SelectItem value="all">All kinds</SelectItem>
                <SelectItem value="expense">Expenses</SelectItem>
                <SelectItem value="income">Income</SelectItem>
                <SelectItem value="transfer">Transfers</SelectItem>
              </SelectContent>
            </Select>
            <div className="flex flex-wrap gap-1.5">
              {pockets.map((pocket) => {
                const active = selectedPocket === pocket
                return (
                  <button
                    key={pocket}
                    type="button"
                    onClick={() =>
                      navigate({
                        search: active ? {} : { pocket },
                        replace: true,
                      })
                    }
                    className={cn(
                      'rounded-full px-2.5 py-1 text-[11px] font-medium transition-colors',
                      active
                        ? 'bg-saku-accent text-saku-on-accent'
                        : 'bg-surface-container text-muted-foreground hover:text-foreground',
                    )}
                  >
                    {pocket}
                  </button>
                )
              })}
            </div>
            {selectedPocket || query || kind !== 'all' ? (
              <Button
                variant="ghost"
                size="sm"
                className="w-full rounded-full text-xs"
                onClick={() => {
                  setQuery('')
                  setKind('all')
                  navigate({ search: {}, replace: true })
                }}
              >
                Clear filters
              </Button>
            ) : null}
          </SectionCard>
        </aside>

        <section className="min-w-0 space-y-3">
          <div className="flex flex-wrap items-end justify-between gap-3">
            <div>
              <h2 className="font-display text-lg font-semibold tracking-tight">{periodLabel(selection)}</h2>
              <p className="text-xs text-muted-foreground">
                {rows.length} entries{selectedPocket ? ` in ${selectedPocket}` : ''} · net{' '}
                <Money
                  cents={rows.filter((row) => row.kind !== 'transfer').reduce((sum, row) => sum + row.amountCents, 0)}
                  currency={currency}
                  signed
                />
              </p>
            </div>
            <Button
              variant="ghost"
              size="sm"
              className="rounded-full text-xs"
              onClick={() => {
                const csv = [
                  'date,merchant,pocket,kind,amount',
                  ...rows.map((row) =>
                    [row.date.key, row.merchant, row.pocket, row.kind, (row.amountCents / 100).toFixed(2)]
                      .map((cell) => `"${String(cell).replaceAll('"', '""')}"`)
                      .join(','),
                  ),
                ].join('\n')
                const blob = new Blob([csv], { type: 'text/csv' })
                const url = URL.createObjectURL(blob)
                const anchor = document.createElement('a')
                anchor.href = url
                anchor.download = `saku-ledger-${selection.kind === 'month' ? month.key : selectedDay?.key ?? 'period'}.csv`
                anchor.click()
                URL.revokeObjectURL(url)
              }}
            >
              <Download className="size-3.5" aria-hidden="true" /> Export CSV
            </Button>
          </div>

          <div className="overflow-hidden rounded-3xl bg-surface-low">
            <div className="grid grid-cols-[minmax(0,1fr)_140px_110px_120px] gap-3 border-b border-border/60 px-5 py-2.5 text-[11px] font-medium tracking-wide text-muted-foreground uppercase">
              <span>Merchant</span>
              <span>Pocket</span>
              <span>Date</span>
              <span className="text-right">Amount</span>
            </div>
            {grouped.length === 0 ? (
              <div className="px-5 py-14 text-center text-sm text-muted-foreground">
                No transactions match these filters.
              </div>
            ) : (
              <div className="max-h-[calc(100vh-19rem)] overflow-y-auto scrollbar-thin">
                {grouped.map((group) => (
                  <div key={group.key}>
                    <div className="sticky top-0 z-10 flex items-center justify-between border-b border-border/40 bg-surface-container/95 px-5 py-1.5 text-[11px] font-medium text-muted-foreground backdrop-blur">
                      <span>{group.date.longLabel}</span>
                      <span className="font-mono tabular">
                        <Money cents={group.netCents} currency={currency} signed />
                      </span>
                    </div>
                    {group.rows.map((row) => {
                      const flatIndex = rows.findIndex((item) => item.id === row.id)
                      return (
                        <button
                          key={row.id}
                          type="button"
                          onClick={() => openInspector({ kind: 'transaction', id: row.id })}
                          onMouseEnter={() => setFocusedIndex(flatIndex)}
                          className={cn(
                            'grid w-full grid-cols-[minmax(0,1fr)_140px_110px_120px] items-center gap-3 border-b border-border/30 px-5 text-left text-sm transition-colors',
                            'h-row hover:bg-surface-container',
                            flatIndex === focusedIndex && 'bg-surface-container/70',
                          )}
                        >
                          <span className="flex min-w-0 items-center gap-2.5">
                            <span className="flex size-7 shrink-0 items-center justify-center rounded-lg bg-surface-high text-[11px] font-medium">
                              {row.merchant.slice(0, 1)}
                            </span>
                            <span className="min-w-0">
                              <span className="block truncate font-medium">{row.merchant}</span>
                              {row.note ? (
                                <span className="block truncate text-[11px] text-muted-foreground">{row.note}</span>
                              ) : null}
                            </span>
                          </span>
                          <span className="truncate text-xs text-muted-foreground">{row.pocket}</span>
                          <span className="font-mono text-[11px] text-muted-foreground">
                            {row.date.label} · {row.time}
                          </span>
                          <span className="text-right">
                            <Money
                              cents={row.amountCents}
                              currency={currency}
                              signed
                              className={cn('text-xs', row.kind === 'transfer' && 'text-muted-foreground')}
                            />
                          </span>
                        </button>
                      )
                    })}
                  </div>
                ))}
              </div>
            )}
          </div>
          <p className="text-[11px] text-muted-foreground">
            J / K or ↑ / ↓ moves row focus · Enter opens the inspector · Esc closes it.
          </p>
        </section>

        <aside className="space-y-gutter">
          <SectionCard title="Period stats" description={periodLabel(selection)} contentClassName="space-y-4">
            <div>
              <p className="text-[11px] tracking-wide text-muted-foreground uppercase">Spent</p>
              <p className="font-display text-2xl font-semibold tracking-tight tabular">
                <Money cents={stats.totalCents} currency={currency} />
              </p>
            </div>
            <dl className="grid grid-cols-2 gap-2 text-xs">
              <div className="rounded-2xl bg-surface-container px-3 py-2.5">
                <dt className="text-[10px] text-muted-foreground uppercase">Avg per spend day</dt>
                <dd className="mt-1 font-mono font-medium tabular">
                  <Money cents={stats.averagePerDayCents} currency={currency} compact />
                </dd>
              </div>
              <div className="rounded-2xl bg-surface-container px-3 py-2.5">
                <dt className="text-[10px] text-muted-foreground uppercase">Spend days</dt>
                <dd className="mt-1 font-mono font-medium tabular">{stats.dayCount}</dd>
              </div>
              <div className="col-span-2 rounded-2xl bg-surface-container px-3 py-2.5">
                <dt className="text-[10px] text-muted-foreground uppercase">Biggest day</dt>
                <dd className="mt-1 flex items-center justify-between gap-2">
                  <span>{stats.biggestDay?.day.longLabel ?? '—'}</span>
                  <span className="font-mono text-xs font-medium tabular">
                    <Money cents={stats.biggestDay?.spentCents ?? 0} currency={currency} compact />
                  </span>
                </dd>
              </div>
            </dl>
            {stats.byWeekday.length > 0 ? (
              <div>
                <p className="mb-2 text-[11px] font-medium text-muted-foreground">Spend by weekday</p>
                <SakuBarChart
                  label="Spend by weekday"
                  data={stats.byWeekday}
                  height={140}
                  unit="USD"
                  color="var(--chart-2)"
                />
              </div>
            ) : null}
          </SectionCard>

          <SectionCard title="Categories" description="Share of spend in this period">
            {stats.categories.length > 0 ? (
              <CategoryDonut
                segments={stats.categories.map((category) => ({
                  label: category.pocket,
                  percent: category.share * 100,
                  detail: (category.cents / 100).toLocaleString('en-US', { style: 'currency', currency: 'USD' }),
                }))}
                centerTitle={(stats.totalCents / 100).toLocaleString('en-US', {
                  style: 'currency',
                  currency: 'USD',
                  maximumFractionDigits: 0,
                })}
                centerSubtitle="spent"
                className="flex-col items-stretch"
              />
            ) : (
              <p className="py-6 text-center text-sm text-muted-foreground">No spending in this period.</p>
            )}
          </SectionCard>

          <SectionCard title="Top merchants" description="Ranked by spend" contentClassName="space-y-2">
            {stats.merchants.slice(0, 5).map((merchant) => (
              <button
                key={merchant.merchant}
                type="button"
                onClick={() => {
                  setQuery(merchant.merchant)
                }}
                className="flex w-full items-center justify-between gap-2 rounded-xl px-2 py-1.5 text-left text-sm transition-colors hover:bg-surface-container"
              >
                <span className="min-w-0">
                  <span className="block truncate font-medium">{merchant.merchant}</span>
                  <span className="text-[11px] text-muted-foreground">
                    {merchant.pocket} · {merchant.count} visit{merchant.count === 1 ? '' : 's'}
                  </span>
                </span>
                <span className="shrink-0 font-mono text-xs tabular">
                  <Money cents={merchant.cents} currency={currency} compact />
                </span>
              </button>
            ))}
          </SectionCard>
        </aside>
      </div>
    </div>
  )
}

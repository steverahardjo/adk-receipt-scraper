import { createFileRoute } from '@tanstack/react-router'
import { FileDown, Printer } from 'lucide-react'
import { toast } from 'sonner'
import { useSaku } from '@/components/providers/saku-data-provider'
import { usePreferences } from '@/components/theme-provider'
import { SakuBarChart } from '@/components/saku/bar-chart'
import { CategoryDonut } from '@/components/saku/category-donut'
import { Money } from '@/components/saku/money'
import { NetWorthChart } from '@/components/saku/net-worth-chart'
import { PageHeader } from '@/components/saku/page-header'
import { SectionCard } from '@/components/saku/section-card'
import { StatCard } from '@/components/saku/stat-card'
import { StatusPill } from '@/components/saku/status-pill'
import { Button } from '@/components/ui/button'
import { Progress } from '@/components/ui/progress'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { sampleBudget } from '@/domain/budget'
import { sampleMonth, sampleToday } from '@/domain/date'
import {
  netWorthChangeCents,
  netWorthChangePercent,
  netWorthCurrentCents,
  netWorthPercentLabel,
  netWorthSeries,
  sampleNetWorth,
} from '@/domain/networth'
import {
  goalDueLabel,
  goalFundedCents,
  goalPaceLabel,
  goalProgress,
  portfolioNetWorthCents,
  portfolioTotal,
} from '@/domain/portfolio'
import { formatMoney } from '@/domain/money'

export const Route = createFileRoute('/_app/reports')({ component: ReportsPage })

function ReportsPage() {
  const { portfolio, ledger, budgets } = useSaku()
  const { preferences } = usePreferences()
  const currency = preferences.currency
  const year = sampleNetWorth.year
  const change = netWorthChangeCents(sampleNetWorth, 'year')
  const changePercent = netWorthChangePercent(sampleNetWorth, 'year')
  const budget = budgets.december ?? sampleBudget('december')
  const yearSpend = ledger.period({ kind: 'month', month: sampleMonth }).outflowCents

  const exportSnapshot = () => {
    const rows = [
      ['section', 'label', 'value'],
      ['net worth', 'current', (netWorthCurrentCents(sampleNetWorth) / 100).toFixed(2)],
      ['net worth', 'liquid', (portfolioTotal(portfolio, 'liquid') / 100).toFixed(2)],
      ['net worth', 'illiquid', (portfolioTotal(portfolio, 'illiquid') / 100).toFixed(2)],
      ['budget', 'December spend', (budget.spentCents / 100).toFixed(2)],
      ['budget', 'December cap', (budget.capCents / 100).toFixed(2)],
      ['ledger', 'December outflow', (yearSpend / 100).toFixed(2)],
      ...portfolio.goals.map((goal) => [
        'goal',
        goal.title,
        `${((goalFundedCents(goal) / 100) || 0).toFixed(2)} of ${(goal.targetCents / 100).toFixed(2)}`,
      ]),
    ]
    const csv = rows.map((row) => row.map((cell) => `"${cell.replaceAll('"', '""')}"`).join(',')).join('\n')
    const blob = new Blob([csv], { type: 'text/csv' })
    const url = URL.createObjectURL(blob)
    const anchor = document.createElement('a')
    anchor.href = url
    anchor.download = `saku-report-${sampleToday.key}.csv`
    anchor.click()
    URL.revokeObjectURL(url)
    toast.success('Report exported', { description: 'Snapshot saved as CSV to your downloads.' })
  }

  return (
    <div className="mx-auto max-w-[1280px] space-y-gutter">
      <PageHeader
        eyebrow="Reports · preview"
        title="Reports"
        description="A printable snapshot of net worth, spending and goal progress. Built from the same rules as the rest of Saku."
        actions={
          <>
            <Button variant="secondary" className="rounded-full" onClick={exportSnapshot}>
              <FileDown className="size-4" aria-hidden="true" /> Export CSV
            </Button>
            <Button className="rounded-full" onClick={() => window.print()}>
              <Printer className="size-4" aria-hidden="true" /> Print
            </Button>
          </>
        }
      />

      <div className="grid gap-gutter md:grid-cols-2 xl:grid-cols-4">
        <StatCard
          label="Net worth today"
          value={<Money cents={netWorthCurrentCents(sampleNetWorth)} currency={currency} />}
          hint={`Liquid + illiquid: ${formatMoney(portfolioNetWorthCents(portfolio), currency)}`}
          delta={<StatusPill label={netWorthPercentLabel(sampleNetWorth, 'year')} tone={change >= 0 ? 'positive' : 'negative'} />}
          tone="accent"
        />
        <StatCard
          label="Year change"
          value={<Money cents={change} currency={currency} signed />}
          hint={`${changePercent.toFixed(1)}% since January`}
          delta={<StatusPill label={change >= 0 ? 'Growing' : 'Down'} tone={change >= 0 ? 'positive' : 'negative'} />}
          tone={change >= 0 ? 'positive' : 'negative'}
        />
        <StatCard
          label="December spend"
          value={<Money cents={yearSpend} currency={currency} />}
          hint={`Against a ${formatMoney(budget.capCents, currency)} cap`}
          delta={<StatusPill label={budget.deltaLabel} tone={budget.deltaPositive ? 'positive' : 'negative'} />}
          tone="pending"
        />
        <StatCard
          label="Goals on pace"
          value={`${portfolio.goals.filter((goal) => ['on pace', 'funded'].includes(goalPaceLabel(goal, sampleMonth))).length} of ${portfolio.goals.length}`}
          hint="Based on cadence, due date and contribution"
          tone="positive"
        />
      </div>

      <SectionCard
        title="Net worth · 2026"
        description="Monthly closes from January to December"
        action={<span className="font-mono text-xs text-muted-foreground">USD · whole cents</span>}
      >
        <NetWorthChart points={netWorthSeries(sampleNetWorth, 'year')} currency={currency} height={260} label="Net worth report" />
        <div className="mt-4 grid gap-3 border-t border-border/60 pt-4 sm:grid-cols-3">
          <div>
            <p className="text-[10px] tracking-wide text-muted-foreground uppercase">Start of year</p>
            <p className="mt-1 font-mono text-sm">
              <Money cents={year[0].cents} currency={currency} />
            </p>
          </div>
          <div>
            <p className="text-[10px] tracking-wide text-muted-foreground uppercase">Peak</p>
            <p className="mt-1 font-mono text-sm">
              <Money cents={Math.max(...year.map((point) => point.cents))} currency={currency} />
            </p>
          </div>
          <div>
            <p className="text-[10px] tracking-wide text-muted-foreground uppercase">Today</p>
            <p className="mt-1 font-mono text-sm">
              <Money cents={year.at(-1)?.cents ?? 0} currency={currency} />
            </p>
          </div>
        </div>
      </SectionCard>

      <div className="grid gap-gutter xl:grid-cols-2">
        <SectionCard title="Cashflow by month" description="Total monthly spending this half-year">
          <SakuBarChart
            label="Monthly spending"
            data={budget.trend}
            height={220}
            unit="USD"
            color="var(--chart-1)"
          />
        </SectionCard>
        <SectionCard title="Category split" description="December spending share">
          <CategoryDonut
            segments={budget.categories}
            centerTitle={formatMoney(budget.spentCents, undefined, true)}
            centerSubtitle="December"
            className="w-full"
          />
        </SectionCard>
      </div>

      <SectionCard title="Goal progress" description="Every goal with its funding plan and pace">
        <Table>
          <TableHeader>
            <TableRow className="hover:bg-transparent">
              <TableHead className="text-xs text-muted-foreground">Goal</TableHead>
              <TableHead className="text-xs text-muted-foreground">Due</TableHead>
              <TableHead className="text-xs text-muted-foreground">Pace</TableHead>
              <TableHead className="w-48 text-xs text-muted-foreground">Progress</TableHead>
              <TableHead className="text-right text-xs text-muted-foreground">Funded</TableHead>
              <TableHead className="text-right text-xs text-muted-foreground">Target</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {portfolio.goals.map((goal) => {
              const percent = Math.round(goalProgress(goal) * 100)
              const pace = goalPaceLabel(goal, sampleMonth)
              const good = pace === 'on pace' || pace === 'funded'
              return (
                <TableRow key={goal.id}>
                  <TableCell className="font-medium">{goal.title}</TableCell>
                  <TableCell className="text-xs text-muted-foreground">{goalDueLabel(goal)}</TableCell>
                  <TableCell>
                    <StatusPill label={pace} tone={good ? 'positive' : pace === 'no plan' ? 'pending' : 'accent'} />
                  </TableCell>
                  <TableCell>
                    <div className="flex items-center gap-2">
                      <Progress value={percent} className="h-1.5 flex-1 rounded-full" aria-label={`${goal.title} progress`} />
                      <span className="w-9 text-right font-mono text-[11px] tabular">{percent}%</span>
                    </div>
                  </TableCell>
                  <TableCell className="text-right font-mono text-xs tabular">
                    <Money cents={goalFundedCents(goal)} currency={currency} />
                  </TableCell>
                  <TableCell className="text-right font-mono text-xs tabular">
                    <Money cents={goal.targetCents} currency={currency} />
                  </TableCell>
                </TableRow>
              )
            })}
          </TableBody>
        </Table>
      </SectionCard>

      <p className="text-[11px] text-muted-foreground">
        Reports are generated locally. Printing uses your browser dialog; choose “Save as PDF” for a shareable copy.
      </p>
    </div>
  )
}

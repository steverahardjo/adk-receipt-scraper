import { Link } from '@tanstack/react-router'
import { CalendarDays, Pencil, Plus } from 'lucide-react'
import { toast } from 'sonner'
import { useSaku } from '@/components/providers/saku-data-provider'
import { Button } from '@/components/ui/button'
import { Progress } from '@/components/ui/progress'
import { sampleMonth } from '@/domain/date'
import { GOAL_CADENCES, GOAL_RELEASES, goalDueLabel, goalFundedCents, goalPaceLabel, goalPlanLabel, goalProgress, goalRemainingCents, goalRequiredPerTickCents } from '@/domain/portfolio'
import { Money } from './money'
import { StatusPill } from './status-pill'

export function GoalInspector({ id }: { id: string }) {
  const { portfolio } = useSaku()
  const goal = portfolio.goals.find((item) => item.id === id)

  if (!goal) {
    return <p className="px-5 py-6 text-sm text-muted-foreground">This goal is no longer in your plan.</p>
  }

  const percent = Math.round(goalProgress(goal) * 100)
  const pace = goalPaceLabel(goal, sampleMonth)
  const required = goalRequiredPerTickCents(goal, sampleMonth)
  const cadence = GOAL_CADENCES.find((item) => item.id === goal.cadence)
  const release = GOAL_RELEASES.find((item) => item.id === goal.release)

  return (
    <div className="space-y-6 px-5 py-5">
      <div className="space-y-2">
        <div className="flex flex-wrap items-center gap-2">
          <StatusPill label={pace} tone={pace === 'on pace' || pace === 'funded' ? 'positive' : pace === 'no plan' ? 'pending' : 'accent'} />
          <span className="inline-flex items-center gap-1 font-mono text-xs text-muted-foreground">
            <CalendarDays className="size-3.5" aria-hidden="true" /> {goalDueLabel(goal)}
          </span>
        </div>
        <h2 className="font-display text-xl font-semibold tracking-tight">{goal.title}</h2>
        <div className="flex items-end justify-between gap-3">
          <Money cents={goalFundedCents(goal)} className="font-display text-3xl font-semibold" />
          <span className="text-sm text-muted-foreground">of <Money cents={goal.targetCents} compact /></span>
        </div>
        <Progress value={percent} className="h-2.5 rounded-full" aria-label={`${goal.title} funding progress`} />
        <div className="flex justify-between text-xs text-muted-foreground">
          <span>{percent}% funded</span>
          <span>{goalRemainingCents(goal) > 0 ? `${(goalRemainingCents(goal) / 100).toLocaleString('en-US', { style: 'currency', currency: 'USD' })} to go` : 'Goal reached'}</span>
        </div>
      </div>

      <dl className="grid grid-cols-[120px_1fr] gap-x-3 gap-y-3 rounded-2xl bg-surface-container px-4 py-3.5 text-sm">
        <dt className="text-xs text-muted-foreground">Plan</dt>
        <dd>{goalPlanLabel(goal) || 'No monthly contribution'}</dd>
        <dt className="text-xs text-muted-foreground">Cadence</dt>
        <dd>{cadence?.label ?? goal.cadence}</dd>
        <dt className="text-xs text-muted-foreground">Needed per tick</dt>
        <dd className="font-mono text-xs">{required === null ? 'No deadline' : <Money cents={required} compact />}</dd>
        <dt className="text-xs text-muted-foreground">Release</dt>
        <dd>{release?.label ?? goal.release}</dd>
      </dl>

      <div className="space-y-2">
        <p className="text-xs font-medium text-muted-foreground">Funding sources</p>
        <div className="space-y-2">
          {goal.funding.map((funding, index) => (
            <div key={`${funding.label}-${index}`} className="flex items-center justify-between gap-3 rounded-2xl bg-surface-container px-4 py-3 text-sm">
              <span className="truncate">{funding.label}</span>
              <Money cents={funding.amountCents} compact className="text-xs" />
            </div>
          ))}
        </div>
      </div>

      <div className="flex flex-wrap gap-2">
        <Button
          size="sm"
          className="rounded-full"
          onClick={() => toast.success('Contribution recorded', { description: `Added this month's contribution to ${goal.title}.` })}
        >
          <Plus className="size-3.5" aria-hidden="true" /> Add contribution
        </Button>
        <Button asChild size="sm" variant="secondary" className="rounded-full">
          <Link to="/add/goal">
            <Pencil className="size-3.5" aria-hidden="true" /> Edit goal
          </Link>
        </Button>
      </div>
    </div>
  )
}

import * as React from 'react'
import { createFileRoute, useNavigate } from '@tanstack/react-router'
import { Check, PiggyBank, Target } from 'lucide-react'
import { toast } from 'sonner'
import { useSaku } from '@/components/providers/saku-data-provider'
import { usePreferences } from '@/components/theme-provider'
import { SectionCard } from '@/components/saku/section-card'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { CURRENCIES, parseMoneyToCents, sanitizeMoneyInput } from '@/domain/money'
import {
  GOAL_CADENCES,
  GOAL_RELEASES,
  goalPaceLabel,
  goalProjectedMonth,
  type GoalCadence,
  type GoalRelease,
} from '@/domain/portfolio'
import { sampleMonth } from '@/domain/date'
import { localId, parseMonthInput } from '@/lib/forms'

export const Route = createFileRoute('/_app/add/goal')({ component: AddGoalPage })

function AddGoalPage() {
  const navigate = useNavigate()
  const { addGoal } = useSaku()
  const { preferences } = usePreferences()
  const currency = CURRENCIES[preferences.currency]

  const [title, setTitle] = React.useState('')
  const [target, setTarget] = React.useState('')
  const [due, setDue] = React.useState('')
  const [cadence, setCadence] = React.useState<GoalCadence>('monthly')
  const [contribution, setContribution] = React.useState('')
  const [release, setRelease] = React.useState<GoalRelease>('pocket')
  const [sourceLabel, setSourceLabel] = React.useState('Monthly sweep')
  const [sourceAmount, setSourceAmount] = React.useState('')
  const [errors, setErrors] = React.useState<{ title?: string; target?: string; contribution?: string; source?: string }>({})

  const dueMonth = parseMonthInput(due)
  const previewTarget = parseMoneyToCents(target, currency) ?? 0
  const previewContribution = parseMoneyToCents(contribution, currency) ?? 0
  const previewGoal = {
    id: 'preview',
    title: title.trim() || 'New goal',
    targetCents: previewTarget,
    due: dueMonth,
    cadence,
    contributionCents: previewContribution,
    release,
    funding: [],
  }
  const projected = previewContribution > 0 ? goalProjectedMonth(previewGoal, sampleMonth) : null
  const pace = goalPaceLabel(previewGoal, sampleMonth)

  const save = () => {
    const nextErrors: typeof errors = {}
    if (!title.trim()) nextErrors.title = 'Name this goal.'
    const targetCents = parseMoneyToCents(target, currency)
    if (targetCents === null || targetCents <= 0) nextErrors.target = 'Enter a target greater than zero.'
    const contributionCents = contribution.trim() ? parseMoneyToCents(contribution, currency) : 0
    if (contributionCents === null || contributionCents < 0) {
      nextErrors.contribution = 'Enter a valid contribution or leave it blank.'
    }
    const fundingCents = sourceAmount.trim() ? parseMoneyToCents(sourceAmount, currency) : 0
    if (fundingCents === null || fundingCents < 0) nextErrors.source = 'Enter a valid starting amount.'
    setErrors(nextErrors)
    if (Object.keys(nextErrors).length > 0 || targetCents === null || contributionCents === null || fundingCents === null) {
      return
    }

    addGoal({
      id: localId('goal'),
      title: title.trim(),
      targetCents,
      due: dueMonth,
      cadence,
      contributionCents,
      release,
      funding:
        fundingCents > 0
          ? [{ assetId: null, label: sourceLabel.trim() || 'Monthly sweep', amountCents: fundingCents }]
          : [],
    })
    toast.success('Goal created', {
      description: `${title.trim()} targets ${(targetCents / 100).toLocaleString('en-US', { style: 'currency', currency: currency.code })}.`,
    })
    navigate({ to: '/funds' })
  }

  React.useEffect(() => {
    const onSave = () => save()
    window.addEventListener('saku:save-form', onSave)
    return () => window.removeEventListener('saku:save-form', onSave)
  })

  return (
    <div className="grid gap-gutter lg:grid-cols-[minmax(0,1fr)_320px]">
      <SectionCard
        title="Savings goal"
        description="A target, a date and a plan for how you will get there."
        action={
          <Button size="sm" className="rounded-full" onClick={save}>
            <Check className="size-3.5" aria-hidden="true" /> Save goal
          </Button>
        }
      >
        <form
          className="space-y-4"
          onSubmit={(event) => {
            event.preventDefault()
            save()
          }}
        >
          <div className="space-y-1.5">
            <Label htmlFor="goal-title">Goal name</Label>
            <Input
              id="goal-title"
              autoFocus
              value={title}
              onChange={(event) => setTitle(event.target.value)}
              placeholder="e.g. Japan trip"
              aria-invalid={Boolean(errors.title)}
              className="h-11 rounded-2xl"
            />
            {errors.title ? <p className="text-xs text-negative">{errors.title}</p> : null}
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-1.5">
              <Label htmlFor="goal-target">Target amount ({currency.code})</Label>
              <Input
                id="goal-target"
                inputMode="decimal"
                value={target}
                onChange={(event) => setTarget(sanitizeMoneyInput(event.target.value, currency))}
                placeholder="0.00"
                aria-invalid={Boolean(errors.target)}
                className="h-11 rounded-2xl font-mono text-lg"
              />
              {errors.target ? <p className="text-xs text-negative">{errors.target}</p> : null}
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="goal-due">Target month — optional</Label>
              <Input
                id="goal-due"
                type="month"
                value={due}
                onChange={(event) => setDue(event.target.value)}
                className="h-11 rounded-2xl font-mono text-xs"
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="goal-contribution">Contribution per tick</Label>
              <Input
                id="goal-contribution"
                inputMode="decimal"
                value={contribution}
                onChange={(event) => setContribution(sanitizeMoneyInput(event.target.value, currency))}
                placeholder="0.00"
                aria-invalid={Boolean(errors.contribution)}
                className="h-11 rounded-2xl font-mono"
              />
              {errors.contribution ? <p className="text-xs text-negative">{errors.contribution}</p> : null}
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="goal-cadence">Cadence</Label>
              <Select value={cadence} onValueChange={(value) => setCadence(value as GoalCadence)}>
                <SelectTrigger id="goal-cadence" className="h-11 w-full rounded-2xl">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {GOAL_CADENCES.map((item) => (
                    <SelectItem key={item.id} value={item.id}>
                      {item.label}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="goal-release">When funded</Label>
              <Select value={release} onValueChange={(value) => setRelease(value as GoalRelease)}>
                <SelectTrigger id="goal-release" className="h-11 w-full rounded-2xl">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {GOAL_RELEASES.map((item) => (
                    <SelectItem key={item.id} value={item.id}>
                      {item.label}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="goal-source-label">Funding source label</Label>
              <Input
                id="goal-source-label"
                value={sourceLabel}
                onChange={(event) => setSourceLabel(event.target.value)}
                placeholder="e.g. Mandiri Savings"
                className="h-11 rounded-2xl"
              />
            </div>
            <div className="space-y-1.5 sm:col-span-2">
              <Label htmlFor="goal-source-amount">Starting amount in this goal — optional</Label>
              <Input
                id="goal-source-amount"
                inputMode="decimal"
                value={sourceAmount}
                onChange={(event) => setSourceAmount(sanitizeMoneyInput(event.target.value, currency))}
                placeholder="0.00"
                aria-invalid={Boolean(errors.source)}
                className="h-11 rounded-2xl font-mono"
              />
              {errors.source ? <p className="text-xs text-negative">{errors.source}</p> : null}
            </div>
          </div>

          <div className="flex items-center justify-between gap-3 border-t border-border/60 pt-4">
            <p className="text-[11px] text-muted-foreground">Ctrl/Cmd + Enter saves.</p>
            <div className="flex gap-2">
              <Button type="button" variant="ghost" className="rounded-full" onClick={() => navigate({ to: '/funds' })}>
                Cancel
              </Button>
              <Button type="submit" className="rounded-full">
                Save goal
              </Button>
            </div>
          </div>
        </form>
      </SectionCard>

      <aside className="space-y-gutter">
        <SectionCard title="Plan preview" description="Updates as you type">
          <div className="space-y-3">
            <div className="rounded-2xl bg-surface-container px-4 py-3">
              <p className="text-[10px] tracking-wide text-muted-foreground uppercase">Target</p>
              <p className="mt-1 font-display text-xl font-semibold tabular">
                {previewTarget > 0
                  ? (previewTarget / 100).toLocaleString('en-US', { style: 'currency', currency: currency.code })
                  : '—'}
              </p>
            </div>
            <dl className="space-y-2 text-xs">
              <div className="flex items-center justify-between gap-2">
                <dt className="text-muted-foreground">Pace</dt>
                <dd className="font-medium">{previewTarget > 0 ? pace : 'Set a target'}</dd>
              </div>
              <div className="flex items-center justify-between gap-2">
                <dt className="text-muted-foreground">Projected arrival</dt>
                <dd className="font-mono">{projected ? projected.label : 'No contribution yet'}</dd>
              </div>
              <div className="flex items-center justify-between gap-2">
                <dt className="text-muted-foreground">Due</dt>
                <dd>{dueMonth ? dueMonth.label : 'No date'}</dd>
              </div>
            </dl>
          </div>
        </SectionCard>
        <SectionCard title="How funding works" contentClassName="space-y-3 text-xs text-muted-foreground">
          <p className="flex gap-2">
            <Target className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
            Saku compares your contribution cadence with the due month to say whether the goal is on pace.
          </p>
          <p className="flex gap-2">
            <PiggyBank className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
            Link a holding later from the goal inspector to earmark part of a balance.
          </p>
        </SectionCard>
      </aside>
    </div>
  )
}

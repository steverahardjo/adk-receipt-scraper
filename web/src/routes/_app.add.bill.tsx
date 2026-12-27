import * as React from 'react'
import { createFileRoute, useNavigate } from '@tanstack/react-router'
import { CalendarClock, Check, Repeat } from 'lucide-react'
import { toast } from 'sonner'
import { useSaku } from '@/components/providers/saku-data-provider'
import { usePreferences } from '@/components/theme-provider'
import { SectionCard } from '@/components/saku/section-card'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import { CURRENCIES, parseMoneyToCents, sanitizeMoneyInput } from '@/domain/money'
import { sampleToday } from '@/domain/date'
import { parseDayInput, localId } from '@/lib/forms'

export const Route = createFileRoute('/_app/add/bill')({ component: AddBillPage })

const POCKETS = ['Housing', 'Utilities', 'Subs', 'Health', 'Insurance', 'Transport', 'Other']

function AddBillPage() {
  const navigate = useNavigate()
  const { addCommitment } = useSaku()
  const { preferences } = usePreferences()
  const currency = CURRENCIES[preferences.currency]

  const [title, setTitle] = React.useState('')
  const [amount, setAmount] = React.useState('')
  const [kind, setKind] = React.useState<'bill' | 'subscription'>('bill')
  const [dueDate, setDueDate] = React.useState('2026-12-20')
  const [pocket, setPocket] = React.useState('Utilities')
  const [repeat, setRepeat] = React.useState<'once' | 'monthly' | 'yearly'>('monthly')
  const [note, setNote] = React.useState('')
  const [errors, setErrors] = React.useState<{ title?: string; amount?: string; dueDate?: string }>({})

  const save = () => {
    const nextErrors: typeof errors = {}
    if (!title.trim()) nextErrors.title = 'Give the bill a name.'
    const cents = parseMoneyToCents(amount, currency)
    if (cents === null || cents <= 0) nextErrors.amount = 'Enter an amount greater than zero.'
    const dueDay = parseDayInput(dueDate)
    if (!dueDay) nextErrors.dueDate = 'Pick a valid due date.'
    setErrors(nextErrors)
    if (Object.keys(nextErrors).length > 0 || cents === null || !dueDay) return

    addCommitment({
      id: localId('bill'),
      title: title.trim(),
      kind,
      dueDay,
      amountCents: cents,
      pocket,
      repeat,
      status: { kind: 'open' },
      note: note.trim() || undefined,
    })
    toast.success('Bill scheduled', {
      description: `${title.trim()} due ${dueDay.label} · repeats ${repeat}.`,
    })
    navigate({ to: '/expenses/scheduled' })
  }

  React.useEffect(() => {
    const onSave = () => save()
    window.addEventListener('saku:save-form', onSave)
    return () => window.removeEventListener('saku:save-form', onSave)
  })

  return (
    <div className="grid gap-gutter lg:grid-cols-[minmax(0,1fr)_300px]">
      <SectionCard
        title="Bill or subscription"
        description="Anything due on a known date, with or without a repeat."
        action={
          <Button size="sm" className="rounded-full" onClick={save}>
            <Check className="size-3.5" aria-hidden="true" /> Save bill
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
            <Label htmlFor="bill-title">Name</Label>
            <Input
              id="bill-title"
              autoFocus
              value={title}
              onChange={(event) => setTitle(event.target.value)}
              placeholder="e.g. Apartment rent"
              aria-invalid={Boolean(errors.title)}
              className="h-11 rounded-2xl"
            />
            {errors.title ? <p className="text-xs text-negative">{errors.title}</p> : null}
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-1.5">
              <Label htmlFor="bill-amount">Amount ({currency.code})</Label>
              <Input
                id="bill-amount"
                inputMode="decimal"
                value={amount}
                onChange={(event) => setAmount(sanitizeMoneyInput(event.target.value, currency))}
                placeholder="0.00"
                aria-invalid={Boolean(errors.amount)}
                className="h-11 rounded-2xl font-mono text-lg"
              />
              {errors.amount ? <p className="text-xs text-negative">{errors.amount}</p> : null}
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="bill-due">Next due date</Label>
              <Input
                id="bill-due"
                type="date"
                value={dueDate}
                onChange={(event) => setDueDate(event.target.value)}
                aria-invalid={Boolean(errors.dueDate)}
                className="h-11 rounded-2xl font-mono text-xs"
              />
              {errors.dueDate ? <p className="text-xs text-negative">{errors.dueDate}</p> : null}
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="bill-kind">Type</Label>
              <Select value={kind} onValueChange={(value) => setKind(value as typeof kind)}>
                <SelectTrigger id="bill-kind" className="h-11 w-full rounded-2xl">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="bill">Bill</SelectItem>
                  <SelectItem value="subscription">Subscription</SelectItem>
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="bill-repeat">Repeat</Label>
              <Select value={repeat} onValueChange={(value) => setRepeat(value as typeof repeat)}>
                <SelectTrigger id="bill-repeat" className="h-11 w-full rounded-2xl">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="once">One time</SelectItem>
                  <SelectItem value="monthly">Monthly</SelectItem>
                  <SelectItem value="yearly">Yearly</SelectItem>
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-1.5 sm:col-span-2">
              <Label htmlFor="bill-pocket">Pocket</Label>
              <Select value={pocket} onValueChange={setPocket}>
                <SelectTrigger id="bill-pocket" className="h-11 w-full rounded-2xl">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {POCKETS.map((item) => (
                    <SelectItem key={item} value={item}>
                      {item}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
          </div>

          <div className="space-y-1.5">
            <Label htmlFor="bill-note">Note</Label>
            <Textarea
              id="bill-note"
              value={note}
              onChange={(event) => setNote(event.target.value)}
              placeholder="Account number, billing date or anything useful when it comes due."
              rows={3}
              className="rounded-2xl"
            />
          </div>

          <div className="flex items-center justify-between gap-3 border-t border-border/60 pt-4">
            <p className="text-[11px] text-muted-foreground">Ctrl/Cmd + Enter saves.</p>
            <div className="flex gap-2">
              <Button type="button" variant="ghost" className="rounded-full" onClick={() => navigate({ to: '/expenses/scheduled' })}>
                Cancel
              </Button>
              <Button type="submit" className="rounded-full">
                Save bill
              </Button>
            </div>
          </div>
        </form>
      </SectionCard>

      <aside className="space-y-gutter">
        <SectionCard title="How bills behave" contentClassName="space-y-3 text-xs text-muted-foreground">
          <p className="flex gap-2">
            <CalendarClock className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
            Open bills count toward “due in 30 days” and show on the Expenses calendar.
          </p>
          <p className="flex gap-2">
            <Repeat className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
            Repeating items appear once per schedule; after settling, Saku suggests the next occurrence.
          </p>
          <p className="flex gap-2">
            <Check className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
            Settling a bill does not automatically create a ledger transaction in this preview — use Add expense for that.
          </p>
        </SectionCard>
        <div className="rounded-3xl bg-surface-container px-4 py-3 text-[11px] text-muted-foreground">
          Example: rent on the 15th, pocket <span className="font-medium text-foreground">Housing</span>, repeat Monthly.
          Today is {sampleToday.longLabel}.
        </div>
      </aside>
    </div>
  )
}

import * as React from 'react'
import { createFileRoute, useNavigate } from '@tanstack/react-router'
import { Check, CreditCard } from 'lucide-react'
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
import { localId, parseDayInput } from '@/lib/forms'

export const Route = createFileRoute('/_app/add/booking')({ component: AddBookingPage })

const POCKETS = ['Travel', 'Fun', 'Events', 'Health', 'Other']

function AddBookingPage() {
  const navigate = useNavigate()
  const { addCommitment } = useSaku()
  const { preferences } = usePreferences()
  const currency = CURRENCIES[preferences.currency]

  const [title, setTitle] = React.useState('')
  const [amount, setAmount] = React.useState('')
  const [dueDate, setDueDate] = React.useState('2027-01-05')
  const [pocket, setPocket] = React.useState('Travel')
  const [note, setNote] = React.useState('')
  const [errors, setErrors] = React.useState<{ title?: string; amount?: string; dueDate?: string }>({})

  const save = () => {
    const nextErrors: typeof errors = {}
    if (!title.trim()) nextErrors.title = 'Name the booking.'
    const trimmedAmount = amount.trim()
    let cents: number | null = null
    if (trimmedAmount) {
      cents = parseMoneyToCents(trimmedAmount, currency)
      if (cents === null || cents <= 0) nextErrors.amount = 'Enter a valid amount or leave it blank.'
    }
    const dueDay = parseDayInput(dueDate)
    if (!dueDay) nextErrors.dueDate = 'Pick the date payment or check-in is due.'
    setErrors(nextErrors)
    if (Object.keys(nextErrors).length > 0 || !dueDay) return

    addCommitment({
      id: localId('booking'),
      title: title.trim(),
      kind: 'booking',
      dueDay,
      amountCents: cents,
      pocket,
      repeat: 'once',
      status: { kind: 'open' },
      note: note.trim() || undefined,
    })
    toast.success('Booking added', {
      description: cents === null ? `${title.trim()} saved with amount TBD.` : `${title.trim()} due ${dueDay.label}.`,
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
        title="Booking or trip payment"
        description="Flights, stays and tickets that become due later. Leave amount blank to keep it TBD."
        action={
          <Button size="sm" className="rounded-full" onClick={save}>
            <Check className="size-3.5" aria-hidden="true" /> Save booking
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
            <Label htmlFor="booking-title">Booking name</Label>
            <Input
              id="booking-title"
              autoFocus
              value={title}
              onChange={(event) => setTitle(event.target.value)}
              placeholder="e.g. Flight to Tokyo"
              aria-invalid={Boolean(errors.title)}
              className="h-11 rounded-2xl"
            />
            {errors.title ? <p className="text-xs text-negative">{errors.title}</p> : null}
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-1.5">
              <Label htmlFor="booking-amount">Amount due ({currency.code}) — optional</Label>
              <Input
                id="booking-amount"
                inputMode="decimal"
                value={amount}
                onChange={(event) => setAmount(sanitizeMoneyInput(event.target.value, currency))}
                placeholder="Leave blank if TBD"
                aria-invalid={Boolean(errors.amount)}
                className="h-11 rounded-2xl font-mono text-lg"
              />
              {errors.amount ? <p className="text-xs text-negative">{errors.amount}</p> : null}
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="booking-due">Due date</Label>
              <Input
                id="booking-due"
                type="date"
                value={dueDate}
                onChange={(event) => setDueDate(event.target.value)}
                aria-invalid={Boolean(errors.dueDate)}
                className="h-11 rounded-2xl font-mono text-xs"
              />
              {errors.dueDate ? <p className="text-xs text-negative">{errors.dueDate}</p> : null}
            </div>
            <div className="space-y-1.5 sm:col-span-2">
              <Label htmlFor="booking-pocket">Pocket</Label>
              <Select value={pocket} onValueChange={setPocket}>
                <SelectTrigger id="booking-pocket" className="h-11 w-full rounded-2xl">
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
            <Label htmlFor="booking-note">Confirmation details</Label>
            <Textarea
              id="booking-note"
              value={note}
              onChange={(event) => setNote(event.target.value)}
              placeholder="Booking reference, cancellation window, hotel address…"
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
                Save booking
              </Button>
            </div>
          </div>
        </form>
      </SectionCard>

      <aside className="space-y-gutter">
        <SectionCard title="Good to know" contentClassName="space-y-3 text-xs text-muted-foreground">
          <p className="flex gap-2">
            <CreditCard className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
            Bookings are one-time commitments. They appear on Scheduled and on the Expenses calendar until settled or cancelled.
          </p>
          <p className="flex gap-2">
            <Check className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
            Amount TBD items are shown as “TBD” and are excluded from upcoming totals until you add a figure.
          </p>
          <p>
            Have a confirmation email? Forward it to Saku Inbox and approve it to create the same commitment automatically.
          </p>
        </SectionCard>
      </aside>
    </div>
  )
}

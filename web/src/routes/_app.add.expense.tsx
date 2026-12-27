import * as React from 'react'
import { createFileRoute, useNavigate } from '@tanstack/react-router'
import { Check, FileText, Paperclip, Sparkles, Upload, X } from 'lucide-react'
import { toast } from 'sonner'
import { useSaku } from '@/components/providers/saku-data-provider'
import { usePreferences } from '@/components/theme-provider'
import { SectionCard } from '@/components/saku/section-card'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import {
  CURRENCIES,
  parseMoneyToCents,
  sanitizeMoneyInput,
} from '@/domain/money'
import { currentTimeLabel, localId, parseDayInput, sampleTodayInput } from '@/lib/forms'
import { cn } from '@/lib/utils'

export const Route = createFileRoute('/_app/add/expense')({ component: AddExpensePage })

const POCKETS = ['Dining', 'Groceries', 'Transport', 'Subs', 'Housing', 'Utilities', 'Travel', 'Health', 'Fun', 'Other']

function AddExpensePage() {
  const navigate = useNavigate()
  const { addTransaction } = useSaku()
  const { preferences } = usePreferences()
  const currency = CURRENCIES[preferences.currency]

  const [amount, setAmount] = React.useState('')
  const [merchant, setMerchant] = React.useState('')
  const [pocket, setPocket] = React.useState('Dining')
  const [date, setDate] = React.useState(sampleTodayInput())
  const [time, setTime] = React.useState(currentTimeLabel())
  const [note, setNote] = React.useState('')
  const [proofs, setProofs] = React.useState<string[]>([])
  const [dragging, setDragging] = React.useState(false)
  const [errors, setErrors] = React.useState<{ amount?: string; merchant?: string; date?: string }>({})
  const [saved, setSaved] = React.useState(false)
  const fileRef = React.useRef<HTMLInputElement>(null)

  const save = React.useCallback(() => {
    const nextErrors: typeof errors = {}
    const cents = parseMoneyToCents(amount, currency)
    if (cents === null || cents <= 0) nextErrors.amount = 'Enter an amount greater than zero.'
    if (!merchant.trim()) nextErrors.merchant = 'Add a merchant or payee.'
    const parsedDate = /^\d{4}-\d{2}-\d{2}$/.test(date) ? date : ''
    if (!parsedDate) nextErrors.date = 'Pick a valid date.'
    setErrors(nextErrors)
    if (Object.keys(nextErrors).length > 0 || cents === null) return

    addTransaction({
      id: localId('tx'),
      date: parseDayInput(parsedDate) ?? parseDayInput(sampleTodayInput())!,
      time: time || currentTimeLabel(),
      merchant: merchant.trim(),
      pocket,
      kind: 'expense',
      amountCents: -cents,
      note: note.trim() || undefined,
      proofs: proofs.length > 0 ? proofs : undefined,
    })
    setSaved(true)
    toast.success('Expense added', {
      description: `${merchant.trim()} · ${(cents / 100).toLocaleString('en-US', { style: 'currency', currency: currency.code })} in ${pocket}.`,
    })
    navigate({ to: '/expenses' })
  }, [addTransaction, amount, currency, date, merchant, navigate, note, pocket, proofs, time])

  React.useEffect(() => {
    const onSave = () => save()
    window.addEventListener('saku:save-form', onSave)
    return () => window.removeEventListener('saku:save-form', onSave)
  }, [save])

  const addFiles = (files: FileList | File[]) => {
    const names = Array.from(files).map((file) => file.name)
    if (names.length === 0) return
    setProofs((current) => [...current, ...names])
    if (!merchant && names[0]) {
      const guess = names[0].replace(/\.[^.]+$/, '').replace(/[-_]+/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase())
      if (!/\d{4}/.test(guess)) setMerchant(guess)
    }
    toast.info('Proof attached', { description: 'Use the receipt preview to double-check the amount and date.' })
  }

  return (
    <div className="grid gap-gutter lg:grid-cols-[minmax(0,1fr)_340px]">
      <SectionCard
        title="Expense details"
        description="Amounts are saved as whole cents and shown in your display currency."
        action={
          <Button size="sm" className="rounded-full" onClick={save}>
            <Check className="size-3.5" aria-hidden="true" /> Save expense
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
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-1.5">
              <Label htmlFor="expense-amount">Amount ({currency.code})</Label>
              <Input
                id="expense-amount"
                inputMode="decimal"
                autoFocus
                value={amount}
                onChange={(event) => setAmount(sanitizeMoneyInput(event.target.value, currency))}
                placeholder="0.00"
                aria-invalid={Boolean(errors.amount)}
                className="h-11 rounded-2xl font-mono text-lg"
              />
              {errors.amount ? <p className="text-xs text-negative">{errors.amount}</p> : null}
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="expense-merchant">Merchant</Label>
              <Input
                id="expense-merchant"
                value={merchant}
                onChange={(event) => setMerchant(event.target.value)}
                placeholder="e.g. Blue Bottle Coffee"
                aria-invalid={Boolean(errors.merchant)}
                className="h-11 rounded-2xl"
              />
              {errors.merchant ? <p className="text-xs text-negative">{errors.merchant}</p> : null}
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="expense-pocket">Pocket</Label>
              <Select value={pocket} onValueChange={setPocket}>
                <SelectTrigger id="expense-pocket" className="h-11 w-full rounded-2xl">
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
            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <Label htmlFor="expense-date">Date</Label>
                <Input
                  id="expense-date"
                  type="date"
                  value={date}
                  onChange={(event) => setDate(event.target.value)}
                  aria-invalid={Boolean(errors.date)}
                  className="h-11 rounded-2xl font-mono text-xs"
                />
                {errors.date ? <p className="text-xs text-negative">{errors.date}</p> : null}
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="expense-time">Time</Label>
                <Input
                  id="expense-time"
                  type="time"
                  value={time}
                  onChange={(event) => setTime(event.target.value)}
                  className="h-11 rounded-2xl font-mono text-xs"
                />
              </div>
            </div>
          </div>

          <div className="space-y-1.5">
            <Label htmlFor="expense-note">Note</Label>
            <Textarea
              id="expense-note"
              value={note}
              onChange={(event) => setNote(event.target.value)}
              placeholder="Optional context for later — who you were with, what it was for…"
              rows={3}
              className="rounded-2xl"
            />
          </div>

          <div
            className={cn(
              'flex flex-col items-center justify-center gap-2 rounded-2xl border border-dashed px-4 py-6 text-center transition-colors',
              dragging ? 'border-primary bg-saku-accent/10' : 'border-border bg-surface-container/60',
            )}
            onDragOver={(event) => {
              event.preventDefault()
              setDragging(true)
            }}
            onDragLeave={() => setDragging(false)}
            onDrop={(event) => {
              event.preventDefault()
              setDragging(false)
              addFiles(event.dataTransfer.files)
            }}
          >
            <Paperclip className="size-5 text-primary" aria-hidden="true" />
            <p className="text-sm font-medium">Drop a receipt here, or</p>
            <Button type="button" variant="secondary" size="sm" className="rounded-full" onClick={() => fileRef.current?.click()}>
              <Upload className="size-3.5" aria-hidden="true" /> Choose file
            </Button>
            <input
              ref={fileRef}
              type="file"
              accept="image/*,application/pdf"
              multiple
              className="sr-only"
              aria-label="Attach receipt"
              onChange={(event) => {
                if (event.target.files) addFiles(event.target.files)
                event.target.value = ''
              }}
            />
            <p className="text-[11px] text-muted-foreground">PNG, JPG or PDF · stored with this record only</p>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3 border-t border-border/60 pt-4">
            <p className="text-[11px] text-muted-foreground">
              {saved ? 'Saved.' : 'Ctrl/Cmd + Enter saves from anywhere on this page.'}
            </p>
            <div className="flex gap-2">
              <Button type="button" variant="ghost" className="rounded-full" onClick={() => navigate({ to: '/expenses' })}>
                Cancel
              </Button>
              <Button type="submit" className="rounded-full">
                Save expense
              </Button>
            </div>
          </div>
        </form>
      </SectionCard>

      <div className="space-y-gutter">
        <SectionCard title="Proof & OCR" description="Attachments on this record">
          {proofs.length === 0 ? (
            <p className="py-3 text-xs text-muted-foreground">
              No proof attached yet. Receipts make returns and reimbursements easier later.
            </p>
          ) : (
            <ul className="space-y-2">
              {proofs.map((proof, index) => (
                <li key={`${proof}-${index}`} className="flex items-center gap-2 rounded-2xl bg-surface-container px-3 py-2.5 text-xs">
                  <FileText className="size-4 shrink-0 text-primary" aria-hidden="true" />
                  <span className="min-w-0 flex-1 truncate font-medium">{proof}</span>
                  <button
                    type="button"
                    onClick={() => setProofs((current) => current.filter((_, itemIndex) => itemIndex !== index))}
                    className="rounded-full p-1 text-muted-foreground hover:bg-surface-high hover:text-foreground"
                    aria-label={`Remove ${proof}`}
                  >
                    <X className="size-3.5" aria-hidden="true" />
                  </button>
                </li>
              ))}
            </ul>
          )}
        </SectionCard>

        <SectionCard title="Quick tips" description="Keep the ledger readable">
          <ul className="space-y-2.5 text-xs text-muted-foreground">
            <li className="flex gap-2">
              <Sparkles className="mt-0.5 size-3.5 shrink-0 text-primary" aria-hidden="true" />
              Pick the pocket you would check later, not the card you paid with.
            </li>
            <li className="flex gap-2">
              <Sparkles className="mt-0.5 size-3.5 shrink-0 text-primary" aria-hidden="true" />
              For a bill that repeats, add it under <span className="font-medium text-foreground">Add bill</span> so it shows up on Scheduled.
            </li>
            <li className="flex gap-2">
              <Sparkles className="mt-0.5 size-3.5 shrink-0 text-primary" aria-hidden="true" />
              This preview keeps new records in memory for the session only.
            </li>
          </ul>
        </SectionCard>
      </div>
    </div>
  )
}

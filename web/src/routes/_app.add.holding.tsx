import * as React from 'react'
import { createFileRoute, useNavigate } from '@tanstack/react-router'
import { Check, Landmark, Wallet } from 'lucide-react'
import { toast } from 'sonner'
import { useSaku } from '@/components/providers/saku-data-provider'
import { usePreferences } from '@/components/theme-provider'
import { SectionCard } from '@/components/saku/section-card'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { CURRENCIES, parseMoneyToCents, sanitizeMoneyInput } from '@/domain/money'
import { ASSET_KINDS, assetKindLiquidity, type AssetKind } from '@/domain/portfolio'
import { localId } from '@/lib/forms'

export const Route = createFileRoute('/_app/add/holding')({ component: AddHoldingPage })

function AddHoldingPage() {
  const navigate = useNavigate()
  const { addAsset } = useSaku()
  const { preferences } = usePreferences()
  const currency = CURRENCIES[preferences.currency]

  const [kind, setKind] = React.useState<AssetKind>('debit')
  const [name, setName] = React.useState('')
  const [institution, setInstitution] = React.useState('')
  const [mask, setMask] = React.useState('')
  const [amount, setAmount] = React.useState('')
  const [owed, setOwed] = React.useState(false)
  const [deltaLabel, setDeltaLabel] = React.useState('')
  const [deltaPositive, setDeltaPositive] = React.useState(true)
  const [errors, setErrors] = React.useState<{ name?: string; amount?: string }>({})

  const liquidity = assetKindLiquidity(kind)

  const save = () => {
    const nextErrors: typeof errors = {}
    if (!name.trim()) nextErrors.name = 'Give the holding a name.'
    const cents = parseMoneyToCents(amount, currency)
    if (cents === null || cents <= 0) nextErrors.amount = 'Enter a balance greater than zero.'
    setErrors(nextErrors)
    if (Object.keys(nextErrors).length > 0 || cents === null) return

    const signed = owed ? -cents : cents
    addAsset({
      id: localId('asset'),
      kind,
      name: name.trim(),
      institution: institution.trim(),
      mask: mask.trim(),
      amountCents: signed,
      deltaLabel: deltaLabel.trim() || (owed ? 'Owed' : '+0.0%'),
      deltaPositive: owed ? false : deltaPositive,
    })
    toast.success('Holding added', {
      description: `${name.trim()} added to ${liquidity === 'liquid' ? 'liquid' : 'illiquid'} funds.`,
    })
    navigate({ to: '/funds' })
  }

  React.useEffect(() => {
    const onSave = () => save()
    window.addEventListener('saku:save-form', onSave)
    return () => window.removeEventListener('saku:save-form', onSave)
  })

  return (
    <div className="grid gap-gutter lg:grid-cols-[minmax(0,1fr)_300px]">
      <SectionCard
        title="Holding or account"
        description="Cash accounts, cards, e-wallets, investments, property and vehicles."
        action={
          <Button size="sm" className="rounded-full" onClick={save}>
            <Check className="size-3.5" aria-hidden="true" /> Save holding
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
              <Label htmlFor="holding-kind">Type</Label>
              <Select value={kind} onValueChange={(value) => setKind(value as AssetKind)}>
                <SelectTrigger id="holding-kind" className="h-11 w-full rounded-2xl">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {ASSET_KINDS.map((item) => (
                    <SelectItem key={item.id} value={item.id}>
                      {item.label}
                      <span className="ml-2 text-[11px] text-muted-foreground">
                        {item.liquidity === 'liquid' ? 'Liquid' : 'Illiquid'}
                      </span>
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="holding-name">Name</Label>
              <Input
                id="holding-name"
                value={name}
                onChange={(event) => setName(event.target.value)}
                placeholder="e.g. BCA Checking"
                aria-invalid={Boolean(errors.name)}
                className="h-11 rounded-2xl"
              />
              {errors.name ? <p className="text-xs text-negative">{errors.name}</p> : null}
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="holding-institution">Institution</Label>
              <Input
                id="holding-institution"
                value={institution}
                onChange={(event) => setInstitution(event.target.value)}
                placeholder="e.g. BCA, Mandiri, Ajaib"
                className="h-11 rounded-2xl"
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="holding-mask">Account mask</Label>
              <Input
                id="holding-mask"
                value={mask}
                onChange={(event) => setMask(event.target.value)}
                placeholder="••••4821"
                className="h-11 rounded-2xl font-mono text-xs"
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="holding-amount">Balance ({currency.code})</Label>
              <Input
                id="holding-amount"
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
              <Label htmlFor="holding-delta">Change label</Label>
              <Input
                id="holding-delta"
                value={deltaLabel}
                onChange={(event) => setDeltaLabel(event.target.value)}
                placeholder="e.g. +2.1%"
                className="h-11 rounded-2xl font-mono text-xs"
              />
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-6 rounded-2xl bg-surface-container px-4 py-3">
            <label htmlFor="holding-owed" className="flex cursor-pointer items-center gap-2 text-sm">
              <Checkbox id="holding-owed" checked={owed} onCheckedChange={(checked) => setOwed(checked === true)} />
              This is money I owe (reduces net worth)
            </label>
            <label htmlFor="holding-positive" className="flex cursor-pointer items-center gap-2 text-sm">
              <Checkbox
                id="holding-positive"
                checked={deltaPositive}
                disabled={owed}
                onCheckedChange={(checked) => setDeltaPositive(checked === true)}
              />
              Change is positive
            </label>
          </div>

          <div className="flex items-center justify-between gap-3 border-t border-border/60 pt-4">
            <p className="text-[11px] text-muted-foreground">
              {liquidity === 'liquid'
                ? 'Liquid holdings count toward available funds and net worth.'
                : 'Illiquid holdings count toward net worth but not available spending.'}
            </p>
            <div className="flex gap-2">
              <Button type="button" variant="ghost" className="rounded-full" onClick={() => navigate({ to: '/funds' })}>
                Cancel
              </Button>
              <Button type="submit" className="rounded-full">
                Save holding
              </Button>
            </div>
          </div>
        </form>
      </SectionCard>

      <aside className="space-y-gutter">
        <SectionCard title="Liquidity lanes" contentClassName="space-y-3 text-xs text-muted-foreground">
          <p className="flex gap-2">
            <Wallet className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
            Debit, credit and e-wallet holdings are liquid. Credit balances are stored negative.
          </p>
          <p className="flex gap-2">
            <Landmark className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
            Property, vehicles, gold, stocks and funds are illiquid and shown as long-term assets.
          </p>
        </SectionCard>
      </aside>
    </div>
  )
}

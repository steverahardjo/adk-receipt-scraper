import * as React from 'react'
import { Link, createFileRoute, useNavigate } from '@tanstack/react-router'
import {
  ArrowLeft,
  ArrowRight,
  Check,
  CircleDollarSign,
  Landmark,
  PiggyBank,
  Smartphone,
  Sparkles,
  Wallet,
} from 'lucide-react'
import { toast } from 'sonner'
import { PublicShell } from '@/components/shell/public-shell'
import { SakuWordmark } from '@/components/saku/logo'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { sampleToday } from '@/domain/date'
import { CURRENCIES, parseMoneyToCents, sanitizeMoneyInput, type CurrencyCode } from '@/domain/money'
import {
  ONBOARDING_STEPS,
  onboardingNeighbours,
  onboardingStepBySlug,
  type OnboardingStep,
} from '@/domain/onboarding'
import { cn } from '@/lib/utils'

export const Route = createFileRoute('/onboarding/$step')({ component: OnboardingPage })

interface Draft {
  currency: CurrencyCode
  accountName: string
  institution: string
  pockets: string[]
  monthlyCap: string
  pairingCode: string
}

const STORAGE_KEY = 'saku-onboarding-draft'
const DEFAULT_DRAFT: Draft = {
  currency: 'USD',
  accountName: '',
  institution: '',
  pockets: ['Groceries', 'Dining', 'Transport', 'Subs'],
  monthlyCap: '',
  pairingCode: '',
}
const POCKET_CHOICES = ['Groceries', 'Dining', 'Transport', 'Subs', 'Housing', 'Utilities', 'Travel', 'Health', 'Fun']

function readDraft(): Draft {
  if (typeof window === 'undefined') return DEFAULT_DRAFT
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY)
    if (!raw) return DEFAULT_DRAFT
    return { ...DEFAULT_DRAFT, ...(JSON.parse(raw) as Partial<Draft>) }
  } catch {
    return DEFAULT_DRAFT
  }
}

const STEP_ICONS = {
  welcome: Sparkles,
  currency: CircleDollarSign,
  accounts: Landmark,
  pockets: Wallet,
  budget: PiggyBank,
  sync: Smartphone,
  done: Check,
} as const

function OnboardingPage() {
  const { step: slug } = Route.useParams()
  return (
    <PublicShell>
      <OnboardingScreen slug={slug} />
    </PublicShell>
  )
}

function OnboardingScreen({ slug }: { slug: string }) {
  const navigate = useNavigate()
  const step = onboardingStepBySlug(slug)
  const [draft, setDraftState] = React.useState<Draft>(readDraft)

  const setDraft = (patch: Partial<Draft>) => {
    setDraftState((current) => {
      const next = { ...current, ...patch }
      try {
        window.localStorage.setItem(STORAGE_KEY, JSON.stringify(next))
      } catch {
        // Ignore storage failures in private browsing.
      }
      return next
    })
  }

  if (!step) {
    return (
      <main className="flex min-h-screen items-center justify-center bg-background px-6">
        <div className="w-full max-w-md space-y-4 rounded-3xl bg-surface-low px-7 py-8 text-center">
          <h1 className="font-display text-2xl font-semibold">That step does not exist</h1>
          <p className="text-sm text-muted-foreground">
            Onboarding has seven steps, from welcome to done. Start again from the beginning.
          </p>
          <Button asChild className="rounded-full">
            <Link to="/onboarding/$step" params={{ step: 'welcome' }}>
              Restart onboarding
            </Link>
          </Button>
        </div>
      </main>
    )
  }

  const neighbours = onboardingNeighbours(step.id)
  const nextStep = ONBOARDING_STEPS.find((item) => item.id === neighbours.next)
  const previousStep = ONBOARDING_STEPS.find((item) => item.id === neighbours.previous)

  const goNext = () => {
    if (nextStep) {
      navigate({ to: '/onboarding/$step', params: { step: nextStep.slug } })
      return
    }
    try {
      window.localStorage.removeItem(STORAGE_KEY)
    } catch {
      // ignore
    }
    toast.success('Workspace ready', {
      description: 'Your sample ledger is loaded. Add or edit anything from the sidebar.',
    })
    navigate({ to: '/home' })
  }

  const canContinue = (() => {
    if (step.kind === 'currency') return Boolean(CURRENCIES[draft.currency])
    if (step.kind === 'pockets') return draft.pockets.length > 0
    return true
  })()

  const currency = CURRENCIES[draft.currency]
  const capCents = parseMoneyToCents(draft.monthlyCap, currency)

  return (
    <main className="min-h-screen bg-background">
      <div className="mx-auto flex min-h-screen max-w-[1180px] flex-col px-8 py-7">
        <header className="flex items-center justify-between">
          <SakuWordmark />
          <div className="flex items-center gap-3 text-xs text-muted-foreground">
            <span className="hidden sm:inline">{sampleToday.longLabel}</span>
            <Link to="/auth" className="rounded-full px-3 py-1.5 hover:bg-surface-low hover:text-foreground">
              I already have an account
            </Link>
          </div>
        </header>

        <div className="grid flex-1 gap-8 py-8 lg:grid-cols-[280px_minmax(0,1fr)]">
          <aside className="h-fit rounded-3xl bg-surface-low p-4 lg:sticky lg:top-7">
            <p className="px-2 pt-1 pb-2 text-[11px] font-medium tracking-[0.14em] text-muted-foreground uppercase">
              Setup · {step.id} of {ONBOARDING_STEPS.length}
            </p>
            <div className="mb-3 h-1.5 overflow-hidden rounded-full bg-surface-container">
              <div
                className="h-full rounded-full bg-saku-accent transition-[width]"
                style={{ width: `${(step.id / ONBOARDING_STEPS.length) * 100}%` }}
              />
            </div>
            <ol className="space-y-1">
              {ONBOARDING_STEPS.map((item) => {
                const Icon = STEP_ICONS[item.kind]
                const active = item.id === step.id
                const complete = item.id < step.id
                return (
                  <li key={item.id}>
                    {complete ? (
                      <Link
                        to="/onboarding/$step"
                        params={{ step: item.slug }}
                        className="flex items-center gap-2.5 rounded-xl px-2.5 py-2 text-sm text-muted-foreground transition-colors hover:bg-surface-container"
                      >
                        <span className="flex size-6 items-center justify-center rounded-full bg-success-container/70 text-positive">
                          <Check className="size-3.5" aria-hidden="true" />
                        </span>
                        <span className="truncate">{item.title}</span>
                      </Link>
                    ) : (
                      <div
                        aria-current={active ? 'step' : undefined}
                        className={cn(
                          'flex items-center gap-2.5 rounded-xl px-2.5 py-2 text-sm',
                          active ? 'bg-saku-accent/20 font-medium text-primary' : 'text-muted-foreground/70',
                        )}
                      >
                        <span
                          className={cn(
                            'flex size-6 items-center justify-center rounded-full',
                            active ? 'bg-saku-accent text-saku-on-accent' : 'bg-surface-container',
                          )}
                        >
                          <Icon className="size-3" aria-hidden="true" />
                        </span>
                        <span className="truncate">{item.title}</span>
                      </div>
                    )}
                  </li>
                )
              })}
            </ol>
          </aside>

          <section className="flex flex-col gap-6 rounded-3xl bg-surface-low p-7">
            <div className="space-y-2">
              <p className="text-[11px] font-medium tracking-[0.14em] text-muted-foreground uppercase">{step.eyebrow}</p>
              <h1 className="font-display text-[32px] leading-10 font-semibold tracking-tight">{step.title}</h1>
              <p className="max-w-xl text-sm leading-relaxed text-muted-foreground">{step.body}</p>
            </div>

            <div className="flex-1">
              <StepBody step={step} draft={draft} setDraft={setDraft} />
            </div>

            <footer className="flex flex-wrap items-center justify-between gap-3 border-t border-border/60 pt-5">
              <div>
                {previousStep ? (
                  <Button asChild variant="ghost" className="rounded-full">
                    <Link to="/onboarding/$step" params={{ step: previousStep.slug }}>
                      <ArrowLeft className="size-4" aria-hidden="true" /> Back
                    </Link>
                  </Button>
                ) : (
                  <span />
                )}
              </div>
              <div className="flex items-center gap-2">
                {step.optional && step.kind !== 'done' ? (
                  <Button variant="ghost" className="rounded-full" onClick={() => goNext()}>
                    Skip for now
                  </Button>
                ) : null}
                {step.kind === 'done' ? (
                  <Button className="rounded-full" onClick={() => goNext()}>
                    Open workspace <ArrowRight className="size-4" aria-hidden="true" />
                  </Button>
                ) : (
                  <Button className="rounded-full" disabled={!canContinue} onClick={() => goNext()}>
                    Continue <ArrowRight className="size-4" aria-hidden="true" />
                  </Button>
                )}
              </div>
            </footer>
          </section>
        </div>

        <p className="text-center text-[11px] text-muted-foreground">
          Your choices are saved as a local draft until you finish. You can change all of this later in Settings.
          {capCents !== null ? ` Cap preview: ${(capCents / 100).toLocaleString('en-US', { style: 'currency', currency: draft.currency })}/mo.` : ''}
        </p>
      </div>
    </main>
  )
}

function StepBody({
  step,
  draft,
  setDraft,
}: {
  step: OnboardingStep
  draft: Draft
  setDraft: (patch: Partial<Draft>) => void
}) {
  if (step.kind === 'welcome') {
    return (
      <div className="grid gap-3 sm:grid-cols-3">
        {[
          { icon: Wallet, title: 'Pockets', body: 'Buckets for everyday spending with monthly caps.' },
          { icon: Landmark, title: 'Funds', body: 'Accounts, cards and investments in one net worth view.' },
          { icon: Sparkles, title: 'Saku AI', body: 'Ask where your money went and what to adjust.' },
        ].map((item) => (
          <div key={item.title} className="rounded-2xl bg-surface-container p-4">
            <item.icon className="size-5 text-primary" aria-hidden="true" />
            <p className="mt-3 text-sm font-medium">{item.title}</p>
            <p className="mt-1 text-xs leading-relaxed text-muted-foreground">{item.body}</p>
          </div>
        ))}
      </div>
    )
  }

  if (step.kind === 'currency') {
    return (
      <div className="grid gap-3 sm:grid-cols-3">
        {(Object.values(CURRENCIES) as Array<(typeof CURRENCIES)[CurrencyCode]>).map((currency) => {
          const active = draft.currency === currency.code
          return (
            <button
              key={currency.code}
              type="button"
              aria-pressed={active}
              onClick={() => setDraft({ currency: currency.code })}
              className={cn(
                'rounded-2xl border px-4 py-4 text-left transition-colors',
                active ? 'border-primary bg-saku-accent/10' : 'border-border/60 bg-surface-container hover:border-primary/40',
              )}
            >
              <span className="flex items-center justify-between">
                <span className="font-mono text-lg font-semibold">{currency.symbol}</span>
                {active ? <Check className="size-4 text-primary" aria-hidden="true" /> : null}
              </span>
              <span className="mt-2 block text-sm font-medium">{currency.code}</span>
              <span className="text-[11px] text-muted-foreground">
                {currency.decimals === 0 ? 'Whole units, no decimals' : 'Two decimal places'}
              </span>
            </button>
          )
        })}
      </div>
    )
  }

  if (step.kind === 'accounts') {
    return (
      <div className="grid max-w-xl gap-4 sm:grid-cols-2">
        <div className="space-y-1.5 sm:col-span-2">
          <Label htmlFor="onboarding-account">Account name</Label>
          <Input
            id="onboarding-account"
            value={draft.accountName}
            onChange={(event) => setDraft({ accountName: event.target.value })}
            placeholder={step.placeholder}
            className="h-11 rounded-2xl"
          />
        </div>
        <div className="space-y-1.5 sm:col-span-2">
          <Label htmlFor="onboarding-institution">Institution — optional</Label>
          <Input
            id="onboarding-institution"
            value={draft.institution}
            onChange={(event) => setDraft({ institution: event.target.value })}
            placeholder="e.g. BCA"
            className="h-11 rounded-2xl"
          />
        </div>
        <p className="text-xs text-muted-foreground sm:col-span-2">
          This preview seeds your workspace with sample holdings and a ledger so you can explore immediately.
        </p>
      </div>
    )
  }

  if (step.kind === 'pockets') {
    return (
      <div className="space-y-3">
        <div className="flex flex-wrap gap-2">
          {POCKET_CHOICES.map((pocket) => {
            const active = draft.pockets.includes(pocket)
            return (
              <button
                key={pocket}
                type="button"
                aria-pressed={active}
                onClick={() =>
                  setDraft({
                    pockets: active
                      ? draft.pockets.filter((item) => item !== pocket)
                      : [...draft.pockets, pocket],
                  })
                }
                className={cn(
                  'inline-flex items-center gap-1.5 rounded-full px-4 py-2 text-sm transition-colors',
                  active
                    ? 'bg-saku-accent text-saku-on-accent'
                    : 'bg-surface-container text-muted-foreground hover:text-foreground',
                )}
              >
                {active ? <Check className="size-3.5" aria-hidden="true" /> : null}
                {pocket}
              </button>
            )
          })}
        </div>
        <p className="text-xs text-muted-foreground">
          {draft.pockets.length} selected. You can create more pockets any time from Expenses.
        </p>
      </div>
    )
  }

  if (step.kind === 'budget') {
    return (
      <div className="max-w-sm space-y-1.5">
        <Label htmlFor="onboarding-cap">Monthly spend cap ({draft.currency})</Label>
        <Input
          id="onboarding-cap"
          inputMode="decimal"
          value={draft.monthlyCap}
          onChange={(event) =>
            setDraft({ monthlyCap: sanitizeMoneyInput(event.target.value, CURRENCIES[draft.currency]) })
          }
          placeholder="3000"
          className="h-11 rounded-2xl font-mono text-lg"
        />
        <p className="text-xs text-muted-foreground">
          Saku tracks spent and remaining without judgment. Leave blank to skip setting a cap now.
        </p>
      </div>
    )
  }

  if (step.kind === 'sync') {
    return (
      <div className="grid max-w-xl gap-4 sm:grid-cols-[1fr_200px]">
        <div className="space-y-1.5">
          <Label htmlFor="onboarding-pairing">Pairing code from the mobile app</Label>
          <Input
            id="onboarding-pairing"
            value={draft.pairingCode}
            onChange={(event) =>
              setDraft({ pairingCode: event.target.value.replace(/[^A-Za-z0-9]/g, '').slice(0, 6).toUpperCase() })
            }
            placeholder="SAKU26"
            className="h-11 rounded-2xl font-mono uppercase tracking-[0.25em]"
          />
          <p className="text-xs text-muted-foreground">
            Open Saku on your phone → Settings → Devices → Pair desktop. You can also skip and stay local for now.
          </p>
        </div>
        <div className="flex flex-col items-center justify-center gap-2 rounded-2xl bg-surface-container px-4 py-5 text-center">
          <Smartphone className="size-6 text-primary" aria-hidden="true" />
          <p className="text-xs text-muted-foreground">The six-character code expires in five minutes.</p>
        </div>
      </div>
    )
  }

  return (
    <div className="space-y-4">
      <div className="grid gap-3 sm:grid-cols-2">
        <div className="rounded-2xl bg-surface-container px-4 py-3">
          <p className="text-[10px] tracking-wide text-muted-foreground uppercase">Currency</p>
          <p className="mt-1 text-sm font-medium">
            {draft.currency} · {CURRENCIES[draft.currency].symbol}
          </p>
        </div>
        <div className="rounded-2xl bg-surface-container px-4 py-3">
          <p className="text-[10px] tracking-wide text-muted-foreground uppercase">Account</p>
          <p className="mt-1 text-sm font-medium">
            {draft.accountName.trim() || 'Sample accounts only'}
            {draft.institution.trim() ? ` · ${draft.institution.trim()}` : ''}
          </p>
        </div>
        <div className="rounded-2xl bg-surface-container px-4 py-3">
          <p className="text-[10px] tracking-wide text-muted-foreground uppercase">Pockets</p>
          <p className="mt-1 text-sm font-medium">{draft.pockets.length} selected</p>
        </div>
        <div className="rounded-2xl bg-surface-container px-4 py-3">
          <p className="text-[10px] tracking-wide text-muted-foreground uppercase">Monthly cap</p>
          <p className="mt-1 text-sm font-medium">
            {draft.monthlyCap.trim() ? `${draft.monthlyCap} ${draft.currency}` : 'Not set'}
          </p>
        </div>
      </div>
      <div className="rounded-2xl bg-surface-container px-4 py-3 text-xs leading-relaxed text-muted-foreground">
        {draft.pairingCode.length === 6
          ? `Mobile pairing requested with code ${draft.pairingCode}. In this preview the sample workspace opens directly.`
          : 'No mobile pairing requested. You can pair a device later from Settings → Sessions.'}
      </div>
    </div>
  )
}

import * as React from 'react'
import { Link, createFileRoute, useNavigate } from '@tanstack/react-router'
import { ArrowRight, Fingerprint, KeyRound, Laptop, ShieldCheck, Smartphone } from 'lucide-react'
import { toast } from 'sonner'
import { PublicShell } from '@/components/shell/public-shell'
import { SakuLogoMark, SakuWordmark } from '@/components/saku/logo'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'

export const Route = createFileRoute('/auth')({ component: AuthPage })

function AuthPage() {
  return (
    <PublicShell>
      <AuthScreen />
    </PublicShell>
  )
}

function AuthScreen() {
  const navigate = useNavigate()
  const [code, setCode] = React.useState('')
  const [busy, setBusy] = React.useState(false)

  const signIn = (method: string) => {
    setBusy(true)
    window.setTimeout(() => {
      setBusy(false)
      toast.success('Signed in', { description: `${method} verified for this desktop.` })
      navigate({ to: '/home' })
    }, 450)
  }

  return (
    <main className="grid min-h-screen bg-background lg:grid-cols-[minmax(0,1.05fr)_minmax(420px,0.95fr)]">
      <section className="relative hidden flex-col justify-between overflow-hidden bg-surface-low px-12 py-10 lg:flex">
        <div className="pointer-events-none absolute -top-32 -left-24 size-[420px] rounded-full bg-saku-accent/15 blur-3xl" />
        <div className="pointer-events-none absolute right-[-120px] bottom-[-160px] size-[360px] rounded-full bg-[color:var(--chart-2)]/10 blur-3xl" />
        <div className="relative">
          <SakuWordmark className="text-xl" />
        </div>
        <div className="relative max-w-lg space-y-5">
          <p className="text-[11px] font-medium tracking-[0.18em] text-muted-foreground uppercase">
            Desktop workspace
          </p>
          <h1 className="font-display text-[42px] leading-[46px] font-semibold tracking-[-0.6px]">
            Calm, data-first personal finance for your whole screen.
          </h1>
          <p className="text-base leading-relaxed text-muted-foreground">
            Track pockets, commitments and net worth in one private workspace. Built for pointer and keyboard,
            with the same ledger and colorways as Saku on your phone.
          </p>
          <ul className="space-y-3 pt-2 text-sm">
            <li className="flex items-start gap-3">
              <span className="mt-0.5 flex size-8 shrink-0 items-center justify-center rounded-2xl bg-saku-accent/20 text-primary">
                <Laptop className="size-4" aria-hidden="true" />
              </span>
              <span>
                <span className="block font-medium">Desktop-only by design</span>
                <span className="text-muted-foreground">Dense tables, resizable inspector and keyboard shortcuts.</span>
              </span>
            </li>
            <li className="flex items-start gap-3">
              <span className="mt-0.5 flex size-8 shrink-0 items-center justify-center rounded-2xl bg-saku-accent/20 text-primary">
                <ShieldCheck className="size-4" aria-hidden="true" />
              </span>
              <span>
                <span className="block font-medium">Passkeys and pairing codes</span>
                <span className="text-muted-foreground">No long-lived tokens in browser storage.</span>
              </span>
            </li>
            <li className="flex items-start gap-3">
              <span className="mt-0.5 flex size-8 shrink-0 items-center justify-center rounded-2xl bg-saku-accent/20 text-primary">
                <Smartphone className="size-4" aria-hidden="true" />
              </span>
              <span>
                <span className="block font-medium">Pairs with mobile</span>
                <span className="text-muted-foreground">Capture receipts on your phone, review them here.</span>
              </span>
            </li>
          </ul>
        </div>
        <p className="relative text-xs text-muted-foreground">
          Same private backend as the Android and iOS apps · Saku v0.1 preview
        </p>
      </section>

      <section className="flex items-center justify-center px-6 py-10">
        <div className="w-full max-w-[420px] space-y-7">
          <div className="space-y-2 lg:hidden">
            <SakuLogoMark className="size-10" />
            <p className="font-display text-2xl font-semibold">Welcome to Saku</p>
          </div>
          <div className="space-y-1.5">
            <p className="text-[11px] font-medium tracking-[0.14em] text-muted-foreground uppercase">Sign in</p>
            <h2 className="font-display text-[28px] leading-9 font-semibold tracking-tight">Open your workspace</h2>
            <p className="text-sm text-muted-foreground">
              Use a passkey on this device, or type the pairing code shown in Saku on your phone.
            </p>
          </div>

          <Tabs defaultValue="passkey" className="space-y-4">
            <TabsList className="grid h-10 w-full grid-cols-2 rounded-full bg-surface-low p-1">
              <TabsTrigger value="passkey" className="rounded-full">
                <Fingerprint className="size-3.5" aria-hidden="true" /> Passkey
              </TabsTrigger>
              <TabsTrigger value="pairing" className="rounded-full">
                <KeyRound className="size-3.5" aria-hidden="true" /> Pairing code
              </TabsTrigger>
            </TabsList>

            <TabsContent value="passkey" className="space-y-4">
              <div className="rounded-3xl bg-surface-low px-5 py-5">
                <div className="flex items-start gap-3">
                  <span className="flex size-10 shrink-0 items-center justify-center rounded-2xl bg-saku-accent/20 text-primary">
                    <Fingerprint className="size-5" aria-hidden="true" />
                  </span>
                  <div className="space-y-1">
                    <p className="text-sm font-medium">Sign in with a passkey</p>
                    <p className="text-xs leading-relaxed text-muted-foreground">
                      Your browser will ask for Touch ID, Windows Hello or a security key. Nothing is stored in
                      local storage.
                    </p>
                  </div>
                </div>
                <Button className="mt-4 h-10 w-full rounded-full" disabled={busy} onClick={() => signIn('Passkey')}>
                  {busy ? 'Waiting for your device…' : 'Continue with passkey'}
                  {!busy ? <ArrowRight className="size-4" aria-hidden="true" /> : null}
                </Button>
              </div>
            </TabsContent>

            <TabsContent value="pairing" className="space-y-4">
              <form
                className="space-y-4 rounded-3xl bg-surface-low px-5 py-5"
                onSubmit={(event) => {
                  event.preventDefault()
                  if (!/^[A-Za-z0-9]{6}$/.test(code)) {
                    toast.error('Enter the 6-character code', {
                      description: 'Open Saku on your phone → Settings → Devices → Pair desktop.',
                    })
                    return
                  }
                  signIn('Pairing code')
                }}
              >
                <div className="space-y-1.5">
                  <Label htmlFor="pairing-code">6-character pairing code</Label>
                  <Input
                    id="pairing-code"
                    value={code}
                    onChange={(event) => setCode(event.target.value.replace(/[^A-Za-z0-9]/g, '').slice(0, 6).toUpperCase())}
                    placeholder="SAKU26"
                    autoComplete="one-time-code"
                    className="h-11 rounded-2xl text-center font-mono text-lg tracking-[0.35em] uppercase"
                  />
                  <p className="text-[11px] text-muted-foreground">
                    Codes expire after 5 minutes. You can generate a new one from the mobile app.
                  </p>
                </div>
                <Button type="submit" className="h-10 w-full rounded-full" disabled={busy}>
                  {busy ? 'Pairing…' : 'Pair desktop'}
                  {!busy ? <ArrowRight className="size-4" aria-hidden="true" /> : null}
                </Button>
              </form>
            </TabsContent>
          </Tabs>

          <div className="flex items-center gap-3 text-[11px] text-muted-foreground">
            <span className="h-px flex-1 bg-border" />
            New to Saku?
            <span className="h-px flex-1 bg-border" />
          </div>
          <div className="flex flex-wrap items-center justify-between gap-2">
            <Button asChild variant="secondary" className="rounded-full">
              <Link to="/onboarding/$step" params={{ step: 'welcome' }}>
                Create an account
              </Link>
            </Button>
            <Link to="/welcome-back" className="text-xs text-primary hover:underline">
              Continue on this device
            </Link>
          </div>
          <p className="text-[11px] leading-relaxed text-muted-foreground">
            Preview note: authentication is not wired to a backend yet. Any passkey prompt or six-character code
            opens the sample workspace for this session.
          </p>
        </div>
      </section>
    </main>
  )
}

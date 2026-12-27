import { Link, createFileRoute } from '@tanstack/react-router'
import { ArrowRight, CalendarClock, Inbox, LockKeyhole } from 'lucide-react'
import { PublicShell } from '@/components/shell/public-shell'
import { SakuLogoMark } from '@/components/saku/logo'
import { Button } from '@/components/ui/button'
import { sampleCommitments } from '@/domain/commitment'
import { sampleToday } from '@/domain/date'
import { pendingInboxCount, sampleInbox } from '@/domain/inbox'
import { formatMoney } from '@/domain/money'

export const Route = createFileRoute('/welcome-back')({ component: WelcomeBackPage })

function WelcomeBackPage() {
  const pending = pendingInboxCount(sampleInbox)
  const due = sampleCommitments.dueCents(sampleToday, 30)
  const overdue = sampleCommitments.overdue(sampleToday).length

  return (
    <PublicShell>
      <main className="relative flex min-h-screen items-center justify-center overflow-hidden bg-background px-6 py-10">
        <div className="pointer-events-none absolute -top-40 right-[-120px] size-[440px] rounded-full bg-saku-accent/15 blur-3xl" />
        <div className="pointer-events-none absolute bottom-[-180px] left-[-80px] size-[380px] rounded-full bg-[color:var(--chart-2)]/10 blur-3xl" />

        <div className="relative w-full max-w-[520px] space-y-6 rounded-[32px] bg-surface-low px-8 py-8">
          <div className="flex items-center justify-between">
            <span className="flex items-center gap-2.5">
              <SakuLogoMark className="size-9" />
              <span className="font-display text-lg font-semibold tracking-tight">Saku</span>
            </span>
            <span className="inline-flex items-center gap-1.5 rounded-full bg-surface-container px-3 py-1 text-[11px] text-muted-foreground">
              <LockKeyhole className="size-3" aria-hidden="true" /> Session remembered
            </span>
          </div>

          <div className="space-y-2">
            <p className="text-[11px] font-medium tracking-[0.14em] text-muted-foreground uppercase">Welcome back</p>
            <h1 className="font-display text-[30px] leading-9 font-semibold tracking-tight">Good to see you, Arka</h1>
            <p className="text-sm text-muted-foreground">
              You are signed in as <span className="font-medium text-foreground">arka@example.com</span> on this
              MacBook. Your workspace was last synced a moment ago.
            </p>
          </div>

          <div className="grid gap-2 sm:grid-cols-2">
            <div className="rounded-2xl bg-surface-container px-4 py-3">
              <p className="flex items-center gap-1.5 text-[10px] tracking-wide text-muted-foreground uppercase">
                <Inbox className="size-3.5" aria-hidden="true" /> Inbox
              </p>
              <p className="mt-1 text-sm font-medium">
                {pending} item{pending === 1 ? '' : 's'} need review
              </p>
            </div>
            <div className="rounded-2xl bg-surface-container px-4 py-3">
              <p className="flex items-center gap-1.5 text-[10px] tracking-wide text-muted-foreground uppercase">
                <CalendarClock className="size-3.5" aria-hidden="true" /> Next 30 days
              </p>
              <p className="mt-1 text-sm font-medium">
                {formatMoney(due)} due{overdue > 0 ? ` · ${overdue} overdue` : ''}
              </p>
            </div>
          </div>

          <div className="flex flex-col gap-2">
            <Button asChild className="h-11 w-full rounded-full">
              <Link to="/home">
                Continue to workspace <ArrowRight className="size-4" aria-hidden="true" />
              </Link>
            </Button>
            <Button asChild variant="secondary" className="h-10 w-full rounded-full">
              <Link to="/auth">Use another account</Link>
            </Button>
          </div>

          <p className="text-center text-[11px] leading-relaxed text-muted-foreground">
            This screen represents the remembered-session resume path. The real build checks the HttpOnly
            session cookie before rendering the workspace.
          </p>
        </div>
      </main>
    </PublicShell>
  )
}

import type { LucideIcon } from 'lucide-react'
import type { ReactNode } from 'react'
import { Card } from '@/components/ui/card'
import { cn } from '@/lib/utils'

type StatTone = 'neutral' | 'positive' | 'negative' | 'pending' | 'accent'

const TONE_RING: Record<StatTone, string> = {
  neutral: 'bg-surface-high text-muted-foreground',
  positive: 'bg-success-container/60 text-positive',
  negative: 'bg-[color:var(--saku-error-container)]/60 text-negative',
  pending: 'bg-warning-container/60 text-pending',
  accent: 'bg-saku-accent/15 text-primary',
}

interface StatCardProps {
  label: string
  value: ReactNode
  hint?: ReactNode
  delta?: ReactNode
  icon?: LucideIcon
  tone?: StatTone
  className?: string
}

export function StatCard({ label, value, hint, delta, icon: Icon, tone = 'neutral', className }: StatCardProps) {
  return (
    <Card className={cn('gap-3 rounded-3xl border-transparent bg-surface-low px-5 py-5 shadow-none', className)}>
      <div className="flex items-center justify-between gap-3">
        <span className="text-xs font-medium tracking-wide text-muted-foreground">{label}</span>
        {Icon ? (
          <span className={cn('flex size-8 items-center justify-center rounded-2xl', TONE_RING[tone])}>
            <Icon className="size-4" aria-hidden="true" />
          </span>
        ) : null}
      </div>
      <div className="font-display text-[26px] leading-8 font-semibold tracking-tight tabular">{value}</div>
      <div className="flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
        {delta}
        {hint ? <span>{hint}</span> : null}
      </div>
    </Card>
  )
}

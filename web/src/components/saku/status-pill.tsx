import { cn } from '@/lib/utils'

export type PillTone = 'neutral' | 'positive' | 'negative' | 'pending' | 'accent'

const TONE: Record<PillTone, string> = {
  neutral: 'bg-surface-high text-muted-foreground',
  positive: 'bg-success-container/70 text-positive',
  negative: 'bg-[color:var(--saku-error-container)]/70 text-negative',
  pending: 'bg-warning-container/70 text-pending',
  accent: 'bg-saku-accent/20 text-primary',
}

export function StatusPill({ label, tone = 'neutral', className }: { label: string; tone?: PillTone; className?: string }) {
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[11px] font-medium whitespace-nowrap',
        TONE[tone],
        className,
      )}
    >
      {label}
    </span>
  )
}

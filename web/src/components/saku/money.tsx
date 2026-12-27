import { CURRENCIES, formatMoney, type Currency, type CurrencyCode } from '@/domain/money'
import { cn } from '@/lib/utils'

export type MoneyTone = 'default' | 'positive' | 'negative' | 'muted'

const TONE_CLASS: Record<MoneyTone, string> = {
  default: '',
  positive: 'text-positive',
  negative: 'text-negative',
  muted: 'text-muted-foreground',
}

interface MoneyProps {
  cents: number
  currency?: Currency | CurrencyCode
  compact?: boolean
  signed?: boolean
  tone?: MoneyTone
  className?: string
}

export function Money({ cents, currency = 'USD', compact = false, signed = false, tone = 'default', className }: MoneyProps) {
  const resolved = typeof currency === 'string' ? CURRENCIES[currency] : currency
  const formatted = formatMoney(cents, resolved, compact)
  const text = signed && cents > 0 ? `+${formatted}` : formatted
  const autoTone: MoneyTone =
    tone === 'default' && signed ? (cents > 0 ? 'positive' : cents < 0 ? 'negative' : 'default') : tone
  return (
    <span className={cn('tabular font-mono', TONE_CLASS[autoTone], className)}>
      {text}
    </span>
  )
}

interface DeltaProps {
  label: string
  positive?: boolean
  className?: string
}

/** Mono delta pill used next to figures: `+4.2%`, `-$18.50`, `Owed`. */
export function Delta({ label, positive = true, className }: DeltaProps) {
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1 rounded-full px-2 py-0.5 font-mono text-[11px] font-medium tabular',
        positive
          ? 'bg-success-container/70 text-positive'
          : 'bg-[color:var(--saku-error-container)]/70 text-negative',
        className,
      )}
    >
      {label}
    </span>
  )
}

/** Text-only delta for dense table cells and captions. */
export function DeltaText({ label, positive = true, className }: DeltaProps) {
  return (
    <span className={cn('font-mono text-xs tabular', positive ? 'text-positive' : 'text-negative', className)}>
      {label}
    </span>
  )
}

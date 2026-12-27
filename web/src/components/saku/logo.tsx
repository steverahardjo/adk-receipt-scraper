import { cn } from '@/lib/utils'

export function SakuLogoMark({ className }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 32 32"
      role="img"
      aria-label="Saku"
      className={cn('size-8 shrink-0', className)}
    >
      <rect width="32" height="32" rx="9" fill="var(--saku-accent)" />
      <path
        d="M9.5 21.6c1.6 1.4 3.7 2.2 6.2 2.2 3.5 0 5.8-1.8 5.8-4.4 0-2.2-1.4-3.3-4.8-4.1l-2.4-.5c-1.5-.4-2.2-.9-2.2-1.8 0-1.1 1.1-1.9 2.8-1.9 1.7 0 3.3.6 4.6 1.7l2-2.6C19.9 8.8 17.9 8.2 15 8.2c-3.5 0-5.8 1.8-5.8 4.3 0 2.2 1.5 3.4 4.7 4.1l2.3.5c1.6.4 2.4.9 2.4 1.9 0 1.2-1.2 2-3.1 2-2 0-3.7-.7-5.2-1.9l-1.8 2.5z"
        fill="var(--saku-on-accent)"
      />
    </svg>
  )
}

export function SakuWordmark({ className }: { className?: string }) {
  return (
    <span className={cn('inline-flex items-center gap-2.5 font-display text-lg font-semibold tracking-tight', className)}>
      <SakuLogoMark className="size-8" />
      <span>Saku</span>
    </span>
  )
}

import type { ReactNode } from 'react'
import { Card } from '@/components/ui/card'
import { cn } from '@/lib/utils'

interface SectionCardProps {
  title: string
  description?: string
  action?: ReactNode
  children: ReactNode
  className?: string
  contentClassName?: string
  footer?: ReactNode
}

export function SectionCard({
  title,
  description,
  action,
  children,
  className,
  contentClassName,
  footer,
}: SectionCardProps) {
  return (
    <Card className={cn('gap-4 overflow-hidden rounded-3xl border-transparent bg-surface-low py-5 shadow-none', className)}>
      <div className="flex items-start justify-between gap-3 px-5">
        <div className="min-w-0 space-y-0.5">
          <h2 className="font-display text-base font-semibold tracking-tight">{title}</h2>
          {description ? <p className="text-xs text-muted-foreground">{description}</p> : null}
        </div>
        {action ? <div className="flex shrink-0 items-center gap-2">{action}</div> : null}
      </div>
      <div className={cn('px-5', contentClassName)}>{children}</div>
      {footer ? <div className="border-t border-border/60 px-5 pt-3 text-xs text-muted-foreground">{footer}</div> : null}
    </Card>
  )
}

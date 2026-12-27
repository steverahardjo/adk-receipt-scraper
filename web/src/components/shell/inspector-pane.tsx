import * as React from 'react'
import { BarChart3, X } from 'lucide-react'
import { useSaku } from '@/components/providers/saku-data-provider'
import { CommitmentInspector } from '@/components/saku/commitment-inspector'
import { GoalInspector } from '@/components/saku/goal-inspector'
import { SourceInspector } from '@/components/saku/source-inspector'
import { TransactionInspector } from '@/components/saku/transaction-inspector'
import { useDesktopViewport } from '@/components/saku/desktop-gate'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'

const TITLES: Record<string, string> = {
  transaction: 'Transaction detail',
  commitment: 'Commitment detail',
  source: 'Holding detail',
  goal: 'Goal detail',
  stats: 'Spending stats',
  upload: 'Upload proof',
}

function InspectorBody() {
  const { inspector } = useSaku()
  if (!inspector) return null
  if (inspector.kind === 'transaction') return <TransactionInspector id={inspector.id} />
  if (inspector.kind === 'commitment') return <CommitmentInspector id={inspector.id} />
  if (inspector.kind === 'source') return <SourceInspector id={inspector.id} />
  if (inspector.kind === 'goal') return <GoalInspector id={inspector.id} />
  if (inspector.kind === 'stats') {
    return (
      <div className="px-5 py-5 text-sm text-muted-foreground">
        Open Expenses to explore the period stats, or pick a category chart on Budgets.
      </div>
    )
  }
  return (
    <div className="space-y-2 px-5 py-5 text-sm text-muted-foreground">
      <BarChart3 className="size-5 text-primary" aria-hidden="true" />
      <p>Drop a receipt or invoice onto any expense row to attach it as proof.</p>
    </div>
  )
}

export function InspectorPane() {
  const { inspector, closeInspector } = useSaku()
  const viewport = useDesktopViewport()
  const [width, setWidth] = React.useState(() => {
    if (typeof window === 'undefined') return 380
    const stored = Number(window.localStorage.getItem('saku-inspector-width'))
    return stored >= 280 && stored <= 480 ? stored : 380
  })
  const drag = React.useRef<{ startX: number; startWidth: number } | null>(null)

  const onPointerMove = React.useCallback((event: PointerEvent) => {
    if (!drag.current) return
    const next = Math.min(480, Math.max(280, drag.current.startWidth + (drag.current.startX - event.clientX)))
    setWidth(next)
  }, [])

  const endDrag = React.useCallback(() => {
    drag.current = null
    window.removeEventListener('pointermove', onPointerMove)
    window.removeEventListener('pointerup', endDrag)
    try {
      window.localStorage.setItem('saku-inspector-width', String(width))
    } catch {
      // ignore storage failure
    }
  }, [onPointerMove, width])

  if (!inspector) return null

  const style: React.CSSProperties = viewport.isFloor
    ? { width: Math.min(width, 420) }
    : { width }

  return (
    <aside
      aria-label="Inspector"
      className={cn(
        'flex h-full shrink-0 flex-col border-l border-border/70 bg-surface-lowest',
        viewport.isFloor && 'fixed top-topbar right-0 bottom-0 z-30 shadow-2xl',
      )}
      style={style}
    >
      <div
        role="separator"
        aria-orientation="vertical"
        aria-label="Resize inspector"
        className="absolute inset-y-0 -left-1 hidden w-2 cursor-col-resize hover:bg-primary/20 xl:block"
        onPointerDown={(event) => {
          drag.current = { startX: event.clientX, startWidth: width }
          window.addEventListener('pointermove', onPointerMove)
          window.addEventListener('pointerup', endDrag)
        }}
      />
      <header className="flex h-14 shrink-0 items-center justify-between border-b border-border/60 px-4">
        <h2 className="font-display text-sm font-semibold">{TITLES[inspector.kind] ?? 'Inspector'}</h2>
        <Button variant="ghost" size="icon" className="size-8 rounded-full" onClick={closeInspector} aria-label="Close inspector">
          <X className="size-4" aria-hidden="true" />
        </Button>
      </header>
      <div className="scrollbar-thin min-h-0 flex-1 overflow-y-auto">
        <InspectorBody />
      </div>
    </aside>
  )
}

import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip as RechartsTooltip } from 'recharts'
import { cn } from '@/lib/utils'

export interface DonutSegment {
  label: string
  percent: number
  detail?: string
}

const SEGMENT_COLORS = [
  'var(--chart-1)',
  'var(--chart-2)',
  'var(--chart-3)',
  'var(--chart-4)',
  'var(--chart-5)',
  'var(--outline)',
]

interface CategoryDonutProps {
  segments: DonutSegment[]
  centerTitle?: string
  centerSubtitle?: string
  className?: string
}

interface TooltipPayloadItem {
  payload?: DonutSegment
}

function DonutTooltip({ active, payload }: { active?: boolean; payload?: TooltipPayloadItem[] }) {
  const segment = payload?.[0]?.payload
  if (!active || !segment) return null
  return (
    <div className="rounded-2xl border border-border/70 bg-popover px-3 py-2 text-xs shadow-lg">
      <div className="font-medium">{segment.label}</div>
      <div className="font-mono text-muted-foreground">
        {segment.percent.toFixed(0)}%{segment.detail ? ` · ${segment.detail}` : ''}
      </div>
    </div>
  )
}

export function CategoryDonut({ segments, centerTitle, centerSubtitle, className }: CategoryDonutProps) {
  const summary = segments
    .map((segment) => `${segment.label} ${Math.round(segment.percent)}%`)
    .join(', ')
  return (
    <div className={cn('flex items-center gap-5', className)}>
      <div
        className="relative size-40 shrink-0"
        role="img"
        aria-label={`Spending split: ${summary}`}
      >
        <ResponsiveContainer width="100%" height="100%" minWidth={120} minHeight={120}>
          <PieChart>
            <Pie
              data={segments}
              dataKey="percent"
              nameKey="label"
              innerRadius={52}
              outerRadius={72}
              paddingAngle={2}
              stroke="var(--surface-low)"
              strokeWidth={2}
              isAnimationActive={false}
            >
              {segments.map((segment, index) => (
                <Cell key={segment.label} fill={SEGMENT_COLORS[index % SEGMENT_COLORS.length]} />
              ))}
            </Pie>
            <RechartsTooltip content={<DonutTooltip />} />
          </PieChart>
        </ResponsiveContainer>
        {centerTitle ? (
          <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center text-center">
            <span className="font-display text-lg font-semibold tracking-tight tabular">{centerTitle}</span>
            {centerSubtitle ? <span className="text-[10px] text-muted-foreground">{centerSubtitle}</span> : null}
          </div>
        ) : null}
      </div>
      <ul className="min-w-0 flex-1 space-y-2.5" aria-label="Category legend">
        {segments.map((segment, index) => (
          <li key={segment.label} className="flex items-center gap-2.5 text-sm">
            <span
              className="size-2.5 shrink-0 rounded-full"
              style={{ background: SEGMENT_COLORS[index % SEGMENT_COLORS.length] }}
              aria-hidden="true"
            />
            <span className="min-w-0 flex-1 truncate">{segment.label}</span>
            <span className="font-mono text-xs text-muted-foreground tabular">{Math.round(segment.percent)}%</span>
          </li>
        ))}
      </ul>
    </div>
  )
}

import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip as RechartsTooltip, XAxis, YAxis } from 'recharts'
import { cn } from '@/lib/utils'

export interface BarDatum {
  label: string
  value: number
  detail?: string
}

interface SakuBarChartProps {
  data: BarDatum[]
  height?: number
  color?: string
  className?: string
  label: string
  unit?: string
}

interface TooltipPayloadItem {
  payload?: BarDatum
}

function BarTooltip({ active, payload, unit }: { active?: boolean; payload?: TooltipPayloadItem[]; unit?: string }) {
  const datum = payload?.[0]?.payload
  if (!active || !datum) return null
  return (
    <div className="rounded-2xl border border-border/70 bg-popover px-3 py-2 text-xs shadow-lg">
      <div className="text-muted-foreground">{datum.detail ?? datum.label}</div>
      <div className="font-mono font-medium tabular">
        {datum.value}
        {unit ? ` ${unit}` : ''}
      </div>
    </div>
  )
}

export function SakuBarChart({ data, height = 200, color = 'var(--chart-1)', className, label, unit }: SakuBarChartProps) {
  const total = data.reduce((sum, datum) => sum + datum.value, 0)
  return (
    <div
      className={cn('w-full', className)}
      style={{ height }}
      role="img"
      aria-label={`${label}: ${data.map((datum) => `${datum.label} ${datum.value}`).join(', ')} (total ${Math.round(total)})`}
    >
      <ResponsiveContainer width="100%" height="100%" minWidth={200} minHeight={120}>
        <BarChart data={data} margin={{ top: 8, right: 4, bottom: 0, left: 4 }} barCategoryGap="28%">
          <CartesianGrid vertical={false} stroke="var(--border)" strokeDasharray="3 3" strokeOpacity={0.55} />
          <XAxis dataKey="label" tickLine={false} axisLine={false} tickMargin={8} tick={{ fill: 'var(--muted-foreground)', fontSize: 11 }} />
          <YAxis hide />
          <RechartsTooltip cursor={{ fill: 'var(--surface-high)', opacity: 0.5 }} content={<BarTooltip unit={unit} />} />
          <Bar dataKey="value" fill={color} radius={[6, 6, 2, 2]} maxBarSize={28} isAnimationActive={false} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  )
}

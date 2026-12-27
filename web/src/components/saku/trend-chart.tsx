import { CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip as RechartsTooltip, XAxis, YAxis } from 'recharts'
import { cn } from '@/lib/utils'

export interface TrendDatum {
  label: string
  value: number
}

interface TrendChartProps {
  data: TrendDatum[]
  height?: number
  color?: string
  className?: string
  label: string
}

interface TooltipPayloadItem {
  payload?: TrendDatum
}

function TrendTooltip({ active, payload }: { active?: boolean; payload?: TooltipPayloadItem[] }) {
  const datum = payload?.[0]?.payload
  if (!active || !datum) return null
  return (
    <div className="rounded-2xl border border-border/70 bg-popover px-3 py-2 text-xs shadow-lg">
      <div className="text-muted-foreground">{datum.label}</div>
      <div className="font-mono font-medium tabular">{datum.value.toLocaleString()}</div>
    </div>
  )
}

export function TrendChart({ data, height = 200, color = 'var(--chart-1)', className, label }: TrendChartProps) {
  const first = data[0]?.value ?? 0
  const last = data.at(-1)?.value ?? 0
  return (
    <div
      className={cn('w-full', className)}
      style={{ height }}
      role="img"
      aria-label={`${label}: ${data.map((datum) => `${datum.label} ${datum.value}`).join(', ')}`}
    >
      <ResponsiveContainer width="100%" height="100%" minWidth={200} minHeight={120}>
        <LineChart data={data} margin={{ top: 10, right: 10, bottom: 0, left: 0 }}>
          <CartesianGrid vertical={false} stroke="var(--border)" strokeDasharray="3 3" strokeOpacity={0.55} />
          <XAxis dataKey="label" tickLine={false} axisLine={false} tickMargin={8} tick={{ fill: 'var(--muted-foreground)', fontSize: 11 }} />
          <YAxis hide domain={['dataMin - 100', 'dataMax + 100']} />
          <RechartsTooltip cursor={{ stroke: 'var(--outline-variant)' }} content={<TrendTooltip />} />
          <Line
            type="monotone"
            dataKey="value"
            stroke={color}
            strokeWidth={2}
            dot={false}
            activeDot={{ r: 4, stroke: 'var(--background)', strokeWidth: 2 }}
            isAnimationActive={false}
          />
        </LineChart>
      </ResponsiveContainer>
      <span className="sr-only">
        {label}: {first} to {last}
      </span>
    </div>
  )
}

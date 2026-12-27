import { Area, AreaChart, CartesianGrid, ResponsiveContainer, Tooltip as RechartsTooltip, XAxis, YAxis } from 'recharts'
import { formatMoney, type Currency, type CurrencyCode } from '@/domain/money'
import type { NetWorthPoint } from '@/domain/networth'
import { cn } from '@/lib/utils'

interface NetWorthChartProps {
  points: NetWorthPoint[]
  currency?: Currency | CurrencyCode
  height?: number
  className?: string
  label?: string
}

interface TooltipPayloadItem {
  payload?: NetWorthPoint
}

function ChartTooltip({
  active,
  payload,
}: {
  active?: boolean
  payload?: TooltipPayloadItem[]
}) {
  const point = payload?.[0]?.payload
  if (!active || !point) return null
  return (
    <div className="rounded-2xl border border-border/70 bg-popover px-3 py-2 shadow-lg">
      <p className="text-[11px] text-muted-foreground">{point.caption}</p>
      <p className="font-mono text-sm font-medium tabular">{formatMoney(point.cents)}</p>
    </div>
  )
}

export function NetWorthChart({ points, currency, height = 240, className, label = 'Net worth trend' }: NetWorthChartProps) {
  const first = points[0]?.cents ?? 0
  const last = points.at(-1)?.cents ?? 0
  const positive = last >= first
  const stroke = positive ? 'var(--saku-positive)' : 'var(--saku-negative)'
  const gradientId = positive ? 'netWorthUp' : 'netWorthDown'
  const min = Math.min(...points.map((point) => point.cents))
  const max = Math.max(...points.map((point) => point.cents))
  const pad = Math.max(1, Math.round((max - min) * 0.18))

  return (
    <div
      className={cn('w-full', className)}
      role="img"
      aria-label={`${label}: ${formatMoney(first, currency)} to ${formatMoney(last, currency)}, ${positive ? 'up' : 'down'} ${formatMoney(Math.abs(last - first), currency)}`}
      style={{ height }}
    >
      <ResponsiveContainer width="100%" height="100%" minHeight={height}>
      <AreaChart
        data={points}
        margin={{ top: 12, right: 12, bottom: 0, left: 0 }}
      >
        <defs>
          <linearGradient id={gradientId} x1="0" x2="0" y1="0" y2="1">
            <stop offset="0%" stopColor={stroke} stopOpacity={0.28} />
            <stop offset="100%" stopColor={stroke} stopOpacity={0} />
          </linearGradient>
        </defs>
        <CartesianGrid vertical={false} stroke="var(--border)" strokeDasharray="3 3" strokeOpacity={0.55} />
        <XAxis
          dataKey="label"
          tickLine={false}
          axisLine={false}
          tickMargin={10}
          tick={{ fill: 'var(--muted-foreground)', fontSize: 11 }}
        />
        <YAxis
          hide
          domain={[min - pad, max + pad]}
        />
        <RechartsTooltip
          cursor={{ stroke: 'var(--outline-variant)', strokeWidth: 1 }}
          content={<ChartTooltip />}
        />
        <Area
          type="monotone"
          dataKey="cents"
          stroke={stroke}
          strokeWidth={2}
          fill={`url(#${gradientId})`}
          activeDot={{ r: 4, strokeWidth: 2, stroke: 'var(--background)' }}
          dot={false}
        />
      </AreaChart>
      </ResponsiveContainer>
    </div>
  )
}

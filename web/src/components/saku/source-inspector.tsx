import { Link } from '@tanstack/react-router'
import { ExternalLink, Landmark, Pencil, PiggyBank } from 'lucide-react'
import { toast } from 'sonner'
import { useSaku } from '@/components/providers/saku-data-provider'
import { Button } from '@/components/ui/button'
import {
  assetKindLabel,
  assetKindLiquidity,
  assetMetaLabel,
  goalProgress,
} from '@/domain/portfolio'
import { Delta, Money } from './money'

export function SourceInspector({ id }: { id: string }) {
  const { portfolio, openInspector } = useSaku()
  const asset = portfolio.assets.find((item) => item.id === id)

  if (!asset) {
    return <p className="px-5 py-6 text-sm text-muted-foreground">This holding is no longer in your portfolio.</p>
  }

  const linkedGoals = portfolio.goals.filter((goal) =>
    goal.funding.some((funding) => funding.assetId === asset.id),
  )

  return (
    <div className="space-y-6 px-5 py-5">
      <div className="space-y-1.5">
        <div className="flex flex-wrap items-center gap-2">
          <span className="inline-flex items-center gap-1.5 rounded-full bg-surface-high px-2.5 py-1 text-[11px] font-medium text-muted-foreground">
            <Landmark className="size-3" aria-hidden="true" />
            {assetKindLabel(asset.kind)} · {assetKindLiquidity(asset.kind) === 'liquid' ? 'Liquid' : 'Illiquid'}
          </span>
          {asset.deltaLabel ? <Delta label={asset.deltaLabel} positive={asset.deltaPositive} /> : null}
        </div>
        <h2 className="font-display text-xl font-semibold tracking-tight">{asset.name}</h2>
        <Money cents={asset.amountCents} className="font-display text-3xl font-semibold" />
        <p className="text-sm text-muted-foreground">{assetMetaLabel(asset) || 'No institution recorded'}</p>
      </div>

      <dl className="grid grid-cols-[110px_1fr] gap-x-3 gap-y-3 rounded-2xl bg-surface-container px-4 py-3.5 text-sm">
        <dt className="text-xs text-muted-foreground">Type</dt>
        <dd>{assetKindLabel(asset.kind)}</dd>
        <dt className="text-xs text-muted-foreground">Institution</dt>
        <dd>{asset.institution || '—'}</dd>
        <dt className="text-xs text-muted-foreground">Account</dt>
        <dd className="font-mono text-xs">{asset.mask || 'Not linked'}</dd>
        <dt className="text-xs text-muted-foreground">Position</dt>
        <dd>{asset.amountCents < 0 ? 'Amount owed' : 'Balance held'}</dd>
      </dl>

      {linkedGoals.length > 0 ? (
        <div className="space-y-2">
          <p className="text-xs font-medium text-muted-foreground">Funding these goals</p>
          <div className="space-y-2">
            {linkedGoals.map((goal) => (
              <button
                key={goal.id}
                type="button"
                onClick={() => openInspector({ kind: 'goal', id: goal.id })}
                className="flex w-full items-center gap-3 rounded-2xl bg-surface-container px-4 py-3 text-left transition-colors hover:bg-surface-high"
              >
                <PiggyBank className="size-4 text-primary" aria-hidden="true" />
                <span className="min-w-0 flex-1">
                  <span className="block truncate text-sm font-medium">{goal.title}</span>
                  <span className="block text-xs text-muted-foreground">
                    {Math.round(goalProgress(goal) * 100)}% funded
                  </span>
                </span>
                <ExternalLink className="size-3.5 text-muted-foreground" aria-hidden="true" />
              </button>
            ))}
          </div>
        </div>
      ) : null}

      <div className="flex flex-wrap gap-2">
        <Button asChild size="sm" className="rounded-full">
          <Link to="/add/holding">
            <Pencil className="size-3.5" aria-hidden="true" /> Edit holding
          </Link>
        </Button>
        <Button
          size="sm"
          variant="secondary"
          className="rounded-full"
          onClick={() => toast.success('Balance updated', { description: `${asset.name} marked as reconciled today.` })}
        >
          Reconcile balance
        </Button>
      </div>
    </div>
  )
}

import { Link } from '@tanstack/react-router'
import { Copy, FileText, Pencil, Repeat2 } from 'lucide-react'
import { toast } from 'sonner'
import { useSaku } from '@/components/providers/saku-data-provider'
import { Button } from '@/components/ui/button'
import { Money } from './money'
import { StatusPill } from './status-pill'

const KIND_TONE = { expense: 'pending', income: 'positive', transfer: 'accent' } as const

export function TransactionInspector({ id }: { id: string }) {
  const { ledger } = useSaku()
  const row = ledger.transactions.find((item) => item.id === id)

  if (!row) {
    return <p className="px-5 py-6 text-sm text-muted-foreground">This transaction is no longer in the ledger.</p>
  }

  return (
    <div className="space-y-6 px-5 py-5">
      <div className="space-y-1.5">
        <div className="flex flex-wrap items-center gap-2">
          <StatusPill label={row.kind[0].toUpperCase() + row.kind.slice(1)} tone={KIND_TONE[row.kind]} />
          <span className="font-mono text-xs text-muted-foreground">{row.date.longLabel} · {row.time}</span>
        </div>
        <h2 className="font-display text-xl font-semibold tracking-tight">{row.merchant}</h2>
        <p className={row.amountCents > 0 ? 'text-positive' : 'text-foreground'}>
          <Money cents={row.amountCents} signed className="font-display text-3xl font-semibold" />
        </p>
      </div>

      <dl className="grid grid-cols-[110px_1fr] gap-x-3 gap-y-3 rounded-2xl bg-surface-container px-4 py-3.5 text-sm">
        <dt className="text-xs text-muted-foreground">Pocket</dt>
        <dd className="font-medium">{row.pocket}</dd>
        <dt className="text-xs text-muted-foreground">Account</dt>
        <dd>BCA Checking · ••••4821</dd>
        <dt className="text-xs text-muted-foreground">Reference</dt>
        <dd className="font-mono text-xs">SAKU-{row.id.toUpperCase()}</dd>
        {row.note ? (
          <>
            <dt className="text-xs text-muted-foreground">Note</dt>
            <dd>{row.note}</dd>
          </>
        ) : null}
      </dl>

      {row.proofs && row.proofs.length > 0 ? (
        <div className="space-y-2">
          <p className="text-xs font-medium text-muted-foreground">Attachments</p>
          <div className="flex flex-wrap gap-2">
            {row.proofs.map((proof) => (
              <Button
                key={proof}
                variant="secondary"
                size="sm"
                className="rounded-full"
                onClick={() => toast.info('Proof preview', { description: `${proof} · attached to ${row.merchant}` })}
              >
                <FileText className="size-3.5" aria-hidden="true" />
                {proof === 'receipt' ? 'receipt.jpg' : proof === 'invoice' ? 'invoice.pdf' : proof}
              </Button>
            ))}
          </div>
        </div>
      ) : null}

      <div className="flex flex-wrap gap-2">
        <Button asChild size="sm" className="rounded-full">
          <Link to="/add/expense">
            <Pencil className="size-3.5" aria-hidden="true" /> Edit record
          </Link>
        </Button>
        <Button
          size="sm"
          variant="secondary"
          className="rounded-full"
          onClick={() => toast.success('Rule drafted', { description: `Recurring rule for ${row.merchant} saved as a draft.` })}
        >
          <Repeat2 className="size-3.5" aria-hidden="true" /> Make recurring
        </Button>
        <Button
          size="sm"
          variant="ghost"
          className="rounded-full"
          onClick={async () => {
            try {
              await navigator.clipboard?.writeText(`${row.date.key},${row.merchant},${row.pocket},${(row.amountCents / 100).toFixed(2)}`)
              toast.success('Copied row as CSV')
            } catch {
              toast.error('Clipboard is not available in this browser')
            }
          }}
        >
          <Copy className="size-3.5" aria-hidden="true" /> Copy
        </Button>
      </div>
    </div>
  )
}

import { CalendarClock, Check, FileText, X } from 'lucide-react'
import { toast } from 'sonner'
import { useSaku } from '@/components/providers/saku-data-provider'
import { Button } from '@/components/ui/button'
import {
  commitmentDueSentence,
  commitmentIsOpen,
  commitmentKindLabel,
  commitmentState,
  repeatLabel,
} from '@/domain/commitment'
import { Money } from './money'
import { StatusPill } from './status-pill'

const STATE_TONE = {
  Due: 'pending',
  Overdue: 'negative',
  Paid: 'positive',
  Cancelled: 'neutral',
} as const

export function CommitmentInspector({ id }: { id: string }) {
  const { commitments, settleCommitment, cancelCommitment } = useSaku()
  const item = commitments.find(id)

  if (!item) {
    return <p className="px-5 py-6 text-sm text-muted-foreground">This commitment is no longer in the schedule.</p>
  }

  const state = commitmentState(item)
  const open = commitmentIsOpen(item)

  return (
    <div className="space-y-6 px-5 py-5">
      <div className="space-y-1.5">
        <div className="flex flex-wrap items-center gap-2">
          <StatusPill label={state} tone={STATE_TONE[state]} />
          <span className="font-mono text-xs text-muted-foreground">{item.dueDay.longLabel}</span>
        </div>
        <h2 className="font-display text-xl font-semibold tracking-tight">{item.title}</h2>
        {item.amountCents !== null ? (
          <Money cents={item.amountCents} className="font-display text-3xl font-semibold" />
        ) : (
          <p className="font-display text-2xl font-semibold text-muted-foreground">Amount TBD</p>
        )}
        <p className="text-sm text-muted-foreground">
          {commitmentKindLabel[item.kind]} · {commitmentDueSentence(item)}
        </p>
      </div>

      <dl className="grid grid-cols-[110px_1fr] gap-x-3 gap-y-3 rounded-2xl bg-surface-container px-4 py-3.5 text-sm">
        <dt className="text-xs text-muted-foreground">Repeats</dt>
        <dd>{repeatLabel[item.repeat]}</dd>
        <dt className="text-xs text-muted-foreground">Pocket</dt>
        <dd>{item.pocket}</dd>
        <dt className="text-xs text-muted-foreground">Due date</dt>
        <dd>{item.dueDay.longLabel}</dd>
        {item.status.kind === 'paid' ? (
          <>
            <dt className="text-xs text-muted-foreground">Settled by</dt>
            <dd className="font-mono text-xs">{item.status.transactionId ?? 'Manual mark as paid'}</dd>
          </>
        ) : null}
        {item.note ? (
          <>
            <dt className="text-xs text-muted-foreground">Note</dt>
            <dd>{item.note}</dd>
          </>
        ) : null}
      </dl>

      {item.proofs && item.proofs.length > 0 ? (
        <div className="space-y-2">
          <p className="text-xs font-medium text-muted-foreground">Attachments</p>
          <div className="flex flex-wrap gap-2">
            {item.proofs.map((proof) => (
              <Button key={proof} variant="secondary" size="sm" className="rounded-full">
                <FileText className="size-3.5" aria-hidden="true" /> {proof}
              </Button>
            ))}
          </div>
        </div>
      ) : null}

      {open ? (
        <div className="flex flex-wrap gap-2">
          <Button
            size="sm"
            className="rounded-full"
            onClick={() => {
              settleCommitment(item.id)
              toast.success('Marked as paid', { description: `${item.title} settled manually.` })
            }}
          >
            <Check className="size-3.5" aria-hidden="true" /> Mark as paid
          </Button>
          <Button
            size="sm"
            variant="secondary"
            className="rounded-full"
            onClick={() => toast.info('Reminder set', { description: `We will nudge you before ${item.title} is due.` })}
          >
            <CalendarClock className="size-3.5" aria-hidden="true" /> Remind me
          </Button>
          <Button
            size="sm"
            variant="ghost"
            className="rounded-full"
            onClick={() => {
              cancelCommitment(item.id)
              toast(`Cancelled ${item.title}`, { description: 'It stays in your history but is no longer owed.' })
            }}
          >
            <X className="size-3.5" aria-hidden="true" /> Cancel
          </Button>
        </div>
      ) : (
        <div className="rounded-2xl bg-surface-container px-4 py-3 text-sm text-muted-foreground">
          {state === 'Paid' ? 'This item is settled and no longer counted in upcoming totals.' : 'This item was cancelled.'}
        </div>
      )}
    </div>
  )
}

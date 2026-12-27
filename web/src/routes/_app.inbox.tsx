import * as React from 'react'
import { createFileRoute } from '@tanstack/react-router'
import {
  Check,
  Copy,
  FileText,
  Inbox as InboxIcon,
  Mail,
  Paperclip,
  Upload,
  X,
} from 'lucide-react'
import { toast } from 'sonner'
import { useSaku } from '@/components/providers/saku-data-provider'
import { Money } from '@/components/saku/money'
import { PageHeader } from '@/components/saku/page-header'
import { SectionCard } from '@/components/saku/section-card'
import { StatusPill } from '@/components/saku/status-pill'
import { Button } from '@/components/ui/button'
import { Progress } from '@/components/ui/progress'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { sampleToday } from '@/domain/date'
import {
  FORWARDING_ADDRESS,
  inboxKindLabel,
  inboxStatusLabel,
  pendingInboxCount,
  type InboxDraft,
  type InboxStatus,
} from '@/domain/inbox'
import { cn } from '@/lib/utils'

export const Route = createFileRoute('/_app/inbox')({ component: InboxPage })

const STATUS_TONE: Record<InboxStatus, 'pending' | 'positive' | 'neutral'> = {
  pending: 'pending',
  approved: 'positive',
  dismissed: 'neutral',
}

function InboxPage() {
  const { inbox, approveInbox, dismissInbox, addInboxDraft, addTransaction } = useSaku()
  const [filter, setFilter] = React.useState<'pending' | 'all'>('pending')
  const [selectedId, setSelectedId] = React.useState<string | null>(
    inbox.find((item) => item.status === 'pending')?.id ?? inbox[0]?.id ?? null,
  )
  const [dragging, setDragging] = React.useState(false)
  const fileInputRef = React.useRef<HTMLInputElement>(null)

  const pending = inbox.filter((item) => item.status === 'pending')
  const visible = filter === 'pending' ? pending : inbox
  const selected = inbox.find((item) => item.id === selectedId) ?? visible[0] ?? null

  const advance = (fromId: string) => {
    const remaining = inbox.filter((item) => item.status === 'pending' && item.id !== fromId)
    setSelectedId(remaining[0]?.id ?? inbox.find((item) => item.id !== fromId)?.id ?? null)
  }

  const approve = (item: InboxDraft) => {
    if (item.status !== 'pending') return
    approveInbox(item.id)
    if (item.amountCents !== null) {
      addTransaction({
        id: `inbox-${item.id}-${Date.now()}`,
        date: sampleToday,
        time: 'Now',
        merchant: item.merchant,
        pocket: item.suggestedPocket,
        kind: 'expense',
        amountCents: -item.amountCents,
        note: `Imported from Saku Inbox · ${item.proofLabel}`,
        proofs: [item.proofLabel],
      })
    }
    advance(item.id)
    toast.success('Imported to ledger', {
      description:
        item.amountCents === null
          ? `${item.merchant} note kept without an amount.`
          : `${item.merchant} added to ${item.suggestedPocket}.`,
    })
  }

  const dismiss = (item: InboxDraft) => {
    dismissInbox(item.id)
    advance(item.id)
    toast(`Dismissed ${item.merchant}`, { description: 'You can still find it under All.' })
  }

  const ingestFiles = (files: FileList | File[]) => {
    const list = Array.from(files)
    if (list.length === 0) return
    for (const file of list) {
      const base = file.name.replace(/\.[^.]+$/, '').replace(/[-_]+/g, ' ')
      const merchant = base.replace(/\b\w/g, (char) => char.toUpperCase()) || 'Uploaded receipt'
      addInboxDraft({
        id: `upload-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
        sender: 'Local upload',
        subject: file.name,
        receivedAt: 'Just now',
        kind: 'receipt',
        status: 'pending',
        merchant,
        amountCents: null,
        currency: 'USD',
        suggestedPocket: 'Groceries',
        dateLabel: sampleToday.longLabel,
        confidence: 0.42,
        note: 'Removed the amount because OCR is not available offline. Enter it after approving.',
        proofLabel: file.name,
      })
    }
    setFilter('pending')
    toast.success(list.length === 1 ? 'Receipt queued for review' : `${list.length} receipts queued for review`, {
      description: 'We created draft records from your uploads. Add amounts before approving if shown as TBD.',
    })
  }

  return (
    <div className="mx-auto max-w-[1440px] space-y-gutter">
      <PageHeader
        eyebrow="Review queue"
        title="Saku Inbox"
        description="Forward receipts, invoices and booking confirmations to Saku. Approve a draft to turn it into a ledger entry."
        actions={
          <>
            <StatusPill label={`${pendingInboxCount(inbox)} pending`} tone={pending.length > 0 ? 'pending' : 'positive'} />
            <Button className="rounded-full" onClick={() => fileInputRef.current?.click()}>
              <Upload className="size-4" aria-hidden="true" /> Upload receipt
            </Button>
            <input
              ref={fileInputRef}
              type="file"
              accept="image/*,application/pdf"
              multiple
              className="sr-only"
              aria-label="Upload receipt files"
              onChange={(event) => {
                if (event.target.files) ingestFiles(event.target.files)
                event.target.value = ''
              }}
            />
          </>
        }
      />

      <div className="grid gap-gutter xl:grid-cols-12">
        <SectionCard
          title="Forwarding address"
          description="Send receipts to this private address"
          className="xl:col-span-7"
        >
          <div className="flex flex-wrap items-center gap-2">
            <code className="min-w-0 flex-1 truncate rounded-2xl bg-surface-container px-4 py-3 font-mono text-sm">
              {FORWARDING_ADDRESS}
            </code>
            <Button
              variant="secondary"
              className="rounded-full"
              onClick={async () => {
                try {
                  await navigator.clipboard.writeText(FORWARDING_ADDRESS)
                  toast.success('Forwarding address copied')
                } catch {
                  toast.error('Clipboard is not available in this browser')
                }
              }}
            >
              <Copy className="size-4" aria-hidden="true" /> Copy
            </Button>
          </div>
          <p className="mt-3 text-xs text-muted-foreground">
            Saku reads the merchant, total and date, suggests a pocket from your history, and never auto-approves anything. You can turn forwarding off in Settings.
          </p>
        </SectionCard>

        <div
          className={cn(
            'flex flex-col items-center justify-center gap-2 rounded-3xl border border-dashed px-5 py-5 text-center transition-colors xl:col-span-5',
            dragging ? 'border-primary bg-saku-accent/10' : 'border-border bg-surface-low',
          )}
          onDragOver={(event) => {
            event.preventDefault()
            setDragging(true)
          }}
          onDragLeave={() => setDragging(false)}
          onDrop={(event) => {
            event.preventDefault()
            setDragging(false)
            ingestFiles(event.dataTransfer.files)
          }}
        >
          <Paperclip className="size-5 text-primary" aria-hidden="true" />
          <p className="text-sm font-medium">Drop a receipt or invoice here</p>
          <p className="text-[11px] text-muted-foreground">PNG, JPG or PDF · files stay on this device</p>
        </div>
      </div>

      <div className="grid gap-gutter xl:grid-cols-[minmax(0,1fr)_380px]">
        <SectionCard
          title="Review queue"
          description="Pick an item to preview its extracted fields"
          action={
            <Tabs value={filter} onValueChange={(value) => setFilter(value as typeof filter)}>
              <TabsList className="h-8 rounded-full bg-surface-container p-1">
                <TabsTrigger value="pending" className="rounded-full px-3 text-xs">
                  Needs review ({pending.length})
                </TabsTrigger>
                <TabsTrigger value="all" className="rounded-full px-3 text-xs">
                  All ({inbox.length})
                </TabsTrigger>
              </TabsList>
            </Tabs>
          }
          contentClassName="px-2"
        >
          {visible.length === 0 ? (
            <div className="flex flex-col items-center gap-2 py-12 text-center">
              <InboxIcon className="size-6 text-muted-foreground" aria-hidden="true" />
              <p className="text-sm font-medium">Inbox zero</p>
              <p className="text-xs text-muted-foreground">New receipts will appear here for review.</p>
            </div>
          ) : (
            <Table>
              <TableHeader>
                <TableRow className="border-border/60 hover:bg-transparent">
                  <TableHead className="pl-3 text-xs font-medium text-muted-foreground">From</TableHead>
                  <TableHead className="text-xs font-medium text-muted-foreground">Merchant</TableHead>
                  <TableHead className="text-xs font-medium text-muted-foreground">Suggested pocket</TableHead>
                  <TableHead className="text-right text-xs font-medium text-muted-foreground">Amount</TableHead>
                  <TableHead className="pr-3 text-right text-xs font-medium text-muted-foreground">Status</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {visible.map((item) => (
                  <TableRow
                    key={item.id}
                    tabIndex={0}
                    role="button"
                    onClick={() => setSelectedId(item.id)}
                    onKeyDown={(event) => {
                      if (event.key === 'Enter' || event.key === ' ') {
                        event.preventDefault()
                        setSelectedId(item.id)
                      }
                    }}
                    className={cn(
                      'cursor-pointer border-border/40',
                      selected?.id === item.id && 'bg-surface-container',
                    )}
                  >
                    <TableCell className="max-w-56 pl-3">
                      <span className="block truncate text-xs font-medium">{item.sender}</span>
                      <span className="block truncate text-[11px] text-muted-foreground">{item.subject}</span>
                    </TableCell>
                    <TableCell className="text-sm font-medium">{item.merchant}</TableCell>
                    <TableCell className="text-xs text-muted-foreground">{item.suggestedPocket}</TableCell>
                    <TableCell className="text-right font-mono text-xs tabular">
                      {item.amountCents === null ? (
                        <span className="text-muted-foreground">TBD</span>
                      ) : (
                        <Money cents={item.amountCents} />
                      )}
                    </TableCell>
                    <TableCell className="pr-3 text-right">
                      <StatusPill label={inboxStatusLabel[item.status]} tone={STATUS_TONE[item.status]} />
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </SectionCard>

        <aside>
          {selected ? (
            <SectionCard
              title="Draft review"
              description={`${inboxKindLabel[selected.kind]} · ${selected.receivedAt}`}
              action={<StatusPill label={inboxStatusLabel[selected.status]} tone={STATUS_TONE[selected.status]} />}
            >
              <div className="space-y-4">
                <div>
                  <p className="text-[11px] tracking-wide text-muted-foreground uppercase">Merchant</p>
                  <p className="font-display text-xl font-semibold tracking-tight">{selected.merchant}</p>
                  <p className="mt-0.5 text-xs text-muted-foreground">
                    {selected.dateLabel} · from {selected.sender}
                  </p>
                </div>

                <div className="grid grid-cols-2 gap-2 text-xs">
                  <div className="rounded-2xl bg-surface-container px-3 py-2.5">
                    <p className="text-[10px] tracking-wide text-muted-foreground uppercase">Amount</p>
                    <p className="mt-1 font-mono text-sm font-medium tabular">
                      {selected.amountCents === null ? 'TBD' : <Money cents={selected.amountCents} />}
                    </p>
                  </div>
                  <div className="rounded-2xl bg-surface-container px-3 py-2.5">
                    <p className="text-[10px] tracking-wide text-muted-foreground uppercase">Pocket</p>
                    <p className="mt-1 font-medium">{selected.suggestedPocket}</p>
                  </div>
                </div>

                <div className="space-y-1.5">
                  <div className="flex items-center justify-between text-[11px] text-muted-foreground">
                    <span>Extraction confidence</span>
                    <span className="font-mono">{Math.round(selected.confidence * 100)}%</span>
                  </div>
                  <Progress
                    value={Math.round(selected.confidence * 100)}
                    className="h-1.5 rounded-full"
                    aria-label="Extraction confidence"
                  />
                </div>

                <p className="rounded-2xl bg-surface-container px-3.5 py-3 text-xs leading-relaxed text-muted-foreground">
                  {selected.note}
                </p>

                <button
                  type="button"
                  onClick={() => toast.info('Proof preview', { description: `${selected.proofLabel} attached to ${selected.merchant}` })}
                  className="flex w-full items-center gap-2 rounded-2xl bg-surface-container px-3.5 py-2.5 text-left text-xs transition-colors hover:bg-surface-high"
                >
                  <FileText className="size-4 text-primary" aria-hidden="true" />
                  <span className="min-w-0 flex-1 truncate font-medium">{selected.proofLabel}</span>
                  <Paperclip className="size-3.5 text-muted-foreground" aria-hidden="true" />
                </button>

                {selected.status === 'pending' ? (
                  <div className="flex flex-wrap gap-2">
                    <Button size="sm" className="rounded-full" onClick={() => approve(selected)}>
                      <Check className="size-3.5" aria-hidden="true" /> Approve &amp; import
                    </Button>
                    <Button size="sm" variant="secondary" className="rounded-full" onClick={() => dismiss(selected)}>
                      <X className="size-3.5" aria-hidden="true" /> Dismiss
                    </Button>
                  </div>
                ) : (
                  <div className="flex items-center gap-2 rounded-2xl bg-surface-container px-3.5 py-3 text-xs text-muted-foreground">
                    <Mail className="size-4" aria-hidden="true" />
                    This draft is {inboxStatusLabel[selected.status].toLowerCase()} and no longer in the queue.
                  </div>
                )}
              </div>
            </SectionCard>
          ) : (
            <div className="rounded-3xl bg-surface-low px-5 py-10 text-center text-sm text-muted-foreground">
              Select an inbox item to review its extracted fields.
            </div>
          )}
        </aside>
      </div>
    </div>
  )
}

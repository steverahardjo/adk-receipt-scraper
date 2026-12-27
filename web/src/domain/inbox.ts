export type InboxKind = 'receipt' | 'invoice' | 'statement' | 'booking'
export type InboxStatus = 'pending' | 'approved' | 'dismissed'

export interface InboxDraft {
  id: string
  sender: string
  subject: string
  receivedAt: string
  kind: InboxKind
  status: InboxStatus
  merchant: string
  amountCents: number | null
  currency: string
  suggestedPocket: string
  dateLabel: string
  confidence: number
  note: string
  proofLabel: string
}

export const inboxKindLabel: Record<InboxKind, string> = {
  receipt: 'Receipt',
  invoice: 'Invoice',
  statement: 'Statement',
  booking: 'Booking',
}

export const inboxStatusLabel: Record<InboxStatus, string> = {
  pending: 'Needs review',
  approved: 'Approved',
  dismissed: 'Dismissed',
}

export const FORWARDING_ADDRESS = 'inbox-8f2a91c4@saku.mail'

export const sampleInbox: InboxDraft[] = [
  {
    id: 'i1', sender: 'billing@wholefoodsmarket.com', subject: 'Your Whole Foods receipt',
    receivedAt: 'Today, 09:42', kind: 'receipt', status: 'pending',
    merchant: 'Whole Foods Market', amountCents: 8_420, currency: 'USD', suggestedPocket: 'Groceries',
    dateLabel: 'Sun 13 Dec 2026', confidence: 0.96,
    note: 'Matches the Whole Foods charge in your ledger for $84.20.', proofLabel: 'receipt.pdf',
  },
  {
    id: 'i2', sender: 'no-reply@shell.co.id', subject: 'Fuel purchase confirmation',
    receivedAt: 'Today, 08:15', kind: 'receipt', status: 'pending',
    merchant: 'Shell Station', amountCents: 4_610, currency: 'USD', suggestedPocket: 'Transport',
    dateLabel: 'Fri 11 Dec 2026', confidence: 0.91,
    note: 'Pocket suggestion from your last three Shell transactions.', proofLabel: 'shell-receipt.jpg',
  },
  {
    id: 'i3', sender: 'reservations@hyatt.com', subject: 'Kyoto stay — balance due 5 Jan',
    receivedAt: 'Yesterday, 18:20', kind: 'booking', status: 'pending',
    merchant: 'Hotel Kyoto', amountCents: 32_000, currency: 'USD', suggestedPocket: 'Travel',
    dateLabel: 'Tue 5 Jan 2027', confidence: 0.88,
    note: 'Looks like the Hotel Kyoto commitment already in your schedule.', proofLabel: 'booking-confirmation.pdf',
  },
  {
    id: 'i4', sender: 'receipts@netflix.com', subject: 'Netflix monthly receipt',
    receivedAt: 'Sat 12 Dec, 20:02', kind: 'receipt', status: 'pending',
    merchant: 'Netflix', amountCents: 1_549, currency: 'USD', suggestedPocket: 'Subs',
    dateLabel: 'Sat 12 Dec 2026', confidence: 0.99,
    note: 'Recurring subscription — will also settle the December Netflix item.', proofLabel: 'netflix-receipt.pdf',
  },
  {
    id: 'i5', sender: 'statements@bca.co.id', subject: 'December account statement',
    receivedAt: 'Fri 11 Dec, 06:00', kind: 'statement', status: 'dismissed',
    merchant: 'BCA Checking', amountCents: null, currency: 'USD', suggestedPocket: 'Income',
    dateLabel: 'December 2026', confidence: 0.60,
    note: 'Statement summaries are not imported as individual transactions.',
    proofLabel: 'bca-statement.pdf',
  },
]

export function pendingInboxCount(items: InboxDraft[]): number {
  return items.filter((item) => item.status === 'pending').length
}

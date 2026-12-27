import * as React from 'react'
import { CommitmentLedger, sampleCommitments, type Commitment } from '@/domain/commitment'
import { sampleBudget, type BudgetPeriodId, type BudgetSnapshot } from '@/domain/budget'
import { sampleInbox, type InboxDraft } from '@/domain/inbox'
import { samplePortfolio, type Asset, type Goal, type PortfolioSnapshot } from '@/domain/portfolio'
import { TransactionLedger, sampleLedger, type Transaction } from '@/domain/transaction'

export type InspectorTarget =
  | { kind: 'transaction'; id: string }
  | { kind: 'commitment'; id: string }
  | { kind: 'source'; id: string }
  | { kind: 'goal'; id: string }
  | { kind: 'stats' }
  | { kind: 'upload'; id?: string }

interface SakuDataValue {
  ledger: TransactionLedger
  commitments: CommitmentLedger
  inbox: InboxDraft[]
  portfolio: PortfolioSnapshot
  budgets: Record<BudgetPeriodId, BudgetSnapshot>
  inspector: InspectorTarget | null
  paletteOpen: boolean
  shortcutSheetOpen: boolean
  createMenuOpen: boolean
  addTransaction: (transaction: Transaction) => void
  addCommitment: (commitment: Commitment) => void
  settleCommitment: (id: string, transactionId?: string | null) => void
  cancelCommitment: (id: string) => void
  approveInbox: (id: string) => void
  dismissInbox: (id: string) => void
  addInboxDraft: (draft: InboxDraft) => void
  addAsset: (asset: Asset) => void
  addGoal: (goal: Goal) => void
  updatePocketCap: (period: BudgetPeriodId, pocketId: string, capCents: number) => void
  openInspector: (target: InspectorTarget) => void
  closeInspector: () => void
  setPaletteOpen: (open: boolean) => void
  setShortcutSheetOpen: (open: boolean) => void
  setCreateMenuOpen: (open: boolean) => void
}

const SakuDataContext = React.createContext<SakuDataValue | null>(null)

export function SakuDataProvider({ children }: { children: React.ReactNode }) {
  const [ledger, setLedger] = React.useState<TransactionLedger>(sampleLedger)
  const [commitments, setCommitments] = React.useState<CommitmentLedger>(sampleCommitments)
  const [inbox, setInbox] = React.useState<InboxDraft[]>(sampleInbox)
  const [portfolio, setPortfolio] = React.useState<PortfolioSnapshot>(samplePortfolio)
  const [budgets, setBudgets] = React.useState<Record<BudgetPeriodId, BudgetSnapshot>>({
    december: sampleBudget('december'),
    november: sampleBudget('november'),
    q4: sampleBudget('q4'),
  })
  const [inspector, setInspector] = React.useState<InspectorTarget | null>(null)
  const [paletteOpen, setPaletteOpen] = React.useState(false)
  const [shortcutSheetOpen, setShortcutSheetOpen] = React.useState(false)
  const [createMenuOpen, setCreateMenuOpen] = React.useState(false)

  const value = React.useMemo<SakuDataValue>(
    () => ({
      ledger,
      commitments,
      inbox,
      portfolio,
      budgets,
      inspector,
      paletteOpen,
      shortcutSheetOpen,
      createMenuOpen,
      addTransaction: (transaction) => {
        setLedger((current) => new TransactionLedger([transaction, ...current.transactions]))
      },
      addCommitment: (commitment) => {
        setCommitments((current) => new CommitmentLedger([...current.commitments, commitment]))
      },
      settleCommitment: (id, transactionId = null) => {
        setCommitments((current) => current.settle(id, transactionId))
      },
      cancelCommitment: (id) => {
        setCommitments((current) => current.cancel(id))
      },
      approveInbox: (id) => {
        setInbox((current) =>
          current.map((item) => (item.id === id ? { ...item, status: 'approved' } : item)),
        )
      },
      dismissInbox: (id) => {
        setInbox((current) =>
          current.map((item) => (item.id === id ? { ...item, status: 'dismissed' } : item)),
        )
      },
      addInboxDraft: (draft) => setInbox((current) => [draft, ...current]),
      addAsset: (asset) => setPortfolio((current) => ({ ...current, assets: [...current.assets, asset] })),
      addGoal: (goal) => setPortfolio((current) => ({ ...current, goals: [...current.goals, goal] })),
      updatePocketCap: (period, pocketId, capCents) => {
        setBudgets((current) => ({
          ...current,
          [period]: {
            ...current[period],
            pockets: current[period].pockets.map((pocket) =>
              pocket.id === pocketId ? { ...pocket, capCents } : pocket,
            ),
          },
        }))
      },
      openInspector: (target) => setInspector(target),
      closeInspector: () => setInspector(null),
      setPaletteOpen,
      setShortcutSheetOpen,
      setCreateMenuOpen,
    }),
    [ledger, commitments, inbox, portfolio, budgets, inspector, paletteOpen, shortcutSheetOpen, createMenuOpen],
  )

  return <SakuDataContext.Provider value={value}>{children}</SakuDataContext.Provider>
}

export function useSaku(): SakuDataValue {
  const value = React.useContext(SakuDataContext)
  if (!value) throw new Error('useSaku must be used inside <SakuDataProvider>')
  return value
}

import { act, renderHook } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { SakuDataProvider, useSaku } from './saku-data-provider'

describe('SakuDataProvider', () => {
  it('mutates ledger, commitments and inbox through actions', () => {
    const wrapper = ({ children }: { children: React.ReactNode }) => (
      <SakuDataProvider>{children}</SakuDataProvider>
    )
    const { result } = renderHook(() => useSaku(), { wrapper })
    const initialRows = result.current.ledger.transactions.length
    act(() => {
      result.current.addTransaction({
        id: 'new-1', date: result.current.ledger.transactions[0].date, time: '12:00',
        merchant: 'Test Cafe', pocket: 'Dining', kind: 'expense', amountCents: -500,
      })
    })
    expect(result.current.ledger.transactions).toHaveLength(initialRows + 1)

    act(() => result.current.settleCommitment('c1', 't15'))
    expect(result.current.commitments.find('c1')?.status).toEqual({ kind: 'paid', transactionId: 't15' })

    act(() => result.current.dismissInbox('i1'))
    expect(result.current.inbox.find((item) => item.id === 'i1')?.status).toBe('dismissed')

    act(() => result.current.openInspector({ kind: 'transaction', id: 't01' }))
    expect(result.current.inspector).toEqual({ kind: 'transaction', id: 't01' })
  })
})

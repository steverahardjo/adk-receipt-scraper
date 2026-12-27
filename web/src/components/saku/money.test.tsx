import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { Delta, Money } from './money'

describe('Money', () => {
  it('renders grouped currency with tabular figures', () => {
    const { container } = render(<Money cents={221_000} />)
    expect(container.textContent).toBe('$2,210.00')
    expect(container.firstElementChild).toHaveClass('tabular')
  })

  it('signs positive figures when asked', () => {
    render(<Money cents={410} signed />)
    expect(screen.getByText('+$4.10')).toHaveClass('text-positive')
  })

  it('renders delta pills', () => {
    render(<Delta label="-3.2%" positive={false} />)
    expect(screen.getByText('-3.2%')).toHaveClass('text-negative')
  })
})

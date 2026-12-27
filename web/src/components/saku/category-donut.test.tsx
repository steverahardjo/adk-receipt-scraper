import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { CategoryDonut } from './category-donut'

describe('CategoryDonut', () => {
  it('renders a labelled chart and legend', () => {
    render(
      <CategoryDonut
        segments={[
          { label: 'Groceries', percent: 42 },
          { label: 'Dining', percent: 30 },
          { label: 'Transport', percent: 18 },
          { label: 'Subs', percent: 10 },
        ]}
        centerTitle="$2.2k"
        centerSubtitle="spent"
      />,
    )
    expect(screen.getByRole('img', { name: /Groceries 42%/ })).toBeInTheDocument()
    expect(screen.getByText('$2.2k')).toBeInTheDocument()
    expect(screen.getAllByText('30%').length).toBeGreaterThan(0)
  })
})

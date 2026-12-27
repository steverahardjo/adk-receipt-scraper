import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { sampleNetWorth } from '@/domain/networth'
import { NetWorthChart } from './net-worth-chart'

describe('NetWorthChart', () => {
  it('exposes a textual summary of the series', () => {
    render(<NetWorthChart points={sampleNetWorth.week} />)
    expect(
      screen.getByRole('img', { name: /net worth trend: \$42,440\.00 to \$42,850\.00/i }),
    ).toBeInTheDocument()
  })
})

import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { DesktopGate } from './desktop-gate'

describe('DesktopGate', () => {
  it('renders children at the desktop floor', () => {
    Object.defineProperty(window, 'innerWidth', { configurable: true, value: 1280 })
    Object.defineProperty(window, 'innerHeight', { configurable: true, value: 800 })
    render(
      <DesktopGate>
        <p>Workspace</p>
      </DesktopGate>,
    )
    expect(screen.getByText('Workspace')).toBeInTheDocument()
  })

  it('shows the desktop gate below the floor instead of a mobile layout', () => {
    Object.defineProperty(window, 'innerWidth', { configurable: true, value: 390 })
    Object.defineProperty(window, 'innerHeight', { configurable: true, value: 844 })
    render(
      <DesktopGate>
        <p>Phone layout must not render</p>
      </DesktopGate>,
    )
    expect(screen.getByText(/needs a desktop window/i)).toBeInTheDocument()
    expect(screen.queryByText('Phone layout must not render')).not.toBeInTheDocument()
  })
})

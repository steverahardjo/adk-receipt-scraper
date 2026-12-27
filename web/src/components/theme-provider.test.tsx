import { act, renderHook } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { ThemeProvider, usePreferences } from './theme-provider'

describe('ThemeProvider', () => {
  it('applies theme, colorway and density to the document', () => {
    window.localStorage.clear()
    const wrapper = ({ children }: { children: React.ReactNode }) => <ThemeProvider>{children}</ThemeProvider>
    const { result } = renderHook(() => usePreferences(), { wrapper })
    expect(result.current.resolvedTheme).toBe('dark')
    expect(document.documentElement.classList.contains('dark')).toBe(true)
    expect(document.documentElement.dataset.colorway).toBe('indigo')

    act(() => result.current.setColorway('emerald'))
    act(() => result.current.setDensity('compact'))
    expect(document.documentElement.dataset.colorway).toBe('emerald')
    expect(document.documentElement.dataset.density).toBe('compact')
  })
})

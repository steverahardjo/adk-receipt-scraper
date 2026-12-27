import { describe, expect, it } from 'vitest'
import { ONBOARDING_STEPS, onboardingNeighbours, onboardingStepBySlug } from './onboarding'
import { COLORWAYS, DEFAULT_PREFERENCES, SETTINGS_SECTIONS } from './preferences'

describe('preferences', () => {
  it('has three colorways and a complete settings index', () => {
    expect(COLORWAYS.map((item) => item.id)).toEqual(['indigo', 'vampire', 'emerald'])
    expect(DEFAULT_PREFERENCES.theme).toBe('dark')
    expect(SETTINGS_SECTIONS.length).toBe(14)
    expect(new Set(SETTINGS_SECTIONS.map((item) => item.id)).size).toBe(SETTINGS_SECTIONS.length)
  })
})

describe('onboarding', () => {
  it('is a seven-step sequence with neighbours', () => {
    expect(ONBOARDING_STEPS).toHaveLength(7)
    expect(onboardingStepBySlug('currency')?.id).toBe(2)
    expect(onboardingNeighbours(1)).toEqual({ previous: null, next: 2 })
    expect(onboardingNeighbours(7)).toEqual({ previous: 6, next: null })
  })
})

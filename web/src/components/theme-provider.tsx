import * as React from 'react'
import {
  COLORWAYS,
  DEFAULT_PREFERENCES,
  type ColorwayId,
  type Density,
  type Preferences,
  type ThemeMode,
} from '@/domain/preferences'

const STORAGE_KEY = 'saku-preferences'

interface PreferencesContextValue {
  preferences: Preferences
  resolvedTheme: 'dark' | 'light'
  update: (patch: Partial<Preferences>) => void
  setTheme: (theme: ThemeMode) => void
  setColorway: (colorway: ColorwayId) => void
  setDensity: (density: Density) => void
  reset: () => void
}

const PreferencesContext = React.createContext<PreferencesContextValue | null>(null)

function readStored(): Preferences {
  if (typeof window === 'undefined') return DEFAULT_PREFERENCES
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY)
    if (!raw) return DEFAULT_PREFERENCES
    const parsed = JSON.parse(raw) as Partial<Preferences>
    return { ...DEFAULT_PREFERENCES, ...parsed }
  } catch {
    return DEFAULT_PREFERENCES
  }
}

function systemPrefersDark(): boolean {
  if (typeof window === 'undefined' || !window.matchMedia) return true
  return window.matchMedia('(prefers-color-scheme: dark)').matches
}

function applyToDocument(preferences: Preferences, resolved: 'dark' | 'light') {
  const root = document.documentElement
  root.classList.toggle('dark', resolved === 'dark')
  root.style.colorScheme = resolved
  root.dataset.colorway = COLORWAYS.some((item) => item.id === preferences.colorway)
    ? preferences.colorway
    : 'indigo'
  root.dataset.density = preferences.density
  root.dataset.motion = preferences.reducedMotion ? 'reduced' : 'full'
}

export function ThemeProvider({ children }: { children: React.ReactNode }) {
  const [preferences, setPreferences] = React.useState<Preferences>(readStored)
  const [systemDark, setSystemDark] = React.useState(systemPrefersDark)

  const resolvedTheme: 'dark' | 'light' =
    preferences.theme === 'system' ? (systemDark ? 'dark' : 'light') : preferences.theme

  React.useEffect(() => {
    applyToDocument(preferences, resolvedTheme)
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(preferences))
    } catch {
      // Private browsing with storage disabled: keep in-memory preferences.
    }
  }, [preferences, resolvedTheme])

  React.useEffect(() => {
    const media = window.matchMedia('(prefers-color-scheme: dark)')
    const listener = (event: MediaQueryListEvent) => setSystemDark(event.matches)
    media.addEventListener('change', listener)
    return () => media.removeEventListener('change', listener)
  }, [])

  const value = React.useMemo<PreferencesContextValue>(
    () => ({
      preferences,
      resolvedTheme,
      update: (patch) => setPreferences((current) => ({ ...current, ...patch })),
      setTheme: (theme) => setPreferences((current) => ({ ...current, theme })),
      setColorway: (colorway) => setPreferences((current) => ({ ...current, colorway })),
      setDensity: (density) => setPreferences((current) => ({ ...current, density })),
      reset: () => setPreferences(DEFAULT_PREFERENCES),
    }),
    [preferences, resolvedTheme],
  )

  return <PreferencesContext.Provider value={value}>{children}</PreferencesContext.Provider>
}

export function usePreferences(): PreferencesContextValue {
  const value = React.useContext(PreferencesContext)
  if (!value) throw new Error('usePreferences must be used inside <ThemeProvider>')
  return value
}

/** Inline bootstrap so the first paint matches the stored theme before React hydrates. */
export const themeBootstrapScript = `(function(){try{var p=JSON.parse(localStorage.getItem('saku-preferences')||'{}');var m=p.theme||'dark';var dark=m==='dark'||(m==='system'&&(window.matchMedia?window.matchMedia('(prefers-color-scheme: dark)').matches:true));var r=document.documentElement;r.classList.toggle('dark',dark);r.style.colorScheme=dark?'dark':'light';r.dataset.colorway=p.colorway||'indigo';r.dataset.density=p.density||'comfortable';r.dataset.motion=p.reducedMotion?'reduced':'full';}catch(e){document.documentElement.classList.add('dark');}})();`

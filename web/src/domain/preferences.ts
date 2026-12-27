import type { CurrencyCode } from './money'

export type ThemeMode = 'dark' | 'light' | 'system'
export type ColorwayId = 'indigo' | 'vampire' | 'emerald'
export type Density = 'comfortable' | 'compact'
export type Language = 'en' | 'id' | 'es'

export interface ColorwayMeta {
  id: ColorwayId
  title: string
  vibe: string
  swatches: [string, string, string]
}

export const COLORWAYS: ColorwayMeta[] = [
  { id: 'indigo', title: 'Indigo', vibe: 'Obsidian calm', swatches: ['#121319', '#5E6AD2', '#34D399'] },
  { id: 'vampire', title: 'Vampire', vibe: 'Crimson on graphite', swatches: ['#1E2428', '#FF3E6D', '#50FA7B'] },
  { id: 'emerald', title: 'Emerald', vibe: 'Muted emerald on obsidian', swatches: ['#0B0D0F', '#3ECF8E', '#E2B714'] },
]

export const LANGUAGES: { id: Language; label: string; note: string }[] = [
  { id: 'en', label: 'English', note: 'Default' },
  { id: 'id', label: 'Bahasa Indonesia', note: 'Localized labels and dates' },
  { id: 'es', label: 'Español', note: 'Localized labels and dates' },
]

export interface Preferences {
  theme: ThemeMode
  colorway: ColorwayId
  density: Density
  language: Language
  currency: CurrencyCode
  sidebarCollapsed: boolean
  sidebarPinned: boolean
  defaultLanding: string
  reducedMotion: boolean
  weekStartsMonday: boolean
  showCents: boolean
  aiModel: string
  aiKeyPresent: boolean
  inboxForwardingEnabled: boolean
}

export const DEFAULT_PREFERENCES: Preferences = {
  theme: 'dark',
  colorway: 'indigo',
  density: 'comfortable',
  language: 'en',
  currency: 'USD',
  sidebarCollapsed: false,
  sidebarPinned: true,
  defaultLanding: '/home',
  reducedMotion: false,
  weekStartsMonday: true,
  showCents: true,
  aiModel: 'saku-balanced',
  aiKeyPresent: false,
  inboxForwardingEnabled: true,
}

export const SETTINGS_SECTIONS = [
  { id: 'profile', label: 'Profile', group: 'Account' },
  { id: 'security', label: 'Account & security', group: 'Account' },
  { id: 'sessions', label: 'Sessions', group: 'Account' },
  { id: 'passkeys', label: 'Passkeys', group: 'Account' },
  { id: 'appearance', label: 'Appearance', group: 'Preferences' },
  { id: 'desktop', label: 'Desktop preferences', group: 'Preferences' },
  { id: 'language', label: 'Language', group: 'Preferences' },
  { id: 'notifications', label: 'Notifications', group: 'Preferences' },
  { id: 'automation', label: 'Automation', group: 'Saku' },
  { id: 'inbox', label: 'Inbox', group: 'Saku' },
  { id: 'ai', label: 'Saku AI', group: 'Saku' },
  { id: 'rates', label: 'Rates & pricing', group: 'Saku' },
  { id: 'money', label: 'Money', group: 'Saku' },
  { id: 'about', label: 'About', group: 'Saku' },
] as const

export type SettingsSectionId = (typeof SETTINGS_SECTIONS)[number]['id']

export interface BrowserSession {
  id: string
  device: string
  browser: string
  location: string
  lastActive: string
  current: boolean
}

export const SAMPLE_SESSIONS: BrowserSession[] = [
  { id: 's1', device: 'MacBook Pro 14"', browser: 'Arc 1.92', location: 'Jakarta, ID', lastActive: 'Active now', current: true },
  { id: 's2', device: 'Pixel 9 Pro', browser: 'Saku Android', location: 'Jakarta, ID', lastActive: '2 hours ago', current: false },
  { id: 's3', device: 'iPad Air', browser: 'Safari 19', location: 'Bandung, ID', lastActive: '4 days ago', current: false },
]

export interface Passkey {
  id: string
  name: string
  createdAt: string
  lastUsed: string
}

export const SAMPLE_PASSKEYS: Passkey[] = [
  { id: 'p1', name: 'MacBook Touch ID', createdAt: '12 Oct 2026', lastUsed: 'Today, 08:12' },
  { id: 'p2', name: 'Pixel screen lock', createdAt: '3 Sep 2026', lastUsed: 'Yesterday, 21:40' },
]

export interface RateCard {
  id: string
  name: string
  price: string
  cadence: string
  description: string
  features: string[]
  current?: boolean
}

export const RATE_CARDS: RateCard[] = [
  {
    id: 'free', name: 'Saku Free', price: '$0', cadence: 'forever',
    description: 'Local-first budgeting and net worth tracking.',
    features: ['Unlimited pockets and budgets', '2 synced devices', 'CSV export'],
    current: true,
  },
  {
    id: 'plus', name: 'Saku Plus', price: '$6', cadence: 'per month',
    description: 'Everything in Free plus AI planning and unlimited history.',
    features: ['Saku AI planner', 'Unlimited synced devices', 'Inbox auto-review', 'Priority support'],
  },
  {
    id: 'household', name: 'Household', price: '$12', cadence: 'per month',
    description: 'Share pockets and goals with a partner.',
    features: ['5 members', 'Shared budgets and goals', 'Household inbox'],
  },
]

import { Bot, CircleDollarSign, CreditCard, FileBarChart, Home, Inbox, Landmark, PiggyBank, Receipt, Settings, Wallet } from 'lucide-react'
import type { LucideIcon } from 'lucide-react'

export interface NavItem {
  to: string
  label: string
  icon: LucideIcon
  shortcut?: string
  badge?: 'inbox'
}

export const PRIMARY_NAV: NavItem[] = [
  { to: '/home', label: 'Home', icon: Home, shortcut: 'G H' },
  { to: '/funds', label: 'Funds', icon: Landmark, shortcut: 'G F' },
  { to: '/expenses', label: 'Expenses', icon: Receipt, shortcut: 'G E' },
  { to: '/budgets', label: 'Budgets', icon: PiggyBank, shortcut: 'G B' },
  { to: '/ai', label: 'AI Plan', icon: Bot, shortcut: 'G A' },
]

export const SECONDARY_NAV: NavItem[] = [
  { to: '/inbox', label: 'Saku Inbox', icon: Inbox, shortcut: 'G I', badge: 'inbox' },
  { to: '/reports', label: 'Reports', icon: FileBarChart },
]

export interface CreateDestination {
  to: string
  label: string
  description: string
  icon: LucideIcon
  shortcut?: string
}

export const CREATE_DESTINATIONS: CreateDestination[] = [
  { to: '/add/expense', label: 'Add expense', description: 'Receipt or manual entry', icon: Receipt, shortcut: 'Ctrl N' },
  { to: '/add/bill', label: 'Add bill', description: 'One-off or repeating', icon: CircleDollarSign },
  { to: '/add/booking', label: 'Add booking', description: 'Flights, stays, events', icon: CreditCard },
  { to: '/add/holding', label: 'Add holding', description: 'Account, card or asset', icon: Wallet },
  { to: '/add/goal', label: 'Add goal', description: 'Target with a funding plan', icon: PiggyBank },
]

export const SETTINGS_NAV: NavItem = {
  to: '/settings',
  label: 'Settings',
  icon: Settings,
  shortcut: 'G S',
}

export function navItemForPath(pathname: string): { item: NavItem; breadcrumb: string } | null {
  if (pathname.startsWith('/expenses/scheduled')) {
    return { item: PRIMARY_NAV[2], breadcrumb: 'Expenses / Scheduled' }
  }
  const all = [...PRIMARY_NAV, ...SECONDARY_NAV, SETTINGS_NAV]
  const match = all.find((item) => pathname === item.to || pathname.startsWith(`${item.to}/`))
  if (!match) return null
  if (match.to === '/settings') {
    return { item: match, breadcrumb: 'Settings' }
  }
  return { item: match, breadcrumb: match.label }
}

export function isNavActive(pathname: string, to: string): boolean {
  if (to === '/home') return pathname === '/' || pathname === '/home'
  return pathname === to || pathname.startsWith(`${to}/`)
}

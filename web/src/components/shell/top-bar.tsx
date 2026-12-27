import { useRouterState } from '@tanstack/react-router'
import { Bell, Moon, Search, Sun } from 'lucide-react'
import { usePreferences } from '@/components/theme-provider'
import { useSaku } from '@/components/providers/saku-data-provider'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/tooltip'
import { navItemForPath } from '@/lib/navigation'
import { SETTINGS_SECTIONS } from '@/domain/preferences'

function humanize(segment: string): string {
  return segment
    .split('-')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ')
}

function crumbs(pathname: string): string[] {
  const nav = navItemForPath(pathname)
  if (!nav) return ['Saku']
  if (pathname.startsWith('/settings/')) {
    const section = pathname.split('/')[2] ?? ''
    const known = SETTINGS_SECTIONS.find((item) => item.id === section)
    return ['Settings', known?.label ?? humanize(section)]
  }
  if (pathname.startsWith('/expenses/scheduled')) return ['Expenses', 'Scheduled']
  if (pathname.startsWith('/add/')) return ['Create', humanize(pathname.split('/')[2] ?? '')]
  return [nav.breadcrumb]
}

export function TopBar() {
  const pathname = useRouterState({ select: (state) => state.location.pathname })
  const { paletteOpen, setPaletteOpen } = useSaku()
  const { resolvedTheme, setTheme } = usePreferences()
  const trail = crumbs(pathname)

  return (
    <header className="flex h-topbar shrink-0 items-center justify-between gap-4 border-b border-border/70 bg-background/90 px-6 backdrop-blur">
      <nav aria-label="Breadcrumb" className="flex min-w-0 items-center gap-2 text-sm">
        {trail.map((crumb, index) => (
          <span key={`${crumb}-${index}`} className="flex items-center gap-2">
            {index > 0 ? <span className="text-muted-foreground/50">/</span> : null}
            <span className={index === trail.length - 1 ? 'font-medium text-foreground' : 'text-muted-foreground'}>
              {crumb}
            </span>
          </span>
        ))}
      </nav>

      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={() => setPaletteOpen(!paletteOpen)}
          className="hidden h-9 w-64 items-center gap-2 rounded-full border border-border/70 bg-surface-low px-3 text-sm text-muted-foreground transition-colors hover:bg-surface-high focus-visible:ring-2 focus-visible:ring-ring md:flex"
          aria-label="Open command palette"
        >
          <Search className="size-4" aria-hidden="true" />
          <span className="flex-1 text-left">Search or jump to…</span>
          <kbd className="rounded-md bg-surface-high px-1.5 py-0.5 font-mono text-[10px]">⌘K</kbd>
        </button>
        <Tooltip>
          <TooltipTrigger asChild>
            <Button variant="ghost" size="icon" className="size-9 rounded-full md:hidden" onClick={() => setPaletteOpen(true)} aria-label="Search">
              <Search className="size-4" />
            </Button>
          </TooltipTrigger>
          <TooltipContent>Command palette · ⌘K</TooltipContent>
        </Tooltip>

        <Badge variant="secondary" className="hidden h-8 gap-1.5 rounded-full px-3 font-normal text-muted-foreground lg:inline-flex">
          <span className="size-1.5 rounded-full bg-positive" aria-hidden="true" />
          Synced
        </Badge>

        <Tooltip>
          <TooltipTrigger asChild>
            <Button variant="ghost" size="icon" className="size-9 rounded-full" aria-label="Notifications">
              <Bell className="size-4" />
            </Button>
          </TooltipTrigger>
          <TooltipContent>Notifications</TooltipContent>
        </Tooltip>

        <Tooltip>
          <TooltipTrigger asChild>
            <Button
              variant="ghost"
              size="icon"
              className="size-9 rounded-full"
              aria-label={resolvedTheme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'}
              onClick={() => setTheme(resolvedTheme === 'dark' ? 'light' : 'dark')}
            >
              {resolvedTheme === 'dark' ? <Sun className="size-4" /> : <Moon className="size-4" />}
            </Button>
          </TooltipTrigger>
          <TooltipContent>{resolvedTheme === 'dark' ? 'Light theme' : 'Dark theme'}</TooltipContent>
        </Tooltip>
      </div>
    </header>
  )
}

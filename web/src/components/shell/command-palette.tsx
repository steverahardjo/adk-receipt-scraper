import * as React from 'react'
import { useNavigate } from '@tanstack/react-router'
import { Plus, Search } from 'lucide-react'
import { toast } from 'sonner'
import { useSaku } from '@/components/providers/saku-data-provider'
import { usePreferences } from '@/components/theme-provider'
import {
  CommandDialog,
  CommandEmpty,
  CommandGroup,
  CommandInput,
  CommandItem,
  CommandList,
  CommandSeparator,
  CommandShortcut,
} from '@/components/ui/command'
import { formatMoney } from '@/domain/money'
import { COLORWAYS } from '@/domain/preferences'
import { CREATE_DESTINATIONS, PRIMARY_NAV, SECONDARY_NAV, SETTINGS_NAV } from '@/lib/navigation'

export function CommandPalette() {
  const navigate = useNavigate()
  const { paletteOpen, setPaletteOpen, ledger, openInspector } = useSaku()
  const { preferences, setTheme, setColorway, setDensity } = usePreferences()

  React.useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault()
        setPaletteOpen(!paletteOpen)
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [paletteOpen, setPaletteOpen])

  const closeAnd = (action: () => void) => {
    setPaletteOpen(false)
    action()
  }

  const recent = ledger.transactions.slice(0, 8)
  const pockets = [...new Set(ledger.transactions.map((row) => row.pocket))].sort()

  return (
    <CommandDialog
      open={paletteOpen}
      onOpenChange={setPaletteOpen}
      title="Command palette"
      description="Search or jump to a screen, transaction or action"
      className="max-w-xl rounded-3xl"
    >
      <CommandInput placeholder="Search screens, merchants, pockets or actions…" />
      <CommandList className="max-h-[420px]">
        <CommandEmpty>No results found.</CommandEmpty>
        <CommandGroup heading="Go to">
          {[...PRIMARY_NAV, ...SECONDARY_NAV, SETTINGS_NAV].map((item) => {
            const Icon = item.icon
            return (
              <CommandItem
                key={item.to}
                value={`${item.label} ${item.to}`}
                onSelect={() => closeAnd(() => navigate({ to: item.to }))}
              >
                <Icon className="size-4 text-muted-foreground" aria-hidden="true" />
                {item.label}
                {item.shortcut ? <CommandShortcut>{item.shortcut}</CommandShortcut> : null}
              </CommandItem>
            )
          })}
        </CommandGroup>
        <CommandSeparator />
        <CommandGroup heading="Create">
          {CREATE_DESTINATIONS.map((destination) => {
            const Icon = destination.icon
            return (
              <CommandItem
                key={destination.to}
                value={`create ${destination.label} ${destination.description}`}
                onSelect={() => closeAnd(() => navigate({ to: destination.to }))}
              >
                <Icon className="size-4 text-muted-foreground" aria-hidden="true" />
                {destination.label}
                <span className="ml-auto text-xs text-muted-foreground">{destination.description}</span>
              </CommandItem>
            )
          })}
        </CommandGroup>
        <CommandSeparator />
        <CommandGroup heading="Recent transactions">
          {recent.map((row) => (
            <CommandItem
              key={row.id}
              value={`${row.merchant} ${row.pocket} ${row.date.key} ${row.id}`}
              onSelect={() => closeAnd(() => openInspector({ kind: 'transaction', id: row.id }))}
            >
              <span className="flex size-6 items-center justify-center rounded-lg bg-surface-high text-[10px] font-medium">
                {row.merchant.slice(0, 1)}
              </span>
              <span className="truncate">{row.merchant}</span>
              <span className="text-xs text-muted-foreground">{row.pocket}</span>
              <span className="ml-auto font-mono text-xs tabular">{formatMoney(row.amountCents)}</span>
            </CommandItem>
          ))}
        </CommandGroup>
        <CommandSeparator />
        <CommandGroup heading="Pockets">
          {pockets.map((pocket) => (
            <CommandItem
              key={pocket}
              value={`pocket ${pocket}`}
              onSelect={() => closeAnd(() => navigate({ to: '/expenses', search: { pocket } }))}
            >
              <Search className="size-4 text-muted-foreground" aria-hidden="true" />
              {pocket}
            </CommandItem>
          ))}
        </CommandGroup>
        <CommandSeparator />
        <CommandGroup heading="Appearance">
          <CommandItem value="theme light" onSelect={() => closeAnd(() => setTheme('light'))}>
            Switch to light theme
          </CommandItem>
          <CommandItem value="theme dark" onSelect={() => closeAnd(() => setTheme('dark'))}>
            Switch to dark theme
          </CommandItem>
          {COLORWAYS.map((colorway) => (
            <CommandItem
              key={colorway.id}
              value={`colorway ${colorway.title} ${colorway.vibe}`}
              onSelect={() => closeAnd(() => setColorway(colorway.id))}
            >
              {colorway.title}
              <span className="ml-auto text-xs text-muted-foreground">{colorway.vibe}</span>
            </CommandItem>
          ))}
          <CommandItem
            value="density toggle compact comfortable"
            onSelect={() =>
              closeAnd(() => {
                setDensity(preferences.density === 'compact' ? 'comfortable' : 'compact')
              })
            }
          >
            Toggle compact density
          </CommandItem>
          <CommandItem
            value="quick add expense"
            onSelect={() =>
              closeAnd(() => {
                navigate({ to: '/add/expense' })
                toast.info('Add expense', { description: 'Drop a receipt or type the figures.' })
              })
            }
          >
            <Plus className="size-4 text-muted-foreground" aria-hidden="true" />
            Quick add expense
          </CommandItem>
        </CommandGroup>
      </CommandList>
    </CommandDialog>
  )
}

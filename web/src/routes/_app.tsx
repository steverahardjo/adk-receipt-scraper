import * as React from 'react'
import { Outlet, createFileRoute } from '@tanstack/react-router'
import { SakuDataProvider } from '@/components/providers/saku-data-provider'
import { ThemeProvider } from '@/components/theme-provider'
import { AppSidebar } from '@/components/shell/app-sidebar'
import { CommandPalette } from '@/components/shell/command-palette'
import { InspectorPane } from '@/components/shell/inspector-pane'
import { ShortcutSheet } from '@/components/shell/shortcut-sheet'
import { SakuToaster } from '@/components/shell/toaster'
import { TopBar } from '@/components/shell/top-bar'
import { useGlobalShortcuts } from '@/components/shell/use-global-shortcuts'
import { DesktopGate, useDesktopViewport } from '@/components/saku/desktop-gate'
import { TooltipProvider } from '@/components/ui/tooltip'

function AppShell() {
  const viewport = useDesktopViewport()
  const [collapsed, setCollapsed] = React.useState(false)
  useGlobalShortcuts()

  React.useEffect(() => {
    if (viewport.isFloor) setCollapsed(true)
    if (viewport.isWide) setCollapsed(false)
  }, [viewport.isFloor, viewport.isWide])

  return (
    <div className="flex h-screen overflow-hidden bg-background text-foreground">
      <AppSidebar collapsed={collapsed} onToggleCollapsed={() => setCollapsed((value) => !value)} />
      <div className="flex min-w-0 flex-1 flex-col">
        <TopBar />
        <div className="flex min-h-0 flex-1">
          <main
            id="main-content"
            className="scrollbar-thin min-w-0 flex-1 overflow-y-auto px-page py-6"
          >
            <Outlet />
          </main>
          <InspectorPane />
        </div>
      </div>
      <CommandPalette />
      <ShortcutSheet />
      <SakuToaster />
    </div>
  )
}

function AppLayout() {
  return (
    <ThemeProvider>
      <TooltipProvider delayDuration={200}>
        <SakuDataProvider>
          <DesktopGate>
            <AppShell />
          </DesktopGate>
        </SakuDataProvider>
      </TooltipProvider>
    </ThemeProvider>
  )
}

export const Route = createFileRoute('/_app')({ component: AppLayout })

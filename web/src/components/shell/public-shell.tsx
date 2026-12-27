import type { ReactNode } from 'react'
import { ThemeProvider } from '@/components/theme-provider'
import { SakuToaster } from '@/components/shell/toaster'
import { DesktopGate } from '@/components/saku/desktop-gate'
import { TooltipProvider } from '@/components/ui/tooltip'

/** Chrome-free wrapper for auth, welcome-back and onboarding screens. */
export function PublicShell({ children }: { children: ReactNode }) {
  return (
    <ThemeProvider>
      <TooltipProvider delayDuration={200}>
        <DesktopGate>
          {children}
          <SakuToaster />
        </DesktopGate>
      </TooltipProvider>
    </ThemeProvider>
  )
}

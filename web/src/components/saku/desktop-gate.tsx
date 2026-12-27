import * as React from 'react'
import { Monitor, Smartphone } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { SakuLogoMark } from './logo'

export const DESKTOP_MIN_WIDTH = 1024
export const DESKTOP_MIN_HEIGHT = 640

export interface Viewport {
  width: number
  height: number
  isDesktop: boolean
  isFloor: boolean
  isWide: boolean
}

function measure(): Viewport {
  if (typeof window === 'undefined') {
    return { width: 1280, height: 800, isDesktop: true, isFloor: false, isWide: false }
  }
  const width = window.innerWidth
  const height = window.innerHeight
  return {
    width,
    height,
    isDesktop: width >= DESKTOP_MIN_WIDTH && height >= DESKTOP_MIN_HEIGHT,
    isFloor: width >= DESKTOP_MIN_WIDTH && width < 1200,
    isWide: width >= 1440,
  }
}

export function useDesktopViewport(): Viewport {
  const [viewport, setViewport] = React.useState<Viewport>(measure)
  React.useEffect(() => {
    const onResize = () => setViewport(measure())
    onResize()
    window.addEventListener('resize', onResize)
    return () => window.removeEventListener('resize', onResize)
  }, [])
  return viewport
}

/** Strict desktop-only gate: below the floor the browser never renders the app. */
export function DesktopGate({ children }: { children: React.ReactNode }) {
  const viewport = useDesktopViewport()
  if (viewport.isDesktop) return <>{children}</>

  return (
    <main className="flex min-h-screen items-center justify-center bg-background p-6 text-foreground">
      <div className="flex w-full max-w-md flex-col items-center gap-5 rounded-3xl bg-surface-low px-8 py-10 text-center">
        <SakuLogoMark className="size-12" />
        <div className="space-y-2">
          <h1 className="font-display text-2xl font-semibold">Saku for web needs a desktop window</h1>
          <p className="text-sm text-muted-foreground">
            This is a desktop-only workspace built for pointer and keyboard. Widen your browser to at
            least {DESKTOP_MIN_WIDTH} × {DESKTOP_MIN_HEIGHT} to continue, or use Saku on Android or iOS.
          </p>
        </div>
        <div className="flex w-full items-center justify-between rounded-2xl bg-surface-container px-4 py-3 font-mono text-xs text-muted-foreground">
          <span className="inline-flex items-center gap-2">
            <Monitor className="size-4" aria-hidden="true" /> {viewport.width} × {viewport.height}
          </span>
          <span>Minimum {DESKTOP_MIN_WIDTH} × {DESKTOP_MIN_HEIGHT}</span>
        </div>
        <div className="flex flex-wrap justify-center gap-2">
          <Button variant="secondary" onClick={() => window.location.reload()}>
            Check again
          </Button>
          <Button asChild>
            <a href="https://saku.app/download" target="_blank" rel="noreferrer">
              <Smartphone className="size-4" aria-hidden="true" />
              Get the mobile app
            </a>
          </Button>
        </div>
      </div>
    </main>
  )
}

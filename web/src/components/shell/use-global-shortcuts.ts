import * as React from 'react'
import { useNavigate } from '@tanstack/react-router'
import { useSaku } from '@/components/providers/saku-data-provider'

const GO_TARGETS: Record<string, string> = {
  h: '/home',
  f: '/funds',
  e: '/expenses',
  b: '/budgets',
  a: '/ai',
  i: '/inbox',
  s: '/settings',
}

function isTypingTarget(target: EventTarget | null): boolean {
  if (!(target instanceof HTMLElement)) return false
  if (target.isContentEditable) return true
  const tag = target.tagName
  return tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT'
}

/** Registers the desktop shortcut map once for the whole app shell. */
export function useGlobalShortcuts() {
  const navigate = useNavigate()
  const { closeInspector, setShortcutSheetOpen, setCreateMenuOpen } = useSaku()
  const pendingGo = React.useRef<number | null>(null)

  React.useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      const mod = event.metaKey || event.ctrlKey
      const key = event.key.toLowerCase()

      if (mod && key === 'n') {
        event.preventDefault()
        setCreateMenuOpen(false)
        navigate({ to: '/add/expense' })
        return
      }

      if (isTypingTarget(event.target)) {
        if (event.key === 'Escape') closeInspector()
        return
      }

      if (mod && event.key === 'Enter') {
        window.dispatchEvent(new CustomEvent('saku:save-form'))
        return
      }

      if (pendingGo.current !== null && key.length === 1) {
        window.clearTimeout(pendingGo.current)
        pendingGo.current = null
        const destination = GO_TARGETS[key]
        if (destination) {
          event.preventDefault()
          navigate({ to: destination })
          return
        }
      }

      if (key === 'g' && !mod) {
        pendingGo.current = window.setTimeout(() => {
          pendingGo.current = null
        }, 900)
        return
      }

      if (key === '?') {
        event.preventDefault()
        setShortcutSheetOpen(true)
        return
      }

      if (event.key === 'Escape') {
        setCreateMenuOpen(false)
        closeInspector()
        return
      }

      if (event.key === '/') {
        const search = document.querySelector<HTMLInputElement>('[data-page-search]')
        if (search) {
          event.preventDefault()
          search.focus()
          search.select()
        }
        return
      }

      if (event.key === '[' || event.key === ']') {
        event.preventDefault()
        window.dispatchEvent(
          new CustomEvent('saku:period-step', { detail: event.key === '[' ? -1 : 1 }),
        )
        return
      }

      if (key === 'j' || event.key === 'ArrowDown') {
        window.dispatchEvent(new CustomEvent('saku:row-nav', { detail: 1 }))
        return
      }

      if (key === 'k' || event.key === 'ArrowUp') {
        window.dispatchEvent(new CustomEvent('saku:row-nav', { detail: -1 }))
        return
      }

      if (event.key === 'Enter') {
        window.dispatchEvent(new CustomEvent('saku:row-open'))
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => {
      window.removeEventListener('keydown', onKeyDown)
      if (pendingGo.current !== null) window.clearTimeout(pendingGo.current)
    }
  }, [closeInspector, navigate, setCreateMenuOpen, setShortcutSheetOpen])
}

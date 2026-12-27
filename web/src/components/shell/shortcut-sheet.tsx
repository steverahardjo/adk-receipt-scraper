import { useSaku } from '@/components/providers/saku-data-provider'
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { SHORTCUT_GROUPS } from '@/lib/shortcuts'

export function ShortcutSheet() {
  const { shortcutSheetOpen, setShortcutSheetOpen } = useSaku()
  return (
    <Dialog open={shortcutSheetOpen} onOpenChange={setShortcutSheetOpen}>
      <DialogContent className="max-h-[80vh] max-w-2xl overflow-y-auto rounded-3xl">
        <DialogHeader>
          <DialogTitle className="font-display text-xl">Keyboard shortcuts</DialogTitle>
          <DialogDescription>
            Saku for desktop is built for keyboard and pointer. Press <kbd className="rounded bg-surface-high px-1.5 py-0.5 font-mono text-[10px]">?</kbd> anytime.
          </DialogDescription>
        </DialogHeader>
        <div className="grid gap-6 sm:grid-cols-2">
          {SHORTCUT_GROUPS.map((group) => (
            <section key={group.title} className="space-y-2.5">
              <h3 className="text-xs font-medium tracking-wide text-muted-foreground uppercase">{group.title}</h3>
              <ul className="space-y-2">
                {group.items.map((item) => (
                  <li key={item.label} className="flex items-center justify-between gap-3 text-sm">
                    <span>{item.label}</span>
                    <span className="flex shrink-0 items-center gap-1">
                      {item.keys.map((key, index) => (
                        <kbd
                          key={`${key}-${index}`}
                          className="rounded-lg border border-border/70 bg-surface-container px-2 py-0.5 font-mono text-[11px] text-foreground"
                        >
                          {key}
                        </kbd>
                      ))}
                    </span>
                  </li>
                ))}
              </ul>
            </section>
          ))}
        </div>
      </DialogContent>
    </Dialog>
  )
}

import { Link, Outlet, createFileRoute, useRouterState } from '@tanstack/react-router'
import { PageHeader } from '@/components/saku/page-header'
import { SETTINGS_SECTIONS, type SettingsSectionId } from '@/domain/preferences'
import { cn } from '@/lib/utils'

export const Route = createFileRoute('/_app/settings')({ component: SettingsLayout })

const GROUPS = ['Account', 'Preferences', 'Saku'] as const

function SettingsLayout() {
  const pathname = useRouterState({ select: (state) => state.location.pathname })
  const active = pathname.split('/')[2] ?? 'profile'

  return (
    <div className="mx-auto max-w-[1180px] space-y-gutter">
      <PageHeader
        eyebrow="Workspace"
        title="Settings"
        description="Account security, desktop preferences, AI access and plan details."
      />
      <div className="grid gap-gutter lg:grid-cols-[230px_minmax(0,1fr)]">
        <nav aria-label="Settings sections" className="h-fit rounded-3xl bg-surface-low p-3 lg:sticky lg:top-0">
          {GROUPS.map((group) => (
            <div key={group} className="mb-3 last:mb-0">
              <p className="px-3 pt-1 pb-1.5 text-[10px] font-medium tracking-[0.14em] text-muted-foreground uppercase">
                {group}
              </p>
              <ul className="space-y-0.5">
                {SETTINGS_SECTIONS.filter((section) => section.group === group).map((section) => (
                  <li key={section.id}>
                    <Link
                      to="/settings/$section"
                      params={{ section: section.id }}
                      aria-current={active === section.id ? 'page' : undefined}
                      className={cn(
                        'block rounded-xl px-3 py-2 text-sm transition-colors',
                        active === section.id
                          ? 'bg-saku-accent/20 font-medium text-primary'
                          : 'text-muted-foreground hover:bg-surface-container hover:text-foreground',
                      )}
                    >
                      {section.label}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </nav>
        <div className="min-w-0">
          <Outlet />
        </div>
      </div>
    </div>
  )
}

export function isSettingsSection(value: string): value is SettingsSectionId {
  return SETTINGS_SECTIONS.some((section) => section.id === value)
}

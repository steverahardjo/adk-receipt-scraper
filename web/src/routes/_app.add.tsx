import { Link, Outlet, createFileRoute, useRouterState } from '@tanstack/react-router'
import { PageHeader } from '@/components/saku/page-header'
import { CREATE_DESTINATIONS } from '@/lib/navigation'
import { cn } from '@/lib/utils'

export const Route = createFileRoute('/_app/add')({ component: AddLayout })

function AddLayout() {
  const pathname = useRouterState({ select: (state) => state.location.pathname })

  return (
    <div className="mx-auto max-w-[1080px] space-y-gutter">
      <PageHeader
        eyebrow="Create"
        title="Add a record"
        description="Log an expense, schedule a bill or booking, or add a holding or goal. Everything validates before it touches your ledger."
      />
      <nav aria-label="Create record type" className="flex flex-wrap gap-1.5 rounded-full bg-surface-low p-1.5">
        {CREATE_DESTINATIONS.map((destination) => {
          const Icon = destination.icon
          const active = pathname === destination.to
          return (
            <Link
              key={destination.to}
              to={destination.to}
              aria-current={active ? 'page' : undefined}
              className={cn(
                'inline-flex items-center gap-2 rounded-full px-3.5 py-2 text-xs font-medium transition-colors',
                active
                  ? 'bg-saku-accent text-saku-on-accent'
                  : 'text-muted-foreground hover:bg-surface-container hover:text-foreground',
              )}
            >
              <Icon className="size-3.5" aria-hidden="true" />
              {destination.label}
            </Link>
          )
        })}
      </nav>
      <Outlet />
    </div>
  )
}

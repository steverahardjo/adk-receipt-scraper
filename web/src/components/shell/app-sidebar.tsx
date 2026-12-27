import { Link, useRouterState } from '@tanstack/react-router'
import {
  ChevronsLeft,
  ChevronsRight,
  LogOut,
  Plus,
  Settings,
  UserRound,
} from 'lucide-react'
import { SakuLogoMark, SakuWordmark } from '@/components/saku/logo'
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/tooltip'
import { useSaku } from '@/components/providers/saku-data-provider'
import { pendingInboxCount } from '@/domain/inbox'
import {
  CREATE_DESTINATIONS,
  PRIMARY_NAV,
  SECONDARY_NAV,
  SETTINGS_NAV,
  isNavActive,
  type NavItem,
} from '@/lib/navigation'
import { cn } from '@/lib/utils'

interface AppSidebarProps {
  collapsed: boolean
  onToggleCollapsed: () => void
}

function SidebarLink({ item, collapsed, badge }: { item: NavItem; collapsed: boolean; badge?: number }) {
  const pathname = useRouterState({ select: (state) => state.location.pathname })
  const active = isNavActive(pathname, item.to)
  const Icon = item.icon
  const link = (
    <Link
      to={item.to}
      aria-current={active ? 'page' : undefined}
      aria-label={collapsed ? item.label : undefined}
      className={cn(
        'group flex h-10 items-center gap-3 rounded-full px-3 text-sm font-medium transition-colors',
        'hover:bg-sidebar-accent/60 focus-visible:ring-2 focus-visible:ring-sidebar-ring',
        active
          ? 'bg-saku-accent/20 text-primary'
          : 'text-sidebar-foreground/75 hover:text-sidebar-foreground',
        collapsed && 'justify-center px-0',
      )}
    >
      <Icon className="size-[18px] shrink-0" aria-hidden="true" />
      {!collapsed ? (
        <>
          <span className="flex-1 truncate">{item.label}</span>
          {badge && badge > 0 ? (
            <span className="rounded-full bg-saku-accent px-1.5 py-0.5 font-mono text-[10px] leading-none text-saku-on-accent">
              {badge}
            </span>
          ) : item.shortcut ? (
            <span className="font-mono text-[10px] text-muted-foreground opacity-0 transition-opacity group-hover:opacity-100">
              {item.shortcut}
            </span>
          ) : null}
        </>
      ) : badge && badge > 0 ? (
        <span className="absolute top-2 right-2 size-2 rounded-full bg-saku-accent" aria-hidden="true" />
      ) : null}
    </Link>
 )
  if (!collapsed) return link
  return (
    <Tooltip>
      <TooltipTrigger asChild>{link}</TooltipTrigger>
      <TooltipContent side="right" sideOffset={8}>
        {item.label}
        {item.shortcut ? <span className="ml-2 font-mono text-[10px] opacity-70">{item.shortcut}</span> : null}
      </TooltipContent>
    </Tooltip>
  )
}

export function AppSidebar({ collapsed, onToggleCollapsed }: AppSidebarProps) {
  const { inbox } = useSaku()
  const pending = pendingInboxCount(inbox)

  return (
    <aside
      className={cn(
        'flex h-full shrink-0 flex-col border-r border-sidebar-border bg-sidebar transition-[width] duration-150',
        collapsed ? 'w-sidebar-rail' : 'w-sidebar',
      )}
      aria-label="Primary navigation"
    >
      <div className={cn('flex h-topbar items-center px-4', collapsed && 'justify-center px-0')}>
        {collapsed ? (
          <SakuLogoMark className="size-8" />
        ) : (
          <Link to="/home" aria-label="Saku home" className="rounded-lg focus-visible:ring-2 focus-visible:ring-sidebar-ring">
            <SakuWordmark />
          </Link>
        )}
      </div>

      <div className={cn('px-3 pt-2 pb-3', collapsed && 'px-2')}>
        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            {collapsed ? (
              <Tooltip>
                <TooltipTrigger asChild>
                  <Button size="icon" aria-label="Add record" className="mx-auto size-10 rounded-full">
                    <Plus className="size-4" aria-hidden="true" />
                  </Button>
                </TooltipTrigger>
                <TooltipContent side="right" sideOffset={8}>Add record · Ctrl+N</TooltipContent>
              </Tooltip>
            ) : (
              <Button className="h-10 w-full justify-start gap-2 rounded-full px-4 shadow-none">
                <Plus className="size-4" aria-hidden="true" />
                Add record
                <span className="ml-auto rounded-md bg-black/15 px-1.5 py-0.5 font-mono text-[10px] font-normal opacity-80">
                  ⌘N
                </span>
              </Button>
            )}
          </DropdownMenuTrigger>
          <DropdownMenuContent align="start" sideOffset={8} className="w-64 rounded-2xl p-1.5">
            <DropdownMenuLabel className="text-xs text-muted-foreground">Create</DropdownMenuLabel>
            {CREATE_DESTINATIONS.map((destination) => {
              const Icon = destination.icon
              return (
                <DropdownMenuItem key={destination.to} asChild className="rounded-xl px-2 py-2">
                  <Link to={destination.to}>
                    <Icon className="size-4 text-muted-foreground" aria-hidden="true" />
                    <div className="min-w-0 flex-1">
                      <div className="text-sm font-medium">{destination.label}</div>
                      <div className="truncate text-xs text-muted-foreground">{destination.description}</div>
                    </div>
                    {destination.shortcut ? (
                      <span className="font-mono text-[10px] text-muted-foreground">{destination.shortcut}</span>
                    ) : null}
                  </Link>
                </DropdownMenuItem>
              )
            })}
          </DropdownMenuContent>
        </DropdownMenu>
      </div>

      <nav className="flex-1 space-y-1 overflow-y-auto px-3 pb-3">
        {!collapsed ? (
          <p className="px-3 pt-2 pb-1 text-[10px] font-medium tracking-[0.14em] text-muted-foreground uppercase">
            Workspace
          </p>
        ) : null}
        {PRIMARY_NAV.map((item) => (
          <div key={item.to} className="relative">
            <SidebarLink item={item} collapsed={collapsed} />
          </div>
        ))}
        <div className="my-3 border-t border-sidebar-border/70" />
        {!collapsed ? (
          <p className="px-3 pb-1 text-[10px] font-medium tracking-[0.14em] text-muted-foreground uppercase">
            Review
          </p>
        ) : null}
        {SECONDARY_NAV.map((item) => (
          <div key={item.to} className="relative">
            <SidebarLink item={item} collapsed={collapsed} badge={item.badge === 'inbox' ? pending : undefined} />
          </div>
        ))}
      </nav>

      <div className={cn('space-y-1 border-t border-sidebar-border/70 px-3 py-3', collapsed && 'px-2')}>
        <div className="relative">
          <SidebarLink item={SETTINGS_NAV} collapsed={collapsed} />
        </div>

        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <button
              type="button"
              className={cn(
                'flex w-full items-center gap-3 rounded-full p-2 text-left text-sm transition-colors hover:bg-sidebar-accent/60 focus-visible:ring-2 focus-visible:ring-sidebar-ring',
                collapsed && 'justify-center',
              )}
              aria-label={collapsed ? 'Account menu' : undefined}
            >
              <Avatar className="size-8 shrink-0">
                <AvatarImage src="" alt="" />
                <AvatarFallback className="bg-saku-accent/20 font-display text-xs text-primary">AR</AvatarFallback>
              </Avatar>
              {!collapsed ? (
                <div className="min-w-0 flex-1">
                  <div className="truncate text-sm font-medium">Arka Pratama</div>
                  <div className="truncate text-[11px] text-muted-foreground">arka@example.com</div>
                </div>
              ) : null}
            </button>
          </DropdownMenuTrigger>
          <DropdownMenuContent side="top" align="start" sideOffset={8} className="w-56 rounded-2xl p-1.5">
            <DropdownMenuLabel className="flex items-center gap-2 text-xs text-muted-foreground">
              <UserRound className="size-3.5" aria-hidden="true" /> Personal workspace
            </DropdownMenuLabel>
            <DropdownMenuSeparator />
            <DropdownMenuItem asChild className="rounded-xl">
              <Link to="/settings/$section" params={{ section: 'profile' }}>
                <Settings className="size-4" aria-hidden="true" /> Settings
              </Link>
            </DropdownMenuItem>
            <DropdownMenuItem asChild className="rounded-xl">
              <Link to="/auth">
                <LogOut className="size-4" aria-hidden="true" /> Sign out
              </Link>
            </DropdownMenuItem>
          </DropdownMenuContent>
        </DropdownMenu>

        <Tooltip>
          <TooltipTrigger asChild>
            <Button
              variant="ghost"
              size="sm"
              onClick={onToggleCollapsed}
              aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
              className={cn('w-full justify-start gap-2 rounded-full text-xs text-muted-foreground', collapsed && 'justify-center px-0')}
            >
              {collapsed ? <ChevronsRight className="size-4" /> : <ChevronsLeft className="size-4" />}
              {!collapsed ? 'Collapse sidebar' : null}
            </Button>
          </TooltipTrigger>
          <TooltipContent side="right" sideOffset={8}>
            {collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
          </TooltipContent>
        </Tooltip>
      </div>
    </aside>
  )
}

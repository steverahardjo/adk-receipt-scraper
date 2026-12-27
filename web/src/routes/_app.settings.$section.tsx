import * as React from 'react'
import { Link, createFileRoute } from '@tanstack/react-router'
import {
  Check,
  Copy,
  KeyRound,
  Monitor,
  Plus,
  ShieldCheck,
  Smartphone,
  Trash2,
} from 'lucide-react'
import { toast } from 'sonner'
import { useSaku } from '@/components/providers/saku-data-provider'
import { usePreferences } from '@/components/theme-provider'
import { PageHeader } from '@/components/saku/page-header'
import { StatusPill } from '@/components/saku/status-pill'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Switch } from '@/components/ui/switch'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { ToggleGroup, ToggleGroupItem } from '@/components/ui/toggle-group'
import { FORWARDING_ADDRESS, pendingInboxCount } from '@/domain/inbox'
import {
  COLORWAYS,
  DEFAULT_PREFERENCES,
  LANGUAGES,
  RATE_CARDS,
  SAMPLE_PASSKEYS,
  SAMPLE_SESSIONS,
  type ColorwayId,
  type Density,
  type Language,
  type SettingsSectionId,
  type ThemeMode,
} from '@/domain/preferences'
import { CURRENCIES, formatMoney, type CurrencyCode } from '@/domain/money'
import { cn } from '@/lib/utils'

export const Route = createFileRoute('/_app/settings/$section')({
  component: SettingsSectionPage,
})

const META: Record<SettingsSectionId, { title: string; description: string }> = {
  profile: { title: 'Profile', description: 'Your name, contact details and workspace identity.' },
  security: { title: 'Account & security', description: 'Sign-in methods, recovery and session safety.' },
  sessions: { title: 'Sessions', description: 'Browsers and devices currently signed in to Saku.' },
  passkeys: { title: 'Passkeys', description: 'Passwordless sign-in with device biometrics.' },
  appearance: { title: 'Appearance', description: 'Theme, colorway and visual density.' },
  desktop: { title: 'Desktop preferences', description: 'Defaults tuned for the desktop workspace.' },
  language: { title: 'Language', description: 'Interface language for labels, dates and numbers.' },
  notifications: { title: 'Notifications', description: 'Choose what Saku should tell you about.' },
  automation: { title: 'Automation', description: 'Recurring rules that keep your ledger tidy.' },
  inbox: { title: 'Inbox', description: 'Forwarding, review behaviour and receipt parsing.' },
  ai: { title: 'Saku AI', description: 'Model choice, provider keys and privacy controls.' },
  rates: { title: 'Rates & pricing', description: 'Your plan, limits and what each tier includes.' },
  money: { title: 'Money', description: 'Display currency and how amounts are formatted.' },
  about: { title: 'About', description: 'Version info and where to get Saku on mobile.' },
}

function SectionShell({
  title,
  description,
  children,
  footer,
}: {
  title: string
  description: string
  children: React.ReactNode
  footer?: React.ReactNode
}) {
  return (
    <section className="rounded-3xl bg-surface-low p-5">
      <div className="flex flex-wrap items-start justify-between gap-3 border-b border-border/60 pb-4">
        <div>
          <h2 className="font-display text-lg font-semibold tracking-tight">{title}</h2>
          <p className="mt-0.5 text-xs text-muted-foreground">{description}</p>
        </div>
        {footer}
      </div>
      <div className="pt-4">{children}</div>
    </section>
  )
}

function Row({
  title,
  description,
  children,
}: {
  title: string
  description?: string
  children: React.ReactNode
}) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-3 border-b border-border/40 py-3 first:pt-0 last:border-0 last:pb-0">
      <div className="min-w-0 max-w-lg">
        <p className="text-sm font-medium">{title}</p>
        {description ? <p className="mt-0.5 text-xs text-muted-foreground">{description}</p> : null}
      </div>
      <div className="flex shrink-0 items-center gap-2">{children}</div>
    </div>
  )
}

function SettingsSectionPage() {
  const { section } = Route.useParams()
  const meta = META[section as SettingsSectionId]

  if (!meta) {
    return (
      <div className="rounded-3xl bg-surface-low px-6 py-12 text-center">
        <h2 className="font-display text-lg font-semibold">Unknown settings section</h2>
        <p className="mt-1 text-sm text-muted-foreground">
          “{section}” is not part of settings. Pick another section from the list.
        </p>
        <Button asChild variant="secondary" className="mt-4 rounded-full">
          <Link to="/settings/$section" params={{ section: 'profile' }}>
            Go to profile
          </Link>
        </Button>
      </div>
    )
  }

  return (
    <div className="space-y-4">
      <PageHeader eyebrow="Settings" title={meta.title} description={meta.description} />
      {section === 'profile' && <ProfileSection />}
      {section === 'security' && <SecuritySection />}
      {section === 'sessions' && <SessionsSection />}
      {section === 'passkeys' && <PasskeysSection />}
      {section === 'appearance' && <AppearanceSection />}
      {section === 'desktop' && <DesktopSection />}
      {section === 'language' && <LanguageSection />}
      {section === 'notifications' && <NotificationsSection />}
      {section === 'automation' && <AutomationSection />}
      {section === 'inbox' && <InboxSettingsSection />}
      {section === 'ai' && <AiSettingsSection />}
      {section === 'rates' && <RatesSection />}
      {section === 'money' && <MoneySection />}
      {section === 'about' && <AboutSection />}
    </div>
  )
}

function ProfileSection() {
  const [name, setName] = React.useState('Arka Pratama')
  const [email, setEmail] = React.useState('arka@example.com')
  return (
    <SectionShell
      title="Personal details"
      description="Shown on exports and shared household reports."
      footer={
        <Button
          size="sm"
          className="rounded-full"
          onClick={() => toast.success('Profile saved', { description: 'Your details were updated.' })}
        >
          Save changes
        </Button>
      }
    >
      <div className="grid gap-4 sm:grid-cols-2">
        <div className="space-y-1.5">
          <Label htmlFor="profile-name">Full name</Label>
          <Input id="profile-name" value={name} onChange={(event) => setName(event.target.value)} />
        </div>
        <div className="space-y-1.5">
          <Label htmlFor="profile-email">Email</Label>
          <Input id="profile-email" type="email" value={email} onChange={(event) => setEmail(event.target.value)} />
        </div>
        <div className="space-y-1.5">
          <Label htmlFor="profile-timezone">Timezone</Label>
          <Select defaultValue="Asia/Jakarta">
            <SelectTrigger id="profile-timezone" className="w-full">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="Asia/Jakarta">Asia/Jakarta (GMT+7)</SelectItem>
              <SelectItem value="Asia/Singapore">Asia/Singapore (GMT+8)</SelectItem>
              <SelectItem value="Europe/London">Europe/London (GMT+0)</SelectItem>
              <SelectItem value="America/New_York">America/New_York (GMT-5)</SelectItem>
            </SelectContent>
          </Select>
        </div>
        <div className="space-y-1.5">
          <Label htmlFor="profile-plan">Workspace</Label>
          <Input id="profile-plan" value="Personal · Saku Free" readOnly className="text-muted-foreground" />
        </div>
      </div>
    </SectionShell>
  )
}

function SecuritySection() {
  const [twoFactor, setTwoFactor] = React.useState(true)
  return (
    <div className="space-y-4">
      <SectionShell title="Sign in" description="How this account is protected.">
        <Row title="Two-step verification" description="Ask for a passkey or authenticator code on new browsers.">
          <Switch checked={twoFactor} onCheckedChange={setTwoFactor} aria-label="Two-step verification" />
        </Row>
        <Row title="Password" description="Last changed 3 months ago.">
          <Button variant="secondary" size="sm" className="rounded-full" onClick={() => toast.info('Reset link sent', { description: 'Check your email for the reset link.' })}>
            Change password
          </Button>
        </Row>
        <Row title="Recovery codes" description="8 of 10 codes remaining.">
          <Button variant="secondary" size="sm" className="rounded-full" onClick={() => toast.info('Recovery codes', { description: 'Generate a new set from your recovery screen.' })}>
            View codes
          </Button>
        </Row>
      </SectionShell>
      <SectionShell title="Danger zone" description="Actions that affect every signed-in device.">
        <Row title="Sign out everywhere" description="Revoke every browser session except this one.">
          <Button
            variant="secondary"
            size="sm"
            className="rounded-full text-negative"
            onClick={() => toast('Other sessions revoked', { description: 'Only this desktop remains signed in.' })}
          >
            Sign out others
          </Button>
        </Row>
      </SectionShell>
    </div>
  )
}

function SessionsSection() {
  const [sessions, setSessions] = React.useState(SAMPLE_SESSIONS)
  return (
    <SectionShell title="Active sessions" description="Revoke anything you do not recognise.">
      <Table>
        <TableHeader>
          <TableRow className="hover:bg-transparent">
            <TableHead className="text-xs text-muted-foreground">Device</TableHead>
            <TableHead className="text-xs text-muted-foreground">Browser</TableHead>
            <TableHead className="text-xs text-muted-foreground">Location</TableHead>
            <TableHead className="text-xs text-muted-foreground">Last active</TableHead>
            <TableHead className="text-right text-xs text-muted-foreground">Action</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {sessions.map((session) => (
            <TableRow key={session.id}>
              <TableCell className="font-medium">
                <span className="flex items-center gap-2">
                  {session.device.includes('Mac') || session.device.includes('iPad') ? (
                    <Monitor className="size-4 text-muted-foreground" aria-hidden="true" />
                  ) : (
                    <Smartphone className="size-4 text-muted-foreground" aria-hidden="true" />
                  )}
                  {session.device}
                  {session.current ? <StatusPill label="This device" tone="positive" /> : null}
                </span>
              </TableCell>
              <TableCell className="text-xs text-muted-foreground">{session.browser}</TableCell>
              <TableCell className="text-xs text-muted-foreground">{session.location}</TableCell>
              <TableCell className="text-xs text-muted-foreground">{session.lastActive}</TableCell>
              <TableCell className="text-right">
                <Button
                  variant="ghost"
                  size="sm"
                  className="rounded-full text-xs"
                  disabled={session.current}
                  onClick={() => {
                    setSessions((current) => current.filter((item) => item.id !== session.id))
                    toast(`Revoked ${session.device}`, { description: 'That session has been signed out.' })
                  }}
                >
                  Revoke
                </Button>
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </SectionShell>
  )
}

function PasskeysSection() {
  const [passkeys, setPasskeys] = React.useState(SAMPLE_PASSKEYS)
  return (
    <SectionShell
      title="Registered passkeys"
      description="Passkeys replace passwords on supported devices."
      footer={
        <Button
          size="sm"
          className="rounded-full"
          onClick={() => {
            const next = {
              id: `p${Date.now()}`,
              name: 'New desktop passkey',
              createdAt: 'Today',
              lastUsed: 'Not used yet',
            }
            setPasskeys((current) => [...current, next])
            toast.success('Passkey added', { description: 'Use your device biometrics next time you sign in.' })
          }}
        >
          <Plus className="size-3.5" aria-hidden="true" /> Add passkey
        </Button>
      }
    >
      <ul className="space-y-2">
        {passkeys.map((passkey) => (
          <li key={passkey.id} className="flex flex-wrap items-center justify-between gap-3 rounded-2xl bg-surface-container px-4 py-3">
            <span className="flex min-w-0 items-center gap-3">
              <KeyRound className="size-4 text-primary" aria-hidden="true" />
              <span className="min-w-0">
                <span className="block truncate text-sm font-medium">{passkey.name}</span>
                <span className="block text-[11px] text-muted-foreground">
                  Added {passkey.createdAt} · Last used {passkey.lastUsed}
                </span>
              </span>
            </span>
            <Button
              variant="ghost"
              size="sm"
              className="rounded-full text-xs text-negative"
              onClick={() => {
                setPasskeys((current) => current.filter((item) => item.id !== passkey.id))
                toast(`Removed ${passkey.name}`)
              }}
            >
              <Trash2 className="size-3.5" aria-hidden="true" /> Remove
            </Button>
          </li>
        ))}
        {passkeys.length === 0 ? (
          <li className="rounded-2xl bg-surface-container px-4 py-6 text-center text-sm text-muted-foreground">
            No passkeys yet. Add one to sign in without a password.
          </li>
        ) : null}
      </ul>
    </SectionShell>
  )
}

function AppearanceSection() {
  const { preferences, setTheme, setColorway } = usePreferences()
  const themes: { id: ThemeMode; label: string }[] = [
    { id: 'dark', label: 'Dark' },
    { id: 'light', label: 'Light' },
    { id: 'system', label: 'System' },
  ]
  return (
    <div className="space-y-4">
      <SectionShell title="Theme" description="Applies immediately across every screen.">
        <ToggleGroup
          type="single"
          value={preferences.theme}
          onValueChange={(value) => value && setTheme(value as ThemeMode)}
          aria-label="Theme mode"
          className="w-fit rounded-full bg-surface-container p-1"
        >
          {themes.map((theme) => (
            <ToggleGroupItem key={theme.id} value={theme.id} className="h-8 rounded-full px-4 text-xs">
              {theme.label}
            </ToggleGroupItem>
          ))}
        </ToggleGroup>
      </SectionShell>
      <SectionShell title="Colorway" description="Same palette as the Android and iOS apps, generated from the shared JSON.">
        <div className="grid gap-3 sm:grid-cols-3">
          {COLORWAYS.map((colorway) => {
            const active = preferences.colorway === colorway.id
            return (
              <button
                key={colorway.id}
                type="button"
                onClick={() => setColorway(colorway.id as ColorwayId)}
                aria-pressed={active}
                className={cn(
                  'rounded-2xl border p-4 text-left transition-colors',
                  active ? 'border-primary bg-saku-accent/10' : 'border-border/60 bg-surface-container hover:border-primary/40',
                )}
              >
                <span className="mb-3 flex gap-1.5">
                  {colorway.swatches.map((swatch) => (
                    <span key={swatch} className="size-6 rounded-full border border-white/10" style={{ background: swatch }} />
                  ))}
                </span>
                <span className="flex items-center justify-between gap-2">
                  <span className="text-sm font-medium">{colorway.title}</span>
                  {active ? <Check className="size-4 text-primary" aria-hidden="true" /> : null}
                </span>
                <span className="mt-0.5 block text-[11px] text-muted-foreground">{colorway.vibe}</span>
              </button>
            )
          })}
        </div>
      </SectionShell>
    </div>
  )
}

function DesktopSection() {
  const { preferences, update, setDensity, reset } = usePreferences()
  return (
    <div className="space-y-4">
      <SectionShell title="Layout" description="The web app is desktop-only; these settings tune the workspace.">
        <Row title="Density" description="Compact reduces paddings, rows and control heights.">
          <ToggleGroup
            type="single"
            value={preferences.density}
            onValueChange={(value) => value && setDensity(value as Density)}
            aria-label="Density"
            className="rounded-full bg-surface-container p-1"
          >
            <ToggleGroupItem value="comfortable" className="h-8 rounded-full px-3 text-xs">
              Comfortable
            </ToggleGroupItem>
            <ToggleGroupItem value="compact" className="h-8 rounded-full px-3 text-xs">
              Compact
            </ToggleGroupItem>
          </ToggleGroup>
        </Row>
        <Row title="Sidebar pinned open" description="Keep the full navigation visible at wide widths.">
          <Switch
            checked={preferences.sidebarPinned}
            onCheckedChange={(checked) => update({ sidebarPinned: checked })}
            aria-label="Sidebar pinned open"
          />
        </Row>
        <Row title="Default landing page" description="Where Saku opens after sign in.">
          <Select value={preferences.defaultLanding} onValueChange={(value) => update({ defaultLanding: value })}>
            <SelectTrigger className="w-40" aria-label="Default landing page">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="/home">Home</SelectItem>
              <SelectItem value="/expenses">Expenses</SelectItem>
              <SelectItem value="/budgets">Budgets</SelectItem>
              <SelectItem value="/inbox">Saku Inbox</SelectItem>
            </SelectContent>
          </Select>
        </Row>
      </SectionShell>
      <SectionShell title="Behaviour" description="Small defaults that change how the ledger reads.">
        <Row title="Show cents" description="Display exact cents instead of rounded whole units.">
          <Switch
            checked={preferences.showCents}
            onCheckedChange={(checked) => update({ showCents: checked })}
            aria-label="Show cents"
          />
        </Row>
        <Row title="Weeks start on Monday" description="Used by calendars and weekday charts.">
          <Switch
            checked={preferences.weekStartsMonday}
            onCheckedChange={(checked) => update({ weekStartsMonday: checked })}
            aria-label="Weeks start on Monday"
          />
        </Row>
        <Row title="Reduce motion" description="Disable chart and transition animations.">
          <Switch
            checked={preferences.reducedMotion}
            onCheckedChange={(checked) => update({ reducedMotion: checked })}
            aria-label="Reduce motion"
          />
        </Row>
        <Row title="Reset preferences" description="Restore the default theme, colorway and desktop options.">
          <Button
            variant="secondary"
            size="sm"
            className="rounded-full"
            onClick={() => {
              reset()
              toast('Preferences reset', { description: 'Theme, colorway and density are back to defaults.' })
            }}
          >
            Reset to defaults
          </Button>
        </Row>
      </SectionShell>
      <p className="px-2 text-[11px] text-muted-foreground">
        Defaults: {DEFAULT_PREFERENCES.theme} theme, {DEFAULT_PREFERENCES.colorway} colorway, {DEFAULT_PREFERENCES.density} density.
      </p>
    </div>
  )
}

function LanguageSection() {
  const { preferences, update } = usePreferences()
  return (
    <SectionShell title="Interface language" description="Changing language updates labels and date formatting on this device.">
      <RadioGroup
        value={preferences.language}
        onValueChange={(value) => update({ language: value as Language })}
        className="space-y-2"
      >
        {LANGUAGES.map((language) => (
          <label
            key={language.id}
            htmlFor={`language-${language.id}`}
            className={cn(
              'flex cursor-pointer items-center gap-3 rounded-2xl border px-4 py-3 transition-colors',
              preferences.language === language.id
                ? 'border-primary bg-saku-accent/10'
                : 'border-border/60 bg-surface-container hover:border-primary/40',
            )}
          >
            <RadioGroupItem id={`language-${language.id}`} value={language.id} />
            <span className="min-w-0 flex-1">
              <span className="block text-sm font-medium">{language.label}</span>
              <span className="block text-[11px] text-muted-foreground">{language.note}</span>
            </span>
            {preferences.language === language.id ? <StatusPill label="Selected" tone="accent" /> : null}
          </label>
        ))}
      </RadioGroup>
    </SectionShell>
  )
}

function NotificationsSection() {
  const [state, setState] = React.useState({
    budgetAlerts: true,
    weeklyReview: true,
    billReminders: true,
    inboxDigest: false,
    productUpdates: false,
  })
  const rows: { key: keyof typeof state; title: string; description: string }[] = [
    { key: 'budgetAlerts', title: 'Budget alerts', description: 'When a pocket reaches 90% of its cap.' },
    { key: 'weeklyReview', title: 'Weekly review', description: 'Sunday summary of spend, net worth and upcoming bills.' },
    { key: 'billReminders', title: 'Bill reminders', description: 'A nudge two days before a commitment is due.' },
    { key: 'inboxDigest', title: 'Inbox digest', description: 'Daily summary when items are waiting for review.' },
    { key: 'productUpdates', title: 'Product updates', description: 'Occasional notes about new Saku features.' },
  ]
  return (
    <SectionShell title="Send me" description="Notifications appear in this browser; push is opt-in per device.">
      {rows.map((row) => (
        <Row key={row.key} title={row.title} description={row.description}>
          <Switch
            checked={state[row.key]}
            onCheckedChange={(checked) => setState((current) => ({ ...current, [row.key]: checked }))}
            aria-label={row.title}
          />
        </Row>
      ))}
    </SectionShell>
  )
}

function AutomationSection() {
  const [rules, setRules] = React.useState({
    suggestRecurring: true,
    autoPocket: true,
    settleOnReceipt: true,
  })
  return (
    <div className="space-y-4">
      <SectionShell title="Local rules" description="These run on this device against your ledger — no server job required.">
        <Row title="Suggest recurring bills" description="Flag a merchant after three similar charges.">
          <Switch checked={rules.suggestRecurring} onCheckedChange={(checked) => setRules((current) => ({ ...current, suggestRecurring: checked }))} aria-label="Suggest recurring bills" />
        </Row>
        <Row title="Remember pocket choices" description="Pre-fill a pocket from the merchant's last transaction.">
          <Switch checked={rules.autoPocket} onCheckedChange={(checked) => setRules((current) => ({ ...current, autoPocket: checked }))} aria-label="Remember pocket choices" />
        </Row>
        <Row title="Settle commitments from receipts" description="When an inbox receipt matches an open bill, mark it paid after approval.">
          <Switch checked={rules.settleOnReceipt} onCheckedChange={(checked) => setRules((current) => ({ ...current, settleOnReceipt: checked }))} aria-label="Settle commitments from receipts" />
        </Row>
      </SectionShell>
      <SectionShell title="How automation works" description="Saku prefers suggestions over silent edits.">
        <ol className="list-decimal space-y-2 pl-5 text-sm text-muted-foreground">
          <li>New transactions and receipts are scanned locally for repeats.</li>
          <li>Suggestions appear on the Scheduled and add-record pages as drafts.</li>
          <li>Nothing is created or settled until you confirm it.</li>
        </ol>
      </SectionShell>
    </div>
  )
}

function InboxSettingsSection() {
  const { preferences, update } = usePreferences()
  const { inbox } = useSaku()
  return (
    <div className="space-y-4">
      <SectionShell title="Forwarding" description="Receipts sent to this address arrive in Saku Inbox.">
        <Row title="Email forwarding" description="Accept receipts from the private forwarding address.">
          <Switch
            checked={preferences.inboxForwardingEnabled}
            onCheckedChange={(checked) => update({ inboxForwardingEnabled: checked })}
            aria-label="Email forwarding"
          />
        </Row>
        <div className="mt-3 flex flex-wrap items-center gap-2">
          <code className="min-w-0 flex-1 truncate rounded-2xl bg-surface-container px-4 py-3 font-mono text-xs">
            {FORWARDING_ADDRESS}
          </code>
          <Button
            variant="secondary"
            className="rounded-full"
            onClick={async () => {
              try {
                await navigator.clipboard.writeText(FORWARDING_ADDRESS)
                toast.success('Forwarding address copied')
              } catch {
                toast.error('Clipboard is not available in this browser')
              }
            }}
          >
            <Copy className="size-4" aria-hidden="true" /> Copy
          </Button>
        </div>
      </SectionShell>
      <SectionShell title="Review" description="Saku never auto-approves inbox items.">
        <Row title="Items waiting for review" description="Pending receipts, invoices and bookings.">
          <StatusPill label={`${pendingInboxCount(inbox)} pending`} tone={pendingInboxCount(inbox) > 0 ? 'pending' : 'positive'} />
        </Row>
        <Row title="Open Saku Inbox" description="Review, approve or dismiss queued drafts.">
          <Button asChild variant="secondary" size="sm" className="rounded-full">
            <Link to="/inbox">Open inbox</Link>
          </Button>
        </Row>
      </SectionShell>
    </div>
  )
}

function AiSettingsSection() {
  const { preferences, update } = usePreferences()
  const [apiKey, setApiKey] = React.useState('')
  return (
    <div className="space-y-4">
      <SectionShell title="Model" description="The local planner always builds the numbers; the model writes the explanation.">
        <Row title="Model profile" description="Balanced is recommended for everyday planning questions.">
          <Select value={preferences.aiModel} onValueChange={(value) => update({ aiModel: value })}>
            <SelectTrigger className="w-44" aria-label="AI model">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="saku-balanced">Saku Balanced</SelectItem>
              <SelectItem value="saku-fast">Saku Fast</SelectItem>
              <SelectItem value="saku-deep">Saku Deep</SelectItem>
            </SelectContent>
          </Select>
        </Row>
        <Row title="AI Plan access" description="Available on Saku Free with local summaries; Plus adds longer history.">
          <StatusPill label="Included" tone="positive" />
        </Row>
      </SectionShell>
      <SectionShell title="Bring your own key" description="Keys are stored in this browser only and never sent to Saku servers.">
        <div className="space-y-2">
          <Label htmlFor="ai-key">Provider API key</Label>
          <div className="flex flex-wrap gap-2">
            <Input
              id="ai-key"
              type="password"
              autoComplete="off"
              value={apiKey}
              onChange={(event) => setApiKey(event.target.value)}
              placeholder={preferences.aiKeyPresent ? '••••••••••••••••' : 'sk-…'}
              className="min-w-56 flex-1 font-mono text-xs"
            />
            <Button
              className="rounded-full"
              disabled={!apiKey.trim()}
              onClick={() => {
                setApiKey('')
                update({ aiKeyPresent: true })
                toast.success('Key saved on this device', { description: 'Requests will now use your provider key.' })
              }}
            >
              <ShieldCheck className="size-4" aria-hidden="true" /> Save key
            </Button>
            {preferences.aiKeyPresent ? (
              <Button
                variant="secondary"
                className="rounded-full"
                onClick={() => {
                  update({ aiKeyPresent: false })
                  toast('Key removed', { description: 'Saku will use the built-in local summaries.' })
                }}
              >
                Remove
              </Button>
            ) : null}
          </div>
          <p className="text-[11px] text-muted-foreground">
            Current status: {preferences.aiKeyPresent ? 'your provider key is configured on this device' : 'no provider key — using local summaries'}.
          </p>
        </div>
      </SectionShell>
    </div>
  )
}

function RatesSection() {
  return (
    <SectionShell title="Plans" description="Prices in USD, billed monthly unless noted.">
      <div className="grid gap-3 lg:grid-cols-3">
        {RATE_CARDS.map((card) => (
          <div
            key={card.id}
            className={cn(
              'flex flex-col rounded-2xl border p-4',
              card.current ? 'border-primary bg-saku-accent/10' : 'border-border/60 bg-surface-container',
            )}
          >
            <div className="flex items-center justify-between gap-2">
              <h3 className="font-display text-base font-semibold">{card.name}</h3>
              {card.current ? <StatusPill label="Current" tone="positive" /> : null}
            </div>
            <p className="mt-2 font-display text-2xl font-semibold tabular">
              {card.price} <span className="text-xs font-normal text-muted-foreground">{card.cadence}</span>
            </p>
            <p className="mt-1 text-xs text-muted-foreground">{card.description}</p>
            <ul className="mt-3 flex-1 space-y-1.5 text-xs">
              {card.features.map((feature) => (
                <li key={feature} className="flex items-start gap-1.5">
                  <Check className="mt-0.5 size-3.5 shrink-0 text-positive" aria-hidden="true" />
                  {feature}
                </li>
              ))}
            </ul>
            {!card.current ? (
              <Button
                size="sm"
                variant="secondary"
                className="mt-4 rounded-full"
                onClick={() => toast.info(`Upgrade to ${card.name}`, { description: 'Billing is not connected in this preview.' })}
              >
                Choose {card.name}
              </Button>
            ) : null}
          </div>
        ))}
      </div>
    </SectionShell>
  )
}

function MoneySection() {
  const { preferences, update } = usePreferences()
  return (
    <div className="space-y-4">
      <SectionShell title="Currency" description="Display currency changes formatting only; ledger amounts stay in whole cents.">
        <div className="space-y-1.5 max-w-xs">
          <Label htmlFor="money-currency">Primary currency</Label>
          <Select value={preferences.currency} onValueChange={(value) => update({ currency: value as CurrencyCode })}>
            <SelectTrigger id="money-currency" className="w-full">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              {Object.values(CURRENCIES).map((currency) => (
                <SelectItem key={currency.code} value={currency.code}>
                  {currency.code} · {currency.symbol}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>
        <div className="mt-4 rounded-2xl bg-surface-container px-4 py-3 text-sm">
          Preview: <span className="font-mono font-medium tabular">{formatMoney(221_000, CURRENCIES[preferences.currency])}</span>
        </div>
      </SectionShell>
      <SectionShell title="Display" description="How money looks across tables and cards.">
        <Row title="Show cents" description="Turn off to round amounts in dense views.">
          <Switch
            checked={preferences.showCents}
            onCheckedChange={(checked) => update({ showCents: checked })}
            aria-label="Show cents"
          />
        </Row>
        <Row title="Ledger precision" description="Amounts are always stored to the cent, regardless of display.">
          <StatusPill label="Whole cents" tone="neutral" />
        </Row>
      </SectionShell>
    </div>
  )
}

function AboutSection() {
  return (
    <div className="space-y-4">
      <SectionShell title="Saku for web" description="Desktop workspace built with React, TanStack Start and shadcn/ui.">
        <dl className="grid gap-3 sm:grid-cols-2">
          <div className="rounded-2xl bg-surface-container px-4 py-3">
            <dt className="text-[10px] tracking-wide text-muted-foreground uppercase">Version</dt>
            <dd className="mt-1 font-mono text-sm">0.1.0 · preview</dd>
          </div>
          <div className="rounded-2xl bg-surface-container px-4 py-3">
            <dt className="text-[10px] tracking-wide text-muted-foreground uppercase">Platform</dt>
            <dd className="mt-1 text-sm">Desktop web · 1024×720 minimum</dd>
          </div>
          <div className="rounded-2xl bg-surface-container px-4 py-3">
            <dt className="text-[10px] tracking-wide text-muted-foreground uppercase">Data</dt>
            <dd className="mt-1 text-sm">Local-first cache with synced backend</dd>
          </div>
          <div className="rounded-2xl bg-surface-container px-4 py-3">
            <dt className="text-[10px] tracking-wide text-muted-foreground uppercase">Docs</dt>
            <dd className="mt-1 text-sm">
              <Link to="/settings/$section" params={{ section: 'appearance' }} className="text-primary hover:underline">
                Appearance settings
              </Link>
            </dd>
          </div>
        </dl>
      </SectionShell>
      <SectionShell title="Saku on mobile" description="The Android and iOS apps remain first-class companions.">
        <Row title="Use Saku on your phone" description="Capture receipts with the camera and sync them to this workspace.">
          <Button asChild variant="secondary" size="sm" className="rounded-full">
            <a href="https://saku.app/download" target="_blank" rel="noreferrer">
              Get the mobile app
            </a>
          </Button>
        </Row>
      </SectionShell>
    </div>
  )
}

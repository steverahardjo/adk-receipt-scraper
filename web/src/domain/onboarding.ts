export interface OnboardingStep {
  id: number
  slug: string
  title: string
  eyebrow: string
  body: string
  kind: 'welcome' | 'currency' | 'accounts' | 'pockets' | 'budget' | 'sync' | 'done'
  placeholder?: string
  optional?: boolean
}

export const ONBOARDING_STEPS: OnboardingStep[] = [
  {
    id: 1, slug: 'welcome', title: 'Welcome to Saku', eyebrow: 'Step 1 of 7',
    kind: 'welcome', body: 'Calm, data-first personal finance. Track pockets, funds and net worth in one private workspace.',
  },
  {
    id: 2, slug: 'currency', title: 'Choose your currency', eyebrow: 'Step 2 of 7',
    kind: 'currency', body: 'Amounts are stored in whole cents, so switching display currency never rewrites your ledger.',
  },
  {
    id: 3, slug: 'accounts', title: 'Add your first account', eyebrow: 'Step 3 of 7',
    kind: 'accounts', optional: true,
    placeholder: 'e.g. BCA Checking',
    body: 'Start with the account you spend from day to day. You can add more holdings later.',
  },
  {
    id: 4, slug: 'pockets', title: 'Shape your pockets', eyebrow: 'Step 4 of 7',
    kind: 'pockets', body: 'Pockets are the buckets you spend from: Dining, Groceries, Transport, Subscriptions.',
  },
  {
    id: 5, slug: 'budget', title: 'Set a monthly cap', eyebrow: 'Step 5 of 7',
    kind: 'budget', optional: true,
    body: 'Pick a monthly spend target. Saku shows how much is left without judgment.',
  },
  {
    id: 6, slug: 'sync', title: 'Bring your other devices', eyebrow: 'Step 6 of 7',
    kind: 'sync', optional: true,
    body: 'Pair the mobile app with a one-time code, or skip and keep everything on this desktop for now.',
  },
  {
    id: 7, slug: 'done', title: 'You are set', eyebrow: 'Step 7 of 7',
    kind: 'done', body: 'Log your first expense with Ctrl+N, or import a receipt from the Add record page.',
  },
]

export function onboardingStepBySlug(slug: string): OnboardingStep | undefined {
  return ONBOARDING_STEPS.find((step) => step.slug === slug)
}

export function onboardingNeighbours(step: number): { previous: number | null; next: number | null } {
  const index = ONBOARDING_STEPS.findIndex((item) => item.id === step)
  if (index < 0) return { previous: null, next: null }
  return {
    previous: index > 0 ? ONBOARDING_STEPS[index - 1].id : null,
    next: index < ONBOARDING_STEPS.length - 1 ? ONBOARDING_STEPS[index + 1].id : null,
  }
}

import { createFileRoute } from '@tanstack/react-router'

export const Route = createFileRoute('/onboarding/$step')({ component: Placeholder })

function Placeholder() {
  return (
    <main className="p-8">
      <h1 className="font-display text-2xl font-semibold">Onboarding</h1>
    </main>
  )
}

import { createFileRoute } from '@tanstack/react-router'

export const Route = createFileRoute('/welcome-back')({ component: Placeholder })

function Placeholder() {
  return (
    <main className="p-8">
      <h1 className="font-display text-2xl font-semibold">Welcome back</h1>
    </main>
  )
}

import { createFileRoute } from '@tanstack/react-router'

export const Route = createFileRoute('/_app/expenses/scheduled')({ component: Placeholder })

function Placeholder() {
  return (
    <main className="p-8">
      <h1 className="font-display text-2xl font-semibold">Scheduled</h1>
    </main>
  )
}

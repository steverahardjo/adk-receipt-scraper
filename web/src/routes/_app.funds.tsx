import { createFileRoute } from '@tanstack/react-router'

export const Route = createFileRoute('/_app/funds')({ component: Placeholder })

function Placeholder() {
  return (
    <main className="p-8">
      <h1 className="font-display text-2xl font-semibold">Funds</h1>
    </main>
  )
}

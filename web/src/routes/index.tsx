import { createFileRoute } from '@tanstack/react-router'

export const Route = createFileRoute('/')({ component: Home })

function Home() {
  return (
    <main className="p-8">
      <h1 className="text-4xl font-bold">Saku</h1>
      <p className="mt-4 text-lg">Saku for desktop is being built.</p>
    </main>
  )
}

# Saku web

Desktop-only web client for Saku, built with React 19, TanStack Start, TanStack Router/Query/Table/Virtual/Form and shadcn/ui.

The plan lives in [`../mobile-frontend/web-plan.md`](../mobile-frontend/web-plan.md). The app targets laptop/desktop browsers (`1024×720` floor) only — smaller viewports get a desktop gate.

```bash
pnpm install
pnpm dev        # http://localhost:3000
pnpm build      # static SPA shell + assets in dist/client
pnpm typecheck
pnpm test
```

## Structure

- `src/routes/` — TanStack Router file routes
- `src/components/ui/` — shadcn/ui primitives owned in-repo
- `src/components/shell/` — desktop shell (sidebar, top bar, inspector, palette)
- `src/components/` — Saku feature components
- `src/domain/` — pure TypeScript port of the Kotlin domain rules
- `src/lib/` — API client, queries, formatting, shortcuts, storage
- `src/styles.css` — Tailwind v4 theme tokens, colorways, density

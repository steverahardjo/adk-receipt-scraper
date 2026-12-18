# Saku — design reference

Source material exported from Stitch (`stitch_linear_finance_tracker_app (6).zip`). These files are the
**source of truth for the visual language** of the app; they are static reference artifacts, not build inputs.

- [`design-system.md`](./design-system.md) — tokens (colors, typography, spacing, shapes, motion), voice, components.
- [`brand/saku-logo.jpeg`](./brand/saku-logo.jpeg) — brand mark.
- [`screens/`](./screens) — one self-contained Tailwind HTML mockup per screen.

## Screens

| Screen | File | Kotlin target |
| --- | --- | --- |
| Onboarding step 1 — welcome / sign-in | `screens/onboarding_welcome_mode_choice/index.html` | `feature/onboarding` |
| Onboarding step 2 — setup mode choice | `screens/onboarding_step_2_mode_choice/index.html` | `feature/onboarding` |
| Home — net worth & pockets | `screens/home_net_worth_overview/index.html` | `feature/home` |
| Expenses — history & filters | `screens/transaction_history_filter/index.html` | `feature/expenses` |
| Budgets — spending analytics | `screens/budget_spending_analytics/index.html` | `feature/budgets` |
| Settings — profile, appearance & Saku inbox | `screens/settings_profile/index.html` | `feature/settings` |
| Add record — OCR & manual | `screens/add_record_ocr_manual/index.html` | `feature/addrecord` |
| AI planner chat | `screens/ai_financial_planner_chat/index.html` | `feature/aiplanner` |

Shared shell across the four main screens: a bottom navigation bar with `Home`, `Funds`, `Expenses`, `AI Plan`
plus a floating "add record" action.

## Viewing

The mockups load Tailwind, Material Symbols, and Space Grotesk / Geist / Space Mono from CDNs, so they need
network access. Open a file directly, or serve the folder:

```bash
python3 -m http.server -d design 8000
# then open http://localhost:8000/screens/home_net_worth_overview/
```

## Notes for implementation

- Palette: Linear-style obsidian surfaces (`#0D0E14` → `#34343B`) with indigo-violet `#5E6AD2` as primary;
  emerald/coral reserved for financial deltas. Light scheme is a lavender-tinted off-white (`#FBF8FF`).
- Type: **Space Grotesk** for display/headlines, **Geist** for UI text, **Space Mono** for currency and codes.
  All numeric figures use `tabular-nums`.
- Layout is mobile-first on a 390dp viewport, 4/8dp grid, 16dp page margin, 24dp cards, 9999dp pills.
- Depth comes from tonal surface steps, not borders or drop shadows.

## Colorways

[`colorways.css`](./colorways.css) carries the CSS custom properties for the app's colour schemes:
`indigo` (the original obsidian + indigo-violet palette), `vampire` (from the VS Code Vampire
theme, a Dracula-derived slate-teal night palette with crimson `#FF3E6D` and icy cyan `#8BDEFF`
accents) and `emerald` (muted emerald `#3ECF8E` on obsidian `#0B0D0F` with `#13161A` cards and a
cool off-white light mode). The app loads these from the JSON files under
`shared/composeResources/files/colorways`; `colorways.css` mirrors them for the static mockups.

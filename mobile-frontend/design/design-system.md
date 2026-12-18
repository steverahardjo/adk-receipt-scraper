---
name: "Saku"
description: "Linear-inspired obsidian and indigo-violet fintech design system with Bank Jago modular pocket clarity for Kotlin/Android."
---

## Overview

Saku is an AI-assisted personal finance, fund, and net worth tracker built for Android (Kotlin / Jetpack Compose). Its visual identity merges **Bank Jago's** friendly, modular pocket-based clarity with **Linear's** precision, dark obsidian surfaces, and luminous indigo-violet accents. The interface is calm, data-first, and decisive—built for rapid daily expense logging, fund allocation, and LLM-powered financial planning research.

## Colors

The palette centers on Linear's signature deep obsidian surfaces paired with `#5E6AD2` indigo-violet for primary actions, active states, and AI planning highlights. Semantic status hues (`success`, `warning`, `error`) are reserved strictly for financial deltas, budget thresholds, and validation states.

- **Primary:** Indigo-violet (`#5E6AD2` container / `#BDC2FF` dark primary) anchors interactive controls, active navigation, and AI assistant affordances.
- **Surface Hierarchy:** Deep obsidian layers (`#0D0E14` lowest → `#121319` base → `#1B1B22` low → `#1F1F26` container → `#292930` high) establish elevation without heavy drop shadows.
- **Semantic Deltas:** Emerald (`#34D399` in dark, `#059669` in light) indicates net worth growth and positive fund returns; error coral (`#FFB4AB` in dark, `#BA1A1A` in light) signals overspending or outflows.
- **Colorways:** The app ships three data-driven palettes — `Indigo` (default), `Vampire`, and `Emerald` (muted emerald `#3ECF8E` on obsidian `#0B0D0F`, cards `#13161A`, hairlines `#22272E`, income `#3ECF8E`, expense `#E56B6F`, pending `#E2B714`; light mode `#F4F6F8` base, `#FFFFFF` surface, `#14805A` accent). Each colorway is a JSON file of nine semantic tokens per mode under `shared/composeResources/files/colorways`; the adapter expands them into the full Material 3 scheme and semantic set.

```yaml
colors:
  linear-indigo: "#5E6AD2"
  success: "#10B981"
  on-success: "#393939"
  warning: "#F59E0B"
  on-warning: "#1B1B22"
  light:
    primary: "#4450B7"
    on-primary: "#FFFFFF"
    primary-container: "#5E6AD2"
    on-primary-container: "#FDFAFF"
    secondary: "#575B84"
    on-secondary: "#FFFFFF"
    secondary-container: "#CBCEFE"
    on-secondary-container: "#52577F"
    tertiary: "#834F00"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#A56500"
    on-tertiary-container: "#FFFAF8"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FBF8FF"
    on-background: "#1B1B22"
    surface: "#FBF8FF"
    surface-dim: "#DBD9E2"
    surface-bright: "#FBF8FF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F5F2FC"
    surface-container: "#EFECF6"
    surface-container-high: "#E9E7F0"
    surface-container-highest: "#E4E1EB"
    on-surface: "#1B1B22"
    surface-variant: "#E2E1F1"
    on-surface-variant: "#454652"
    outline: "#767684"
    outline-variant: "#C6C5D5"
    inverse-surface: "#303037"
    inverse-on-surface: "#F2EFF9"
    inverse-primary: "#BDC2FF"
  dark:
    primary: "#BDC2FF"
    on-primary: "#121F8B"
    primary-container: "#5E6AD2"
    on-primary-container: "#FDFAFF"
    secondary: "#C0C3F2"
    on-secondary: "#292D53"
    secondary-container: "#42466E"
    on-secondary-container: "#B1B5E3"
    tertiary: "#FFB867"
    on-tertiary: "#482900"
    tertiary-container: "#A56500"
    on-tertiary-container: "#FFFAF8"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#121319"
    on-background: "#E4E1EB"
    surface: "#121319"
    surface-dim: "#121319"
    surface-bright: "#393840"
    surface-container-lowest: "#0D0E14"
    surface-container-low: "#1B1B22"
    surface-container: "#1F1F26"
    surface-container-high: "#292930"
    surface-container-highest: "#34343B"
    on-surface: "#E4E1EB"
    surface-variant: "#454652"
    on-surface-variant: "#C6C5D5"
    outline: "#908F9E"
    outline-variant: "#454652"
    inverse-surface: "#E4E1EB"
    inverse-on-surface: "#303037"
    inverse-primary: "#4854BB"
```

## Typography

**Space Grotesk** gives headlines and net worth figures geometric, architectural character, while **Geist** handles all UI labels, transaction rows, and AI chat responses with crisp neo-grotesque legibility. **Space Mono** is reserved for currency tickers, account codes, and tabular financial deltas. Every numeric figure uses `tabular-nums`.

```yaml
typography:
  display-lg:
    fontFamily: "Space Grotesk"
    fontSize: 40px
    fontWeight: 700
    lineHeight: 46px
    letterSpacing: -0.75px
  display-lg-mobile:
    fontFamily: "Space Grotesk"
    fontSize: 32px
    fontWeight: 700
    lineHeight: 38px
    letterSpacing: -0.5px
  headline-lg:
    fontFamily: "Space Grotesk"
    fontSize: 28px
    fontWeight: 600
    lineHeight: 34px
    letterSpacing: -0.35px
  headline-md:
    fontFamily: "Space Grotesk"
    fontSize: 22px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: -0.25px
  title-lg:
    fontFamily: "Geist"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: -0.15px
  title-md:
    fontFamily: "Geist"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Geist"
    fontSize: 15px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0px
  body-md:
    fontFamily: "Geist"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Geist"
    fontSize: 14px
    fontWeight: 500
    lineHeight: 20px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Geist"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "Geist"
    fontSize: 11px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0.3px
  mono-md:
    fontFamily: "Space Mono"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0px
  mono-sm:
    fontFamily: "Space Mono"
    fontSize: 11px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Designed mobile-first for a `390px` Android viewport following Material 3 and Jetpack Compose spacing conventions on a strict `4px` / `8px` grid. Horizontal screen padding is `16px` (`page-margin`), card internal padding is `16px`, and vertical section rhythm is `20px`–`24px`.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 24px
  page-margin: 16px
```

## Elevation & Depth

Saku uses **borderless tonal layering** rather than boxed outlines or heavy drop shadows. In dark mode, cards step up gently from `dark-surface` (`#121319`) to `dark-surface-container-low` (`#1B1B22`) and `dark-surface-container` (`#1F1F26`), letting negative space and surface contrast define groups without boxy borders.

## Shapes

Soft, fluid, and approachable—inspired by Bank Jago's rounded pocket cards and Material 3 expressive containers. Primary cards use `24px` (`lg`), inner nested elements and icon tiles use `16px` (`md`) or `12px` (`sm`), and pill buttons/navigation indicators use `9999px` (`full`).

```yaml
rounded:
  sm: 12px
  DEFAULT: 16px
  md: 16px
  lg: 24px
  xl: 28px
  full: 9999px
```

## Motion & Micro-interaction

Motion is crisp and responsive, matching Jetpack Compose spring-like ease-out curves. Interactive taps and tab switches settle in `120ms`, while sheets and AI chat expansions enter in `240ms` with smooth deceleration.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 160ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone:** Direct, analytical, and encouraging—never hype-driven or jargon-heavy.
- **Capitalisation:** Sentence case for all headings, pocket names, buttons, and chat prompts.
- **Terminology:** Use **Pockets** for modular spending/saving buckets, **Funds** for investment allocations, **Net worth** for total balance, and **Saku AI** for the LLM financial planner.
- **Numbers:** Currency uses `tabular-nums` with compact precision (`$42,850.00`, `+4.2%`, `-$18.50`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`

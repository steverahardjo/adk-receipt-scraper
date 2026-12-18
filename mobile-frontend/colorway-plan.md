# Colorway JSON pipeline — implementation plan

Status: planned, not started.
Scope: `shared/src/designsystem` (new `colorway` package, `SakuColorways.kt`, `SakuColors.kt`,
`SakuTheme.kt`, `SakuAppearance.kt`), `shared/composeResources/files/colorways/*.json`,
`shared/src/feature/settings/AppearanceSection.kt`, `shared/src/localization` (+ `values{,-id,-es}`),
`shared/src/app/SakuApp.kt`, `shared/src/feature/aiplanner/AiPlannerScreen.kt`, `desktopApp/src/main.kt`,
`desktopApp/src/Screenshot.kt`, `design/colorways.css`, `design/design-system.md`, `README.md`, `shared/test`.

## What exists now

- Colorways are a closed Kotlin `enum class SakuColorway` (`Indigo`, `Vampire`) in `SakuColorways.kt`.
  Each entry maps to a `SakuColorwayPalette` holding **two full Material 3 `ColorScheme`s** and two
  `SakuSemanticColors` sets — about 35 hand-written colours per mode.
- The same palettes are duplicated in `design/colorways.css` (`--saku-*` custom properties) for the HTML
  design references.
- Labels and "vibe" lines live in `SakuStrings` (`colorwayIndigo`, `colorwayVampire`, … in three locales).
- `SakuTheme(darkTheme, colorway)` picks `palette.light` or `palette.dark`; the selection is in-memory
  (`SakuAppearanceState`), not persisted. Desktop `--colorway` and the screenshot harness hard-code the two
  enum values via `parseColorway`.
- `SakuSemanticColors` has `success`, `warning`, `positive`, `negative` — no `pending`.
- `AiPlannerScreen.kt:345` reaches into `SakuPalette` directly, bypassing the active colorway.

## Target shape

```
files/colorways/<id>.json   one file per colorway: title + simple token blocks
        │
        ▼
ColorwaySource (interface)      suspend fun load(): List<String>
  └── BundledColorwaySource     reads Res.readBytes("files/colorways/…") via index.json
  └── (later) user-import source
        │
        ▼
ColorwayDocument / parser       flat JSON → raw token maps (no Material knowledge yet)
        │
        ▼
ColorwayAdapter                 CSS-style hex → Compose Color, 9 semantic tokens → full
  ├── ColorwayMath              ColorScheme + SakuSemanticColors (mix, ramp, contrast)
  └── light derivation          fills the missing mode block from the other one
        │
        ▼
SakuColorway(id, title, vibe, palette: SakuColorwayPalette)   @Immutable data class, not an enum
        │
        ▼
ColorwayCatalog (state)  →  SakuAppearanceState  →  SakuTheme  →  SakuTheme.colors / .semantic
```

The data flow is one-way: JSON is the only source of truth for palettes; the adapter is the only place
that knows how a hex token becomes a Material slot. Adding a colorway = dropping one JSON file + one id
in `index.json` (no Kotlin change).

## JSON schema — simple semantic tokens

Per the decision to keep the JSON compact rather than mirroring every CSS custom property, a mode block
carries only the nine colours a designer actually picks:

```json
{
  "id": "emerald",
  "title": "Emerald",
  "vibe": "Muted emerald on obsidian",
  "dark": {
    "background": "#0B0D0F",
    "surface": "#13161A",
    "border": "#22272E",
    "text": "#ECEFF4",
    "mutedText": "#8A94A6",
    "accent": "#3ECF8E",
    "positive": "#3ECF8E",
    "negative": "#E56B6F",
    "pending": "#E2B714"
  }
}
```

- `title` is required (shown in settings, replaces `colorwayIndigo` strings).
- `id` optional; defaults to the file name. Used by `--colorway <id>` and previews.
- `vibe` optional one-liner shown under the chips.
- `dark` / `light`: each optional, at least one required. **If a block is missing the adapter derives it**
  from the other block. Emerald ships both blocks — its light block is the derived palette written out
  explicitly so it can be reviewed and tuned (see below).
- `overrides` optional, inside a mode block: a flat map keyed by the full Material 3 slot names
  (`primary`, `onPrimary`, `surfaceContainerLowest`, …) plus `success`, `warning`, `positive`, `negative`,
  `pending`, `onSuccess`, `successContainer`, … Applied **after** expansion so a migrated palette can be
  pinned pixel-for-pixel. `indigo.json` and `vampire.json` use this to carry their existing values
  unchanged; new colorways never need it.
- Unknown keys: ignored for forward compatibility (tokens may grow), but a missing required token or an
  unparseable hex value fails the **single file** with a message naming file + key; the catalog skips that
  file and keeps the rest.

## Adapter: token → colour

`ColorwayMath` (pure Kotlin, `androidx.compose.ui.graphics.Color`): `mix(a, b, t)`, `lighten/darken`,
`onColor(bg)` (near-black `#0B0D0F` or `#FFFFFF` by relative luminance), `contrastRatio` for tests.

Hex parsing accepts `#RGB`, `#RRGGBB`, `#RRGGBBAA` (with or without leading `#`).

Expansion of the nine tokens (dark block shown; same rules apply to a light block):

| Token | Material 3 / semantic slots |
| --- | --- |
| `background` | `background`, `surface` fallback, `surfaceDim` |
| `surface` | `surface`, `surfaceContainer`, `surfaceBright`; ramp: `Lowest = darken(surface, 6%)`, `Low = darken(surface, 3%)`, `High = lighten(surface, 5%)`, `Highest = lighten(surface, 9%)` |
| `border` | `outlineVariant`, `outline = mix(border, mutedText, 0.55)`, `surfaceVariant = mix(surface, border, 0.5)` |
| `text` | `onBackground`, `onSurface`, `inverseSurface`; `inverseOnSurface = background` |
| `mutedText` | `onSurfaceVariant` |
| `accent` | `primary`, `primaryContainer`, `inversePrimary = mix(accent, text, 0.45)`; `onPrimary = onPrimaryContainer = onColor(accent)`; `secondary = mix(accent, surface, 0.55)`, `onSecondary = onColor(secondary)`, `secondaryContainer = mix(accent, surface, 0.8)`, `onSecondaryContainer = text` |
| `pending` | `tertiary`, `tertiaryContainer`; `onTertiary = onColor(pending)`; semantic `pending`, `warning`, `onWarning`, `warningContainer = mix(pending, surface, 0.72)`, `onWarningContainer = mix(pending, text, 0.2)` |
| `positive` | semantic `positive`, `success`, `onSuccess = onColor(positive)`, `successContainer = mix(positive, surface, 0.72)`, `onSuccessContainer = mix(positive, text, 0.2)` |
| `negative` | `error`, `onError = onColor(negative)`, `errorContainer = mix(negative, surface, 0.72)`, `onErrorContainer = mix(negative, text, 0.2)`; semantic `negative` |
| — | `scrim = #000000` |

**Light derivation** (used when a JSON file ships only one mode block): invert the lightness while keeping
the hue family — `background/surface` become near-white mixes of the dark `surface` with `#FFFFFF`
(≈92–96%), `text` becomes the dark `background`, `border`/`mutedText` lighten/darken toward the new
surfaces, and `accent`/`positive`/`negative`/`pending` are darkened (`mix(token, #000, 0.25)`, tuned per
token) until they pass a 4.5:1 contrast check against the derived light surface. The exact formulas live in
`ColorwayAdapter` with tests asserting the contrast floor, so the rule is inspectable rather than a
magic table.

`SakuSemanticColors` gains `pending` (and keeps `warning` aliased to the same token so existing call sites
that read `semantic.warning` keep working); `warningContainer`/`onWarning*` are derived as above.

## Colorway model and wiring

- `enum class SakuColorway` → `@Immutable data class SakuColorway(val id: String, val title: String, val vibe: String, val palette: SakuColorwayPalette)`.
- `SakuColorway.localizedLabel()` / `localizedVibe()` deleted; `title`/`vibe` come from JSON.
  Remove `colorwayIndigo`, `colorwayVampire`, `colorwayIndigoVibe`, `colorwayVampireVibe` from
  `SakuStrings` and the three `strings.xml` files (`settings_colorway_heading` stays).
- `SakuTheme(darkTheme, colorway: SakuColorway = …)` keeps its shape; `SakuColors.kt`'s built-in
  `SakuLightColorScheme` / `SakuDarkColorScheme` remain only as the startup fallback colorway
  (`SakuColorway.Fallback`, indigo values) until the catalog finishes loading.
- `SakuAppearanceState`: `colorway: SakuColorway`, `selectColorway(colorway)`; default = catalog's first
  colorway (or the fallback while loading). Persistence is still out of scope. `mode` stays as is because
  the **header toggle is the only light/dark control**: `SakuThemeToggle` (`SakuTopBarActions` in
  `SakuChrome.kt`, cycling System → Light → Dark) keeps using `mode`, `cycle()` and the
  `themeSystem/themeLight/themeDark` strings for its accessibility label.
- `ColorwayCatalog`: `rememberColorwayCatalog()` loads `BundledColorwaySource` once (`LaunchedEffect`),
  exposes `colorways: List<SakuColorway>` and `byId(id)`; skips broken files.
- `AppearanceSection`: **the System / Light / Dark chips row is removed** — settings only picks a
  colorway; light/dark lives exclusively in the header toggle. The card iterates `catalog.colorways`
  (falls back to the current list while loading), shows `option.title` on chips and
  `selectedColorway.vibe` below. Drop the now-unused `SakuThemeMode` imports/`selected` mode state from
  this file (do not remove `SakuThemeMode` itself).
- `SakuApp.kt` / `SakuPreviewOptions`: `colorway` becomes a `String` id (default `"indigo"`), resolved in
  the shell; `desktopApp/src/main.kt` `--colorway` accepts any catalog id (no hard-coded `when`);
  `Screenshot.kt` captures reference ids (`"vampire"` etc.) and the harness gains emerald captures.
- `AiPlannerScreen.kt:345`: replace the hard-coded `SakuPalette.Indigo` list with
  `listOf(SakuTheme.colors.primaryContainer, SakuTheme.colors.primary, SakuTheme.semantic.success)` so it
  follows the active colorway.

## New colorway: Emerald

`files/colorways/emerald.json` — dark block exactly as supplied:

| Token | Value |
| --- | --- |
| background (Base) | `#0B0D0F` |
| surface (Cards / Modals) | `#13161A` |
| border (Subtle hairlines) | `#22272E` |
| text (Primary) | `#ECEFF4` |
| mutedText (Muted) | `#8A94A6` |
| accent (Brand Accent) | `#3ECF8E` (Muted Emerald) |
| positive (Income) | `#3ECF8E` |
| negative (Expense) | `#E56B6F` |
| pending | `#E2B714` |

### Emerald light block (derived from the same hues, written into the JSON)

| Token | Value | Contrast on background / surface |
| --- | --- | --- |
| background (Base) | `#F4F6F8` | — |
| surface (Cards / Modals) | `#FFFFFF` | — |
| border (Subtle hairlines) | `#DCE1E7` | — |
| text (Primary) | `#0B0D0F` | 17.9 / 19.4 |
| mutedText (Muted) | `#5A6577` | 5.4 / 5.9 |
| accent (Brand Accent) | `#14805A` | 4.5 / 4.9 |
| positive (Income) | `#14805A` | 4.5 / 4.9 |
| negative (Expense) | `#BE3E43` | 4.9 / 5.3 |
| pending | `#7E6200` | 5.3 / 5.8 |

`emerald.json` therefore carries both `dark` (the exact supplied values) and `light` (the table above). The
adapter derivation rule below stays in place for any future file that ships one block only.
`design/colorways.css` gets a matching `[data-colorway="emerald"]` block with both modes, and
`design/design-system.md` mentions Emerald alongside Indigo/Vampire.

## Files to create / change

New:
- `shared/src/designsystem/colorway/ColorwayJson.kt` — small dependency-free JSON reader (the toolchain
  does not consume Gradle compiler plugins, so no kotlinx.serialization compiler plugin; the runtime
  `JsonElement` route is the fallback if a dependency is preferred).
- `shared/src/designsystem/colorway/ColorwayTokens.kt` — `ColorwayDocument`, `ModeTokens`, optional overrides.
- `shared/src/designsystem/colorway/ColorwayMath.kt` — hex parse, mixing, luminance, contrast.
- `shared/src/designsystem/colorway/ColorwayAdapter.kt` — tokens → `SakuColorwayPalette`, light derivation.
- `shared/src/designsystem/colorway/ColorwaySource.kt` — `ColorwaySource`, `BundledColorwaySource`, `ColorwayCatalog`.
- `shared/composeResources/files/colorways/index.json` (`{"colorways":["indigo","vampire","emerald"]}`),
  `indigo.json`, `vampire.json` (overrides carrying current values), `emerald.json`.
- `shared/test/ColorwayAdapterTest.kt` — hex parsing, expansion, derived-light contrast, override precedence,
  malformed-file skip, emerald tokens.
- `colorway-plan.md` (this file).

Changed: `SakuColorways.kt`, `SakuColors.kt`, `SakuTheme.kt`, `SakuAppearance.kt`, `SakuApp.kt`,
`AppearanceSection.kt`, `SakuStrings.kt` / `SakuStringsProvider.kt`, `values*/strings.xml`,
`AiPlannerScreen.kt`, `desktopApp/src/main.kt`, `desktopApp/src/Screenshot.kt`, `design/colorways.css`,
`design/design-system.md`, `README.md` (add plan link).

## Implementation order

1. `ColorwayMath` + hex parsing + tests.
2. `ColorwayTokens` + `ColorwayJson` reader + tests.
3. `ColorwayAdapter` expansion, overrides, derived light + tests.
4. JSON files: `indigo.json` / `vampire.json` from the current Kotlin values, `emerald.json`, `index.json`.
5. `ColorwaySource` / `BundledColorwaySource` / `ColorwayCatalog`.
6. Swap the enum model for the data class and fix every call site (theme, appearance, settings, strings,
   previews, desktop args, harness, AiPlanner hard-coded palette).
7. Sync `design/colorways.css` / `design-system.md` / README.
8. Verify.

## Decisions

| Question | Decision |
| --- | --- |
| File layout | One JSON per colorway under `composeResources/files/colorways/`, listed in `index.json`; `ColorwaySource` interface so a user-import source can be added later. |
| Schema | Compact nine-token semantic blocks (`background`, `surface`, `border`, `text`, `mutedText`, `accent`, `positive`, `negative`, `pending`) — not the full CSS custom-property set. |
| Exact fidelity | Optional `overrides` map with Material slot names, applied after expansion; Indigo/Vampire migrate through it unchanged. |
| Missing mode | Derive the missing block from the other by inverting lightness and preserving hues. |
| New colorway | `Emerald`, dark block from the supplied palette, derived light block written into `emerald.json`. |
| Existing colorways | Indigo and Vampire move to JSON too; no hard-coded palettes left in Kotlin. |
| Labels | `title` / `vibe` come from JSON; per-colorway strings are removed from all locales. The three `themeSystem/themeLight/themeDark` strings stay for the header toggle's label. |
| Light/dark control | Header `SakuThemeToggle` only (cycles System → Light → Dark); settings shows colorway chips only and no mode chips. |
| Pending | New `SakuSemanticColors.pending`; `warning`/tertiary follow the same token. |
| Loading | Async once at the shell; built-in Indigo fallback until the catalog resolves. |
| Bad file | File is skipped, others still load. |
| Persistence | Unchanged — colorway choice stays in memory this pass. |

## Verification

- `./kotlin build` and the shared tests (`./kotlin test`), including the new adapter tests.
- Launch desktop directly on the new colorway to eyeball both modes:
  `./kotlin run -m desktopApp -- --route settings --appearance dark --colorway emerald` and `--appearance light`.
- Settings appearance card shows colorway chips only (no System/Light/Dark chips); the header toggle
  still cycles System → Light → Dark and drives the resolved scheme.
- Confirm Indigo and Vampire still render identically (overrides) by checking their expanded palettes in
  the adapter test against the previous Kotlin values.
- Screenshot harness is **not** run without asking (per AGENTS.md).

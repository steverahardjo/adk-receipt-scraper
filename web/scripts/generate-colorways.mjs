// Generates CSS custom properties from the shared Kotlin colorway JSON files.
// Mirrors mobile-frontend/shared/src/designsystem/colorway/ColorwayAdapter.kt so the
// desktop web theme stays in lockstep with the mobile apps.
import { readFile, writeFile, mkdir } from 'node:fs/promises'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const here = dirname(fileURLToPath(import.meta.url))
const colorwayDir = join(here, '../../mobile-frontend/shared/composeResources/files/colorways')
const outFile = join(here, '../src/styles/colorways.generated.css')

const hexToRgb = (value) => {
  const hex = value.trim().replace(/^#/, '')
  if (![3, 6, 8].includes(hex.length) || !/^[0-9a-f]+$/i.test(hex)) {
    throw new Error(`Not a CSS hex colour: "${value}"`)
  }
  const expanded = hex.length === 3 ? [...hex].map((c) => c + c).join('') : hex
  return {
    r: parseInt(expanded.slice(0, 2), 16),
    g: parseInt(expanded.slice(2, 4), 16),
    b: parseInt(expanded.slice(4, 6), 16),
  }
}
const rgbToHex = ({ r, g, b }) =>
  '#' + [r, g, b].map((n) => Math.round(n).toString(16).padStart(2, '0')).join('').toUpperCase()
const mix = (a, b, amount) => {
  const t = Math.max(0, Math.min(1, amount))
  return {
    r: a.r + (b.r - a.r) * t,
    g: a.g + (b.g - a.g) * t,
    b: a.b + (b.b - a.b) * t,
  }
}
const WHITE = { r: 255, g: 255, b: 255 }
const BLACK = { r: 0, g: 0, b: 0 }
const INK = hexToRgb('#0B0D0F')
const luminance = (c) => {
  const lin = (v) => {
    const x = v / 255
    return x <= 0.03928 ? x / 12.92 : ((x + 0.055) / 1.055) ** 2.4
  }
  return 0.2126 * lin(c.r) + 0.7152 * lin(c.g) + 0.0722 * lin(c.b)
}
const contrast = (a, b) => {
  const [hi, lo] = [luminance(a), luminance(b)].sort((x, y) => y - x)
  return (hi + 0.05) / (lo + 0.05)
}
const onColor = (bg) => (contrast(WHITE, bg) >= contrast(INK, bg) ? WHITE : INK)
const readable = (color, background, min = 4.5) => {
  if (contrast(color, background) >= min) return color
  const toward = luminance(background) < 0.5 ? WHITE : BLACK
  let current = color
  for (let i = 0; i < 100; i++) {
    current = mix(current, toward, 0.02)
    if (contrast(current, background) >= min) return current
  }
  return current
}

const expandMode = (mode, isDark) => {
  const tokens = {
    background: hexToRgb(mode.background),
    surface: hexToRgb(mode.surface),
    border: hexToRgb(mode.border),
    text: hexToRgb(mode.text),
    mutedText: hexToRgb(mode.mutedText),
    accent: hexToRgb(mode.accent),
    positive: hexToRgb(mode.positive),
    negative: hexToRgb(mode.negative),
    pending: hexToRgb(mode.pending),
  }
  const { accent, surface, background, text, positive, negative, pending } = tokens
  const lowest = isDark ? mix(surface, BLACK, 0.06) : mix(surface, WHITE, 0.06)
  const low = isDark ? mix(surface, BLACK, 0.03) : mix(surface, WHITE, 0.03)
  const high = isDark ? mix(surface, WHITE, 0.05) : mix(surface, BLACK, 0.05)
  const highest = isDark ? mix(surface, WHITE, 0.09) : mix(surface, BLACK, 0.09)
  const secondary = mix(accent, surface, 0.55)
  const secondaryContainer = mix(accent, surface, 0.8)
  const outline = mix(tokens.border, tokens.mutedText, 0.55)
  const errorContainer = mix(negative, surface, 0.72)
  const warningContainer = mix(pending, surface, 0.72)
  const successContainer = mix(positive, surface, 0.72)

  const scheme = {
    primary: accent,
    onPrimary: onColor(accent),
    primaryContainer: accent,
    onPrimaryContainer: onColor(accent),
    inversePrimary: mix(accent, text, 0.45),
    secondary,
    onSecondary: onColor(secondary),
    secondaryContainer,
    onSecondaryContainer: text,
    tertiary: pending,
    onTertiary: onColor(pending),
    tertiaryContainer: warningContainer,
    onTertiaryContainer: onColor(warningContainer),
    error: negative,
    onError: onColor(negative),
    errorContainer,
    onErrorContainer: onColor(errorContainer),
    background,
    onBackground: text,
    surface,
    onSurface: text,
    surfaceBright: mix(surface, WHITE, 0.12),
    surfaceDim: isDark ? background : mix(surface, BLACK, 0.08),
    surfaceContainerLowest: lowest,
    surfaceContainerLow: low,
    surfaceContainer: surface,
    surfaceContainerHigh: high,
    surfaceContainerHighest: highest,
    surfaceVariant: mix(surface, tokens.border, 0.5),
    onSurfaceVariant: tokens.mutedText,
    outline,
    outlineVariant: tokens.border,
    inverseSurface: text,
    inverseOnSurface: background,
    scrim: BLACK,
    surfaceTint: accent,
    success: positive,
    onSuccess: onColor(positive),
    successContainer,
    onSuccessContainer: onColor(successContainer),
    warning: pending,
    onWarning: onColor(pending),
    warningContainer,
    onWarningContainer: onColor(warningContainer),
    positive,
    negative,
    pending,
  }
  for (const [key, value] of Object.entries(mode.overrides ?? {})) {
    if (!(key in scheme)) throw new Error(`Unknown colorway override "${key}"`)
    scheme[key] = hexToRgb(value)
  }
  return scheme
}

const variablesFor = (s) => {
  const v = {
    '--background': s.background,
    '--foreground': s.onBackground,
    '--card': s.surfaceContainerLow,
    '--card-foreground': s.onSurface,
    '--popover': s.surfaceContainerHigh,
    '--popover-foreground': s.onSurface,
    '--primary': s.primary,
    '--primary-foreground': s.onPrimary,
    '--secondary': s.secondaryContainer,
    '--secondary-foreground': s.onSecondaryContainer,
    '--muted': s.surfaceContainerHigh,
    '--muted-foreground': s.onSurfaceVariant,
    '--accent': s.surfaceContainerHigh,
    '--accent-foreground': s.onSurface,
    '--destructive': s.error,
    '--destructive-foreground': s.onError,
    '--border': s.outlineVariant,
    '--input': s.outlineVariant,
    '--ring': s.primary,
    '--chart-1': s.primary,
    '--chart-2': s.positive,
    '--chart-3': s.pending,
    '--chart-4': s.secondary,
    '--chart-5': s.negative,
    '--sidebar': s.surfaceContainerLowest,
    '--sidebar-foreground': s.onSurface,
    '--sidebar-primary': s.primary,
    '--sidebar-primary-foreground': s.onPrimary,
    '--sidebar-accent': s.secondaryContainer,
    '--sidebar-accent-foreground': s.onSecondaryContainer,
    '--sidebar-border': s.outlineVariant,
    '--sidebar-ring': s.primary,
    '--saku-accent': s.primaryContainer,
    '--saku-on-accent': s.onPrimaryContainer,
    '--saku-positive': s.positive,
    '--saku-negative': s.negative,
    '--saku-pending': s.pending,
    '--saku-success': s.success,
    '--saku-success-container': s.successContainer,
    '--saku-on-success-container': s.onSuccessContainer,
    '--saku-warning': s.warning,
    '--saku-warning-container': s.warningContainer,
    '--saku-on-warning-container': s.onWarningContainer,
    '--saku-error-container': s.errorContainer,
    '--saku-on-error-container': s.onErrorContainer,
    '--surface-lowest': s.surfaceContainerLowest,
    '--surface-low': s.surfaceContainerLow,
    '--surface': s.surface,
    '--surface-container': s.surfaceContainer,
    '--surface-high': s.surfaceContainerHigh,
    '--surface-highest': s.surfaceContainerHighest,
    '--outline': s.outline,
    '--outline-variant': s.outlineVariant,
  }
  return Object.entries(v)
    .map(([key, value]) => `  ${key}: ${typeof value === 'string' ? value : rgbToHex(value)};`)
    .join('\n')
}

const index = JSON.parse(await readFile(join(colorwayDir, 'index.json'), 'utf8'))
let css = `/* Generated by scripts/generate-colorways.mjs — do not edit by hand. */\n`

for (const id of index.colorways) {
  const doc = JSON.parse(await readFile(join(colorwayDir, `${id}.json`), 'utf8'))
  const light = expandMode(doc.light, false)
  const dark = expandMode(doc.dark, true)
  const lightSelector = id === index.colorways[0] ? `:root,\n[data-colorway='${id}']` : `[data-colorway='${id}']`
  css += `\n${lightSelector} {\n${variablesFor(light)}\n}\n`
  css += `\n.dark${id === index.colorways[0] ? `,\n.dark[data-colorway='${id}']` : `[data-colorway='${id}']`} {\n${variablesFor(dark)}\n}\n`
}

await mkdir(dirname(outFile), { recursive: true })
await writeFile(outFile, css)
console.log(`wrote ${outFile}`)

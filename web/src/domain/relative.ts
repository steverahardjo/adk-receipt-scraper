export type RelativeUnit = 'day' | 'week' | 'month'

export type RelativeDay =
  | { kind: 'today' }
  | { kind: 'tomorrow' }
  | { kind: 'yesterday' }
  | { kind: 'in'; count: number; unit: RelativeUnit }
  | { kind: 'ago'; count: number; unit: RelativeUnit }

export function unitWord(unit: RelativeUnit, count: number): string {
  return count === 1 ? unit : `${unit}s`
}

/** Resolve a day distance to the shared relative-day shape. */
export function relativeDay(days: number, rounded = false): RelativeDay {
  if (days === 0) return { kind: 'today' }
  if (days === 1) return { kind: 'tomorrow' }
  if (days === -1) return { kind: 'yesterday' }
  const magnitude = Math.abs(days)
  let count: number
  let unit: RelativeUnit
  if (!rounded || magnitude < 14) {
    count = magnitude
    unit = 'day'
  } else if (magnitude < 60) {
    count = Math.floor((magnitude + 3) / 7)
    unit = 'week'
  } else {
    count = Math.floor((magnitude + 15) / 30)
    unit = 'month'
  }
  return days > 0 ? { kind: 'in', count, unit } : { kind: 'ago', count, unit }
}

/** English rendering of a relative day: `today`, `in 2 weeks`, `9 days ago`. */
export function relativeLabel(days: number, rounded = false): string {
  const relative = relativeDay(days, rounded)
  switch (relative.kind) {
    case 'today':
      return 'today'
    case 'tomorrow':
      return 'tomorrow'
    case 'yesterday':
      return 'yesterday'
    case 'in':
      return `in ${relative.count} ${unitWord(relative.unit, relative.count)}`
    case 'ago':
      return `${relative.count} ${unitWord(relative.unit, relative.count)} ago`
  }
}

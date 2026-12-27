import { CalendarDay, CalendarMonth, sampleToday } from '@/domain/date'

export function parseDayInput(value: string, fallback?: CalendarDay): CalendarDay | null {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) return fallback ?? null
  try {
    return CalendarDay.fromISO(value)
  } catch {
    return fallback ?? null
  }
}

export function parseMonthInput(value: string): CalendarMonth | null {
  if (!/^\d{4}-\d{2}$/.test(value)) return null
  const [year, month] = value.split('-').map(Number)
  if (month < 1 || month > 12) return null
  return new CalendarMonth(year, month)
}

export function sampleTodayInput(): string {
  return sampleToday.key
}

export function sampleMonthInput(): string {
  return `${sampleToday.year}-${String(sampleToday.month).padStart(2, '0')}`
}

let counter = 0
export function localId(prefix: string): string {
  counter += 1
  return `${prefix}-${Date.now().toString(36)}-${counter}`
}

export function currentTimeLabel(): string {
  const now = new Date()
  return `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
}

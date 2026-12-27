const MONTH_NAMES = [
  'January', 'February', 'March', 'April', 'May', 'June',
  'July', 'August', 'September', 'October', 'November', 'December',
]
const WEEKDAY_SHORT = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']

export function isLeapYear(year: number): boolean {
  return year % 4 === 0 && (year % 100 !== 0 || year % 400 === 0)
}

export function daysInMonth(year: number, month: number): number {
  if (month === 2) return isLeapYear(year) ? 29 : 28
  return [4, 6, 9, 11].includes(month) ? 30 : 31
}

export function monthName(month: number): string {
  return MONTH_NAMES[Math.min(11, Math.max(0, month - 1))]
}

export function monthShort(month: number): string {
  return monthName(month).slice(0, 3)
}

function daysFromCivil(year: number, month: number, day: number): number {
  const y = month <= 2 ? year - 1 : year
  const era = Math.floor((y >= 0 ? y : y - 399) / 400)
  const yearOfEra = y - era * 400
  const dayOfYear = Math.floor((153 * (month + (month > 2 ? -3 : 9)) + 2) / 5) + day - 1
  const dayOfEra = yearOfEra * 365 + Math.floor(yearOfEra / 4) - Math.floor(yearOfEra / 100) + dayOfYear
  return era * 146_097 + dayOfEra - 719_468
}

function civilFromDays(days: number): [number, number, number] {
  const z = days + 719_468
  const era = Math.floor((z >= 0 ? z : z - 146_096) / 146_097)
  const dayOfEra = z - era * 146_097
  const yearOfEra = Math.floor(
    (dayOfEra - Math.floor(dayOfEra / 1460) + Math.floor(dayOfEra / 36524) - Math.floor(dayOfEra / 146096)) / 365,
  )
  const dayOfYear = dayOfEra - (365 * yearOfEra + Math.floor(yearOfEra / 4) - Math.floor(yearOfEra / 100))
  const monthIndex = Math.floor((5 * dayOfYear + 2) / 153)
  const day = dayOfYear - Math.floor((153 * monthIndex + 2) / 5) + 1
  const month = monthIndex < 10 ? monthIndex + 3 : monthIndex - 9
  return [month <= 2 ? yearOfEra + era * 400 + 1 : yearOfEra + era * 400, month, day]
}

/** A civil date with no time or zone. Matches the Kotlin `CalendarDay`. */
export class CalendarDay {
  readonly year: number
  readonly month: number
  readonly day: number

  constructor(year: number, month: number, day: number) {
    if (month < 1 || month > 12) throw new Error(`month out of range: ${month}`)
    if (day < 1 || day > daysInMonth(year, month)) throw new Error(`day out of range: ${year}-${month}-${day}`)
    this.year = year
    this.month = month
    this.day = day
  }

  get key(): string {
    return `${this.year}-${String(this.month).padStart(2, '0')}-${String(this.day).padStart(2, '0')}`
  }

  get epochDays(): number {
    return daysFromCivil(this.year, this.month, this.day)
  }

  /** Monday = 0 … Sunday = 6. */
  get weekdayIndex(): number {
    return (((this.epochDays + 3) % 7) + 7) % 7
  }

  get weekdayShort(): string {
    return WEEKDAY_SHORT[this.weekdayIndex]
  }

  get label(): string {
    return `${this.weekdayShort} ${this.day} ${monthShort(this.month)}`
  }

  get monthLabel(): string {
    return monthShort(this.month)
  }

  get longLabel(): string {
    return `${this.label} ${this.year}`
  }

  plusDays(days: number): CalendarDay {
    const [year, month, day] = civilFromDays(this.epochDays + days)
    return new CalendarDay(year, month, day)
  }

  daysUntil(other: CalendarDay): number {
    return other.epochDays - this.epochDays
  }

  plusMonths(months: number): CalendarDay {
    const target = CalendarMonth.of(this).plusMonths(months)
    return new CalendarDay(target.year, target.month, Math.min(this.day, target.daysInMonth))
  }

  compareTo(other: CalendarDay): number {
    return this.epochDays - other.epochDays
  }

  equals(other: CalendarDay): boolean {
    return this.year === other.year && this.month === other.month && this.day === other.day
  }

  toString(): string {
    return this.key
  }

  toDate(): Date {
    return new Date(this.year, this.month - 1, this.day)
  }

  toISO(): string {
    return this.key
  }

  static fromISO(value: string): CalendarDay {
    const [year, month, day] = value.split('-').map(Number)
    return new CalendarDay(year, month, day)
  }
}

export function day(year: number, month: number, dayOfMonth: number): CalendarDay {
  return new CalendarDay(year, month, dayOfMonth)
}

export class CalendarMonth {
  readonly year: number
  readonly month: number

  constructor(year: number, month: number) {
    if (month < 1 || month > 12) throw new Error(`month out of range: ${month}`)
    this.year = year
    this.month = month
  }

  get daysInMonth(): number {
    return daysInMonth(this.year, this.month)
  }

  get leadingBlanks(): number {
    return new CalendarDay(this.year, this.month, 1).weekdayIndex
  }

  days(): CalendarDay[] {
    return Array.from({ length: this.daysInMonth }, (_, index) => new CalendarDay(this.year, this.month, index + 1))
  }

  get label(): string {
    return `${monthName(this.month)} ${this.year}`
  }

  get shortLabel(): string {
    return `${monthShort(this.month)} ${this.year}`
  }

  get key(): string {
    return `${this.year}-${String(this.month).padStart(2, '0')}`
  }

  previous(): CalendarMonth {
    return this.month === 1 ? new CalendarMonth(this.year - 1, 12) : new CalendarMonth(this.year, this.month - 1)
  }

  next(): CalendarMonth {
    return this.month === 12 ? new CalendarMonth(this.year + 1, 1) : new CalendarMonth(this.year, this.month + 1)
  }

  plusMonths(months: number): CalendarMonth {
    const index = this.year * 12 + (this.month - 1) + months
    return new CalendarMonth(Math.floor(index / 12), (index % 12) + 1)
  }

  monthsUntil(other: CalendarMonth): number {
    return other.year * 12 + other.month - (this.year * 12 + this.month)
  }

  contains(value: CalendarDay): boolean {
    return value.year === this.year && value.month === this.month
  }

  compareTo(other: CalendarMonth): number {
    return this.year - other.year || this.month - other.month
  }

  equals(other: CalendarMonth): boolean {
    return this.year === other.year && this.month === other.month
  }

  static of(value: CalendarDay): CalendarMonth {
    return new CalendarMonth(value.year, value.month)
  }
}

export type PeriodSelection =
  | { kind: 'day'; day: CalendarDay }
  | { kind: 'range'; start: CalendarDay; end: CalendarDay }
  | { kind: 'month'; month: CalendarMonth }

export function dayPeriod(value: CalendarDay): PeriodSelection {
  return { kind: 'day', day: value }
}

export function rangePeriod(a: CalendarDay, b: CalendarDay): PeriodSelection {
  return a.compareTo(b) <= 0 ? { kind: 'range', start: a, end: b } : { kind: 'range', start: b, end: a }
}

export function monthPeriod(month: CalendarMonth): PeriodSelection {
  return { kind: 'month', month }
}

export function periodContains(selection: PeriodSelection, value: CalendarDay): boolean {
  if (selection.kind === 'day') return selection.day.equals(value)
  if (selection.kind === 'month') return selection.month.contains(value)
  return selection.start.compareTo(value) <= 0 && selection.end.compareTo(value) >= 0
}

export function periodLabel(selection: PeriodSelection): string {
  if (selection.kind === 'day') return selection.day.label
  if (selection.kind === 'month') return selection.month.label
  const { start, end } = selection
  if (start.equals(end)) return start.label
  if (start.year === end.year && start.month === end.month) {
    return `${monthShort(start.month)} ${start.day} – ${end.day}`
  }
  return `${start.day} ${monthShort(start.month)} – ${end.day} ${monthShort(end.month)}`
}

export function periodFirst(selection: PeriodSelection): CalendarDay {
  if (selection.kind === 'day') return selection.day
  if (selection.kind === 'month') return new CalendarDay(selection.month.year, selection.month.month, 1)
  return selection.start
}

export function periodLast(selection: PeriodSelection): CalendarDay {
  if (selection.kind === 'day') return selection.day
  if (selection.kind === 'month') {
    return new CalendarDay(selection.month.year, selection.month.month, selection.month.daysInMonth)
  }
  return selection.end
}

/** The fixture "today": Sunday 13 December 2026. */
export const sampleToday = new CalendarDay(2026, 12, 13)
export const sampleMonth = CalendarMonth.of(sampleToday)
export const weekdayLabel = (index: number): string => WEEKDAY_SHORT[index] ?? ''

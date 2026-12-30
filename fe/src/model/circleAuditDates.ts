const DAY_MS = 24 * 60 * 60 * 1000

/** The KST calendar date of an instant, as YYYY-MM-DD. */
export function kstDateOf(instant: Date): string {
  const parts = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Seoul', year: 'numeric', month: '2-digit', day: '2-digit' })
    .formatToParts(instant)
  const part = (type: string) => parts.find((item) => item.type === type)?.value ?? ''
  return `${part('year')}-${part('month')}-${part('day')}`
}

/** The date `days` days before (or after, when negative) the YYYY-MM-DD date. */
function shiftDate(date: string, days: number): string {
  const [year, month, day] = date.split('-').map(Number)
  return new Date(Date.UTC(year, month - 1, day) + days * DAY_MS).toISOString().slice(0, 10)
}

/**
 * The recent range the list opens with: from the first day of the last `days` KST days through today, both inclusive.
 */
export function recentRangeOf(now: Date, days: number): { from: string; to: string } {
  const to = kstDateOf(now)
  return { from: shiftDate(to, -(days - 1)), to }
}

/** Whether the range can be asked of the server: from is not later than to. An empty end is an open end. */
export function isRangeValid(from: string | null, to: string | null): boolean {
  return from === null || to === null || from <= to
}

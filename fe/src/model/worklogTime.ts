import { STALL_REASON_LABEL, UNKNOWN_STALL_LABEL, WorklogEntryKind, type Worklog, type WorklogEntry } from './worklog.ts'
import { durationTextOf } from './worklogFormat.ts'

const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토']
const KST_OFFSET_MS = 9 * 60 * 60 * 1000

/**
 * The seconds of a KST date-time on its own clock, so two of them subtract as wall-clock times. A value with an offset is read by its
 * first 19 characters, which are already KST.
 */
export function clockSecondsOf(text: string): number {
  const [date, time] = text.slice(0, 19).split('T')
  const [year, month, day] = date.split('-').map(Number)
  const [hour, minute, second] = time.split(':').map(Number)
  return Date.UTC(year, month - 1, day, hour, minute, second) / 1000
}

/** The clock of a date-time as `10:35`. */
export function clockOf(text: string): string {
  return text.slice(11, 16)
}

/** The date of a date-time as `2026-12-31`. */
export function dateOf(text: string): string {
  return text.slice(0, 10)
}

/** The date and clock of a date-time as `2026-12-31 10:35`, as written, without a time-zone conversion. */
export function dateTimeTextOf(text: string): string {
  return `${dateOf(text)} ${clockOf(text)}`
}

/** The day of a date as `2026-12-31 (목)`, the header the timeline shows above its entries. */
export function dayLabelOf(text: string): string {
  const [year, month, day] = dateOf(text).split('-').map(Number)
  return `${dateOf(text)} (${WEEKDAYS[new Date(Date.UTC(year, month - 1, day)).getUTCDay()]})`
}

/** The KST date of an instant, as `2026-12-31`. */
export function todayKstOf(instant: Date): string {
  return new Date(instant.getTime() + KST_OFFSET_MS).toISOString().slice(0, 10)
}

/** The stalled time of a worklog that the timeline does not list: its stalled total less the STALLED entries it shows. */
export function shortStallSecondsOf(worklog: Worklog): number {
  const listed = worklog.entries
    .filter((entry) => entry.kind === WorklogEntryKind.STALLED)
    .reduce((sum, entry) => sum + entry.durationSeconds, 0)
  return Math.max(0, worklog.totals.stalledSeconds - listed)
}

/** The last time anyone recorded work: the latest end of an entry, not the end of the last one in the list. */
export function lastRecordedOf(entries: readonly WorklogEntry[]): string | null {
  let latest: string | null = null
  for (const entry of entries) {
    if (latest === null || clockSecondsOf(entry.endedDate) > clockSecondsOf(latest)) {
      latest = entry.endedDate
    }
  }
  return latest
}

/** The entries in the order they started. */
export function sortedByStartOf(entries: readonly WorklogEntry[]): WorklogEntry[] {
  return [...entries].sort((left, right) => clockSecondsOf(left.startedDate) - clockSecondsOf(right.startedDate))
}

/** One part of the stalled time: its label and seconds. */
export interface StallPart {
  label: string
  seconds: number
}

/** The stalled time by reason, longest first; the short stops under 2 minutes, labelled 짧은 멈춤, are the last part. Zero parts are left out. */
export function stallPartsOf(worklog: Worklog): StallPart[] {
  const byReason = new Map<string, number>()
  for (const entry of worklog.entries) {
    if (entry.kind === WorklogEntryKind.STALLED) {
      const label = entry.stallReason === null ? UNKNOWN_STALL_LABEL : STALL_REASON_LABEL[entry.stallReason]
      byReason.set(label, (byReason.get(label) ?? 0) + entry.durationSeconds)
    }
  }
  const parts = [...byReason.entries()]
    .map(([label, seconds]) => ({ label, seconds }))
    .sort((left, right) => right.seconds - left.seconds)
  return [...parts, { label: '짧은 멈춤', seconds: shortStallSecondsOf(worklog) }].filter((part) => part.seconds > 0)
}

/** A stalled part as text, such as `확인 대기 1시간 10분`. */
export function stallPartTextOf(part: StallPart): string {
  return `${part.label} ${durationTextOf(part.seconds)}`
}

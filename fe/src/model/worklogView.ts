import {
  STALL_REASON_LABEL,
  UNKNOWN_STALL_LABEL,
  WorklogEntryKind,
  WorklogStatus,
  type Worklog,
  type WorklogEntry,
  type WorklogSummary,
} from './worklog.ts'
import { durationTextOf } from './worklogFormat.ts'
import { clockOf, dateOf, dayLabelOf, lastRecordedOf, sortedByStartOf } from './worklogTime.ts'

/** One row of the timeline: a day header, or an entry. */
export type TimelineRow = { kind: 'day'; label: string } | { kind: 'entry'; entry: WorklogEntry }

/** The timeline rows of the entries in start order, with a day header before the first entry of each day. */
export function timelineRowsOf(entries: readonly WorklogEntry[]): TimelineRow[] {
  const rows: TimelineRow[] = []
  let day: string | null = null
  for (const entry of sortedByStartOf(entries)) {
    if (dateOf(entry.startedDate) !== day) {
      day = dateOf(entry.startedDate)
      rows.push({ kind: 'day', label: dayLabelOf(entry.startedDate) })
    }
    rows.push({ kind: 'entry', entry })
  }
  return rows
}

/** The worklog that is open, or else the most recent one: the one the list opens when the reader has not chosen. */
export function initialExpandedOf(worklogs: readonly WorklogSummary[]): ReadonlySet<number> {
  const chosen = worklogs.find((worklog) => worklog.status === WorklogStatus.OPEN) ?? worklogs[0]
  return new Set(chosen === undefined ? [] : [chosen.id])
}

/** The totals of a completed worklog on one line, for when the list folds it. */
export function totalsLineOf(summary: WorklogSummary): string {
  const { totalSeconds, workedSeconds, stalledSeconds } = summary.totals
  const total = durationTextOf(totalSeconds)
  return `전체 ${total} · 일한 시간 ${durationTextOf(workedSeconds)} · 멈춘 시간 ${durationTextOf(stalledSeconds)}`
}

/** The last record as the screen writes it, `10:35` or with its date `2027-01-01 00:10` when that is not today; null when none. */
export function lastRecordedLabelOf(entries: readonly WorklogEntry[], today: string): string | null {
  const last = lastRecordedOf(entries)
  if (last === null) {
    return null
  }
  return dateOf(last) === today ? clockOf(last) : `${dateOf(last)} ${clockOf(last)}`
}

/**
 * The question before a completion: it says the worklog cannot be added to afterwards, gives the last record, and names the decisions
 * that wait for approval when there are some.
 */
export function completionQuestionOf(worklog: Worklog, pendingDecisions: number, today: string): string {
  const last = lastRecordedLabelOf(worklog.entries, today)
  const lastText = last === null ? '' : ` 마지막 기록은 ${last}입니다.`
  const pending = pendingDecisions > 0 ? ` 승인을 기다리는 결정 ${pendingDecisions}개가 있습니다.` : ''
  const warning = '이 작업을 완료할까요? 완료하면 되돌릴 수 없고 기록을 더할 수 없습니다.'
  return `${warning} 에이전트가 아직 기록하지 않은 작업은 빠집니다.${lastText}${pending}`
}
/** The name of who worked an entry: the agent of an AGENT entry, the person of a HUMAN one (`사용자` when it is not named). */
export function actorNameOf(entry: WorklogEntry): string {
  if (entry.kind === WorklogEntryKind.AGENT) {
    return entry.agentName ?? '에이전트'
  }
  return entry.actor ?? '사용자'
}

/** The time an entry took as the timeline shows it: an agent's active time when it has one, otherwise its whole span. */
export function durationLabelOf(entry: WorklogEntry): string {
  if (entry.kind === WorklogEntryKind.AGENT && entry.activeSeconds !== null) {
    return `활동 ${durationTextOf(entry.activeSeconds)}`
  }
  return durationTextOf(entry.durationSeconds)
}

/** The reason of a stalled entry as its label, or the unknown label when it has none. */
export function stallReasonLabelOf(entry: WorklogEntry): string {
  return entry.stallReason === null ? UNKNOWN_STALL_LABEL : STALL_REASON_LABEL[entry.stallReason]
}

/** The last record of an open worklog, with its date only when it is not today; none when nothing is recorded yet. */
export function lastRecordedTextOf(entries: readonly WorklogEntry[], today: string): string {
  const last = lastRecordedOf(entries)
  if (last === null) {
    return '아직 기록된 작업이 없습니다.'
  }
  const day = dateOf(last) === today ? '' : `${dateOf(last)} `
  return `마지막 기록 ${day}${clockOf(last)} · 합계와 멈춘 시간은 완료하면 계산됩니다.`
}

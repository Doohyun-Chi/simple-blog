import type { DecisionChannel, StatusTone } from './Decision.ts'

/** Values of `WorklogStatus`. */
export const WorklogStatus = { OPEN: 'OPEN', COMPLETED: 'COMPLETED' } as const
export type WorklogStatus = (typeof WorklogStatus)[keyof typeof WorklogStatus]

/** Values of `WorklogEntryKind`: an AGENT or HUMAN interval, or a STALLED gap made at the completion. */
export const WorklogEntryKind = { AGENT: 'AGENT', HUMAN: 'HUMAN', STALLED: 'STALLED' } as const
export type WorklogEntryKind = (typeof WorklogEntryKind)[keyof typeof WorklogEntryKind]

/** Values of `WorklogStage`. */
export const WorklogStage = {
  DESIGN: 'DESIGN',
  SPEC: 'SPEC',
  BE: 'BE',
  FE: 'FE',
  REVIEW: 'REVIEW',
  FIX: 'FIX',
  USER_CHECK: 'USER_CHECK',
  RELEASE: 'RELEASE',
  RETRO: 'RETRO',
} as const
export type WorklogStage = (typeof WorklogStage)[keyof typeof WorklogStage]

/** Values of `StallReason`: why nobody worked in a gap. */
export const StallReason = { DECISION: 'DECISION', APPROVAL: 'APPROVAL', CHECK: 'CHECK', REVIEW: 'REVIEW' } as const
export type StallReason = (typeof StallReason)[keyof typeof StallReason]

/** Values of `WorklogRefKind`. */
export const WorklogRefKind = { COMMIT: 'COMMIT', PR: 'PR', DECISION: 'DECISION' } as const
export type WorklogRefKind = (typeof WorklogRefKind)[keyof typeof WorklogRefKind]

/** The totals of a worklog (`WorklogTotals`), in seconds. */
export interface WorklogTotals {
  totalSeconds: number
  workedSeconds: number
  stalledSeconds: number
}

/** One worklog without its timeline (`WorklogSummary`). Dates are KST without an offset. */
export interface WorklogSummary {
  id: number
  title: string
  status: WorklogStatus
  createdDate: string
  completedDate: string | null
  completedChannel: DecisionChannel | null
  completedBy: string | null
  entryCount: number
  totals: WorklogTotals
}

/** The calls and tokens of one model (`WorklogUsage`). */
export interface WorklogUsage {
  model: string
  callCount: number
  outputTokens: number
  cacheReadTokens: number
  cacheWriteTokens: number
  uncachedInputTokens: number
}

/** A reference of an entry or a gap (`WorklogRef`). */
export interface WorklogRef {
  kind: WorklogRefKind
  value: string | null
  decisionId: number | null
  issueId: number | null
  /** The number of that issue, the one people see; null when the reference is not to a decision. */
  issueNumber: number | null
  question: string | null
}

/** One interval of a timeline (`WorklogEntry`). */
export interface WorklogEntry {
  id: number
  kind: WorklogEntryKind
  stage: WorklogStage | null
  summary: string | null
  stallReason: StallReason | null
  actor: string | null
  agentName: string | null
  startedDate: string
  endedDate: string
  durationSeconds: number
  activeSeconds: number | null
  usage: WorklogUsage[]
  refs: WorklogRef[]
}

/** The time and tokens of one agent (`WorklogAgent`). */
export interface WorklogAgent {
  agentName: string
  durationSeconds: number
  activeSeconds: number
  usage: WorklogUsage[]
}

/** A stretch in which nobody worked (`WorklogGap`). */
export interface WorklogGap {
  startedDate: string
  endedDate: string
  reason: StallReason | null
  refs: WorklogRef[]
}

/** One worklog with its timeline (`Worklog`). */
export interface Worklog extends WorklogSummary {
  entries: WorklogEntry[]
  agents: WorklogAgent[]
  gaps: WorklogGap[]
}

/** The list of a post (`WorklogList`), newest first. */
export interface WorklogList {
  worklogs: WorklogSummary[]
}

/** The label of each stall reason, shown next to its time. A gap without a reason is shown as `UNKNOWN_STALL_LABEL`. */
export const STALL_REASON_LABEL: { readonly [reason in StallReason]: string } = {
  [StallReason.DECISION]: '결정 대기',
  [StallReason.APPROVAL]: '승인 대기',
  [StallReason.CHECK]: '확인 대기',
  [StallReason.REVIEW]: '리뷰 대기',
}

export const UNKNOWN_STALL_LABEL = '사유 모름'

/** The label of each stage as the timeline shows it. */
export const WORKLOG_STAGE_LABEL: { readonly [stage in WorklogStage]: string } = {
  [WorklogStage.DESIGN]: '설계',
  [WorklogStage.SPEC]: 'Spec',
  [WorklogStage.BE]: 'BE',
  [WorklogStage.FE]: 'FE',
  [WorklogStage.REVIEW]: '리뷰',
  [WorklogStage.FIX]: '수정',
  [WorklogStage.USER_CHECK]: '사용자 확인',
  [WorklogStage.RELEASE]: '머지·배포',
  [WorklogStage.RETRO]: '회고',
}

/** The label and tone of each worklog status, shown next to its title. */
export const WORKLOG_STATUS_LABEL: { readonly [status in WorklogStatus]: { label: string; tone: StatusTone } } = {
  [WorklogStatus.OPEN]: { label: '진행 중', tone: 'accent' },
  [WorklogStatus.COMPLETED]: { label: '완료', tone: 'success' },
}

/** The value a worklog's timeline is read for: it changes when an entry is added or the worklog is completed. */
export function revisionOf(worklog: Pick<WorklogSummary, 'entryCount' | 'status'>): string {
  return `${worklog.entryCount}:${worklog.status}`
}

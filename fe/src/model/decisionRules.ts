import { AuthorKind } from './Comment.ts'
import {
  DECISION_ACTION_LABEL, DECISION_STATUS_LABEL, DecisionAction, DecisionChannel, DecisionStatus,
  type DecisionEventRecord, type DecisionIssue, type DecisionRecord, type DecisionSync, type StatusTone,
} from './Decision.ts'

const MINUTE_MS = 60 * 1000
const HOUR_MS = 60 * MINUTE_MS
const DAY_MS = 24 * HOUR_MS

/** The longest question, and the longest content or rationale of a decision, that the backend keeps (be/apispec.yaml). */
export const QUESTION_MAX = 1000
export const CONTENT_MAX = 4000

/** What a write says when the session expired: it is not saved, and the text stays in the form. */
export const SIGNED_OUT_TEXT = '로그인이 만료되었습니다. 다시 로그인한 뒤 보내 주세요.'

/** What a failed write says in place of the change it tried to make. */
export const FAILED_WRITE_TEXT = '저장하지 못했습니다. 다시 시도해 주세요.'

/** What a row says when the latest decision was revoked and no new one replaced it. */
const NO_LIVE_TEXT = '유효한 결정이 없습니다. 에이전트의 새 제안을 기다립니다.'

const CHANNEL_NAME: { readonly [channel in DecisionChannel]: string } = {
  [DecisionChannel.WEB]: '웹',
  [DecisionChannel.CONSOLE]: '콘솔 답변',
  [DecisionChannel.MCP]: 'MCP',
}

/** The actions that the thread lists under a decision, as its history. */
const HISTORY_ACTIONS: readonly DecisionAction[] = [DecisionAction.APPROVE, DecisionAction.REVOKE, DecisionAction.APPLY]

/** The two turns a person can have on an issue: approve a PENDING decision, or answer an agent's question that has no decision. */
export const AnswerKind = { APPROVAL: 'approval', QUESTION: 'question' } as const
export type AnswerKind = (typeof AnswerKind)[keyof typeof AnswerKind]

/** The order of the full list: the newest issue first, or the oldest. */
export const ListOrder = { NEWEST: 'newest', OLDEST: 'oldest' } as const
export type ListOrder = (typeof ListOrder)[keyof typeof ListOrder]

/** A status as the screen shows it: its text and tone. */
export interface StatusLabel {
  label: string
  tone: StatusTone
}

/** The latest decision that is not an opinion. It is in force unless it is revoked. */
export function latestDecisionOf(issue: DecisionIssue): DecisionRecord | null {
  const rows = issue.decisions.filter((row) => row.status !== DecisionStatus.OPINION)
  return rows[rows.length - 1] ?? null
}

/** The decision in force: the latest one when it is not revoked. */
export function liveDecisionOf(issue: DecisionIssue): DecisionRecord | null {
  const latest = latestDecisionOf(issue)
  return latest !== null && latest.status !== DecisionStatus.REVOKED ? latest : null
}

/** Which turn a person has on the issue, or null when it is the agent's. */
export function answerKindOf(issue: DecisionIssue): AnswerKind | null {
  const live = liveDecisionOf(issue)
  if (live !== null) {
    return live.status === DecisionStatus.PENDING ? AnswerKind.APPROVAL : null
  }
  const asked = issue.authorKind === AuthorKind.AGENT && latestDecisionOf(issue) === null
  return asked ? AnswerKind.QUESTION : null
}

/** When the person's turn began: the PENDING decision's creation, else the question's. */
export function waitingSinceOf(issue: DecisionIssue): number {
  const live = liveDecisionOf(issue)
  const pending = live !== null && live.status === DecisionStatus.PENDING
  return Date.parse(pending ? live.createdDate : issue.createdDate)
}

function approvalFirst(issue: DecisionIssue): number {
  return answerKindOf(issue) === AnswerKind.APPROVAL ? 0 : 1
}

/** The issues to answer: approvals first, then questions, each in the order it has waited. */
export function answerListOf(issues: DecisionIssue[]): DecisionIssue[] {
  const ready = issues.filter((issue) => answerKindOf(issue) !== null)
  return ready.sort((left, right) => approvalFirst(left) - approvalFirst(right)
    || waitingSinceOf(left) - waitingSinceOf(right)
    || left.id - right.id)
}

/** The issues in the order of the full list. */
export function orderedIssuesOf(issues: DecisionIssue[], order: ListOrder): DecisionIssue[] {
  const ascending = [...issues].sort((left, right) => left.id - right.id)
  return order === ListOrder.NEWEST ? ascending.reverse() : ascending
}

/** The status a row of the full list shows: the latest decision's, or `답변 필요` for an agent's question with none. */
export function rowStatusOf(issue: DecisionIssue): StatusLabel | null {
  const latest = latestDecisionOf(issue)
  if (latest !== null) {
    return DECISION_STATUS_LABEL[latest.status]
  }
  return answerKindOf(issue) === AnswerKind.QUESTION ? { label: '답변 필요', tone: 'warning' } : null
}

/** The first line of the latest decision, for a row; the text that there is no decision in force when it was revoked. */
export function summaryOf(issue: DecisionIssue): string | null {
  const latest = latestDecisionOf(issue)
  if (latest === null) {
    return null
  }
  return latest.status === DecisionStatus.REVOKED ? NO_LIVE_TEXT : latest.content.split('\n')[0].trim()
}

/** How long a turn has waited, in words such as `12분째 대기`. */
export function waitingLabelOf(since: number, now: number): string {
  const elapsed = now - since
  if (elapsed < MINUTE_MS) {
    return '방금 올라옴'
  }
  if (elapsed < HOUR_MS) {
    return `${Math.floor(elapsed / MINUTE_MS)}분째 대기`
  }
  if (elapsed < DAY_MS) {
    return `${Math.floor(elapsed / HOUR_MS)}시간째 대기`
  }
  return `${Math.floor(elapsed / DAY_MS)}일째 대기`
}

function kstPartsOf(instant: Date, options: Intl.DateTimeFormatOptions): Record<string, string> {
  const format = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Seoul', hourCycle: 'h23', ...options })
  return Object.fromEntries(format.formatToParts(instant).map((part) => [part.type, part.value]))
}

/** The KST date and time of an instant, as `2027-01-01 10:32`. */
export function kstDateTimeOf(iso: string): string {
  const parts = kstPartsOf(new Date(iso), { year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })
  return `${parts.year}-${parts.month}-${parts.day} ${parts.hour}:${parts.minute}`
}

/** The KST clock of an instant, as `10:32:05`. */
export function kstClockOf(instant: Date): string {
  const parts = kstPartsOf(instant, { hour: '2-digit', minute: '2-digit', second: '2-digit' })
  return `${parts.hour}:${parts.minute}:${parts.second}`
}

/** Why a text cannot be sent, or null when it can. A blank text is empty; `emptyText` null means empty is allowed. */
export function textProblemOf(text: string, max: number, emptyText: string | null): string | null {
  if (text.trim() === '') {
    return emptyText
  }
  return text.length > max ? `${max}자 이하로 써 주세요.` : null
}

/** The name of a section: its heading text, without the `#` marks. */
export function sectionTitleOf(anchor: string): string {
  return anchor.replace(/^#+\s*/, '').trim()
}

/** The address of a section of the post: the reader opens at its heading. A heading that no longer exists opens the post. */
export function sectionHrefOf(slug: string, anchor: string): string {
  return `/post/${encodeURIComponent(slug)}#${encodeURIComponent(sectionTitleOf(anchor))}`
}

/** Whether the document has to be updated again: the synced decision is not the latest, or it was revoked. */
export function needsSyncOf(issue: DecisionIssue, synced: DecisionSync): boolean {
  const latest = latestDecisionOf(issue)
  return latest === null || latest.id !== synced.decisionId || latest.status === DecisionStatus.REVOKED
}

/** The state of the decision an open form was started on. When it changes, another channel has answered meanwhile. */
export function basisOf(issue: DecisionIssue): string {
  const latest = latestDecisionOf(issue)
  return latest === null ? 'none' : `${latest.id}:${latest.status}`
}

/** The name of whoever acted, as an author or an actor of an event shows it. */
export function authorNameOf(kind: AuthorKind, author: string | null, agentName: string | null): string {
  if (kind === AuthorKind.AGENT) {
    return agentName ?? '에이전트'
  }
  return author ?? '사용자'
}

function eventSummaryOf(event: DecisionEventRecord): string {
  const actor = authorNameOf(event.actorKind, event.actor, event.agentName)
  return [DECISION_ACTION_LABEL[event.action], actor, CHANNEL_NAME[event.channel]].join(' · ')
}

/** Whether an event changed a decision in force or history; an opinion's event does not. */
function changedDecisionOf(issue: DecisionIssue, event: DecisionEventRecord): boolean {
  if (event.decisionId === null) {
    return false
  }
  const row = issue.decisions.find((decision) => decision.id === event.decisionId)
  return row !== undefined && row.status !== DecisionStatus.OPINION
}

/** The latest change of a decision, as the line that says it was taken elsewhere, such as `승인 · 이름 · 콘솔 답변`. */
export function conflictSummaryOf(issue: DecisionIssue): string | null {
  const changes = issue.events.filter((event) => changedDecisionOf(issue, event))
  const last = changes[changes.length - 1]
  return last === undefined ? null : eventSummaryOf(last)
}

/** The message for a change that another channel made first: it says what was done, and that the text cannot be sent. */
export function conflictTextOf(issue: DecisionIssue): string {
  const summary = conflictSummaryOf(issue)
  const handled = summary === null ? '다른 곳에서 먼저 처리되었습니다.' : `다른 곳에서 먼저 처리되었습니다: ${summary}.`
  return `${handled} 이 내용으로는 보낼 수 없습니다.`
}

/** The events that changed a decision: approvals, revocations and applications. */
export function historyOf(issue: DecisionIssue, decisionId: number): DecisionEventRecord[] {
  return issue.events.filter((event) => event.decisionId === decisionId && HISTORY_ACTIONS.includes(event.action))
}

/** The line of one history event, such as `승인 · 이름 · 2027-01-01 10:32`. A console answer says so. */
export function historyLineOf(event: DecisionEventRecord): string {
  const actor = authorNameOf(event.actorKind, event.actor, event.agentName)
  const parts = [DECISION_ACTION_LABEL[event.action], actor, kstDateTimeOf(event.createdDate)]
  if (event.channel === DecisionChannel.CONSOLE) {
    parts.push(CHANNEL_NAME[DecisionChannel.CONSOLE])
  }
  return parts.join(' · ')
}

/** The last event of a decision made in the console (its creation, an approval, a revocation), or null when none was. */
export function consoleEventOf(issue: DecisionIssue, decisionId: number): DecisionEventRecord | null {
  const found = issue.events.filter((event) => event.decisionId === decisionId && event.channel === DecisionChannel.CONSOLE)
  return found[found.length - 1] ?? null
}

/** The highest event id of an issue, 0 when it has none: a later state of the issue has the higher one. */
export function lastEventIdOf(issue: DecisionIssue): number {
  return issue.events.reduce((highest, event) => Math.max(highest, event.id), 0)
}

/** Puts issues that a refresh or a write returned into the ones the screen holds, by id; the state with the later event wins. */
export function mergedIssuesOf(current: DecisionIssue[], incoming: DecisionIssue[]): DecisionIssue[] {
  const byId = new Map<number, DecisionIssue>(current.map((issue): [number, DecisionIssue] => [issue.id, issue]))
  incoming.forEach((issue) => {
    const held = byId.get(issue.id)
    if (held === undefined || lastEventIdOf(issue) >= lastEventIdOf(held)) {
      byId.set(issue.id, issue)
    }
  })
  return [...byId.values()]
}

/** The issues of the answer section: those a person has to answer, then those with a form open, which stay until it closes. */
export function answerCardsOf(issues: DecisionIssue[], pinned: ReadonlySet<number>): DecisionIssue[] {
  const answering = answerListOf(issues)
  const answeringIds = new Set(answering.map((issue) => issue.id))
  const extra = issues.filter((issue) => pinned.has(issue.id) && !answeringIds.has(issue.id))
  return [...answering, ...extra.sort((left, right) => left.id - right.id)]
}

/**
 * The issues kept in the answer section because a form of theirs is open: one that was in it when its form opened,
 * or that is in it while the form is open. An issue whose form opened in the full list does not move up.
 */
export function pinnedOf(
  previous: ReadonlySet<number>,
  open: ReadonlySet<number>,
  answering: ReadonlySet<number>,
): ReadonlySet<number> {
  return new Set([...open].filter((issueId) => previous.has(issueId) || answering.has(issueId)))
}

/** The issues to open and focus after they left the answer section: only those this reader handled on the screen. */
export function handoffIdsOf(left: number[], handled: ReadonlySet<number>): number[] {
  return left.filter((issueId) => handled.has(issueId))
}

/** The decide form is offered while no decision is in force, and stays on the thread while it is open. */
export function decideFormShownOf(live: boolean, open: boolean): boolean {
  return !live || open
}

/** The revoke form is on a decision in force, and stays while it is open, as the decision may have been revoked meanwhile. */
export function revokeFormShownOf(live: boolean, open: boolean): boolean {
  return live || open
}

import type { AuthorKind } from './Comment.ts'

/** Values of `DecisionStatus` in be/apispec.yaml: where a decision or an opinion stands. */
export const DecisionStatus = {
  PENDING: 'PENDING',
  DECIDED: 'DECIDED',
  APPLIED: 'APPLIED',
  REVOKED: 'REVOKED',
  OPINION: 'OPINION',
} as const
export type DecisionStatus = (typeof DecisionStatus)[keyof typeof DecisionStatus]

/** Values of `DecisionAction`: what an event recorded. */
export const DecisionAction = { CREATE: 'CREATE', APPROVE: 'APPROVE', REVOKE: 'REVOKE', APPLY: 'APPLY', SYNC: 'SYNC' } as const
export type DecisionAction = (typeof DecisionAction)[keyof typeof DecisionAction]

/** Values of `DecisionChannel`: how a change was made. */
export const DecisionChannel = { WEB: 'WEB', CONSOLE: 'CONSOLE', MCP: 'MCP' } as const
export type DecisionChannel = (typeof DecisionChannel)[keyof typeof DecisionChannel]

/** The tone of a status label: its colour, always shown next to its text. */
export type StatusTone = 'warning' | 'accent' | 'success' | 'muted'

/** Where the decision was written into the document (`DecisionSync`). */
export interface DecisionSync {
  decisionId: number
  anchor: string
  version: number
  syncedDate: string
}

/** One decision or opinion of an issue (`Decision`). `author` is the nick name or null. */
export interface DecisionRecord {
  id: number
  content: string
  rationale: string | null
  contextAnchor: string | null
  contextVersion: number | null
  status: DecisionStatus
  authorKind: AuthorKind
  author: string | null
  agentName: string | null
  createdDate: string
}

/** One event of an issue (`DecisionEvent`). `actor` is the nick name or null. */
export interface DecisionEventRecord {
  id: number
  decisionId: number | null
  action: DecisionAction
  channel: DecisionChannel
  actorKind: AuthorKind
  actor: string | null
  agentName: string | null
  createdDate: string
}

/** A question of the post with its thread and history (`DecisionIssue`). */
export interface DecisionIssue {
  id: number
  /** The number people see ("#1"), from 1 in each post; the id is what paths and requests take. */
  number: number
  question: string
  authorKind: AuthorKind
  author: string | null
  agentName: string | null
  createdDate: string
  decisions: DecisionRecord[]
  events: DecisionEventRecord[]
  synced: DecisionSync | null
}

/** The issues of a post, with the highest event id they were read at (`DecisionIssueList`). */
export interface DecisionIssueList {
  issues: DecisionIssue[]
  lastEventId: number
}

/** What waits in the integrations of a post (`IntegrationActivity`). */
export interface IntegrationActivity {
  /** The decisions that wait for a person's approval. */
  pendingDecisions: number
  /** The decisions decided but not yet applied. */
  unappliedDecisions: number
  /** The worklogs that are still open. */
  openWorklogs: number
}

/** The label and tone of each status: the label is always shown, so a status never depends on its colour alone. */
export const DECISION_STATUS_LABEL: { readonly [status in DecisionStatus]: { label: string; tone: StatusTone } } = {
  [DecisionStatus.PENDING]: { label: '승인 대기', tone: 'warning' },
  [DecisionStatus.DECIDED]: { label: '결정', tone: 'accent' },
  [DecisionStatus.APPLIED]: { label: '반영', tone: 'success' },
  [DecisionStatus.REVOKED]: { label: '재고', tone: 'muted' },
  [DecisionStatus.OPINION]: { label: '의견', tone: 'muted' },
}

/** The Korean name of each action, as the history lines of a decision show it. */
export const DECISION_ACTION_LABEL: { readonly [action in DecisionAction]: string } = {
  [DecisionAction.CREATE]: '등록',
  [DecisionAction.APPROVE]: '승인',
  [DecisionAction.REVOKE]: '되돌림',
  [DecisionAction.APPLY]: '반영',
  [DecisionAction.SYNC]: '현행화',
}

/** The tabs of the ADR screen: ADR, the default, and Worklog, which `?tab=worklog` opens. */
export const ArchitectureTab = { ADR: 'adr', WORKLOG: 'worklog' } as const
export type ArchitectureTab = (typeof ArchitectureTab)[keyof typeof ArchitectureTab]

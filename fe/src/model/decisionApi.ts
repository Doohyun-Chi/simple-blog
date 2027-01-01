import { ApiError, requestJson } from './apiClient.ts'
import { csrfHeaders } from './csrfToken.ts'
import { type DecisionIssue, type DecisionIssueList, type DecisionStatus, DecisionStatus as Status } from './Decision.ts'
import type { IntegrationActivity } from './Decision.ts'

/**
 * What a write of the ADR screen ended with: saved; refused because the decision changed elsewhere (409, with the issue as it is
 * now); signed out; or failed otherwise.
 */
export type DecisionWrite =
  | { state: 'saved'; issue: DecisionIssue }
  | { state: 'conflict'; issue: DecisionIssue }
  | { state: 'signedOut' }
  | { state: 'failed' }

/** The status a new decision or opinion can take (`DecisionInput`). */
export type NewDecisionStatus = typeof Status.DECIDED | typeof Status.OPINION

function issuesPathOf(slug: string): string {
  return `/public/api/v1/post/${encodeURIComponent(slug)}/decision-issues`
}

function statusPathOf(slug: string, issueId: number, decisionId: number): string {
  return `${issuesPathOf(slug)}/${issueId}/decisions/${decisionId}/status`
}

/**
 * Calls `GET .../decision-issues`. With `after`, only the issues that have an event above it come back, whole (be/apispec.yaml).
 */
export function listOfDecisionIssues(slug: string, after?: number, signal?: AbortSignal): Promise<DecisionIssueList> {
  const query = after === undefined ? '' : `?after=${after}`
  return requestJson<DecisionIssueList>(`${issuesPathOf(slug)}${query}`, { signal, credentials: 'include' })
}

/** Calls `GET .../integration-activity`: what waits in the integrations of a post, read before the ARCHITECTURE one is removed. */
export function integrationActivityOf(slug: string): Promise<IntegrationActivity> {
  const path = `/public/api/v1/post/${encodeURIComponent(slug)}/integration-activity`
  return requestJson<IntegrationActivity>(path, { credentials: 'include' })
}

function failedWriteOf(error: unknown): DecisionWrite {
  if (!(error instanceof ApiError)) {
    return { state: 'failed' }
  }
  if (error.status === 401) {
    return { state: 'signedOut' }
  }
  if (error.status === 409 && error.body !== undefined) {
    return { state: 'conflict', issue: error.body as DecisionIssue }
  }
  return { state: 'failed' }
}

/** Sends a write as JSON and turns its answer into a DecisionWrite. */
async function writeOf(path: string, method: 'POST' | 'PUT', body: unknown): Promise<DecisionWrite> {
  try {
    const headers = { 'Content-Type': 'application/json', ...csrfHeaders() }
    const issue = await requestJson<DecisionIssue>(path, { method, headers, credentials: 'include', body: JSON.stringify(body) })
    return { state: 'saved', issue }
  } catch (error: unknown) {
    return failedWriteOf(error)
  }
}

/** Calls `POST .../decision-issues`: a person raises a question about the post. */
export function raiseIssue(slug: string, question: string): Promise<DecisionWrite> {
  return writeOf(issuesPathOf(slug), 'POST', { question })
}

/** Calls `POST .../decisions`: a DECIDED decision, which needs the issue to have no live one, or an OPINION. */
export function addDecision(slug: string, issueId: number, status: NewDecisionStatus, content: string): Promise<DecisionWrite> {
  return writeOf(`${issuesPathOf(slug)}/${issueId}/decisions`, 'POST', { content, status })
}

/** Calls `PUT .../status` with DECIDED: approves a PENDING decision as the person saw it. */
export function approveDecision(slug: string, issueId: number, decisionId: number): Promise<DecisionWrite> {
  const body = { currentStatus: Status.PENDING, status: Status.DECIDED }
  return writeOf(statusPathOf(slug, issueId, decisionId), 'PUT', body)
}

/**
 * Calls `PUT .../status` with REVOKED: revokes the decision as `currentStatus` showed it. `replacement` is the text of a new
 * DECIDED decision that takes its place, or null for none.
 */
export function revokeDecision(
  slug: string,
  issueId: number,
  decisionId: number,
  currentStatus: DecisionStatus,
  replacement: string | null,
): Promise<DecisionWrite> {
  const extra = replacement === null ? {} : { replacement: { content: replacement } }
  const body = { currentStatus, status: Status.REVOKED, ...extra }
  return writeOf(statusPathOf(slug, issueId, decisionId), 'PUT', body)
}

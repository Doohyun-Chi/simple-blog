import { ApiError, requestJson } from './apiClient.ts'
import { csrfHeaders } from './csrfToken.ts'
import { WorklogStatus, type Worklog, type WorklogList } from './worklog.ts'

/**
 * What a completion ended with: completed; refused because it was completed elsewhere first (409, with the worklog as it is now);
 * signed out; or failed otherwise.
 */
export type WorklogWrite =
  | { state: 'completed'; worklog: Worklog }
  | { state: 'conflict'; worklog: Worklog }
  | { state: 'signedOut' }
  | { state: 'failed' }

function worklogsPathOf(slug: string): string {
  return `/public/api/v1/post/${encodeURIComponent(slug)}/worklogs`
}

/** Calls `GET .../worklogs`: the worklogs of a post, newest first, without their timelines. */
export function listOfWorklogs(slug: string, signal?: AbortSignal): Promise<WorklogList> {
  return requestJson<WorklogList>(worklogsPathOf(slug), { signal, credentials: 'include' })
}

/** Calls `GET .../worklogs/{worklogId}`: one worklog with its timeline, agents and gaps. */
export function worklogOf(slug: string, worklogId: number, signal?: AbortSignal): Promise<Worklog> {
  return requestJson<Worklog>(`${worklogsPathOf(slug)}/${worklogId}`, { signal, credentials: 'include' })
}

function failedWriteOf(error: unknown): WorklogWrite {
  if (!(error instanceof ApiError)) {
    return { state: 'failed' }
  }
  if (error.status === 401) {
    return { state: 'signedOut' }
  }
  if (error.status === 409 && error.body !== undefined) {
    return { state: 'conflict', worklog: error.body as Worklog }
  }
  return { state: 'failed' }
}

/** Calls `PUT .../worklogs/{worklogId}/status` with COMPLETED. A completion made elsewhere first answers 409 with the worklog. */
export async function completeWorklog(slug: string, worklogId: number): Promise<WorklogWrite> {
  try {
    const headers = { 'Content-Type': 'application/json', ...csrfHeaders() }
    const body = JSON.stringify({ status: WorklogStatus.COMPLETED })
    const path = `${worklogsPathOf(slug)}/${worklogId}/status`
    const worklog = await requestJson<Worklog>(path, { method: 'PUT', headers, credentials: 'include', body })
    return { state: 'completed', worklog }
  } catch (error: unknown) {
    return failedWriteOf(error)
  }
}

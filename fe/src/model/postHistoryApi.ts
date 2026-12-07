import { requestJson } from './apiClient.ts'
import type { PostHistory, PostHistoryVersion } from './PostHistory.ts'

const POST_PATH = '/public/api/v1/post'

/**
 * Calls `GET /public/api/v1/post/{slug}/history` (operationId: postHistory): the versions of the post the visitor may see, the
 * highest first. The session cookie goes along, as the author sees every version and anyone else only the published ones.
 */
export function postHistory(slug: string, signal?: AbortSignal): Promise<PostHistory> {
  return requestJson<PostHistory>(`${POST_PATH}/${encodeURIComponent(slug)}/history`, { signal, credentials: 'include' })
}

/** Calls `GET /public/api/v1/post/{slug}/history/{version}` (operationId: postHistoryVersion): the post as it was at that version. */
export function postHistoryVersion(slug: string, version: number, signal?: AbortSignal): Promise<PostHistoryVersion> {
  return requestJson<PostHistoryVersion>(`${POST_PATH}/${encodeURIComponent(slug)}/history/${version}`, { signal, credentials: 'include' })
}

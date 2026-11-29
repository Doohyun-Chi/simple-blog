import { requestJson } from './apiClient.ts'
import { csrfHeaders } from './csrfToken.ts'
import type { LikeReceipt, PostLike } from './PostLike.ts'

function likePath(slug: string): string {
  return `/public/api/v1/post/${encodeURIComponent(slug)}/like`
}

/** Calls `GET /public/api/v1/post/{slug}/like` (operationId: postLike), with the issued key of a request to check. */
export function postLike(slug: string, issuedKey?: string, signal?: AbortSignal): Promise<PostLike> {
  const query = issuedKey === undefined ? '' : `?${new URLSearchParams({ issuedKey })}`
  return requestJson<PostLike>(`${likePath(slug)}${query}`, { signal, credentials: 'include' })
}

/** Calls `POST /public/api/v1/post/{slug}/like` (operationId: likePost): queues a like and answers its key. */
export function likePost(slug: string): Promise<LikeReceipt> {
  return requestJson<LikeReceipt>(likePath(slug), { method: 'POST', headers: csrfHeaders(), credentials: 'include' })
}

/** Calls `DELETE /public/api/v1/post/{slug}/like` (operationId: unlikePost): queues the cancellation and answers its key. */
export function unlikePost(slug: string): Promise<LikeReceipt> {
  return requestJson<LikeReceipt>(likePath(slug), { method: 'DELETE', headers: csrfHeaders(), credentials: 'include' })
}

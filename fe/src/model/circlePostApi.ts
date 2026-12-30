import { apiUrl, requestJson } from './apiClient.ts'
import { csrfHeaders } from './csrfToken.ts'
import { circlePath } from './circleApi.ts'
import type { PostList } from './Post.ts'

/**
 * Calls `GET /public/api/v1/circles/{slug}/posts` (listOfCirclePosts): one page of the posts listed in the circle, published and private,
 * newest first. A member with VIEW reads it; a non-member is answered 404.
 */
export function listOfCirclePosts(slug: string, offset: number, limit: number, signal?: AbortSignal): Promise<PostList> {
  const params = new URLSearchParams({ offset: String(offset), limit: String(limit) })
  return requestJson<PostList>(`${circlePath(slug)}/posts?${params}`, { signal, credentials: 'include' })
}

/** How an unlink ended: the link is gone, or the requester may not unlink, or there is no such link, or it failed otherwise. */
export const UnlinkResult = { REMOVED: 'removed', FORBIDDEN: 'forbidden', MISSING: 'missing', FAILED: 'failed' } as const
export type UnlinkResult = (typeof UnlinkResult)[keyof typeof UnlinkResult]

/**
 * Calls `DELETE /public/api/v1/circles/{slug}/posts/{postId}` (deleteCirclePost): the post stays, only its link to the circle goes.
 * The author or a PUBLISH holder may do it; a non-member or a post with no link is 404.
 */
export async function unlinkCirclePost(slug: string, postId: number): Promise<UnlinkResult> {
  const response = await fetch(apiUrl(`${circlePath(slug)}/posts/${postId}`), {
    method: 'DELETE',
    headers: csrfHeaders(),
    credentials: 'include',
  })
  return response.ok ? UnlinkResult.REMOVED : unlinkResultOf(response.status)
}

function unlinkResultOf(status: number): UnlinkResult {
  switch (status) {
    case 403:
      return UnlinkResult.FORBIDDEN
    case 404:
      return UnlinkResult.MISSING
    default:
      return UnlinkResult.FAILED
  }
}

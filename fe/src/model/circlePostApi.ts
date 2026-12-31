import { apiUrl, requestJson } from './apiClient.ts'
import { csrfHeaders } from './csrfToken.ts'
import { circlePath } from './circleApi.ts'
import { PostListView, type PostList, type PostSummary } from './Post.ts'

/**
 * Calls `GET /public/api/v1/circles/{slug}/posts` (listOfCirclePosts): one page of the posts listed in the circle, published and private,
 * newest first. The card view adds the thumbnail and the excerpt of each post. A member with VIEW reads it; a non-member is answered 404.
 */
export function listOfCirclePosts(slug: string, offset: number, limit: number, signal?: AbortSignal,
  view: PostListView = PostListView.LIST): Promise<PostList> {
  const params = new URLSearchParams({ offset: String(offset), limit: String(limit), view })
  return requestJson<PostList>(`${circlePath(slug)}/posts?${params}`, { signal, credentials: 'include' })
}

/**
 * Calls `GET /public/api/v1/circles/{slug}/highlights` (listOfCircleHighlights): the posts of the circle that readers like most,
 * as summaries with the requester's own like. Not cached; a non-member is answered 404.
 */
export async function listOfCircleHighlights(slug: string, signal?: AbortSignal): Promise<PostSummary[]> {
  const page = await requestJson<{ posts: PostSummary[] }>(`${circlePath(slug)}/highlights`, { signal, credentials: 'include' })
  return page.posts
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

/** How the co-editing setting of a post in a circle was saved: stored, or refused for one of the reasons the spec gives. */
export const CoeditResult = { SAVED: 'saved', FORBIDDEN: 'forbidden', MISSING: 'missing', FAILED: 'failed' } as const
export type CoeditResult = (typeof CoeditResult)[keyof typeof CoeditResult]

/** The co-editing setting of a post linked to exactly one circle, as the editor shows it: the author may change it. */
export interface CoeditSetting {
  circleSlug: string
  allowCoedit: boolean
  isAuthor: boolean
}

/**
 * Calls `PUT /public/api/v1/circles/{slug}/posts/{postId}` (setCircleCoedit) with `allowCoedit`: 200 when the link keeps the setting.
 * Only the author may change it; a non-member or a post with no link is 404.
 */
export async function setCircleCoedit(slug: string, postId: number, allowCoedit: boolean): Promise<CoeditResult> {
  try {
    const response = await fetch(apiUrl(`${circlePath(slug)}/posts/${postId}`), {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json', ...csrfHeaders() },
      body: JSON.stringify({ allowCoedit }),
      credentials: 'include',
    })
    return response.ok ? CoeditResult.SAVED : coeditResultOf(response.status)
  } catch (error: unknown) {
    console.error(error)
    return CoeditResult.FAILED
  }
}

function coeditResultOf(status: number): CoeditResult {
  switch (status) {
    case 403:
      return CoeditResult.FORBIDDEN
    case 404:
      return CoeditResult.MISSING
    default:
      return CoeditResult.FAILED
  }
}

import { requestJson } from './apiClient.ts'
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

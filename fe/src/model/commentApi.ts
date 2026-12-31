import { ApiError, apiUrl, requestJson } from './apiClient.ts'
import { type Comment, type CommentCreation, type CommentLocation, type CommentThreadList } from './Comment.ts'
import { csrfHeaders } from './csrfToken.ts'

function commentsPath(slug: string): string {
  return `/public/api/v1/post/${encodeURIComponent(slug)}/comments`
}

/** Calls `GET /public/api/v1/post/{slug}/comments`: the threads of the post. A requester without COMMENT gets 403 or 404 (see ApiError). */
export function listOfComments(slug: string, signal?: AbortSignal): Promise<CommentThreadList> {
  return requestJson<CommentThreadList>(commentsPath(slug), { signal, credentials: 'include' })
}

/** How a write of a comment ended: saved, the body changed since it was read (409, read the post again), or it failed otherwise. */
export const CommentWrite = { SAVED: 'saved', CONFLICT: 'conflict', FAILED: 'failed' } as const
export type CommentWrite = (typeof CommentWrite)[keyof typeof CommentWrite]

type FailedWrite = typeof CommentWrite.CONFLICT | typeof CommentWrite.FAILED

export type CommentAdded = { state: typeof CommentWrite.SAVED; creation: CommentCreation } | { state: FailedWrite }

/** Calls `GET /public/api/v1/comments/{anchorKey}` (locateComment): the post and the thread of a comment link. */
export function locateComment(anchorKey: string, signal?: AbortSignal): Promise<CommentLocation> {
  return requestJson<CommentLocation>(`/public/api/v1/comments/${encodeURIComponent(anchorKey)}`, { signal, credentials: 'include' })
}

/**
 * Calls `POST /public/api/v1/post/{slug}/comments` (createPostComment): a root comment on `anchorText` of the body the client read at
 * `version`. The body must identify one place for the text; a 409 means the body changed or the text is not one place.
 */
export async function addComment(slug: string, input: { version: number; anchorText: string; comment: string }): Promise<CommentAdded> {
  try {
    return { state: CommentWrite.SAVED, creation: await postJson<CommentCreation>(commentsPath(slug), input) }
  } catch (error: unknown) {
    return { state: failedWriteOf(error) }
  }
}

/** Calls `POST .../comments/{commentId}/replies`: a reply to a root comment. A reply to a reply is refused (400). */
export function replyToComment(slug: string, commentId: number, comment: string): Promise<Comment> {
  return postJson<Comment>(`${commentsPath(slug)}/${commentId}/replies`, { comment })
}

/** Calls `PUT .../comments/{commentId}`: sets the state of the thread of a root comment. */
export function setCommentResolved(slug: string, commentId: number, resolved: boolean): Promise<Comment> {
  return sendJson<Comment>('PUT', `${commentsPath(slug)}/${commentId}`, { resolved })
}

function postJson<T>(path: string, body: unknown): Promise<T> {
  return sendJson<T>('POST', path, body)
}

async function sendJson<T>(method: 'POST' | 'PUT', path: string, body: unknown): Promise<T> {
  const response = await fetch(apiUrl(path), {
    method,
    headers: { 'Content-Type': 'application/json', ...csrfHeaders() },
    body: JSON.stringify(body),
    credentials: 'include',
  })
  if (!response.ok) {
    throw new ApiError(response.statusText, response.status)
  }
  return (await response.json()) as T
}

function failedWriteOf(error: unknown): FailedWrite {
  return error instanceof ApiError && error.status === 409 ? CommentWrite.CONFLICT : CommentWrite.FAILED
}

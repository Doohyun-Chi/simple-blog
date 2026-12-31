import { apiUrl, requestJson } from './apiClient.ts'
import { csrfHeaders } from './csrfToken.ts'
import { circlePath } from './circleApi.ts'
import { PostListView, type PostBody, type PostList, type PostSummary } from './Post.ts'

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

/** The two ways a saved post goes to another circle: moved (the post leaves its circle) or copied (the source stays). */
export const CirclePostAction = { MOVE: 'move', COPY: 'copy' } as const
export type CirclePostAction = (typeof CirclePostAction)[keyof typeof CirclePostAction]

/**
 * Why a move was refused: the request was wrong, the requester may not, the circle is not theirs, the version is stale,
 * or the status does not fit.
 */
export const MoveFailure = {
  INVALID: 'invalid',
  FORBIDDEN: 'forbidden',
  MISSING: 'missing',
  CONFLICT: 'conflict',
  STATUS: 'status',
  FAILED: 'failed',
} as const
export type MoveFailure = (typeof MoveFailure)[keyof typeof MoveFailure]

export type MoveOutcome = { moved: true; body: PostBody } | { moved: false; failure: MoveFailure }

/** The body of moving a post, as `movePost` takes it: the target circle, the comments choice, and the version the editor read. */
export interface PostMoveInput {
  circleSlug: string
  includeComments: boolean
  version: number
}

/**
 * Calls `PUT /public/api/v1/post/{slug}/circle` (movePost): the post becomes a draft of the target circle. Only the author with PUBLISH
 * there may move it. A stale version is answered with the latest post, a status that does not fit without one.
 */
export async function movePost(slug: string, input: PostMoveInput): Promise<MoveOutcome> {
  try {
    const response = await fetch(apiUrl(`/public/api/v1/post/${encodeURIComponent(slug)}/circle`), {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json', ...csrfHeaders() },
      body: JSON.stringify(input),
      credentials: 'include',
    })
    return response.ok ? { moved: true, body: (await response.json()) as PostBody } : { moved: false, failure: await moveFailureOf(response) }
  } catch (error: unknown) {
    console.error(error)
    return { moved: false, failure: MoveFailure.FAILED }
  }
}

async function moveFailureOf(response: Response): Promise<MoveFailure> {
  switch (response.status) {
    case 400:
      return MoveFailure.INVALID
    case 403:
      return MoveFailure.FORBIDDEN
    case 404:
      return MoveFailure.MISSING
    case 409:
      return (await conflictBodyOf(response)) ? MoveFailure.CONFLICT : MoveFailure.STATUS
    default:
      return MoveFailure.FAILED
  }
}

/** A 409 with the latest post is a stale version; one with no body is a status that does not fit the post's place. */
async function conflictBodyOf(response: Response): Promise<boolean> {
  const body = (await response.json().catch(() => null)) as { version?: unknown } | null
  return body !== null && body.version !== undefined
}

/** Why a copy was refused: the request was wrong, the requester may not, the circle is not theirs, or the slug is taken. */
export const CopyFailure = { INVALID: 'invalid', FORBIDDEN: 'forbidden', MISSING: 'missing', TAKEN: 'taken', FAILED: 'failed' } as const
export type CopyFailure = (typeof CopyFailure)[keyof typeof CopyFailure]

export type CopyOutcome = { copied: true; slug: string } | { copied: false; failure: CopyFailure }

/** The body of copying a post, as `createPostCopy` takes it: the target circle, the slug of the copy, and the comments choice. */
export interface PostCopyInput {
  circleSlug: string
  slug: string
  includeComments: boolean
}

/**
 * Calls `POST /public/api/v1/post/{slug}/copies` (createPostCopy): 201 with the new draft, which the editor opens. A slug another post
 * has, or a circle the post is already in, is 409.
 */
export async function copyPost(slug: string, input: PostCopyInput): Promise<CopyOutcome> {
  try {
    const response = await fetch(apiUrl(`/public/api/v1/post/${encodeURIComponent(slug)}/copies`), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', ...csrfHeaders() },
      body: JSON.stringify(input),
      credentials: 'include',
    })
    return response.ok ? copiedOf((await response.json()) as PostSummary) : { copied: false, failure: copyFailureOf(response.status) }
  } catch (error: unknown) {
    console.error(error)
    return { copied: false, failure: CopyFailure.FAILED }
  }
}

function copiedOf(copy: PostSummary): CopyOutcome {
  return { copied: true, slug: copy.slug }
}

function copyFailureOf(status: number): CopyFailure {
  switch (status) {
    case 400:
      return CopyFailure.INVALID
    case 403:
      return CopyFailure.FORBIDDEN
    case 404:
      return CopyFailure.MISSING
    case 409:
      return CopyFailure.TAKEN
    default:
      return CopyFailure.FAILED
  }
}

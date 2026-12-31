import { useRef, useState } from 'react'
import { ApiError } from './apiClient.ts'
import type { PostBody, PostInput } from './Post.ts'
import { ConflictError, type PostConflict } from './PostConflict.ts'
import { createPost, deletePost, updatePost } from './postApi.ts'
import type { PostVersionHandle } from './usePostVersion.ts'

/** Why a save failed, in the terms the writer can act on. */
export type SaveFailure = 'invalid' | 'duplicate' | 'status' | 'conflict' | 'expired' | 'forbidden' | 'publishForbidden' | 'missing'
  | 'circleMissing' | 'failed'

/** How a removal ended: the post is gone, only its author may delete it, or it failed for another reason. */
export type RemoveResult = 'removed' | 'forbidden' | 'failed'

export type SaveState =
  | { status: 'idle' }
  | { status: 'saving' }
  | { status: 'saved'; slug: string }
  | { status: 'failed'; failure: SaveFailure; conflict?: PostConflict }

/** The words of a refused save that has a status of its own, not a 403, 404 or 409 that depends on the save. */
const FIXED_FAILURE: Partial<Record<number, SaveFailure>> = { 400: 'invalid', 401: 'expired' }

/** A 409 without a body: a taken slug when the post is new or renamed, else a status that does not fit the post's place. */
function conflictOf(input: PostInput, existing: string | null): SaveFailure {
  return existing === null || input.slug !== existing || input.status === undefined ? 'duplicate' : 'status'
}

/** The words of a refused save: a 404 on a create that names a circle means the circle is gone or the writer is no longer a member. */
function failureByStatus(status: number, input: PostInput, existing: string | null): SaveFailure {
  const fixed = FIXED_FAILURE[status]
  if (fixed !== undefined) {
    return fixed
  }
  if (status === 403) {
    return input.status !== undefined ? 'publishForbidden' : 'forbidden'
  }
  if (status === 404) {
    return input.circleSlug !== undefined && existing === null ? 'circleMissing' : 'missing'
  }
  return status === 409 ? conflictOf(input, existing) : 'failed'
}

/** Maps the error of a refused save to the failure the writer is told. */
function failureOf(error: unknown, input: PostInput, existing: string | null): SaveFailure {
  if (error instanceof ConflictError) {
    return 'conflict'
  }
  return error instanceof ApiError ? failureByStatus(error.status, input, existing) : 'failed'
}

/** An update never names a circle: the post stays in the one it was created in, and the backend refuses one. */
function withoutCircle(input: PostInput): PostInput {
  return { ...input, circleSlug: undefined }
}

function removeFailureOf(error: unknown): RemoveResult {
  if (error instanceof ApiError && error.status === 404) {
    return 'removed'
  }
  return error instanceof ApiError && error.status === 403 ? 'forbidden' : 'failed'
}

/**
 * Saves the post being written. The first save creates a draft; every later save updates that same post, even
 * when the slug was changed in between. Given the slug of an existing post, even the first save updates it. If the post has disappeared (404) the next save creates it again. A save
 * answers whether it succeeded. A removal deletes the post saved so far, and answers how that ended.
 * An update carries the version the editor read and takes the one the save answers; a post saved elsewhere since fails the
 * save as a conflict that holds the latest post.
 */
export function useSavePost(existingSlug: string | null, postVersion: PostVersionHandle, onSaved?: (post: PostBody) => void): {
  state: SaveState
  save: (input: PostInput) => Promise<boolean>
  remove: () => Promise<RemoveResult>
} {
  const [state, updateState] = useState<SaveState>({ status: 'idle' })
  const savedSlug = useRef<string | null>(existingSlug)

  async function save(input: PostInput): Promise<boolean> {
    updateState({ status: 'saving' })
    const existing = savedSlug.current
    try {
      const body = await (existing === null ? createPost(input) : updatePost(existing, { ...withoutCircle(input), version: postVersion.current() }))
      postVersion.adopt(body.version, { title: body.title, content: body.content, hashTags: body.hashTags })
      savedSlug.current = input.slug
      onSaved?.(body)
      updateState({ status: 'saved', slug: input.slug })
      return true
    } catch (error: unknown) {
      const failure = failureOf(error, input, existing)
      if (failure === 'missing') {
        savedSlug.current = null
      }
      console.error(error)
      updateState(error instanceof ConflictError ? { status: 'failed', failure, conflict: error.latest } : { status: 'failed', failure })
      return false
    }
  }

  /** Deletes the post saved so far. A post that is already gone (404) counts as deleted; nothing saved counts as well. */
  async function remove(): Promise<RemoveResult> {
    if (savedSlug.current === null) {
      return 'removed'
    }
    try {
      await deletePost(savedSlug.current)
      return 'removed'
    } catch (error: unknown) {
      console.error(error)
      return removeFailureOf(error)
    }
  }

  return { state, save, remove }
}

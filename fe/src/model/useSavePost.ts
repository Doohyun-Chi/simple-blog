import { useRef, useState } from 'react'
import { ApiError } from './apiClient.ts'
import type { PostBody, PostInput } from './Post.ts'
import { ConflictError, type PostConflict } from './PostConflict.ts'
import { createPost, deletePost, updatePost } from './postApi.ts'
import type { PostVersionHandle } from './usePostVersion.ts'

/** Why a save failed, in the terms the writer can act on. */
export type SaveFailure = 'invalid' | 'duplicate' | 'status' | 'conflict' | 'expired' | 'forbidden' | 'publishForbidden' | 'missing' | 'failed'

/** How a removal ended: the post is gone, only its author may delete it, or it failed for another reason. */
export type RemoveResult = 'removed' | 'forbidden' | 'failed'

export type SaveState =
  | { status: 'idle' }
  | { status: 'saving' }
  | { status: 'saved'; slug: string }
  | { status: 'failed'; failure: SaveFailure; conflict?: PostConflict }

/** A 409 without a body is a duplicate slug, or, when the save carried a status, a status that does not fit the post's place. */
function failureOf(error: unknown, withStatus: boolean): SaveFailure {
  if (error instanceof ConflictError) {
    return 'conflict'
  }
  if (!(error instanceof ApiError)) {
    return 'failed'
  }
  switch (error.status) {
    case 400:
      return 'invalid'
    case 401:
      return 'expired'
    case 403:
      return withStatus ? 'publishForbidden' : 'forbidden'
    case 404:
      return 'missing'
    case 409:
      return withStatus ? 'status' : 'duplicate'
    default:
      return 'failed'
  }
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
    try {
      const existing = savedSlug.current
      const body = await (existing === null ? createPost(input) : updatePost(existing, { ...input, version: postVersion.current() }))
      postVersion.adopt(body.version, { title: body.title, content: body.content, hashTags: body.hashTags })
      savedSlug.current = input.slug
      onSaved?.(body)
      updateState({ status: 'saved', slug: input.slug })
      return true
    } catch (error: unknown) {
      const failure = failureOf(error, input.status !== undefined)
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

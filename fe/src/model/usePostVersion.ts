import { useRef } from 'react'
import type { PostBase } from './postMerge.ts'

/** The version of the post the editor has read, the body it had at that version (the base of a merge), and how they move on. */
export interface PostVersionHandle {
  /** The version to send with the next save. */
  current: () => number
  /** The title, body and tags at that version; null when the editor has not read or saved the post yet. */
  base: () => PostBase | null
  /** Takes a newer version with its body: the one a save answered, or the latest post's when the editor builds on it. */
  adopt: (version: number, base: PostBase) => void
}

/** What the editor opens with: the post's version and the body it has at that version. */
export interface PostStart {
  version: number
  base: PostBase
}

/**
 * The version of the post as the editor last read it, and its body then: what the post was opened with, then what each save
 * answers, then the latest post whenever the editor takes it. A save is refused when the post has another version by then
 * (be/apispec.yaml, PostUpdate), and the body is what the writer's changes and the latest post's are merged over. A post
 * not saved yet starts at version 0 with no body.
 */
export function usePostVersion(start: PostStart | null): PostVersionHandle {
  const version = useRef(start?.version ?? 0)
  const base = useRef<PostBase | null>(start?.base ?? null)
  return {
    current: () => version.current,
    base: () => base.current,
    adopt: (next, body) => {
      version.current = next
      base.current = body
    },
  }
}

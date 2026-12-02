import { useRef } from 'react'

/** The version of the post the editor has read, and how it moves on. */
export interface PostVersionHandle {
  /** The version to send with the next save. */
  current: () => number
  /** Takes a newer version: the one a save answered, or the latest post's when the writer chose to build on it. */
  adopt: (version: number) => void
}

/**
 * The version of the post as the editor last read it: the one the post was opened with, then the one each save answers.
 * A save is refused when the post has another version by then (be/apispec.yaml, PostUpdate). A post not saved yet starts at 0.
 */
export function usePostVersion(initial: number | null): PostVersionHandle {
  const version = useRef(initial ?? 0)
  return {
    current: () => version.current,
    adopt: (next) => {
      version.current = next
    },
  }
}

import { useState } from 'react'
import { listOfComments } from './commentApi.ts'
import type { CommentThreadList } from './Comment.ts'
import { type Remote, useRemote } from './useRemote.ts'

/** The threads of a post, and a way to load them again after a comment or a reply was added or resolved. */
export function useComments(slug: string): { remote: Remote<CommentThreadList>; reload: () => void } {
  const [revision, updateRevision] = useState(0)
  const remote = useRemote(`comments:${slug}:${revision}`, (signal) => listOfComments(slug, signal))
  return { remote, reload: () => updateRevision((current) => current + 1) }
}

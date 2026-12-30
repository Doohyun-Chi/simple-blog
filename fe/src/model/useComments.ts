import { listOfComments } from './commentApi.ts'
import { notifyCommentsChanged, useCommentsRevision } from './commentStore.ts'
import type { CommentThreadList } from './Comment.ts'
import { type Remote, useRemote } from './useRemote.ts'

/** The threads of a post. They load again whenever a comment, a reply or a resolve is saved anywhere on the page. */
export function useComments(slug: string): { remote: Remote<CommentThreadList>; reload: () => void } {
  const revision = useCommentsRevision()
  const remote = useRemote(`comments:${slug}:${revision}`, (signal) => listOfComments(slug, signal))
  return { remote, reload: notifyCommentsChanged }
}

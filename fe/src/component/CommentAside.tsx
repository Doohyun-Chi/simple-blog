import { Button } from 'design-system'
import { type FC, type ReactNode, useEffect } from 'react'
import { useComments } from '../model/useComments.ts'
import { selectThread, useDraft, useReading, useSelectedThread } from '../model/commentStore.ts'
import { CommentDraft } from './CommentDraft.tsx'
import { CommentThreadView } from './CommentThreadView.tsx'
import './CommentThreads.css'

/**
 * The right column of a post: the comment being written on a picked text, or the thread the visitor selected, with a way back to
 * the recent posts; the recent posts (`fallback`) show while neither is open.
 */
export const CommentAside: FC<{ fallback: ReactNode }> = ({ fallback }) => {
  const reading = useReading()
  const threadId = useSelectedThread()
  const draft = useDraft()
  if (reading === null) {
    return fallback
  }
  if (draft !== null) {
    return <CommentDraft key={draft.id} slug={reading.slug} version={reading.version} anchorText={draft.anchorText} range={draft.range} />
  }
  if (threadId === null) {
    return fallback
  }
  return <SelectedThread slug={reading.slug} canResolve={reading.canResolve} threadId={threadId} fallback={fallback} />
}

function SelectedThread({ slug, canResolve, threadId, fallback }: {
  slug: string
  canResolve: boolean
  threadId: number
  fallback: ReactNode
}) {
  const { remote, reload } = useComments(slug)
  const loaded = remote.state === 'loaded'
  useEffect(() => {
    document.getElementById(`comment-thread-${threadId}`)?.scrollIntoView({ block: 'nearest' })
  }, [threadId, loaded])
  if (remote.state !== 'loaded') {
    return null
  }
  const thread = remote.value.threads.find((candidate) => candidate.comment.id === threadId)
  if (thread === undefined) {
    return fallback
  }
  return (
    <section className="comment-aside" aria-label="선택한 댓글">
      <Button className="comment-aside-back" size="sm" variant="ghost" onClick={() => selectThread(null)}>목록으로</Button>
      <CommentThreadView slug={slug} thread={thread} canResolve={canResolve} onChanged={reload} />
    </section>
  )
}

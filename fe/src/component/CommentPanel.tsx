import { type FC, type RefObject, useEffect } from 'react'
import { useComments } from '../model/useComments.ts'
import { CommentComposer } from './CommentComposer.tsx'
import { CommentThreadView } from './CommentThreadView.tsx'
import './CommentPanel.css'

interface CommentPanelProps {
  slug: string
  /** Whether the visitor is the author of the post, who may resolve any thread. */
  canResolve: boolean
  /** The element that holds the body, where the visitor selects a text to comment on. */
  bodyRef: RefObject<HTMLElement | null>
  /** The version of the body the reader shows. */
  version: number
}

/**
 * The threads of a circle post under its body. It shows nothing while it loads and when the visitor may not read the comments (the
 * backend answers 403 or 404), so a visitor outside the circle sees no comment section at all.
 */
export const CommentPanel: FC<CommentPanelProps> = ({ slug, canResolve, bodyRef, version }) => {
  const { remote, reload } = useComments(slug)
  const loaded = remote.state === 'loaded'
  useEffect(() => {
    const thread = new URLSearchParams(window.location.search).get('comment')
    if (loaded && thread !== null) {
      document.getElementById(`comment-thread-${thread}`)?.scrollIntoView()
    }
  }, [loaded])
  if (remote.state !== 'loaded') {
    return null
  }
  const threads = remote.value.threads
  return (
    <section className="comment-panel" aria-label="댓글">
      <h2>댓글 {threads.length}개</h2>
      <CommentComposer slug={slug} version={version} bodyRef={bodyRef} onSaved={reload} />
      {threads.map((thread) => (
        <CommentThreadView key={thread.comment.id} slug={slug} thread={thread} canResolve={canResolve} onChanged={reload} />
      ))}
    </section>
  )
}

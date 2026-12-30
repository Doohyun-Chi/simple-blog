import { type RefObject, useEffect } from 'react'
import type { CommentThread } from './Comment.ts'
import { anchorKeyOf, markLinks, threadOfKey } from './commentAnchor.ts'
import { selectThread, useSelectedThread } from './commentStore.ts'

/** Clicking a comment link of the body selects its thread for the right column instead of opening the link. */
function openThreadOf(event: MouseEvent, threads: CommentThread[]) {
  const target = event.target
  const link = target instanceof Element ? target.closest('a[href*="/comment/"]') : null
  const thread = link === null ? undefined : threadOfKey(threads, anchorKeyOf(link.getAttribute('href')))
  if (thread !== undefined) {
    event.preventDefault()
    selectThread(thread.comment.id)
  }
}

/**
 * Keeps the comment links of the body highlighted, the selected one marked, and makes a click on one select its thread. The links
 * are marked again whenever the body's `content` changes, as a new body brings new links.
 */
export function useCommentLinks(bodyRef: RefObject<HTMLElement | null>, threads: CommentThread[] | null, content: string) {
  const selected = useSelectedThread()
  useEffect(() => {
    if (bodyRef.current !== null && threads !== null) {
      markLinks(bodyRef.current, threads, selected)
    }
  }, [bodyRef, threads, selected, content])
  useEffect(() => {
    const body = bodyRef.current
    if (body === null || threads === null) {
      return
    }
    const onClick = (event: MouseEvent) => openThreadOf(event, threads)
    body.addEventListener('click', onClick)
    return () => body.removeEventListener('click', onClick)
  }, [bodyRef, threads])
}

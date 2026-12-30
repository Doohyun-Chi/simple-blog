import { Button } from 'design-system'
import { IconMessages } from '@tabler/icons-react'
import { type FC, type RefObject, useState } from 'react'
import type { CommentThread } from '../model/Comment.ts'
import { useCommentLinks } from '../model/useCommentLinks.ts'
import { useComments } from '../model/useComments.ts'
import { focusHighlight, orderedByBody } from '../model/commentAnchor.ts'
import { selectThread } from '../model/commentStore.ts'
import { CommentDiscussion } from './CommentDiscussion.tsx'
import './CommentThreads.css'

interface CommentSectionProps {
  slug: string
  /** The element that holds the body, whose comment links are highlighted. */
  bodyRef: RefObject<HTMLElement | null>
  /** The body's content, so the links are marked again when the body reads again. */
  content: string
}

/**
 * The bar above a post with comments: the 토론 보기 button, which opens the list of threads. The links of the body are kept
 * highlighted; the threads themselves show in the right column. It shows nothing while the threads load, and the bar is only
 * rendered for a visitor who may read them.
 */
export const CommentSection: FC<CommentSectionProps> = ({ slug, bodyRef, content }) => {
  const { remote } = useComments(slug)
  const [listed, updateListed] = useState<CommentThread[] | null>(null)
  const threads = remote.state === 'loaded' ? remote.value.threads : null
  useCommentLinks(bodyRef, threads, content)
  if (threads === null) {
    return null
  }
  function pick(thread: CommentThread) {
    focusHighlight(bodyRef.current, thread)
    selectThread(thread.comment.id)
    updateListed(null)
  }
  return (
    <>
      <Button
        className="comment-discussion-button"
        variant="link"
        size="sm"
        icon={IconMessages}
        onClick={() => updateListed(orderedByBody(threads, bodyRef.current))}
      >
        토론 ({threads.length})
      </Button>
      {listed !== null && <CommentDiscussion threads={listed} onPick={pick} onClose={() => updateListed(null)} />}
    </>
  )
}

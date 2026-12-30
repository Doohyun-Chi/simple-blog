import { Button, IconButton, TextArea } from 'design-system'
import { IconCheck, IconMessageCircle, IconRotateClockwise, IconSend } from '@tabler/icons-react'
import { type FC, type KeyboardEvent, type ReactNode, useEffect, useRef, useState } from 'react'
import type { Comment, CommentThread } from '../model/Comment.ts'
import { replyToComment, setCommentResolved } from '../model/commentApi.ts'
import { appendQuote, segmentsOf } from '../model/commentQuote.ts'
import { isSubmitKey, COMMENT_PLACEHOLDER } from '../model/commentSubmit.ts'
import './CommentThreads.css'

interface CommentThreadViewProps {
  slug: string
  thread: CommentThread
  /** Whether the visitor is the author of the post, who may resolve any thread; the author of a root comment may resolve its own. */
  canResolve: boolean
  onChanged: () => void
}

/**
 * A root comment on its text, its replies, the reply box that is always shown under them, and the control that resolves or reopens
 * the thread. Every comment of the thread has a reply icon that quotes it in the box; a reply is always sent to the root, so the
 * thread stays one level deep (#85).
 */
export const CommentThreadView: FC<CommentThreadViewProps> = ({ slug, thread, canResolve, onChanged }) => {
  const root = thread.comment
  const [reply, updateReply] = useState('')
  const [quoteCount, updateQuoteCount] = useState(0)
  function quote(comment: Comment) {
    updateReply((current) => appendQuote(current, comment.comment))
    updateQuoteCount((count) => count + 1)
  }
  return (
    <article className="comment-thread" id={`comment-thread-${root.id}`}>
      <div className="comment-thread-body">
        <blockquote className="comment-anchor">{root.anchorText ?? '글 전체에 대한 댓글'}</blockquote>
        <CommentText comment={root} onQuote={quote} />
        {thread.replies.map((item) => <CommentText key={item.id} comment={item} onQuote={quote} />)}
      </div>
      <div className="comment-thread-footer">
        <ReplyForm
          slug={slug}
          commentId={root.id}
          text={reply}
          onText={updateReply}
          quoteCount={quoteCount}
          onReplied={() => {
            updateReply('')
            onChanged()
          }}
        >
          {(canResolve || root.mine) && <ResolveButton slug={slug} comment={root} onChanged={onChanged} />}
        </ReplyForm>
      </div>
    </article>
  )
}

function CommentText({ comment, onQuote }: { comment: Comment; onQuote: (comment: Comment) => void }) {
  return (
    <div className="comment-text">
      <IconButton
        className="comment-reply-icon"
        icon={IconMessageCircle}
        label="인용해 답글 쓰기"
        variant="ghost"
        size="sm"
        onClick={() => onQuote(comment)}
      />
      <div className="comment-main">
        <p className="comment-meta">{comment.author ?? '작성자 없음'} · {comment.createdDate.replace('T', ' ')}</p>
        {segmentsOf(comment.comment).map((segment, index) => (segment.quoted
          ? <blockquote key={index} className="comment-quote">{segment.text}</blockquote>
          : <p key={index} className="comment-body">{segment.text}</p>))}
      </div>
    </div>
  )
}

/**
 * The reply box of a thread. A quote from a reply icon takes the focus, with the caret at the end; Cmd+Enter or Ctrl+Enter sends.
 * The children share its action row, to the right of the reply link (the resolve control).
 */
function ReplyForm({ slug, commentId, text, onText, quoteCount, onReplied, children }: {
  slug: string
  commentId: number
  text: string
  onText: (text: string) => void
  quoteCount: number
  onReplied: () => void
  children: ReactNode
}) {
  const [failed, updateFailed] = useState(false)
  const field = useRef<HTMLTextAreaElement>(null)
  useEffect(() => {
    if (quoteCount > 0 && field.current !== null) {
      field.current.focus()
      field.current.setSelectionRange(field.current.value.length, field.current.value.length)
    }
  }, [quoteCount])
  async function reply() {
    try {
      await replyToComment(slug, commentId, text)
      updateFailed(false)
      onReplied()
    } catch {
      updateFailed(true)
    }
  }
  function onKeyDown(event: KeyboardEvent<HTMLTextAreaElement>) {
    if (isSubmitKey(event) && text.trim() !== '') {
      event.preventDefault()
      void reply()
    }
  }
  return (
    <div className="comment-reply">
      <TextArea
        ref={field}
        aria-label="답글"
        placeholder={COMMENT_PLACEHOLDER}
        value={text}
        onChange={(event) => onText(event.target.value)}
        onKeyDown={onKeyDown}
      />
      <div className="comment-reply-actions">
        <Button variant="link" icon={IconSend} disabled={text.trim() === ''} onClick={() => void reply()}>답글 달기</Button>
        {children}
      </div>
      {failed && <p className="comment-failure">답글을 저장하지 못했습니다.</p>}
    </div>
  )
}

function ResolveButton({ slug, comment, onChanged }: { slug: string; comment: Comment; onChanged: () => void }) {
  const [failed, updateFailed] = useState(false)
  async function change() {
    try {
      await setCommentResolved(slug, comment.id, !comment.resolved)
      updateFailed(false)
      onChanged()
    } catch {
      updateFailed(true)
    }
  }
  return (
    <div className="comment-resolve">
      <Button variant="link" icon={comment.resolved ? IconRotateClockwise : IconCheck} onClick={() => void change()}>
        {comment.resolved ? '다시 열기' : '해결'}
      </Button>
      {failed && <p className="comment-failure">상태를 바꾸지 못했습니다.</p>}
    </div>
  )
}

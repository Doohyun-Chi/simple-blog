import { Button, IconButton, TextArea } from 'design-system'
import { IconMessageCircle } from '@tabler/icons-react'
import { type FC, useState } from 'react'
import type { Comment, CommentThread } from '../model/Comment.ts'
import { replyToComment, setCommentResolved } from '../model/commentApi.ts'
import { quoteOf } from '../model/commentQuote.ts'
import './CommentThreads.css'

interface CommentThreadViewProps {
  slug: string
  thread: CommentThread
  /** Whether the visitor is the author of the post, who may resolve any thread; the author of a root comment may resolve its own. */
  canResolve: boolean
  onChanged: () => void
}

/**
 * A root comment on its text, its replies, the reply icon that opens the reply form under the root, and the control that resolves
 * or reopens the thread. Only the root has the reply icon: a reply is not answered again (one level deep).
 */
export const CommentThreadView: FC<CommentThreadViewProps> = ({ slug, thread, canResolve, onChanged }) => {
  const root = thread.comment
  const [replying, updateReplying] = useState(false)
  return (
    <article className="comment-thread" id={`comment-thread-${root.id}`}>
      <blockquote className="comment-anchor">{root.anchorText ?? '글 전체에 대한 댓글'}</blockquote>
      <CommentText comment={root} />
      {thread.replies.map((reply) => <CommentText key={reply.id} comment={reply} />)}
      {replying
        ? <ReplyForm slug={slug} commentId={root.id} quoted={quoteOf(root.comment)} onReplied={onChanged} onClose={() => updateReplying(false)} />
        : <IconButton icon={IconMessageCircle} label="답글 쓰기" variant="ghost" size="sm" onClick={() => updateReplying(true)} />}
      {(canResolve || root.mine) && <ResolveButton slug={slug} comment={root} onChanged={onChanged} />}
    </article>
  )
}

function CommentText({ comment }: { comment: Comment }) {
  return (
    <div className="comment-text">
      <p className="comment-meta">{comment.author ?? '작성자 없음'} · {comment.createdDate.replace('T', ' ')}</p>
      <p>{comment.comment}</p>
    </div>
  )
}

/** The reply form, opened by the reply icon with the root comment quoted in it; the visitor may change or delete the quote. */
function ReplyForm({ slug, commentId, quoted, onReplied, onClose }: {
  slug: string
  commentId: number
  quoted: string
  onReplied: () => void
  onClose: () => void
}) {
  const [text, updateText] = useState(`${quoted}\n\n`)
  const [failed, updateFailed] = useState(false)
  async function reply() {
    try {
      await replyToComment(slug, commentId, text)
      updateFailed(false)
      onReplied()
      onClose()
    } catch {
      updateFailed(true)
    }
  }
  return (
    <div className="comment-reply">
      <TextArea aria-label="답글" placeholder="답글 (최대 4000자)" value={text} onChange={(event) => updateText(event.target.value)} />
      <div className="comment-draft-actions">
        <Button size="sm" disabled={text.trim() === ''} onClick={() => void reply()}>답글 달기</Button>
        <Button size="sm" variant="ghost" onClick={onClose}>취소</Button>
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
      <Button size="sm" variant="ghost" onClick={() => void change()}>{comment.resolved ? '다시 열기' : '해결'}</Button>
      {failed && <p className="comment-failure">상태를 바꾸지 못했습니다.</p>}
    </div>
  )
}

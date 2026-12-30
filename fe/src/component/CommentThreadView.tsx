import { Button, TextArea } from 'design-system'
import { type FC, useState } from 'react'
import type { Comment, CommentThread } from '../model/Comment.ts'
import { replyToComment, setCommentResolved } from '../model/commentApi.ts'
import './CommentThreads.css'

interface CommentThreadViewProps {
  slug: string
  thread: CommentThread
  /** Whether the visitor is the author of the post, who may resolve any thread; the author of a root comment may resolve its own. */
  canResolve: boolean
  onChanged: () => void
}

/** A root comment on its text, its replies, the reply form and the control that resolves or reopens the thread. */
export const CommentThreadView: FC<CommentThreadViewProps> = ({ slug, thread, canResolve, onChanged }) => {
  const root = thread.comment
  return (
    <article className="comment-thread" id={`comment-thread-${root.id}`}>
      <blockquote className="comment-anchor">{root.anchorText ?? '글 전체에 대한 댓글'}</blockquote>
      <CommentText comment={root} />
      {thread.replies.map((reply) => <CommentText key={reply.id} comment={reply} />)}
      <ReplyForm slug={slug} commentId={root.id} onReplied={onChanged} />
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

function ReplyForm({ slug, commentId, onReplied }: { slug: string; commentId: number; onReplied: () => void }) {
  const [text, updateText] = useState('')
  const [failed, updateFailed] = useState(false)
  async function reply() {
    try {
      await replyToComment(slug, commentId, text)
      updateText('')
      updateFailed(false)
      onReplied()
    } catch {
      updateFailed(true)
    }
  }
  return (
    <div className="comment-reply">
      <TextArea aria-label="답글" placeholder="답글 (최대 4000자)" value={text} onChange={(event) => updateText(event.target.value)} />
      <Button size="sm" disabled={text.trim() === ''} onClick={() => void reply()}>답글 달기</Button>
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

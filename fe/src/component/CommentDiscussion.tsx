import { Button, IconButton, Text } from 'design-system'
import { IconX } from '@tabler/icons-react'
import type { FC } from 'react'
import type { CommentThread } from '../model/Comment.ts'
import { ModalDialog } from './ModalDialog.tsx'
import './CommentThreads.css'

interface CommentDiscussionProps {
  threads: CommentThread[]
  /** Called with the thread the visitor picked; the layer closes and the thread's text is shown. */
  onPick: (thread: CommentThread) => void
  onClose: () => void
}

/** The layer that lists every thread of the post by the text it was made on, a click on one picks it. */
export const CommentDiscussion: FC<CommentDiscussionProps> = ({ threads, onPick, onClose }) => (
  <ModalDialog label="토론 보기" onClose={onClose} wide>
    <div className="comment-discussion-head">
      <Text variant="heading">토론 보기</Text>
      <IconButton icon={IconX} label="토론 보기 닫기" variant="ghost" size="sm" onClick={onClose} />
    </div>
    {threads.length === 0 && <p>아직 댓글이 없습니다.</p>}
    <ul className="comment-discussion-list">
      {threads.map((thread) => (
        <li key={thread.comment.id}>
          <Button variant="ghost" onClick={() => onPick(thread)}>
            <span className="comment-discussion-anchor">{thread.comment.anchorText ?? '글 전체에 대한 댓글'}</span>
            <span className="comment-meta">{thread.comment.resolved ? '해결됨' : '열림'} · 답글 {thread.replies.length}개</span>
          </Button>
        </li>
      ))}
    </ul>
  </ModalDialog>
)

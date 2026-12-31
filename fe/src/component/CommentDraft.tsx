import { Button, TextArea } from 'design-system'
import { type FC, type KeyboardEvent, useEffect, useState } from 'react'
import { addComment, CommentWrite } from '../model/commentApi.ts'
import { overlapsLink } from '../model/commentAnchor.ts'
import { markDraftText, unmarkDraftText } from '../model/commentDraftMark.ts'
import { isSubmitKey, COMMENT_PLACEHOLDER } from '../model/commentSubmit.ts'
import { notifyBodyChanged, notifyCommentsChanged, selectThread, setReadingVersion } from '../model/commentStore.ts'
import './CommentThreads.css'

interface CommentDraftProps {
  slug: string
  /** The version of the body the reader shows; the backend refuses a comment made on another version. */
  version: number
  /** The text the visitor picked in the body, which the comment is made on. */
  anchorText: string
  /** Where that text is in the body, marked while the comment is written. */
  range: Range | null
}

/** Shown when the picked text touches a comment already in the body; the backend would refuse it as well. */
const OVERLAP_MESSAGE = '이미 댓글이 달린 텍스트와 겹칩니다. 그 댓글의 답글로 남겨 주세요.'

/**
 * The comment being written in the right column. A saved comment shows its thread; a 409 keeps the text and asks the visitor to
 * read the post again and pick the text again. A text that overlaps a comment already there is refused when the panel opens.
 */
export const CommentDraft: FC<CommentDraftProps> = ({ slug, version, anchorText, range }) => {
  const [text, updateText] = useState('')
  const [overlapping] = useState(() => overlapsLink(range))
  const [failure, updateFailure] = useState<string | null>(overlapping ? OVERLAP_MESSAGE : null)
  useEffect(() => {
    markDraftText(range)
    return unmarkDraftText
  }, [range])
  async function save() {
    const result = await addComment(slug, { version, anchorText, comment: text })
    if (result.state === CommentWrite.SAVED) {
      setReadingVersion(result.creation.version)
      notifyCommentsChanged()
      notifyBodyChanged()
      selectThread(result.creation.comment.id)
      return
    }
    updateFailure(result.state === CommentWrite.CONFLICT
      ? '글이 바뀌었습니다. 새로고침한 뒤 다시 선택해 주세요.'
      : '댓글을 저장하지 못했습니다.')
  }
  return (
    <section className="comment-aside" aria-label="댓글 달기">
      <TextArea
        aria-label="댓글"
        placeholder={COMMENT_PLACEHOLDER}
        value={text}
        onChange={(event) => updateText(event.target.value)}
        onKeyDown={(event: KeyboardEvent<HTMLTextAreaElement>) => {
          if (isSubmitKey(event) && text.trim() !== '' && !overlapping) {
            event.preventDefault()
            void save()
          }
        }}
      />
      <div className="comment-draft-actions">
        <Button variant="primary" size="sm" disabled={text.trim() === '' || overlapping} onClick={() => void save()}>댓글 달기</Button>
        <Button variant="ghost" size="sm" onClick={() => selectThread(null)}>취소</Button>
      </div>
      {failure !== null && <p className="comment-failure">{failure}</p>}
    </section>
  )
}

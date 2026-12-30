import { Button, TextArea } from 'design-system'
import { type FC, type RefObject, useEffect, useState } from 'react'
import { addComment, CommentWrite } from '../model/commentApi.ts'
import './CommentThreads.css'

interface CommentComposerProps {
  slug: string
  /** The version of the body the reader shows; the backend refuses a comment made on another version. */
  version: number
  /** The element that holds the body: only a text selected inside it can be commented on. */
  bodyRef: RefObject<HTMLElement | null>
  /** Called once the comment is saved, so the threads show it. */
  onSaved: () => void
}

/** Takes the text the visitor selects in the body and offers to comment on it. The picked text stays until it is saved. */
export const CommentComposer: FC<CommentComposerProps> = ({ slug, version, bodyRef, onSaved }) => {
  const [picked, updatePicked] = useState<string | null>(null)
  useEffect(() => {
    function pick() {
      const selection = window.getSelection()
      const text = selection?.toString().trim() ?? ''
      const node = selection?.anchorNode ?? null
      if (text !== '' && node !== null && bodyRef.current?.contains(node)) {
        updatePicked(text)
      }
    }
    document.addEventListener('mouseup', pick)
    return () => document.removeEventListener('mouseup', pick)
  }, [bodyRef])
  if (picked === null) {
    return null
  }
  return (
    <CommentForm
      key={picked}
      slug={slug}
      version={version}
      anchorText={picked}
      onSaved={() => {
        updatePicked(null)
        onSaved()
      }}
    />
  )
}

function CommentForm({ slug, version, anchorText, onSaved }: { slug: string; version: number; anchorText: string; onSaved: () => void }) {
  const [text, updateText] = useState('')
  const [failure, updateFailure] = useState<string | null>(null)
  async function save() {
    const result = await addComment(slug, { version, anchorText, comment: text })
    if (result.state === CommentWrite.SAVED) {
      onSaved()
      return
    }
    updateFailure(result.state === CommentWrite.CONFLICT
      ? '글이 바뀌었습니다. 새로고침한 뒤 다시 선택해 주세요.'
      : '댓글을 저장하지 못했습니다.')
  }
  return (
    <section className="comment-composer" aria-label="댓글 달기">
      <blockquote className="comment-anchor">{anchorText}</blockquote>
      <TextArea aria-label="댓글" placeholder="댓글 (최대 4000자)" value={text} onChange={(event) => updateText(event.target.value)} />
      <Button variant="primary" size="sm" disabled={text.trim() === ''} onClick={() => void save()}>댓글 달기</Button>
      {failure !== null && <p className="comment-failure">{failure}</p>}
    </section>
  )
}

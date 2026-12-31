import { IconButton } from 'design-system'
import { IconMessageCirclePlus } from '@tabler/icons-react'
import { type FC, type RefObject, useEffect, useState } from 'react'
import { commentableOf, trimmedRangeOf } from '../model/commentAnchor.ts'
import { openDraft } from '../model/commentStore.ts'
import './CommentThreads.css'

/** The selected text, its range, and where its icon goes: the end of the selection, in window coordinates. */
interface Picked {
  text: string
  range: Range
  x: number
  y: number
}

/**
 * The picked text of the body's current selection, or null when the selection is not in the post's content: the title, the tool
 * line and the date are outside it.
 */
function pickedOf(body: HTMLElement | null): Picked | null {
  const selection = window.getSelection()
  const content = body?.querySelector('.post-article-content') ?? null
  if (content === null || selection === null || selection.isCollapsed || selection.rangeCount === 0) {
    return null
  }
  const range = trimmedRangeOf(selection.getRangeAt(0))
  if (range === null || !commentableOf(range, content)) {
    return null
  }
  const rects = range.getClientRects()
  const end = rects.item(rects.length - 1)
  return end === null ? null : { text: range.toString().trim(), range, x: end.right, y: end.bottom }
}

/**
 * Shows a comment icon at the end of a text selected in the body. A press on it opens the comment in the right column with the
 * text as its anchor. The icon goes when the selection is cleared or the page scrolls, since its place would then be wrong.
 */
export const CommentComposer: FC<{ bodyRef: RefObject<HTMLElement | null> }> = ({ bodyRef }) => {
  const [picked, updatePicked] = useState<Picked | null>(null)
  useEffect(() => {
    const onSelectionChange = () => updatePicked(pickedOf(bodyRef.current))
    const onScroll = () => updatePicked(null)
    document.addEventListener('selectionchange', onSelectionChange)
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => {
      document.removeEventListener('selectionchange', onSelectionChange)
      window.removeEventListener('scroll', onScroll)
    }
  }, [bodyRef])
  if (picked === null) {
    return null
  }
  return (
    <IconButton
      className="comment-icon"
      icon={IconMessageCirclePlus}
      label="댓글 달기"
      variant="secondary"
      size="sm"
      style={{ left: picked.x, top: picked.y }}
      onMouseDown={(event) => event.preventDefault()}
      onClick={() => {
        openDraft(picked.text, picked.range)
        updatePicked(null)
      }}
    />
  )
}

import { IconArrowDown, IconArrowUp, IconX } from '@tabler/icons-react'
import { useCellValues, viewMode$ } from '@mdxeditor/editor'
import { Button, IconButton, Text, TextInput } from 'design-system'
import type { KeyboardEvent } from 'react'
import { type EditorFind, useEditorFind } from '../model/useEditorFind.ts'
import './EditorSearchBar.css'

/**
 * The search bar under the editor's toolbar, per fe/DESIGN.md: what to find with the count of matches and the arrows that
 * move between them, then what to put in their place. Enter goes to the next match (Shift+Enter the previous) or replaces
 * the one in focus; Esc closes the bar. Shown only while open, and never over the Markdown source.
 */
export function EditorSearchBar() {
  const [viewMode] = useCellValues(viewMode$)
  const find = useEditorFind()
  if (!find.open || viewMode === 'source') {
    return null
  }
  return (
    <div className="editor-search-bar" role="search" aria-label="찾기 및 바꾸기">
      <FindLine find={find} />
      <ReplaceLine find={find} />
      <IconButton icon={IconX} label="찾기 닫기" variant="ghost" size="sm" onClick={find.close} />
    </div>
  )
}

/** The text to find, the place of the match in focus among them all, and the arrows to the previous and next match. */
function FindLine({ find }: { find: EditorFind }) {
  const onKeyDown = (event: KeyboardEvent) => {
    if (event.key === 'Enter') {
      event.preventDefault()
      if (event.shiftKey) {
        find.prev()
      } else {
        find.next()
      }
    }
    closesOnEscape(event, find)
  }
  return (
    <div className="editor-search-group">
      <TextInput className="editor-search-input" size="sm" type="search" aria-label="찾을 내용" placeholder="찾기" autoFocus
        value={find.query} onChange={(event) => find.changeQuery(event.target.value)} onKeyDown={onKeyDown} />
      <Text className="editor-search-count" variant="small" tone="tertiary" aria-live="polite">{countText(find)}</Text>
      <IconButton icon={IconArrowUp} label="이전 결과" variant="ghost" size="sm" disabled={find.total === 0} onClick={find.prev} />
      <IconButton icon={IconArrowDown} label="다음 결과" variant="ghost" size="sm" disabled={find.total === 0} onClick={find.next} />
    </div>
  )
}

/** The text to put in place of the matches, and the buttons that replace the one in focus or all of them. */
function ReplaceLine({ find }: { find: EditorFind }) {
  const onKeyDown = (event: KeyboardEvent) => {
    if (event.key === 'Enter') {
      event.preventDefault()
      find.replaceOne()
    }
    closesOnEscape(event, find)
  }
  return (
    <div className="editor-search-group">
      <TextInput className="editor-search-input" size="sm" aria-label="바꿀 내용" placeholder="바꾸기"
        value={find.replacement} onChange={(event) => find.changeReplacement(event.target.value)} onKeyDown={onKeyDown} />
      <Button size="sm" disabled={find.position === 0} onClick={find.replaceOne}>바꾸기</Button>
      <Button size="sm" disabled={find.total === 0} onClick={find.replaceAll}>모두 바꾸기</Button>
    </div>
  )
}

function closesOnEscape(event: KeyboardEvent, find: EditorFind) {
  if (event.key === 'Escape') {
    event.preventDefault()
    find.close()
  }
}

/** Nothing before a query, 없음 without matches, the number of them until one is in focus, then its place: 3/12. */
function countText({ query, position, total }: EditorFind): string {
  if (query === '') {
    return ''
  }
  if (total === 0) {
    return '없음'
  }
  return position === 0 ? `${total}개` : `${position}/${total}`
}

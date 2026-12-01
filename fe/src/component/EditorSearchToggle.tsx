import { IconSearch } from '@tabler/icons-react'
import { useCellValues, useEditorSearch, viewMode$ } from '@mdxeditor/editor'
import { IconButton } from 'design-system'
import { useFindShortcut } from '../model/useEditorFind.ts'

/** The 찾기 button of the editor's toolbar, which opens and closes the search bar; ⌘F (Ctrl+F) in the body opens it too. */
export function EditorSearchToggle() {
  const [viewMode] = useCellValues(viewMode$)
  const { isSearchOpen, toggleSearch } = useEditorSearch()
  useFindShortcut()
  if (viewMode === 'source') {
    return null
  }
  return (
    <IconButton className="editor-search-toggle" icon={IconSearch} label="찾기 및 바꾸기" size="sm" aria-pressed={isSearchOpen}
      onClick={toggleSearch} />
  )
}

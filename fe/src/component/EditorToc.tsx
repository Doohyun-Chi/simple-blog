import { IconListDetails } from '@tabler/icons-react'
import { contentEditableRef$, editorWrapperElementRef$, searchOpen$, useCellValues, viewMode$ } from '@mdxeditor/editor'
import { IconButton } from 'design-system'
import { createPortal } from 'react-dom'
import { hintOf, Hotkeys, useHotkeys } from '../model/hotkeys.ts'
import { useCursorHeading } from '../model/useCurrentHeading.ts'
import { useTocPanel } from '../model/useTocPanel.ts'
import { scrollEditorToEntry, useEditorToc } from '../model/useEditorToc.ts'
import { TocPanel } from './PostToc.tsx'
import './EditorToc.css'

/**
 * The 목차 button of the editor's toolbar, per fe/DESIGN.md. Its panel lists the headings of the body as it is written and
 * scrolls the editor to the one picked. The toolbar clips what overflows it, so the panel is put in the editor's box, at
 * its upper right under the toolbar, and under the search bar while that is open. Not shown while the Markdown source is; disabled while the body has no headings.
 */
export function EditorToc() {
  const [viewMode, wrapper, searchOpen, contentEditable] = useCellValues(viewMode$, editorWrapperElementRef$, searchOpen$, contentEditableRef$)
  const entries = useEditorToc()
  const { open, setOpen, toggle, focus } = useTocPanel('.editor-toc-toggle')
  const box = wrapper?.current ?? null
  const current = useCursorHeading(entries, contentEditable?.current ?? null, open)
  useHotkeys([[Hotkeys.TOC, () => entries.length > 0 && toggle()]])
  if (viewMode === 'source') {
    return null
  }
  const shown = open && entries.length > 0 && box !== null
  return (
    <>
      <IconButton className="editor-toc-toggle" icon={IconListDetails} label="목차" title={hintOf('목차', Hotkeys.TOC)} size="sm" aria-expanded={shown}
        disabled={entries.length === 0} onClick={() => setOpen(!open)} />
      {shown && createPortal(
        <TocPanel current={current} className={searchOpen ? 'editor-toc-panel editor-toc-panel-below-search' : 'editor-toc-panel'} entries={entries} onPick={scrollEditorToEntry} onClose={() => setOpen(false)} focus={focus} />,
        box,
      )}
    </>
  )
}

import { contentEditableRef$, markdown$, useCellValues } from '@mdxeditor/editor'
import { useMemo } from 'react'
import { entriesOf, type TocEntry } from './useTableOfContents.ts'

/** The element the rich editor scrolls its body in (mdxeditor-full-height makes it the scrolling box). */
const EDITOR_SCROLLER = '.mdxeditor-root-contenteditable'

/**
 * The table of contents of the body being written, read from the headings the rich editor shows. It is read again on
 * every change of the body, so it follows headings as they are typed, renamed or removed: the editor has drawn a change
 * by the time its Markdown is published. Needs to run inside MDXEditor.
 */
export function useEditorToc(): TocEntry[] {
  const [contentEditable, markdown] = useCellValues(contentEditableRef$, markdown$)
  const body = contentEditable?.current ?? null
  // The Markdown is not read; a new one only says the body has changed.
  return useMemo(() => (body === null || markdown === null ? [] : entriesOf(body)), [body, markdown])
}

/** Scrolls the editor, and only the editor, so the heading of the entry shows at the top of its body. */
export function scrollEditorToEntry(entry: TocEntry) {
  const scroller = entry.element.closest(EDITOR_SCROLLER)
  if (scroller === null) {
    return
  }
  const offset = entry.element.getBoundingClientRect().top - scroller.getBoundingClientRect().top
  scroller.scrollTo({ top: scroller.scrollTop + offset, behavior: 'smooth' })
}

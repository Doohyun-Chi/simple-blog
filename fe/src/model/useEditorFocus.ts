import type { MDXEditorMethods } from '@mdxeditor/editor'
import { type FocusEvent, useCallback, useEffect, useRef } from 'react'

const TOOLBAR = '.mdxeditor-toolbar'
const EDITOR = '.mdxeditor'

/** The input to put the focus back in the title, and the template fill (count of fills) that asks for it. */
export function useTitleFocusAfterFill(filled: number) {
  const title = useRef<HTMLInputElement>(null)
  useEffect(() => {
    if (filled === 0) {
      return
    }
    const frame = requestAnimationFrame(() => title.current?.focus())
    return () => cancelAnimationFrame(frame)
  }, [filled])
  return title
}

/** Whether the focus came by the keyboard from outside the editor onto its toolbar. */
function tabbedIntoToolbar(event: FocusEvent<HTMLElement>): boolean {
  const { target, relatedTarget } = event
  const fromOutside = !(relatedTarget instanceof Element && relatedTarget.closest(EDITOR))
  return target.closest(TOOLBAR) !== null && target.matches(':focus-visible') && fromOutside
}

/**
 * Tab from the field above the body lands in the body, not on a toolbar button. The editor of the body is given as `editor`,
 * and `onFocus` goes on the element that holds it. Shift+Tab from the body still reaches the toolbar, and a click on a
 * toolbar button keeps its own focus.
 */
export function useBodyFocusOnTab() {
  const editor = useRef<MDXEditorMethods>(null)
  const onFocus = useCallback((event: FocusEvent<HTMLElement>) => {
    if (tabbedIntoToolbar(event)) {
      editor.current?.focus()
    }
  }, [])
  return { editor, onFocus }
}

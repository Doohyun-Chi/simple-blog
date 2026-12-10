import type { MDXEditorMethods } from '@mdxeditor/editor'
import { type FocusEvent, useCallback, useEffect, useRef, useState } from 'react'

const TOOLBAR = '.mdxeditor-toolbar'
const EDITOR = '.mdxeditor'

/**
 * The input to put the focus in the title, and `focusTitle` to ask for it. The focus moves in an effect after the render
 * that closed the template popup, so the popup's own return of the focus to its button does not take it back.
 */
export function useTitleFocus() {
  const title = useRef<HTMLInputElement>(null)
  const [asked, updateAsked] = useState(0)
  useEffect(() => {
    if (asked > 0) {
      title.current?.focus()
    }
  }, [asked])
  const focusTitle = useCallback(() => updateAsked((count) => count + 1), [])
  return { title, focusTitle }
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

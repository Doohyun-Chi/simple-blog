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

/** Whether the focus came from an element outside the editor, or from nowhere. */
function cameFromOutside(from: EventTarget | null): boolean {
  return !(from instanceof Element) || from.closest(EDITOR) === null
}

/**
 * Tab from the field above the body lands in the body, not on a toolbar button. The editor of the body is given as `editor`,
 * and `onFocusCapture` goes on the element that holds it. Shift+Tab from the body still reaches the toolbar, and a click on a
 * toolbar button keeps its own focus. Tab reaches the toolbar's own element first and the toolbar passes the focus on to a
 * button, so where the focus came from into the toolbar element is kept for the button.
 */
export function useBodyFocusOnTab() {
  const editor = useRef<MDXEditorMethods>(null)
  const enteredFromOutside = useRef(false)
  const onFocusCapture = useCallback((event: FocusEvent<HTMLElement>) => {
    const { target, relatedTarget } = event
    if (target.matches(TOOLBAR)) {
      enteredFromOutside.current = cameFromOutside(relatedTarget)
      return
    }
    const fromToolbar = relatedTarget instanceof Element && relatedTarget.matches(TOOLBAR)
    const outside = fromToolbar ? enteredFromOutside.current : cameFromOutside(relatedTarget)
    if (target.closest(TOOLBAR) !== null && target.matches(':focus-visible') && outside) {
      editor.current?.focus()
    }
  }, [])
  return { editor, onFocusCapture }
}

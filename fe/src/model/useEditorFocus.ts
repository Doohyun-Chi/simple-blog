import type { MDXEditorMethods } from '@mdxeditor/editor'
import { type FocusEvent, type RefObject, useCallback, useEffect, useRef, useState } from 'react'

const TOOLBAR = '.mdxeditor-toolbar'
const EDITOR = '.mdxeditor'
/** A field the writer has already moved to, which the wait for the body must not take the focus from. */
const FIELD = 'input, textarea'
const BODY_INPUT = '[contenteditable="true"]'
/** Frames to keep asking for the focus: about two seconds, long enough for a slow editor chunk and its first render. */
const FOCUS_ATTEMPTS = 120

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

/**
 * Puts the focus in the body of the editor once it is there, when `wanted`. MDXEditor's own autoFocus asks once, right when it
 * starts, and Lexical ignores that while the editable area is not yet mounted; the editor of a post opened from its edit link
 * is loaded lazily and so often starts that way. Hence the focus is asked for on each frame until the body holds it, or the
 * writer has moved into a field.
 */
export function useBodyFocusOnOpen(editor: RefObject<MDXEditorMethods | null>, wanted: boolean) {
  useEffect(() => {
    if (!wanted) {
      return
    }
    let frame = 0
    let attempts = 0
    const tryFocus = () => {
      if (document.activeElement?.matches(FIELD) === true) {
        return
      }
      editor.current?.focus(undefined, { defaultSelection: 'rootStart' })
      attempts += 1
      if (document.activeElement?.matches(BODY_INPUT) !== true && attempts < FOCUS_ATTEMPTS) {
        frame = requestAnimationFrame(tryFocus)
      }
    }
    frame = requestAnimationFrame(tryFocus)
    return () => cancelAnimationFrame(frame)
  }, [editor, wanted])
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

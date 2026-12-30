import type { KeyboardEvent } from 'react'

/** Whether a key press submits a comment: Cmd+Enter on a Mac, Ctrl+Enter elsewhere. */
export function isSubmitKey(event: KeyboardEvent): boolean {
  return event.key === 'Enter' && (event.metaKey || event.ctrlKey)
}

/** The placeholder of an empty comment box, naming the key that submits it. */
export const SUBMIT_HINT = /Mac|iPhone|iPad/.test(navigator.userAgent) ? 'Cmd+Enter로 등록' : 'Ctrl+Enter로 등록'

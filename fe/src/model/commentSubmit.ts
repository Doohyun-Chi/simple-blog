import type { KeyboardEvent } from 'react'

/** Whether a key press submits a comment: Cmd+Enter on a Mac, Ctrl+Enter elsewhere. */
export function isSubmitKey(event: KeyboardEvent): boolean {
  return event.key === 'Enter' && (event.metaKey || event.ctrlKey)
}

/** The placeholder of an empty comment or reply box: the key that submits it, and the length limit. */
export const COMMENT_PLACEHOLDER = /Mac|iPhone|iPad/.test(navigator.userAgent)
  ? 'Cmd+Enter로 등록 · 최대 4000자'
  : 'Ctrl+Enter로 등록 · 최대 4000자'

import { type RefObject, useEffect } from 'react'

/** While `open`, a pointer press outside `ref` or the Escape key calls `close` (fe/DESIGN.md, Menu: collection and layer). */
export function useDismissOnOutside(ref: RefObject<HTMLElement | null>, open: boolean, close: () => void): void {
  useEffect(() => (open ? listenForDismissal(ref, close) : undefined), [ref, open, close])
}

/** Listens for a press outside `ref` and for Escape, and returns the function that stops listening. */
function listenForDismissal(ref: RefObject<HTMLElement | null>, close: () => void): () => void {
  const closeOnPressOutside = (event: PointerEvent) => {
    if (!(event.target instanceof Node) || !ref.current?.contains(event.target)) {
      close()
    }
  }
  const closeOnEscape = (event: KeyboardEvent) => {
    if (event.key === 'Escape') {
      close()
    }
  }
  document.addEventListener('pointerdown', closeOnPressOutside)
  document.addEventListener('keydown', closeOnEscape)
  return () => {
    document.removeEventListener('pointerdown', closeOnPressOutside)
    document.removeEventListener('keydown', closeOnEscape)
  }
}

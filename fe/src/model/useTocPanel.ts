import { useState } from 'react'

/** Where the focus of a table of contents goes. The owner keeps it, so a panel that is remounted in place keeps it too. */
export interface TocFocus {
  /** Remembers what has the focus now, for closing. Called on opening, with the panel about to mount. */
  opening: () => void
  /** Gives the focus back to what had it, or to the toggle on the page when that has left. Called on closing. */
  closing: () => void
  /** Whether the panel that mounts should take the focus; true once after opening, then false. */
  takeWanted: () => boolean
}

function createTocFocus(toggleSelector: string): TocFocus {
  let opener: HTMLElement | null = null
  let wanted = false
  return {
    opening: () => {
      opener = document.activeElement instanceof HTMLElement ? document.activeElement : null
      wanted = true
    },
    closing: () => {
      const target = opener?.isConnected ? opener : document.querySelector<HTMLElement>(toggleSelector)
      opener = null
      target?.focus({ preventScroll: true })
    },
    takeWanted: () => {
      const was = wanted
      wanted = false
      return was
    },
  }
}

/**
 * The open state of a table of contents and where its focus goes. Opening lets the panel take the focus when it mounts. Closing
 * gives the focus back to what had it, or, when that has left the page (the panel moved between the date line and the upper
 * right), to the toggle on the page.
 */
export function useTocPanel(toggleSelector: string) {
  const [open, updateOpen] = useState(false)
  const [focus] = useState(() => createTocFocus(toggleSelector))
  const setOpen = (next: boolean) => {
    if (next) {
      focus.opening()
    } else {
      focus.closing()
    }
    updateOpen(next)
  }
  return { open, setOpen, toggle: () => setOpen(!open), focus }
}

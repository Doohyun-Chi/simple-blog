import { useState } from 'react'

/**
 * What the focus of a table of contents should land on when a panel mounts: 'current' for the heading the body is at; a number for
 * the entry of that index, the one that had the focus before the panel moved; null for nothing.
 */
export type TocFocusWish = 'current' | number | null

/**
 * Where the focus of a table of contents goes. The owner keeps it, so a panel that is remounted in place (docked to floating) keeps it too.
 */
export interface TocFocus {
  /** Remembers what has the focus now, for closing. Called on opening, before the panel mounts; the panel then takes the focus. */
  opening: () => void
  /** Gives the focus back to what had it, or to the toggle on the page when that has left. Called on closing. */
  closing: () => void
  /** Called as the panel unmounts, with what the next panel should focus; null keeps the wish as it is. */
  leaving: (carry: TocFocusWish) => void
  /** What the focus is wanted on now, or null. */
  wanted: () => TocFocusWish
  /** Called once the focus has been moved into the panel. */
  taken: () => void
}

function createTocFocus(toggleSelector: string): TocFocus {
  let opener: HTMLElement | null = null
  let wish: TocFocusWish = null
  return {
    opening: () => {
      opener = document.activeElement instanceof HTMLElement ? document.activeElement : null
      wish = 'current'
    },
    closing: () => {
      const target = opener?.isConnected ? opener : document.querySelector<HTMLElement>(toggleSelector)
      opener = null
      wish = null
      target?.focus({ preventScroll: true })
    },
    leaving: (carry) => {
      // Only a focus inside the panel is carried over: a panel that unmounts without it does not cancel a wish of its opening.
      if (carry !== null) {
        wish = carry
      }
    },
    wanted: () => wish,
    taken: () => {
      wish = null
    },
  }
}

/**
 * The open state of a table of contents and where its focus goes. Opening lets the panel take the focus once it has its current
 * heading. Closing gives the focus back to what had it, or, when that has left the page (the panel moved between the date line and
 * the upper right), to the toggle on the page.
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

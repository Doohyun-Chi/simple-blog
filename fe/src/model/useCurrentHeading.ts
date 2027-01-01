import { useEffect, useState } from 'react'
import { scrollContainerOf } from './listPosition.ts'
import type { TocEntry } from './useTableOfContents.ts'

/** How far below the top of the view a heading still counts as having reached it, per fe/DESIGN.md. */
const REACH_PX = 16

/** The last heading `reached` says is passed, or the first when none is yet; null for a body without headings. */
function lastReached(entries: TocEntry[], reached: (heading: HTMLElement) => boolean): HTMLElement | null {
  const passed = entries.filter((entry) => reached(entry.element))
  return (passed.at(-1) ?? entries[0])?.element ?? null
}

/**
 * The heading the reader is at: the last one that has reached the top of the view, which is the top of the element that scrolls
 * the body (the reading area, below the header), not the window's. Follows the scrolling while `active`.
 */
export function useReaderHeading(entries: TocEntry[], active: boolean): HTMLElement | null {
  const [current, updateCurrent] = useState<HTMLElement | null>(null)
  useEffect(() => {
    const first = entries[0]?.element
    if (!active || first === undefined) {
      return
    }
    const scroller = scrollContainerOf(first)
    const read = () => {
      const top = scroller.getBoundingClientRect().top
      // A pixel of rounding is allowed: a heading the table of contents scrolled to lands exactly REACH_PX below the top.
      updateCurrent(lastReached(entries, (heading) => heading.getBoundingClientRect().top - top <= REACH_PX + 1))
    }
    read()
    // Scroll events of the body do not bubble up to the window, so they are caught on the way down, as BackToTop does.
    document.addEventListener('scroll', read, { capture: true, passive: true })
    window.addEventListener('resize', read)
    return () => {
      document.removeEventListener('scroll', read, { capture: true })
      window.removeEventListener('resize', read)
    }
  }, [entries, active])
  return current
}

/** Whether `heading` holds the cursor node, or comes before it in the body. */
function precedes(heading: HTMLElement, cursor: Node): boolean {
  return heading.contains(cursor) || (heading.compareDocumentPosition(cursor) & Node.DOCUMENT_POSITION_FOLLOWING) !== 0
}

/**
 * The heading the cursor is at: the last one before it. Follows the cursor while `active`; while the cursor is outside the
 * body, as when the panel has the focus, it stays where it was.
 */
export function useCursorHeading(entries: TocEntry[], body: HTMLElement | null, active: boolean): HTMLElement | null {
  const [current, updateCurrent] = useState<HTMLElement | null>(null)
  useEffect(() => {
    if (!active) {
      return
    }
    const read = () => {
      const cursor = document.getSelection()?.anchorNode ?? null
      if (cursor !== null && body?.contains(cursor) === true) {
        updateCurrent(lastReached(entries, (heading) => precedes(heading, cursor)))
      }
    }
    read()
    document.addEventListener('selectionchange', read)
    return () => document.removeEventListener('selectionchange', read)
  }, [entries, body, active])
  return current ?? entries[0]?.element ?? null
}

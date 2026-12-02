import { useCallback, useEffect, useState } from 'react'
import { headingOfLink } from './postLink.ts'

/** A heading of the body as the table of contents lists it. `depth` is 0 for the highest level the body uses. */
export interface TocEntry {
  text: string
  depth: number
  element: HTMLElement
}

/** The headings the table of contents lists, per fe/DESIGN.md. */
const TOC_HEADINGS = 'h1, h2, h3, h4'

/** The levels of heading elements, by tag name. */
const HEADING_LEVELS: Record<string, number> = { H1: 1, H2: 2, H3: 3, H4: 4 }

/** The headings of the rendered body, in the order they appear; those without text are left out. */
export function entriesOf(body: HTMLElement): TocEntry[] {
  const headings = Array.from(body.querySelectorAll<HTMLElement>(TOC_HEADINGS)).filter((heading) => heading.textContent.trim() !== '')
  const top = Math.min(...headings.map((heading) => HEADING_LEVELS[heading.tagName]))
  return headings.map((heading) => ({ text: heading.textContent.trim(), depth: HEADING_LEVELS[heading.tagName] - top, element: heading }))
}

export interface TableOfContents {
  /** The ref callback of the element the body is rendered in: it reads the headings. */
  readBody: (body: HTMLElement | null) => void
  entries: TocEntry[]
}

/**
 * The table of contents of a rendered body, read from its heading elements when the element it is rendered in mounts. The
 * reader mounts a new article for each post, so the body never changes under it. Reading the page rather than the source
 * covers Markdown and the HTML of posts migrated from WordPress alike.
 */
export function useTableOfContents(): TableOfContents {
  const [entries, updateEntries] = useState<TocEntry[]>([])
  const readBody = useCallback((body: HTMLElement | null) => {
    if (body !== null) {
      updateEntries(entriesOf(body))
    }
  }, [])
  return { readBody, entries }
}

/** Scrolls the body so the heading of the entry shows at the top of the view; smoothly unless told otherwise. */
export function scrollToEntry(entry: TocEntry, behavior: ScrollBehavior = 'smooth') {
  entry.element.scrollIntoView({ behavior, block: 'start' })
}

/** The first entry whose heading reads `text`, which a link to a heading of the body names; null when the body has none. */
export function entryOfHeading(entries: TocEntry[], text: string): TocEntry | null {
  return entries.find((entry) => entry.text === text) ?? null
}

/** Scrolls to the heading the address's `#…` names, if the body has it. */
function revealHashedHeading(entries: TocEntry[], behavior: ScrollBehavior) {
  const heading = headingOfLink(window.location.hash)
  const entry = heading === null ? null : entryOfHeading(entries, heading)
  if (entry !== null) {
    scrollToEntry(entry, behavior)
  }
}

/** How long after opening the page the heading is held in place while the content above it settles. */
const SETTLE_MS = 3000

/** The events that show the reader has taken over the scrolling. */
const READER_INPUTS = ['wheel', 'touchstart', 'keydown', 'pointerdown'] as const

/**
 * Holds the page at the heading its address names as the content above it loads: images and the like push the heading
 * down, and a jump made before that would leave it below the view. It re-aligns whenever the body changes size, until the
 * reader scrolls or SETTLE_MS has passed. Returns what ends it.
 */
function holdAtHashedHeading(entries: TocEntry[]): () => void {
  const body = entries[0]?.element.parentElement
  if (body === null || body === undefined || headingOfLink(window.location.hash) === null) {
    return () => {}
  }
  const align = () => revealHashedHeading(entries, 'instant')
  const observer = new ResizeObserver(align)
  const timer = window.setTimeout(() => observer.disconnect(), SETTLE_MS)
  const stop = () => {
    observer.disconnect()
    window.clearTimeout(timer)
    READER_INPUTS.forEach((type) => window.removeEventListener(type, stop))
  }
  READER_INPUTS.forEach((type) => window.addEventListener(type, stop, { once: true }))
  observer.observe(body)
  align()
  return stop
}

/**
 * Brings the body to the heading the address names: once the headings are read, for a page opened with a `#…`, and again
 * whenever the fragment changes, as with Back after following a link to a heading.
 */
export function useHashedHeading(entries: TocEntry[]) {
  useEffect(() => {
    const reveal = () => revealHashedHeading(entries, 'smooth')
    const release = holdAtHashedHeading(entries)
    window.addEventListener('hashchange', reveal)
    return () => {
      release()
      window.removeEventListener('hashchange', reveal)
    }
  }, [entries])
}

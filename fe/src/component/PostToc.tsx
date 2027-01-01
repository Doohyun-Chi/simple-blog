import { IconEdit, IconListDetails, IconX } from '@tabler/icons-react'
import { IconButton, Text } from 'design-system'
import { useEffect, useLayoutEffect, useRef, type KeyboardEvent } from 'react'
import { hintOf, Hotkeys } from '../model/hotkeys.ts'
import type { TocFocus, TocFocusWish } from '../model/useTocPanel.ts'
import { scrollToEntry, type TocEntry } from '../model/useTableOfContents.ts'
import './PostToc.css'

interface PostTocProps {
  entries: TocEntry[]
  open: boolean
  onToggle: (open: boolean) => void
  /** Whether it sits in the date line, left of the like box; otherwise it floats at the upper right of the body. */
  docked: boolean
  /** The heading the reader is at, which the panel marks. */
  current: HTMLElement | null
  /** Where the 편집하기 link beside the title goes; without it the panel has no link. */
  editHref?: string
  /** Where the focus goes when the panel opens and closes, kept by the owner across remounts. */
  focus: TocFocus
}

/**
 * The 목차 icon with the table of contents opening below it, per fe/DESIGN.md. Nothing shows for a body without headings.
 */
export function PostToc({ entries, open, onToggle, docked, current, editHref, focus }: PostTocProps) {
  if (entries.length === 0) {
    return null
  }
  return (
    <div className={docked ? 'post-toc post-toc-docked' : 'post-toc post-toc-floating'}>
      <div className="post-toc-anchor">
        <IconButton className="post-toc-toggle" icon={IconListDetails} label="목차" title={hintOf('목차', Hotkeys.TOC)} size={docked ? 'sm' : 'md'} aria-expanded={open}
          onClick={() => onToggle(!open)} />
        {open && <TocPanel entries={entries} current={current} onClose={() => onToggle(false)} editHref={editHref} focus={focus} />}
      </div>
    </div>
  )
}

interface TocPanelProps {
  entries: TocEntry[]
  /** The heading the body is at, which is marked and shown when the panel opens. */
  current: HTMLElement | null
  onClose: () => void
  /** Scrolls the body to the heading of an entry; by default the page scrolls it to the top of the view. */
  onPick?: (entry: TocEntry) => void
  /** Another class for the panel, to place it elsewhere than below the icon. */
  className?: string
  /** Where the 편집하기 link beside the title goes; the editor's panel has none. */
  editHref?: string
  /** Where the focus goes when the panel opens; closing gives it back through the owner. */
  focus: TocFocus
}

/**
 * Scrolls the list so the item shows, and nothing else: the page keeps its place, so a smooth scroll of the body is not cut short.
 */
function keepInView(list: HTMLElement, item: HTMLElement) {
  const frame = list.getBoundingClientRect()
  const box = item.getBoundingClientRect()
  if (box.top < frame.top) {
    list.scrollTop -= frame.top - box.top
  } else if (box.bottom > frame.bottom) {
    list.scrollTop += box.bottom - frame.bottom
  }
}

/** Moves the focus to the previous or next heading of the list with ↑ and ↓, and closes the panel with Esc. */
function navigate(event: KeyboardEvent<HTMLElement>, onClose: () => void) {
  if (event.key === 'Escape') {
    onClose()
    return
  }
  const step = { ArrowUp: -1, ArrowDown: 1 }[event.key]
  if (step !== undefined) {
    event.preventDefault()
    const links = Array.from(event.currentTarget.querySelectorAll<HTMLElement>('.post-toc-link'))
    const next = links[links.indexOf(document.activeElement as HTMLElement) + step]
    const list = event.currentTarget.querySelector<HTMLElement>('.post-toc-list')
    next?.focus({ preventScroll: true })
    if (next !== undefined && list !== null) {
      keepInView(list, next)
    }
  }
}

/**
 * Keeps the current heading in view of the list as the body moves. The focus goes to the current heading when it is wanted and the
 * heading is marked; until then it waits, as the first open has no current heading yet. A panel that is only moved (docked to
 * floating) takes the focus only when the focus was in it.
 */
function useCurrentInList(current: HTMLElement | null, focus: TocFocus) {
  const panel = useRef<HTMLElement>(null)
  useEffect(() => {
    const list = panel.current?.querySelector<HTMLElement>('.post-toc-list')
    const mark = panel.current?.querySelector<HTMLElement>('[aria-current]')
    if (list !== null && list !== undefined && mark !== null && mark !== undefined) {
      keepInView(list, mark)
    }
  }, [current])
  useEffect(() => {
    const target = targetOf(panel.current, focus.wanted())
    if (target !== undefined) {
      target.focus({ preventScroll: true })
      focus.taken()
    }
  }, [current, focus])
  useLayoutEffect(() => {
    const node = panel.current
    return () => focus.leaving(node === null ? null : wishOf(node))
  }, [focus])
  return panel
}

/** The element the focus is wanted on, if it is in the panel yet: the entry of the index, or the heading the body is at. */
function targetOf(panel: HTMLElement | null, wish: TocFocusWish): HTMLElement | undefined {
  if (panel === null || wish === null) {
    return undefined
  }
  if (typeof wish === 'number') {
    return panel.querySelectorAll<HTMLElement>('.post-toc-link')[wish] ?? undefined
  }
  return panel.querySelector<HTMLElement>('[aria-current]') ?? undefined
}

/** Where the focus goes on the next panel, when it is inside this one now: the entry it is on, else the heading the body is at. */
function wishOf(panel: HTMLElement): TocFocusWish {
  if (!panel.contains(document.activeElement)) {
    return null
  }
  const links = Array.from(panel.querySelectorAll<HTMLElement>('.post-toc-link'))
  const index = links.indexOf(document.activeElement as HTMLElement)
  return index === -1 ? 'current' : index
}

/** The open table of contents: each heading, indented by its level, scrolls the body to it. */
export function TocPanel({ entries, current, onClose, onPick = scrollToEntry, className, editHref, focus }: TocPanelProps) {
  const panel = useCurrentInList(current, focus)
  return (
    <nav ref={panel} className={className === undefined ? 'post-toc-panel' : `post-toc-panel ${className}`} aria-label="목차"
      onKeyDown={(event) => navigate(event, onClose)}>
      <div className="post-toc-header">
        <div className="post-toc-title">
          <Text variant="label">목차</Text>
          {editHref !== undefined && (
            <a className="post-article-edit" href={editHref} title={hintOf('편집하기', Hotkeys.TOGGLE_VIEW)}>
              <IconEdit size="1.1em" aria-hidden="true" />
              편집하기
            </a>
          )}
        </div>
        <IconButton icon={IconX} label="목차 닫기" variant="ghost" size="sm" onClick={onClose} />
      </div>
      <ol className="post-toc-list">
        {entries.map((entry, index) => (
          <li key={index} className={`post-toc-depth-${entry.depth}`}>
            <button type="button" className="post-toc-link" title={entry.text} aria-current={entry.element === current ? 'location' : undefined}
              onClick={() => onPick(entry)}>{entry.text}</button>
          </li>
        ))}
      </ol>
    </nav>
  )
}

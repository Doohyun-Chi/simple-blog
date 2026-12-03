import { IconListDetails, IconX } from '@tabler/icons-react'
import { IconButton, Text } from 'design-system'
import { useEffect, useRef, type KeyboardEvent } from 'react'
import { hintOf, Hotkeys } from '../model/hotkeys.ts'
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
}

/**
 * The 목차 icon with the table of contents opening below it, per fe/DESIGN.md. Nothing shows for a body without headings.
 */
export function PostToc({ entries, open, onToggle, docked, current }: PostTocProps) {
  if (entries.length === 0) {
    return null
  }
  return (
    <div className={docked ? 'post-toc post-toc-docked' : 'post-toc post-toc-floating'}>
      <div className="post-toc-anchor">
        <IconButton className="post-toc-toggle" icon={IconListDetails} label="목차" title={hintOf('목차', Hotkeys.TOC)} size={docked ? 'sm' : 'md'} aria-expanded={open}
          onClick={() => onToggle(!open)} />
        {open && <TocPanel entries={entries} current={current} onClose={() => onToggle(false)} />}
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
    links[links.indexOf(document.activeElement as HTMLElement) + step]?.focus()
  }
}

/**
 * Takes the focus to the current heading when the panel opens, and gives it back to where it was when the panel closes.
 * The current heading is kept in view of the panel as the body moves.
 */
function useCurrentFocus(current: HTMLElement | null) {
  const panel = useRef<HTMLElement>(null)
  const before = useRef(document.activeElement)
  const focused = useRef(false)
  useEffect(() => {
    const mark = panel.current?.querySelector<HTMLElement>('[aria-current]')
    if (!focused.current) {
      mark?.focus({ preventScroll: true })
      focused.current = mark !== undefined && mark !== null
    }
    mark?.scrollIntoView({ block: 'nearest' })
  }, [current])
  useEffect(() => {
    const opener = before.current
    return () => {
      focused.current = false
      if (opener instanceof HTMLElement) {
        opener.focus({ preventScroll: true })
      }
    }
  }, [])
  return panel
}

/** The open table of contents: each heading, indented by its level, scrolls the body to it. */
export function TocPanel({ entries, current, onClose, onPick = scrollToEntry, className }: TocPanelProps) {
  const panel = useCurrentFocus(current)
  return (
    <nav ref={panel} className={className === undefined ? 'post-toc-panel' : `post-toc-panel ${className}`} aria-label="목차"
      onKeyDown={(event) => navigate(event, onClose)}>
      <div className="post-toc-header">
        <Text variant="label">목차</Text>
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

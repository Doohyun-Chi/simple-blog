import { IconListDetails, IconX } from '@tabler/icons-react'
import { IconButton, Text } from 'design-system'
import { hintOf, Hotkeys } from '../model/hotkeys.ts'
import { scrollToEntry, type TocEntry } from '../model/useTableOfContents.ts'
import './PostToc.css'

interface PostTocProps {
  entries: TocEntry[]
  open: boolean
  onToggle: (open: boolean) => void
  /** Whether it sits in the date line, left of the like box; otherwise it floats at the upper right of the body. */
  docked: boolean
}

/**
 * The 목차 icon with the table of contents opening below it, per fe/DESIGN.md. Nothing shows for a body without headings.
 */
export function PostToc({ entries, open, onToggle, docked }: PostTocProps) {
  if (entries.length === 0) {
    return null
  }
  return (
    <div className={docked ? 'post-toc post-toc-docked' : 'post-toc post-toc-floating'}>
      <div className="post-toc-anchor">
        <IconButton className="post-toc-toggle" icon={IconListDetails} label="목차" title={hintOf('목차', Hotkeys.TOC)} size={docked ? 'sm' : 'md'} aria-expanded={open}
          onClick={() => onToggle(!open)} />
        {open && <TocPanel entries={entries} onClose={() => onToggle(false)} />}
      </div>
    </div>
  )
}

interface TocPanelProps {
  entries: TocEntry[]
  onClose: () => void
  /** Scrolls the body to the heading of an entry; by default the page scrolls it to the top of the view. */
  onPick?: (entry: TocEntry) => void
  /** Another class for the panel, to place it elsewhere than below the icon. */
  className?: string
}

/** The open table of contents: each heading, indented by its level, scrolls the body to it. */
export function TocPanel({ entries, onClose, onPick = scrollToEntry, className }: TocPanelProps) {
  return (
    <nav className={className === undefined ? 'post-toc-panel' : `post-toc-panel ${className}`} aria-label="목차">
      <div className="post-toc-header">
        <Text variant="label">목차</Text>
        <IconButton icon={IconX} label="목차 닫기" variant="ghost" size="sm" onClick={onClose} />
      </div>
      <ol className="post-toc-list">
        {entries.map((entry, index) => (
          <li key={index} className={`post-toc-depth-${entry.depth}`}>
            <button type="button" className="post-toc-link" title={entry.text} onClick={() => onPick(entry)}>{entry.text}</button>
          </li>
        ))}
      </ol>
    </nav>
  )
}

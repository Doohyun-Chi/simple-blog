import { IconListDetails, IconX } from '@tabler/icons-react'
import { IconButton, Text } from 'design-system'
import { useState } from 'react'
import { scrollToEntry, type TocEntry } from '../model/useTableOfContents.ts'
import './PostToc.css'

/**
 * The table of contents floating at the upper right of the body, per fe/DESIGN.md: the 목차 icon, or the open panel with
 * the close icon in its place. Either stays put while the body scrolls. Nothing shows for a body without headings.
 */
export function PostToc({ entries }: { entries: TocEntry[] }) {
  const [open, updateOpen] = useState(false)
  if (entries.length === 0) {
    return null
  }
  return (
    <div className="post-toc">
      {open ? (
        <TocPanel entries={entries} onClose={() => updateOpen(false)} />
      ) : (
        <IconButton className="post-toc-toggle" icon={IconListDetails} label="목차" onClick={() => updateOpen(true)} />
      )}
    </div>
  )
}

/** The open table of contents: each heading, indented by its level, scrolls the body to it. */
function TocPanel({ entries, onClose }: { entries: TocEntry[]; onClose: () => void }) {
  return (
    <nav className="post-toc-panel" aria-label="목차">
      <div className="post-toc-header">
        <Text variant="label">목차</Text>
        <IconButton icon={IconX} label="목차 닫기" variant="ghost" size="sm" onClick={onClose} />
      </div>
      <ol className="post-toc-list">
        {entries.map((entry, index) => (
          <li key={index} className={`post-toc-depth-${entry.depth}`}>
            <button type="button" className="post-toc-link" title={entry.text} onClick={() => scrollToEntry(entry)}>{entry.text}</button>
          </li>
        ))}
      </ol>
    </nav>
  )
}

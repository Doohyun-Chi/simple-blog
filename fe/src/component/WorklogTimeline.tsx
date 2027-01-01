import type { WorklogEntry } from '../model/worklog.ts'
import { timelineRowsOf } from '../model/worklogView.ts'
import { WorklogEntryItem } from './WorklogEntryItem.tsx'
import './WorklogTimeline.css'

interface WorklogTimelineProps {
  slug: string
  entries: WorklogEntry[]
}

/** The entries in the order they started, with a header for each day. */
export function WorklogTimeline({ slug, entries }: WorklogTimelineProps) {
  const rows = timelineRowsOf(entries)
  if (rows.length === 0) {
    return null
  }
  return (
    <section className="worklog-section">
      <h3 className="worklog-section-title">타임라인</h3>
      <ol className="worklog-timeline">
        {rows.map((row) => (row.kind === 'day' ? (
          <li key={`day-${row.label}`} className="worklog-day">{row.label}</li>
        ) : (
          <WorklogEntryItem key={row.entry.id} slug={slug} entry={row.entry} />
        )))}
      </ol>
    </section>
  )
}

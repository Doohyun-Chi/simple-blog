import { IconChevronDown, IconChevronRight } from '@tabler/icons-react'
import { WORKLOG_STATUS_LABEL, WorklogStatus, type WorklogSummary } from '../model/worklog.ts'
import { useWorklog } from '../model/useWorklog.ts'
import { dateTimeTextOf } from '../model/worklogTime.ts'
import { totalsLineOf } from '../model/worklogView.ts'
import { ArchitectureStatus } from './ArchitectureStatus.tsx'
import { WorklogDetail } from './WorklogDetail.tsx'

interface WorklogRowProps {
  slug: string
  summary: WorklogSummary
  /** The time of the last list read, so that a failed timeline is tried again on the next one. */
  listStamp: number
  expanded: boolean
  onToggle: (worklogId: number) => void
  onListChanged: () => void
}

/** One worklog of the list: its title, status and start; a click opens its timeline in place and reads it then. */
export function WorklogRow({ slug, summary, listStamp, expanded, onToggle, onListChanged }: WorklogRowProps) {
  const reading = useWorklog(slug, summary, expanded, listStamp)
  const panelId = `worklog-${summary.id}`
  return (
    <li className="worklog-row">
      <div className="worklog-row-head">
        <button type="button" className="worklog-row-toggle" aria-expanded={expanded} aria-controls={panelId}
          onClick={() => onToggle(summary.id)}>
          {expanded ? <IconChevronDown size="1em" aria-hidden="true" /> : <IconChevronRight size="1em" aria-hidden="true" />}
          <span className="worklog-row-title">{summary.title}</span>
        </button>
        <span className="worklog-row-meta">
          <ArchitectureStatus {...WORKLOG_STATUS_LABEL[summary.status]} />
          <time dateTime={summary.createdDate}>{dateTimeTextOf(summary.createdDate)}</time>
        </span>
      </div>
      {!expanded && summary.status === WorklogStatus.COMPLETED && <p className="worklog-row-totals">{totalsLineOf(summary)}</p>}
      {expanded && (
        <div id={panelId} className="worklog-row-panel">
          <WorklogDetail slug={slug} reading={reading} onListChanged={onListChanged} />
        </div>
      )}
    </li>
  )
}

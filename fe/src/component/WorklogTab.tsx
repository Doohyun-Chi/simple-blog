import type { WorklogSummary } from '../model/worklog.ts'
import { WorklogRow } from './WorklogRow.tsx'
import './WorklogTab.css'

interface WorklogTabProps {
  slug: string
  worklogs: WorklogSummary[]
  /** When the list was last read; the rows read their timelines again after a read of the list. */
  checkedAt: Date | null
  expanded: ReadonlySet<number>
  onToggle: (worklogId: number) => void
  /** Reads the list again, after a completion changed a worklog. */
  onListChanged: () => void
}

/** The Worklog tab: the worklogs of the post, newest first, each opened in place. */
export function WorklogTab({ slug, worklogs, checkedAt, expanded, onToggle, onListChanged }: WorklogTabProps) {
  if (worklogs.length === 0) {
    return <p className="architecture-empty">아직 작업 기록이 없습니다.</p>
  }
  const listStamp = checkedAt === null ? 0 : checkedAt.getTime()
  return (
    <ul className="worklog-list">
      {worklogs.map((worklog) => (
        <WorklogRow key={worklog.id} slug={slug} summary={worklog} listStamp={listStamp} expanded={expanded.has(worklog.id)}
          onToggle={onToggle} onListChanged={onListChanged} />
      ))}
    </ul>
  )
}

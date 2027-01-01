import type { WorklogSummary } from '../model/worklog.ts'
import { WorklogRow } from './WorklogRow.tsx'
import './WorklogTab.css'

interface WorklogTabProps {
  slug: string
  worklogs: WorklogSummary[]
  expanded: ReadonlySet<number>
  onToggle: (worklogId: number) => void
}

/** The Worklog tab: the worklogs of the post, newest first, each opened in place. */
export function WorklogTab({ slug, worklogs, expanded, onToggle }: WorklogTabProps) {
  if (worklogs.length === 0) {
    return <p className="architecture-empty">아직 작업 기록이 없습니다.</p>
  }
  return (
    <ul className="worklog-list">
      {worklogs.map((worklog) => (
        <WorklogRow key={worklog.id} slug={slug} summary={worklog} expanded={expanded.has(worklog.id)} onToggle={onToggle} />
      ))}
    </ul>
  )
}

import { useState } from 'react'
import { WorklogStatus } from '../model/worklog.ts'
import type { WorklogReading } from '../model/useWorklog.ts'
import { WorklogAgents } from './WorklogAgents.tsx'
import { WorklogCompleteAction } from './WorklogCompleteAction.tsx'
import { WorklogCompletedBy } from './WorklogCompletedBy.tsx'
import { WorklogTimeline } from './WorklogTimeline.tsx'
import { WorklogTotals } from './WorklogTotals.tsx'

interface WorklogDetailProps {
  slug: string
  reading: WorklogReading
  onListChanged: () => void
}

/** The open part of a worklog: its totals, agents, timeline, and how it ends. A worklog with no entries yet shows no table or timeline. */
export function WorklogDetail({ slug, reading, onListChanged }: WorklogDetailProps) {
  const [notice, updateNotice] = useState<string | null>(null)
  const { worklog } = reading
  if (worklog === null) {
    return <p className="architecture-empty">{reading.failed ? '불러오지 못했습니다.' : '불러오는 중…'}</p>
  }
  const empty = worklog.entries.length === 0
  // A completion, or a refusal because it was completed elsewhere, changes the row's status too: the list is read again.
  const changed = (next: typeof worklog) => {
    reading.apply(next)
    onListChanged()
  }
  return (
    <div className="worklog-detail">
      {notice !== null && <p className="worklog-notice" role="status">{notice}</p>}
      <WorklogTotals worklog={worklog} />
      {!empty && <WorklogAgents agents={worklog.agents} />}
      {!empty && <WorklogTimeline slug={slug} entries={worklog.entries} />}
      {worklog.status === WorklogStatus.OPEN ? (
        <WorklogCompleteAction slug={slug} worklog={worklog} onChanged={changed} onNotice={updateNotice} />
      ) : (
        <WorklogCompletedBy worklog={worklog} />
      )}
    </div>
  )
}

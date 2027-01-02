import { useState } from 'react'
import { WorklogStatus, type Worklog } from '../model/worklog.ts'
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
  return (
    <div className="worklog-detail">
      {notice !== null && <p className="worklog-notice" role="status">{notice}</p>}
      <WorklogTotals worklog={worklog} />
      <WorklogEntries slug={slug} worklog={worklog} />
      <WorklogEnding slug={slug} worklog={worklog} reading={reading} onListChanged={onListChanged} onNotice={updateNotice} />
    </div>
  )
}

interface WorklogEntriesProps {
  slug: string
  worklog: Worklog
}

/** The agents and the timeline; a worklog with no entries yet shows neither. */
function WorklogEntries({ slug, worklog }: WorklogEntriesProps) {
  if (worklog.entries.length === 0) {
    return null
  }
  return (
    <>
      <WorklogAgents agents={worklog.agents} />
      <WorklogTimeline slug={slug} entries={worklog.entries} />
    </>
  )
}

interface WorklogEndingProps {
  slug: string
  worklog: Worklog
  reading: WorklogReading
  onListChanged: () => void
  onNotice: (notice: string | null) => void
}

/** How the worklog ends: the completion of an open one, or who completed it. */
function WorklogEnding({ slug, worklog, reading, onListChanged, onNotice }: WorklogEndingProps) {
  // A completion, or a refusal because it was completed elsewhere, changes the row's status too: the list is read again.
  const changed = (next: Worklog) => {
    reading.apply(next)
    onListChanged()
  }
  if (worklog.status === WorklogStatus.OPEN) {
    return <WorklogCompleteAction slug={slug} worklog={worklog} onChanged={changed} onNotice={onNotice} />
  }
  return <WorklogCompletedBy worklog={worklog} />
}

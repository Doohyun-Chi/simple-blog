import { IconPlayerPause, IconRobot, IconUser } from '@tabler/icons-react'
import { WORKLOG_STAGE_LABEL, WorklogEntryKind, type WorklogEntry } from '../model/worklog.ts'
import { clockOf } from '../model/worklogTime.ts'
import { actorNameOf, durationLabelOf, stallReasonLabelOf } from '../model/worklogView.ts'
import { WorklogRefs } from './WorklogRefs.tsx'
import './WorklogTimeline.css'

interface WorklogEntryItemProps {
  slug: string
  entry: WorklogEntry
}

/** The body of an entry: the work with its references, or the stall with its references shown inline. */
function WorklogEntryBody({ slug, entry }: WorklogEntryItemProps) {
  return (
    <div className="worklog-entry-body">
      {entry.kind === WorklogEntryKind.STALLED ? (
        <div className="worklog-stalled-line">
          <StallLine entry={entry} />
          <WorklogRefs slug={slug} refs={entry.refs} inline />
        </div>
      ) : (
        <>
          <WorkLine entry={entry} />
          <WorklogRefs slug={slug} refs={entry.refs} />
        </>
      )}
    </div>
  )
}

/** One interval of the timeline: start and end, the work or the stall with its references, then the time it took. */
export function WorklogEntryItem({ slug, entry }: WorklogEntryItemProps) {
  return (
    <li className={`worklog-entry worklog-entry-${entry.kind.toLowerCase()}`}>
      <div className="worklog-entry-time">{clockOf(entry.startedDate)}–{clockOf(entry.endedDate)}</div>
      <WorklogEntryBody slug={slug} entry={entry} />
      <span className="worklog-entry-duration">{durationLabelOf(entry)}</span>
    </li>
  )
}

interface LineProps {
  entry: WorklogEntry
}

/** The work of an entry: its stage, who did it, and what was done. */
function WorkLine({ entry }: LineProps) {
  const ActorIcon = entry.kind === WorklogEntryKind.AGENT ? IconRobot : IconUser
  return (
    <>
      <p className="worklog-entry-head">
        {entry.stage !== null && <span className="worklog-stage">{WORKLOG_STAGE_LABEL[entry.stage]}</span>}
        <span className="worklog-actor"><ActorIcon size="1em" aria-hidden="true" /> {actorNameOf(entry)}</span>
      </p>
      {entry.summary !== null && <p className="worklog-summary">{entry.summary}</p>}
    </>
  )
}

/** The time nobody worked: its reason, in the warning colour. Its time is shown once, at the end of the row. */
function StallLine({ entry }: LineProps) {
  return <p className="worklog-stalled"><IconPlayerPause size="1em" aria-hidden="true" /> {stallReasonLabelOf(entry)}</p>
}

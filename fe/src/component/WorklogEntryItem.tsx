import { IconPlayerPause, IconRobot, IconUser } from '@tabler/icons-react'
import { WORKLOG_STAGE_LABEL, WorklogEntryKind, type WorklogEntry } from '../model/worklog.ts'
import { durationTextOf } from '../model/worklogFormat.ts'
import { clockOf } from '../model/worklogTime.ts'
import { actorNameOf, durationLabelOf, stallReasonLabelOf } from '../model/worklogView.ts'
import { WorklogRefs } from './WorklogRefs.tsx'

interface WorklogEntryItemProps {
  slug: string
  entry: WorklogEntry
}

/** One interval of the timeline: its clock and time on the left; the work, or the stall, with its references. */
export function WorklogEntryItem({ slug, entry }: WorklogEntryItemProps) {
  return (
    <li className={`worklog-entry worklog-entry-${entry.kind.toLowerCase()}`}>
      <div className="worklog-entry-time">
        <span>{clockOf(entry.startedDate)}–{clockOf(entry.endedDate)}</span>
        <span className="worklog-entry-duration">{durationLabelOf(entry)}</span>
      </div>
      <div className="worklog-entry-body">
        {entry.kind === WorklogEntryKind.STALLED ? <StallLine entry={entry} /> : <WorkLine entry={entry} />}
        <WorklogRefs slug={slug} refs={entry.refs} />
      </div>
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

/** The time nobody worked: its reason, in the warning colour. */
function StallLine({ entry }: LineProps) {
  return (
    <p className="worklog-stalled">
      <IconPlayerPause size="1em" aria-hidden="true" /> {stallReasonLabelOf(entry)} {durationTextOf(entry.durationSeconds)}
    </p>
  )
}

import { WorklogStatus, type Worklog } from '../model/worklog.ts'
import { useNow } from '../model/useNow.ts'
import { durationTextOf } from '../model/worklogFormat.ts'
import { stallPartTextOf, stallPartsOf, todayKstOf } from '../model/worklogTime.ts'
import { lastRecordedTextOf } from '../model/worklogView.ts'

/** How often the day of an open worklog's last record is counted again, in milliseconds. */
const NOW_EVERY_MS = 60000

interface WorklogTotalsProps {
  worklog: Worklog
}

/** The totals of a completed worklog, with its stalled time by reason. An open one shows only when it last recorded. */
export function WorklogTotals({ worklog }: WorklogTotalsProps) {
  const now = useNow(NOW_EVERY_MS)
  if (worklog.status === WorklogStatus.OPEN) {
    return <p className="worklog-last">{lastRecordedTextOf(worklog.entries, todayKstOf(new Date(now)))}</p>
  }
  return (
    <section className="worklog-section">
      <CompletedTotals worklog={worklog} />
    </section>
  )
}

/** The three totals of a completed worklog, and the stalled time split by its reasons. */
function CompletedTotals({ worklog }: WorklogTotalsProps) {
  const parts = stallPartsOf(worklog)
  return (
    <dl className="worklog-totals">
      <div className="worklog-total">
        <dt>전체</dt>
        <dd>{durationTextOf(worklog.totals.totalSeconds)}</dd>
      </div>
      <div className="worklog-total">
        <dt>일한 시간</dt>
        <dd>{durationTextOf(worklog.totals.workedSeconds)}</dd>
      </div>
      <div className="worklog-total">
        <dt>멈춘 시간</dt>
        <dd>{durationTextOf(worklog.totals.stalledSeconds)}</dd>
        {parts.length > 0 && <dd className="worklog-stall-parts">{parts.map(stallPartTextOf).join(' · ')}</dd>}
      </div>
    </dl>
  )
}

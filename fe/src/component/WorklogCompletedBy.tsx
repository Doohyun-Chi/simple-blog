import { IconTerminal2 } from '@tabler/icons-react'
import { DecisionChannel } from '../model/Decision.ts'
import type { Worklog } from '../model/worklog.ts'
import { dateTimeTextOf } from '../model/worklogTime.ts'

interface WorklogCompletedByProps {
  worklog: Worklog
}

/** Who completed the worklog and when; a completion in the Claude console is marked as such. */
export function WorklogCompletedBy({ worklog }: WorklogCompletedByProps) {
  const when = worklog.completedDate === null ? '' : ` · ${dateTimeTextOf(worklog.completedDate)}`
  return (
    <p className="worklog-completed-by">
      {worklog.completedChannel === DecisionChannel.CONSOLE && (
        <span className="worklog-console"><IconTerminal2 size="1em" aria-hidden="true" /> 콘솔 답변</span>
      )}
      완료 · {worklog.completedBy ?? '사용자'}{when}
    </p>
  )
}

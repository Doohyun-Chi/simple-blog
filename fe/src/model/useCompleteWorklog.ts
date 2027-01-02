import { useState } from 'react'
import { integrationActivityOf } from './decisionApi.ts'
import type { Worklog } from './worklog.ts'
import { completeWorklog, type WorklogWrite } from './worklogApi.ts'
import { todayKstOf } from './worklogTime.ts'
import { completionQuestionOf } from './worklogView.ts'

/** The decisions of the post that wait for approval; none when the count cannot be read, so the question still asks. */
async function pendingDecisionsOf(slug: string): Promise<number> {
  try {
    return (await integrationActivityOf(slug)).pendingDecisions
  } catch {
    return 0
  }
}

interface CompleteOptions {
  slug: string
  worklog: Worklog
  /** Takes the worklog as the server answered it: completed, or as it is after a completion made elsewhere first. */
  onChanged: (worklog: Worklog) => void
  /** Takes the answer of the completion, before `onChanged`, so the reader can be told what happened. */
  onResult: (result: WorklogWrite) => void
  /** Asks the reader to confirm with this question; resolves true for yes. */
  confirm: (question: string) => Promise<boolean>
}

/** The completion of an open worklog, after the reader confirmed it; `busy` while the question is asked and the completion is sent. */
export function useCompleteWorklog({ slug, worklog, onChanged, onResult, confirm }: CompleteOptions) {
  const [busy, updateBusy] = useState(false)

  const complete = async () => {
    updateBusy(true)
    const question = completionQuestionOf(worklog, await pendingDecisionsOf(slug), todayKstOf(new Date()))
    if (!(await confirm(question))) {
      updateBusy(false)
      return
    }
    const result = await completeWorklog(slug, worklog.id)
    onResult(result)
    if (result.state === 'completed' || result.state === 'conflict') {
      onChanged(result.worklog)
    }
    updateBusy(false)
  }

  return { busy, complete }
}

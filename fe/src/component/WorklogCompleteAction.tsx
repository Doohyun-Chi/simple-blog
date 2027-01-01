import { useState } from 'react'
import { Button, confirm } from 'design-system'
import { IconCheck } from '@tabler/icons-react'
import { integrationActivityOf } from '../model/decisionApi.ts'
import type { Worklog } from '../model/worklog.ts'
import { completeWorklog, type WorklogWrite } from '../model/worklogApi.ts'
import { todayKstOf } from '../model/worklogTime.ts'
import { completionQuestionOf } from '../model/worklogView.ts'

/** What the reader is told after a completion; null when nothing needs saying. */
const NOTICE_OF: { readonly [state in WorklogWrite['state']]: string | null } = {
  completed: null,
  conflict: '다른 곳에서 먼저 완료되었습니다.',
  signedOut: '로그인이 만료되었습니다. 다시 로그인한 뒤 완료해 주세요.',
  failed: '완료하지 못했습니다. 다시 시도해 주세요.',
}

interface WorklogCompleteActionProps {
  slug: string
  worklog: Worklog
  /** Takes the worklog as the server answered it: completed, or as it is after a completion made elsewhere first. */
  onChanged: (worklog: Worklog) => void
  onNotice: (notice: string | null) => void
}

/** The completion of an open worklog. The question counts the decisions that wait, so the reader sees them before completing. */
export function WorklogCompleteAction({ slug, worklog, onChanged, onNotice }: WorklogCompleteActionProps) {
  const [busy, updateBusy] = useState(false)

  async function completeAfterConfirm() {
    updateBusy(true)
    const question = completionQuestionOf(worklog, await pendingDecisionsOf(slug), todayKstOf(new Date()))
    if (!(await confirm(question, { okLabel: '작업 완료', cancelLabel: '취소', danger: true }))) {
      updateBusy(false)
      return
    }
    const result = await completeWorklog(slug, worklog.id)
    onNotice(NOTICE_OF[result.state])
    if (result.state === 'completed' || result.state === 'conflict') {
      onChanged(result.worklog)
    }
    updateBusy(false)
  }

  return (
    <div className="worklog-complete">
      <Button variant="primary" size="sm" icon={IconCheck} disabled={busy} onClick={() => void completeAfterConfirm()}>
        작업 완료
      </Button>
    </div>
  )
}

/** The decisions of the post that wait for approval; none when the count cannot be read, so the question still asks. */
async function pendingDecisionsOf(slug: string): Promise<number> {
  try {
    return (await integrationActivityOf(slug)).pendingDecisions
  } catch {
    return 0
  }
}

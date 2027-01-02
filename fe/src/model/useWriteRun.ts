import { useCallback, useState } from 'react'
import type { DecisionIssue } from './Decision.ts'
import type { DecisionWrite } from './decisionApi.ts'
import type { HandoffMark } from './useAnswerHandoff.ts'

/** What a write is handed to once it has an answer: the board takes the issue, the handoff takes the mark, the session may be gone. */
export interface WriteHandlers {
  merge: (issue: DecisionIssue) => void
  expire: () => void
  /**
   * Called with the issue a write was made on, as it was before the write, when this reader saved a change to it (`saved`) or had
   * an approval refused (`refused`): the issue then moves out of the answers, and a saved one is announced.
   */
  handled: (issue: DecisionIssue, mark: HandoffMark) => void
}

/** How a write of this reader handled its issue, or null when it did not change the answers. */
function handoffOf(write: DecisionWrite, key: string, issue: DecisionIssue | null): HandoffMark | null {
  if (issue === null) {
    return null
  }
  if (write.state === 'saved' && key !== `opinion:${issue.id}`) {
    return 'saved'
  }
  return write.state === 'conflict' && key.startsWith('approve:') ? 'refused' : null
}

/** Hands a write's answer to the board, the handoff and the session. */
function settle(write: DecisionWrite, key: string, issue: DecisionIssue | null, handlers: WriteHandlers): void {
  if (write.state === 'saved' || write.state === 'conflict') {
    handlers.merge(write.issue)
  }
  const mark = handoffOf(write, key, issue)
  if (issue !== null && mark !== null) {
    handlers.handled(issue, mark)
  }
  if (write.state === 'signedOut') {
    handlers.expire()
  }
}

/** Sends one write and hands its answer on, and keeps the keys of the writes on the way busy. */
export function useWriteRun({ merge, expire, handled }: WriteHandlers) {
  const [busyKeys, updateBusy] = useState<readonly string[]>([])

  const run = useCallback(async (key: string, issue: DecisionIssue | null, request: () => Promise<DecisionWrite>): Promise<DecisionWrite> => {
    updateBusy((keys) => [...keys, key])
    const write = await request()
    updateBusy((keys) => keys.filter((other) => other !== key))
    settle(write, key, issue, { merge, expire, handled })
    return write
  }, [merge, expire, handled])

  return { run, busy: (key: string) => busyKeys.includes(key) }
}

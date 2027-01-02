import { useCallback } from 'react'
import type { DecisionIssue, DecisionRecord } from './Decision.ts'
import type { DecisionWrites } from './useDecisionWrites.ts'

/**
 * Approves one pending decision of an issue. A refusal is handed to `onRefused` with the issue as it is now, so the screen can say
 * what the other channel did; the alert itself is shown by the component.
 */
export function useApproveAction(writes: DecisionWrites, issue: DecisionIssue, onRefused: (issue: DecisionIssue) => void) {
  return useCallback(async (decision: DecisionRecord) => {
    const write = await writes.approve(issue, decision)
    if (write.state === 'conflict') {
      onRefused(write.issue)
    }
  }, [writes, issue, onRefused])
}

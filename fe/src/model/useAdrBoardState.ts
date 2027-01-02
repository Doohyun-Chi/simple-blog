import { useCallback, useRef } from 'react'
import type { DecisionIssue } from './Decision.ts'
import { answerKindOf } from './decisionRules.ts'
import { useDecisionDrafts } from './useDecisionDrafts.ts'
import { useDecisionIssues } from './useDecisionIssues.ts'
import { useDecisionWrites } from './useDecisionWrites.ts'
import { useExpandedIssues } from './useExpandedIssues.ts'
import { useFocusedIssue } from './useFocusedIssue.ts'
import { useHandoffAnnouncement } from './useHandoffAnnouncement.ts'
import type { HandoffMark } from './useAnswerHandoff.ts'
import { useNow } from './useNow.ts'

/** How often the waiting times are counted again, in milliseconds. */
const NOW_EVERY_MS = 30000

/** The issues of the ADR screen with everything that changes them: the drafts, the writes, the open cards and the handoff marks. */
export function useAdrBoardState(slug: string, intervalMs: number, showHandoff: () => Promise<void>) {
  const handled = useRef(new Map<number, HandoffMark>())
  // A write marks its issue only when the issue was in the answer section before the write.
  const markHandled = useCallback((issue: DecisionIssue, mark: HandoffMark) => {
    if (answerKindOf(issue) !== null) {
      handled.current.set(issue.id, mark)
    }
  }, [])
  const board = useDecisionIssues(slug, intervalMs)
  const drafts = useDecisionDrafts()
  const writes = useDecisionWrites({ slug, merge: board.merge, expire: board.expire, handled: markHandled })
  const now = useNow(NOW_EVERY_MS)
  const expanded = useExpandedIssues(useFocusedIssue(board.checkedAt))
  const announceHandoff = useHandoffAnnouncement(showHandoff)
  return { board, drafts, writes, now, expanded, handled, announceHandoff }
}

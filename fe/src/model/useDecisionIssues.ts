import { type Dispatch, type SetStateAction, useCallback, useRef, useState } from 'react'
import type { DecisionIssue, DecisionIssueList } from './Decision.ts'
import { listOfDecisionIssues } from './decisionApi.ts'
import { mergedIssuesOf } from './decisionRules.ts'
import { type BoardFields, BoardStatus, failedStateOf, isEnded } from './boardStatus.ts'
import { useBoardRefresh } from './useBoardRefresh.ts'

/** The issues of a post as the screen holds them, and what keeps them current. */
export interface DecisionBoard extends BoardFields {
  issues: DecisionIssue[]
  refresh: () => void
  /** Puts an issue that a write answered with into the board. */
  merge: (issue: DecisionIssue) => void
  /** Ends the board after the session expired: it stops refreshing. */
  expire: () => void
}

interface BoardState extends BoardFields {
  issues: DecisionIssue[]
}

const INITIAL: BoardState = { status: BoardStatus.LOADING, issues: [], checkedAt: null, failed: false }

/**
 * The reads of the board: each one asks for the issues after the last event it saw, and the answer is merged into the board. The
 * cursor is kept here, so it survives the renders of the board.
 */
function useIssueReads(slug: string, updateState: Dispatch<SetStateAction<BoardState>>) {
  const cursor = useRef<number | null>(null)
  const read = useCallback(async () => {
    const list = await listOfDecisionIssues(slug, cursor.current ?? undefined)
    cursor.current = list.lastEventId
    return list
  }, [slug])
  const apply = useCallback((list: DecisionIssueList) => {
    updateState((prev) => ({
      ...prev,
      status: BoardStatus.READY,
      issues: mergedIssuesOf(prev.issues, list.issues),
      checkedAt: new Date(),
      failed: false,
    }))
  }, [updateState])
  const fail = useCallback((error: unknown) => updateState((prev) => failedStateOf(prev, error)), [updateState])
  return { read, apply, fail }
}

/**
 * The issues of a post, kept current. The first load takes them all; each later refresh asks only for what changed since the last
 * event it saw, so it is cheap. One refresh runs at a time, and an interval of 0 turns the timer off.
 */
export function useDecisionIssues(slug: string, intervalMs: number): DecisionBoard {
  const [state, updateState] = useState<BoardState>(INITIAL)
  const { read, apply, fail } = useIssueReads(slug, updateState)
  // A manual refresh tries again even after the session expired.
  const refresh = useBoardRefresh({ read, apply, fail, ended: isEnded(state.status), intervalMs, active: true, afterTick: false })

  // A saved write shows the session works again, so the board leaves the signed-out state.
  const merge = useCallback((issue: DecisionIssue) => {
    updateState((prev) => ({
      ...prev,
      status: prev.status === BoardStatus.SIGNED_OUT ? BoardStatus.READY : prev.status,
      issues: mergedIssuesOf(prev.issues, [issue]),
    }))
  }, [])
  const expire = useCallback(() => updateState((prev) => ({ ...prev, status: BoardStatus.SIGNED_OUT })), [])

  return { ...state, refresh, merge, expire }
}

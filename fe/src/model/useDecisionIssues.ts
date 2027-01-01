import { useCallback, useEffect, useRef, useState } from 'react'
import { ApiError } from './apiClient.ts'
import type { DecisionIssue } from './Decision.ts'
import { listOfDecisionIssues } from './decisionApi.ts'
import { mergedIssuesOf } from './decisionRules.ts'

/** Where the board stands: loading, showing the issues, not found (no post, no integration, or no right), or signed out. */
export const BoardStatus = { LOADING: 'loading', READY: 'ready', NOT_FOUND: 'notFound', SIGNED_OUT: 'signedOut' } as const
export type BoardStatus = (typeof BoardStatus)[keyof typeof BoardStatus]

/** The issues of a post as the screen holds them, and what keeps them current. */
export interface DecisionBoard {
  status: BoardStatus
  issues: DecisionIssue[]
  /** When the board was last checked with the server; null before the first answer. */
  checkedAt: Date | null
  /** Whether the last refresh failed. The issues stay as they were. */
  failed: boolean
  refresh: () => void
  /** Puts an issue that a write answered with into the board. */
  merge: (issue: DecisionIssue) => void
  /** Ends the board after the session expired: it stops refreshing. */
  expire: () => void
}

interface BoardState {
  status: BoardStatus
  issues: DecisionIssue[]
  checkedAt: Date | null
  failed: boolean
}

const INITIAL: BoardState = { status: BoardStatus.LOADING, issues: [], checkedAt: null, failed: false }

/** The state after a refresh failed: a lost session or a missing post ends the board; any other failure keeps what it shows. */
function failedStateOf(state: BoardState, error: unknown): BoardState {
  if (error instanceof ApiError && error.status === 401) {
    return { ...state, status: BoardStatus.SIGNED_OUT }
  }
  if (error instanceof ApiError && error.status === 404) {
    return { ...state, status: BoardStatus.NOT_FOUND }
  }
  return { ...state, failed: true }
}

function isEnded(status: BoardStatus): boolean {
  return status === BoardStatus.SIGNED_OUT || status === BoardStatus.NOT_FOUND
}

/**
 * The issues of a post, kept current. The first load takes them all; each later refresh asks only for what changed since the last
 * event it saw, so it is cheap. One refresh runs at a time, and an interval of 0 turns the timer off.
 */
export function useDecisionIssues(slug: string, intervalMs: number): DecisionBoard {
  const [state, updateState] = useState<BoardState>(INITIAL)
  const cursor = useRef<number | null>(null)
  const inFlight = useRef(false)
  const stopped = useRef(false)
  const ended = isEnded(state.status)

  useEffect(() => {
    stopped.current = ended
  }, [ended])
  useEffect(() => () => {
    stopped.current = true
  }, [])

  const poll = useCallback(async (force: boolean) => {
    if (inFlight.current || (stopped.current && !force)) {
      return
    }
    inFlight.current = true
    try {
      const list = await listOfDecisionIssues(slug, cursor.current ?? undefined)
      cursor.current = list.lastEventId
      updateState((prev) => ({
        ...prev,
        status: BoardStatus.READY,
        issues: mergedIssuesOf(prev.issues, list.issues),
        checkedAt: new Date(),
        failed: false,
      }))
    } catch (error: unknown) {
      updateState((prev) => failedStateOf(prev, error))
    } finally {
      inFlight.current = false
    }
  }, [slug])

  useEffect(() => {
    void poll(false)
  }, [poll])

  useEffect(() => {
    if (intervalMs === 0) {
      return undefined
    }
    const timer = window.setInterval(() => void poll(false), intervalMs)
    return () => window.clearInterval(timer)
  }, [intervalMs, poll])

  // A manual refresh tries again even after the session expired; a saved write shows the session works again.
  const refresh = useCallback(() => void poll(true), [poll])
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

import { useCallback, useEffect, useRef, useState } from 'react'
import { ApiError } from './apiClient.ts'
import { listOfWorklogs } from './worklogApi.ts'
import type { WorklogSummary } from './worklog.ts'
import { BoardStatus } from './useDecisionIssues.ts'

/** The worklog list of a post as the screen holds it, and what keeps it current. */
export interface WorklogBoard {
  status: BoardStatus
  worklogs: WorklogSummary[]
  /** When the list was last read; null before the first answer. */
  checkedAt: Date | null
  /** Whether the last read failed. The list stays as it was. */
  failed: boolean
  refresh: () => void
}

interface ListState {
  status: BoardStatus
  worklogs: WorklogSummary[]
  checkedAt: Date | null
  failed: boolean
}

const INITIAL: ListState = { status: BoardStatus.LOADING, worklogs: [], checkedAt: null, failed: false }

/** The state after a read failed: a lost session or a missing post ends the list; any other failure keeps what it shows. */
function failedStateOf(state: ListState, error: unknown): ListState {
  if (error instanceof ApiError && error.status === 401) {
    return { ...state, status: BoardStatus.SIGNED_OUT }
  }
  if (error instanceof ApiError && error.status === 404) {
    return { ...state, status: BoardStatus.NOT_FOUND }
  }
  return { ...state, failed: true }
}

/**
 * The worklogs of a post, read again every `intervalMs` (0 turns it off) while `active`, the Worklog tab being shown. One read runs at
 * a time. The list is small, so each read takes all of it; the rows decide on their own whether to read their timeline again.
 */
export function useWorklogList(slug: string, intervalMs: number, active: boolean): WorklogBoard {
  const [state, updateState] = useState<ListState>(INITIAL)
  const inFlight = useRef(false)
  const stopped = useRef(false)
  const ended = state.status === BoardStatus.SIGNED_OUT || state.status === BoardStatus.NOT_FOUND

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
      const list = await listOfWorklogs(slug)
      updateState((prev) => ({ ...prev, status: BoardStatus.READY, worklogs: list.worklogs, checkedAt: new Date(), failed: false }))
    } catch (error: unknown) {
      updateState((prev) => failedStateOf(prev, error))
    } finally {
      inFlight.current = false
    }
  }, [slug])

  // The first read waits one tick, so the screen shows its loading state before the request is made.
  useEffect(() => {
    if (!active) {
      return undefined
    }
    const first = window.setTimeout(() => void poll(false), 0)
    return () => window.clearTimeout(first)
  }, [poll, active])

  useEffect(() => {
    if (!active || intervalMs === 0) {
      return undefined
    }
    const timer = window.setInterval(() => void poll(false), intervalMs)
    return () => window.clearInterval(timer)
  }, [intervalMs, poll, active])

  const refresh = useCallback(() => void poll(true), [poll])
  return { ...state, refresh }
}

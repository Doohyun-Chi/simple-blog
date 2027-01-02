import { useCallback, useState } from 'react'
import { type BoardFields, BoardStatus, failedStateOf, isEnded } from './boardStatus.ts'
import { useBoardRefresh } from './useBoardRefresh.ts'
import { listOfWorklogs } from './worklogApi.ts'
import type { WorklogList, WorklogSummary } from './worklog.ts'

/** The worklog list of a post as the screen holds it, and what keeps it current. */
export interface WorklogBoard extends BoardFields {
  worklogs: WorklogSummary[]
  refresh: () => void
}

interface ListState extends BoardFields {
  worklogs: WorklogSummary[]
}

const INITIAL: ListState = { status: BoardStatus.LOADING, worklogs: [], checkedAt: null, failed: false }

/**
 * The worklogs of a post, read again every `intervalMs` (0 turns it off) while `active`, the Worklog tab being shown. One read runs at
 * a time. The list is small, so each read takes all of it; the rows decide on their own whether to read their timeline again.
 */
export function useWorklogList(slug: string, intervalMs: number, active: boolean): WorklogBoard {
  const [state, updateState] = useState<ListState>(INITIAL)

  const read = useCallback(() => listOfWorklogs(slug), [slug])
  const apply = useCallback((list: WorklogList) => {
    updateState((prev) => ({ ...prev, status: BoardStatus.READY, worklogs: list.worklogs, checkedAt: new Date(), failed: false }))
  }, [])
  const fail = useCallback((error: unknown) => updateState((prev) => failedStateOf(prev, error)), [])
  const refresh = useBoardRefresh({ read, apply, fail, ended: isEnded(state.status), intervalMs, active, afterTick: true })

  return { ...state, refresh }
}

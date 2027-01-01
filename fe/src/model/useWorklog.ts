import { useCallback, useEffect, useRef, useState } from 'react'
import type { Worklog, WorklogSummary } from './worklog.ts'
import { worklogOf } from './worklogApi.ts'

/** The value a worklog's timeline is read for: it changes when an entry is added or the worklog is completed. */
export function revisionOf(worklog: Pick<WorklogSummary, 'entryCount' | 'status'>): string {
  return `${worklog.entryCount}:${worklog.status}`
}

/** A worklog read in full, and how it stands. `apply` takes a worklog that a completion answered with. */
export interface WorklogReading {
  worklog: Worklog | null
  failed: boolean
  apply: (worklog: Worklog) => void
}

interface Known {
  revision: string | null
  failed: boolean
}

interface View {
  worklog: Worklog | null
  failed: boolean
}

/**
 * A worklog's timeline while it is open on the screen. It is read when the row opens, or when its revision differs from the one
 * loaded. A failed read is tried again on the next list read; a read that failed is not shown as current.
 */
export function useWorklog(slug: string, summary: WorklogSummary, enabled: boolean, listStamp: number): WorklogReading {
  const revision = revisionOf(summary)
  const [view, updateView] = useState<View>({ worklog: null, failed: false })
  const known = useRef<Known>({ revision: null, failed: false })
  const inFlight = useRef<AbortController | null>(null)
  // Only a failed read ties the retry to the list reads; otherwise a list read must not abort a read that is running.
  const retryStamp = view.failed ? listStamp : 0

  const settle = useCallback((worklog: Worklog) => {
    known.current = { revision: revisionOf(worklog), failed: false }
    updateView({ worklog, failed: false })
  }, [])

  useEffect(() => {
    const current = known.current
    if (!enabled || (current.revision === revision && !current.failed)) {
      return undefined
    }
    const request = new AbortController()
    inFlight.current = request
    worklogOf(slug, summary.id, request.signal)
      .then((worklog) => {
        if (!request.signal.aborted) {
          settle(worklog)
        }
      })
      .catch(() => {
        if (!request.signal.aborted) {
          known.current = { revision: known.current.revision, failed: true }
          updateView((prev) => ({ ...prev, failed: true }))
        }
      })
    return () => request.abort()
  }, [slug, summary.id, revision, enabled, retryStamp, settle])

  // A completion answered with the worklog: a read still running is older than that answer, so it is dropped.
  const apply = useCallback((worklog: Worklog) => {
    inFlight.current?.abort()
    settle(worklog)
  }, [settle])
  return { worklog: view.worklog, failed: view.failed, apply }
}

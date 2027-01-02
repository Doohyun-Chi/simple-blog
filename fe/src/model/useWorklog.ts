import { useCallback, useState } from 'react'
import { revisionOf, type Worklog, type WorklogSummary } from './worklog.ts'
import { useTimelineRead } from './useTimelineRead.ts'

/** A worklog read in full, and how it stands. `apply` takes a worklog that a completion answered with. */
export interface WorklogReading {
  worklog: Worklog | null
  failed: boolean
  apply: (worklog: Worklog) => void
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
  const [view, updateView] = useState<View>({ worklog: null, failed: false })
  // Only a failed read ties the retry to the list reads; otherwise a list read must not abort a read that is running.
  const retryStamp = view.failed ? listStamp : 0
  const onLoaded = useCallback((worklog: Worklog) => updateView({ worklog, failed: false }), [])
  const onFailed = useCallback(() => updateView((prev) => ({ ...prev, failed: true })), [])
  const { apply } = useTimelineRead({
    slug,
    id: summary.id,
    revision: revisionOf(summary),
    enabled,
    retryStamp,
  }, { onLoaded, onFailed })
  return { worklog: view.worklog, failed: view.failed, apply }
}

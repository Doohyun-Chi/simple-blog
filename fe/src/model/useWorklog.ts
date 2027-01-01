import { useEffect, useState } from 'react'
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

interface Loaded {
  revision: string
  worklog: Worklog
}

/**
 * A worklog's timeline, read while it is open on the screen. It is read again only when its revision changes, so an open worklog whose
 * entries did not grow is not read again; a completed one is read once.
 */
export function useWorklog(slug: string, summary: WorklogSummary, enabled: boolean): WorklogReading {
  const revision = revisionOf(summary)
  const [loaded, updateLoaded] = useState<Loaded | null>(null)
  const [failed, updateFailed] = useState(false)

  useEffect(() => {
    if (!enabled) {
      return undefined
    }
    const controller = new AbortController()
    worklogOf(slug, summary.id, controller.signal)
      .then((worklog) => {
        updateLoaded({ revision: revisionOf(worklog), worklog })
        updateFailed(false)
      })
      .catch(() => {
        if (!controller.signal.aborted) {
          updateFailed(true)
        }
      })
    return () => controller.abort()
  }, [slug, summary.id, revision, enabled])

  const apply = (worklog: Worklog) => {
    updateLoaded({ revision: revisionOf(worklog), worklog })
    updateFailed(false)
  }
  return { worklog: loaded?.worklog ?? null, failed, apply }
}

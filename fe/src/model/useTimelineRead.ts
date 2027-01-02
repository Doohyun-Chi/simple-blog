import { useCallback, useEffect, useRef } from 'react'
import { revisionOf, type Worklog } from './worklog.ts'
import { worklogOf } from './worklogApi.ts'

/** Which worklog's timeline is wanted, at which revision, and whether it is wanted now. */
export interface TimelineRequest {
  slug: string
  id: number
  revision: string
  enabled: boolean
  /** Changes on a list read while the last read failed, so that the failed read is tried again then. */
  retryStamp: number
}

export interface TimelineHandlers {
  onLoaded: (worklog: Worklog) => void
  onFailed: () => void
}

interface Known {
  revision: string | null
  failed: boolean
}

/** Sends the timeline read and hands its answer to `accept`, or its failure to `fail`; an aborted read answers nothing. */
function sendTimelineRead(
  request: Pick<TimelineRequest, 'slug' | 'id'>,
  settle: { accept: (worklog: Worklog) => void, fail: () => void },
): () => void {
  const read = new AbortController()
  worklogOf(request.slug, request.id, read.signal)
    .then((worklog) => {
      if (!read.signal.aborted) {
        settle.accept(worklog)
      }
    })
    .catch(() => {
      if (!read.signal.aborted) {
        settle.fail()
      }
    })
  return () => read.abort()
}

/** The revision last loaded, and whether the last read failed; `accept` and `fail` record the read and tell the board. */
function useKnownRevision(handlers: TimelineHandlers) {
  const { onLoaded, onFailed } = handlers
  const known = useRef<Known>({ revision: null, failed: false })

  const accept = useCallback((worklog: Worklog) => {
    known.current = { revision: revisionOf(worklog), failed: false }
    onLoaded(worklog)
  }, [onLoaded])

  const fail = useCallback(() => {
    known.current = { revision: known.current.revision, failed: true }
    onFailed()
  }, [onFailed])

  return { known, accept, fail }
}

/**
 * Reads a worklog's timeline when it is wanted and its revision differs from the one loaded, or when the last read failed and the
 * list was read again. `apply` takes a worklog that a completion answered with; a read still running is older, so it is dropped.
 */
export function useTimelineRead(request: TimelineRequest, handlers: TimelineHandlers): { apply: (worklog: Worklog) => void } {
  const { slug, id, revision, enabled, retryStamp } = request
  const { known, accept, fail } = useKnownRevision(handlers)
  const inFlight = useRef<(() => void) | null>(null)

  useEffect(() => {
    if (!enabled || (known.current.revision === revision && !known.current.failed)) {
      return undefined
    }
    const abort = sendTimelineRead({ slug, id }, { accept, fail })
    inFlight.current = abort
    return abort
  }, [slug, id, revision, enabled, retryStamp, accept, fail])

  const apply = useCallback((worklog: Worklog) => {
    inFlight.current?.()
    accept(worklog)
  }, [accept])
  return { apply }
}

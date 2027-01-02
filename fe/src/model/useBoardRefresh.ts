import { useCallback, useEffect, useRef } from 'react'

/** What a board takes from its screen: the read, what an answer and a failure do, and when it reads. */
export interface RefreshOptions<T> {
  /** Asks the server. Its identity must change only when the post changes, or the reads start again. */
  read: () => Promise<T>
  apply: (answer: T) => void
  fail: (error: unknown) => void
  /** Whether the board has ended (a lost session or a missing post): it stops reading, but a refresh still asks. */
  ended: boolean
  /** The interval in milliseconds; 0 turns the timer off. */
  intervalMs: number
  /** Whether the board is shown; a board that is not shown reads nothing. */
  active: boolean
  /** Whether the first read waits one tick, so the screen shows its loading state before the request is made. */
  afterTick: boolean
}

/** Whether the board has stopped: it follows `ended`, and is set for good when the board unmounts. */
function useStoppedFlag(ended: boolean) {
  const stopped = useRef(false)
  useEffect(() => {
    stopped.current = ended
  }, [ended])
  useEffect(() => () => {
    stopped.current = true
  }, [])
  return stopped
}

/** The guarded read: one at a time, and none after the board ended unless it is forced by a manual refresh. */
function useGuardedRead<T>({ read, apply, fail, ended }: Pick<RefreshOptions<T>, 'read' | 'apply' | 'fail' | 'ended'>) {
  const inFlight = useRef(false)
  const stopped = useStoppedFlag(ended)
  return useCallback(async (force: boolean) => {
    if (inFlight.current || (stopped.current && !force)) {
      return
    }
    inFlight.current = true
    try {
      apply(await read())
    } catch (error: unknown) {
      fail(error)
    } finally {
      inFlight.current = false
    }
  }, [read, apply, fail])
}

/** The first read of a shown board: at once, or after one tick so that the loading state shows first. */
function useFirstRead(poll: (force: boolean) => Promise<void>, active: boolean, afterTick: boolean): void {
  useEffect(() => {
    if (!active) {
      return undefined
    }
    if (afterTick) {
      const first = window.setTimeout(() => void poll(false), 0)
      return () => window.clearTimeout(first)
    }
    void poll(false)
    return undefined
  }, [poll, active, afterTick])
}

/** The timer that reads again at the interval while the board is shown; an interval of 0 has no timer. */
function useReadTimer(poll: (force: boolean) => Promise<void>, active: boolean, intervalMs: number): void {
  useEffect(() => {
    if (!active || intervalMs === 0) {
      return undefined
    }
    const timer = window.setInterval(() => void poll(false), intervalMs)
    return () => window.clearInterval(timer)
  }, [intervalMs, poll, active])
}

/**
 * Reads a board at once, or after one tick, and then again at its interval. One read runs at a time. Returns the manual refresh,
 * which asks even when the board has ended.
 */
export function useBoardRefresh<T>({ read, apply, fail, ended, intervalMs, active, afterTick }: RefreshOptions<T>): () => void {
  const poll = useGuardedRead({ read, apply, fail, ended })
  useFirstRead(poll, active, afterTick)
  useReadTimer(poll, active, intervalMs)
  return useCallback(() => void poll(true), [poll])
}

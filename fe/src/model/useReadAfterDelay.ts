import { type RefObject, useEffect, useRef } from 'react'
import type { Notification } from './Notification.ts'

/** How long an unread message must stay on the screen before it counts as read (fe/DESIGN.md, 메시지 열기). */
const READ_AFTER_MS = 10_000

/** A clock of one message: `start` runs it again from the beginning, `stop` cancels it. */
export interface ReadClock {
  start: () => void
  stop: () => void
}

/** A clock that calls `onFire` once it has run for ten seconds since its last start. */
export function clockFor(onFire: () => void): ReadClock {
  let timer: number | undefined
  return {
    start: () => {
      window.clearTimeout(timer)
      timer = window.setTimeout(onFire, READ_AFTER_MS)
    },
    stop: () => window.clearTimeout(timer),
  }
}

/** The clock runs only while the tab is visible: shown again starts it, hidden stops it. */
export function onVisibilityChanged(clock: ReadClock): void {
  if (document.visibilityState === 'visible') {
    clock.start()
  } else {
    clock.stop()
  }
}

/** Starts the clock of one unread message and follows the tab; the returned function stops both. */
function startReadClock(unreadId: number, latestOnRead: RefObject<(id: number) => void>): () => void {
  const clock = clockFor(() => latestOnRead.current(unreadId))
  const onChange = () => onVisibilityChanged(clock)
  onChange()
  document.addEventListener('visibilitychange', onChange)
  return () => {
    document.removeEventListener('visibilitychange', onChange)
    clock.stop()
  }
}

/**
 * Calls `onRead` once an unread message has been shown for ten seconds. The time runs only while the tab is visible and starts again
 * when it is shown again. Closing the message, opening another or leaving the page cancels it, so nothing is marked read then.
 */
export function useReadAfterDelay(shown: Notification | null, onRead: (id: number) => void): void {
  const latestOnRead = useRef(onRead)
  useEffect(() => {
    latestOnRead.current = onRead
  })
  const unreadId = shown !== null && shown.readDate === null ? shown.id : null

  useEffect(() => {
    if (unreadId === null) {
      return undefined
    }
    return startReadClock(unreadId, latestOnRead)
  }, [unreadId])
}

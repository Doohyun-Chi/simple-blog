import { useEffect, useRef } from 'react'
import type { Notification } from './Notification.ts'

/** How long an unread message must stay on the screen before it counts as read (fe/DESIGN.md, 메시지 열기). */
const READ_AFTER_MS = 10_000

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
    const clock = { timer: undefined as number | undefined }
    const stop = () => {
      window.clearTimeout(clock.timer)
    }
    const start = () => {
      stop()
      clock.timer = window.setTimeout(() => latestOnRead.current(unreadId), READ_AFTER_MS)
    }
    const onVisibilityChange = () => {
      if (document.visibilityState === 'visible') {
        start()
      }
      else {
        stop()
      }
    }

    if (document.visibilityState === 'visible') {
      start()
    }
    document.addEventListener('visibilitychange', onVisibilityChange)
    return () => {
      document.removeEventListener('visibilitychange', onVisibilityChange)
      stop()
    }
  }, [unreadId])
}

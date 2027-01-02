import { useEffect } from 'react'
import { ApiError } from './apiClient.ts'
import { unreadNotificationCountOf } from './notificationApi.ts'
import { applyUnreadCount, changeMarker, markSignedOut, unreadSnapshot } from './unreadCountStore.ts'

/**
 * Asks for the unread count at the interval the server gives (fe/DESIGN.md, 알림 아이콘). It stops while the tab is hidden and asks at once
 * when the tab is shown again, and stops for good after a 401. A failed ask keeps the last count and asks again at the same interval.
 */
export function useUnreadCountPolling(signedIn: boolean): void {
  useEffect(() => {
    if (!signedIn) {
      return undefined
    }
    const poll = { timer: undefined as number | undefined, inFlight: undefined as AbortController | undefined }

    const stop = () => {
      window.clearTimeout(poll.timer)
      poll.inFlight?.abort()
    }
    const schedule = (seconds: number) => {
      window.clearTimeout(poll.timer)
      poll.timer = window.setTimeout(() => void ask(), seconds * 1000)
    }
    const ask = async () => {
      if (document.visibilityState !== 'visible') {
        return
      }
      const controller = new AbortController()
      poll.inFlight = controller
      const askedAt = changeMarker()
      try {
        const answer = await unreadNotificationCountOf(controller.signal)
        applyUnreadCount(answer, askedAt)
        schedule(answer.nextPollSeconds)
      } catch (error) {
        if (controller.signal.aborted) {
          return
        }
        if (error instanceof ApiError && error.status === 401) {
          markSignedOut()
          return
        }
        schedule(unreadSnapshot().pollSeconds)
      }
    }
    const onVisibilityChange = () => {
      if (document.visibilityState === 'visible') {
        window.clearTimeout(poll.timer)
        void ask()
      }
      else {
        stop()
      }
    }

    document.addEventListener('visibilitychange', onVisibilityChange)
    void ask()
    return () => {
      document.removeEventListener('visibilitychange', onVisibilityChange)
      stop()
    }
  }, [signedIn])
}

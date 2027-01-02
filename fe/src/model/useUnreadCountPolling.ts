import { useEffect } from 'react'
import { createUnreadPoller } from './unreadPoller.ts'

/**
 * Asks for the unread count at the interval the server gives (fe/DESIGN.md, 알림 아이콘). It stops while the tab is hidden and asks at once
 * when the tab is shown again, and stops for good after a 401. A failed ask keeps the last count and asks again at the same interval.
 */
export function useUnreadCountPolling(signedIn: boolean): void {
  useEffect(() => {
    if (!signedIn) {
      return undefined
    }
    const poller = createUnreadPoller()
    document.addEventListener('visibilitychange', poller.onVisibilityChange)
    poller.start()
    return () => {
      document.removeEventListener('visibilitychange', poller.onVisibilityChange)
      poller.stop()
    }
  }, [signedIn])
}

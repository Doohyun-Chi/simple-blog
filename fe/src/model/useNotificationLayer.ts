import { useEffect, useState } from 'react'
import { LAYER_SIZE, type Notification } from './Notification.ts'
import { listOfNotifications, unreadNotificationCountOf } from './notificationApi.ts'
import { applyUnreadCount, changeMarker } from './unreadCountStore.ts'

/** What the layer shows: the unread notifications, or that they are loading or could not be loaded. */
export type LayerState = { phase: 'loading' } | { phase: 'failed' } | { phase: 'loaded'; items: Notification[] }

/**
 * The unread notifications the layer lists, loaded each time it opens. Opening does not mark anything read; the count is asked for
 * again at the same time.
 */
export function useNotificationLayer(): LayerState {
  const [state, setState] = useState<LayerState>({ phase: 'loading' })
  useEffect(() => {
    const controller = new AbortController()
    const askedAt = changeMarker()
    listOfNotifications({ unread: true, limit: LAYER_SIZE, offset: 0 }, controller.signal)
      .then((list) => {
        setState({ phase: 'loaded', items: list.notifications })
      })
      .catch(() => {
        if (!controller.signal.aborted) {
          setState({ phase: 'failed' })
        }
      })
    unreadNotificationCountOf(controller.signal)
      .then((answer) => {
        applyUnreadCount(answer, askedAt)
      })
      .catch(() => undefined)
    return () => controller.abort()
  }, [])
  return state
}

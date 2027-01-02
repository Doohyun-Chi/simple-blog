import { useEffect, useState } from 'react'
import { ApiError } from './apiClient.ts'
import { LAYER_SIZE, type Notification } from './Notification.ts'
import { listOfNotifications, unreadNotificationCountOf } from './notificationApi.ts'
import { applyUnreadCount, changeMarker, markSignedOut } from './unreadCountStore.ts'

/** What the layer shows: the unread notifications, or that they are loading or could not be loaded. */
export type LayerState = { phase: 'loading' } | { phase: 'failed' } | { phase: 'loaded'; items: Notification[] }

/** A request refused with 401: the login has expired, so the bell shows its signed-out look and the layer closes. */
function isExpired(error: unknown): boolean {
  return error instanceof ApiError && error.status === 401
}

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
      .catch((error: unknown) => {
        if (isExpired(error)) {
          markSignedOut()
        } else if (!controller.signal.aborted) {
          setState({ phase: 'failed' })
        }
      })
    unreadNotificationCountOf(controller.signal)
      .then((answer) => {
        applyUnreadCount(answer, askedAt)
      })
      .catch((error: unknown) => {
        if (isExpired(error)) {
          markSignedOut()
        }
      })
    return () => controller.abort()
  }, [])
  return state
}

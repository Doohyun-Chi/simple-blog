import { type Dispatch, useEffect, useState } from 'react'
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

/** The unread notifications for the layer; a failure shows the layer's failed state, unless the request was cancelled. */
function loadLayerList(signal: AbortSignal, setState: Dispatch<LayerState>): void {
  listOfNotifications({ unread: true, limit: LAYER_SIZE, offset: 0 }, signal)
    .then((list) => {
      setState({ phase: 'loaded', items: list.notifications })
    })
    .catch((error: unknown) => {
      if (isExpired(error)) {
        markSignedOut()
      } else if (!signal.aborted) {
        setState({ phase: 'failed' })
      }
    })
}

/** The unread count asked at the same time as the list; it counts only if no newer answer came meanwhile. */
function loadLayerCount(signal: AbortSignal, askedAt: number): void {
  unreadNotificationCountOf(signal)
    .then((answer) => {
      applyUnreadCount(answer, askedAt)
    })
    .catch((error: unknown) => {
      if (isExpired(error)) {
        markSignedOut()
      }
    })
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
    loadLayerList(controller.signal, setState)
    loadLayerCount(controller.signal, askedAt)
    return () => controller.abort()
  }, [])
  return state
}

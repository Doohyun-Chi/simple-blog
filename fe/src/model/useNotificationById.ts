import { useEffect, useState } from 'react'
import { ApiError } from './apiClient.ts'
import type { Notification } from './Notification.ts'
import { notificationOf } from './notificationApi.ts'

/** A message opened from its address: nothing when there is no id, else its state as it loads. */
export type ById =
  | { phase: 'idle' }
  | { phase: 'loading' }
  | { phase: 'loaded'; notification: Notification }
  | { phase: 'notFound' }
  | { phase: 'failed' }

interface Answer {
  forId: number
  state: ById
}

export interface NotificationById {
  state: ById
  /** Replaces the loaded message by its new state, such as after a read or an unread. */
  replace: (updated: Notification) => void
}

/** Loads one message by its id, for a message opened from its address. A message that is not there is not found (404). */
export function useNotificationById(id: number | null): NotificationById {
  const [answer, setAnswer] = useState<Answer | null>(null)
  useEffect(() => {
    if (id === null) {
      return undefined
    }
    const controller = new AbortController()
    notificationOf(id, controller.signal)
      .then((notification) => {
        setAnswer({ forId: id, state: { phase: 'loaded', notification } })
      })
      .catch((error: unknown) => {
        if (controller.signal.aborted) {
          return
        }
        const notFound = error instanceof ApiError && error.status === 404
        setAnswer({ forId: id, state: { phase: notFound ? 'notFound' : 'failed' } })
      })
    return () => controller.abort()
  }, [id])
  /** The answer counts only for the id it was asked for, so a new id shows loading until its answer comes. */
  const state: ById = id === null ? { phase: 'idle' } : answer?.forId === id ? answer.state : { phase: 'loading' }
  const replace = (updated: Notification) => {
    setAnswer((current) => (current !== null && current.state.phase === 'loaded' && current.state.notification.id === updated.id
      ? { forId: current.forId, state: { phase: 'loaded', notification: updated } }
      : current))
  }
  return { state, replace }
}

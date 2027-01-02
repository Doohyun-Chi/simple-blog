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

/** The answer for the id it was asked for. */
export interface Answer {
  forId: number
  state: ById
}

export interface NotificationById {
  state: ById
  /** Replaces the loaded message by its new state, such as after a read or an unread. */
  replace: (updated: Notification) => void
}

/** A failed load: not found when the server answers 404, else failed. */
function failedStateOf(error: unknown): ById {
  const notFound = error instanceof ApiError && error.status === 404
  return { phase: notFound ? 'notFound' : 'failed' }
}

/** Asks for one message; its answer goes to `setAnswer` unless the request was cancelled. */
function fetchById(id: number, signal: AbortSignal, setAnswer: (answer: Answer) => void): void {
  notificationOf(id, signal)
    .then((notification) => {
      setAnswer({ forId: id, state: { phase: 'loaded', notification } })
    })
    .catch((error: unknown) => {
      if (!signal.aborted) {
        setAnswer({ forId: id, state: failedStateOf(error) })
      }
    })
}

/** The answer with the updated message in its place; the answer stays as it is when another message or none is loaded. */
export function replacedIn(answer: Answer | null, updated: Notification): Answer | null {
  if (answer === null || answer.state.phase !== 'loaded' || answer.state.notification.id !== updated.id) {
    return answer
  }
  return { forId: answer.forId, state: { phase: 'loaded', notification: updated } }
}

/** Loads one message by its id, for a message opened from its address. A message that is not there is not found (404). */
export function useNotificationById(id: number | null): NotificationById {
  const [answer, setAnswer] = useState<Answer | null>(null)
  useEffect(() => {
    if (id === null) {
      return undefined
    }
    const controller = new AbortController()
    fetchById(id, controller.signal, setAnswer)
    return () => controller.abort()
  }, [id])
  /** The answer counts only for the id it was asked for, so a new id shows loading until its answer comes. */
  const state: ById = id === null ? { phase: 'idle' } : answer?.forId === id ? answer.state : { phase: 'loading' }
  return { state, replace: (updated) => setAnswer((current) => replacedIn(current, updated)) }
}

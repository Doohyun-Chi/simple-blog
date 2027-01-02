import type { NotificationUnreadCount } from './Notification.ts'

/**
 * The unread count the bell and the message list share. It has one owner, this store, so both show the same number (fe/DESIGN.md,
 * 알림 아이콘).
 */
export interface UnreadState {
  /** `signedOut` once a poll was refused with 401: the bell shows the signed-out look and stops asking. */
  status: 'unknown' | 'loaded' | 'signedOut'
  count: number
  /** The seconds to wait before the next poll: the server's answer, or the default until the first one. */
  pollSeconds: number
}

const DEFAULT_POLL_SECONDS = 60

let state: UnreadState = { status: 'unknown', count: 0, pollSeconds: DEFAULT_POLL_SECONDS }

/** Counts every change made on this page; an answer that was asked for before the latest change is stale and is not applied. */
let changes = 0

const listeners = new Set<() => void>()

function publish(next: UnreadState): void {
  state = next
  listeners.forEach((listener) => listener())
}

export function subscribeUnread(listener: () => void): () => void {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}

export function unreadSnapshot(): UnreadState {
  return state
}

/** The change count at the moment an answer is asked for; pass it back to applyUnreadCount. */
export function changeMarker(): number {
  return changes
}

/** Applies an answer of the count, unless a read or an unread was made since it was asked for. */
export function applyUnreadCount(answer: NotificationUnreadCount, askedAt: number): void {
  if (askedAt !== changes) {
    return
  }
  publish({ status: 'loaded', count: answer.count, pollSeconds: answer.nextPollSeconds })
}

/** A read (-1) or an unread (+1) made here: the count changes at once, and older answers are left out. */
export function adjustUnreadCount(delta: number): void {
  changes += 1
  publish({ ...state, count: Math.max(0, state.count + delta) })
}

/** A poll was refused with 401: the session has ended, so the count is no longer asked for. */
export function markSignedOut(): void {
  changes += 1
  publish({ ...state, status: 'signedOut' })
}

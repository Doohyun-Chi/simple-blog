import { useRef, useState } from 'react'
import { ApiError } from './apiClient.ts'
import type { Notification } from './Notification.ts'
import { updateNotificationRead } from './notificationApi.ts'
import { useReadAfterDelay } from './useReadAfterDelay.ts'
import { adjustUnreadCount } from './unreadCountStore.ts'

/** Why a read or unread change the visitor asked for did not happen. `none` when it did, or nothing was asked. */
export type ReadFailure = 'none' | 'failed' | 'signedOut'

export interface MessageRead {
  /** Reads the message if it is unread, and makes it unread if it is read; the visitor asked for it. */
  toggleRead: (item: Notification) => void
  /** Why the last change of this message the visitor asked for failed; `none` when it did not. */
  failureOf: (item: Notification) => ReadFailure
  /** Forgets the last failure and the message the visitor made unread: called when the place of the page changes. */
  reset: () => void
}

/** The failure of a change the visitor asked for: a refusal with 401 means the login expired. */
export function readFailureOf(error: unknown): ReadFailure {
  return error instanceof ApiError && error.status === 401 ? 'signedOut' : 'failed'
}

/** Puts the answer of a change in place, and moves the shared count when the message went from read to unread or back. */
function applyChange(updated: Notification, wasUnread: boolean, replace: (updated: Notification) => void): void {
  const isUnread = updated.readDate === null
  replace(updated)
  if (wasUnread !== isUnread) {
    adjustUnreadCount(isUnread ? 1 : -1)
  }
}

/** Sends one change of a message, unless a change of the same message is on the way; `changing` holds those messages. */
function sendOnce(changing: Set<number>, item: Notification, read: boolean, onAnswer: (updated: Notification, wasUnread: boolean) => void,
  onError: (error: unknown) => void): void {
  if (changing.has(item.id)) {
    return
  }
  changing.add(item.id)
  const wasUnread = item.readDate === null
  updateNotificationRead(item.id, read)
    .then((updated) => onAnswer(updated, wasUnread))
    .catch(onError)
    .finally(() => changing.delete(item.id))
}

/** The change of one message's read state, and the failure of the last one the visitor asked for. */
function useReadChanges(replace: (updated: Notification) => void) {
  const [failure, setFailure] = useState<{ id: number; kind: ReadFailure } | null>(null)
  /** The messages with a change on the way, so a double click sends one. */
  const changing = useRef(new Set<number>())
  const changeRead = (item: Notification, read: boolean, byVisitor: boolean) => {
    sendOnce(changing.current, item, read,
      (updated, wasUnread) => {
        applyChange(updated, wasUnread, replace)
        setFailure(null)
      },
      (error) => {
        if (byVisitor) {
          setFailure({ id: item.id, kind: readFailureOf(error) })
        }
      })
  }
  return { failure, changeRead, clearFailure: () => setFailure(null) } as const
}

type ChangeRead = (item: Notification, read: boolean, byVisitor: boolean) => void

/** Reads an unread message that has been shown for ten seconds, unless the visitor kept it unread while it is open. */
function useTimedRead(openItem: Notification | null, keptUnread: number | null, changeRead: ChangeRead) {
  const shown = openItem !== null && openItem.id !== keptUnread ? openItem : null
  useReadAfterDelay(shown, (id) => {
    if (openItem !== null && openItem.id === id) {
      changeRead(openItem, true, false)
    }
  })
}

/**
 * Read and unread changes of the message open. An unread message read after ten seconds on the screen is marked read by itself; one
 * the visitor made unread stays unread while it is open. The shared count follows the server's answer (fe/DESIGN.md, 메시지 열기).
 */
export function useMessageRead(openItem: Notification | null, replace: (updated: Notification) => void): MessageRead {
  const [keptUnread, setKeptUnread] = useState<number | null>(null)
  const { failure, changeRead, clearFailure } = useReadChanges(replace)
  useTimedRead(openItem, keptUnread, changeRead)

  return {
    toggleRead: (item) => {
      const read = item.readDate === null
      if (!read) {
        setKeptUnread(item.id)
      }
      changeRead(item, read, true)
    },
    failureOf: (item) => (failure !== null && failure.id === item.id ? failure.kind : 'none'),
    reset: () => {
      setKeptUnread(null)
      clearFailure()
    },
  }
}

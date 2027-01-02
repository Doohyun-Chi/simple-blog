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

/**
 * Read and unread changes of the message open. An unread message read after ten seconds on the screen is marked read by itself; one
 * the visitor made unread stays unread while it is open. The shared count follows the server's answer (fe/DESIGN.md, 메시지 열기).
 */
export function useMessageRead(openItem: Notification | null, replace: (updated: Notification) => void): MessageRead {
  const [keptUnread, setKeptUnread] = useState<number | null>(null)
  const [failure, setFailure] = useState<{ id: number; kind: ReadFailure } | null>(null)
  /** The messages with a change on the way: one change at a time per message, so a double click sends one. */
  const changing = useRef(new Set<number>())

  const changeRead = (item: Notification, read: boolean, byVisitor: boolean) => {
    if (changing.current.has(item.id)) {
      return
    }
    changing.current.add(item.id)
    const wasUnread = item.readDate === null
    updateNotificationRead(item.id, read)
      .then((updated) => {
        const isUnread = updated.readDate === null
        replace(updated)
        if (wasUnread !== isUnread) {
          adjustUnreadCount(isUnread ? 1 : -1)
        }
        setFailure(null)
      })
      .catch((error: unknown) => {
        if (byVisitor) {
          const signedOut = error instanceof ApiError && error.status === 401
          setFailure({ id: item.id, kind: signedOut ? 'signedOut' : 'failed' })
        }
      })
      .finally(() => {
        changing.current.delete(item.id)
      })
  }

  const shown = openItem !== null && openItem.id !== keptUnread ? openItem : null
  useReadAfterDelay(shown, (id) => {
    if (openItem !== null && openItem.id === id) {
      changeRead(openItem, true, false)
    }
  })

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
      setFailure(null)
    },
  }
}

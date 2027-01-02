import { useCallback, useEffect, useRef, useState } from 'react'
import { MESSAGE_PAGE_SIZE, type Notification } from './Notification.ts'
import { listOfNotifications } from './notificationApi.ts'

export type ListPhase = 'loading' | 'loaded' | 'failed'
export type MorePhase = 'idle' | 'loading' | 'failed'

export interface MessageList {
  phase: ListPhase
  /** The next page: idle, loading, or failed (the list keeps what it has). */
  more: MorePhase
  items: Notification[]
  hasNext: boolean
  loadMore: () => void
  /** Replaces a loaded message by its new state, such as after a read or an unread. The message stays where it is. */
  replaceItem: (updated: Notification) => void
}

/**
 * The messages still matching the filter, which is the offset of the next page (fe/DESIGN.md, paging #13). With the unread filter,
 * a message read meanwhile stays on the list but no longer counts.
 */
function matchingCountOf(items: Notification[], unread: boolean): number {
  return unread ? items.filter((item) => item.readDate === null).length : items.length
}

/** Adds the messages of a page that the list does not have yet, so a repeated id is shown once. */
function appendedTo(current: Notification[], page: Notification[]): Notification[] {
  const seen = new Set(current.map((item) => item.id))
  return [...current, ...page.filter((item) => !seen.has(item.id))]
}

/** The message list of the filter, the first page when it is shown and the next one on request. */
export function useMessageList(unread: boolean): MessageList {
  const [items, setItems] = useState<Notification[]>([])
  const [phase, setPhase] = useState<ListPhase>('loading')
  const [more, setMore] = useState<MorePhase>('idle')
  const [hasNext, setHasNext] = useState(false)
  const itemsRef = useRef<Notification[]>([])
  /** Counts each first page request, so a page that answers after the filter changed is dropped. */
  const runRef = useRef(0)

  const commit = useCallback((next: Notification[]) => {
    itemsRef.current = next
    setItems(next)
  }, [])

  useEffect(() => {
    const run = runRef.current + 1
    runRef.current = run
    const controller = new AbortController()
    listOfNotifications({ unread, limit: MESSAGE_PAGE_SIZE, offset: 0 }, controller.signal)
      .then((list) => {
        if (runRef.current === run) {
          commit(list.notifications)
          setHasNext(list.hasNext)
          setMore('idle')
          setPhase('loaded')
        }
      })
      .catch(() => {
        if (runRef.current === run) {
          setPhase('failed')
        }
      })
    return () => controller.abort()
  }, [unread, commit])

  const loadMore = useCallback(() => {
    if (phase !== 'loaded' || more === 'loading' || !hasNext) {
      return
    }
    const run = runRef.current
    setMore('loading')
    listOfNotifications({ unread, limit: MESSAGE_PAGE_SIZE, offset: matchingCountOf(itemsRef.current, unread) })
      .then((list) => {
        if (runRef.current === run) {
          commit(appendedTo(itemsRef.current, list.notifications))
          setHasNext(list.hasNext)
          setMore('idle')
        }
      })
      .catch(() => {
        if (runRef.current === run) {
          setMore('failed')
        }
      })
  }, [phase, more, hasNext, unread, commit])

  const replaceItem = useCallback((updated: Notification) => {
    commit(itemsRef.current.map((item) => (item.id === updated.id ? updated : item)))
  }, [commit])

  return { phase, more, items, hasNext, loadMore, replaceItem }
}

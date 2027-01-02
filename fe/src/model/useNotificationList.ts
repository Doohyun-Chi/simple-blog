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

/** The list of one filter. It is kept with the filter it belongs to, so another filter never sees it. */
interface ListData {
  forUnread: boolean
  phase: ListPhase
  more: MorePhase
  items: Notification[]
  hasNext: boolean
}

function loadingOf(unread: boolean): ListData {
  return { forUnread: unread, phase: 'loading', more: 'idle', items: [], hasNext: false }
}

/**
 * The messages still matching the filter, which is the offset of the next page (fe/DESIGN.md, paging #13). With the unread filter,
 * a message read meanwhile stays on the list but no longer counts.
 */
function matchingCountOf(items: Notification[], unread: boolean): number {
  return unread ? items.filter((item) => item.readDate === null).length : items.length
}

/** The messages of a page that the list does not have yet, so a repeated id is shown once. */
function newOf(current: Notification[], page: Notification[]): Notification[] {
  const seen = new Set(current.map((item) => item.id))
  return page.filter((item) => !seen.has(item.id))
}

/** The message list of the filter: the first page when it is shown, and the next page with new messages on request. */
export function useMessageList(unread: boolean): MessageList {
  const [stored, setStored] = useState<ListData>(() => loadingOf(unread))
  // A list of another filter is not shown: the filter changed, so this one waits for its own first page.
  const data = stored.forUnread === unread ? stored : loadingOf(unread)
  const itemsRef = useRef<Notification[]>([])
  const runRef = useRef(0)
  const loadingRef = useRef(false)

  useEffect(() => {
    const run = runRef.current + 1
    runRef.current = run
    loadingRef.current = false
    itemsRef.current = []
    const controller = new AbortController()
    listOfNotifications({ unread, limit: MESSAGE_PAGE_SIZE, offset: 0 }, controller.signal)
      .then((list) => {
        if (runRef.current === run) {
          itemsRef.current = list.notifications
          setStored({ forUnread: unread, phase: 'loaded', more: 'idle', items: list.notifications, hasNext: list.hasNext })
        }
      })
      .catch(() => {
        if (runRef.current === run) {
          setStored({ ...loadingOf(unread), phase: 'failed' })
        }
      })
    return () => controller.abort()
  }, [unread])

  /**
   * Fetches pages from `offset` until one brings a message the list does not have, or the last page comes. A page of repeated
   * messages (when 20 or more new ones arrived meanwhile) is passed over, so the offset always moves on.
   */
  const fetchNew = useCallback(async (run: number, start: number) => {
    let offset = start
    for (;;) {
      const list = await listOfNotifications({ unread, limit: MESSAGE_PAGE_SIZE, offset })
      if (runRef.current !== run) {
        return null
      }
      const added = newOf(itemsRef.current, list.notifications)
      if (added.length > 0 || !list.hasNext || list.notifications.length === 0) {
        return { added, hasNext: list.hasNext && list.notifications.length > 0 }
      }
      offset += list.notifications.length
    }
  }, [unread])

  const loadMore = useCallback(() => {
    if (data.phase !== 'loaded' || data.more === 'loading' || !data.hasNext || loadingRef.current) {
      return
    }
    const run = runRef.current
    loadingRef.current = true
    setStored((prev) => (prev.forUnread === unread ? { ...prev, more: 'loading' } : prev))
    fetchNew(run, matchingCountOf(itemsRef.current, unread))
      .then((result) => {
        loadingRef.current = false
        if (result !== null && runRef.current === run) {
          itemsRef.current = [...itemsRef.current, ...result.added]
          setStored((prev) => (prev.forUnread === unread
            ? { ...prev, items: itemsRef.current, hasNext: result.hasNext, more: 'idle' }
            : prev))
        }
      })
      .catch(() => {
        loadingRef.current = false
        if (runRef.current === run) {
          setStored((prev) => (prev.forUnread === unread ? { ...prev, more: 'failed' } : prev))
        }
      })
  }, [data.phase, data.more, data.hasNext, unread, fetchNew])

  const replaceItem = useCallback((updated: Notification) => {
    itemsRef.current = itemsRef.current.map((item) => (item.id === updated.id ? updated : item))
    setStored((prev) => (prev.forUnread === unread ? { ...prev, items: itemsRef.current } : prev))
  }, [unread])

  return { phase: data.phase, more: data.more, items: data.items, hasNext: data.hasNext, loadMore, replaceItem }
}

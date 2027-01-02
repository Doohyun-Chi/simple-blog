import { useEffect, useRef, useState } from 'react'
import { MESSAGE_PAGE_SIZE, type Notification } from './Notification.ts'
import { createMessageListLoader, type ListData, type ListPhase, loadingOf, type MessageListLoader, type MorePhase } from './messageListLoader.ts'

export type { ListPhase, MorePhase } from './messageListLoader.ts'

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
 * The message list of the filter: the first page when it is shown, and the next page with new messages on request. `initialCount` is
 * how many messages the first load takes (the count the reader left with, when they come back); later filters take 20.
 */
export function useMessageList(unread: boolean, initialCount = MESSAGE_PAGE_SIZE): MessageList {
  const [stored, setStored] = useState<ListData>(() => loadingOf(unread))
  // The count the next first load takes: the reader's own count until the first list is shown, then 20 for any filter.
  const startCount = useRef<number | null>(initialCount)
  // A list of another filter is not shown: the filter changed, so this one waits for its own first page.
  const data = stored.forUnread === unread ? stored : loadingOf(unread)
  const storedRef = useRef(stored)
  const loaderRef = useRef<MessageListLoader | null>(null)

  useEffect(() => {
    storedRef.current = stored
  })
  useEffect(() => {
    const publish = (next: ListData) => {
      if (next.phase === 'loaded') {
        startCount.current = null
      }
      setStored(next)
    }
    const loader = createMessageListLoader(unread, publish)
    const shown = storedRef.current.forUnread === unread ? storedRef.current : null
    loaderRef.current = loader
    loader.start(startCount.current ?? MESSAGE_PAGE_SIZE, shown)
    return () => loader.stop()
  }, [unread])

  return {
    phase: data.phase,
    more: data.more,
    items: data.items,
    hasNext: data.hasNext,
    loadMore: () => loaderRef.current?.loadMore(),
    replaceItem: (updated) => loaderRef.current?.replace(updated),
  }
}

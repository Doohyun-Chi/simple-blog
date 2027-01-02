import { type Dispatch, type RefObject, type SetStateAction, useEffect, useRef, useState } from 'react'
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

/** The list the reader already sees for this filter, if there is one; another filter's list is never shown. */
function shownOf(stored: ListData, unread: boolean): ListData | null {
  return stored.forUnread === unread ? stored : null
}

/** Creates the loader of one filter and starts it, from the list the reader already sees for this filter if there is one. */
function startLoaderOf(unread: boolean, startCount: RefObject<number | null>, setStored: Dispatch<SetStateAction<ListData>>,
  stored: ListData): MessageListLoader {
  const loader = createMessageListLoader(unread, (next) => {
    if (next.phase === 'loaded') {
      startCount.current = null
    }
    setStored(next)
  })
  loader.start(startCount.current ?? MESSAGE_PAGE_SIZE, shownOf(stored, unread))
  return loader
}

/**
 * The message list of the filter: the first page when it is shown, and the next page with new messages on request. `initialCount` is
 * how many messages the first load takes (the count the reader left with, when they come back); later filters take 20.
 */
export function useMessageList(unread: boolean, initialCount = MESSAGE_PAGE_SIZE): MessageList {
  const [stored, setStored] = useState<ListData>(() => loadingOf(unread))
  // The count of the next first load: the reader's own until a list is shown, then 20 for any filter.
  const startCount = useRef<number | null>(initialCount)
  const storedRef = useRef(stored)
  const loaderRef = useRef<MessageListLoader | null>(null)
  // A list of another filter is not shown; this filter waits for its own first page.
  const data = shownOf(stored, unread) ?? loadingOf(unread)
  useEffect(() => {
    storedRef.current = stored
  })
  useEffect(() => {
    loaderRef.current = startLoaderOf(unread, startCount, setStored, storedRef.current)
    return () => loaderRef.current?.stop()
  }, [unread])
  const loadMore = () => loaderRef.current?.loadMore()
  const replaceItem = (updated: Notification) => loaderRef.current?.replace(updated)
  return { phase: data.phase, more: data.more, items: data.items, hasNext: data.hasNext, loadMore, replaceItem }
}

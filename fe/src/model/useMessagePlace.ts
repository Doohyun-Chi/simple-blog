import { type Dispatch, type SetStateAction, useEffect, useState } from 'react'
import type { Notification } from './Notification.ts'
import { type Route, routeOf } from './route.ts'
import { messagesPathOf } from './routePath.ts'

/** Where the page is, kept in the address: the message open (null for none) and whether only unread messages are listed. */
export interface MessagePlace {
  id: number | null
  unread: boolean
}

/** The place the address shows now, which is where back and forward lead. */
export function placeNow(): MessagePlace {
  const route: Route = routeOf(window.location.pathname, window.location.search)
  return route.kind === 'messages' ? { id: route.messageId, unread: route.unread } : { id: null, unread: false }
}

/** The place of the inbox page; `go` moves to another place and writes it to the address, so back returns to this one. */
export function useMessagePlace(initial: MessagePlace) {
  const [place, setPlace] = useState<MessagePlace>(initial)
  const go = (next: MessagePlace) => {
    window.history.pushState(null, '', messagesPathOf(next))
    setPlace(next)
  }
  return { place, setPlace, go }
}

/** Back and forward show the place the address shows now; `onMoved` runs first, so the page forgets what it showed before. */
export function useBackAndForward(setPlace: Dispatch<SetStateAction<MessagePlace>>, onMoved: () => void): void {
  useEffect(() => {
    const onPopState = () => {
      onMoved()
      setPlace(placeNow())
    }
    window.addEventListener('popstate', onPopState)
    return () => window.removeEventListener('popstate', onPopState)
  })
}

/** The moves of the page: to another place, which forgets the read state first; and opening or closing a message in place. */
export function movesOf(place: MessagePlace, go: (next: MessagePlace) => void, reset: () => void) {
  const moveTo = (next: MessagePlace) => {
    reset()
    go(next)
  }
  const toggle = (item: Notification) => moveTo({ id: item.id === place.id ? null : item.id, unread: place.unread })
  return { moveTo, toggle }
}

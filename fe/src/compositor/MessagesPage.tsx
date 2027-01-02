import { Checkbox } from 'design-system'
import { useEffect, useRef, useState } from 'react'
import { MessageDirect } from '../component/MessageDirect.tsx'
import { MessageListView } from '../component/MessageListView.tsx'
import type { Notification } from '../model/Notification.ts'
import { type Route, routeOf } from '../model/route.ts'
import { messagesPathOf } from '../model/routePath.ts'
import { useInboxListPosition, useRememberedInbox } from '../model/useInboxListPosition.ts'
import { useMessageRead } from '../model/useMessageRead.ts'
import { useMessageList } from '../model/useNotificationList.ts'
import { useNotificationById } from '../model/useNotificationById.ts'
import './MessagesPage.css'

/** Where the page is, kept in the address: the message open (null for none) and whether only unread messages are listed. */
interface MessagePlace {
  id: number | null
  unread: boolean
}

/** The place the address shows now, which is where back and forward lead. */
function placeNow(): MessagePlace {
  const route: Route = routeOf(window.location.pathname, window.location.search)
  return route.kind === 'messages' ? { id: route.messageId, unread: route.unread } : { id: null, unread: false }
}

/** The inbox: the messages newest first, the one open in place, and the unread filter (fe/DESIGN.md, 메시지 함 and 메시지 열기). */
export function MessagesPage({ messageId, unread }: { messageId: number | null; unread: boolean }) {
  const [place, setPlace] = useState<MessagePlace>({ id: messageId, unread })
  const body = useRef<HTMLDivElement>(null)
  // Back to this page shows as many messages as were shown before, at the same scroll place (fe/DESIGN.md).
  const { remembered, startCount } = useRememberedInbox()
  const list = useMessageList(place.unread, startCount)
  const listed = list.items.find((item) => item.id === place.id) ?? null
  useInboxListPosition({ body, remembered, openId: place.id, openListed: listed !== null, phase: list.phase, count: list.items.length })
  const direct = useNotificationById(list.phase === 'loaded' && listed === null ? place.id : null)
  const directItem = direct.state.phase === 'loaded' ? direct.state.notification : null
  const openItem = listed ?? directItem
  const read = useMessageRead(openItem, (updated) => {
    list.replaceItem(updated)
    direct.replace(updated)
  })

  useEffect(() => {
    const onPopState = () => {
      read.reset()
      setPlace(placeNow())
    }
    window.addEventListener('popstate', onPopState)
    return () => window.removeEventListener('popstate', onPopState)
  })

  const go = (next: MessagePlace) => {
    window.history.pushState(null, '', messagesPathOf(next))
    read.reset()
    setPlace(next)
  }
  const toggle = (item: Notification) => {
    go({ id: item.id === place.id ? null : item.id, unread: place.unread })
  }

  return (
    <div className="messages-page" ref={body}>
      <div className="messages-header">
        <h1 className="messages-title">메시지 함</h1>
        <Checkbox name="unread" label="읽지 않은 것만" checked={place.unread}
          onChange={(event) => go({ id: null, unread: event.target.checked })} />
      </div>
      {place.id !== null && listed === null && list.phase === 'loaded' && (
        <MessageDirect state={direct.state} failure={openItem === null ? 'none' : read.failureOf(openItem)}
          onClose={() => go({ id: null, unread: place.unread })} onToggleRead={() => openItem !== null && read.toggleRead(openItem)} />
      )}
      <MessageListView list={list} openId={place.id} unread={place.unread} toggle={toggle} toggleRead={read.toggleRead}
        failureOf={read.failureOf} />
    </div>
  )
}

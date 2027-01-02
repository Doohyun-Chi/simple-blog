import type { RefObject } from 'react'
import type { Notification } from './Notification.ts'
import { type MessageRead, useMessageRead } from './useMessageRead.ts'
import { type MessagePlace } from './useMessagePlace.ts'
import { useMessageList, type MessageList } from './useNotificationList.ts'
import { type NotificationById, useNotificationById } from './useNotificationById.ts'
import { useInboxListPosition, useRememberedInbox } from './useInboxListPosition.ts'

/** What the inbox page shows for its place: the list, the message open in it or opened from its address, and the read state. */
export interface MessageView {
  list: MessageList
  /** The message open, if the list shows it. */
  listed: Notification | null
  /** The message opened from its address, when the list does not show it. */
  direct: NotificationById
  openItem: Notification | null
  read: MessageRead
}

/** The list of the place, the message open in it, and the read state of that message (fe/DESIGN.md, 메시지 함 and 메시지 열기). */
export function useMessageView(place: MessagePlace, body: RefObject<HTMLElement | null>): MessageView {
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
  return { list, listed, direct, openItem, read }
}

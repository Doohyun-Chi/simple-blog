import type { Notification } from '../model/Notification.ts'
import type { ReadFailure } from '../model/useMessageRead.ts'
import type { MessageList } from '../model/useNotificationList.ts'
import { MessageBody } from './MessageBody.tsx'
import { MessageFeedEnd } from './MessageFeedEnd.tsx'
import { MessageRow } from './MessageRow.tsx'
import { StatusMessage } from './StatusMessage.tsx'
import './MessageList.css'

interface MessageListViewProps {
  list: MessageList
  /** The message open in place, by id; null for none. */
  openId: number | null
  unread: boolean
  toggle: (item: Notification) => void
  toggleRead: (item: Notification) => void
  failureOf: (item: Notification) => ReadFailure
}

/** The list in place of its rows while it loads, when it failed, or when nothing is listed. */
function ListStatus({ list, unread }: { list: MessageList; unread: boolean }) {
  if (list.phase === 'loading') {
    return <StatusMessage>불러오는 중…</StatusMessage>
  }
  if (list.phase === 'failed') {
    return <StatusMessage>메시지를 불러오지 못했습니다.</StatusMessage>
  }
  return <StatusMessage>{unread ? '읽지 않은 메시지가 없습니다.' : '받은 메시지가 없습니다.'}</StatusMessage>
}

interface MessageRowsProps extends Pick<MessageListViewProps, 'openId' | 'toggle' | 'toggleRead' | 'failureOf'> {
  items: Notification[]
}

/** The rows, one link to open each; the message open shows its body below its row. */
function MessageRows({ items, openId, toggle, toggleRead, failureOf }: MessageRowsProps) {
  return (
    <ul className="message-list">
      {items.map((item) => (
        <li key={item.id} className="message-list-item">
          <MessageRow item={item} open={item.id === openId} onToggle={() => toggle(item)} />
          {item.id === openId && <MessageBody item={item} failure={failureOf(item)} onToggleRead={() => toggleRead(item)} />}
        </li>
      ))}
    </ul>
  )
}

/** The message list: its states, the rows with the one open, and the end that loads the next page. */
export function MessageListView({ list, openId, unread, toggle, toggleRead, failureOf }: MessageListViewProps) {
  if (list.phase === 'loading' || list.phase === 'failed' || list.items.length === 0) {
    return <ListStatus list={list} unread={unread} />
  }
  return (
    <>
      <MessageRows items={list.items} openId={openId} toggle={toggle} toggleRead={toggleRead} failureOf={failureOf} />
      <MessageFeedEnd hasNext={list.hasNext} more={list.more} onMore={list.loadMore} />
    </>
  )
}

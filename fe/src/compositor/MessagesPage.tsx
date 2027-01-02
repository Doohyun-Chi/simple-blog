import { Checkbox } from 'design-system'
import { useRef } from 'react'
import { MessageDirect } from '../component/MessageDirect.tsx'
import { MessageListView } from '../component/MessageListView.tsx'
import { type MessagePlace, movesOf, useBackAndForward, useMessagePlace } from '../model/useMessagePlace.ts'
import { type MessageView, useMessageView } from '../model/useMessageView.ts'
import './MessagesPage.css'

/** The title of the inbox and the filter of unread messages. */
function MessageInboxHeader({ unread, onUnreadChange }: { unread: boolean; onUnreadChange: (unread: boolean) => void }) {
  return (
    <div className="messages-header">
      <h1 className="messages-title">메시지 함</h1>
      <Checkbox name="unread" label="읽지 않은 것만" checked={unread}
        onChange={(event) => onUnreadChange(event.target.checked)} />
    </div>
  )
}

/** The message opened from its address, shown above the list while the list does not show it; its failure comes from the read state. */
function DirectMessage({ place, view, onClose }: { place: MessagePlace; view: MessageView; onClose: () => void }) {
  if (place.id === null || view.listed !== null || view.list.phase !== 'loaded') {
    return null
  }
  const { direct, openItem, read } = view
  return (
    <MessageDirect state={direct.state} failure={openItem === null ? 'none' : read.failureOf(openItem)} onClose={onClose}
      onToggleRead={() => openItem !== null && read.toggleRead(openItem)} />
  )
}

/** The inbox: the messages newest first, the one open in place, and the unread filter (fe/DESIGN.md, 메시지 함 and 메시지 열기). */
export function MessagesPage({ messageId, unread }: { messageId: number | null; unread: boolean }) {
  const { place, setPlace, go } = useMessagePlace({ id: messageId, unread })
  const body = useRef<HTMLDivElement>(null)
  const view = useMessageView(place, body)
  useBackAndForward(setPlace, view.read.reset)
  const { moveTo, toggle } = movesOf(place, go, view.read.reset)

  return (
    <div className="messages-page" ref={body}>
      <MessageInboxHeader unread={place.unread} onUnreadChange={(checked) => moveTo({ id: null, unread: checked })} />
      <DirectMessage place={place} view={view} onClose={() => moveTo({ id: null, unread: place.unread })} />
      <MessageListView list={view.list} openId={place.id} unread={place.unread} toggle={toggle} toggleRead={view.read.toggleRead}
        failureOf={view.read.failureOf} />
    </div>
  )
}

import { IconChevronDown, IconChevronRight } from '@tabler/icons-react'
import { Text } from 'design-system'
import { previewOf, timeTextOf, type Notification } from '../model/Notification.ts'
import './MessageList.css'

interface MessageRowProps {
  item: Notification
  /** Whether the message is open below this row. */
  open: boolean
  onToggle: () => void
}

/** A message's line in the list: it opens the message in place. An unread title is bold, and a screen reader hears 읽지 않음 (fe/DESIGN.md). */
export function MessageRow({ item, open, onToggle }: MessageRowProps) {
  const unread = item.readDate === null
  return (
    <button type="button" className="message-row" aria-expanded={open} onClick={onToggle}>
      {open ? <IconChevronDown aria-hidden="true" /> : <IconChevronRight aria-hidden="true" />}
      <span className="message-row-text">
        <span className={unread ? 'message-row-title unread' : 'message-row-title'}>{item.title}</span>
        {unread && <span className="message-visually-hidden">읽지 않음</span>}
        {!open && <span className="message-row-preview">{previewOf(item.message)}</span>}
      </span>
      <span className="message-row-time">
        <Text variant="small" tone="tertiary">{timeTextOf(item.createdDate)}</Text>
      </span>
    </button>
  )
}

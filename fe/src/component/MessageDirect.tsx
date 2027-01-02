import { Text } from 'design-system'
import type { ReadFailure } from '../model/useMessageRead.ts'
import type { ById } from '../model/useNotificationById.ts'
import { MessageBody } from './MessageBody.tsx'
import { MessageRow } from './MessageRow.tsx'
import { StatusMessage } from './StatusMessage.tsx'
import './MessageList.css'

interface MessageDirectProps {
  /** The message opened from its address, as it loads. */
  state: ById
  failure: ReadFailure
  onClose: () => void
  onToggleRead: () => void
}

/** A message opened from its address that the list does not show: it sits above the list and is not counted in it (fe/DESIGN.md). */
export function MessageDirect({ state, failure, onClose, onToggleRead }: MessageDirectProps) {
  if (state.phase === 'loading') {
    return <Text variant="small" tone="tertiary">불러오는 중…</Text>
  }
  if (state.phase === 'notFound') {
    return <StatusMessage>메시지를 찾을 수 없습니다.</StatusMessage>
  }
  if (state.phase === 'failed') {
    return <Text variant="small" tone="danger" role="alert">메시지를 불러오지 못했습니다.</Text>
  }
  if (state.phase !== 'loaded') {
    return null
  }
  return (
    <section className="messages-direct">
      <MessageRow item={state.notification} open onToggle={onClose} />
      <MessageBody item={state.notification} failure={failure} onToggleRead={onToggleRead} />
    </section>
  )
}

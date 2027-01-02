import { Text } from 'design-system'
import type { Components } from 'react-markdown'
import Markdown from 'react-markdown'
import { MESSAGES_PATH, messagesPathOf } from '../model/routePath.ts'
import { timeTextOf } from '../model/Notification.ts'
import { useNotificationLayer } from '../model/useNotificationLayer.ts'

/** The links of a message show as their text only in the layer (fe/DESIGN.md, 알림 레이어). */
const TEXT_ONLY_LINKS: Components = {
  a: ({ children }) => <span>{children}</span>,
}

interface NotificationLayerProps {
  /** Closes the layer, such as when one of its notifications is chosen. */
  onClose: () => void
}

/** The layer under the bell: the unread notifications, newest first, and the link to the whole inbox (fe/DESIGN.md, 알림 레이어). */
export function NotificationLayer({ onClose }: NotificationLayerProps) {
  const layer = useNotificationLayer()
  return (
    <div className="notification-layer" role="region" aria-label="알림">
      <div className="notification-layer-list">
        {layer.phase === 'loading' && <Text variant="small" tone="tertiary">불러오는 중…</Text>}
        {layer.phase === 'failed' && <Text variant="small" tone="danger" role="alert">알림을 불러오지 못했습니다.</Text>}
        {layer.phase === 'loaded' && layer.items.length === 0 && <Text variant="small" tone="tertiary">새 알림이 없습니다.</Text>}
        {layer.phase === 'loaded' && layer.items.map((item) => (
          <a key={item.id} className="notification-layer-item" href={messagesPathOf({ id: item.id, unread: false })} onClick={onClose}>
            <Text variant="label">{item.title}</Text>
            <div className="notification-layer-body">
              <Markdown components={TEXT_ONLY_LINKS}>{item.message}</Markdown>
            </div>
            <Text variant="small" tone="tertiary">{timeTextOf(item.createdDate)}</Text>
          </a>
        ))}
      </div>
      <a className="notification-layer-all" href={MESSAGES_PATH}>메시지 함으로 이동</a>
    </div>
  )
}

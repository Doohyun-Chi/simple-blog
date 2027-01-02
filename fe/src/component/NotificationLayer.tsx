import { Text } from 'design-system'
import type { Components } from 'react-markdown'
import Markdown from 'react-markdown'
import { MESSAGES_PATH, messagesPathOf } from '../model/routePath.ts'
import { type Notification, timeTextOf } from '../model/Notification.ts'
import { type LayerState, useNotificationLayer } from '../model/useNotificationLayer.ts'

/** The links of a message show as their text only in the layer (fe/DESIGN.md, 알림 레이어). */
const TEXT_ONLY_LINKS: Components = {
  a: ({ children }) => <span>{children}</span>,
}

/** The text shown in place of the notifications while they load, when they could not load, or when there are none. */
function LayerStatus({ layer }: { layer: LayerState }) {
  if (layer.phase === 'loading') {
    return <Text variant="small" tone="tertiary">불러오는 중…</Text>
  }
  if (layer.phase === 'failed') {
    return <Text variant="small" tone="danger" role="alert">알림을 불러오지 못했습니다.</Text>
  }
  if (layer.items.length === 0) {
    return <Text variant="small" tone="tertiary">새 알림이 없습니다.</Text>
  }
  return null
}

/** One notification of the layer: a link to it that closes the layer when chosen. */
function LayerItem({ item, onClose }: { item: Notification; onClose: () => void }) {
  return (
    <a className="notification-layer-item" href={messagesPathOf({ id: item.id, unread: false })} onClick={onClose}>
      <Text variant="label">{item.title}</Text>
      <div className="notification-layer-body">
        <Markdown components={TEXT_ONLY_LINKS}>{item.message}</Markdown>
      </div>
      <Text variant="small" tone="tertiary">{timeTextOf(item.createdDate)}</Text>
    </a>
  )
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
        <LayerStatus layer={layer} />
        {layer.phase === 'loaded' && layer.items.map((item) => <LayerItem key={item.id} item={item} onClose={onClose} />)}
      </div>
      <a className="notification-layer-all" href={MESSAGES_PATH}>메시지 함으로 이동</a>
    </div>
  )
}

import { IconMail, IconMailOpened } from '@tabler/icons-react'
import { Button, Text } from 'design-system'
import Markdown from 'react-markdown'
import { googleLoginUrl } from '../model/identityApi.ts'
import type { Notification } from '../model/Notification.ts'
import './MessageList.css'

/** Why a read or unread change the visitor asked for did not happen. `none` when it did, or nothing was asked. */
export type ReadFailure = 'none' | 'failed' | 'signedOut'

interface MessageBodyProps {
  item: Notification
  failure: ReadFailure
  onToggleRead: () => void
}

/**
 * The whole message, under its row or above the list. Its Markdown has no GitHub extension and no raw HTML: the server's escapes are the
 * only thing that makes a name a name (fe/DESIGN.md, 메시지 열기).
 */
export function MessageBody({ item, failure, onToggleRead }: MessageBodyProps) {
  const read = item.readDate !== null
  return (
    <div className="message-body">
      <div className="message-body-text">
        <Markdown>{item.message}</Markdown>
      </div>
      <div className="message-body-actions">
        <Button variant="link" size="sm" icon={read ? IconMail : IconMailOpened} onClick={onToggleRead}>
          {read ? '읽지 않음으로 표시' : '읽음으로 표시'}
        </Button>
        {failure === 'failed' && <Text variant="small" tone="danger" role="alert">변경하지 못했습니다.</Text>}
        {failure === 'signedOut' && (
          <a href={googleLoginUrl()} target="_blank" rel="noreferrer">새 탭에서 다시 로그인</a>
        )}
      </div>
    </div>
  )
}

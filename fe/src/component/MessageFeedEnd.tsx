import { Button, Text } from 'design-system'
import { useEffect, useRef } from 'react'
import type { MorePhase } from '../model/useNotificationList.ts'
import './MessageList.css'

interface MessageFeedEndProps {
  hasNext: boolean
  more: MorePhase
  /** Whether the list has any message; an empty list says nothing here. */
  empty: boolean
  onMore: () => void
}

/**
 * The end of the message list (fe/DESIGN.md, 메시지 함): reaching it by scrolling loads the next page; 더 보기 does the same for whoever
 * cannot scroll to it, and after a failure. The last message says so.
 */
export function MessageFeedEnd({ hasNext, more, empty, onMore }: MessageFeedEndProps) {
  const sentinel = useRef<HTMLDivElement>(null)
  const latestMore = useRef(onMore)
  useEffect(() => {
    latestMore.current = onMore
  })
  useEffect(() => {
    const element = sentinel.current
    if (element === null || !hasNext || more !== 'idle') {
      return undefined
    }
    const observer = new IntersectionObserver((entries) => {
      if (entries.some((entry) => entry.isIntersecting)) {
        latestMore.current()
      }
    })
    observer.observe(element)
    return () => observer.disconnect()
  }, [hasNext, more])
  if (empty) {
    return null
  }
  return (
    <div className="message-feed-end" ref={sentinel}>
      {more === 'loading' && <Text variant="small" tone="tertiary" role="status">불러오는 중…</Text>}
      {more === 'failed' && <Text variant="small" tone="danger" role="alert">메시지를 더 불러오지 못했습니다.</Text>}
      {hasNext && more !== 'loading' && <Button variant="link" onClick={onMore}>더 보기</Button>}
      {!hasNext && <Text variant="small" tone="tertiary">마지막 메시지입니다.</Text>}
    </div>
  )
}

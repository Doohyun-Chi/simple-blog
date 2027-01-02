import { Button, Text } from 'design-system'
import { useEffect, useRef } from 'react'
import type { MorePhase } from '../model/useNotificationList.ts'
import './MessageList.css'

interface MessageFeedEndProps {
  hasNext: boolean
  more: MorePhase
  onMore: () => void
}

/** Calls `onReached` when the element comes into view; the returned function stops watching it. */
function observeEnd(element: HTMLElement, onReached: () => void): () => void {
  const observer = new IntersectionObserver((entries) => {
    if (entries.some((entry) => entry.isIntersecting)) {
      onReached()
    }
  })
  observer.observe(element)
  return () => observer.disconnect()
}

/** The text at the end: loading, the failure of the next page, the button for it, or that the last message is listed. */
function FeedEndNotice({ hasNext, more, onMore }: MessageFeedEndProps) {
  return (
    <>
      {more === 'loading' && <Text variant="small" tone="tertiary" role="status">불러오는 중…</Text>}
      {more === 'failed' && <Text variant="small" tone="danger" role="alert">메시지를 더 불러오지 못했습니다.</Text>}
      {hasNext && more !== 'loading' && <Button variant="link" onClick={onMore}>더 보기</Button>}
      {!hasNext && <Text variant="small" tone="tertiary">마지막 메시지입니다.</Text>}
    </>
  )
}

/**
 * The end of the message list (fe/DESIGN.md, 메시지 함): reaching it by scrolling loads the next page; 더 보기 does the same for whoever
 * cannot scroll to it, and after a failure. The last message says so.
 */
export function MessageFeedEnd({ hasNext, more, onMore }: MessageFeedEndProps) {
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
    return observeEnd(element, () => latestMore.current())
  }, [hasNext, more])
  return (
    <div className="message-feed-end" ref={sentinel}>
      <FeedEndNotice hasNext={hasNext} more={more} onMore={onMore} />
    </div>
  )
}

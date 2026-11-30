import { Button, Text } from 'design-system'
import { useEffect, useRef } from 'react'
import type { MorePhase } from '../model/usePostFeed.ts'
import './PostFeedEnd.css'

interface PostFeedEndProps {
  hasNext: boolean
  more: MorePhase
  /** Whether the list has any post; an empty list says nothing here. */
  empty: boolean
  onMore: () => void
}

/**
 * The end of the post list, per fe/DESIGN.md: reaching it by scrolling (wheel, touch pad, touch or keys) loads the next posts.
 * 더 보기 does the same for whoever cannot scroll to it, and after a failure; the last post says so.
 */
export function PostFeedEnd({ hasNext, more, empty, onMore }: PostFeedEndProps) {
  const sentinel = useRef<HTMLDivElement>(null)
  const latestMore = useRef(onMore)
  useEffect(() => {
    latestMore.current = onMore
  })
  useEffect(() => {
    const element = sentinel.current
    if (element === null || !hasNext || more !== 'idle') {
      return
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
    <div className="post-feed-end" ref={sentinel}>
      {more === 'loading' && <Text variant="small" tone="tertiary" role="status">불러오는 중…</Text>}
      {more === 'failed' && <Text variant="small" tone="danger" role="alert">글을 더 불러오지 못했습니다.</Text>}
      {hasNext && more !== 'loading' && <Button variant="link" onClick={onMore}>더 보기</Button>}
      {!hasNext && <Text variant="small" tone="tertiary">마지막 글입니다.</Text>}
    </div>
  )
}

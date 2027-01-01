import { Button } from 'design-system'
import type { Circle } from '../model/Circle.ts'
import { showsUnlinkControl, showsWriteInCircle } from '../model/circleRules.ts'
import { writeInCirclePath } from '../model/routePath.ts'
import { useCirclePosts } from '../model/useCirclePosts.ts'
import { CirclePostRow } from './CirclePostRow.tsx'
import { PostFeedEnd } from './PostFeedEnd.tsx'
import { StatusMessage } from './StatusMessage.tsx'
import './CirclePostPanel.css'

interface CirclePostPanelProps {
  slug: string
  circle: Circle
}

/** The posts listed in the circle, published and private, newest first; 더 보기 and scrolling load the next page. */
export function CirclePostPanel({ slug, circle }: CirclePostPanelProps) {
  const feed = useCirclePosts(slug)
  if (feed.phase === 'loading') {
    return <StatusMessage>불러오는 중…</StatusMessage>
  }
  if (feed.phase === 'failed') {
    return <StatusMessage>글을 불러오지 못했습니다.</StatusMessage>
  }
  return (
    <section className="circle-posts" aria-label="써클의 글">
      {showsWriteInCircle(circle) && (
        <Button className="circle-post-write" onClick={() => window.location.assign(writeInCirclePath(slug))}>이 써클에 글 쓰기</Button>
      )}
      {feed.posts.length === 0 && <StatusMessage>이 써클에 연결된 글이 없습니다.</StatusMessage>}
      <ol className="circle-post-rows">
        {feed.posts.map((post) => (
          <CirclePostRow key={post.id} post={post} canUnlink={showsUnlinkControl(circle, post)} onUnlink={feed.unlink} />
        ))}
      </ol>
      <PostFeedEnd hasNext={feed.hasNext} more={feed.more} empty={feed.posts.length === 0} onMore={() => void feed.loadMore()} />
    </section>
  )
}

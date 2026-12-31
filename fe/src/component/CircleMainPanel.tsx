import { useRef, useState } from 'react'
import { Button, Text } from 'design-system'
import { type Circle, CircleTab } from '../model/Circle.ts'
import { showsWriteInCircle } from '../model/circleRules.ts'
import { PostListView } from '../model/Post.ts'
import { currentListPath, rememberedListPosition } from '../model/listPosition.ts'
import { circleTabPathOf, writeInCirclePath } from '../model/route.ts'
import { useCirclePosts } from '../model/useCirclePosts.ts'
import { useListPosition } from '../model/useListPosition.ts'
import { PostSummaryCards } from './PostSummaryCards.tsx'
import { StatusMessage } from './StatusMessage.tsx'
import './CircleMainPanel.css'

interface CircleMainPanelProps {
  slug: string
  circle: Circle
}

/** The main page of a circle: its name and description, the links to write in it and to its settings, and its recent posts. */
export function CircleMainPanel({ slug, circle }: CircleMainPanelProps) {
  return (
    <section className="circle-main" aria-label="써클 메인">
      <CircleMainHead slug={slug} circle={circle} />
      <RecentCircleCards slug={slug} />
    </section>
  )
}

/** The name of the circle, its description when it has one, and the links to write in it and to its settings. */
function CircleMainHead({ slug, circle }: CircleMainPanelProps) {
  return (
    <header className="circle-main-head">
      <div>
        <Text variant="heading">{circle.name}</Text>
        {circle.desc && <Text variant="small" tone="tertiary">{circle.desc}</Text>}
      </div>
      <nav className="circle-main-links" aria-label="써클 바로가기">
        {showsWriteInCircle(circle) && <a href={writeInCirclePath(slug)}>이 써클에 글 쓰기</a>}
        <a href={circleTabPathOf(slug, CircleTab.GENERAL)}>써클 설정</a>
      </nav>
    </header>
  )
}

/** The recent posts of the circle as cards, a page at a time. Coming back with the back button restores this circle's position. */
function RecentCircleCards({ slug }: { slug: string }) {
  const body = useRef<HTMLDivElement>(null)
  const [remembered] = useState(() => rememberedListPosition(currentListPath()))
  const posts = useCirclePosts(slug, PostListView.CARD, remembered?.count ?? 0)
  useListPosition({ body, remembered, mine: false, count: posts.posts.length, ready: posts.phase === 'ready' })
  return (
    <div className="circle-main-recent" ref={body}>
      <Text variant="label">최근 글</Text>
      {posts.phase === 'loading' && <StatusMessage>불러오는 중…</StatusMessage>}
      {posts.phase === 'failed' && <StatusMessage>글을 불러오지 못했습니다.</StatusMessage>}
      {posts.phase === 'ready' && posts.posts.length === 0 && <StatusMessage>아직 이 써클에 글이 없습니다.</StatusMessage>}
      {posts.phase === 'ready' && posts.posts.length > 0 && <PostSummaryCards posts={posts.posts} pressableLikes={false} />}
      {posts.more === 'failed' && <StatusMessage>글을 더 불러오지 못했습니다.</StatusMessage>}
      {posts.hasNext && (
        <div className="circle-main-more">
          <Button disabled={posts.more === 'loading'} onClick={() => void posts.loadMore()}>더 보기</Button>
        </div>
      )}
    </div>
  )
}

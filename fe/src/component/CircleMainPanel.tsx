import { useRef, useState } from 'react'
import { Button, buttonClassName, Icon, Text } from 'design-system'
import { IconSettings } from '@tabler/icons-react'
import { type Circle, CircleTab } from '../model/Circle.ts'
import { HomeTab } from '../model/HomeTab.ts'
import { type PostHighlight, offersHighlights } from '../model/Highlight.ts'
import { PostListView } from '../model/Post.ts'
import { currentListPath, rememberedListPosition } from '../model/listPosition.ts'
import { circleMainTabPath, circleTabPathOf } from '../model/route.ts'
import { useCircleHighlights } from '../model/useCircleHighlights.ts'
import { useCirclePosts } from '../model/useCirclePosts.ts'
import { useHomeTab } from '../model/useHomeTab.ts'
import { useListPosition } from '../model/useListPosition.ts'
import type { Remote } from '../model/useRemote.ts'
import { HighlightList } from './HighlightList.tsx'
import { HighlightSkeleton } from './HighlightSkeleton.tsx'
import { HomeTabs } from './HomeTabs.tsx'
import { PostSummaryCards } from './PostSummaryCards.tsx'
import { StatusMessage } from './StatusMessage.tsx'
import './CircleMainPanel.css'

interface CircleMainPanelProps {
  slug: string
  circle: Circle
  /** The list the URL names first; the highlights when it names none. */
  mainTab: HomeTab
}

/** The main page of a circle: its name and description, the links to write in it and to its settings, and its lists of posts. */
export function CircleMainPanel({ slug, circle, mainTab }: CircleMainPanelProps) {
  return (
    <section className="circle-main" aria-label="써클 메인">
      <CircleMainHead slug={slug} circle={circle} />
      <CircleMainLists slug={slug} mainTab={mainTab} />
    </section>
  )
}

/**
 * The head of the circle's main page: the name is in the header, so it is only a heading for screen readers (#150). The first line
 * is the description with the settings icon after it; without a description the icon stands alone on that line.
 */
function CircleMainHead({ slug, circle }: Omit<CircleMainPanelProps, 'mainTab'>) {
  return (
    <header className="circle-main-head">
      <h2 className="circle-main-name-hidden">{circle.name}</h2>
      <div className="circle-main-intro">
        {circle.desc && <Text variant="small" tone="tertiary" className="circle-main-text">{circle.desc}</Text>}
        <a className={`${buttonClassName({ variant: 'ghost', iconOnly: true })} circle-main-settings`}
          href={circleTabPathOf(slug, CircleTab.GENERAL)}
          aria-label="써클 설정" title="써클 설정">
          <Icon icon={IconSettings} size="lg" />
        </a>
      </div>
    </header>
  )
}

/**
 * The most liked posts and the recent ones as two tabs. With no liked post, or when the highlights cannot be loaded, only the
 * recent posts show, without tabs.
 */
function CircleMainLists({ slug, mainTab }: { slug: string; mainTab: HomeTab }) {
  const highlights = useCircleHighlights(slug)
  const { tab, choose } = useHomeTab(mainTab, (next) => circleMainTabPath(slug, next))
  const offered = offersHighlights(highlights)
  const highlightsShown = offered && tab === HomeTab.HIGHLIGHTS
  return (
    <div className="circle-main-lists">
      {offered && <HomeTabs label="써클 글" tab={tab} onChoose={choose} />}
      {highlightsShown ? <CircleHighlights highlights={highlights} /> : <RecentCircleCards slug={slug} titled={!offered} />}
    </div>
  )
}

/** The most liked posts of the circle as tiles once they load, a place of tiles before. */
function CircleHighlights({ highlights }: { highlights: Remote<PostHighlight[]> }) {
  return highlights.state === 'loaded' ? <HighlightList posts={highlights.value} /> : <HighlightSkeleton />
}

/** The recent posts of the circle as cards, a page at a time. Coming back with the back button restores this list's position. */
function RecentCircleCards({ slug, titled }: { slug: string; titled: boolean }) {
  const body = useRef<HTMLDivElement>(null)
  const [remembered] = useState(() => rememberedListPosition(currentListPath()))
  const posts = useCirclePosts(slug, PostListView.CARD, remembered?.count ?? 0)
  useListPosition({ body, remembered, mine: false, count: posts.posts.length, ready: posts.phase === 'ready' })
  return (
    <div className="circle-main-recent" ref={body}>
      {titled && <Text variant="label">최근 글</Text>}
      <RecentCardsBody posts={posts} />
    </div>
  )
}

/** The cards of the recent posts with their loading, empty and failed states, and the button for the next page. */
function RecentCardsBody({ posts }: { posts: ReturnType<typeof useCirclePosts> }) {
  return (
    <>
      {posts.phase === 'loading' && <StatusMessage>불러오는 중…</StatusMessage>}
      {posts.phase === 'failed' && <StatusMessage>글을 불러오지 못했습니다.</StatusMessage>}
      {posts.phase === 'ready' && posts.posts.length === 0 && <StatusMessage>아직 이 써클에 글이 없습니다.</StatusMessage>}
      {posts.phase === 'ready' && posts.posts.length > 0 && <PostSummaryCards posts={posts.posts} />}
      {posts.more === 'failed' && <StatusMessage>글을 더 불러오지 못했습니다.</StatusMessage>}
      {posts.hasNext && (
        <div className="circle-main-more">
          <Button disabled={posts.more === 'loading'} onClick={() => void posts.loadMore()}>더 보기</Button>
        </div>
      )}
    </>
  )
}

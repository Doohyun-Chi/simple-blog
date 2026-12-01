import { type ReactNode, type RefObject, useRef, useState } from 'react'
import { MinePostsToggle } from '../component/MinePostsToggle.tsx'
import { PostFeedEnd } from '../component/PostFeedEnd.tsx'
import { PostSummaryList } from '../component/PostSummaryList.tsx'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { currentListPath, type ListPosition, rememberedListPosition } from '../model/listPosition.ts'
import { PostListScope, type PostListView, type PostQueryType } from '../model/Post.ts'
import { useListPosition } from '../model/useListPosition.ts'
import { usePostFeed } from '../model/usePostFeed.ts'
import { usePostListView } from '../model/usePostListView.ts'

interface PostListPageProps {
  /** 글 목록 or 검색 목록. */
  title: string
  /** The search; none lists every post. */
  search?: { queryType: PostQueryType; query: string }
  condition?: ReactNode
  loadingText: string
  failedText: string
  /** Whether 내 글만 is offered, which lists only the signed-in visitor's own posts. */
  offersMine?: boolean
  /** The view shown until the reader chooses one. */
  defaultView?: PostListView
  /** The In-feed ad, repeated as an item before every FEED_AD_INTERVAL posts starting with the first; none shows no ad. */
  feedAd?: ReactNode
}

/** 내 글만 as it was when the reader left the list, unchecked otherwise. */
function useMine(remembered: ListPosition | null) {
  const [mine, updateMine] = useState(remembered?.mine ?? false)
  return { mine, updateMine, scope: mine ? PostListScope.MINE : PostListScope.ALL }
}

interface LoadedListProps extends Pick<PostListPageProps, 'title' | 'condition' | 'feedAd'> {
  feed: ReturnType<typeof usePostFeed>
  view: PostListView
  chooseView: (view: PostListView) => void
  body: RefObject<HTMLDivElement | null>
  /** 내 글만, when it is offered. */
  filter?: ReactNode
}

/** The loaded list with what follows its last post. */
function LoadedList({ title, condition, feed, view, chooseView, body, filter, feedAd }: LoadedListProps) {
  const end = <PostFeedEnd hasNext={feed.hasNext} more={feed.more} empty={feed.posts.length === 0} onMore={() => void feed.loadMore()} />
  return (
    <PostSummaryList title={title} condition={condition} filter={filter} posts={feed.posts} view={view} onChooseView={chooseView}
      body={body} end={end} feedAd={feedAd} />
  )
}

/**
 * The list view, as rows or as cards, that loads more posts as the reader scrolls to its end; it starts over when the view or
 * 내 글만 changes. Coming back to it with the back button shows the posts that were shown, scrolled to where the reader was.
 */
export function PostListPage({ title, search, condition, loadingText, failedText, offersMine = false, defaultView, feedAd }:
  PostListPageProps) {
  const [remembered] = useState(() => rememberedListPosition(currentListPath()))
  const { mine, updateMine, scope } = useMine(remembered)
  const { view, chooseView } = usePostListView(defaultView)
  const feed = usePostFeed({ ...search, view, scope }, remembered?.count ?? 0)
  const body = useRef<HTMLDivElement>(null)
  useListPosition({ body, remembered, mine, count: feed.posts.length, ready: feed.phase === 'ready' })
  const filter = offersMine ? <MinePostsToggle mine={mine} onToggle={updateMine} /> : undefined
  switch (feed.phase) {
    case 'starting':
      return <StatusMessage>{loadingText}</StatusMessage>
    case 'startFailed':
      return <StatusMessage>{failedText}</StatusMessage>
    case 'ready':
      return <LoadedList title={title} condition={condition} feed={feed} view={view} chooseView={chooseView} body={body} filter={filter}
        feedAd={feedAd} />
  }
}

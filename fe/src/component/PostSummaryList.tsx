import type { ReactNode, RefObject } from 'react'
import { type PostListView, type PostSummary, PostListView as Views } from '../model/Post.ts'
import { BackToTop } from './BackToTop.tsx'
import { PostListViewToggle } from './PostListViewToggle.tsx'
import { PostSummaryCards } from './PostSummaryCards.tsx'
import { PostSummaryRows } from './PostSummaryRows.tsx'
import './PostSummaryList.css'

interface PostSummaryListProps {
  /** 글 목록 or 검색 목록. */
  title: string
  /** The search condition, shown under the title; none for the list of all posts. */
  condition?: ReactNode
  /** A choice of which posts to list, such as 내 글만, shown before the choice of the view; none when there is no choice. */
  filter?: ReactNode
  posts: PostSummary[]
  view: PostListView
  onChooseView: (view: PostListView) => void
  /** The scrolling body of the list, for keeping and restoring its position. */
  body: RefObject<HTMLDivElement | null>
  /** What follows the last post: loading more, 더 보기, or the end. */
  end: ReactNode
  /** The In-feed ad, repeated as an item before every FEED_AD_INTERVAL posts starting with the first; none shows no ad. */
  feedAd?: ReactNode
}

/** The list view: its title with the choice of the posts (when there is one) and of the view, the posts as rows or cards, then its end. */
export function PostSummaryList({ title, condition, filter, posts, view, onChooseView, body, end, feedAd }: PostSummaryListProps) {
  return (
    <section className="post-summary-list">
      <div className="post-summary-list-bar">
        <h2 className="post-summary-list-heading">{title}</h2>
        <div className="post-summary-list-tools">
          {filter}
          <PostListViewToggle view={view} onChoose={onChooseView} />
        </div>
      </div>
      {condition !== undefined && <p className="post-summary-list-condition">{condition}</p>}
      <div className="post-summary-list-body" ref={body}>
        {view === Views.CARD ? <PostSummaryCards posts={posts} feedAd={feedAd} /> : <PostSummaryRows posts={posts} feedAd={feedAd} />}
        {end}
      </div>
      <BackToTop body={body} />
    </section>
  )
}

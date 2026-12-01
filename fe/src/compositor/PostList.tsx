import type { ReactNode } from 'react'
import type { PostListView } from '../model/Post.ts'
import { PostListPage } from './PostListPage.tsx'

interface PostListProps {
  signedIn: boolean
  /** The view shown until the reader chooses one: cards at the root, rows at /posts. */
  defaultView?: PostListView
  /** The In-feed ad, repeated as an item before every FEED_AD_INTERVAL posts starting with the first; none shows no ad. */
  feedAd?: ReactNode
}

/** The reading area for / and /posts: the newest posts, with no search condition; a signed-in visitor may list only their own. */
export function PostList({ signedIn, defaultView, feedAd }: PostListProps) {
  return (
    <PostListPage title="글 목록" loadingText="불러오는 중…" failedText="글 목록을 불러오지 못했습니다." offersMine={signedIn}
      defaultView={defaultView} feedAd={feedAd} />
  )
}

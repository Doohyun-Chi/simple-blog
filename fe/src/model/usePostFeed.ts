import { useEffect, useRef, useState } from 'react'
import type { PostList, PostListScope, PostListView, PostQueryType, PostSummary } from './Post.ts'
import { pageOfPosts } from './postApi.ts'
import { LIST_POST_LIMIT } from './useListOfPosts.ts'

/** The most posts one request may ask for; mirrors `maximum` of the `limit` parameter in be/apispec.yaml. */
const REQUEST_LIMIT_MAX = 100

/** Which posts the list shows: every post or the matches of a search, all of them or the visitor's own, as rows or cards. */
export interface PostFeedRequest {
  queryType?: PostQueryType
  query?: string
  view: PostListView
  scope: PostListScope
}

/** Where the first load stands: loading, failed, or ready to show. */
export type FeedPhase = 'starting' | 'startFailed' | 'ready'

/** Where loading the posts that follow stands, once the list is shown. */
export type MorePhase = 'idle' | 'loading' | 'failed'

interface Feed {
  key: string
  posts: PostSummary[]
  hasNext: boolean
  phase: FeedPhase
  more: MorePhase
}

function startingFeed(key: string): Feed {
  return { key, posts: [], hasNext: false, phase: 'starting', more: 'idle' }
}

/** The posts from `offset` on until `count` of them are loaded or none follow, asking for at most 100 at a time. */
async function postsFrom(request: PostFeedRequest, offset: number, count: number, signal?: AbortSignal): Promise<PostList> {
  const posts: PostSummary[] = []
  let hasNext = true
  while (hasNext && posts.length < count) {
    const limit = Math.min(REQUEST_LIMIT_MAX, count - posts.length)
    const page = await pageOfPosts({ ...request, offset: offset + posts.length, limit }, signal)
    posts.push(...page.posts)
    hasNext = page.hasNext
  }
  return { posts, hasNext }
}

/**
 * The post list that grows as the reader scrolls: it starts with `initialCount` posts (20, or as many as were shown before
 * when the reader comes back), and `loadMore` adds the next 20 under them. It starts over when the request changes.
 */
export function usePostFeed(request: PostFeedRequest, initialCount: number) {
  const key = JSON.stringify(request)
  const [feed, updateFeed] = useState<Feed>(() => startingFeed(key))
  const count = useRef(Math.max(initialCount, LIST_POST_LIMIT))
  const loading = useRef(false)
  useEffect(() => {
    const controller = new AbortController()
    postsFrom(JSON.parse(key) as PostFeedRequest, 0, count.current, controller.signal)
      .then((list) => {
        updateFeed({ key, ...list, phase: 'ready', more: 'idle' })
        count.current = LIST_POST_LIMIT
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted) {
          console.error(error)
          updateFeed({ ...startingFeed(key), phase: 'startFailed' })
        }
      })
    return () => controller.abort()
  }, [key])
  const current = feed.key === key ? feed : startingFeed(key)
  async function loadMore() {
    if (current.phase !== 'ready' || !current.hasNext || loading.current) {
      return
    }
    loading.current = true
    updateFeed((now) => ({ ...now, more: 'loading' }))
    try {
      const list = await postsFrom(request, current.posts.length, LIST_POST_LIMIT)
      updateFeed((now) => (now.key === key ? { ...now, posts: [...now.posts, ...list.posts], hasNext: list.hasNext, more: 'idle' } : now))
    } catch (error: unknown) {
      console.error(error)
      updateFeed((now) => (now.key === key ? { ...now, more: 'failed' } : now))
    } finally {
      loading.current = false
    }
  }
  return { posts: current.posts, hasNext: current.hasNext, phase: current.phase, more: current.more, loadMore }
}

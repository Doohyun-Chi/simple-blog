import { useEffect, useRef, useState } from 'react'
import { listOfCirclePosts, UnlinkResult, unlinkCirclePost } from './circlePostApi.ts'
import { PostListView, type PostSummary } from './Post.ts'

/** The posts asked for per page; the list grows by the same count. */
export const CIRCLE_POSTS_PAGE = 20

/** Where the first page stands. */
export type CirclePostsPhase = 'loading' | 'failed' | 'ready'

/** Where the next page stands, once the first one is shown. */
export type CircleMorePhase = 'idle' | 'loading' | 'failed'

interface Feed {
  key: string
  posts: PostSummary[]
  hasNext: boolean
  phase: CirclePostsPhase
  more: CircleMorePhase
}

function loadingFeed(key: string): Feed {
  return { key, posts: [], hasNext: false, phase: 'loading', more: 'idle' }
}

/**
 * The posts listed in a circle, a page at a time: the first page on opening, the next one on `loadMore`. It starts over
 * when the circle changes; a page that fails leaves the posts shown so far as they are. `unlink` takes a post off the
 * circle and off the list once the server has removed the link.
 */
export function useCirclePosts(slug: string, view: PostListView = PostListView.LIST) {
  const [feed, updateFeed] = useState<Feed>(() => loadingFeed(slug))
  const loading = useRef(false)
  useEffect(() => {
    const controller = new AbortController()
    listOfCirclePosts(slug, 0, CIRCLE_POSTS_PAGE, controller.signal, view)
      .then((page) => updateFeed({ key: slug, posts: page.posts, hasNext: page.hasNext, phase: 'ready', more: 'idle' }))
      .catch((error: unknown) => {
        if (!controller.signal.aborted) {
          console.error(error)
          updateFeed({ ...loadingFeed(slug), phase: 'failed' })
        }
      })
    return () => controller.abort()
  }, [slug, view])
  const current = feed.key === slug ? feed : loadingFeed(slug)
  async function loadMore() {
    if (current.phase !== 'ready' || !current.hasNext || loading.current) {
      return
    }
    loading.current = true
    updateFeed((now) => (now.key === slug ? { ...now, more: 'loading' } : now))
    try {
      const page = await listOfCirclePosts(slug, current.posts.length, CIRCLE_POSTS_PAGE, undefined, view)
      updateFeed((now) => (now.key === slug ? { ...now, posts: [...now.posts, ...page.posts], hasNext: page.hasNext, more: 'idle' } : now))
    } catch (error: unknown) {
      console.error(error)
      updateFeed((now) => (now.key === slug ? { ...now, more: 'failed' } : now))
    } finally {
      loading.current = false
    }
  }
  /** Unlinks the post from the circle; the post leaves the list only when the server has removed the link. */
  async function unlink(postId: number): Promise<UnlinkResult> {
    try {
      const result = await unlinkCirclePost(slug, postId)
      if (result === UnlinkResult.REMOVED) {
        updateFeed((now) => (now.key === slug ? { ...now, posts: now.posts.filter((post) => post.id !== postId) } : now))
      }
      return result
    } catch (error: unknown) {
      console.error(error)
      return UnlinkResult.FAILED
    }
  }
  return { posts: current.posts, hasNext: current.hasNext, phase: current.phase, more: current.more, loadMore, unlink }
}

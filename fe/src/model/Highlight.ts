import type { PostSummary } from './Post.ts'
import type { Remote } from './useRemote.ts'

/** Mirrors `PostHighlight` in be/apispec.yaml. `slug` is the stored form; see readerSlug. */
export interface PostHighlight {
  id: number
  title: string
  slug: string
  /** When the post was first published, in the same form as `PostSummary.date`. */
  published: string
  /** The author's nick name as kept with the post; null when there is none. */
  author: string | null
  /** The likes of the post when the backend cached the list, up to 10 minutes old. At least 1. */
  likes: number
  /** The absolute URL of the first image in the post; null when it has none. */
  thumbnail: string | null
  /** The first 200 characters of the post as plain text; null while the post is not processed yet. */
  excerpt: string | null
  /** Whether the visitor likes the post; only a circle's highlights say it, the cached front-page list does not. */
  liked?: boolean
}

/** A circle's highlight as the highlight tile shows it: the same fields, with the visitor's own like. */
export function highlightOfSummary(post: PostSummary): PostHighlight {
  return {
    id: post.id,
    title: post.title,
    slug: post.slug,
    published: post.published ?? post.date,
    author: post.author,
    likes: post.likes,
    thumbnail: post.thumbnail ?? null,
    excerpt: post.excerpt ?? null,
    liked: post.liked,
  }
}

/** Mirrors `HighlightList` in be/apispec.yaml, the answer of `GET /public/api/v1/highlights`. */
export interface HighlightList {
  posts: PostHighlight[]
}

/** How many places of cards the front page holds while the highlights load. */
export const HIGHLIGHT_SKELETON_COUNT = 6

/** Whether the front page offers the highlights: while they load, and when there is a post to show. Not when there is none or they failed. */
export function offersHighlights(highlights: Remote<PostHighlight[]>): boolean {
  switch (highlights.state) {
    case 'loading':
      return true
    case 'loaded':
      return highlights.value.length > 0
    case 'failed':
      return false
  }
}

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
  excerpt: string
}

/** Mirrors `HighlightList` in be/apispec.yaml, the answer of `GET /public/api/v1/highlights`. */
export interface HighlightList {
  posts: PostHighlight[]
}

/** How many highlights the front page asks for at most: the backend's largest limit, all in one list. */
export const HIGHLIGHT_LIMIT = 30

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
